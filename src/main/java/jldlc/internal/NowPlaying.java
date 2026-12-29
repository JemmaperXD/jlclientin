package jldlc.internal;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Locale;

/**
 * Now Playing integration for the HUD watermark, the Lyrics module, the
 * ClickGui music card and the media hotkeys.
 *
 * <p>The bridge is chosen by platform: MPRIS over D-Bus on Linux, the WinRT
 * SMTC bridge on Windows. When no backend can run (unsupported OS, self-test
 * mode, no player) the overlay simply stays in its neutral state, exactly
 * like a machine with nothing playing.
 *
 * <p>Threading: backends publish from their own thread (volatile fields),
 * while cover textures are uploaded and retired from {@link #tick} on the
 * render thread.
 */
public final class NowPlaying {
   private static final boolean SELF_TEST = Boolean.getBoolean("jldlc.selftest");
   private static final long IDLE_STOP_MS = 15000L;
   private static final long TRACK_LOSS_GRACE_MS = 2500L;
   private static final long RETIRE_FRAMES = 3L;
   private static final int COVER_SIZE = 128;

   // --- state published by backends / read by the UI ---
   private static volatile MusicTrack track;
   private static volatile long changedAt;
   private static volatile long pendingNullAt;
   private static final Object TRACK_LOCK = new Object();
   private static volatile GpuImage cover;
   private static volatile int coverColor = -1;

   // --- backend lifecycle ---
   private static volatile NowPlayingBackend backend;
   private static volatile long lastActive;
   private static final ExecutorService COVER_LOADER = Lifecycle.newSingleThreadExecutor("jldlc NowPlaying cover");

   // --- cover pipeline (guarded by COVER_LOCK) ---
   private static final Object COVER_LOCK = new Object();
   private static String coverUrl;
   private static String loadingUrl;
   private static BufferedImage pendingCover;
   private static String pendingUrl;
   private static int pendingColor = -1;
   private static boolean pendingClear;
   private static final Map<GpuImage, Long> retiring = new LinkedHashMap<>();

   private static final NowPlayingBackend.Listener LISTENER = new NowPlayingBackend.Listener() {
      @Override
      public void onTrack(MusicTrack current) {
         publish(current);
      }

      @Override
      public void onArtwork(String artUrl) {
         requestArtwork(artUrl);
      }
   };

   private NowPlaying() {
   }

   // ------------------------------------------------------------------ API

   public static MusicTrack track() {
      return track;
   }

   public static long changedAt() {
      return changedAt;
   }

   public static GpuImage cover() {
      return cover;
   }

   public static int coverColor() {
      return coverColor;
   }

   public static String summary() {
      MusicTrack current = track;
      if (current == null) {
         return "Off";
      }

      String artist = current.artist();
      if (artist == null || artist.isEmpty()) {
         return current.title();
      }

      return current.title() + " - " + artist;
   }

   public static void command(String action) {
      NowPlayingBackend bridge = backend;
      if (bridge != null) {
         bridge.command(action);
      }
   }

   /** Called once per frame from the HUD; {@code active} is true while any music UI is visible. */
   public static void tick(boolean active) {
      long now = System.currentTimeMillis();
      if (active) {
         lastActive = now;
      }

      synchronized (TRACK_LOCK) {
         if (pendingNullAt != 0L && track != null && now - pendingNullAt >= TRACK_LOSS_GRACE_MS) {
            pendingNullAt = 0L;
            track = null;
         }
      }

      if (!SELF_TEST) {
         if (active && backend == null) {
            startBackend();
         } else if (!active && backend != null && now - lastActive > IDLE_STOP_MS) {
            stopBackend();
         }
      }

      updateCoverTextures();
   }

   public static void shutdown() {
      stopBackend();
      COVER_LOADER.shutdownNow();
      synchronized (COVER_LOCK) {
         if (cover != null) {
            try {
               cover.close();
            } catch (Throwable ignored) {
            }
         }
         for (GpuImage image : retiring.keySet()) {
            try {
               image.close();
            } catch (Throwable ignored) {
            }
         }
         cover = null;
         coverColor = -1;
         coverUrl = null;
         pendingCover = null;
         pendingUrl = null;
         loadingUrl = null;
         retiring.clear();
      }

      synchronized (TRACK_LOCK) {
         track = null;
         changedAt = 0L;
         pendingNullAt = 0L;
      }
   }

   // ------------------------------------------------------------------ publishing

   private static void publish(MusicTrack current) {
      synchronized (TRACK_LOCK) {
         MusicTrack previous = track;
         if (current == null) {
            if (previous != null) {
               long now = System.currentTimeMillis();
               long pending = pendingNullAt;
               if (pending == 0L) {
                  pendingNullAt = now;
               } else if (now - pending >= TRACK_LOSS_GRACE_MS) {
                  pendingNullAt = 0L;
                  track = null;
               }
            }

            return;
         }

         pendingNullAt = 0L;
         if (previous == null || !previous.key().equals(current.key())) {
            changedAt = System.currentTimeMillis();
         }

         track = current;
      }
   }

   // ------------------------------------------------------------------ backend lifecycle

   private static void startBackend() {
      String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      NowPlayingBackend bridge;
      if (os.contains("win")) {
         bridge = new WindowsMediaBackend();
      } else if (os.contains("linux")) {
         bridge = new MprisBackend();
      } else {
         bridge = null;
      }

      if (bridge == null) {
         return;
      }

      backend = bridge;
      try {
         bridge.start(LISTENER);
      } catch (Throwable throwable) {
         backend = null;
      }
   }

   private static void stopBackend() {
      NowPlayingBackend bridge = backend;
      backend = null;
      if (bridge != null) {
         try {
            bridge.close();
         } catch (Throwable ignored) {
         }
      }
   }

   // ------------------------------------------------------------------ cover pipeline

   private static void requestArtwork(String artUrl) {
      synchronized (COVER_LOCK) {
         if (Objects.equals(artUrl, coverUrl)) {
            return;
         }

         coverUrl = artUrl;
         if (artUrl == null || artUrl.isBlank()) {
            return;
         }

         if (artUrl.equals(loadingUrl)) {
            return;
         }

         loadingUrl = artUrl;
         COVER_LOADER.execute(() -> loadArtwork(artUrl));
      }
   }

   private static void loadArtwork(String artUrl) {
      BufferedImage image = null;
      int color = -1;

      try {
         if (artUrl.startsWith("file://")) {
            String path = URLDecoder.decode(artUrl.substring("file://".length()), StandardCharsets.UTF_8);
            BufferedImage raw = javax.imageio.ImageIO.read(new File(path));
            if (raw != null) {
               image = squareScale(raw, COVER_SIZE);
               color = averageColor(image);
            }
         }
      } catch (Throwable ignored) {
      }

      synchronized (COVER_LOCK) {
         if (artUrl.equals(coverUrl)) {
            if (image != null) {
               pendingCover = image;
               pendingUrl = artUrl;
               pendingColor = color;
            } else {
               pendingClear = true;
            }
         }

         if (artUrl.equals(loadingUrl)) {
            loadingUrl = null;
         }
      }
   }

   private static void updateCoverTextures() {
      final List<GpuImage> toClose = new ArrayList<>();

      synchronized (COVER_LOCK) {
         if (pendingCover != null || pendingClear) {
            if (pendingCover != null && pendingUrl != null && pendingUrl.equals(coverUrl)) {
               try {
                  GpuImage uploaded = GpuImage.upload("now playing cover", pendingCover, false);
                  if (cover != null) {
                     retiring.put(cover, FrameClock.frame());
                  }

                  cover = uploaded;
                  coverColor = pendingColor;
               } catch (Throwable throwable) {
                  cover = null;
                  coverColor = -1;
               }
            }

            if (pendingClear && cover != null) {
               retiring.put(cover, FrameClock.frame());
               cover = null;
               coverColor = -1;
            }

            pendingCover = null;
            pendingClear = false;
         }

         if (coverUrl == null && cover != null) {
            retiring.put(cover, FrameClock.frame());
            cover = null;
            coverColor = -1;
         }

         if (!retiring.isEmpty()) {
            long frame = FrameClock.frame();
            retiring.entrySet().removeIf(entry -> {
               if (frame - entry.getValue() > RETIRE_FRAMES) {
                  toClose.add(entry.getKey());
                  return true;
               }

               return false;
            });
         }
      }

      for (GpuImage image : toClose) {
         try {
            image.close();
         } catch (Throwable ignored) {
         }
      }
   }

   private static BufferedImage squareScale(BufferedImage source, int size) {
      int side = Math.min(source.getWidth(), source.getHeight());
      int w = source.getWidth();
      int h = source.getHeight();
      BufferedImage square = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = square.createGraphics();
      graphics.drawImage(source, -(w - side) / 2, -(h - side) / 2, null);
      graphics.dispose();

      if (square.getWidth() <= size) {
         return square;
      }

      BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
      Graphics2D scaledGraphics = scaled.createGraphics();
      scaledGraphics.drawImage(square.getScaledInstance(size, size, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
      scaledGraphics.dispose();
      return scaled;
   }

   private static int averageColor(BufferedImage image) {
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long count = 0L;
      int w = image.getWidth();
      int h = image.getHeight();
      int[] pixels = image.getRGB(0, 0, w, h, null, 0, w);

      for (int i = 0; i < pixels.length; i++) {
         int pixel = pixels[i];
         int alpha = pixel >>> 24;
         if (alpha < 64) {
            continue;
         }

         r += pixel >> 16 & 0xFF;
         g += pixel >> 8 & 0xFF;
         b += pixel & 0xFF;
         count++;
      }

      if (count == 0L) {
         return -1;
      }

      int red = (int)(r / count);
      int green = (int)(g / count);
      int blue = (int)(b / count);
      return red << 16 | green << 8 | blue;
   }
}
