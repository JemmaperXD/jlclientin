package jldlc.internal;

public final class FootstepSplash {
   public final double x;
   public final double y;
   public final double z;
   public final float fx;
   public final float fz;
   public final float side;
   public final long at;
   public final float strength;

   public FootstepSplash(double x, double y, double z, float fx, float fz, float side, long at, float strength) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.fx = fx;
      this.fz = fz;
      this.side = side;
      this.at = at;
      this.strength = strength;
   }

   public double x() {
      return this.x;
   }

   public double y() {
      return this.y;
   }

   public double z() {
      return this.z;
   }

   public float fx() {
      return this.fx;
   }

   public float fz() {
      return this.fz;
   }

   public float side() {
      return this.side;
   }

   public long at() {
      return this.at;
   }

   public float strength() {
      return this.strength;
   }
}
