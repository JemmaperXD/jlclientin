package jldlc.internal;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Now Playing backend for Linux desktops via MPRIS over D-Bus. Works with
 * every player that owns an org.mpris.MediaPlayer2.* bus name (Spotify,
 * VLC, browsers, Electron apps, ...). Pure Java: no playerctl or other
 * helper binaries required.
 *
 * <p>The poller thread reconnects with backoff, prefers the playing player
 * when several are running, and fires media key commands as no-reply method
 * calls so they take effect immediately.
 */
public final class MprisBackend implements NowPlayingBackend {
   private static final String PREFIX = "org.mpris.MediaPlayer2.";
   private static final String PLAYER_PATH = "/org/mpris/MediaPlayer2";
   private static final String PLAYER_INTERFACE = "org.mpris.MediaPlayer2.Player";
   private static final long POLL_INTERVAL_MS = 700L;
   private static final long RECONNECT_DELAY_MS = 3000L;
   private static final long FROZEN_POSITION_NS = 1_200_000_000L;
   private static final long TRACK_RETENTION_NS = 10_000_000_000L;

   private final Object lifecycle = new Object();
   private volatile boolean running;
   private volatile DbusConnection connection;
   private volatile String destination;
   private volatile Listener listener;
   private Thread thread;

   // Poller-thread only: position continuity when a player omits or freezes Position.
   private String positionKey;
   private long positionMs;
   private long positionPollNs;
   private boolean positionPlaying;
   private long lastRawPositionMs = Long.MIN_VALUE;
   private long lastRawChangeNs;
   private boolean positionFallback;
   private long lastTrackSeenNs;

   @Override
   public void start(Listener listener) {
      this.listener = listener;
      synchronized (this.lifecycle) {
         if (this.thread != null) {
            return;
         }

         this.running = true;
         this.thread = Lifecycle.newThread("jldlc NowPlaying MPRIS", this::pollLoop);
         this.thread.start();
      }
   }

   private void pollLoop() {
      while (this.running) {
         DbusConnection bus = null;

         try {
            bus = DbusConnection.connect();
            this.connection = bus;

            while (this.running) {
               pollOnce(bus);
               Thread.sleep(POLL_INTERVAL_MS);
            }
         } catch (InterruptedException interruptedexception) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable throwable) {
            sleepQuietly(RECONNECT_DELAY_MS);
         } finally {
            if (bus != null) {
               bus.close();
            }

            if (this.connection == bus) {
               this.connection = null;
            }
         }
      }
   }

   private void pollOnce(DbusConnection bus) throws IOException {
      List<String> players = new ArrayList<>();
      for (String name : bus.listNames()) {
         if (name.startsWith(PREFIX) && name.length() > PREFIX.length()) {
            players.add(name);
         }
      }

      String previous = this.destination;
      if (previous != null && players.remove(previous)) {
         players.add(0, previous);
      }

      String chosen = null;
      Map<String, Object> chosenProps = null;
      int failures = 0;
      for (String player : players) {
         Map<String, Object> props;
         try {
            props = bus.getAll(player, PLAYER_PATH, PLAYER_INTERFACE);
         } catch (DbusConnection.DbusException dbusexception) {
            failures++;
            continue;
         } catch (IOException ioexception) {
            throw ioexception;
         }

         if (props.isEmpty()) {
            continue;
         }

         if ("Playing".equals(props.get("PlaybackStatus"))) {
            chosen = player;
            chosenProps = props;
            break;
         }

         if (chosen == null && hasTitle(props)) {
            chosen = player;
            chosenProps = props;
         }
      }

      Listener listener = this.listener;
      if (listener == null) {
         return;
      }

      if (chosen == null) {
         if (!players.isEmpty() && failures == players.size()) {
            // Every player failed transiently; keep the last known track.
            return;
         }

         this.publishStopped(listener);
         return;
      }

      this.destination = chosen;

      Map<?, ?> metadata = asMetadata(chosenProps.get("Metadata"));
      String title = string(metadata.get("xesam:title"));
      String artist = firstString(metadata.get("xesam:artist"));
      if (artist.isEmpty()) {
         artist = firstString(metadata.get("xesam:albumArtist"));
      }

      long duration = longValue(metadata.get("mpris:length")) / 1000L;
      boolean playing = "Playing".equals(chosenProps.get("PlaybackStatus"));
      String appId = chosen.substring(PREFIX.length());

      if (title.isEmpty()) {
         if (!playing) {
            this.publishStopped(listener);
         }
         return;
      }

      Long rawPosition = readPosition(bus, chosen, chosenProps);
      long nowNs = System.nanoTime();
      long position = this.estimatePosition(appId, title, artist, rawPosition, playing, duration, nowNs);
      this.lastTrackSeenNs = nowNs;

      listener.onTrack(
         new MusicTrack(appId, title, artist, playing, position, duration, System.currentTimeMillis())
      );
      listener.onArtwork(string(metadata.get("mpris:artUrl")));
   }

   private void publishStopped(Listener listener) {
      long nowNs = System.nanoTime();
      this.destination = null;
      if (this.lastTrackSeenNs == 0L || nowNs - this.lastTrackSeenNs > TRACK_RETENTION_NS) {
         this.resetPositionContinuity();
      }

      listener.onTrack(null);
      listener.onArtwork(null);
   }

   private static Long readPosition(DbusConnection bus, String chosen, Map<String, Object> props) throws IOException {
      Object raw = props.get("Position");
      boolean needsExplicit = !(raw instanceof Number number) || number.longValue() <= 0L;
      if (needsExplicit) {
         try {
            Object explicit = bus.getProperty(chosen, PLAYER_PATH, PLAYER_INTERFACE, "Position");
            if (explicit instanceof Number) {
               raw = explicit;
            }
         } catch (DbusConnection.DbusException ignored) {
         }
      }

      if (raw instanceof Number number) {
         long micros = number.longValue();
         return micros >= 0L ? micros / 1000L : null;
      }

      return null;
   }

   private long estimatePosition(
      String appId, String title, String artist, Long rawPosition, boolean playing, long duration, long nowNs
   ) {
      String key = appId + '\u0001' + title + '\u0001' + artist;
      if (!key.equals(this.positionKey)) {
         this.positionKey = key;
         this.positionMs = rawPosition != null ? clampPosition(rawPosition, duration) : 0L;
         this.positionPollNs = nowNs;
         this.positionPlaying = playing;
         this.lastRawPositionMs = rawPosition != null ? rawPosition : Long.MIN_VALUE;
         this.lastRawChangeNs = nowNs;
         this.positionFallback = rawPosition == null;
         return this.positionMs;
      }

      long elapsedMs = Math.max(0L, (nowNs - this.positionPollNs) / 1_000_000L);
      long predicted = this.positionMs + (this.positionPlaying ? elapsedMs : 0L);

      if (playing && !this.positionPlaying) {
         this.lastRawChangeNs = nowNs;
      }

      boolean useRaw = false;
      if (rawPosition != null) {
         long raw = rawPosition;
         if (raw != this.lastRawPositionMs) {
            this.lastRawPositionMs = raw;
            this.lastRawChangeNs = nowNs;
            this.positionFallback = false;
         } else if (!this.positionFallback
            && playing
            && this.positionPlaying
            && nowNs - this.lastRawChangeNs > FROZEN_POSITION_NS) {
            this.positionFallback = true;
            predicted = this.lastRawPositionMs
               + Math.max(0L, (nowNs - this.lastRawChangeNs) / 1_000_000L);
         }

         if (!this.positionFallback) {
            useRaw = true;
         }
      } else {
         this.positionFallback = true;
      }

      long next = useRaw ? rawPosition : predicted;
      this.positionMs = clampPosition(next, duration);
      this.positionPollNs = nowNs;
      this.positionPlaying = playing;
      return this.positionMs;
   }

   private void resetPositionContinuity() {
      this.positionKey = null;
      this.positionMs = 0L;
      this.positionPollNs = 0L;
      this.positionPlaying = false;
      this.lastRawPositionMs = Long.MIN_VALUE;
      this.lastRawChangeNs = 0L;
      this.positionFallback = false;
      this.lastTrackSeenNs = 0L;
   }

   private static long clampPosition(long position, long duration) {
      if (position < 0L) {
         return 0L;
      }

      return duration > 0L ? Math.min(duration, position) : position;
   }

   private static boolean hasTitle(Map<String, Object> props) {
      Map<?, ?> metadata = asMetadata(props.get("Metadata"));
      return !string(metadata.get("xesam:title")).isEmpty();
   }

   private static Map<?, ?> asMetadata(Object value) {
      if (value instanceof Map<?, ?> map) {
         return map;
      }

      return Map.of();
   }

   private static String string(Object value) {
      return value instanceof String s && !s.isBlank() ? s : "";
   }

   private static String firstString(Object value) {
      if (value instanceof List<?> list) {
         for (Object o : list) {
            if (o instanceof String s && !s.isBlank()) {
               return s;
            }
         }
      } else if (value instanceof String s && !s.isBlank()) {
         return s;
      }

      return "";
   }

   private static long longValue(Object value) {
      if (value instanceof Long l) {
         return l;
      }

      return value instanceof Number number ? number.longValue() : 0L;
   }

   @Override
   public void command(String action) {
      DbusConnection bus = this.connection;
      String destination = this.destination;
      if (bus == null || destination == null) {
         return;
      }

      String member = switch (action == null ? "" : action.toLowerCase(Locale.ROOT)) {
         case ACTION_TOGGLE -> "PlayPause";
         case ACTION_NEXT -> "Next";
         case ACTION_PREV -> "Previous";
         default -> null;
      };

      if (member != null) {
         bus.sendNoReply(destination, PLAYER_PATH, PLAYER_INTERFACE, member);
      }
   }

   private static void sleepQuietly(long millis) {
      try {
         Thread.sleep(millis);
      } catch (InterruptedException interruptedexception) {
         Thread.currentThread().interrupt();
      }
   }

   @Override
   public void close() {
      this.running = false;
      synchronized (this.lifecycle) {
         if (this.thread != null) {
            this.thread.interrupt();
            this.thread = null;
         }
      }
   }
}
