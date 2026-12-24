package jldlc.internal;

public final class OnnxConvLayer {
   public final float[] weights;
   public final float[] biases;
   public final int outChannels;
   public final int inChannels;
   public final int kernelH;
   public final int kernelW;
   public final int padTop;
   public final int padLeft;
   public final int strideH;
   public final int strideW;
   public final int outH;
   public final int outW;

   public OnnxConvLayer(float[] w, float[] b, int co, int ci, int kh, int kw, int pt, int pl, int sh, int sw, int ho, int wo) {
      this.weights = w;
      this.biases = b;
      this.outChannels = co;
      this.inChannels = ci;
      this.kernelH = kh;
      this.kernelW = kw;
      this.padTop = pt;
      this.padLeft = pl;
      this.strideH = sh;
      this.strideW = sw;
      this.outH = ho;
      this.outW = wo;
   }

   public float[] w() {
      return this.weights;
   }

   public float[] b() {
      return this.biases;
   }

   public int co() {
      return this.outChannels;
   }

   public int ci() {
      return this.inChannels;
   }

   public int kh() {
      return this.kernelH;
   }

   public int kw() {
      return this.kernelW;
   }

   public int pt() {
      return this.padTop;
   }

   public int pl() {
      return this.padLeft;
   }

   public int sh() {
      return this.strideH;
   }

   public int sw() {
      return this.strideW;
   }

   public int ho() {
      return this.outH;
   }

   public int wo() {
      return this.outW;
   }
}
