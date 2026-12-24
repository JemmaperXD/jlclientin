package jldlc.net;

import jldlc.internal.LyricParser;

/**
 * Online lyrics lookup (lrclib.net) is disabled in this build: no network access is performed.
 */
public final class LyricsRepository {
   private LyricsRepository() {
   }

   public static LyricParser get(String title, String artist, long durationMs) {
      return null;
   }
}
