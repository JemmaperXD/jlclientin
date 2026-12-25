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
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class LogoTextureCache {
   private static final int upu = 3;
   private static final Map<Integer, GpuImage> cacheBySize = new LinkedHashMap<>();
   private static BufferedImage sourceImage;
   private static boolean failed;
   private static final Map<GpuImage, Long> retired = new LinkedHashMap<>();

   private LogoTextureCache() {
   }

   public static boolean draw(GuiGraphics arg, float f, float g, float h, int i) {
      GpuImage uok2 = obtain(h);
      if (uok2 == null) {
         return false;
      } else {
         Draw2D.image(arg, uok2.view, f, g, h, h, 0.0F, i);
         return true;
      }
   }

   private static GpuImage obtain(float f) {
      if (failed) {
         return null;
      } else {
         Minecraft client = Minecraft.getInstance();
         float f2 = client.getWindow() != null ? Math.max(1, client.getWindow().getGuiScale()) : 2.0F;
         int i = Math.max(8, Math.min(512, Math.round(f * f2 * FontFace.renderScale())));
         GpuImage uok2 = cacheBySize.get(i);
         if (uok2 != null) {
            return uok2;
         } else {
            try {
               if (sourceImage == null) {
                  try (InputStream inputStream = LogoTextureCache.class.getResourceAsStream("/jldlc/logo.png")) {
                     if (inputStream == null) {
                        throw new IllegalStateException("missing /jldlc/logo.png");
                     }

                     sourceImage = ImageIO.read(inputStream);
                  }
               }

               uok2 = GpuImage.upload("logo " + i, buildMip(sourceImage, i), false, true);
            } catch (Throwable throwable) {
               failed = true;
               System.out.println("logo unavailable: " + throwable);
               return null;
            }

            cacheBySize.put(i, uok2);

            while (cacheBySize.size() > 3) {
               Iterator iter = cacheBySize.entrySet().iterator();
               GpuImage uok3 = (GpuImage)((Entry)iter.next()).getValue();
               iter.remove();
               retired.put(uok3, FrameClock.frame());
            }

            evictStale();
            return uok2;
         }
      }
   }

   private static void evictStale() {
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

   private static BufferedImage buildMip(BufferedImage bufferedImage, int i) {
      BufferedImage bufferedImage2 = new BufferedImage(bufferedImage.getWidth(), bufferedImage.getHeight(), BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics2D = bufferedImage2.createGraphics();
      graphics2D.drawImage(bufferedImage, 0, 0, null);
      graphics2D.dispose();

      while (bufferedImage2.getWidth() / 2 >= i) {
         int i2 = bufferedImage2.getWidth() / 2;
         BufferedImage bufferedImage3 = new BufferedImage(i2, i2, BufferedImage.TYPE_INT_ARGB);
         Graphics2D graphics2D2 = bufferedImage3.createGraphics();
         graphics2D2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         graphics2D2.drawImage(bufferedImage2, 0, 0, i2, i2, null);
         graphics2D2.dispose();
         bufferedImage2 = bufferedImage3;
      }

      BufferedImage bufferedImage4 = new BufferedImage(i, i, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics2D3 = bufferedImage4.createGraphics();
      if (bufferedImage2.getWidth() != i) {
         Image image = bufferedImage2.getScaledInstance(i, i, 16);
         graphics2D3.drawImage(image, 0, 0, null);
      } else {
         graphics2D3.drawImage(bufferedImage2, 0, 0, null);
      }

      graphics2D3.dispose();
      bleed(bufferedImage4);
      return bufferedImage4;
   }

   static void bleed(BufferedImage bufferedImage) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);

      for (int i3 = 0; i3 < 2; i3++) {
         int[] is2 = (int[])is.clone();

         for (int i4 = 0; i4 < i2; i4++) {
            for (int i5 = 0; i5 < i; i5++) {
               int i6 = i4 * i + i5;
               if (is[i6] >>> 24 == 0) {
                  int i7 = 0;
                  int i8 = 0;
                  int i9 = 0;
                  int i10 = 0;

                  for (int i11 = -1; i11 <= 1; i11++) {
                     for (int i12 = -1; i12 <= 1; i12++) {
                        int i13 = i5 + i12;
                        int i14 = i4 + i11;
                        if (i13 >= 0 && i14 >= 0 && i13 < i && i14 < i2) {
                           int i15 = is[i14 * i + i13];
                           if (i15 >>> 24 != 0 || (i15 & 16777215) != 0) {
                              i7 += i15 >> 16 & 0xFF;
                              i8 += i15 >> 8 & 0xFF;
                              i9 += i15 & 0xFF;
                              i10++;
                           }
                        }
                     }
                  }

                  if (i10 > 0) {
                     is2[i6] = i7 / i10 << 16 | i8 / i10 << 8 | i9 / i10;
                  }
               }
            }
         }

         is = is2;
      }

      bufferedImage.setRGB(0, 0, i, i2, is, 0, i);
   }
}
