package jldlc.internal;

public final class AimStateWindow {
   final double[] errorX;
   final double[] errorY;
   final double[] deltaX;
   final double[] deltaY;

   AimStateWindow(int i) {
      this.errorX = new double[i + 1];
      this.errorY = new double[i + 1];
      this.deltaX = new double[i + 1];
      this.deltaY = new double[i + 1];
   }

   void state(AimSegment arg, int i, int j, double[] ds) {
      int i2 = i + j;
      System.arraycopy(arg.states, i2 * 32, ds, 0, 32);
      ds[0] = this.errorX[j];
      ds[1] = this.errorY[j];

      for (int i3 = 0; i3 < AimModelTrainer.LAG_OFFSETS.length; i3++) {
         int i4 = j - AimModelTrainer.LAG_OFFSETS[i3];
         if (i4 >= 1) {
            ds[AimModelTrainer.LAG_SLOTS[i3]] = this.errorX[i4];
            ds[AimModelTrainer.LAG_SLOTS[i3] + 1] = this.errorY[i4];
         }
      }
   }
}
