package jldlc.internal;

import java.util.Arrays;

public final class WalkTrainingSet {
   public float[] x = new float[4096 * WalkModelTrainer.featureCount];
   public int[] move = new int[4096];
   public boolean[] jump = new boolean[4096];
   public boolean[] sprint = new boolean[4096];
   public int[] yaw = new int[4096];
   public int[] pitch = new int[4096];
   public float[] dyaw = new float[4096];
   public float[] dpitch = new float[4096];
   public int[] block = new int[4096];
   public int n;

   void add(double[] ds, int i, boolean bl, boolean bl2, double d, double e, int j) {
      if (this.n == this.move.length) {
         int i2 = this.n * 2;
         this.x = Arrays.copyOf(this.x, i2 * WalkModelTrainer.featureCount);
         this.move = Arrays.copyOf(this.move, i2);
         this.jump = Arrays.copyOf(this.jump, i2);
         this.sprint = Arrays.copyOf(this.sprint, i2);
         this.yaw = Arrays.copyOf(this.yaw, i2);
         this.pitch = Arrays.copyOf(this.pitch, i2);
         this.dyaw = Arrays.copyOf(this.dyaw, i2);
         this.dpitch = Arrays.copyOf(this.dpitch, i2);
         this.block = Arrays.copyOf(this.block, i2);
      }

      for (int i3 = 0; i3 < WalkModelTrainer.featureCount; i3++) {
         this.x[this.n * WalkModelTrainer.featureCount + i3] = (float)ds[i3];
      }

      this.move[this.n] = i;
      this.jump[this.n] = bl;
      this.sprint[this.n] = bl2;
      this.yaw[this.n] = WalkNetModel.bin(WalkNetModel.YAW, d);
      this.pitch[this.n] = WalkNetModel.bin(WalkNetModel.PITCH, e);
      this.dyaw[this.n] = (float)d;
      this.dpitch[this.n] = (float)e;
      this.block[this.n] = j;
      this.n++;
   }
}
