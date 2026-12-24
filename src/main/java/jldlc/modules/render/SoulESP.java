package jldlc.modules.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.EntitySnapshot;
import jldlc.internal.SoulState;
import jldlc.internal.SoulShatterEffect;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.SoulBatch;
import jldlc.internal.ShatterGpuRenderer;
import jldlc.internal.EasingFunctions;
import jldlc.internal.PacketChannelHook;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.DeltaTracker;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SoulESP extends Module {
   private static SoulESP INSTANCE;
   private final EnumSetting styleSetting = this.add(new EnumSetting("Style", "Angel", "Angel", "Glass"));
   private final BoolSetting onKillSetting = this.add(new BoolSetting("On kill", true));
   private final BoolSetting onTotemPopSetting = this.add(new BoolSetting("On totem pop", true));
   private final BoolSetting onlyMyTargetsSetting = this.add(new BoolSetting("Only my targets", true));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Mobs", false));
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Ice"));
   private final ThemeSetting totemColorSetting = this.add(new ThemeSetting("Totem color", "Gold"));
   private final NumberSetting sizeSetting = this.add(new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05).percent());
   private final NumberSetting durationSetting = this.add(new NumberSetting("Duration", 3.0, 1.5, 5.0, 0.1).suffix("s"));
   private final BoolSetting wingsSetting = this.add(new BoolSetting("Wings", true));
   private final BoolSetting haloSetting = this.add(new BoolSetting("Halo", true));
   private final EnumSetting piecesSetting = this.add(new EnumSetting("Pieces", "Shards", "Shards", "Cubes"));
   private final BoolSetting soundSetting = this.add(new BoolSetting("Sound", true));
   private final BoolSetting particlesSetting = this.add(new BoolSetting("Particles", true));
   private static final long ATTACK_MEMORY_MS = 12000L;
   private static final int MAX_SOULS = 6;
   private static final float TAU = (float) (Math.PI * 2);
   private static final float MODEL_UNIT = 0.0625F;
   private static final Queue<EntitySnapshot> pendingSnapshots = new ConcurrentLinkedQueue<>();
   private static final Map<Integer, Long> recentAttacks = new HashMap<>();
   private final List<SoulState> souls = new ArrayList<>();
   private long lastFrame = -1L;
   private float time;
   private static final int MAX_SHATTERS = 4;
   private final List<EntitySnapshot> pendingShatters = new ArrayList<>();
   private final List<SoulShatterEffect> shatters = new ArrayList<>();
   private final List<SoulBatch> batches = new ArrayList<>();
   private final Matrix4f inverseRotation = new Matrix4f();
   private final Quaternionf scratchQuaternion = new Quaternionf();
   private final Random random = new Random();
   private final double[] particleSample = new double[6];
   private long lastNano;
   private final Matrix4f partTransform = new Matrix4f();
   private final Vector3f scratchVector = new Vector3f();
   private final float[][] cornerScreen = new float[8][2];
   private final boolean[] cornerVisible = new boolean[8];
   private final double[][] cornerPositions = new double[8][3];
   private final float[] scratchPointA = new float[2];
   private final float[] scratchPointB = new float[2];
   private final float[] rtm = new float[2];
   private final float[] rtn = new float[2];
   private final int[] quadColors = new int[4];
   private final float[][] wingPoints;
   private final boolean[] wingVisible;
   private static final float[][] WING_OUTLINE = new float[][]{
      {0.1F, 0.28F},
      {0.28F, 0.55F},
      {0.5F, 0.78F},
      {0.74F, 0.92F},
      {0.98F, 0.96F},
      {1.16F, 0.86F},
      {1.1F, 0.66F},
      {1.2F, 0.52F},
      {1.06F, 0.4F},
      {1.12F, 0.24F},
      {0.94F, 0.16F},
      {0.96F, -0.02F},
      {0.78F, -0.02F},
      {0.76F, -0.22F},
      {0.58F, -0.16F},
      {0.52F, -0.36F},
      {0.36F, -0.22F},
      {0.26F, -0.4F},
      {0.12F, -0.14F}
   };
   private static final int[][] CUBE_FACES = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};
   private static final float[][] CUBE_NORMALS = new float[][]{
      {0.0F, -1.0F, 0.0F}, {0.0F, 1.0F, 0.0F}, {0.0F, 0.0F, -1.0F}, {0.0F, 0.0F, 1.0F}, {-1.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 0.0F}
   };

   public SoulESP() {
      super("SoulESP", "A soul or glass copy on a kill", Category.RENDER);
      this.wingPoints = new float[WING_OUTLINE.length][2];
      this.wingVisible = new boolean[WING_OUTLINE.length];
      INSTANCE = this;
      PacketChannelHook.listen(SoulESP::onEntityEvent);
      this.totemColorSetting.visibleWhen(this.onTotemPopSetting::get);
      this.sizeSetting.visibleWhen(() -> this.styleSetting.is("Angel"));
      this.durationSetting.visibleWhen(() -> this.styleSetting.is("Angel"));
      this.wingsSetting.visibleWhen(() -> this.styleSetting.is("Angel"));
      this.haloSetting.visibleWhen(() -> this.styleSetting.is("Angel"));
      this.piecesSetting.visibleWhen(() -> this.styleSetting.is("Glass"));
      this.soundSetting.visibleWhen(() -> this.styleSetting.is("Glass"));
      this.particlesSetting.visibleWhen(() -> this.styleSetting.is("Glass"));
   }

   public static int activeGlass() {
      return INSTANCE == null ? 0 : INSTANCE.shatters.size();
   }

   public static void trigger(LivingEntity arg, boolean bl) {
      if (INSTANCE != null && INSTANCE.isEnabled()) {
         pendingSnapshots.add(
            new EntitySnapshot(
               arg.getId(), arg.getX(), arg.getY(), arg.getZ(), arg.yBodyRot, arg.getBbHeight(), arg instanceof Player, bl
            )
         );
      }
   }

   public static void onAttack(Entity arg) {
      if (INSTANCE != null && INSTANCE.isEnabled()) {
         recentAttacks.put(arg.getId(), System.currentTimeMillis());
      }
   }

   private static void onEntityEvent(Packet<?> arg) {
      SoulESP soulESP = INSTANCE;
      if (soulESP != null && soulESP.isEnabled() && arg instanceof ClientboundEntityEventPacket entityStatusS2CPacket) {
         byte b = entityStatusS2CPacket.getEventId();
         if (b == 3 || b == 35) {
            ClientLevel world = Minecraft.getInstance().level;
            if (world != null) {
               Entity entity = entityStatusS2CPacket.getEntity(world);
               if (entity instanceof LivingEntity living && entity != Minecraft.getInstance().player) {
                  pendingSnapshots.add(
                     new EntitySnapshot(
                        entity.getId(),
                        entity.getX(),
                        entity.getY(),
                        entity.getZ(),
                        living.yBodyRot,
                        entity.getBbHeight(),
                        entity instanceof Player,
                        b == 35
                     )
                  );
                  if (pendingSnapshots.size() > 32) {
                     pendingSnapshots.poll();
                  }
               }
            }
         }
      }
   }

   @Override
   protected void onDisable() {
      this.souls.clear();
      pendingSnapshots.clear();
      recentAttacks.clear();
      this.pendingShatters.clear();
      this.shatters.clear();
      this.lastNano = 0L;
      ShatterGpuRenderer.release();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      PacketChannelHook.ensure(arg);
      long l = System.currentTimeMillis();
      recentAttacks.values().removeIf(long_ -> l - long_ > 12000L);

      EntitySnapshot rrj2;
      while ((rrj2 = pendingSnapshots.poll()) != null) {
         if ((rrj2.rrr ? this.onTotemPopSetting.get() : this.onKillSetting.get()) && (rrj2.rrq || this.mobsSetting.get()) && (!this.onlyMyTargetsSetting.get() || recentAttacks.containsKey(rrj2.rrk))) {
            if (this.styleSetting.is("Glass")) {
               if (this.pendingShatters.size() < 8) {
                  this.pendingShatters.add(rrj2);
               }
            } else {
               if (this.souls.size() >= 6) {
                  this.souls.remove(0);
               }

               SoulState rru2 = new SoulState();
               rru2.x = rrj2.rrl;
               rru2.y = rrj2.rrm;
               rru2.z = rrj2.rrn;
               rru2.yaw = rrj2.rro;
               rru2.scale = (float)this.sizeSetting.get() * Math.max(0.5F, Math.min(1.4F, rrj2.rrp / 1.8F));
               rru2.totem = rrj2.rrr;
               rru2.seed = (float)(Math.random() * 100.0);
               this.souls.add(rru2);
            }
         }
      }
   }

   @Override
   public void onWorldRenderLate(Minecraft arg) {
      if (this.pendingShatters.isEmpty() && this.shatters.isEmpty()) {
         this.lastNano = 0L;
      } else {
         ClientLevel world = arg.level;
         if (world != null && arg.player != null) {
            long l = System.nanoTime();
            float f = this.lastNano == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastNano) / 1.0E9F);
            this.lastNano = l;
            float f2 = arg.getDeltaTracker().getGameTimeDeltaPartialTick(false);

            for (EntitySnapshot rrj2 : this.pendingShatters) {
               Entity entity = world.getEntity(rrj2.rrk);
               int i = (rrj2.rrr ? this.totemColorSetting : this.colorSetting).color();
               SoulShatterEffect sql2 = SoulShatterEffect.create(
                  arg,
                  entity instanceof LivingEntity living ? living : null,
                  rrj2.rrl,
                  rrj2.rrm,
                  rrj2.rrn,
                  rrj2.rro,
                  rrj2.rrp,
                  rrj2.rrq,
                  rrj2.rrr,
                  this.piecesSetting.is("Cubes"),
                  i,
                  f2
               );
               if (this.shatters.size() >= 4) {
                  this.shatters.remove(0);
               }

               this.shatters.add(sql2);
            }

            this.pendingShatters.clear();
            int i3 = 0;

            for (int i4 = this.shatters.size() - 1; i4 >= 0; i4--) {
               SoulShatterEffect sql4 = this.shatters.get(i4);
               if (!sql4.update(f)) {
                  this.shatters.remove(i4);
               } else {
                  this.playShatterEffects(world, sql4);
                  i3 += sql4.vertices();
               }
            }

            if (!this.shatters.isEmpty()) {
               Camera camera = arg.gameRenderer.getMainCamera();
               Vec3 vec = camera.position();
               ByteBuffer byteBuffer = ShatterGpuRenderer.staging(i3);
               this.batches.clear();
               int i5 = 0;

               for (SoulShatterEffect sql3 : this.shatters) {
                  int i2 = sql3.write(byteBuffer, vec.x, vec.y, vec.z);
                  this.batches
                     .add(
                        new SoulBatch(
                           i5,
                           i2,
                           sql3.red,
                           sql3.green,
                           sql3.blue,
                           sql3.alpha(),
                           (float)(sql3.y + sql3.scan() - vec.y),
                           (float)(sql3.y + sql3.sweep() - vec.y),
                           sql3.flash(),
                           sql3.broken()
                        )
                     );
                  i5 += i2;
               }

               this.inverseRotation.rotation(camera.rotation().conjugate(this.scratchQuaternion));
               ShatterGpuRenderer.draw(this.inverseRotation, 0.36F, 0.86F, 0.36F, 1.0F, this.batches, byteBuffer);
            }
         } else {
            this.pendingShatters.clear();
            this.shatters.clear();
         }
      }
   }

   private void playShatterEffects(ClientLevel arg, SoulShatterEffect arg2) {
      int i = arg2.takeEvents();
      if (i != 0) {
         double d = arg2.centerX();
         double d2 = arg2.centerY();
         double d3 = arg2.centerZ();
         if (this.soundSetting.get()) {
            if ((i & 1) != 0) {
               arg.playLocalSound(d, d2, d3, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.4F, false);
            }

            if ((i & 2) != 0) {
               if (arg2.totem) {
                  arg.playLocalSound(d, d2, d3, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9F, 1.2F, false);
               } else {
                  arg.playLocalSound(d, d2, d3, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.8F, 0.7F, false);
               }
            }

            if ((i & 4) != 0) {
               if (arg2.totem) {
                  arg.playLocalSound(d, d2, d3, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.35F, 1.6F, false);
               } else {
                  arg.playLocalSound(d, d2, d3, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.92F + this.random.nextFloat() * 0.14F, false);
                  arg.playLocalSound(d, d2, d3, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 1.35F, false);
               }
            }
         }

         if (this.particlesSetting.get() && (i & 4) != 0) {
            BlockParticleOption blockStateParticleEffect = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState());
            int i2 = arg2.totem ? 8 : 40;

            for (int i3 = 0; i3 < i2; i3++) {
               if (arg2.sample(this.random, this.particleSample)) {
                  arg.addParticle(blockStateParticleEffect, this.particleSample[0], this.particleSample[1], this.particleSample[2], this.particleSample[3] * 0.3, this.particleSample[4] * 0.3, this.particleSample[5] * 0.3);
               }
            }

            int i5 = arg2.totem ? 5 : 14;

            for (int i4 = 0; i4 < i5; i4++) {
               arg.addParticle(
                  ParticleTypes.END_ROD,
                  d + (this.random.nextDouble() - 0.5) * 0.6,
                  d2 + (this.random.nextDouble() - 0.5) * 1.4,
                  d3 + (this.random.nextDouble() - 0.5) * 0.6,
                  (this.random.nextDouble() - 0.5) * 0.12,
                  this.random.nextDouble() * 0.08,
                  (this.random.nextDouble() - 0.5) * 0.12
               );
            }
         }
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      SoulESP soulESP = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (soulESP != null
         && soulESP.isEnabled()
         && !soulESP.souls.isEmpty()
         && client.level != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != soulESP.lastFrame) {
            soulESP.lastFrame = FrameClock.frame();
            float f = FrameClock.delta();
            soulESP.time += f;

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            float f2 = (float)soulESP.durationSetting.get();
            Draw2D.beginFrame();

            try {
               for (int i = soulESP.souls.size() - 1; i >= 0; i--) {
                  SoulState rru2 = soulESP.souls.get(i);
                  rru2.age += f;
                  if (rru2.age >= f2) {
                     soulESP.souls.remove(i);
                  } else {
                     soulESP.renderSoul(arg, usn2, rru2, rru2.age / f2);
                  }
               }
            } finally {
               Draw2D.additive(false);
            }
         }
      }
   }

   private void renderSoul(GuiGraphics arg, CameraProjection arg2, SoulState arg3, float f) {
      float f2 = EasingFunctions.outCubic(Math.min(1.0F, f / 0.12F));
      float f3 = f < 0.55F ? 1.0F : 1.0F - EasingFunctions.inCubic((f - 0.55F) / 0.45F);
      float f4 = f2 * f3;
      if (!(f4 <= 0.01F)) {
         float f5 = (arg3.totem ? 1.8F : 3.2F) * EasingFunctions.outCubic(f) * arg3.scale;
         float f6 = (float)Math.sin(this.time * 2.2F + arg3.seed) * 0.06F;
         double d = arg3.y + f5 + f6 + 0.1;
         ThemeSetting themeSetting = arg3.totem ? this.totemColorSetting : this.colorSetting;
         int i = themeSetting.color() | 0xFF000000;
         int i2 = themeSetting.color2() | 0xFF000000;
         float f7 = EasingFunctions.outCubic(Math.min(1.0F, f / 0.45F));
         float f8 = (float)Math.toRadians(-arg3.yaw) + f * 0.6F;
         if (this.wingsSetting.get()) {
            this.drawWings(arg, arg2, arg3, d, f8, f7, f4, i, i2);
         }

         this.drawBody(arg, arg2, arg3, d, f8, f7, f4, i, i2);
         Draw2D.additive(true);
         this.drawWisps(arg, arg2, arg3, d, f4, i, i2, f);
         Draw2D.additive(false);
         Draw2D.additive(true);
         if (this.haloSetting.get()) {
            this.drawHalo(arg, arg2, arg3, d + 2.2 * arg3.scale, f4, i, i2);
         }

         this.drawSparkles(arg, arg2, arg3, d, f4, i, i2);
         Draw2D.additive(false);
      }
   }

   private void drawBody(GuiGraphics arg, CameraProjection arg2, SoulState arg3, double d, float f, float g, float h, int i, int j) {
      float f2 = arg3.scale;
      float f3 = -(0.35F + 2.1F * g);
      this.drawPart(arg, arg2, arg3, d, f, f2, -4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, -2.0F, 12.0F, 0.0F, -0.15F * g, h * 0.55F, i, j);
      this.drawPart(arg, arg2, arg3, d, f, f2, 0.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, 2.0F, 12.0F, 0.0F, 0.1F * g, h * 0.55F, i, j);
      this.drawPart(arg, arg2, arg3, d, f, f2, -4.0F, 12.0F, -2.0F, 8.0F, 12.0F, 4.0F, 0.0F, 12.0F, 0.0F, 0.0F, h * 0.75F, i, j);
      this.drawPart(arg, arg2, arg3, d, f, f2, -4.0F, 24.0F, -4.0F, 8.0F, 8.0F, 8.0F, 0.0F, 24.0F, 0.0F, -0.25F * g, h * 0.9F, i, j);
      this.drawPart(arg, arg2, arg3, d, f, f2, -8.0F, 12.0F, -2.0F, 4.0F, 12.0F, 4.0F, -5.0F, 22.0F, f3, 0.0F, h * 0.7F, i, j);
      this.drawPart(arg, arg2, arg3, d, f, f2, 4.0F, 12.0F, -2.0F, 4.0F, 12.0F, 4.0F, 5.0F, 22.0F, -f3, 0.0F, h * 0.7F, i, j);
   }

   private void drawPart(
      GuiGraphics arg,
      CameraProjection arg2,
      SoulState arg3,
      double d,
      float f,
      float g,
      float h,
      float i,
      float j,
      float k,
      float l,
      float m,
      float n,
      float o,
      float p,
      float q,
      float r,
      int s,
      int t
   ) {
      this.partTransform.identity().rotateY(f).scale(g * 0.0625F).translate(n, o, 0.0F).rotateZ(p).rotateX(q).translate(-n, -o, 0.0F);
      Vec3 vec = arg2.camera();

      for (int i2 = 0; i2 < 8; i2++) {
         this.scratchVector.set((i2 & 1) == 0 ? h : h + k, (i2 & 2) == 0 ? i : i + l, (i2 & 4) == 0 ? j : j + m);
         this.partTransform.transformPosition(this.scratchVector);
         this.cornerPositions[i2][0] = arg3.x + this.scratchVector.x;
         this.cornerPositions[i2][1] = d + this.scratchVector.y;
         this.cornerPositions[i2][2] = arg3.z + this.scratchVector.z;
         this.cornerVisible[i2] = arg2.depth(this.cornerPositions[i2][0], this.cornerPositions[i2][1], this.cornerPositions[i2][2]) > 0.05F
            && arg2.project(this.cornerPositions[i2][0], this.cornerPositions[i2][1], this.cornerPositions[i2][2], this.cornerScreen[i2]);
      }

      float f3 = Math.min(1.0F, (i + l) / 32.0F);
      float f2 = Math.min(1.0F, i / 32.0F);
      int i3 = Colors.withAlpha(Colors.lerp(s, -1, 0.2F), Math.round(125.0F * r * (0.35F + 0.65F * f3)));
      int i4 = Colors.withAlpha(Colors.lerp(s, t, 0.4F), Math.round(125.0F * r * (0.08F + 0.92F * f2)));

      for (int i5 = 0; i5 < 6; i5++) {
         int[] is = CUBE_FACES[i5];
         if (this.cornerVisible[is[0]] && this.cornerVisible[is[1]] && this.cornerVisible[is[2]] && this.cornerVisible[is[3]]) {
            this.scratchVector.set(CUBE_NORMALS[i5][0], CUBE_NORMALS[i5][1], CUBE_NORMALS[i5][2]);
            this.partTransform.transformDirection(this.scratchVector);
            double d2 = (this.cornerPositions[is[0]][0] + this.cornerPositions[is[2]][0]) * 0.5;
            double d3 = (this.cornerPositions[is[0]][1] + this.cornerPositions[is[2]][1]) * 0.5;
            double d4 = (this.cornerPositions[is[0]][2] + this.cornerPositions[is[2]][2]) * 0.5;
            if (!(this.scratchVector.x * (vec.x - d2) + this.scratchVector.y * (vec.y - d3) + this.scratchVector.z * (vec.z - d4) <= 0.0)) {
               for (int i6 = 0; i6 < 4; i6++) {
                  this.quadColors[i6] = (is[i6] & 2) != 0 ? i3 : i4;
               }

               Draw2D.quad(
                  arg,
                  this.cornerScreen[is[0]][0],
                  this.cornerScreen[is[0]][1],
                  this.quadColors[0],
                  this.cornerScreen[is[1]][0],
                  this.cornerScreen[is[1]][1],
                  this.quadColors[1],
                  this.cornerScreen[is[2]][0],
                  this.cornerScreen[is[2]][1],
                  this.quadColors[2],
                  this.cornerScreen[is[3]][0],
                  this.cornerScreen[is[3]][1],
                  this.quadColors[3]
               );
            }
         }
      }
   }

   private void drawWings(GuiGraphics arg, CameraProjection arg2, SoulState arg3, double d, float f, float g, float h, int i, int j) {
      float f2 = arg3.scale;
      float f3 = (float)Math.sin(this.time * 3.2F + arg3.seed) * 0.16F;
      double d2 = 0.95 * f2 * (0.35 + 0.65 * g);
      double d3 = Math.cos(f);
      double d4 = Math.sin(f);
      int i2 = Colors.withAlpha(Colors.lerp(i, -1, 0.3F), Math.round(150.0F * h));
      int i3 = Colors.withAlpha(Colors.lerp(j, i, 0.3F), Math.round(26.0F * h));
      int i4 = Colors.withAlpha(Colors.lerp(i, -1, 0.5F), Math.round(170.0F * h));

      for (byte b = -1; b <= 1; b += 2) {
         double d5 = 0.45 - 0.3 * g + f3;
         double d6 = b * Math.cos(d5);
         double d7 = -Math.sin(d5);
         double d8 = b * 0.1 * f2;
         double d9 = 1.32 * f2;
         double d10 = -0.16 * f2;
         if (projectWingPoint(arg2, arg3, d, d8, d9, d10, d3, d4, this.scratchPointA)) {
            for (int i5 = 0; i5 < WING_OUTLINE.length; i5++) {
               double d11 = WING_OUTLINE[i5][0] * d2;
               double d12 = WING_OUTLINE[i5][1] * d2;
               this.wingVisible[i5] = projectWingPoint(arg2, arg3, d, d8 + d6 * d11, d9 + d12, d10 + d7 * d11, d3, d4, this.wingPoints[i5]);
            }

            for (int i6 = 0; i6 + 1 < WING_OUTLINE.length; i6++) {
               if (this.wingVisible[i6] && this.wingVisible[i6 + 1]) {
                  float[] fs2 = this.wingPoints[i6];
                  float[] fs = this.wingPoints[i6 + 1];
                  Draw2D.quad(arg, this.scratchPointA[0], this.scratchPointA[1], i2, fs2[0], fs2[1], i3, fs[0], fs[1], i3, fs[0], fs[1], i3);
               }
            }

            Draw2D.additive(true);

            for (int i7 = 0; i7 + 1 < WING_OUTLINE.length; i7++) {
               if (this.wingVisible[i7] && this.wingVisible[i7 + 1]) {
                  Draw2D.line(arg, this.wingPoints[i7][0], this.wingPoints[i7][1], this.wingPoints[i7 + 1][0], this.wingPoints[i7 + 1][1], 0.9F, i4);
               }
            }

            Draw2D.additive(false);
         }
      }
   }

   private static boolean projectWingPoint(CameraProjection arg, SoulState arg2, double d, double e, double f, double g, double h, double i, float[] fs) {
      return arg.project(arg2.x + e * h + g * i, d + f, arg2.z - e * i + g * h, fs);
   }

   private void drawHalo(GuiGraphics arg, CameraProjection arg2, SoulState arg3, double d, float f, int i, int j) {
      float f2 = arg2.unitsPerBlock(arg3.x, d, arg3.z);
      if (!(f2 <= 0.0F)) {
         double d2 = 0.3 * arg3.scale;
         float f3 = Math.max(0.8F, Math.min(2.4F, f2 * 0.025F));
         byte b = 28;
         boolean flag = arg2.project(arg3.x + d2, d, arg3.z, this.scratchPointA);

         for (int i2 = 1; i2 <= b; i2++) {
            double d3 = (float) (Math.PI * 2) * i2 / b;
            boolean flag2 = arg2.project(
               arg3.x + Math.cos(d3) * d2, d + Math.sin(d3 * 2.0 + this.time) * 0.01, arg3.z + Math.sin(d3) * d2, this.scratchPointB
            );
            if (flag && flag2) {
               Draw2D.softLine(arg, this.scratchPointA[0], this.scratchPointA[1], this.scratchPointB[0], this.scratchPointB[1], f3, f3 * 3.0F, Colors.withAlpha(i, Math.round(90.0F * f)));
               Draw2D.line(arg, this.scratchPointA[0], this.scratchPointA[1], this.scratchPointB[0], this.scratchPointB[1], f3 * 0.6F, Colors.withAlpha(Colors.lerp(j, -1, 0.6F), Math.round(230.0F * f)));
            }

            this.scratchPointA[0] = this.scratchPointB[0];
            this.scratchPointA[1] = this.scratchPointB[1];
            flag = flag2;
         }
      }
   }

   private void drawWisps(GuiGraphics arg, CameraProjection arg2, SoulState arg3, double d, float f, int i, int j, float g) {
      float f2 = arg2.unitsPerBlock(arg3.x, d + 1.0, arg3.z);
      if (!(f2 <= 0.0F)) {
         float f3 = Math.max(0.7F, Math.min(2.0F, f2 * 0.02F));
         byte b = 30;

         for (int i2 = 0; i2 < 2; i2++) {
            float f4 = i2 * (float) Math.PI;
            boolean flag = false;

            for (int i3 = 0; i3 <= b; i3++) {
               float f5 = (float)i3 / b;
               double d2 = -0.2 + f5 * 2.4 * arg3.scale;
               double d3 = (0.25 + Math.sin(f5 * Math.PI) * 0.55) * arg3.scale;
               double d4 = f5 * (float) (Math.PI * 2) * 1.6 + this.time * 2.4F + f4;
               boolean flag2 = arg2.project(arg3.x + Math.cos(d4) * d3, d + d2, arg3.z + Math.sin(d4) * d3, this.scratchPointB);
               if (flag && flag2) {
                  float f6 = f * (float)Math.sin(f5 * Math.PI) * Math.min(1.0F, g * 4.0F);
                  Draw2D.softLine(
                     arg,
                     this.scratchPointA[0],
                     this.scratchPointA[1],
                     this.scratchPointB[0],
                     this.scratchPointB[1],
                     f3,
                     f3 * 3.5F,
                     Colors.withAlpha(Colors.lerp(i, j, f5), Math.round(80.0F * f6))
                  );
                  Draw2D.line(
                     arg, this.scratchPointA[0], this.scratchPointA[1], this.scratchPointB[0], this.scratchPointB[1], f3 * 0.5F, Colors.withAlpha(Colors.lerp(i, -1, 0.5F), Math.round(200.0F * f6))
                  );
               }

               this.scratchPointA[0] = this.scratchPointB[0];
               this.scratchPointA[1] = this.scratchPointB[1];
               flag = flag2;
            }
         }
      }
   }

   private void drawSparkles(GuiGraphics arg, CameraProjection arg2, SoulState arg3, double d, float f, int i, int j) {
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      float f2 = arg2.unitsPerBlock(arg3.x, d + 1.0, arg3.z);
      if (gpuTextureView != null && !(f2 <= 0.0F)) {
         byte b = 14;

         for (int i2 = 0; i2 < b; i2++) {
            float f3 = (float)Math.abs(Math.sin(i2 * 12.9898 + arg3.seed) * 43758.5453) % 1.0F;
            float f4 = i2 * 2.399F + arg3.seed;
            float f5 = (f3 + arg3.age * (0.25F + 0.2F * f3)) % 1.0F;
            double d2 = (0.35 + 0.4 * f3) * arg3.scale;
            double d3 = d - 0.3 + f5 * 2.8 * arg3.scale;
            if (arg2.project(arg3.x + Math.cos(f4 + f5 * 2.0F) * d2, d3, arg3.z + Math.sin(f4 + f5 * 2.0F) * d2, this.scratchPointA)) {
               float f6 = f * (float)Math.sin(f5 * Math.PI);
               float f7 = Math.min(10.0F, Math.max(2.0F, f2 * 0.07F));
               Draw2D.sprite(arg, gpuTextureView, this.scratchPointA[0], this.scratchPointA[1], f7 * 3.0F, Colors.withAlpha(i, Math.round(70.0F * f6)));
               Draw2D.sprite(arg, gpuTextureView, this.scratchPointA[0], this.scratchPointA[1], f7, Colors.withAlpha(Colors.lerp(j, -1, 0.6F), Math.round(220.0F * f6)));
            }
         }
      }
   }
}
