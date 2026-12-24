package jldlc.internal;

public final class FootprintRecord {
   public final double sax;
   public final double say;
   public final double saz;
   public final float sba;
   public final float sbb;
   public final float sbc;
   public final long sbd;
   public final float sbe;

   public FootprintRecord(double x, double y, double z, float fx, float fz, float side, long at, float strength) {
      this.sax = x;
      this.say = y;
      this.saz = z;
      this.sba = fx;
      this.sbb = fz;
      this.sbc = side;
      this.sbd = at;
      this.sbe = strength;
   }

   public double x() {
      return this.sax;
   }

   public double y() {
      return this.say;
   }

   public double z() {
      return this.saz;
   }

   public float fx() {
      return this.sba;
   }

   public float fz() {
      return this.sbb;
   }

   public float side() {
      return this.sbc;
   }

   public long at() {
      return this.sbd;
   }

   public float strength() {
      return this.sbe;
   }
}
