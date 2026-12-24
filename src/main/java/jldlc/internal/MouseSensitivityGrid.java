package jldlc.internal;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class MouseSensitivityGrid {
   private static final double prq = 0.15F;

   private MouseSensitivityGrid() {
   }

   public static double multiplier() {
      Minecraft client = Minecraft.getInstance();
      if (client.options == null) {
         return 0.0;
      } else {
         double d = (Double)client.options.sensitivity().get() * 0.6F + 0.2F;
         double d2 = d * d * d;
         return client.player != null && client.options.getCameraType().isFirstPerson() && client.player.isScoping() ? d2 : d2 * 8.0;
      }
   }

   public static double step() {
      return step(multiplier());
   }

   public static double step(double d) {
      return d * 0.15F;
   }

   public static float quantize(double d, double e) {
      if (Double.isFinite(d) && !(e <= 0.0)) {
         long l = Math.round(d / (e * 0.15F));
         return (float)(l * e) * 0.15F;
      } else {
         return 0.0F;
      }
   }

   public static float[] apply(float f, float g, float h, float i) {
      double d = multiplier();
      if (!(d <= 0.0) && Float.isFinite(h) && Float.isFinite(i) && Float.isFinite(f) && Float.isFinite(g)) {
         double d2 = (double)h - f;
         double d3 = Math.floor((d2 + 180.0) / 360.0) * 360.0;
         float f2 = (float)(f + d3) + quantize(d2 - d3, d);
         float f3 = Mth.clamp(g + quantize((double)i - g, d), -90.0F, 90.0F);
         return new float[]{Float.isFinite(f2) ? f2 : h, Float.isFinite(f3) ? f3 : i};
      } else {
         return new float[]{h, i};
      }
   }
}
