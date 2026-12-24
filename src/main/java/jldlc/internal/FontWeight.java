package jldlc.internal;

public enum FontWeight {
   REGULAR("/jldlc/font/Inter-Regular.ttf"),
   MEDIUM("/jldlc/font/Inter-Medium.ttf"),
   SEMIBOLD("/jldlc/font/Inter-SemiBold.ttf"),
   BOLD("/jldlc/font/Inter-Bold.ttf");

   public final String ttfPath;

   private FontWeight(String string2) {
      this.ttfPath = string2;
   }
}
