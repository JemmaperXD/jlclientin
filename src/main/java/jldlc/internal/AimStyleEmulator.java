package jldlc.internal;

import java.util.Random;

public final class AimStyleEmulator {
   private final AimModel taj;
   private final Random random;
   private final NetScratchBuffers netState = new NetScratchBuffers();
   private final double[] featureBuffer = new double[32];
   private final double[] outputBuffer = new double[2];
   private double tao;
   private double tap;
   private double prevX1;
   private double prevY1;
   private double prevX2;
   private double prevY2;
   private double prevX3;
   private double prevY3;
   private double prevOutX;
   private double prevOutY;
   private int residualIndex = -1;
   private double residualMirror = 1.0;
   private double residualX;
   private double residualY;

   public AimStyleEmulator(AimModel arg, Random random) {
      this.taj = arg;
      this.random = random;
   }

   public AimModel model() {
      return this.taj;
   }

   public void reset() {
      this.tao = this.tap = this.prevX1 = this.prevY1 = this.prevX2 = this.prevY2 = this.prevX3 = this.prevY3 = 0.0;
      this.prevOutX = this.prevOutY = 0.0;
      this.residualIndex = -1;
      this.residualX = this.residualY = 0.0;
   }

   public void settle() {
      this.prevOutX = this.prevOutY = 0.0;
   }

   public void prime(double d, double e) {
      this.prevOutX = d;
      this.prevOutY = e;
   }

   public void history(double d, double e) {
      this.prevX3 = this.prevX2;
      this.prevY3 = this.prevY2;
      this.prevX2 = this.prevX1;
      this.prevY2 = this.prevY1;
      this.prevX1 = this.tao;
      this.prevY1 = this.tap;
      this.tao = d;
      this.tap = e;
   }

   public double lastX() {
      return this.tao;
   }

   public double lastY() {
      return this.tap;
   }

   public void step(double[] ds, AimTuning arg, double[] es) {
      this.step(ds, arg, es, false);
   }

   public void step(double[] ds, AimTuning arg, double[] es, boolean bl) {
      System.arraycopy(ds, 0, this.featureBuffer, 0, 32);
      this.featureBuffer[14] = this.tao;
      this.featureBuffer[15] = this.tap;
      this.featureBuffer[16] = this.prevX1;
      this.featureBuffer[17] = this.prevY1;
      this.featureBuffer[18] = this.prevX2;
      this.featureBuffer[19] = this.prevY2;
      this.featureBuffer[20] = this.prevX3;
      this.featureBuffer[21] = this.prevY3;
      double d = this.prevOutX;
      double d2 = this.prevOutY;
      if (bl) {
         AimFeatureCodec.swapAxes(this.featureBuffer);
         d = this.prevOutY;
         d2 = this.prevOutX;
      }

      this.taj.predict(this.featureBuffer, this.outputBuffer, this.netState);
      double d3 = this.featureBuffer[0];
      double d4 = this.featureBuffer[1];
      double d5 = Math.hypot(d3, d4);
      int i = AimModel.bin(d5);
      double d6 = this.outputBuffer[0] * arg.speed;
      double d7 = this.outputBuffer[1] * arg.speed;
      if (arg.texture > 0.0 && this.taj.resX.length > 0) {
         this.nextResidual(i);
         double d8 = this.taj.texCap * Math.hypot(d6, d7) + this.taj.texFloor;
         double d9 = this.residualX * arg.texture * (bl ? this.taj.texY : this.taj.texX);
         double d10 = this.residualY * arg.texture * (bl ? this.taj.texX : this.taj.texY);
         double d11 = Math.hypot(d9, d10);
         if (d11 > d8) {
            d9 *= d8 / d11;
            d10 *= d8 / d11;
         }

         d6 += d9;
         d7 += d10;
      }

      if (bl) {
         d6 *= arg.vertical;
      } else {
         d7 *= arg.vertical;
      }

      double d24 = Math.max(1.0, arg.speed);
      double d25 = Math.hypot(this.featureBuffer[6], this.featureBuffer[7]);
      double d26 = this.taj.speedCap[i] * d24 * 1.05 + d25 * 1.2;
      double d27 = Math.hypot(d6, d7);
      if (arg.envelope && d27 > d26 && d27 > 1.0E-9) {
         d6 *= d26 / d27;
         d7 *= d26 / d27;
      }

      double d12 = d6 - d;
      double d13 = d7 - d2;
      double d14 = Math.hypot(d12, d13);
      double d15 = this.taj.accelCap[i] * d24 * 1.1 + d25 * 0.5;
      if (arg.envelope && d14 > d15 && d14 > 1.0E-9) {
         d6 = d + d12 * d15 / d14;
         d7 = d2 + d13 * d15 / d14;
      }

      double d16 = d3 + this.featureBuffer[6] * arg.lead;
      double d17 = d4 + this.featureBuffer[7] * arg.lead;
      double d18 = Math.hypot(d16, d17);
      if (arg.guard && d18 > 1.0E-6) {
         double d19 = d16 / d18;
         double d20 = d17 / d18;
         double d21 = 0.18 * (this.featureBuffer[22] * Math.abs(d19) + 0.5 * this.featureBuffer[23] * Math.abs(d20)) + 0.02;
         double d22 = d6 * d19 + d7 * d20;
         double d23 = d18 + d21;
         if (d22 > d23) {
            d6 -= d19 * (d22 - d23);
            d7 -= d20 * (d22 - d23);
         }
      }

      es[0] = bl ? d7 : d6;
      es[1] = bl ? d6 : d7;
      this.prevOutX = es[0];
      this.prevOutY = es[1];
   }

   private void nextResidual(int i) {
      boolean flag = this.residualIndex < 0 || this.residualIndex + 1 >= this.taj.resX.length || !this.taj.resLink[this.residualIndex] || Math.abs(this.taj.resBin[this.residualIndex + 1] - i) > 1;
      if (flag) {
         int[] is = this.taj.residualsIn(i);
         if (is.length == 0) {
            this.residualX = this.residualY = 0.0;
            return;
         }

         this.residualIndex = is[this.random.nextInt(is.length)];
         this.residualMirror = this.taj.mirror && this.random.nextBoolean() ? -1.0 : 1.0;
      } else {
         this.residualIndex++;
      }

      this.residualX = this.taj.resX[this.residualIndex] * this.residualMirror;
      this.residualY = this.taj.resY[this.residualIndex];
   }
}
