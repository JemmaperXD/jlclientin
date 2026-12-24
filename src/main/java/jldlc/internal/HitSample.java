package jldlc.internal;

public final class HitSample {
   public final int syy;
   public final int syz;
   public final double sza;
   public final double szb;

   public HitSample(int tick, int id, double u, double v) {
      this.syy = tick;
      this.syz = id;
      this.sza = u;
      this.szb = v;
   }

   public int tick() {
      return this.syy;
   }

   public int id() {
      return this.syz;
   }

   public double u() {
      return this.sza;
   }

   public double v() {
      return this.szb;
   }
}
