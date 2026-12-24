package jldlc.internal;

import java.util.Random;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class SilentAimController {
   private final Random random = new Random();
   private double turnCap = 110.0;
   private double yawCarry;
   private double pitchCarry;
   private Object target;
   private double curveBias;

   public void cap(double d) {
      this.turnCap = d;
   }

   public double cap() {
      return this.turnCap;
   }

   public void reset() {
      this.yawCarry = 0.0;
      this.pitchCarry = 0.0;
      this.target = null;
   }

   public double error(LocalPlayer arg, Vec3 arg2) {
      Vec3 vec = arg2.subtract(arg.getEyePosition());
      double d = AimAngleMath.yawTo(vec.x, vec.z);
      double d2 = AimAngleMath.pitchTo(vec.y, Math.sqrt(vec.x * vec.x + vec.z * vec.z));
      return Math.hypot(Mth.wrapDegrees(d - arg.getYRot()), d2 - arg.getXRot());
   }

   public void aim(Minecraft arg, LocalPlayer arg2, Object object, Vec3 arg3) {
      if (arg3 != null && object != null) {
         if (object != this.target) {
            this.target = object;
            this.curveBias = (this.random.nextDouble() - 0.5) * 0.3;
         }

         Vec3 vec = arg3.subtract(arg2.getEyePosition());
         double d = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
         double d2 = Mth.wrapDegrees(AimAngleMath.yawTo(vec.x, vec.z) - arg2.getYRot());
         double d3 = AimAngleMath.pitchTo(vec.y, d) - arg2.getXRot();
         double d4 = Math.hypot(d2, d3);
         if (!(d4 < 0.25)) {
            double d5;
            if (d4 <= 6.0) {
               d5 = d4;
            } else if (d4 <= this.turnCap) {
               d5 = d4 * (0.985 + this.random.nextDouble() * 0.015);
            } else {
               d5 = this.turnCap * (0.92 + this.random.nextDouble() * 0.08);
            }

            double d6 = d5 / d4;
            double d7 = d2 * d6;
            double d8 = d3 * d6;
            if (d4 > 8.0) {
               double d9 = this.curveBias * (1.0 - Math.min(1.0, d5 / d4));
               d7 += -d3 * d6 * d9;
               d8 += d2 * d6 * d9;
            }

            this.applyTurn(arg, arg2, d7, d8);
         }
      } else {
         this.target = null;
      }
   }

   private void applyTurn(Minecraft arg, LocalPlayer arg2, double d, double e) {
      double d2 = TrainingCoordinator.unit(arg);
      if (!(d2 <= 0.0)) {
         this.yawCarry += d / d2;
         this.pitchCarry += e / d2;
         long l = Math.round(this.yawCarry);
         long l2 = Math.round(this.pitchCarry);
         this.yawCarry -= l;
         this.pitchCarry -= l2;
         if (l != 0L || l2 != 0L) {
            float f = arg2.yRotO;
            float f2 = arg2.xRotO;
            double d3 = d2 / 0.15;
            arg2.turn(l * d3, l2 * d3);
            arg2.yRotO = f;
            arg2.xRotO = f2;
         }
      }
   }
}
