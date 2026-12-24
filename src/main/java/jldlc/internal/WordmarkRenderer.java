package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.splash.Wordmark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

public final class WordmarkRenderer {
   private static final int TRAIL_LAYERS = 14;
   private final float baseSize;
   private Wordmark current;
   private final List<Wordmark> retired = new ArrayList<>();
   private final List<Long> retiredAt = new ArrayList<>();
   private static final List<Wordmark> pendingClose = new ArrayList<>();
   private static final List<Long> pendingCloseAt = new ArrayList<>();

   public WordmarkRenderer(float f) {
      this.baseSize = f;
   }

   public float width(float f) {
      return this.wordmarkFor(f).width;
   }

   public void draw(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, float k, float l, float m, int n) {
      this.evictRetired();
      Wordmark wordmark = this.wordmarkFor(i * h);
      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.translate(f, g);
      matrix3x2fStack.scale(h, h);

      try {
         float f2 = -wordmark.width * 0.5F;
         float f3 = wordmark.cap * 0.5F;
         float f4 = -l * 0.33F;
         float f5 = 0.42F - m * 0.12F;
         float f6 = this.baseSize / 34.0F;
         if (gpuTextureView != null) {
            Draw2D.additive(true);
            float f7 = EasingFunctions.clamp01(k * 1.4F - 0.3F);
            float f8 = 0.85F + 0.15F * (float)Math.sin(j * 1.3F);
            Draw2D.image(arg, gpuTextureView, -wordmark.width * 0.8F, -wordmark.cap * 2.2F, wordmark.width * 1.6F, wordmark.cap * 4.4F, 0.0F, rgba(n, 0.2F * f7 * f8));
            Draw2D.additive(false);
         }

         int i5 = mix(n, 659226, 0.62F);
         int i6 = mix(n, 329484, 0.86F);

         for (int i2 = 0; i2 < 4; i2++) {
            for (int i3 = 0; i3 < wordmark.glyphs.length; i3++) {
               Wordmark.Glyph glyph = wordmark.glyphs[i3];
               float f9 = glyphEntrance(i3, wordmark.glyphs.length, k);
               if (!(f9 <= 0.0F)) {
                  float f10 = EasingFunctions.clamp01(f9 * 2.2F);
                  matrix3x2fStack.pushMatrix();
                  transformGlyph(matrix3x2fStack, glyph, i3, f9, f2, f3, j);
                  float f11 = glyph.x() - glyph.cx();
                  float f12 = glyph.y() - glyph.cy();
                  switch (i2) {
                     case 0:
                        Draw2D.image(
                           arg,
                           glyph.soft().view,
                           f11 + f4 * 14.0F * f6 * 1.6F,
                           f12 + f5 * 14.0F * f6 * 1.9F,
                           glyph.w(),
                           glyph.h(),
                           0.0F,
                           rgba(0, 0.55F * f10)
                        );
                        break;
                     case 1:
                        for (int i8 = 14; i8 >= 1; i8--) {
                           int i4 = mix(i5, i6, i8 / 14.0F);
                           Draw2D.image(
                              arg,
                              glyph.sharp().view,
                              f11 + f4 * i8 * f6,
                              f12 + f5 * i8 * f6,
                              glyph.w(),
                              glyph.h(),
                              0.0F,
                              rgba(i4, f10)
                           );
                        }
                        break;
                     case 2:
                        int i7 = glyph.second() ? mix(16777215, n, 0.5F) : 16777215;
                        Draw2D.image(arg, glyph.sharp().view, f11, f12, glyph.w(), glyph.h(), 0.0F, rgba(i7, f10));
                        break;
                     default:
                        float f13 = sweepGlow(glyph.cx() / wordmark.width, j);
                        if (f13 > 0.01F) {
                           Draw2D.additive(true);
                           Draw2D.image(arg, glyph.sharp().view, f11, f12, glyph.w(), glyph.h(), 0.0F, rgba(16777215, f13 * f10));
                           Draw2D.additive(false);
                        }
                  }

                  matrix3x2fStack.popMatrix();
               }
            }
         }
      } finally {
         Draw2D.additive(false);
         matrix3x2fStack.popMatrix();
      }
   }

   private static float glyphEntrance(int i, int j, float f) {
      float f2 = 0.55F;
      float f3 = (float)i / Math.max(1, j - 1) * (1.0F - f2);
      return EasingFunctions.clamp01((f - f3) / f2);
   }

   private static void transformGlyph(Matrix3x2fStack matrix3x2fStack, Wordmark.Glyph glyph, int i, float f, float g, float h, float j) {
      float f2 = -(1.0F - EasingFunctions.outBack(f)) * 26.0F;
      float f3 = (1.0F - EasingFunctions.outCubic(f)) * (i % 2 == 0 ? -0.35F : 0.28F);
      float f4 = 1.0F + 0.35F * (1.0F - EasingFunctions.outCubic(f));
      float f5 = (float)Math.sin(j * 1.6F + i * 0.55F) * 0.9F * EasingFunctions.clamp01(f * 3.0F - 2.0F);
      matrix3x2fStack.translate(g + glyph.cx(), h + glyph.cy() + f2 + f5);
      matrix3x2fStack.rotate(f3);
      matrix3x2fStack.scale(f4, f4);
   }

   private static float sweepGlow(float f, float g) {
      float f2 = g % 5.5F / 1.6F;
      if (f2 > 1.0F) {
         return 0.0F;
      } else {
         float f3 = (f - (-0.2F + 1.4F * f2)) / 0.09F;
         return 0.55F * (float)Math.exp(-f3 * f3);
      }
   }

   private Wordmark wordmarkFor(float f) {
      int i = Math.max(12, Math.round(this.baseSize * f));
      if (this.current != null && this.current.px == i) {
         return this.current;
      } else {
         if (this.current != null) {
            this.retired.add(this.current);
            this.retiredAt.add(FrameClock.frame());
         }

         this.current = Wordmark.build(this.baseSize, f, true);
         return this.current;
      }
   }

   private void evictRetired() {
      long l = FrameClock.frame();

      for (int i = this.retired.size() - 1; i >= 0; i--) {
         if (l - this.retiredAt.get(i) > 3L) {
            this.retired.remove(i).close();
            this.retiredAt.remove(i);
         }
      }
   }

   public void close() {
      if (this.current != null) {
         this.retired.add(this.current);
         this.retiredAt.add(FrameClock.frame());
         this.current = null;
      }

      pendingClose.addAll(this.retired);
      pendingCloseAt.addAll(this.retiredAt);
      this.retired.clear();
      this.retiredAt.clear();
   }

   public static void collectClosed() {
      long l = FrameClock.frame();

      for (int i = pendingClose.size() - 1; i >= 0; i--) {
         if (l - pendingCloseAt.get(i) > 3L) {
            pendingClose.remove(i).close();
            pendingCloseAt.remove(i);
         }
      }
   }

   public static int mix(int i, int j, float f) {
      int i2 = Math.round((i >> 16 & 0xFF) + ((j >> 16 & 0xFF) - (i >> 16 & 0xFF)) * f);
      int i3 = Math.round((i >> 8 & 0xFF) + ((j >> 8 & 0xFF) - (i >> 8 & 0xFF)) * f);
      int i4 = Math.round((i & 0xFF) + ((j & 0xFF) - (i & 0xFF)) * f);
      return i2 << 16 | i3 << 8 | i4;
   }

   public static int rgba(int i, float f) {
      int i2 = Math.max(0, Math.min(255, Math.round(f * 255.0F)));
      return i2 << 24 | i & 16777215;
   }
}
