package jldlc.internal;

public final class RgbImage {
   private final int[] pixels;
   private final int width;
   private final int height;

   RgbImage(int[] px, int w, int h) {
      this.pixels = px;
      this.width = w;
      this.height = h;
   }

   public int[] px() {
      return this.pixels;
   }

   public int w() {
      return this.width;
   }

   public int h() {
      return this.height;
   }
}
