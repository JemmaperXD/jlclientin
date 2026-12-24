package jldlc.internal;

public final class LyricLine {
   private final long startMs;
   private final long endMs;
   private final String text;
   private final long[] wordTimes;

   public LyricLine(long start, long end, String text, long[] words) {
      this.startMs = start;
      this.endMs = end;
      this.text = text;
      this.wordTimes = words;
   }

   public boolean blank() {
      return this.text.isEmpty();
   }

   public long start() {
      return this.startMs;
   }

   public long end() {
      return this.endMs;
   }

   public String text() {
      return this.text;
   }

   public long[] words() {
      return this.wordTimes;
   }
}
