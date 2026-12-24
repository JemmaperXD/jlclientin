package jldlc.internal;

public final class PoolLayer {
   public final int kernelH;
   public final int kernelW;
   public final int strideH;
   public final int strideW;

   public PoolLayer(int kh, int kw, int sh, int sw) {
      this.kernelH = kh;
      this.kernelW = kw;
      this.strideH = sh;
      this.strideW = sw;
   }

   public int kh() {
      return this.kernelH;
   }

   public int kw() {
      return this.kernelW;
   }

   public int sh() {
      return this.strideH;
   }

   public int sw() {
      return this.strideW;
   }
}
