package jldlc.internal;

public final class AimSegment {
   public final int m;
   public final double[] states;
   public final int[] hits;
   public final boolean mirrored;
   public final double unit;

   AimSegment(int i, double[] ds, int[] is, boolean bl, double d) {
      this.m = i;
      this.states = ds;
      this.hits = is;
      this.mirrored = bl;
      this.unit = d;
   }

   public double get(int i, int j) {
      return this.states[i * 32 + j];
   }

   public AimSegment mirror() {
      double[] ds = new double[this.states.length];
      double[] ds2 = new double[32];
      double[] ds3 = new double[32];

      for (int i = 0; i <= this.m; i++) {
         System.arraycopy(this.states, i * 32, ds2, 0, 32);
         AimFeatureCodec.mirror(ds2, ds3);
         System.arraycopy(ds3, 0, ds, i * 32, 32);
      }

      return new AimSegment(this.m, ds, this.hits, true, this.unit);
   }
}
