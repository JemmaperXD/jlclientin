package jldlc.modules.render;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.MotionBlurRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Arrays;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class MotionBlur extends Module {
   private static final float BASE_BLUR = 0.045F;
   private static final float rix = 0.16F;
   private static final long MAX_FRAME_GAP_NANOS = 250000000L;
   private final NumberSetting strengthSetting = this.add(new NumberSetting("Сила", 0.5, 0.05, 1.0, 0.05).percent());
   private final NumberSetting smoothnessSetting = this.add(new NumberSetting("Плавность", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting motionAmountSetting = this.add(new NumberSetting("От движения", 0.5, 0.0, 1.0, 0.05).percent());
   private final EnumSetting qualitySetting = this.add(new EnumSetting("Качество", "Высокое", "Низкое", "Среднее", "Высокое", "Ультра"));
   private static float turnSpeedDeg;
   private final Quaternionf lastRotation = new Quaternionf();
   private final Quaternionf deltaRotation = new Quaternionf();
   private final Quaternionf blurredRotation = new Quaternionf();
   private final Matrix4f currentRotationMatrix = new Matrix4f();
   private final Matrix4f prevRotationMatrix = new Matrix4f();
   private final float[] rjj = new float[3];
   private final float[] rjk = new float[3];
   private final float[] rjl = new float[3];
   private final float[] rjm = new float[3];
   private Vec3 lastCameraPos;
   private ClientLevel lastLevel;
   private long lastNanoTime;
   private float prevFrameTime;
   private float avgFrameTime;
   private float hitchCarryTime;

   public MotionBlur() {
      super("MotionBlur", "Smooth motion blur, hand and HUD stay sharp", Category.RENDER);
   }

   public static float turnSpeed() {
      return turnSpeedDeg;
   }

   @Override
   protected void onEnable() {
      this.resetState();
   }

   @Override
   protected void onDisable() {
      MotionBlurRenderer.release();
      this.resetState();
   }

   private void resetState() {
      this.lastCameraPos = null;
      this.lastLevel = null;
      this.lastNanoTime = 0L;
      this.prevFrameTime = 0.0F;
      this.avgFrameTime = 0.0F;
      this.hitchCarryTime = 0.0F;
      Arrays.fill(this.rjj, 0.0F);
      Arrays.fill(this.rjk, 0.0F);
      Arrays.fill(this.rjl, 0.0F);
      Arrays.fill(this.rjm, 0.0F);
      turnSpeedDeg = 0.0F;
   }

   @Override
   public void onWorldRenderLate(Minecraft arg) {
      Camera camera = arg.gameRenderer.getMainCamera();
      if (arg.level != null && camera.isInitialized()) {
         long l = System.nanoTime();
         Quaternionf quaternionf = camera.rotation();
         Vec3 vec = camera.position();
         if (this.lastCameraPos != null && this.lastLevel == arg.level && l - this.lastNanoTime <= 250000000L) {
            float f = (float)(l - this.lastNanoTime) / 1.0E9F;
            if (!(f < 1.0E-4F)) {
               this.lastNanoTime = l;
               float f2 = this.hitchCarryTime + (this.prevFrameTime > 0.0F ? this.prevFrameTime : f);
               boolean flag = this.hitchCarryTime < 0.1F && this.avgFrameTime > 0.0F && f > this.avgFrameTime * 2.5F + 0.004F;
               this.avgFrameTime = this.avgFrameTime == 0.0F ? f : this.avgFrameTime + (Math.min(f, this.avgFrameTime * 3.0F) - this.avgFrameTime) * 0.05F;
               this.prevFrameTime = f;
               if (flag) {
                  this.hitchCarryTime = f2;
               } else {
                  this.hitchCarryTime = 0.0F;
                  this.updateMotion(quaternionf, vec, f2);
               }

               float f3 = 0.045F * (float)this.strengthSetting.get();
               float f4 = this.rjk[0] * f3;
               float f5 = this.rjk[1] * f3;
               float f6 = this.rjk[2] * f3;
               float f7 = (float)Math.sqrt(f4 * f4 + f5 * f5 + f6 * f6);
               turnSpeedDeg = (float)Math.toDegrees(f7 / f3);
               float f8 = f3 * (float)this.motionAmountSetting.get();
               float f9 = this.rjm[0] * f8;
               float f10 = this.rjm[1] * f8;
               float f11 = this.rjm[2] * f8;
               if (!(f7 < 2.5E-4F) || !(f9 * f9 + f10 * f10 + f11 * f11 < 2.5E-7F)) {
                  if (f7 > 1.0E-7F) {
                     this.blurredRotation.rotationAxis(-f7, f4, f5, f6).mul(quaternionf);
                  } else {
                     this.blurredRotation.set(quaternionf);
                  }

                  this.currentRotationMatrix.rotation(quaternionf);
                  this.prevRotationMatrix.rotation(this.blurredRotation.conjugate());
                  String text = this.qualitySetting.get();
                  byte b;
                  float f12;
                  switch (text) {
                     case "Низкое":
                        b = 6;
                        f12 = 0.75F;
                        break;
                     case "Среднее":
                        b = 9;
                        f12 = 0.9F;
                        break;
                     case "Ультра":
                        b = 16;
                        f12 = 1.3F;
                        break;
                     default:
                        b = 12;
                        f12 = 1.1F;
                  }

                  MotionBlurRenderer.draw(this.currentRotationMatrix, this.prevRotationMatrix, f9, f10, f11, 0.16F, b, f12);
               }
            }
         } else {
            this.resetState();
            this.lastRotation.set(quaternionf);
            this.lastCameraPos = vec;
            this.lastLevel = arg.level;
            this.lastNanoTime = l;
         }
      } else {
         this.resetState();
      }
   }

   private void updateMotion(Quaternionf quaternionf, Vec3 arg, float f) {
      this.lastRotation.conjugate(this.deltaRotation);
      quaternionf.mul(this.deltaRotation, this.deltaRotation);
      if (this.deltaRotation.w < 0.0F) {
         this.deltaRotation.set(-this.deltaRotation.x, -this.deltaRotation.y, -this.deltaRotation.z, -this.deltaRotation.w);
      }

      float f2 = (float)Math.sqrt(this.deltaRotation.x * this.deltaRotation.x + this.deltaRotation.y * this.deltaRotation.y + this.deltaRotation.z * this.deltaRotation.z);
      float f3 = 2.0F * (float)Math.atan2(f2, this.deltaRotation.w);
      float f4 = (f2 > 1.0E-7F ? f3 / f2 : 2.0F) / f;
      double d = arg.distanceTo(this.lastCameraPos);
      float f5 = 1.0F - (float)Math.exp(-2.0F * f / (0.015F + 0.05F * (float)this.smoothnessSetting.get()));
      if (f3 < 2.2F) {
         emaUpdate(this.rjj, this.rjk, this.deltaRotation.x * f4, this.deltaRotation.y * f4, this.deltaRotation.z * f4, f5);
      }

      if (d / f > 80.0) {
         Arrays.fill(this.rjl, 0.0F);
         Arrays.fill(this.rjm, 0.0F);
      } else {
         emaUpdate(
            this.rjl,
            this.rjm,
            (float)(arg.x - this.lastCameraPos.x) / f,
            (float)(arg.y - this.lastCameraPos.y) / f,
            (float)(arg.z - this.lastCameraPos.z) / f,
            f5
         );
      }

      this.lastRotation.set(quaternionf);
      this.lastCameraPos = arg;
   }

   private static void emaUpdate(float[] fs, float[] gs, float f, float g, float h, float i) {
      fs[0] += (f - fs[0]) * i;
      fs[1] += (g - fs[1]) * i;
      fs[2] += (h - fs[2]) * i;
      gs[0] += (fs[0] - gs[0]) * i;
      gs[1] += (fs[1] - gs[1]) * i;
      gs[2] += (fs[2] - gs[2]) * i;
   }
}
