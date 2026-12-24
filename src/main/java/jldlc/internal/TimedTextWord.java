package jldlc.internal;

public final class TimedTextWord {
   public final String text;
   public final FontWeight weight;
   public final float scale;
   public final long start;
   public final long end;
   public final boolean newRow;
   public final boolean dim;

   public TimedTextWord(String text, FontWeight weight, float scale, long start, long end, boolean newRow, boolean dim) {
      this.text = text;
      this.weight = weight;
      this.scale = scale;
      this.start = start;
      this.end = end;
      this.newRow = newRow;
      this.dim = dim;
   }

   public String text() {
      return this.text;
   }

   public FontWeight weight() {
      return this.weight;
   }

   public float scale() {
      return this.scale;
   }

   public long start() {
      return this.start;
   }

   public long end() {
      return this.end;
   }

   public boolean newRow() {
      return this.newRow;
   }

   public boolean dim() {
      return this.dim;
   }
}
