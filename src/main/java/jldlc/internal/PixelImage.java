package jldlc.internal;

import net.minecraft.util.Mth;

public final class PixelImage {
   private final int width;
   private final int height;
   private final int[] pixels;

   public PixelImage(int w, int h, int[] px) {
      this.width = w;
      this.height = h;
      this.pixels = px;
   }

   int sample(double d, double e) {
      int i = Mth.clamp((int)(d * this.width), 0, this.width - 1);
      int i2 = Mth.clamp((int)(e * this.height), 0, this.height - 1);
      return this.pixels[i2 * this.width + i];
   }

   public int w() {
      return this.width;
   }

   public int h() {
      return this.height;
   }

   public int[] px() {
      return this.pixels;
   }
}
