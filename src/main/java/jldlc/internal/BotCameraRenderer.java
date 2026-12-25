package jldlc.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.world.entity.Display;

public final class BotCameraRenderer {
   public static final int WIDTH = 256;
   public static final int HEIGHT = 170;
   private static final double ENTITY_RANGE = 56.0;
   private static final long RENDER_INTERVAL_NANOS = 45000000L;
   private static final int THREAD_COUNT = Math.max(1, Math.min(6, Runtime.getRuntime().availableProcessors() - 1));
   private static final ExecutorService EXECUTOR = Lifecycle.newFixedThreadPool("jldlc bot camera", THREAD_COUNT, 5);
   public static final Map<BlockState, BlockVisualInfo> BLOCK_RENDER_CACHE = new ConcurrentHashMap<>();
   private static final Map<TextureAtlasSprite, PixelImage> SPRITE_CACHE = new ConcurrentHashMap<>();
   private static final long SPRITE_IMAGE_OFFSET = spriteImageOffset();
   public static final Direction[] DIRECTIONS = Direction.values();
   public static final Minecraft CLIENT = Minecraft.getInstance();
   private static final Set<BotCameraRenderer> activeCameras = Collections.newSetFromMap(new IdentityHashMap<>());
   public static final double[] LIGHT_CURVE = lightCurve();
   private final BotClient bot;
   private final int[] pixels = new int[43520];
   private final float[] depths = new float[43520];
   private final List<EntityLabel> entityLabels = new ArrayList<>();
   private final VoxelRaytracer[] workers = new VoxelRaytracer[THREAD_COUNT * 3];
   private final long[] workerEndNanos = new long[THREAD_COUNT * 3];
   private List<Future<?>> futures;
   private ClientLevel tracedWorld;
   private LocalPlayer tracedPlayer;
   private float tracedPartialTick;
   private long traceStartNanos;
   private int frameCounter;
   private BotRenderTexture cameraTexture;
   private long lastRenderNanos;
   private long demandUntil;
   private boolean ready;
   private String status = "камера включается...";
   private Object lastModelManager;
   private float renderMillis;
   private float traceMillis;
   private double eyeX;
   private double eyeY;
   private double eyeZ;
   private double forwardX;
   private double forwardY;
   private double forwardZ;
   private double rightX;
   private double rightZ;
   private double upX;
   private double upY;
   private double upZ;
   private double tanHalfFovX;
   private double tanHalfFov;

   BotCameraRenderer(BotClient arg) {
      this.bot = arg;
   }

   private static double[] lightCurve() {
      double[] ds = new double[61];

      for (int i = 0; i < ds.length; i++) {
         ds[i] = 0.18 + 0.82 * Math.pow(i / 60.0, 1.25);
      }

      return ds;
   }

   private static long spriteImageOffset() {
      try {
         return UnsafeAccess.offset(SpriteContents.class, NativeImage.class);
      } catch (Throwable throwable) {
         return -1L;
      }
   }

   public void demand() {
      this.demandUntil = System.currentTimeMillis() + 1000L;
   }

   public boolean isReady() {
      return this.ready;
   }

   public float getRenderMillis() {
      return this.renderMillis;
   }

   public float getTraceMillis() {
      return this.traceMillis;
   }

   public String getStatus() {
      return this.status;
   }

   public List<EntityLabel> labels() {
      return this.entityLabels;
   }

   public BotRenderTexture texture() {
      if (this.futures != null) {
         for (Future future : this.futures) {
            if (!future.isDone()) {
               return this.ready ? this.cameraTexture : null;
            }
         }

         this.finishFrame();
      }

      long l = System.nanoTime();
      if (System.currentTimeMillis() <= this.demandUntil && l - this.lastRenderNanos >= 45000000L) {
         this.lastRenderNanos = l;

         try {
            this.startTrace();
         } catch (Throwable throwable) {
            this.status = "ошибка камеры: " + throwable.getClass().getSimpleName();
            this.ready = false;
            this.futures = null;
            activeCameras.remove(this);
         }
      }

      return this.ready ? this.cameraTexture : null;
   }

   static void shutdown() {
      for (BotCameraRenderer renderer : new ArrayList<>(activeCameras)) {
         try {
            renderer.close();
         } catch (Throwable ignored) {
         }
      }
      activeCameras.clear();
      BLOCK_RENDER_CACHE.clear();
      SPRITE_CACHE.clear();
      EXECUTOR.shutdownNow();
   }

   static void awaitAll() {
      if (!activeCameras.isEmpty()) {
         for (BotCameraRenderer dyh2 : new ArrayList<>(activeCameras)) {
            dyh2.awaitFutures();
         }
      }
   }

   private void awaitFutures() {
      List list = this.futures;
      if (list == null) {
         activeCameras.remove(this);
      } else {
         for (Future future : (Iterable<Future>)(list)) {
            try {
               future.get();
            } catch (Throwable throwable) {
            }
         }
      }
   }

   private void finishFrame() {
      List list = this.futures;
      this.futures = null;
      activeCameras.remove(this);

      try {
         for (Future future : (Iterable<Future>)(list)) {
            future.get();
         }

         long l2 = this.traceStartNanos;

         for (long l : this.workerEndNanos) {
            l2 = Math.max(l2, l);
         }

         this.traceMillis = this.traceMillis * 0.8F + (float)(l2 - this.traceStartNanos) / 1000000.0F * 0.2F;
         long l3 = System.nanoTime();
         this.overlayEntities(this.tracedWorld, this.tracedPlayer, this.tracedPartialTick);
         this.uploadTexture();
         this.renderMillis = this.renderMillis * 0.8F + (float)(System.nanoTime() - l3) / 1000000.0F * 0.2F;
         this.ready = true;
      } catch (Throwable throwable2) {
         Throwable throwable = throwable2.getCause() != null ? throwable2.getCause() : throwable2;
         this.status = "ошибка камеры: " + throwable.getClass().getSimpleName();
         this.ready = false;
      }

      this.tracedWorld = null;
      this.tracedPlayer = null;
   }

   private void uploadTexture() {
      if (this.cameraTexture == null) {
         this.cameraTexture = new BotRenderTexture("camera", 256, 170);
      }

      for (int i = 0; i < 170; i++) {
         int i2 = i * 256;

         for (int i3 = 0; i3 < 256; i3++) {
            this.cameraTexture.set(i3, i, this.pixels[i2 + i3]);
         }
      }

      this.cameraTexture.upload();
   }

   void reset() {
      this.ready = false;
      this.status = "камера включается...";
      this.entityLabels.clear();
   }

   void close() {
      this.awaitFutures();
      this.futures = null;
      activeCameras.remove(this);
      if (this.cameraTexture != null) {
         this.cameraTexture.close();
         this.cameraTexture = null;
      }

      this.ready = false;
   }

   private boolean startTrace() {
      LocalPlayer player = this.bot.getPlayer();
      ClientLevel world = this.bot.getWorld();
      if (player != null && world != null) {
         ModelManager bakedModel = CLIENT.getModelManager();
         if (bakedModel != this.lastModelManager) {
            this.lastModelManager = bakedModel;
            BLOCK_RENDER_CACHE.clear();
            SPRITE_CACHE.clear();
         }

         float f = this.bot.partialTick();
         Vec3 vec = player.getEyePosition(f);
         float f2 = player.getViewYRot(f);
         float f3 = player.getViewXRot(f);
         this.eyeX = vec.x;
         this.eyeY = vec.y;
         this.eyeZ = vec.z;
         double d = Math.toRadians(f2);
         double d2 = Math.toRadians(f3);
         this.forwardX = -Math.sin(d) * Math.cos(d2);
         this.forwardY = -Math.sin(d2);
         this.forwardZ = Math.cos(d) * Math.cos(d2);
         this.rightX = -Math.cos(d);
         this.rightZ = -Math.sin(d);
         this.upX = -this.rightZ * this.forwardY;
         this.upY = this.rightZ * this.forwardX - this.rightX * this.forwardZ;
         this.upZ = this.rightX * this.forwardY;
         double d3 = CLIENT.options == null ? 70.0 : ((Integer)CLIENT.options.fov().get()).intValue();
         this.tanHalfFov = Math.tan(Math.toRadians(d3) * 0.5);
         this.tanHalfFovX = this.tanHalfFov * 256.0 / 170.0;
         SceneSnapshot dxv2 = new SceneSnapshot(world, player, this.bot.crosshair);
         int i = this.workers.length;
         boolean flag = ++this.frameCounter % 40 == 0;

         for (int i2 = 0; i2 < i; i2++) {
            if (this.workers[i2] == null) {
               this.workers[i2] = new VoxelRaytracer();
            }

            this.workers[i2].begin(dxv2, flag);
         }

         this.tracedWorld = world;
         this.tracedPlayer = player;
         this.tracedPartialTick = f;
         this.traceStartNanos = System.nanoTime();
         ArrayList list = new ArrayList(i);

         for (int i3 = 0; i3 < i; i3++) {
            int i4 = i3;
            this.workerEndNanos[i4] = this.traceStartNanos;
            list.add(EXECUTOR.submit(() -> {
               VoxelRaytracer var3x = this.workers[i4];
               int var4x = i4;

               while (var4x < 170) {
                  this.traceRows(var3x, var4x);
                  var4x += i;
               }

               this.workerEndNanos[i4] = System.nanoTime();
            }));
         }

         this.futures = list;
         activeCameras.add(this);
         return true;
      } else {
         this.status = "бот не в игре";
         return false;
      }
   }

   private void traceRows(VoxelRaytracer arg, int i) {
      double d = (1.0 - 2.0 * (i + 0.5) / 170.0) * this.tanHalfFov;
      int i2 = i * 256;

      for (int i3 = 0; i3 < 256; i3++) {
         double d2 = (2.0 * (i3 + 0.5) / 256.0 - 1.0) * this.tanHalfFovX;
         double d3 = this.forwardX + this.rightX * d2 + this.upX * d;
         double d4 = this.forwardY + this.upY * d;
         double d5 = this.forwardZ + this.rightZ * d2 + this.upZ * d;
         double d6 = Math.sqrt(d3 * d3 + d4 * d4 + d5 * d5);
         d3 /= d6;
         d4 /= d6;
         d5 /= d6;
         this.pixels[i2 + i3] = arg.trace(this.eyeX, this.eyeY, this.eyeZ, d3, d4, d5);
         this.depths[i2 + i3] = (float)arg.hitDistance;
      }
   }

   private boolean project(double d, double e, double f, double[] ds) {
      double d2 = d - this.eyeX;
      double d3 = e - this.eyeY;
      double d4 = f - this.eyeZ;
      double d5 = d2 * this.forwardX + d3 * this.forwardY + d4 * this.forwardZ;
      if (d5 <= 0.05) {
         return false;
      } else {
         double d6 = d2 * this.rightX + d4 * this.rightZ;
         double d7 = d2 * this.upX + d3 * this.upY + d4 * this.upZ;
         ds[0] = (d6 / d5 / this.tanHalfFovX + 1.0) * 0.5 * 256.0;
         ds[1] = (1.0 - d7 / d5 / this.tanHalfFov) * 0.5 * 170.0;
         ds[2] = d5;
         return true;
      }
   }

   private void overlayEntities(ClientLevel arg, LocalPlayer arg2, float f) {
      this.entityLabels.clear();
      double[] ds = new double[3];
      Entity entity = arg2.getRootVehicle();

      for (Entity entity2 : arg.entitiesForRendering()) {
         if (entity2 != arg2 && entity2 != entity && !entity2.isRemoved() && !(entity2 instanceof Display) && !entity2.isInvisible()) {
            Vec3 vec = entity2.getPosition(f);
            double d = vec.x - this.eyeX;
            double d2 = vec.y - this.eyeY;
            double d3 = vec.z - this.eyeZ;
            if (!(d * d + d2 * d2 + d3 * d3 > 3136.0)) {
               AABB box = entity2.getBoundingBox().move(vec.subtract(entity2.position()));
               int i = entityColor(entity2);
               if (entity2 instanceof RemotePlayer) {
                  double d4 = Math.min(0.5, box.getYsize() * 0.28);
                  this.renderBox(box.setMinY(box.maxY - d4).inflate(0.02, 0.0, 0.02), -2050932);
                  this.renderBox(box.setMaxY(box.maxY - d4), i);
                  if (this.project(vec.x, box.maxY + 0.35, vec.z, ds)
                     && ds[0] >= 0.0
                     && ds[0] < 256.0
                     && ds[1] >= 0.0
                     && ds[1] < 170.0) {
                     int i2 = (int)ds[1] * 256 + (int)ds[0];
                     if (this.depths[i2] + 0.5 >= ds[2] || ds[2] < 6.0) {
                        this.entityLabels.add(new EntityLabel(entity2.getName().getString(), (float)(ds[0] / 256.0), (float)(ds[1] / 170.0), -1));
                     }
                  }
               } else {
                  this.renderBox(box, i);
               }
            }
         }
      }
   }

   private static int entityColor(Entity arg) {
      if (arg instanceof RemotePlayer) {
         return -12685352;
      } else if (arg instanceof ItemEntity) {
         return -863670;
      } else if (arg instanceof Monster) {
         return -8408516;
      } else {
         return arg instanceof LivingEntity ? -3630230 : -6249300;
      }
   }

   private void renderBox(AABB arg, int i) {
      double[] ds = new double[3];
      double d = Double.MAX_VALUE;
      double d2 = Double.MAX_VALUE;
      double d3 = -Double.MAX_VALUE;
      double d4 = -Double.MAX_VALUE;
      int i2 = 0;

      for (int i3 = 0; i3 < 8; i3++) {
         double d5 = (i3 & 1) == 0 ? arg.minX : arg.maxX;
         double d6 = (i3 & 2) == 0 ? arg.minY : arg.maxY;
         double d7 = (i3 & 4) == 0 ? arg.minZ : arg.maxZ;
         if (this.project(d5, d6, d7, ds)) {
            i2++;
            d = Math.min(d, ds[0]);
            d3 = Math.max(d3, ds[0]);
            d2 = Math.min(d2, ds[1]);
            d4 = Math.max(d4, ds[1]);
         }
      }

      if (i2 >= 8) {
         int i9 = Math.max(0, (int)Math.floor(d));
         int i10 = Math.min(255, (int)Math.ceil(d3));
         int i4 = Math.max(0, (int)Math.floor(d2));
         int i11 = Math.min(169, (int)Math.ceil(d4));

         for (int i5 = i4; i5 <= i11; i5++) {
            double d18 = (1.0 - 2.0 * (i5 + 0.5) / 170.0) * this.tanHalfFov;

            for (int i6 = i9; i6 <= i10; i6++) {
               double d8 = (2.0 * (i6 + 0.5) / 256.0 - 1.0) * this.tanHalfFovX;
               double d9 = this.forwardX + this.rightX * d8 + this.upX * d18;
               double d10 = this.forwardY + this.upY * d18;
               double d11 = this.forwardZ + this.rightZ * d8 + this.upZ * d18;
               double d12 = Math.sqrt(d9 * d9 + d10 * d10 + d11 * d11);
               d9 /= d12;
               d10 /= d12;
               d11 /= d12;
               double d13 = -Double.MAX_VALUE;
               double d14 = Double.MAX_VALUE;
               int i7 = -1;
               double[] ds2 = new double[]{this.eyeX, this.eyeY, this.eyeZ};
               double[] ds3 = new double[]{d9, d10, d11};
               double[] ds4 = new double[]{arg.minX, arg.minY, arg.minZ};
               double[] ds5 = new double[]{arg.maxX, arg.maxY, arg.maxZ};
               boolean flag = false;

               for (int i8 = 0; i8 < 3; i8++) {
                  if (Math.abs(ds3[i8]) < 1.0E-9) {
                     if (ds2[i8] < ds4[i8] || ds2[i8] > ds5[i8]) {
                        flag = true;
                        break;
                     }
                  } else {
                     double d15 = (ds4[i8] - ds2[i8]) / ds3[i8];
                     double d16 = (ds5[i8] - ds2[i8]) / ds3[i8];
                     if (d15 > d16) {
                        double d17 = d15;
                        d15 = d16;
                        d16 = d17;
                     }

                     if (d15 > d13) {
                        d13 = d15;
                        i7 = i8;
                     }

                     d14 = Math.min(d14, d16);
                  }
               }

               if (!flag && !(d13 > d14) && !(d13 <= 0.0)) {
                  int i12 = i5 * 256 + i6;
                  if (!(d13 >= this.depths[i12])) {
                     double d19 = i7 == 1 ? (ds3[1] < 0.0 ? 1.0 : 0.55) : (i7 == 0 ? 0.72 : 0.86);
                     double d20 = Math.min(1.0, d13 / 56.0);
                     int i13 = scale(i, d19);
                     this.pixels[i12] = mix(i13, this.pixels[i12], d20 * d20 * 0.6);
                     this.depths[i12] = (float)d13;
                  }
               }
            }
         }
      }
   }

   static int scale(int i, double d) {
      int i2 = (int)Math.min(255.0, (i >> 16 & 0xFF) * d);
      int i3 = (int)Math.min(255.0, (i >> 8 & 0xFF) * d);
      int i4 = (int)Math.min(255.0, (i & 0xFF) * d);
      return 0xFF000000 | i2 << 16 | i3 << 8 | i4;
   }

   static int mul(int i, int j) {
      int i2 = (i >> 16 & 0xFF) * (j >> 16 & 0xFF) / 255;
      int i3 = (i >> 8 & 0xFF) * (j >> 8 & 0xFF) / 255;
      int i4 = (i & 0xFF) * (j & 0xFF) / 255;
      return i & 0xFF000000 | i2 << 16 | i3 << 8 | i4;
   }

   static int mix(int i, int j, double d) {
      double d2 = 1.0 - d;
      int i2 = (int)((i >> 16 & 0xFF) * d2 + (j >> 16 & 0xFF) * d);
      int i3 = (int)((i >> 8 & 0xFF) * d2 + (j >> 8 & 0xFF) * d);
      int i4 = (int)((i & 0xFF) * d2 + (j & 0xFF) * d);
      return 0xFF000000 | i2 << 16 | i3 << 8 | i4;
   }

   public static PixelImage spritePixels(TextureAtlasSprite arg) {
      return arg != null && SPRITE_IMAGE_OFFSET >= 0L ? SPRITE_CACHE.computeIfAbsent(arg, argx -> {
         try {
            SpriteContents spriteContents = argx.contents();
            NativeImage nativeImage = (NativeImage)UnsafeAccess.get(spriteContents, SPRITE_IMAGE_OFFSET);
            int i = spriteContents.width();
            int i2 = spriteContents.height();
            if (nativeImage != null && i > 0 && i2 > 0) {
               int[] is = new int[i * i2];

               for (int i3 = 0; i3 < i2; i3++) {
                  for (int i4 = 0; i4 < i; i4++) {
                     is[i3 * i + i4] = nativeImage.getPixel(i4, i3);
                  }
               }

               return new PixelImage(i, i2, is);
            } else {
               return null;
            }
         } catch (Throwable throwable) {
            return null;
         }
      }) : null;
   }
}
