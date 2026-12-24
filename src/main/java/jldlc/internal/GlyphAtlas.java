package jldlc.internal;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import com.mojang.blaze3d.platform.NativeImage;

public final class GlyphAtlas {
   static final String TEXT_CHARSET = buildCharset();
   private static final int vfl = 1;
   private static final int vfm = 1;
   private static final float GAMMA = 0.86F;
   final float pixelsPerUnit;
   final float ascent;
   final float descent;
   final float capHeight;
   final GpuTextureView view;
   private final GpuTexture texture;
   private final Int2ObjectOpenHashMap<GlyphMetrics> glyphs;
   private final Font font;

   private GlyphAtlas(
      float f, float g, float h, float i, GpuTexture gpuTexture, GpuTextureView gpuTextureView, Int2ObjectOpenHashMap<GlyphMetrics> int2ObjectOpenHashMap, Font font
   ) {
      this.pixelsPerUnit = f;
      this.ascent = g;
      this.descent = h;
      this.capHeight = i;
      this.texture = gpuTexture;
      this.view = gpuTextureView;
      this.glyphs = int2ObjectOpenHashMap;
      this.font = font;
   }

   GlyphMetrics glyph(int i) {
      GlyphMetrics vev2 = (GlyphMetrics)this.glyphs.get(i);
      if (vev2 == null && i != 63) {
         vev2 = (GlyphMetrics)this.glyphs.get(63);
      }

      return vev2;
   }

   boolean has(int i) {
      return this.glyphs.containsKey(i);
   }

   boolean canDisplay(int i) {
      return this.font.canDisplay(i);
   }

   void close() {
      this.view.close();
      this.texture.close();
   }

   static GlyphAtlas build(String string, Font font, float f, float g, String string2, boolean bl) {
      Font font2 = font.deriveFont(f * g);
      FontRenderContext fontRenderContext = new FontRenderContext(null, true, true);
      ArrayList list = new ArrayList();
      BitSet bitSet = new BitSet();
      int i = 0;

      while (i < string2.length()) {
         int i2 = string2.codePointAt(i);
         i += Character.charCount(i2);
         if (i2 >= 65536 || !bitSet.get(i2)) {
            if (i2 < 65536) {
               bitSet.set(i2);
            }

            if (font2.canDisplay(i2) || i2 == 32) {
               GlyphVector glyphVector = font2.createGlyphVector(fontRenderContext, new String(Character.toChars(i2)));
               Rectangle rectangle = glyphVector.getPixelBounds(fontRenderContext, 0.0F, 0.0F);
               float f2 = (float)glyphVector.getGlyphPosition(glyphVector.getNumGlyphs()).getX();
               list.add(new GlyphRaster(i2, glyphVector, rectangle, f2));
            }
         }
      }

      short s = 256;

      while (true) {
         int i10 = layoutAtlas(list, s);
         if (i10 <= s || s >= 4096) {
            i10 = Math.max(16, nextPow2(i10));
            BufferedImage bufferedImage = new BufferedImage(s, i10, 2);
            Graphics2D graphics2D = bufferedImage.createGraphics();
            graphics2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics2D.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics2D.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            graphics2D.setColor(Color.WHITE);
            Int2ObjectOpenHashMap int2ObjectOpenHashMap = new Int2ObjectOpenHashMap();
            float f3 = 1.0F / g;

            for (GlyphRaster vfh2 : (Iterable<GlyphRaster>)(list)) {
               if (vfh2.bounds.width > 0 && vfh2.bounds.height > 0) {
                  graphics2D.drawGlyphVector(vfh2.vector, vfh2.x + 1 - vfh2.bounds.x, vfh2.y + 1 - vfh2.bounds.y);
                  int i3 = vfh2.bounds.width + 2;
                  int i4 = vfh2.bounds.height + 2;
                  int2ObjectOpenHashMap.put(
                     vfh2.cp,
                     new GlyphMetrics(
                        (float)vfh2.x / s,
                        (float)vfh2.y / i10,
                        (float)(vfh2.x + i3) / s,
                        (float)(vfh2.y + i4) / i10,
                        (vfh2.bounds.x - 1) * f3,
                        (vfh2.bounds.y - 1) * f3,
                        i3 * f3,
                        i4 * f3,
                        vfh2.advance * f3
                     )
                  );
               } else {
                  int2ObjectOpenHashMap.put(vfh2.cp, new GlyphMetrics(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, vfh2.advance * f3));
               }
            }

            graphics2D.dispose();
            LineMetrics lineMetrics = font2.getLineMetrics("Hgy", fontRenderContext);
            float f4 = lineMetrics.getAscent() * f3;
            float f5 = lineMetrics.getDescent() * f3;
            float f6;
            if (bl) {
               f6 = f * 0.9F;
               f4 = f;
               f5 = 0.0F;
            } else {
               Rectangle rectangle2 = font2.createGlyphVector(fontRenderContext, "H").getPixelBounds(fontRenderContext, 0.0F, 0.0F);
               f6 = rectangle2.height > 0 ? rectangle2.height * f3 : f4 * 0.72F;
            }

            int[] is2 = ((DataBufferInt)bufferedImage.getRaster().getDataBuffer()).getData();
            int[] is = new int[256];

            for (int i5 = 0; i5 < 256; i5++) {
               is[i5] = Math.round((float)Math.pow(i5 / 255.0F, 0.86F) * 255.0F);
            }

            GpuDevice gpuDevice = RenderSystem.getDevice();
            GpuTexture gpuTexture = gpuDevice.createTexture(() -> "jldlc font " + string, 5, TextureFormat.RGBA8, s, i10, 1, 1);
            NativeImage nativeImage = new NativeImage(s, i10, false);

            try {
               for (int i6 = 0; i6 < i10; i6++) {
                  int i7 = i6 * s;

                  for (int i8 = 0; i8 < s; i8++) {
                     int i9 = is[is2[i7 + i8] >>> 24 & 0xFF];
                     nativeImage.setPixel(i8, i6, i9 << 24 | 16777215);
                  }
               }

               RenderSystem.getDevice().createCommandEncoder().writeToTexture(gpuTexture, nativeImage);
            } catch (Throwable throwable2) {
               try {
                  nativeImage.close();
               } catch (Throwable throwable) {
                  throwable2.addSuppressed(throwable);
               }

               throw throwable2;
            }

            nativeImage.close();
            GpuTextureView gpuTextureView = gpuDevice.createTextureView(gpuTexture);
            return new GlyphAtlas(g, f4, f5, f6, gpuTexture, gpuTextureView, int2ObjectOpenHashMap, font2);
         }

         s *= 2;
      }
   }

   private static int layoutAtlas(List<GlyphRaster> list, int i) {
      int i2 = 1;
      int i3 = 1;
      int i4 = 0;

      for (GlyphRaster vfh2 : list) {
         if (vfh2.bounds.width > 0 && vfh2.bounds.height > 0) {
            int i5 = vfh2.bounds.width + 2;
            int i6 = vfh2.bounds.height + 2;
            if (i2 + i5 + 1 > i) {
               i2 = 1;
               i3 += i4 + 1;
               i4 = 0;
            }

            vfh2.x = i2;
            vfh2.y = i3;
            i2 += i5 + 1;
            i4 = Math.max(i4, i6);
         }
      }

      return i3 + i4 + 1;
   }

   private static int nextPow2(int i) {
      int b = 1;

      while (b < i) {
         b <<= 1;
      }

      return b;
   }

   private static String buildCharset() {
      StringBuilder stringBuilder = new StringBuilder();

      for (int i = 32; i < 127; i++) {
         stringBuilder.append((char)i);
      }

      for (int i2 = 1040; i2 <= 1103; i2++) {
         stringBuilder.append((char)i2);
      }

      stringBuilder.append("Ёё…•·–—«»°±×←→↑↓№");
      return stringBuilder.toString();
   }
}
