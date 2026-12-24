package jldlc.internal;

public final class MenuFitScale {
   public static final float MIN_W = 330.0F;
   public static final float MIN_H = 270.0F;

   private MenuFitScale() {
   }

   public static float scale(int i, int j) {
      return Math.max(0.05F, Math.min(1.0F, Math.min(i / 330.0F, j / 270.0F)));
   }
}
