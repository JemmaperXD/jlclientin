package jldlc.modules.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.FootstepSplash;
import jldlc.internal.FootprintState;
import jldlc.internal.WeatherRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class WetGround extends Module {
   private static final int sgt = 32;
   private static final float sgu = (float) (Math.PI / 180.0);
   private final NumberSetting wetness = this.add(new NumberSetting("Мокрость", 0.7, 0.0, 1.0, 0.01).percent());
   private final NumberSetting puddles = this.add(new NumberSetting("Лужи", 0.5, 0.0, 1.0, 0.01).percent());
   private final NumberSetting reflections = this.add(new NumberSetting("Отражения", 1.0, 0.0, 1.0, 0.05).percent());
   private final NumberSetting darkening = this.add(new NumberSetting("Затемнение", 0.55, 0.0, 1.0, 0.05).percent());
   private final NumberSetting drops = this.add(new NumberSetting("Капли", 0.0, 0.0, 1.0, 0.05).percent());
   private final BoolSetting footprints = this.add(new BoolSetting("Следы", true));
   private final NumberSetting footprintSeconds = this.add(new NumberSetting("Время следов", 20.0, 5.0, 60.0, 1.0).suffix("с"));
   private final BoolSetting onlyUnderSky = this.add(new BoolSetting("Только под небом", true));
   private final EnumSetting quality = this.add(new EnumSetting("Качество", "Высокое", "Низкое", "Среднее", "Высокое"));
   private final ArrayDeque<FootstepSplash> splashes = new ArrayDeque<>();
   private final Map<UUID, FootprintState> footprintStates = new HashMap<>();
   private final int[] heights = new int[16384];
   private final MutableBlockPos mutablePos = new MutableBlockPos();
   private final Matrix4f cameraRotation = new Matrix4f();
   private final Matrix4f cameraRotationInv = new Matrix4f();
   private boolean heightsReady;
   private int heightsX;
   private int heightsZ;
   private int heightsAge;
   private long lastRenderTime;
   private float animTime;

   public WetGround() {
      super(
         "WetGround",
         "Wet ground after rain: puddles with reflections, ripples and footprints",
         Category.RENDER
      );
      this.footprintSeconds.visibleWhen(this.footprints::get);
   }

   @Override
   protected void onEnable() {
      this.heightsReady = false;
      this.heightsAge = 0;
      this.lastRenderTime = 0L;
      this.splashes.clear();
      this.footprintStates.clear();
   }

   @Override
   protected void onDisable() {
      WeatherRenderer.release();
      this.splashes.clear();
      this.footprintStates.clear();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.heightsAge++;
      ClientLevel world = arg.level;
      if (world != null && arg.player != null) {
         long l = System.nanoTime();
         long l2 = (long)(this.footprintSeconds.get() * 1.0E9);

         while (!this.splashes.isEmpty() && l - this.splashes.peekFirst().at > l2) {
            this.splashes.pollFirst();
         }

         if (!this.footprints.get()) {
            this.splashes.clear();
            this.footprintStates.clear();
         } else {
            HashMap map = new HashMap();

            for (Player player : world.players()) {
               if (!player.isSpectator() && !(player.distanceToSqr(arg.player) > 2304.0)) {
                  map.put(player.getUUID(), Boolean.TRUE);
                  this.updateFootprints(player, l, player == arg.player ? 1.0F : 0.8F);
               }
            }

            this.footprintStates.keySet().removeIf(uUID -> !map.containsKey(uUID));
         }
      }
   }

   private void updateFootprints(Player arg, long l, float f) {
      FootprintState sgk2 = this.footprintStates.computeIfAbsent(arg.getUUID(), uUID -> new FootprintState());
      double d = arg.getX();
      double d2 = arg.getZ();
      boolean flag = arg.onGround();
      if (!sgk2.initialized) {
         sgk2.initialized = true;
         sgk2.lastX = d;
         sgk2.lastZ = d2;
         sgk2.wasOnGround = flag;
      } else {
         double d3 = d - sgk2.lastX;
         double d4 = d2 - sgk2.lastZ;
         double d5 = Math.sqrt(d3 * d3 + d4 * d4);
         if (d5 > 6.0) {
            sgk2.lastX = d;
            sgk2.lastZ = d2;
            sgk2.wasOnGround = flag;
         } else {
            if (flag && !sgk2.wasOnGround) {
               float f5 = arg.getYRot() * (float) (Math.PI / 180.0);
               float f2 = (float)(-Math.sin(f5));
               float f6 = (float)Math.cos(f5);
               this.addSplash(d, arg.getY(), d2, f2, f6, 1.0F, l, f);
               this.addSplash(d, arg.getY(), d2, f2, f6, -1.0F, l, f);
               sgk2.lastX = d;
               sgk2.lastZ = d2;
            } else if (flag) {
               double d6 = arg.isShiftKeyDown() ? 0.42 : (arg.isSprinting() ? 0.85 : 0.62);
               if (d5 >= d6) {
                  float f3 = (float)(d3 / d5);
                  float f4 = (float)(d4 / d5);
                  sgk2.footSide = -sgk2.footSide;
                  this.addSplash(d, arg.getY(), d2, f3, f4, sgk2.footSide, l, f);
                  sgk2.lastX = d;
                  sgk2.lastZ = d2;
               }
            } else {
               sgk2.lastX = d;
               sgk2.lastZ = d2;
            }

            sgk2.wasOnGround = flag;
         }
      }
   }

   private void addSplash(double d, double e, double f, float g, float h, float i, long l, float j) {
      double d2 = -h * i * 0.14;
      double d3 = g * i * 0.14;
      this.splashes.addLast(new FootstepSplash(d + d2, e, f + d3, g, h, i, l, j));

      while (this.splashes.size() > 32) {
         this.splashes.pollFirst();
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      ClientLevel world = arg.level;
      Camera camera = arg.gameRenderer.getMainCamera();
      if (world != null && arg.player != null && camera.isInitialized() && camera.getFluidInCamera() == FogType.NONE) {
         long l = System.nanoTime();
         float f = this.lastRenderTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastRenderTime) / 1.0E9F);
         this.lastRenderTime = l;
         this.animTime = (this.animTime + f) % 3600.0F;
         float f2 = arg.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         Vec3 vec = camera.position();
         int i = (int)Math.floor(vec.x);
         int i2 = (int)Math.floor(vec.y);
         int i3 = (int)Math.floor(vec.z);
         byte b = 64;
         if (!this.heightsReady || Math.abs(i - (this.heightsX + b)) > 24 || Math.abs(i3 - (this.heightsZ + b)) > 24 || this.heightsAge >= 40) {
            this.refreshHeights(world, i - b, i3 - b);
         }

         String text = this.quality.get();

         byte b2 = switch (text) {
            case "Низкое" -> 16;
            case "Среднее" -> 28;
            default -> 40;
         };
         EnvironmentAttributeProbe environmentAttributeInterpolator = camera.attributeProbe();
         float f9 = world.getRainLevel(f2);
         float[] fs = new float[]{0.0F, 1.0F, 0.0F, 0.0F};
         float[] fs2 = new float[]{1.0F, 1.0F, 1.0F};
         float[] fs3 = new float[]{0.5F, 0.65F, 0.9F};
         if (world.dimensionType().skybox() == Skybox.OVERWORLD) {
            float f3 = Math.max(0.0F, 1.0F - 0.85F * f9);
            float f4 = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.SUN_ANGLE, f2) * (float) (Math.PI / 180.0);
            float f5 = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.MOON_ANGLE, f2) * (float) (Math.PI / 180.0);
            float f6 = (float)Math.cos(f4);
            float f7 = (float)Math.cos(f5);
            if (f6 > -0.05F) {
               float f8 = smoothstep(0.0F, 0.4F, f6);
               fs = new float[]{(float)(-Math.sin(f4)), f6, 0.0F, smoothstep(-0.05F, 0.12F, f6) * f3};
               fs2 = new float[]{1.0F, 0.62F + 0.35F * f8, 0.38F + 0.52F * f8};
            } else {
               fs = new float[]{(float)(-Math.sin(f5)), f7, 0.0F, smoothstep(-0.05F, 0.15F, f7) * f3 * 0.35F};
               fs2 = new float[]{0.6F, 0.7F, 1.0F};
            }

            int i6 = (Integer)environmentAttributeInterpolator.getValue(EnvironmentAttributes.SKY_COLOR, f2);
            fs3 = new float[]{(i6 >> 16 & 0xFF) / 255.0F, (i6 >> 8 & 0xFF) / 255.0F, (i6 & 0xFF) / 255.0F};
         }

         float f10 = Math.max((float)this.drops.get(), f9);
         float f11 = Math.min(arg.options.getEffectiveRenderDistance() * 16.0F, 200.0F);
         this.cameraRotation.rotation(camera.rotation());
         this.cameraRotationInv.rotation(camera.rotation().conjugate(new Quaternionf()));
         ArrayList list = new ArrayList<>(this.splashes);
         float f12 = (float)this.footprintSeconds.get();
         float[] fs5 = fs;
         float[] fs6 = fs2;
         float[] fs4 = fs3;
         boolean flag = this.onlyUnderSky.get();
         boolean flag2 = this.heightsReady;
         int i4 = this.heightsX - i;
         int i5 = this.heightsZ - i3;
         WeatherRenderer.draw(std140Builder -> {
            std140Builder.putMat4f(this.cameraRotation);
            std140Builder.putMat4f(this.cameraRotationInv);
            std140Builder.putVec4(Math.floorMod(i, 4096), i2, Math.floorMod(i3, 4096), this.animTime);
            std140Builder.putVec4((float)(vec.x - i), (float)(vec.y - i2), (float)(vec.z - i3), f10);
            std140Builder.putVec4((float)this.wetness.get(), (float)this.puddles.get(), (float)this.reflections.get(), (float)this.darkening.get());
            std140Builder.putVec4(fs5[0], fs5[1], fs5[2], fs5[3]);
            std140Builder.putVec4(fs6[0], fs6[1], fs6[2], 0.0F);
            std140Builder.putVec4(fs4[0], fs4[1], fs4[2], flag ? 1.0F : 0.0F);
            std140Builder.putVec4(i4, i5, 128.0F, flag2 ? 1.0F : 0.0F);
            std140Builder.putVec4(b2, f11, list.size(), f12);
            this.writeSplashes(std140Builder, list, vec, l);
         });
      } else {
         this.lastRenderTime = 0L;
      }
   }

   private void writeSplashes(Std140Builder std140Builder, List<FootstepSplash> list, Vec3 arg, long l) {
      float f = 0.0F;
      float f2 = 0.0F;
      float f3 = 0.0F;

      for (FootstepSplash sfz2 : list) {
         f += (float)(sfz2.x - arg.x);
         f2 += (float)(sfz2.y - arg.y);
         f3 += (float)(sfz2.z - arg.z);
      }

      int i = Math.max(1, list.size());
      f /= i;
      f2 /= i;
      f3 /= i;
      float f7 = 0.0F;

      for (FootstepSplash sfz3 : list) {
         float f4 = (float)(sfz3.x - arg.x) - f;
         float f5 = (float)(sfz3.y - arg.y) - f2;
         float f6 = (float)(sfz3.z - arg.z) - f3;
         f7 = Math.max(f7, (float)Math.sqrt(f4 * f4 + f5 * f5 + f6 * f6));
      }

      std140Builder.putVec4(f, f2, f3, list.isEmpty() ? 0.0F : f7 + 2.5F);

      for (int i2 = 0; i2 < 32; i2++) {
         if (i2 < list.size()) {
            FootstepSplash sfz4 = (FootstepSplash)list.get(list.size() - 1 - i2);
            std140Builder.putVec4(
               (float)(sfz4.x - arg.x), (float)(sfz4.y - arg.y), (float)(sfz4.z - arg.z), (float)(l - sfz4.at) / 1.0E9F
            );
         } else {
            std140Builder.putVec4(0.0F, -1000.0F, 0.0F, 1000.0F);
         }
      }

      for (int i3 = 0; i3 < 32; i3++) {
         if (i3 < list.size()) {
            FootstepSplash sfz5 = (FootstepSplash)list.get(list.size() - 1 - i3);
            std140Builder.putVec4(sfz5.fx, sfz5.fz, sfz5.side, sfz5.strength);
         } else {
            std140Builder.putVec4(0.0F, 1.0F, 1.0F, 0.0F);
         }
      }
   }

   private void refreshHeights(ClientLevel arg, int i, int j) {
      short s = 128;

      for (int i2 = 0; i2 < s; i2++) {
         for (int i3 = 0; i3 < s; i3++) {
            int i4 = arg.getHeight(Types.MOTION_BLOCKING, i + i3, j + i2);
            int i5 = Math.max(0, Math.min(65535, i4 + 64));
            boolean flag = !arg.getFluidState(this.mutablePos.set(i + i3, i4 - 1, j + i2)).isEmpty();
            this.heights[i2 * s + i3] = 0xFF000000 | (i5 & 0xFF) << 16 | (i5 >> 8 & 0xFF) << 8 | (flag ? 255 : 0);
         }
      }

      WeatherRenderer.uploadHeights(this.heights);
      this.heightsX = i;
      this.heightsZ = j;
      this.heightsAge = 0;
      this.heightsReady = true;
   }

   private static float smoothstep(float f, float g, float h) {
      float f2 = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
      return f2 * f2 * (3.0F - 2.0F * f2);
   }
}
