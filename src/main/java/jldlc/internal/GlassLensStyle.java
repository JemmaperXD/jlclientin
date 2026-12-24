package jldlc.internal;

public final class GlassLensStyle {
   private final float refraction;
   private final float bezel;
   private final float dispersion;
   private final float highlight;
   private final float saturation;
   private final float lightAngle;

   public GlassLensStyle(float refraction, float bezel, float dispersion, float highlight, float saturation, float lightAngle) {
      this.refraction = refraction;
      this.bezel = bezel;
      this.dispersion = dispersion;
      this.highlight = highlight;
      this.saturation = saturation;
      this.lightAngle = lightAngle;
   }

   public GlassLensStyle withBezel(float f) {
      return new GlassLensStyle(this.refraction, f, this.dispersion, this.highlight, this.saturation, this.lightAngle);
   }

   int packShape(float f) {
      int i = Math.floorMod(Math.round(this.lightAngle / 360.0F * 64.0F), 64);
      int i2 = Math.round(Math.max(0.5F, Math.min(this.bezel, f)) * 2.0F);
      return quantize(this.refraction, 63) | quantize(this.dispersion, 63) << 6 | i << 12 | Math.max(1, Math.min(63, i2)) << 18;
   }

   int packLight(float f) {
      return quantize(f, 255) | quantize(this.highlight, 255) << 8 | quantize(this.saturation * 0.5F, 255) << 16;
   }

   private static int quantize(float f, int i) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, f)) * i);
   }

   public float refraction() {
      return this.refraction;
   }

   public float bezel() {
      return this.bezel;
   }

   public float dispersion() {
      return this.dispersion;
   }

   public float highlight() {
      return this.highlight;
   }

   public float saturation() {
      return this.saturation;
   }

   public float lightAngle() {
      return this.lightAngle;
   }
}
