package jldlc.internal;

import java.util.Arrays;

public final class LegsTrainingBuffer {
   public float[] x = new float[72704];
   public int[] move = new int[1024];
   public boolean[] jump = new boolean[1024];
   public boolean[] sprint = new boolean[1024];
   public float[] weight = new float[1024];
   public int[] block = new int[1024];
   public int n;

   public void add(double[] ds, int i, boolean bl, boolean bl2, double d, int j) {
      if (this.n == this.move.length) {
         int i2 = this.n * 2;
         this.x = Arrays.copyOf(this.x, i2 * 71);
         this.move = Arrays.copyOf(this.move, i2);
         this.jump = Arrays.copyOf(this.jump, i2);
         this.sprint = Arrays.copyOf(this.sprint, i2);
         this.weight = Arrays.copyOf(this.weight, i2);
         this.block = Arrays.copyOf(this.block, i2);
      }

      for (int i3 = 0; i3 < 71; i3++) {
         this.x[this.n * 71 + i3] = (float)ds[i3];
      }

      this.move[this.n] = i;
      this.jump[this.n] = bl;
      this.sprint[this.n] = bl2;
      this.weight[this.n] = (float)d;
      this.block[this.n] = j;
      this.n++;
   }
}
