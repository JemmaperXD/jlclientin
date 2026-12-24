package jldlc.internal;

public final class GammaOverride {
   private static final OptionOverride<Double> GAMMA = new OptionOverride<>(arg -> arg.options.gamma());

   private GammaOverride() {
   }

   public static boolean override(double d) {
      return GAMMA.override(d);
   }

   public static void release() {
      GAMMA.release();
   }

   public static double own() {
      Double num = GAMMA.own();
      return num == null ? 0.5 : Math.max(0.0, Math.min(1.0, num));
   }
}
