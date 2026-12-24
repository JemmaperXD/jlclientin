package jldlc.internal;

public final class TimedLyricLine{
   private final long start;
   private final String text;
   private final long[] wordTimes;

   TimedLyricLine(long start, String text, long[] words) {
      this.start = start;
      this.text = text;
      this.wordTimes = words;
   }

   public long start() {
      return this.start;
   }

   public String text() {
      return this.text;
   }

   public long[] words() {
      return this.wordTimes;
   }
}
