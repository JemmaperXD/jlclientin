package jldlc.internal;

public final class CaptchaResult {
   private final String resultCode;
   private final String statusMessage;

   public CaptchaResult(String code, String message) {
      this.resultCode = code;
      this.statusMessage = message;
   }

   public String code() {
      return this.resultCode;
   }

   public String message() {
      return this.statusMessage;
   }
}
