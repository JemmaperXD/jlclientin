package jldlc.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.awt.Font;
import java.util.ArrayList;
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

            while (i2 < string.length()) {
               int i3 = string.codePointAt(i2);
               i2 += Character.charCount(i3);
               GlyphMetrics vev2 = vfk2.glyph(i3);
               if (vev2 != null) {
                  f2 += vev2.advance();
                  i++;
               }
            }

            return f2 + f * Math.max(0, i - 1);
         }
      } else {
         return 0.0F;
      }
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
      GlyphMetrics vev2 = vfk2 != null ? vfk2.glyph(string.codePointAt(0)) : null;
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
               float f3 = vfk2.pixelsPerUnit;
               float f4 = snap(g + vfk2.ascent, f3);
               int i4 = string.codePointCount(0, string.length());
               float[] fs = new float[i4 * 8];
               int[] is = new int[i4];
               int i5 = 0;
               float f5 = f;
               float f6 = Float.MAX_VALUE;
               float f7 = Float.MAX_VALUE;
               float f8 = -Float.MAX_VALUE;
               float f9 = -Float.MAX_VALUE;
               boolean flag = i2 != i3 && f2 > 0.0F;
               int i6 = 0;

               while (i6 < string.length()) {
                  int i7 = string.codePointAt(i6);
                  i6 += Character.charCount(i7);
                  GlyphMetrics vev2 = vfk2.glyph(i7);
                  if (vev2 != null) {
                     if (vev2.w() > 0.0F) {
                        float f10 = snap(f5 + vev2.ox(), f3);
                        float f11 = f4 + vev2.oy();
                        int i8 = i5 * 8;
                        fs[i8] = f10;
                        fs[i8 + 1] = f11;
                        fs[i8 + 2] = f10 + vev2.w();
                        fs[i8 + 3] = f11 + vev2.h();
                        fs[i8 + 4] = vev2.u0();
                        fs[i8 + 5] = vev2.v0();
                        fs[i8 + 6] = vev2.u1();
                        fs[i8 + 7] = vev2.v1();
                        is[i5] = flag ? Colors.lerp(i2, i3, (f5 + vev2.advance() * 0.5F - f) / f2) : i2;
                        f6 = Math.min(f6, f10);
                        f7 = Math.min(f7, f11);
                        f8 = Math.max(f8, f10 + vev2.w());
                        f9 = Math.max(f9, f11 + vev2.h());
                        i5++;
                     }

                     f5 += vev2.advance() + h;
                  }
               }

               if (i5 == 0) {
                  return f + f2;
               } else {
                  Matrix3x2f matrix3x2f = new Matrix3x2f(arg.pose());
                  ScreenRectangle screenRect = Draw2D.scissor();
                  ScreenRectangle screenRect2 = Draw2D.bounds(matrix3x2f, f6, f7, f8, f9, screenRect);
                  if (screenRect2 != null) {
                     TextureSetup textureSetup = TextureSetup.singleTexture(vfk2.view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                     Draw2D.submit(arg, new BatchedQuadRenderState(textureSetup, matrix3x2f, fs, is, i5, screenRect, screenRect2));
                  }

                  return f + f2;
               }
            }
         }
      } else {
         return f;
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
            if (!vfk2.has(i2) && vfk2.canDisplay(i2) && this.extraChars.indexOf(new String(Character.toChars(i2))) < 0) {
               this.extraChars.appendCodePoint(i2);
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
