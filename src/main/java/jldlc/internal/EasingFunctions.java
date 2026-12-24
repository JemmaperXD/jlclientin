package jldlc.internal;

public final class EasingFunctions {
   private EasingFunctions() {
   }

   public static float clamp01(float f) {
      return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
   }

   public static float outCubic(float f) {
      f = clamp01(f);
      float f2 = 1.0F - f;
      return 1.0F - f2 * f2 * f2;
   }

   public static float inCubic(float f) {
      f = clamp01(f);
      return f * f * f;
   }

   public static float inOutCubic(float f) {
      f = clamp01(f);
      return f < 0.5F ? 4.0F * f * f * f : 1.0F - (float)Math.pow(-2.0F * f + 2.0F, 3.0) / 2.0F;
   }

   public static float outQuint(float f) {
      f = clamp01(f);
      float f2 = 1.0F - f;
      return 1.0F - f2 * f2 * f2 * f2 * f2;
   }

   public static float outExpo(float f) {
      f = clamp01(f);
      return f >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0F * f);
   }

   public static float outBack(float f) {
      f = clamp01(f);
      float f2 = 1.70158F;
      float f3 = f2 + 1.0F;
      float f4 = f - 1.0F;
      return 1.0F + f3 * f4 * f4 * f4 + f2 * f4 * f4;
   }
}
