package jldlc.internal;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class AnimatedLogoRenderer {
   private static final int FRAME_COUNT = 40;
   private static final int GRID_COLUMNS = 8;
   private static final int GRID_ROWS = 5;
   private static final int FRAME_SIZE = 128;
   private static final float FRAMES_PER_SECOND = 20.0F;
   private static final int TEXTURE_CACHE_LIMIT = 4;
   private static final ExecutorService executor = Lifecycle.newSingleThreadExecutor("jldlc logo frames", 1);
   private static BufferedImage sheet;
   private static GpuImage baseTexture;
   private static final Map<Integer, GpuImage> atlases = new LinkedHashMap<>();
   private static final Map<Integer, CompletableFuture<BufferedImage>> pending = new LinkedHashMap<>();
   private static final Map<GpuImage, Long> retired = new LinkedHashMap<>();
   private static boolean failed;
   private static final long startNanos = System.nanoTime();

   private AnimatedLogoRenderer() {
   }

   public static boolean draw(GuiGraphics arg, float x, float y, float size, boolean light, int color) {
      if (failed) {
         return false;
      } else {
         releaseRetired();
         Minecraft client = Minecraft.getInstance();
         float guiScale = client.getWindow() != null ? Math.max(1, client.getWindow().getGuiScale()) : 2.0F;
         int framePx = Math.max(8, Math.min(128, Math.round(size * guiScale * FontFace.renderScale())));
         GpuImage image = atlas(framePx);
         int cell = framePx;
         if (image == null) {
            image = baseTexture();
            cell = FRAME_SIZE;
         }

         if (image == null) {
            return false;
         } else {
            float time = (float)(System.nanoTime() - startNanos) / 1.0E9F * FRAMES_PER_SECOND;
            int frame = (int)time % FRAME_COUNT;
            float fraction = time - (int)time;
            drawFrame(arg, image, cell, frame, x, y, size, color);
            if (fraction > 0.02F) {
               drawFrame(arg, image, cell, (frame + 1) % FRAME_COUNT, x, y, size, Colors.mulAlpha(color, fraction));
            }

            return true;
         }
      }
   }

   private static void drawFrame(GuiGraphics arg, GpuImage image, int cell, int frame, float x, float y, float size, int color) {
      int column = frame % GRID_COLUMNS;
      int row = frame / GRID_COLUMNS;
      float u0 = (column * cell + 0.5F) / image.width;
      float v0 = (row * cell + 0.5F) / image.height;
      float u1 = ((column + 1) * cell - 0.5F) / image.width;
      float v1 = ((row + 1) * cell - 0.5F) / image.height;
      Draw2D.imageRegion(arg, image.view, x, y, size, size, 0.0F, u0, v0, u1, v1, color, false);
   }

   private static BufferedImage loadSheet() {
      if (sheet == null) {
         String path = "/jldlc/logo_anim.png";

         try (InputStream inputStream = AnimatedLogoRenderer.class.getResourceAsStream(path)) {
            if (inputStream == null) {
               throw new IllegalStateException("missing " + path);
            }

            sheet = ImageIO.read(inputStream);
            if (sheet == null) {
               throw new IllegalStateException("unreadable " + path);
            }
         } catch (Exception exception) {
            failed = true;
            System.out.println("animated logo unavailable: " + exception);
            return null;
         }
      }

      return sheet;
   }

   private static GpuImage baseTexture() {
      if (baseTexture == null) {
         BufferedImage image = loadSheet();
         if (image == null) {
            return null;
         }

         baseTexture = GpuImage.upload("logo frames", image, false, true);
      }

      return baseTexture;
   }

   private static GpuImage atlas(int framePx) {
      GpuImage cached = atlases.get(framePx);
      if (cached != null) {
         return cached;
      } else {
         CompletableFuture<BufferedImage> future = pending.get(framePx);
         if (future == null) {
            BufferedImage source = loadSheet();
            if (source == null) {
               return null;
            } else {
               pending.put(framePx, CompletableFuture.supplyAsync(() -> buildAtlas(source, framePx), executor));
               return null;
            }
         } else if (!future.isDone()) {
            return null;
         } else {
            pending.remove(framePx);
            BufferedImage image = future.getNow(null);
            if (image == null) {
               return null;
            } else {
               cached = GpuImage.upload("logo frames " + framePx, image, false, true);
               atlases.put(framePx, cached);

               while (atlases.size() > TEXTURE_CACHE_LIMIT) {
                  Iterator<Entry<Integer, GpuImage>> iterator = atlases.entrySet().iterator();
                  GpuImage evicted = iterator.next().getValue();
                  iterator.remove();
                  retired.put(evicted, FrameClock.frame());
               }

               return cached;
            }
         }
      }
   }

   public static synchronized void shutdown() {
      if (baseTexture != null) {
         try {
            baseTexture.close();
         } catch (Throwable ignored) {
         }
         baseTexture = null;
      }
      for (GpuImage image : atlases.values()) {
         try {
            image.close();
         } catch (Throwable ignored) {
         }
      }
      atlases.clear();
      for (Entry<GpuImage, Long> entry : retired.entrySet()) {
         try {
            entry.getKey().close();
         } catch (Throwable ignored) {
         }
      }
      retired.clear();
      pending.clear();
      sheet = null;
      executor.shutdownNow();
   }

   private static void releaseRetired() {
      long frame = FrameClock.frame();
      retired.entrySet().removeIf(entry -> {
         if (frame - entry.getValue() > 3L) {
            entry.getKey().close();
            return true;
         } else {
            return false;
         }
      });
   }

   private static void sharpen(BufferedImage image, float amount) {
      int width = image.getWidth();
      int height = image.getHeight();
      int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
      int[] result = (int[])pixels.clone();

      for (int y = 1; y < height - 1; y++) {
         for (int x = 1; x < width - 1; x++) {
            int pixel = pixels[y * width + x];
            if (pixel >>> 24 >= 160) {
               int red = 0;
               int green = 0;
               int blue = 0;
               int count = 0;

               for (int dy = -1; dy <= 1; dy++) {
                  for (int dx = -1; dx <= 1; dx++) {
                     int neighbor = pixels[(y + dy) * width + x + dx];
                     if (neighbor >>> 24 >= 160) {
                        red += neighbor >> 16 & 0xFF;
                        green += neighbor >> 8 & 0xFF;
                        blue += neighbor & 0xFF;
                        count++;
                     }
                  }
               }

               int r = pixel >> 16 & 0xFF;
               int g = pixel >> 8 & 0xFF;
               int b = pixel & 0xFF;
               r = clamp255(Math.round(r + amount * (r - (float)red / count)));
               g = clamp255(Math.round(g + amount * (g - (float)green / count)));
               b = clamp255(Math.round(b + amount * (b - (float)blue / count)));
               result[y * width + x] = pixel & 0xFF000000 | r << 16 | g << 8 | b;
            }
         }
      }

      image.setRGB(0, 0, width, height, result, 0, width);
   }

   private static int clamp255(int value) {
      return Math.max(0, Math.min(255, value));
   }

   private static BufferedImage buildAtlas(BufferedImage source, int framePx) {
      try {
         BufferedImage atlas = new BufferedImage(GRID_COLUMNS * framePx, GRID_ROWS * framePx, BufferedImage.TYPE_INT_ARGB);

         for (int frame = 0; frame < FRAME_COUNT; frame++) {
            int column = frame % GRID_COLUMNS;
            int row = frame / GRID_COLUMNS;
            BufferedImage frameImage = new BufferedImage(FRAME_SIZE, FRAME_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D extract = frameImage.createGraphics();
            extract.drawImage(
               source,
               0,
               0,
               FRAME_SIZE,
               FRAME_SIZE,
               column * FRAME_SIZE,
               row * FRAME_SIZE,
               (column + 1) * FRAME_SIZE,
               (row + 1) * FRAME_SIZE,
               null
            );
            extract.dispose();
            BufferedImage scaled = frameImage;

            while (scaled.getWidth() / 2 >= framePx) {
               int half = scaled.getWidth() / 2;
               BufferedImage next = new BufferedImage(half, half, BufferedImage.TYPE_INT_ARGB);
               Graphics2D graphics = next.createGraphics();
               graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
               graphics.drawImage(scaled, 0, 0, half, half, null);
               graphics.dispose();
               scaled = next;
            }

            Graphics2D target = atlas.createGraphics();
            if (scaled.getWidth() != framePx) {
               Image image = scaled.getScaledInstance(framePx, framePx, Image.SCALE_AREA_AVERAGING);
               target.drawImage(image, column * framePx, row * framePx, null);
            } else {
               target.drawImage(scaled, column * framePx, row * framePx, null);
            }

            target.dispose();
         }

         if (framePx < 80) {
            sharpen(atlas, framePx < 48 ? 0.55F : 0.3F);
         }

         LogoTextureCache.bleed(atlas);
         return atlas;
      } catch (Throwable throwable) {
         System.out.println("logo frames at " + framePx + " px failed: " + throwable);
         return null;
      }
   }
}
