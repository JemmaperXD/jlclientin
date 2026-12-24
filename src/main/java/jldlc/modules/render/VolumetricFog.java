package jldlc.modules.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.internal.AmbientLightProbe;
import jldlc.internal.VanillaCloudHider;
import jldlc.internal.VolumetricFogRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Arrays;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class VolumetricFog extends Module {
   private static final int TRAIL_SAMPLES = 7;
   private static final float TRAIL_LIFETIME = 3.0F;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Цвет", "Snow"));
   private final NumberSetting densitySetting = this.add(new NumberSetting("Плотность", 0.45, 0.0, 1.0, 0.01).percent());
   private final NumberSetting transparencySetting = this.add(new NumberSetting("Прозрачность", 0.1, 0.0, 0.95, 0.01).percent());
   private final NumberSetting puffsSetting = this.add(new NumberSetting("Клубы", 0.7, 0.0, 1.0, 0.05).percent());
   private final NumberSetting brightnessSetting = this.add(new NumberSetting("Яркость", 1.0, 0.3, 2.0, 0.05).percent());
   private final NumberSetting heightFalloffSetting = this.add(new NumberSetting("Спад по высоте", 0.15, 0.0, 1.0, 0.05).percent());
   private final NumberSetting sizeSetting = this.add(new NumberSetting("Размер", 1.0, 0.4, 2.5, 0.05).percent());
   private final NumberSetting speedSetting = this.add(new NumberSetting("Скорость", 1.0, 0.0, 3.0, 0.1).unit("x"));
   private final NumberSetting swirlsSetting = this.add(new NumberSetting("Завихрения", 1.0, 0.0, 2.0, 0.05).percent());
   private final NumberSetting sunlightSetting = this.add(new NumberSetting("Свет солнца", 1.0, 0.0, 2.0, 0.05).percent());
   private final BoolSetting hideCloudsSetting = this.add(new BoolSetting("Скрыть облака", true));
   private final EnumSetting qualitySetting = this.add(new EnumSetting("Качество", "Среднее", "Низкое", "Среднее", "Высокое", "Ультра"));
   private final BoolSetting partingSetting = this.add(new BoolSetting("Расступается", true));
   private final double[] trailX = new double[7];
   private final double[] trailY = new double[7];
   private final double[] trailZ = new double[7];
   private final float[] trailVelX = new float[7];
   private final float[] trailVelY = new float[7];
   private final float[] trailVelZ = new float[7];
   private final long[] trailTimes = new long[7];
   private final Matrix4f rotationMatrix = new Matrix4f();
   private final Matrix4f prevRotationInverse = new Matrix4f();
   private final Quaternionf prevRotation = new Quaternionf();
   private Vec3 prevCameraPos;
   private long lastNanoTime;
   private float animTime;
   private double scrollX;
   private double scrollY;
   private double scrollZ;
   private double groundHeight = Double.NaN;
   private float smoothedSkyLight = -1.0F;
   private float smoothedBlockLight;
   private Vec3 lastEyePos;
   private Vec3 lastSamplePos;
   private double velX;
   private double velY;
   private double velZ;

   public VolumetricFog() {
      super("VolumetricFog", "Volumetric fog that curls around you", Category.RENDER);
   }

   @Override
   protected void onEnable() {
      this.resetState();
   }

   @Override
   protected void onDisable() {
      this.setCloudsHidden(false);
      VolumetricFogRenderer.release();
      this.resetState();
   }

   private void resetState() {
      this.lastNanoTime = 0L;
      this.prevCameraPos = null;
      this.groundHeight = Double.NaN;
      this.smoothedSkyLight = -1.0F;
      this.lastEyePos = null;
      this.lastSamplePos = null;
      this.velX = 0.0;
      this.velY = 0.0;
      this.velZ = 0.0;
      Arrays.fill(this.trailTimes, 0L);
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      LocalPlayer player = arg.player;
      ClientLevel world = arg.level;
      Camera camera = arg.gameRenderer.getMainCamera();
      this.setCloudsHidden(this.hideCloudsSetting.get());
      if (player != null && world != null && camera.isInitialized() && camera.getFluidInCamera() == FogType.NONE) {
         long l = System.nanoTime();
         float f = this.lastNanoTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F);
         this.lastNanoTime = l;
         float f2 = arg.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         float f3 = (float)this.speedSetting.get();
         this.animTime += f * f3;
         this.scrollX += f * f3 * 0.55;
         this.scrollY += f * f3 * 0.16;
         this.scrollZ += f * f3 * 0.32;
         Vec3 vec = player.getPosition(f2);
         int i = world.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(vec.x), (int)Math.floor(vec.z));
         double d = Math.min((double)i, vec.y) - 1.0;
         if (!Double.isNaN(this.groundHeight) && !(Math.abs(d - this.groundHeight) > 48.0)) {
            this.groundHeight = this.groundHeight + (d - this.groundHeight) * (1.0 - Math.exp(-f / 1.4));
         } else {
            this.groundHeight = d;
         }

         BlockPos pos = camera.blockPosition();
         float f4 = world.getBrightness(LightLayer.SKY, pos) / 15.0F;
         float f5 = world.getBrightness(LightLayer.BLOCK, pos) / 15.0F;
         if (this.smoothedSkyLight < 0.0F) {
            this.smoothedSkyLight = f4;
            this.smoothedBlockLight = f5;
         } else {
            float f6 = 1.0F - (float)Math.exp(-f / 0.8F);
            this.smoothedSkyLight = this.smoothedSkyLight + (f4 - this.smoothedSkyLight) * f6;
            this.smoothedBlockLight = this.smoothedBlockLight + (f5 - this.smoothedBlockLight) * f6;
         }

         this.updateTrail(vec.add(0.0, 0.9, 0.0), f, l);
         String text = this.qualitySetting.get();
         byte b;
         byte b2;
         byte b3;
         float f7;
         float f22;
         switch (text) {
            case "Низкое":
               f22 = 0.35F;
               b = 18;
               b2 = 3;
               b3 = 1;
               f7 = 48.0F;
               break;
            case "Среднее":
               f22 = 0.5F;
               b = 24;
               b2 = 4;
               b3 = 2;
               f7 = 64.0F;
               break;
            case "Ультра":
               f22 = 0.75F;
               b = 48;
               b2 = 5;
               b3 = 3;
               f7 = 110.0F;
               break;
            default:
               f22 = 0.5F;
               b = 32;
               b2 = 5;
               b3 = 2;
               f7 = 80.0F;
         }

         EnvironmentAttributeProbe environmentAttributeInterpolator = camera.attributeProbe();
         boolean flag = world.dimensionType().skybox() == Skybox.OVERWORLD;
         float[] fs = new float[]{0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F};
         float[] fs2 = new float[]{0.0F, 0.0F, 0.0F, 0.0F};
         if (flag) {
            float f8 = world.getRainLevel(f2);
            float f9 = world.getThunderLevel(f2);
            float f10 = Math.max(0.0F, 1.0F - 0.7F * f8 - 0.2F * f9);
            float f11 = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.SUN_ANGLE, f2) * (float) (Math.PI / 180.0);
            float f12 = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.MOON_ANGLE, f2) * (float) (Math.PI / 180.0);
            float f13 = (float)Math.cos(f11);
            float f14 = (float)Math.cos(f12);
            float f15 = smoothstep(-0.06F, 0.18F, f13) * f10 * 0.4F;
            float f16 = smoothstep(-0.06F, 0.2F, f14) * f10 * 0.16F;
            float f17 = (float)this.sunlightSetting.get();
            if (f15 >= f16) {
               float f18 = smoothstep(0.0F, 0.45F, f13);
               fs = new float[]{(float)(-Math.sin(f11)), f13, 0.0F, f15 * f17, 1.0F, 0.58F + 0.37F * f18, 0.32F + 0.54F * f18};
            } else {
               fs = new float[]{(float)(-Math.sin(f12)), f14, 0.0F, f16 * f17, 0.52F, 0.62F, 0.95F};
            }

            int i4 = (Integer)environmentAttributeInterpolator.getValue(EnvironmentAttributes.SKY_COLOR, f2);
            fs2 = new float[]{(i4 >> 16 & 0xFF) / 255.0F, (i4 >> 8 & 0xFF) / 255.0F, (i4 & 0xFF) / 255.0F, 0.3F};
         }

         float f23 = AmbientLightProbe.boost(arg);
         float f24 = Math.max(0.18F + 0.82F * this.smoothedSkyLight, f23);
         float f25 = this.smoothedBlockLight * 0.25F * (1.0F - 0.75F * this.smoothedSkyLight);
         float f26 = flag ? (0.13F + 0.55F * f23) * (1.0F - 0.8F * AmbientLightProbe.daylight(arg)) : 0.12F + 0.5F * f23;
         float f27 = (float)(0.005 * Math.pow(80.0, this.densitySetting.get()));
         float f28 = Math.max(128.0F, Math.min(1536.0F, arg.options.getEffectiveRenderDistance() * 24.0F));
         int i2 = this.colorSetting.color();
         int i3 = this.colorSetting.color2();
         Vec3 vec2 = camera.position();
         boolean flag2 = this.prevCameraPos != null && this.prevCameraPos.distanceToSqr(vec2) < 64.0;
         if (this.prevCameraPos == null) {
            this.prevRotation.set(camera.rotation());
            this.prevCameraPos = vec2;
         }

         this.rotationMatrix.rotation(camera.rotation());
         this.prevRotationInverse.rotation(this.prevRotation.conjugate(new Quaternionf()));
         float f29 = (float)(vec2.x - this.prevCameraPos.x);
         float f19 = (float)(vec2.y - this.prevCameraPos.y);
         float f20 = (float)(vec2.z - this.prevCameraPos.z);
         this.prevRotation.set(camera.rotation());
         this.prevCameraPos = vec2;
         float[] fs3 = fs;
         float[] fs4 = fs2;
         byte b4 = b;
         byte b5 = b2;
         byte b6 = b3;
         float f21 = f7;
         VolumetricFogRenderer.draw(f22, flag2, std140Builder -> {
            std140Builder.putMat4f(this.rotationMatrix);
            std140Builder.putMat4f(this.prevRotationInverse);
            std140Builder.putVec4(f29, f19, f20, f26);
            std140Builder.putVec4((float)vec2.x, (float)vec2.y, (float)vec2.z, f28);
            std140Builder.putVec4(fs3[0], fs3[1], fs3[2], fs3[3]);
            std140Builder.putVec4(fs3[4], fs3[5], fs3[6], 0.0F);
            std140Builder.putVec4(fs4[0], fs4[1], fs4[2], fs4[3]);
            std140Builder.putVec4(f25, f25 * 0.72F, f25 * 0.45F, f24);
            std140Builder.putVec4(red(i2), green(i2), blue(i2), (float)this.brightnessSetting.get());
            std140Builder.putVec4(red(i3), green(i3), blue(i3), (float)(1.0 - this.transparencySetting.get()));
            std140Builder.putVec4(f27, (float)this.groundHeight, (float)(this.heightFalloffSetting.get() * 0.05), (float)(1.0 / (7.0 * this.sizeSetting.get())));
            std140Builder.putVec4((float)this.scrollX, (float)this.scrollY, (float)this.scrollZ, this.animTime);
            std140Builder.putVec4((float)this.swirlsSetting.get(), 1.3F, 0.9F, (float)this.puffsSetting.get());
            std140Builder.putVec4(f21, b4, b5, b6);
            this.putTrailUniforms(std140Builder, l);
         });
      } else {
         this.lastNanoTime = 0L;
         this.prevCameraPos = null;
      }
   }

   private void setCloudsHidden(boolean bl) {
      VanillaCloudHider.hide(this, bl);
   }

   private void updateTrail(Vec3 arg, float f, long l) {
      if (this.lastEyePos != null && f > 0.0F) {
         double d = (arg.x - this.lastEyePos.x) / f;
         double d2 = (arg.y - this.lastEyePos.y) / f;
         double d3 = (arg.z - this.lastEyePos.z) / f;
         if (this.lastEyePos.distanceToSqr(arg) > 36.0) {
            Arrays.fill(this.trailTimes, 0L);
            this.lastSamplePos = null;
            d = 0.0;
            d2 = 0.0;
            d3 = 0.0;
         }

         double d4 = 1.0 - Math.exp(-f * 8.0);
         this.velX = this.velX + (d - this.velX) * d4;
         this.velY = this.velY + (d2 - this.velY) * d4;
         this.velZ = this.velZ + (d3 - this.velZ) * d4;
      }

      this.lastEyePos = arg;
      if (this.lastSamplePos == null || this.lastSamplePos.distanceToSqr(arg) > 0.64) {
         for (int i = 6; i > 0; i--) {
            this.trailX[i] = this.trailX[i - 1];
            this.trailY[i] = this.trailY[i - 1];
            this.trailZ[i] = this.trailZ[i - 1];
            this.trailVelX[i] = this.trailVelX[i - 1];
            this.trailVelY[i] = this.trailVelY[i - 1];
            this.trailVelZ[i] = this.trailVelZ[i - 1];
            this.trailTimes[i] = this.trailTimes[i - 1];
         }

         this.trailX[0] = arg.x;
         this.trailY[0] = arg.y;
         this.trailZ[0] = arg.z;
         this.trailVelX[0] = (float)this.velX;
         this.trailVelY[0] = (float)this.velY;
         this.trailVelZ[0] = (float)this.velZ;
         this.trailTimes[0] = l;
         this.lastSamplePos = arg;
      }
   }

   private void putTrailUniforms(Std140Builder std140Builder, long l) {
      float[][] fs = new float[8][4];
      float[][] fs2 = new float[8][4];
      if (this.partingSetting.get() && this.lastEyePos != null) {
         fs[0] = new float[]{(float)this.lastEyePos.x, (float)this.lastEyePos.y, (float)this.lastEyePos.z, 1.0F};
         fs2[0] = packVelocity((float)this.velX, (float)this.velY, (float)this.velZ, 1.25F);

         for (int i = 0; i < 7; i++) {
            if (this.trailTimes[i] != 0L) {
               float f = (float)(l - this.trailTimes[i]) / 1.0E9F;
               float f2 = (float)Math.sqrt(this.trailVelX[i] * this.trailVelX[i] + this.trailVelY[i] * this.trailVelY[i] + this.trailVelZ[i] * this.trailVelZ[i]);
               float f3 = 1.0F - f / 3.0F;
               if (!(f3 <= 0.0F) && !(f2 < 0.5F)) {
                  float f4 = f3 * f3 * Math.min(1.0F, f2 / 3.0F);
                  fs[i + 1] = new float[]{(float)this.trailX[i], (float)this.trailY[i], (float)this.trailZ[i], f4};
                  fs2[i + 1] = packVelocity(this.trailVelX[i], this.trailVelY[i], this.trailVelZ[i], 1.25F + f * 0.9F);
               }
            }
         }
      }

      float f5 = 0.0F;
      if (fs[0][3] > 0.0F) {
         for (int i2 = 0; i2 < 8; i2++) {
            if (!(fs[i2][3] <= 0.0F)) {
               float f6 = fs[i2][0] - fs[0][0];
               float f7 = fs[i2][1] - fs[0][1];
               float f8 = fs[i2][2] - fs[0][2];
               f5 = Math.max(f5, (float)Math.sqrt(f6 * f6 + f7 * f7 + f8 * f8) + fs2[i2][3] * 4.8F);
            }
         }
      }

      std140Builder.putVec4(fs[0][0], fs[0][1], fs[0][2], f5);

      for (float[] fs3 : fs) {
         std140Builder.putVec4(fs3[0], fs3[1], fs3[2], fs3[3]);
      }

      for (float[] fs4 : fs2) {
         std140Builder.putVec4(fs4[0], fs4[1], fs4[2], fs4[3]);
      }
   }

   private static float[] packVelocity(float f, float g, float h, float i) {
      float f2 = (float)Math.sqrt(f * f + g * g + h * h) / 5.0F;
      float f3 = f2 > 1.6F ? 1.6F / f2 : 1.0F;
      return new float[]{f / 5.0F * f3, g / 5.0F * f3, h / 5.0F * f3, i};
   }

   private static float smoothstep(float f, float g, float h) {
      float f2 = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
      return f2 * f2 * (3.0F - 2.0F * f2);
   }

   private static float red(int i) {
      return (i >> 16 & 0xFF) / 255.0F;
   }

   private static float green(int i) {
      return (i >> 8 & 0xFF) / 255.0F;
   }

   private static float blue(int i) {
      return (i & 0xFF) / 255.0F;
   }
}
