package jldlc.internal;

import java.util.LinkedHashMap;
import java.util.Map.Entry;

public class LyricsCache extends LinkedHashMap<String, LyricParser> {
   public LyricsCache(int i, float f, boolean bl) {
      super(i, f, bl);
   }

   @Override
   protected boolean removeEldestEntry(Entry<String, LyricParser> entry) {
      return this.size() > 48;
   }
}
