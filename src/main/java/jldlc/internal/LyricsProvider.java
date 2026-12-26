package jldlc.internal;

import jldlc.net.LyricsRepository;

/**
 * Single code-side entry point for lyrics lookup shared by the Dynamic Island
 * (WatermarkHud) and the Lyrics module.
 */
public final class LyricsProvider {
   private LyricsProvider() {
   }

   public static LyricParser lyricsFor(MusicTrack track) {
      if (track == null || "Preview".equals(track.app())) {
         return null;
      }

      return LyricsRepository.get(track.title(), track.artist(), track.duration());
   }
}
