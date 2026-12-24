package jldlc.internal;

public final class LyricLine {
   private final long startMs;
   private final long endMs;
   private final String text;
   private final long[] wordTimes;
   private final boolean pauseBefore;

   public LyricLine(long start, long end, String text, long[] words) {
      this(start, end, text, words, false);
   }

   public LyricLine(long start, long end, String text, long[] words, boolean pauseBefore) {
      this.startMs = start;
      this.endMs = end;
      this.text = text;
      this.wordTimes = words;
      this.pauseBefore = pauseBefore;
   }

   public boolean blank() {
      return this.text.isEmpty();
   }

   public boolean pauseBefore() {
      return this.pauseBefore;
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
