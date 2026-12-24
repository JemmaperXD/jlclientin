package jldlc.internal;

public final class CaptchaOcrResult {
   private final String code;
   private final double strength;

   CaptchaOcrResult(String code, double strength) {
      this.code = code;
      this.strength = strength;
   }

   public String code() {
      return this.code;
   }

   public double strength() {
      return this.strength;
   }
}
