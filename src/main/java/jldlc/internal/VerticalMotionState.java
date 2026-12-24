package jldlc.internal;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class VerticalMotionState {
   double velocity;
   boolean ground;
   double fall;

   public VerticalMotionState() {
   }

   void copy(VerticalMotionState arg) {
      this.velocity = arg.velocity;
      this.ground = arg.ground;
      this.fall = arg.fall;
   }

   void receive(double d, boolean bl, float f, boolean bl2) {
      if (this.ground && !bl && d > 0.0) {
         this.velocity = Math.max((double)f, this.velocity);
      }

      if (d < 0.0 && !bl2) {
         this.fall -= d;
      }

      if (bl || d > 0.0 || bl2) {
         this.fall = 0.0;
      }

      this.ground = bl;
   }

   void tick(Entity arg, Level arg2, AABB arg3, double d) {
      if (Math.abs(this.velocity) < 0.003) {
         this.velocity = 0.0;
      }

      if (this.velocity != 0.0) {
         boolean flag = TrajectoryPredictor.collideVertical(arg, arg2, arg3, this.velocity) != this.velocity;
         this.ground = flag && this.velocity < 0.0;
         if (flag) {
            this.velocity = 0.0;
         }
      }

      this.velocity = (this.velocity - d) * 0.98;
   }

   boolean groundsLater(Entity arg, Level arg2, AABB arg3, double d) {
      double d2 = Math.abs(this.velocity) < 0.003 ? 0.0 : this.velocity;
      double d3 = Math.min(d2, (d2 - d) * 0.98);
      return d3 < 0.0 && TrajectoryPredictor.collideVertical(arg, arg2, arg3, d3) != d3;
   }
}
