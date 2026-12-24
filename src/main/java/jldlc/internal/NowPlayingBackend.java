package jldlc.internal;

/**
 * Platform bridge behind the Now Playing HUD. Implementations push the
 * current track (and its artwork URL) to the listener; commands flow the
 * other way.
 */
interface NowPlayingBackend extends AutoCloseable {
   String ACTION_TOGGLE = "toggle";
   String ACTION_NEXT = "next";
   String ACTION_PREV = "prev";

   void start(Listener listener);

   void command(String action);

   @Override
   void close();

   interface Listener {
      /** Current track, or null when nothing is playing. */
      void onTrack(MusicTrack track);

      /** Artwork URL of the current track (file://...), or null. */
      void onArtwork(String artUrl);
   }
}
