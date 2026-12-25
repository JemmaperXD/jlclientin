package jldlc.internal;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

public final class MenuArtCache {
   private static final int jzi = 1920;
   private static final int jzj = 2560;
   private static final int jzk = 320;
   private static final ExecutorService artExecutor = Lifecycle.newSingleThreadExecutor("jldlc menu art");
   private static final ExecutorService thumbExecutor = Lifecycle.newFixedThreadPool("jldlc menu thumbs", 3, 1);
   private static final Map<String, CompletableFuture<BufferedImage[]>> pendingArt = new HashMap<>();
   private static final Map<String, BackdropArt> cache = new HashMap<>();
   private static final List<GpuImage> toClose = new ArrayList<>();
   private static final List<Long> toCloseFrames = new ArrayList<>();
   private static final List<String> failed = new ArrayList<>();
   private static final Map<String, CompletableFuture<BufferedImage>> pendingThumbs = new HashMap<>();
   private static final Map<String, GpuImage> thumbCache = new HashMap<>();

   private MenuArtCache() {
   }

   public static synchronized void preload(String string) {
      if (!cache.containsKey(string) && !pendingArt.containsKey(string) && !failed.contains(string)) {
         pendingArt.put(string, CompletableFuture.supplyAsync(() -> decodeArt(string), artExecutor));
      }
   }

   public static synchronized boolean decoded(String string) {
      CompletableFuture completableFuture = pendingArt.get(string);
      return cache.containsKey(string) || failed.contains(string) || completableFuture != null && completableFuture.isDone();
   }

   public static synchronized BackdropArt get(String string) {
      closeExpired();
      BackdropArt jza2 = cache.get(string);
      if (jza2 != null) {
         return withVideoFrame(string, jza2);
      } else {
         preload(string);
         CompletableFuture completableFuture = pendingArt.get(string);
         if (completableFuture != null && completableFuture.isDone()) {
            pendingArt.remove(string);
            BufferedImage[] bufferedImages = (BufferedImage[])completableFuture.getNow(null);
            if (bufferedImages == null) {
               failed.add(string);
               return null;
            } else {
               try {
                  jza2 = new BackdropArt(
                     GpuImage.upload("menu " + string, bufferedImages[0], false), GpuImage.upload("menu blur " + string, bufferedImages[1], false)
                  );
               } catch (Throwable throwable) {
                  failed.add(string);
                  System.out
                     .println(
                        "menu picture "
                           + string
                           + " can't be uploaded: "
                           + throwable
                     );
                  return null;
               }

               cache.put(string, jza2);
               return withVideoFrame(string, jza2);
            }
         } else {
            return null;
         }
      }
   }

   private static BackdropArt withVideoFrame(String string, BackdropArt arg) {
      MenuBackground kbs2 = MenuBackground.byKey(string);
      int i = kbs2 != null ? kbs2.fill : -1;
      if (!VideoWallpaper.is(string)) {
         return i >= 0 ? new BackdropArt(arg.sharp(), arg.blur(), false, i) : arg;
      } else {
         GpuImage uok2 = VideoWallpaper.get(string.substring("video:".length())).frame();
         return new BackdropArt(uok2 != null ? uok2 : arg.sharp(), arg.blur(), uok2 != null, i);
      }
   }

   public static synchronized GpuImage thumb(String string) {
      GpuImage uok2 = thumbCache.get(string);
      if (uok2 == null && !failed.contains(string)) {
         CompletableFuture completableFuture = pendingThumbs.computeIfAbsent(string, stringx -> CompletableFuture.supplyAsync(() -> {
            try {
               BufferedImage var1x = readSubsampled(stringx, 320);
               return var1x == null ? null : scaleDown(var1x, 320, Math.round(320.0F * var1x.getHeight() / var1x.getWidth()));
            } catch (Throwable var2x) {
               return null;
            }
         }, thumbExecutor));
         if (!completableFuture.isDone()) {
            return null;
         } else {
            pendingThumbs.remove(string);
            BufferedImage bufferedImage = (BufferedImage)completableFuture.getNow(null);
            if (bufferedImage == null) {
               failed.add(string);
               return null;
            } else {
               uok2 = GpuImage.upload("menu thumb " + string, bufferedImage, false);
               thumbCache.put(string, uok2);
               return uok2;
            }
         }
      } else {
         return uok2;
      }
   }

   public static synchronized boolean warm(String string) {
      return get(string) != null || failed.contains(string);
   }

   public static synchronized boolean warmThumb(String string) {
      return thumb(string) != null || failed.contains(string);
   }

   public static synchronized void releaseExcept(String... strings) {
      pendingArt.keySet().removeIf(string -> !Arrays.asList(strings).contains(string));
      Iterator iter = cache.entrySet().iterator();

      while (iter.hasNext()) {
         Entry entry = (Entry)iter.next();
         boolean flag = false;

         for (String text : strings) {
            flag |= ((String)entry.getKey()).equals(text);
         }

         if (!flag) {
            scheduleClose(((BackdropArt)entry.getValue()).sharp());
            scheduleClose(((BackdropArt)entry.getValue()).blur());
            iter.remove();
         }
      }
   }

   public static synchronized void shutdown() {
      for (Entry<String, BackdropArt> entry : cache.entrySet()) {
         safeClose(entry.getValue().sharp());
         safeClose(entry.getValue().blur());
      }
      for (GpuImage image : thumbCache.values()) {
         safeClose(image);
      }
      for (GpuImage image : toClose) {
         safeClose(image);
      }
      cache.clear();
      thumbCache.clear();
      toClose.clear();
      toCloseFrames.clear();
      pendingArt.clear();
      pendingThumbs.clear();
      failed.clear();
      artExecutor.shutdownNow();
      thumbExecutor.shutdownNow();
   }

   private static void safeClose(GpuImage image) {
      if (image != null) {
         try {
            image.close();
         } catch (Throwable ignored) {
         }
      }
   }

   private static void scheduleClose(GpuImage arg) {
      toClose.add(arg);
      toCloseFrames.add(FrameClock.frame());
   }

   private static void closeExpired() {
      long l = FrameClock.frame();

      for (int i = toClose.size() - 1; i >= 0; i--) {
         if (l - toCloseFrames.get(i) > 3L) {
            toClose.remove(i).close();
            toCloseFrames.remove(i);
         }
      }
   }

   private static BufferedImage[] decodeArt(String string) {
      try {
         BufferedImage bufferedImage = readImage(string);
         if (bufferedImage == null) {
            System.out.println("menu picture " + string + " is missing");
            return null;
         } else {
            int i = Math.max(1920, Math.min(2560, bufferedImage.getWidth()));
            int i2 = Math.round((float)(i * bufferedImage.getHeight()) / bufferedImage.getWidth());
            BufferedImage bufferedImage2 = bufferedImage.getWidth() * 1.3F < i ? upscaleArt(bufferedImage, i, i2) : scaleDown(bufferedImage, i, i2);
            short s = 320;
            int i3 = Math.max(8, Math.round((float)(s * i2) / i));
            BufferedImage bufferedImage3 = gaussianBlur(scaleDown(bufferedImage2, s, i3), 3.2F);
            return new BufferedImage[]{bufferedImage2, bufferedImage3};
         }
      } catch (Throwable throwable) {
         System.out.println("menu picture " + string + " can't be read: " + throwable);
         return null;
      }
   }

   private static BufferedImage readImage(String string) throws Exception {
      BufferedImage bufferedImage;
      try (InputStream inputStream = openStream(string)) {
         bufferedImage = inputStream == null ? null : ImageIO.read(inputStream);
      }

      return bufferedImage;
   }

   private static BufferedImage readSubsampled(String string, int i) throws Exception {
      BufferedImage bufferedImage;
      try (
         InputStream inputStream = openStream(string);
         ImageInputStream imageInputStream = inputStream == null ? null : ImageIO.createImageInputStream(inputStream);
      ) {
         if (imageInputStream == null) {
            return null;
         }

         Iterator iter = ImageIO.getImageReaders(imageInputStream);
         if (!iter.hasNext()) {
            return null;
         }

         ImageReader imageReader = (ImageReader)iter.next();

         try {
            imageReader.setInput(imageInputStream, true, true);
            int i2 = Math.max(1, imageReader.getWidth(0) / (i * 2));
            ImageReadParam imageReadParam = imageReader.getDefaultReadParam();
            imageReadParam.setSourceSubsampling(i2, i2, 0, 0);
            bufferedImage = imageReader.read(0, imageReadParam);
         } finally {
            imageReader.dispose();
         }
      }

      return bufferedImage;
   }

   private static InputStream openStream(String string) throws Exception {
      String text = MenuBackground.resource(string);

      try {
         return ModResourceOpener.open(text.substring(0, text.length() - 4) + ".png");
      } catch (Exception exception) {
         return ModResourceOpener.open(text);
      }
   }

   private static BufferedImage scaleDown(BufferedImage bufferedImage, int i, int j) {
      BufferedImage bufferedImage2 = bufferedImage;
      int i2 = bufferedImage.getWidth();

      int i3;
      for (i3 = bufferedImage.getHeight(); i2 / 2 >= i && i3 / 2 >= j; bufferedImage2 = scaleTo(bufferedImage2, i2, i3)) {
         i2 /= 2;
         i3 /= 2;
      }

      return i2 == i && i3 == j && bufferedImage2.getType() == 1 ? bufferedImage2 : scaleTo(bufferedImage2, i, j);
   }

   private static BufferedImage upscaleArt(BufferedImage bufferedImage, int i, int j) {
      BufferedImage bufferedImage2 = bilateralFilter(toIntRgb(bufferedImage));
      int i2 = bufferedImage2.getWidth();

      for (int i3 = bufferedImage2.getHeight(); i2 * 1.5F < i; bufferedImage2 = scaleTo(bufferedImage2, i2, i3)) {
         i2 = Math.round(i2 * 1.5F);
         i3 = Math.round(i3 * 1.5F);
      }

      bufferedImage2 = scaleTo(bufferedImage2, i, j);
      return unsharpMask(bufferedImage2, 1.4F, 0.75F, 2.5F);
   }

   private static BufferedImage toIntRgb(BufferedImage bufferedImage) {
      return bufferedImage.getType() == 1 ? bufferedImage : scaleTo(bufferedImage, bufferedImage.getWidth(), bufferedImage.getHeight());
   }

   private static BufferedImage bilateralFilter(BufferedImage bufferedImage) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);
      int[] is2 = new int[is.length];
      float f = 14.0F;
      float[] fs = new float[25];

      for (int i3 = -2; i3 <= 2; i3++) {
         for (int i4 = -2; i4 <= 2; i4++) {
            fs[(i3 + 2) * 5 + i4 + 2] = (float)Math.exp(-(i4 * i4 + i3 * i3) / 2.42F);
         }
      }

      for (int i16 = 0; i16 < i2; i16++) {
         for (int i17 = 0; i17 < i; i17++) {
            int i5 = is[i16 * i + i17];
            int i6 = i5 >> 16 & 0xFF;
            int i7 = i5 >> 8 & 0xFF;
            int i8 = i5 & 0xFF;
            float f2 = 0.0F;
            float f3 = 0.0F;
            float f4 = 0.0F;
            float f5 = 0.0F;

            for (int i9 = -2; i9 <= 2; i9++) {
               int i10 = Math.min(i2 - 1, Math.max(0, i16 + i9));

               for (int i11 = -2; i11 <= 2; i11++) {
                  int i12 = is[i10 * i + Math.min(i - 1, Math.max(0, i17 + i11))];
                  int i13 = i12 >> 16 & 0xFF;
                  int i14 = i12 >> 8 & 0xFF;
                  int i15 = i12 & 0xFF;
                  float f6 = ((i13 - i6) * (i13 - i6) + (i14 - i7) * (i14 - i7) + (i15 - i8) * (i15 - i8)) / 3.0F;
                  float f7 = fs[(i9 + 2) * 5 + i11 + 2] * (float)Math.exp(-f6 / (2.0F * f * f));
                  f2 += i13 * f7;
                  f3 += i14 * f7;
                  f4 += i15 * f7;
                  f5 += f7;
               }
            }

            is2[i16 * i + i17] = 0xFF000000 | clamp255(f2 / f5) << 16 | clamp255(f3 / f5) << 8 | clamp255(f4 / f5);
         }
      }

      BufferedImage bufferedImage2 = new BufferedImage(i, i2, 1);
      bufferedImage2.setRGB(0, 0, i, i2, is2, 0, i);
      return bufferedImage2;
   }

   private static BufferedImage unsharpMask(BufferedImage bufferedImage, float f, float g, float h) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);
      int[] is2 = gaussianBlur(bufferedImage, f).getRGB(0, 0, i, i2, null, 0, i);

      for (int i3 = 0; i3 < is.length; i3++) {
         int i4 = is[i3];
         int i5 = is2[i3];
         int i6 = unsharpChannel(i4 >> 16 & 0xFF, i5 >> 16 & 0xFF, g, h);
         int i7 = unsharpChannel(i4 >> 8 & 0xFF, i5 >> 8 & 0xFF, g, h);
         int i8 = unsharpChannel(i4 & 0xFF, i5 & 0xFF, g, h);
         is[i3] = 0xFF000000 | i6 << 16 | i7 << 8 | i8;
      }

      BufferedImage bufferedImage2 = new BufferedImage(i, i2, 1);
      bufferedImage2.setRGB(0, 0, i, i2, is, 0, i);
      return bufferedImage2;
   }

   private static int unsharpChannel(int i, int j, float f, float g) {
      float f2 = i - j;
      float f3 = Math.min(1.0F, Math.max(0.0F, (Math.abs(f2) - g) / g));
      return clamp255(i + f2 * f * f3);
   }

   private static BufferedImage scaleTo(BufferedImage bufferedImage, int i, int j) {
      BufferedImage bufferedImage2 = new BufferedImage(Math.max(1, i), Math.max(1, j), 1);
      Graphics2D graphics2D = bufferedImage2.createGraphics();
      graphics2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      graphics2D.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      graphics2D.drawImage(bufferedImage, 0, 0, bufferedImage2.getWidth(), bufferedImage2.getHeight(), null);
      graphics2D.dispose();
      return bufferedImage2;
   }

   private static BufferedImage gaussianBlur(BufferedImage bufferedImage, float f) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int i3 = Math.max(1, (int)Math.ceil(f * 2.8F));
      float[] fs = new float[i3 * 2 + 1];
      float f2 = 0.0F;

      for (int i4 = -i3; i4 <= i3; i4++) {
         fs[i4 + i3] = (float)Math.exp(-(i4 * i4) / (2.0F * f * f));
         f2 += fs[i4 + i3];
      }

      for (int i9 = 0; i9 < fs.length; i9++) {
         fs[i9] /= f2;
      }

      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);
      float[][] fs2 = new float[3][i * i2];

      for (int i5 = 0; i5 < is.length; i5++) {
         fs2[0][i5] = is[i5] >> 16 & 0xFF;
         fs2[1][i5] = is[i5] >> 8 & 0xFF;
         fs2[2][i5] = is[i5] & 0xFF;
      }

      float[] fs4 = new float[i * i2];

      for (float[] fs3 : fs2) {
         for (int i6 = 0; i6 < i2; i6++) {
            for (int i7 = 0; i7 < i; i7++) {
               float f3 = 0.0F;

               for (int i8 = -i3; i8 <= i3; i8++) {
                  f3 += fs3[i6 * i + Math.min(i - 1, Math.max(0, i7 + i8))] * fs[i8 + i3];
               }

               fs4[i6 * i + i7] = f3;
            }
         }

         for (int i11 = 0; i11 < i; i11++) {
            for (int i12 = 0; i12 < i2; i12++) {
               float f4 = 0.0F;

               for (int i13 = -i3; i13 <= i3; i13++) {
                  f4 += fs4[Math.min(i2 - 1, Math.max(0, i12 + i13)) * i + i11] * fs[i13 + i3];
               }

               fs3[i12 * i + i11] = f4;
            }
         }
      }

      for (int i10 = 0; i10 < is.length; i10++) {
         is[i10] = 0xFF000000 | clamp255(fs2[0][i10]) << 16 | clamp255(fs2[1][i10]) << 8 | clamp255(fs2[2][i10]);
      }

      BufferedImage bufferedImage2 = new BufferedImage(i, i2, 1);
      bufferedImage2.setRGB(0, 0, i, i2, is, 0, i);
      return bufferedImage2;
   }

   private static int clamp255(float f) {
      return Math.max(0, Math.min(255, Math.round(f)));
   }
}
