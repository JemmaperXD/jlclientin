package jldlc.internal;

public final class LegitAimDynamics {
   public double pull = 0.5;
   public double slow = 0.35;
   public double vertical = 0.5;
   public double flickFrom = 300.0;
   public double flickTo = 800.0;
   private static final double speedTau = 0.045;
   private static final double pullTau = 0.06;
   private static final double llq = 0.1;
   private double speedEma;
   private double pullEma;
   private double slowEma;
   private double lastMouseX;
   private double lastMouseY;
   private double lastDt;
   private double pullAmount;
   private double slowAmount;
   private double frameDt = 0.016666666666666666;
   private double speed;

   public void reset() {
      this.speedEma = 0.0;
      this.speed = 0.0;
      this.pullEma = this.slowEma = 0.0;
      this.lastMouseX = this.lastMouseY = 0.0;
      this.pullAmount = this.slowAmount = 0.0;
      this.lastDt = 0.0;
   }

   public double speed() {
      return this.speed;
   }

   public void frame(double d) {
      if (this.lastDt > 0.0) {
         this.speedEma = approach(this.speedEma, Math.hypot(this.lastMouseX, this.lastMouseY) / this.lastDt, this.lastDt, 0.045);
         this.pullEma = approach(this.pullEma, this.pullAmount, this.lastDt, 0.06);
         this.slowEma = approach(this.slowEma, this.slowAmount, this.lastDt, 0.06);
      }

      this.lastMouseX = this.lastMouseY = 0.0;
      this.pullAmount = this.slowAmount = 0.0;
      this.lastDt = 0.0;
      if (d >= 0.1) {
         this.speedEma = 0.0;
         this.pullEma = this.slowEma = 0.0;
      }

      this.frameDt = clamp(d, 0.001, 0.1);
   }

   public void extra(double d, double e, double f, double g, double h, double i, double j, double k, double[] ds) {
      ds[0] = 0.0;
      ds[1] = 0.0;
      this.lastMouseX = d;
      this.lastMouseY = e;
      this.lastDt = this.frameDt;
      double d2 = Math.hypot(d, e);
      this.speed = Math.max(approach(this.speedEma, d2 / this.frameDt, this.frameDt, 0.045), 0.7 * d2 / this.frameDt);
      double d3 = Math.max(0.0, k) * (1.0 - smooth(this.flickFrom, this.flickTo, this.speed));
      double d4 = clamp(this.vertical, 0.0, 1.0);
      double d5 = f + h;
      double d6 = (g + i) * d4;
      double d7 = 1.0 - smooth(0.0, Math.max(0.2, j), Math.hypot(f, g * d4));
      double d8 = Math.hypot(d5, d6);
      double d9 = 0.0;
      double d10 = 0.0;
      if (d8 >= 1.0E-9 && d2 >= 1.0E-9) {
         d9 = (d * d5 + e * d6) / d8;
         d10 = clamp((d9 / d2 + 0.35) / 1.35, 0.0, 1.0);
      }

      this.pullAmount = this.pull * d3 * d10;
      this.slowAmount = Math.min(0.9, this.slow * d7 * d3);
      if (!(d2 < 1.0E-9)) {
         double d11 = approach(this.pullEma, this.pullAmount, this.frameDt, 0.06);
         double d12 = approach(this.slowEma, this.slowAmount, this.frameDt, 0.06);
         if (d8 < 1.0E-9) {
            ds[0] = -d12 * d;
            ds[1] = -d12 * e * d4;
         } else {
            double d13 = d5 / d8;
            double d14 = d6 / d8;
            double d15 = clamp(d9, 0.0, d8);
            double d16 = Math.min(d8 - d15, d2 * d11);
            ds[0] = -d12 * (d - d15 * d13) + d16 * d13;
            ds[1] = (-d12 * (e - d15 * d14) + d16 * d14) * d4;
         }
      }
   }

   private static double approach(double d, double e, double f, double g) {
      return d + (e - d) * (1.0 - Math.exp(-f / g));
   }

   static double smooth(double d, double e, double f) {
      double d2 = clamp((f - d) / (e - d), 0.0, 1.0);
      return d2 * d2 * (3.0 - 2.0 * d2);
   }

   static double clamp(double d, double e, double f) {
      return d < e ? e : (d > f ? f : d);
   }
}
