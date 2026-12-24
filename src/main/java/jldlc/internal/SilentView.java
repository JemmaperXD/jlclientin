package jldlc.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class SilentView {
   public static final SilentView INSTANCE = new SilentView();
   private static final int pue = 5;
   private static final float puf = 40.0F;
   private boolean hasTarget;
   private float targetYaw;
   private float targetPitch;
   private boolean holding;
   private boolean returning;
   private int returnTicks;
   private int returnDuration = 5;
   private float releaseYaw;
   private float releasePitch;
   private Object owner;
   private boolean applied;
   private float realYaw;
   private float realPitch;
   private float yBob;
   private float xBob;
   private boolean keysRemapped;
   private float puw;
   private float pux;

   private SilentView() {
   }

   public void set(Object object, float f, float g) {
      this.owner = object;
      this.hasTarget = true;
      this.targetYaw = f;
      this.targetPitch = Mth.clamp(g, -90.0F, 90.0F);
      this.holding = true;
      this.returning = false;
   }

   public boolean ownedBy(Object object) {
      return this.owner == object && (this.holding || this.returning);
   }

   public boolean engaged() {
      return this.holding || this.returning;
   }

   public void release(LocalPlayer arg) {
      if (this.hasTarget && (this.holding || this.returning)) {
         if (!this.returning) {
            this.releaseYaw = this.targetYaw;
            this.releasePitch = this.targetPitch;
            this.returnTicks = 0;
            this.returning = true;
            this.holding = false;
            float f = arg == null
               ? 0.0F
               : (float)Math.hypot(Math.abs(Mth.wrapDegrees(this.releaseYaw - arg.getYRot())), Math.abs(this.releasePitch - arg.getXRot()));
            this.returnDuration = Mth.clamp(Math.round(1.875F * f / 40.0F), 5, 14);
         }
      } else {
         this.reset();
      }
   }

   public void reset() {
      this.hasTarget = false;
      this.holding = false;
      this.returning = false;
      this.returnTicks = 0;
      this.owner = null;
   }

   public float cameraYaw(LocalPlayer arg) {
      return this.applied ? this.realYaw : arg.getYRot();
   }

   public float cameraPitch(LocalPlayer arg) {
      return this.applied ? this.realPitch : arg.getXRot();
   }

   public void begin(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null && !this.applied) {
         float f = player.getYRot();
         float f2 = player.getXRot();
         float f3;
         float f4;
         if (this.returning) {
            this.returnTicks++;
            if (this.returnTicks >= this.returnDuration) {
               this.reset();
               return;
            }

            float f5 = (float)this.returnTicks / this.returnDuration;
            float f6 = f5 * f5 * f5 * (6.0F * f5 * f5 - 15.0F * f5 + 10.0F);
            f3 = this.releaseYaw + Mth.wrapDegrees(f - this.releaseYaw) * f6;
            f4 = Mth.lerp(f6, this.releasePitch, f2);
         } else {
            if (!this.holding || !this.hasTarget) {
               return;
            }

            f3 = this.targetYaw;
            f4 = this.targetPitch;
         }

         float[] fs = MouseSensitivityGrid.apply(f, f2, f3, f4);
         this.realYaw = f;
         this.realPitch = f2;
         this.yBob = player.yBob;
         this.xBob = player.xBob;
         this.applied = true;
         player.setYRot(fs[0]);
         player.setXRot(fs[1]);
      }
   }

   public void end(Minecraft arg) {
      LocalPlayer player = arg.player;
      this.restoreKeys(arg);
      if (this.applied) {
         this.applied = false;
         if (player != null) {
            player.setYRot(this.realYaw);
            player.setXRot(this.realPitch);
            player.yRotO = this.realYaw;
            player.xRotO = this.realPitch;
            player.yBobO = this.yBob;
            player.xBobO = this.xBob;
            player.yBob = this.yBob + (this.realYaw - this.yBob) * 0.5F;
            player.xBob = this.xBob + (this.realPitch - this.xBob) * 0.5F;
         }
      }
   }

   public void remapHumanKeys(Minecraft arg, float f, float g) {
      Options options = arg.options;
      float f2 = (KeyCodes.isPhysicallyDown(arg, options.keyUp) ? 1.0F : 0.0F) - (KeyCodes.isPhysicallyDown(arg, options.keyDown) ? 1.0F : 0.0F);
      float f3 = (KeyCodes.isPhysicallyDown(arg, options.keyLeft) ? 1.0F : 0.0F) - (KeyCodes.isPhysicallyDown(arg, options.keyRight) ? 1.0F : 0.0F);
      if (f2 == 0.0F && f3 == 0.0F) {
         this.puw = 0.0F;
         this.pux = 0.0F;
      } else if (Math.abs(Mth.wrapDegrees(g - f)) <= 12.0F) {
         this.puw = 0.0F;
         this.pux = 0.0F;
      } else {
         double d = Mth.wrapDegrees(Math.toDegrees(inputDirection(f, f2, f3)));
         float f4 = 0.0F;
         float f5 = 0.0F;
         float f6 = Float.MAX_VALUE;

         for (float f7 = -1.0F; f7 <= 1.0F; f7++) {
            for (float f8 = -1.0F; f8 <= 1.0F; f8++) {
               if (f7 != 0.0F || f8 != 0.0F) {
                  double d2 = Mth.wrapDegrees(Math.toDegrees(inputDirection(g, f7, f8)));
                  float f9 = Math.abs(Mth.wrapDegrees((float)(d - d2)));
                  if (f9 < f6) {
                     f6 = f9;
                     f4 = f7;
                     f5 = f8;
                  }
               }
            }
         }

         if (this.puw != 0.0F || this.pux != 0.0F) {
            double d3 = Mth.wrapDegrees(Math.toDegrees(inputDirection(g, this.puw, this.pux)));
            float f10 = Math.abs(Mth.wrapDegrees((float)(d - d3)));
            if (f10 <= f6 + 18.0F) {
               f4 = this.puw;
               f5 = this.pux;
            }
         }

         this.puw = f4;
         this.pux = f5;
         options.keyUp.setDown(f4 > 0.0F);
         options.keyDown.setDown(f4 < 0.0F);
         options.keyLeft.setDown(f5 > 0.0F);
         options.keyRight.setDown(f5 < 0.0F);
         this.keysRemapped = true;
      }
   }

   private void restoreKeys(Minecraft arg) {
      if (this.keysRemapped && arg.options != null) {
         this.keysRemapped = false;
         Options options = arg.options;
         options.keyUp.setDown(KeyCodes.isPhysicallyDown(arg, options.keyUp));
         options.keyDown.setDown(KeyCodes.isPhysicallyDown(arg, options.keyDown));
         options.keyLeft.setDown(KeyCodes.isPhysicallyDown(arg, options.keyLeft));
         options.keyRight.setDown(KeyCodes.isPhysicallyDown(arg, options.keyRight));
      }
   }

   public static double inputDirection(float f, float g, float h) {
      float f2 = g < 0.0F ? f + 180.0F : f;
      float f3 = g < 0.0F ? -0.5F : (g > 0.0F ? 0.5F : 1.0F);
      float f4 = h > 0.0F ? -90.0F * f3 : (h < 0.0F ? 90.0F * f3 : 0.0F);
      return Math.toRadians(f2 + f4);
   }
}
