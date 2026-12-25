package jldlc.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;

public final class FontFace {
   private static float renderScale = 1.0F;
   private static final int vdp = 10;
   private final String name;
   private final Supplier<Font> fontSupplier;
   private final float size;
   private final String extraCharset;
   private final boolean vdu;
   private final Map<Integer, GlyphAtlas> atlasCache = new LinkedHashMap<>(8, 0.75F, true);
   private final StringBuilder extraChars = new StringBuilder();
   private final HashSet<Integer> extraCharSet = new HashSet<>();
   private final List<RetiredFontAtlas> retiredAtlases = new ArrayList<>();
   private boolean failed;

   FontFace(String string, Supplier<Font> supplier, float f, String string2, boolean bl) {
      this.name = string;
      this.fontSupplier = supplier;
      this.size = f;
      this.extraCharset = string2;
      this.vdu = bl;
   }

   public static void setRenderScale(float f) {
      renderScale = Math.max(0.25F, f);
   }

   public static void setRenderScaleStepped(float f) {
      Minecraft client = Minecraft.getInstance();
      int i = client.getWindow() != null ? Math.max(1, client.getWindow().getGuiScale()) : 2;
      float f2 = Math.max(0.5F, Math.round(f * i * 2.0F) / 2.0F);
      setRenderScale(f2 / i);
   }

   public static float renderScale() {
      return renderScale;
   }

   public float size() {
      return this.size;
   }

   public float ascent() {
      GlyphAtlas vfk2 = this.atlas();
      return vfk2 != null ? vfk2.ascent : 7.0F;
   }

   public float descent() {
      GlyphAtlas vfk2 = this.atlas();
      return vfk2 != null ? vfk2.descent : 2.0F;
   }

   public float height() {
      GlyphAtlas vfk2 = this.atlas();
      return vfk2 != null ? vfk2.ascent + vfk2.descent : 9.0F;
   }

   public float capHeight() {
      GlyphAtlas vfk2 = this.atlas();
      return vfk2 != null ? vfk2.capHeight : 7.0F;
   }

   public float centerTop(float f) {
      GlyphAtlas vfk2 = this.atlas();
      return vfk2 == null ? f - 4.0F : f + vfk2.capHeight * 0.5F - vfk2.ascent;
   }

   public float width(String string) {
      return this.width(string, 0.0F);
   }

   public boolean canDisplay(int i) {
      GlyphAtlas vfk2 = this.atlas();
      return vfk2 != null && (vfk2.has(i) || vfk2.canDisplay(i));
   }

   public float width(String string, float f) {
      if (string != null && !string.isEmpty()) {
         GlyphAtlas vfk2 = RenderSystem.isOnRenderThread() ? this.glyphsFor(string) : this.atlas();
         if (vfk2 == null) {
            return vanillaFont().width(string);
         } else {
            float f2 = 0.0F;
            int i = 0;
            int i2 = 0;
            float scale = vanillaScale(vfk2);
            net.minecraft.client.gui.Font vanilla = null;

            while (i2 < string.length()) {
               int i3 = string.codePointAt(i2);
               i2 += Character.charCount(i3);
               if (vfk2.has(i3)) {
                  GlyphMetrics vev2 = vfk2.glyph(i3);
                  if (vev2 != null) {
                     f2 += vev2.advance();
                     i++;
                  }
               } else {
                  if (vanilla == null) {
                     vanilla = vanillaFont();
                  }

                  f2 += vanilla.width(new String(Character.toChars(i3))) * scale;
                  i++;
               }
            }

            return f2 + f * Math.max(0, i - 1);
         }
      } else {
         return 0.0F;
      }
   }

   private static float vanillaScale(GlyphAtlas atlas) {
      return atlas != null ? atlas.capHeight * 1.2F / 7.0F : 1.0F;
   }

   public String ellipsize(String string, float f) {
      if (this.width(string) <= f) {
         return string;
      } else {
         String text = "…";
         float f2 = f - this.width(text);
         StringBuilder stringBuilder = new StringBuilder();
         float f3 = 0.0F;
         int i = 0;

         while (i < string.length()) {
            int i2 = string.codePointAt(i);
            String text2 = new String(Character.toChars(i2));
            float f4 = this.width(text2);
            if (f3 + f4 > f2) {
               break;
            }

            stringBuilder.append(text2);
            f3 += f4;
            i += Character.charCount(i2);
         }

         return stringBuilder.toString().stripTrailing() + text;
      }
   }

   public float draw(GuiGraphics arg, String string, float f, float g, int i) {
      return this.draw(arg, string, f, g, i, i, 0.0F);
   }

   public float drawCentered(GuiGraphics arg, String string, float f, float g, int i) {
      return this.draw(arg, string, f - this.width(string) * 0.5F, g, i);
   }

   public float drawRight(GuiGraphics arg, String string, float f, float g, int i) {
      return this.draw(arg, string, f - this.width(string), g, i);
   }

   public float drawGradient(GuiGraphics arg, String string, float f, float g, int i, int j) {
      return this.draw(arg, string, f, g, i, j, 0.0F);
   }

   public float drawTracked(GuiGraphics arg, String string, float f, float g, int i, float h) {
      return this.draw(arg, string, f, g, i, i, h);
   }

   public void drawGlyphCentered(GuiGraphics arg, String string, float f, float g, int i) {
      GlyphAtlas vfk2 = this.glyphsFor(string);
      int cp = string.codePointAt(0);
      GlyphMetrics vev2 = vfk2 != null && vfk2.has(cp) ? vfk2.glyph(cp) : null;
      if (vev2 != null && !(vev2.w() <= 0.0F)) {
         float f2 = f - vev2.ox() - vev2.w() * 0.5F;
         float f3 = g - vev2.oy() - vev2.h() * 0.5F;
         this.draw(arg, string, f2, f3 - vfk2.ascent, i);
      } else {
         this.drawCentered(arg, string, f, this.centerTop(g), i);
      }
   }

   public float draw(GuiGraphics arg, String string, float f, float g, int i, int j, float h) {
      if (string != null && !string.isEmpty()) {
         FrameClock.observe(arg);
         this.releaseRetired();
         GlyphAtlas vfk2 = this.glyphsFor(string);
         if (vfk2 == null) {
            return this.drawWithVanilla(arg, string, f, g, i);
         } else {
            int i2 = Draw2D.fade(i);
            int i3 = Draw2D.fade(j);
            float f2 = this.width(string, h);
            if ((i2 | i3) >>> 24 == 0) {
               return f + f2;
            } else {
               boolean fallback = false;
               int offset = 0;

               while (offset < string.length()) {
                  int cp = string.codePointAt(offset);
                  offset += Character.charCount(cp);
                  if (!vfk2.has(cp)) {
                     fallback = true;
                     break;
                  }
               }

               boolean gradient = i2 != i3 && f2 > 0.0F;
               if (!fallback) {
                  this.drawAtlasRun(arg, vfk2, string, f, g, i2, i3, gradient, f, f2, h);
               } else {
                  this.drawMixedRun(arg, vfk2, string, f, g, i2, i3, gradient, f2, h);
               }

               return f + f2;
            }
         }
      } else {
         return f;
      }
   }

   private void drawAtlasRun(
      GuiGraphics arg,
      GlyphAtlas atlas,
      String string,
      float startX,
      float topY,
      int colorStart,
      int colorEnd,
      boolean gradient,
      float originX,
      float totalWidth,
      float tracking
   ) {
      float ppu = atlas.pixelsPerUnit;
      float baseline = snap(topY + atlas.ascent, ppu);
      int count = string.codePointCount(0, string.length());
      float[] quads = new float[count * 8];
      int[] colors = new int[count];
      int used = 0;
      float cursor = startX;
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;
      int offset = 0;

      while (offset < string.length()) {
         int cp = string.codePointAt(offset);
         offset += Character.charCount(cp);
         GlyphMetrics glyph = atlas.glyph(cp);
         if (glyph != null) {
            if (glyph.w() > 0.0F) {
               float x = snap(cursor + glyph.ox(), ppu);
               float y = baseline + glyph.oy();
               int base = used * 8;
               quads[base] = x;
               quads[base + 1] = y;
               quads[base + 2] = x + glyph.w();
               quads[base + 3] = y + glyph.h();
               quads[base + 4] = glyph.u0();
               quads[base + 5] = glyph.v0();
               quads[base + 6] = glyph.u1();
               quads[base + 7] = glyph.v1();
               colors[used] = gradient && totalWidth > 0.0F
                  ? Colors.lerp(colorStart, colorEnd, (cursor + glyph.advance() * 0.5F - originX) / totalWidth)
                  : colorStart;
               minX = Math.min(minX, x);
               minY = Math.min(minY, y);
               maxX = Math.max(maxX, x + glyph.w());
               maxY = Math.max(maxY, y + glyph.h());
               used++;
            }

            cursor += glyph.advance() + tracking;
         }
      }

      if (used > 0) {
         Matrix3x2f matrix = new Matrix3x2f(arg.pose());
         ScreenRectangle scissor = Draw2D.scissor();
         ScreenRectangle bounds = Draw2D.bounds(matrix, minX, minY, maxX, maxY, scissor);
         if (bounds != null) {
            TextureSetup texture = TextureSetup.singleTexture(atlas.view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            Draw2D.submit(arg, new BatchedQuadRenderState(texture, matrix, quads, colors, used, scissor, bounds));
         }
      }
   }

   private void drawMixedRun(
      GuiGraphics arg,
      GlyphAtlas atlas,
      String string,
      float startX,
      float topY,
      int colorStart,
      int colorEnd,
      boolean gradient,
      float totalWidth,
      float tracking
   ) {
      float scale = vanillaScale(atlas);
      float vanillaY = topY + atlas.ascent - 7.0F * scale;
      float cursor = startX;
      StringBuilder run = new StringBuilder();
      float runX = startX;
      int offset = 0;

      while (offset < string.length()) {
         int cp = string.codePointAt(offset);
         int chars = Character.charCount(cp);
         String text = string.substring(offset, offset + chars);
         offset += chars;
         if (atlas.has(cp)) {
            if (run.isEmpty()) {
               runX = cursor;
            }

            run.append(text);
            GlyphMetrics glyph = atlas.glyph(cp);
            cursor += (glyph != null ? glyph.advance() : 0.0F) + tracking;
         } else {
            if (!run.isEmpty()) {
               this.drawAtlasRun(arg, atlas, run.toString(), runX, topY, colorStart, colorEnd, gradient, startX, totalWidth, tracking);
               run.setLength(0);
            }

            net.minecraft.client.gui.Font vanilla = vanillaFont();
            float width = vanilla.width(text) * scale;
            int color = gradient && totalWidth > 0.0F
               ? Colors.lerp(colorStart, colorEnd, (cursor + width * 0.5F - startX) / totalWidth)
               : colorStart;
            if ((color & -16777216) != 0) {
               Draw2D.flushPending();
               arg.pose().pushMatrix();
               arg.pose().translate(cursor, vanillaY);
               arg.pose().scale(scale, scale);
               arg.drawString(vanilla, text, 0, 0, color, false);
               arg.pose().popMatrix();
            }

            cursor += width + tracking;
         }
      }

      if (!run.isEmpty()) {
         this.drawAtlasRun(arg, atlas, run.toString(), runX, topY, colorStart, colorEnd, gradient, startX, totalWidth, tracking);
      }
   }

   private static float snap(float f, float g) {
      return Math.round(f * g) / g;
   }

   private GlyphAtlas glyphsFor(String string) {
      GlyphAtlas vfk2 = this.atlas();
      if (vfk2 == null) {
         return null;
      } else {
         boolean flag = false;
         int i = 0;

         while (i < string.length()) {
            int i2 = string.codePointAt(i);
            i += Character.charCount(i2);
            if (!vfk2.has(i2) && vfk2.canDisplay(i2)) {
               if (this.extraCharSet.add(i2)) {
                  this.extraChars.appendCodePoint(i2);
               }

               flag = true;
            }
         }

         if (flag) {
            this.retireAtlas(this.atlasCache.remove(scaleKey(vfk2.pixelsPerUnit)));
            vfk2 = this.atlas();
         }

         return vfk2;
      }
   }

   private GlyphAtlas atlas() {
      if (this.failed) {
         return null;
      } else {
         float f = totalScale();
         int i = scaleKey(f);
         GlyphAtlas vfk2 = this.atlasCache.get(i);
         if (vfk2 != null) {
            return vfk2;
         } else if (!RenderSystem.isOnRenderThread()) {
            return null;
         } else {
            try {
               Font font2 = this.fontSupplier.get();
               if (font2 == null) {
                  throw new IllegalStateException("font face unavailable");
               }

               vfk2 = GlyphAtlas.build(this.name, font2, this.size, f, this.extraCharset + this.extraChars, this.vdu);
            } catch (Throwable throwable) {
               this.failed = true;
               System.out.println("font " + this.name + " unavailable, using vanilla text: " + throwable);
               return null;
            }

            this.atlasCache.put(i, vfk2);

            while (this.atlasCache.size() > 10) {
               Iterator iter = this.atlasCache.entrySet().iterator();
               this.retireAtlas((GlyphAtlas)((Entry)iter.next()).getValue());
               iter.remove();
            }

            return vfk2;
         }
      }
   }

   private static int scaleKey(float f) {
      return Math.round(f * 100.0F);
   }

   private static float totalScale() {
      Minecraft client = Minecraft.getInstance();
      int i = client.getWindow() != null ? client.getWindow().getGuiScale() : 2;
      return Math.max(1, i) * renderScale;
   }

   private void retireAtlas(GlyphAtlas arg) {
      if (arg != null) {
         this.retiredAtlases.add(new RetiredFontAtlas(arg, FrameClock.frame()));
      }
   }

   private void releaseRetired() {
      if (!this.retiredAtlases.isEmpty()) {
         long l = FrameClock.frame();
         this.retiredAtlases.removeIf(arg -> {
            if (l - arg.retiredAtFrame > 2L) {
               arg.fontAtlas.close();
               return true;
            } else {
               return false;
            }
         });
      }
   }

   private float drawWithVanilla(GuiGraphics arg, String string, float f, float g, int i) {
      net.minecraft.client.gui.Font font = vanillaFont();
      arg.drawString(font, string, Math.round(f), Math.round(g + (this.height() - 8.0F) * 0.5F), Draw2D.fade(i), false);
      return f + font.width(string);
   }

   private static net.minecraft.client.gui.Font vanillaFont() {
      return Minecraft.getInstance().font;
   }
}
