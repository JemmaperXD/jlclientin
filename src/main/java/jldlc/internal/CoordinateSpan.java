package jldlc.internal;

public final class CoordinateSpan {
   public final int startIndex;
   public final int endIndex;
   public final String coordsText;

   public CoordinateSpan(int start, int end, String value) {
      this.startIndex = start;
      this.endIndex = end;
      this.coordsText = value;
   }

   public int start() {
      return this.startIndex;
   }

   public int end() {
      return this.endIndex;
   }

   public String value() {
      return this.coordsText;
   }
}
