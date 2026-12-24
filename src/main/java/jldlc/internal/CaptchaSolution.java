package jldlc.internal;

public final class CaptchaSolution {
   private final String erd;
   private final String ere;

   public CaptchaSolution(String code, String message) {
      this.erd = code;
      this.ere = message;
   }

   public String code() {
      return this.erd;
   }

   public String message() {
      return this.ere;
   }
}
