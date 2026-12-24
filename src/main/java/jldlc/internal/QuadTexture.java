package jldlc.internal;

public final class QuadTexture {
   public final PixelImage dxm;
   public final int dxn;

   public QuadTexture(PixelImage tex, int tintIndex) {
      this.dxm = tex;
      this.dxn = tintIndex;
   }

   public PixelImage tex() {
      return this.dxm;
   }

   public int tintIndex() {
      return this.dxn;
   }
}
