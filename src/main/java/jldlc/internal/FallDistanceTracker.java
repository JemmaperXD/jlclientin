package jldlc.internal;

import net.minecraft.client.player.LocalPlayer;

public final class FallDistanceTracker {
   private double fallDistance;
   private double lastY = Double.NaN;

   public void reset() {
      this.fallDistance = 0.0;
      this.lastY = Double.NaN;
   }

   public void update(LocalPlayer arg) {
      double d = arg.getY();
      double d2 = Double.isNaN(this.lastY) ? 0.0 : d - this.lastY;
      this.lastY = d;
      if (d2 > 0.0 || d2 < -4.0) {
         this.fallDistance = 0.0;
      } else if (d2 < 0.0 && !arg.isInWater()) {
         this.fallDistance -= d2;
      }

      this.fallDistance = Math.min(this.fallDistance, arg.fallDistance);
   }

   public void landed() {
      this.fallDistance = 0.0;
   }

   public double get() {
      return this.fallDistance;
   }
}
