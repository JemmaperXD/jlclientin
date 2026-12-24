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
   private static final int FRAME_COUNT = 60;
   private static final int GRID_COLUMNS = 10;
   private static final int FRAME_SIZE = 128;
   private static final float FRAMES_PER_SECOND = 10.0F;
   private static final int TEXTURE_CACHE_LIMIT = 4;
   private static final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "jldlc logo frames");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });
   private static final BufferedImage[] sheets = new BufferedImage[2];
   private static final GpuImage[] baseTextures = new GpuImage[2];
   private static final Map<Integer, GpuImage> atlases = new LinkedHashMap<>();
   private static final Map<Integer, CompletableFuture<BufferedImage>> pending = new LinkedHashMap<>();
   private static final Map<GpuImage, Long> retired = new LinkedHashMap<>();
   private static boolean failed;
   private static final long startNanos = System.nanoTime();

   private AnimatedLogoRenderer() {
   }

   public static boolean draw(GuiGraphics arg, float f, float g, float h, boolean bl, int i) {
      if (failed) {
         return false;
      } else {
         releaseRetired();
         int i2 = bl ? 1 : 0;
         Minecraft client = Minecraft.getInstance();
         float f2 = client.getWindow() != null ? Math.max(1, client.getWindow().getGuiScale()) : 2.0F;
         int i3 = Math.max(8, Math.min(128, Math.round(h * f2 * FontFace.renderScale())));
         GpuImage uok2 = atlas(i2, i3);
         int i4 = i3;
         if (uok2 == null) {
            uok2 = baseTexture(i2);
            i4 = 128;
         }

         if (uok2 == null) {
            return false;
         } else {
            float f3 = (float)(System.nanoTime() - startNanos) / 1.0E9F * 10.0F;
            int i5 = (int)f3 % 60;
            float f4 = f3 - (int)f3;
            drawFrame(arg, uok2, i4, i5, f, g, h, i);
            if (f4 > 0.02F) {
               drawFrame(arg, uok2, i4, (i5 + 1) % 60, f, g, h, Colors.mulAlpha(i, f4));
            }

            return true;
         }
      }
   }

   private static void drawFrame(GuiGraphics arg, GpuImage arg2, int i, int j, float f, float g, float h, int k) {
      int i2 = j % 10;
      int i3 = j / 10;
      float f2 = (i2 * i + 0.5F) / arg2.width;
      float f3 = (i3 * i + 0.5F) / arg2.height;
      float f4 = ((i2 + 1) * i - 0.5F) / arg2.width;
      float f5 = ((i3 + 1) * i - 0.5F) / arg2.height;
      Draw2D.imageRegion(arg, arg2.view, f, g, h, h, 0.0F, f2, f3, f4, f5, k, false);
   }

   private static BufferedImage loadSheet(int i) {
      if (sheets[i] == null) {
         String text = i == 1 ? "/jldlc/logo_anim_ink.png" : "/jldlc/logo_anim_silver.png";

         try (InputStream inputStream = AnimatedLogoRenderer.class.getResourceAsStream(text)) {
            if (inputStream == null) {
               throw new IllegalStateException("missing " + text);
            }

            sheets[i] = ImageIO.read(inputStream);
         } catch (Exception exception) {
            failed = true;
            System.out.println("animated logo unavailable: " + exception);
            return null;
         }
      }

      return sheets[i];
   }

   private static GpuImage baseTexture(int i) {
      if (baseTextures[i] == null) {
         BufferedImage bufferedImage = loadSheet(i);
         if (bufferedImage == null) {
            return null;
         }

         baseTextures[i] = GpuImage.upload("logo frames " + i, bufferedImage, false, true);
      }

      return baseTextures[i];
   }

   private static GpuImage atlas(int i, int j) {
      int i2 = i * 1000 + j;
      GpuImage uok2 = atlases.get(i2);
      if (uok2 != null) {
         return uok2;
      } else {
         CompletableFuture completableFuture = pending.get(i2);
         if (completableFuture == null) {
            BufferedImage bufferedImage2 = loadSheet(i);
            if (bufferedImage2 == null) {
               return null;
            } else {
               pending.put(i2, CompletableFuture.supplyAsync(() -> buildAtlas(bufferedImage2, j), executor));
               return null;
            }
         } else if (!completableFuture.isDone()) {
            return null;
         } else {
            pending.remove(i2);
            BufferedImage bufferedImage = (BufferedImage)completableFuture.getNow(null);
            if (bufferedImage == null) {
               return null;
            } else {
               uok2 = GpuImage.upload("logo frames " + i2, bufferedImage, false, true);
               atlases.put(i2, uok2);

               while (atlases.size() > 4) {
                  Iterator iter = atlases.entrySet().iterator();
                  GpuImage uok3 = (GpuImage)((Entry)iter.next()).getValue();
                  iter.remove();
                  retired.put(uok3, FrameClock.frame());
               }

               return uok2;
            }
         }
      }
   }

   private static void releaseRetired() {
      long l = FrameClock.frame();
      retired.entrySet().removeIf(entry -> {
         if (l - entry.getValue() > 3L) {
            entry.getKey().close();
            return true;
         } else {
            return false;
         }
      });
   }

   private static void sharpen(BufferedImage bufferedImage, float f) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);
      int[] is2 = (int[])is.clone();

      for (int i3 = 1; i3 < i2 - 1; i3++) {
         for (int i4 = 1; i4 < i - 1; i4++) {
            int i5 = is[i3 * i + i4];
            if (i5 >>> 24 >= 160) {
               int i6 = 0;
               int i7 = 0;
               int i8 = 0;
               int i9 = 0;

               for (int i10 = -1; i10 <= 1; i10++) {
                  for (int i11 = -1; i11 <= 1; i11++) {
                     int i12 = is[(i3 + i10) * i + i4 + i11];
                     if (i12 >>> 24 >= 160) {
                        i6 += i12 >> 16 & 0xFF;
                        i7 += i12 >> 8 & 0xFF;
                        i8 += i12 & 0xFF;
                        i9++;
                     }
                  }
               }

               int i13 = i5 >> 16 & 0xFF;
               int i14 = i5 >> 8 & 0xFF;
               int i15 = i5 & 0xFF;
               i13 = clamp255(Math.round(i13 + f * (i13 - (float)i6 / i9)));
               i14 = clamp255(Math.round(i14 + f * (i14 - (float)i7 / i9)));
               i15 = clamp255(Math.round(i15 + f * (i15 - (float)i8 / i9)));
               is2[i3 * i + i4] = i5 & 0xFF000000 | i13 << 16 | i14 << 8 | i15;
            }
         }
      }

      bufferedImage.setRGB(0, 0, i, i2, is2, 0, i);
   }

   private static int clamp255(int i) {
      return Math.max(0, Math.min(255, i));
   }

   private static BufferedImage buildAtlas(BufferedImage bufferedImage, int i) {
      try {
         byte b = 6;
         BufferedImage bufferedImage2 = new BufferedImage(10 * i, b * i, 2);

         for (int i2 = 0; i2 < 60; i2++) {
            int i3 = i2 % 10;
            int i4 = i2 / 10;
            BufferedImage bufferedImage3 = new BufferedImage(128, 128, 3);
            Graphics2D graphics2D = bufferedImage3.createGraphics();
            graphics2D.drawImage(bufferedImage.getSubimage(i3 * 128, i4 * 128, 128, 128), 0, 0, null);
            graphics2D.dispose();
            BufferedImage bufferedImage4 = bufferedImage3;

            while (bufferedImage4.getWidth() / 2 >= i) {
               int i5 = bufferedImage4.getWidth() / 2;
               BufferedImage bufferedImage5 = new BufferedImage(i5, i5, 3);
               Graphics2D graphics2D2 = bufferedImage5.createGraphics();
               graphics2D2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
               graphics2D2.drawImage(bufferedImage4, 0, 0, i5, i5, null);
               graphics2D2.dispose();
               bufferedImage4 = bufferedImage5;
            }

            Graphics2D graphics2D3 = bufferedImage2.createGraphics();
            if (bufferedImage4.getWidth() != i) {
               Image image = bufferedImage4.getScaledInstance(i, i, 16);
               graphics2D3.drawImage(image, i3 * i, i4 * i, null);
            } else {
               graphics2D3.drawImage(bufferedImage4, i3 * i, i4 * i, null);
            }

            graphics2D3.dispose();
         }

         if (i < 80) {
            sharpen(bufferedImage2, i < 48 ? 0.55F : 0.3F);
         }

         LogoTextureCache.bleed(bufferedImage2);
         return bufferedImage2;
      } catch (Throwable throwable) {
         System.out.println("logo frames at " + i + " px failed: " + throwable);
         return null;
      }
   }
}
