package jldlc.internal;

import java.awt.Color;

public final class Colors {
   private Colors() {
   }

   public static int alpha(int i) {
      return i >>> 24 & 0xFF;
   }

   public static int mulAlpha(int i, float f) {
      int i2 = Math.round(alpha(i) * Math.max(0.0F, Math.min(1.0F, f)));
      return i2 << 24 | i & 16777215;
   }

   public static int withAlpha(int i, int j) {
      return Math.max(0, Math.min(255, j)) << 24 | i & 16777215;
   }

   public static int lerp(int i, int j, float f) {
      f = Math.max(0.0F, Math.min(1.0F, f));
      int i2 = i >>> 24 & 0xFF;
      int i3 = i >> 16 & 0xFF;
      int i4 = i >> 8 & 0xFF;
      int i5 = i & 0xFF;
      int i6 = j >>> 24 & 0xFF;
      int i7 = j >> 16 & 0xFF;
      int i8 = j >> 8 & 0xFF;
      int i9 = j & 0xFF;
      return Math.round(i2 + (i6 - i2) * f) << 24
         | Math.round(i3 + (i7 - i3) * f) << 16
         | Math.round(i4 + (i8 - i4) * f) << 8
         | Math.round(i5 + (i9 - i5) * f);
   }

   public static int hsv(float f, float g, float h) {
      return 0xFF000000 | Color.HSBtoRGB(f, Math.max(0.0F, Math.min(1.0F, g)), Math.max(0.0F, Math.min(1.0F, h))) & 16777215;
   }

   public static float luminance(int i) {
      return (0.2126F * (i >> 16 & 0xFF) + 0.7152F * (i >> 8 & 0xFF) + 0.0722F * (i & 0xFF)) / 255.0F;
   }

   public static int shade(int i, float f) {
      int i2 = Math.min(255, Math.round((i >> 16 & 0xFF) * f));
      int i3 = Math.min(255, Math.round((i >> 8 & 0xFF) * f));
      int i4 = Math.min(255, Math.round((i & 0xFF) * f));
      return i & 0xFF000000 | i2 << 16 | i3 << 8 | i4;
   }
}
