package jldlc.internal;

public final class ChoiceSample {
   public final int n;
   public final double[] f;
   public final int chosen;
   public final int nearest;
   public final int tick;
   public final MineRecording tape;
   public double weight = 1.0;

   public ChoiceSample(int i, double[] ds, int j, int k) {
      this(i, ds, j, k, null, -1);
   }

   public ChoiceSample(int i, double[] ds, int j, int k, MineRecording arg, int l) {
      this.n = i;
      this.f = ds;
      this.chosen = j;
      this.nearest = k;
      this.tape = arg;
      this.tick = l;
   }
}
