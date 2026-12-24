package jldlc.internal;

public final class AimSimilarityMetrics {
   public final double[] x = new double[6];
   public final double[] y = new double[6];
   public double simX;
   public double simY;
   public final double[] overshootUser = new double[2];
   public final double[] overshootModel = new double[2];

   public double total() {
      return (this.simX + this.simY) * 0.5;
   }

   void addScaled(AimSimilarityMetrics arg, double d) {
      for (int i = 0; i < 6; i++) {
         this.x[i] = this.x[i] + arg.x[i] * d;
         this.y[i] = this.y[i] + arg.y[i] * d;
      }

      this.simX = this.simX + arg.simX * d;
      this.simY = this.simY + arg.simY * d;

      for (int i2 = 0; i2 < 2; i2++) {
         this.overshootUser[i2] = this.overshootUser[i2] + arg.overshootUser[i2] * d;
         this.overshootModel[i2] = this.overshootModel[i2] + arg.overshootModel[i2] * d;
      }
   }
}
