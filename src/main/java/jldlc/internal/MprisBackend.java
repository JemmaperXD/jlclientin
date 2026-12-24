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
   private static final int MAX_CANDIDATES = 4;

   private final Object lifecycle = new Object();
   private volatile boolean running;
   private volatile DbusConnection connection;
   private volatile String destination;
   private volatile Listener listener;
   private Thread thread;

   @Override
   public void start(Listener listener) {
      this.listener = listener;
      synchronized (this.lifecycle) {
         if (this.thread != null) {
            return;
         }

         this.running = true;
         this.thread = new Thread(this::pollLoop, "jldlc NowPlaying MPRIS");
         this.thread.setDaemon(true);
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

      if (players.size() > MAX_CANDIDATES) {
         players = new ArrayList<>(players.subList(0, MAX_CANDIDATES));
      }

      String chosen = null;
      Map<String, Object> chosenProps = null;
      for (String player : players) {
         Map<String, Object> props;
         try {
            props = bus.getAll(player, PLAYER_PATH, PLAYER_INTERFACE);
         } catch (DbusConnection.DbusException dbusexception) {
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
         this.destination = null;
         listener.onTrack(null);
         listener.onArtwork(null);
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
      long position = longValue(chosenProps.get("Position")) / 1000L;
      if (position < 0L || position > Math.max(duration, 1L) * 4L) {
         position = 0L;
      }

      boolean playing = "Playing".equals(chosenProps.get("PlaybackStatus"));
      String appId = chosen.substring(PREFIX.length());

      if (title.isEmpty() && !playing) {
         listener.onTrack(null);
         listener.onArtwork(null);
         return;
      }

      listener.onTrack(
         new MusicTrack(appId, title.isEmpty() ? appId : title, artist, playing, position, duration, System.currentTimeMillis())
      );
      listener.onArtwork(string(metadata.get("mpris:artUrl")));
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
