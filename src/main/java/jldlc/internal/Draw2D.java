package jldlc.internal;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

public final class Draw2D {
   private static final ScreenRectangle emptyRect = new ScreenRectangle(0, 0, 0, 0);
   private static final Deque<ScreenRectangle> scissorStack = new ArrayDeque<>();
   private static final Deque<Float> alphaStack = new ArrayDeque<>();
   private static float alpha = 1.0F;
   private static boolean additive;
   private static Field renderStateField;
   private static boolean renderStateFieldMissing;
   @Nullable
   private static GuiGraphics cachedGuiGraphics;
   @Nullable
   private static GuiRenderState cachedRenderState;
   private static final List<GuiRenderBatch> batchGroups = new ArrayList<>();
   private static int batchDepth;
   @Nullable
   private static GuiRenderState batchState;
   public static final int COSMOS = 0;
   public static final int WINTER = 1;
   public static final int LAVA = 2;
   public static final int AURORA = 3;
   public static final int OCEAN = 4;
   public static final int NEON = 5;
   public static final int SAKURA = 6;
   public static final int PLAIN = 7;
   public static final int FACE = 1;
   public static final int DISC = 2;

   private Draw2D() {
   }

   public static void beginBatch() {
      batchDepth++;
   }

   public static void endBatch() {
      if (batchDepth > 0 && --batchDepth == 0) {
         flushBatch();
      }
   }

   private static void submitElement(GuiRenderState arg, GuiElementRenderState arg2) {
      if (batchDepth == 0) {
         arg.submitGuiElement(arg2);
      } else {
         if (batchState != arg) {
            flushBatch();
            batchState = arg;
         }

         int i = 0;

         for (int i2 = batchGroups.size(); i < i2; i++) {
            GuiRenderBatch uhx2 = batchGroups.get(i);
            if (uhx2.accepts(arg2)) {
               uhx2.add(arg2);
               return;
            }
         }

         batchGroups.add(new GuiRenderBatch(arg2));
      }
   }

   private static void flushBatch() {
      GuiRenderState guiRenderState = batchState;
      if (guiRenderState != null) {
         for (GuiRenderBatch uhx2 : batchGroups) {
            if (!uhx2.isEmpty()) {
               guiRenderState.submitGuiElement(uhx2);
            }
         }
      }

      batchGroups.clear();
      batchState = null;
   }

   public static void flushPending() {
      if (batchState != null || !batchGroups.isEmpty()) {
         flushBatch();
      }
   }

   public static void pushAlpha(float f) {
      alphaStack.push(alpha);
      alpha = alpha * Mth.clamp(f, 0.0F, 1.0F);
   }

   public static void popAlpha() {
      alpha = alphaStack.isEmpty() ? 1.0F : alphaStack.pop();
   }

   public static float alpha() {
      return alpha;
   }

   public static int fade(int i) {
      if (alpha >= 0.999F) {
         return i;
      } else {
         int i2 = Math.round((i >>> 24 & 0xFF) * alpha);
         return i2 << 24 | i & 16777215;
      }
   }

   public static void pushScissor(GuiGraphics arg, float f, float g, float h, float i) {
      int i2 = Mth.floor(f);
      int i3 = Mth.floor(g);
      int i4 = Mth.ceil(f + h);
      int i5 = Mth.ceil(g + i);
      ScreenRectangle screenRect = new ScreenRectangle(i2, i3, Math.max(0, i4 - i2), Math.max(0, i5 - i3)).transformMaxBounds(arg.pose());
      ScreenRectangle screenRect2 = scissorStack.peek();
      ScreenRectangle screenRect3 = screenRect2 == null ? screenRect : screenRect2.intersection(screenRect);
      scissorStack.push(screenRect3 == null ? emptyRect : screenRect3);
      arg.enableScissor(i2, i3, i4, i5);
   }

   public static void popScissor(GuiGraphics arg) {
      if (!scissorStack.isEmpty()) {
         scissorStack.pop();
         arg.disableScissor();
      }
   }

   @Nullable
   public static ScreenRectangle scissor() {
      return scissorStack.peek();
   }

   public static void beginFrame() {
      if (batchDepth > 0) {
         batchDepth = 0;
         flushBatch();
      }

      scissorStack.clear();
      alphaStack.clear();
      alpha = 1.0F;
      additive = false;
   }

   public static void additive(boolean bl) {
      additive = bl;
   }

   public static void sprite(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, int i) {
      image(arg, gpuTextureView, f - h * 0.5F, g - h * 0.5F, h, h, 0.0F, i);
   }

   public static void rect(GuiGraphics arg, float f, float g, float h, float i, int j) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, 0.0F, 0.0F, 0.0F, 0.0F, j, j, j, j, 0.0F, 0.0F);
   }

   public static void round(GuiGraphics arg, float f, float g, float h, float i, float j, int k) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, j, j, j, k, k, k, k, 0.0F, 0.0F);
   }

   public static void round(GuiGraphics arg, float f, float g, float h, float i, float j, float k, float l, float m, int n) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, k, l, m, n, n, n, n, 0.0F, 0.0F);
   }

   public static void gradient(GuiGraphics arg, float f, float g, float h, float i, float j, int k, int l, int m, int n) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, j, j, j, k, l, m, n, 0.0F, 0.0F);
   }

   public static void gradient(GuiGraphics arg, float f, float g, float h, float i, float j, float k, float l, float m, int n, int o, int p, int q) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, k, l, m, n, o, p, q, 0.0F, 0.0F);
   }

   public static void gradientH(GuiGraphics arg, float f, float g, float h, float i, float j, int k, int l) {
      gradient(arg, f, g, h, i, j, k, l, l, k);
   }

   public static void gradientV(GuiGraphics arg, float f, float g, float h, float i, float j, int k, int l) {
      gradient(arg, f, g, h, i, j, k, k, l, l);
   }

   public static void outline(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, j, j, j, l, l, l, l, 0.0F, Math.max(0.05F, k));
   }

   public static void outlineGradientH(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l, int m) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, j, j, j, l, m, m, l, 0.0F, Math.max(0.05F, k));
   }

   public static void outlineGradientV(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l, int m) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j, j, j, j, l, l, m, m, 0.0F, Math.max(0.05F, k));
   }

   public static boolean arc(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l, int m, int n, int o) {
      if (!(k <= 5.0E-4F) && !(h <= 0.0F) && !(i <= 0.0F)) {
         int i2 = fade(l);
         int i3 = fade(m);
         int i4 = fade(n);
         int i5 = fade(o);
         if ((i2 | i3 | i4 | i5) >>> 24 == 0) {
            return true;
         } else if (!ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.ARC)) {
            return false;
         } else {
            float f2 = j - (float)Math.floor(j);
            int i6 = Math.round(f2 * 65535.0F) & 65535;
            int i7 = Math.round(Math.min(1.0F, k) * 65535.0F) & 65535;
            return uvo(
               arg, ShaderPipelineCatalog.ARC, TextureSetup.noTexture(), f - h, g - h, h * 2.0F, h * 2.0F, i6, i7, i2, i3, i4, i5, 0.0F, RoundRectRenderState.pad(0.0F), i
            );
         }
      } else {
         return true;
      }
   }

   public static boolean arc(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l) {
      return arc(arg, f, g, h, i, j, k, l, l, l, l);
   }

   public static void shadow(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l) {
      drawRect(arg, ShaderPipelineCatalog.RECT, TextureSetup.noTexture(), f, g, h, i, j + k * 0.5F, j + k * 0.5F, j + k * 0.5F, j + k * 0.5F, l, l, l, l, Math.max(0.5F, k), 0.0F);
   }

   public static void line(GuiGraphics arg, float f, float g, float h, float i, float j, int k) {
      uvk(arg, f, g, h, i, j, 0.0F, k);
   }

   public static void softLine(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l) {
      uvk(arg, f, g, h, i, j, Math.max(0.5F, k), l);
   }

   private static void uvk(GuiGraphics arg, float f, float g, float h, float i, float j, float k, int l) {
      float f2 = h - f;
      float f3 = i - g;
      float f4 = (float)Math.sqrt(f2 * f2 + f3 * f3);
      float f5 = j * 0.5F;
      int i2 = fade(l);
      if (i2 >>> 24 != 0) {
         RenderPipeline renderPipeline = additive ? ShaderPipelineCatalog.RECT_ADD : ShaderPipelineCatalog.RECT;
         if (ShaderPipelineCatalog.ensure(renderPipeline)) {
            Matrix3x2f matrix3x2f = new Matrix3x2f(arg.pose()).translate(f, g);
            if (f4 > 0.001F) {
               matrix3x2f.rotate((float)Math.atan2(f3, f2));
            }

            float f6 = k > 0.0F ? Math.max(0.5F, k) : 0.0F;
            float f7 = f5 + f6 * 0.5F;
            uvn(
               arg,
               matrix3x2f,
               renderPipeline,
               TextureSetup.noTexture(),
               -f5,
               -f5,
               f4 + j,
               j,
               f7,
               f7,
               f7,
               f7,
               i2,
               i2,
               i2,
               i2,
               f6,
               RoundRectRenderState.pad(f6),
               0.0F
            );
         } else {
            arg.pose().pushMatrix();
            arg.pose().translate(f, g);
            if (f4 > 0.001F) {
               arg.pose().rotate((float)Math.atan2(f3, f2));
            }

            if (k > 0.0F) {
               shadow(arg, -f5, -f5, f4 + j, j, f5, k, l);
            } else {
               round(arg, -f5, -f5, f4 + j, j, f5, l);
            }

            arg.pose().popMatrix();
         }
      }
   }

   public static void circle(GuiGraphics arg, float f, float g, float h, int i) {
      round(arg, f - h, g - h, h * 2.0F, h * 2.0F, h, i);
   }

   public static void circleOutline(GuiGraphics arg, float f, float g, float h, float i, int j) {
      outline(arg, f - h, g - h, h * 2.0F, h * 2.0F, h, i, j);
   }

   public static boolean glass(GuiGraphics arg, float f, float g, float h, float i, float j, int k, float l) {
      return glass(arg, BlurLayer.SCENE.result(arg), f, g, h, i, j, k, l);
   }

   public static boolean glass(GuiGraphics arg, @Nullable GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, int k, float l) {
      if (gpuTextureView == null) {
         return false;
      } else {
         float f2 = Mth.clamp(l * alpha, 0.0F, 1.0F);
         if (f2 <= 0.002F || h <= 0.0F || i <= 0.0F) {
            return true;
         } else if (!ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.GLASS)) {
            return false;
         } else {
            TextureSetup textureSetup = TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            return uvm(arg, ShaderPipelineCatalog.GLASS, textureSetup, f, g, h, i, j, j, j, j, k, k, k, k, 0.0F, RoundRectRenderState.pad(0.0F), f2);
         }
      }
   }

   public static boolean liquid(GuiGraphics arg, float f, float g, float h, float i, float j, int k, float l, GlassLensStyle arg2) {
      return liquid(arg, BlurLayer.SCENE.result(arg), f, g, h, i, j, k, l, arg2);
   }

   public static boolean liquid(GuiGraphics arg, @Nullable GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, int k, float l, GlassLensStyle arg2) {
      if (gpuTextureView == null) {
         return false;
      } else {
         float f2 = Mth.clamp(l * alpha, 0.0F, 1.0F);
         if (f2 <= 0.004F || h <= 0.0F || i <= 0.0F) {
            return true;
         } else if (!ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.LIQUID)) {
            return glass(arg, gpuTextureView, f, g, h, i, j, k, l);
         } else {
            TextureSetup textureSetup = TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            float f3 = Math.min(h, i) * 0.5F;
            return uvm(arg, ShaderPipelineCatalog.LIQUID, textureSetup, f, g, h, i, j, j, j, j, k, k, k, k, arg2.packShape(f3), RoundRectRenderState.pad(0.0F), arg2.packLight(f2));
         }
      }
   }

   public static void image(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, int k) {
      int i2 = fade(k);
      RenderPipeline renderPipeline = additive ? ShaderPipelineCatalog.IMAGE_ADD : ShaderPipelineCatalog.IMAGE;
      if (i2 >>> 24 != 0 && !(h <= 0.0F) && !(i <= 0.0F) && ShaderPipelineCatalog.ensure(renderPipeline)) {
         TextureSetup textureSetup = TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         uvm(arg, renderPipeline, textureSetup, f, g, h, i, j, j, j, j, i2, i2, i2, i2, 0.0F, RoundRectRenderState.pad(0.0F), 0.0F);
      }
   }

   public static void imageRegion(
      GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, float k, float l, float m, float n, int o, boolean bl
   ) {
      int i2 = fade(o);
      if (i2 >>> 24 != 0 && !(h <= 0.0F) && !(i <= 0.0F) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.IMAGE)) {
         int i3 = Math.max(0, Math.min(4095, Math.round(k * 4095.0F)));
         int i4 = Math.max(0, Math.min(4095, Math.round(l * 4095.0F)));
         int i5 = Math.max(1, Math.min(4095, Math.round((m - k) * 4095.0F)));
         int i6 = Math.max(1, Math.min(4095, Math.round((n - l) * 4095.0F)));
         TextureSetup textureSetup = TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(bl ? FilterMode.NEAREST : FilterMode.LINEAR));
         uvm(arg, ShaderPipelineCatalog.IMAGE, textureSetup, f, g, h, i, j, j, j, j, i2, i2, i2, i2, i3 << 12 | i4, RoundRectRenderState.pad(0.0F), i5 << 12 | i6);
      }
   }

   public static void quad(GuiGraphics arg, float f, float g, int i, float h, float j, int k, float l, float m, int n, float o, float p, int q) {
      int i2 = fade(i);
      int i3 = fade(k);
      int i4 = fade(n);
      int i5 = fade(q);
      if ((i2 | i3 | i4 | i5) >>> 24 != 0) {
         RenderPipeline renderPipeline = additive ? ShaderPipelineCatalog.QUAD_ADD : ShaderPipelineCatalog.QUAD;
         GuiRenderState guiRenderState = state(arg);
         if (guiRenderState != null && ShaderPipelineCatalog.ensure(renderPipeline)) {
            Matrix3x2fStack matrix3x2fStack = arg.pose();
            float f2 = matrix3x2fStack.m00() * f + matrix3x2fStack.m10() * g + matrix3x2fStack.m20();
            float f3 = matrix3x2fStack.m01() * f + matrix3x2fStack.m11() * g + matrix3x2fStack.m21();
            float f4 = matrix3x2fStack.m00() * h + matrix3x2fStack.m10() * j + matrix3x2fStack.m20();
            float f5 = matrix3x2fStack.m01() * h + matrix3x2fStack.m11() * j + matrix3x2fStack.m21();
            float f6 = matrix3x2fStack.m00() * l + matrix3x2fStack.m10() * m + matrix3x2fStack.m20();
            float f7 = matrix3x2fStack.m01() * l + matrix3x2fStack.m11() * m + matrix3x2fStack.m21();
            float f8 = matrix3x2fStack.m00() * o + matrix3x2fStack.m10() * p + matrix3x2fStack.m20();
            float f9 = matrix3x2fStack.m01() * o + matrix3x2fStack.m11() * p + matrix3x2fStack.m21();
            int i6 = Mth.floor(Math.min(Math.min(f2, f4), Math.min(f6, f8)));
            int i7 = Mth.floor(Math.min(Math.min(f3, f5), Math.min(f7, f9)));
            int i8 = Mth.ceil(Math.max(Math.max(f2, f4), Math.max(f6, f8)));
            int i9 = Mth.ceil(Math.max(Math.max(f3, f5), Math.max(f7, f9)));
            if (i8 > i6 && i9 > i7) {
               ScreenRectangle screenRect = scissorStack.peek();
               ScreenRectangle screenRect2 = new ScreenRectangle(i6, i7, i8 - i6, i9 - i7);
               if (screenRect != null) {
                  screenRect2 = screenRect.intersection(screenRect2);
                  if (screenRect2 == null) {
                     return;
                  }
               }

               submitElement(guiRenderState, new ColoredQuadRenderState(renderPipeline, f2, f3, f4, f5, f6, f7, f8, f9, i2, i3, i4, i5, screenRect, screenRect2));
            }
         }
      }
   }

   public static void pattern(GuiGraphics arg, float[] fs, int i, int j, int k, int l, float f, float g) {
      int i2 = fade(k);
      if (i2 >>> 24 != 0) {
         RenderPipeline renderPipeline = additive ? ShaderPipelineCatalog.PATTERN_ADD : ShaderPipelineCatalog.PATTERN;
         GuiRenderState guiRenderState = state(arg);
         if (guiRenderState != null && ShaderPipelineCatalog.ensure(renderPipeline)) {
            Matrix3x2fStack matrix3x2fStack = arg.pose();
            float[] fs2 = new float[20];
            float f2 = Float.MAX_VALUE;
            float f3 = Float.MAX_VALUE;
            float f4 = -Float.MAX_VALUE;
            float f5 = -Float.MAX_VALUE;

            for (int i3 = 0; i3 < 4; i3++) {
               int i4 = i3 * 5;
               float f6 = fs[i4];
               float f7 = fs[i4 + 1];
               float f8 = matrix3x2fStack.m00() * f6 + matrix3x2fStack.m10() * f7 + matrix3x2fStack.m20();
               float f9 = matrix3x2fStack.m01() * f6 + matrix3x2fStack.m11() * f7 + matrix3x2fStack.m21();
               fs2[i4] = f8;
               fs2[i4 + 1] = f9;
               fs2[i4 + 2] = fs[i4 + 2];
               fs2[i4 + 3] = fs[i4 + 3];
               fs2[i4 + 4] = fs[i4 + 4];
               f2 = Math.min(f2, f8);
               f3 = Math.min(f3, f9);
               f4 = Math.max(f4, f8);
               f5 = Math.max(f5, f9);
            }

            int i5 = Mth.floor(f2);
            int i6 = Mth.floor(f3);
            int i7 = Mth.ceil(f4);
            int i8 = Mth.ceil(f5);
            if (i7 > i5 && i8 > i6) {
               ScreenRectangle screenRect = scissorStack.peek();
               ScreenRectangle screenRect2 = new ScreenRectangle(i5, i6, i7 - i5, i8 - i6);
               if (screenRect != null) {
                  screenRect2 = screenRect.intersection(screenRect2);
                  if (screenRect2 == null) {
                     return;
                  }
               }

               float f10 = g % 3600.0F;
               submitElement(guiRenderState, new PatternRenderState(renderPipeline, fs2, i2, l, i, j, f, f10, screenRect, screenRect2));
            }
         }
      }
   }

   private static boolean drawRect(
      GuiGraphics arg,
      RenderPipeline renderPipeline,
      TextureSetup arg2,
      float f,
      float g,
      float h,
      float i,
      float j,
      float k,
      float l,
      float m,
      int n,
      int o,
      int p,
      int q,
      float r,
      float s
   ) {
      if (!(h <= 0.0F) && !(i <= 0.0F)) {
         int i2 = fade(n);
         int i3 = fade(o);
         int i4 = fade(p);
         int i5 = fade(q);
         if ((i2 | i3 | i4 | i5) >>> 24 == 0) {
            return true;
         } else {
            if (additive && renderPipeline == ShaderPipelineCatalog.RECT) {
               if (!ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.RECT_ADD)) {
                  return false;
               }

               renderPipeline = ShaderPipelineCatalog.RECT_ADD;
            }

            if (!ShaderPipelineCatalog.ensure(renderPipeline)) {
               if (renderPipeline == ShaderPipelineCatalog.RECT && r == 0.0F) {
                  vanillaFill(arg, f, g, h, i, i2, i5, s);
               }

               return false;
            } else {
               return uvm(arg, renderPipeline, arg2, f, g, h, i, j, k, l, m, i2, i3, i4, i5, r, RoundRectRenderState.pad(r), s);
            }
         }
      } else {
         return true;
      }
   }

   private static boolean uvm(
      GuiGraphics arg,
      RenderPipeline renderPipeline,
      TextureSetup arg2,
      float f,
      float g,
      float h,
      float i,
      float j,
      float k,
      float l,
      float m,
      int n,
      int o,
      int p,
      int q,
      float r,
      float s,
      float t
   ) {
      return uvn(arg, null, renderPipeline, arg2, f, g, h, i, j, k, l, m, n, o, p, q, r, s, t);
   }

   private static boolean uvn(
      GuiGraphics arg,
      @Nullable Matrix3x2f matrix3x2f,
      RenderPipeline renderPipeline,
      TextureSetup arg2,
      float f,
      float g,
      float h,
      float i,
      float j,
      float k,
      float l,
      float m,
      int n,
      int o,
      int p,
      int q,
      float r,
      float s,
      float t
   ) {
      GuiRenderState guiRenderState = state(arg);
      if (guiRenderState == null) {
         return false;
      } else {
         if (matrix3x2f == null) {
            matrix3x2f = new Matrix3x2f(arg.pose());
         }

         ScreenRectangle screenRect = scissorStack.peek();
         ScreenRectangle screenRect2 = bounds(matrix3x2f, f - s, g - s, f + h + s, g + i + s, screenRect);
         if (screenRect2 == null) {
            return true;
         } else {
            float f2 = Math.min(h, i) * 0.5F;
            submitElement(
               guiRenderState,
               new RoundRectRenderState(
                  renderPipeline,
                  arg2,
                  matrix3x2f,
                  f,
                  g,
                  h,
                  i,
                  n,
                  o,
                  p,
                  q,
                  RoundRectRenderState.packRadii(Math.min(j, f2), Math.min(k, f2)),
                  RoundRectRenderState.packRadii(Math.min(l, f2), Math.min(m, f2)),
                  r,
                  s,
                  t,
                  screenRect,
                  screenRect2
               )
            );
            return true;
         }
      }
   }

   private static boolean uvo(
      GuiGraphics arg,
      RenderPipeline renderPipeline,
      TextureSetup arg2,
      float f,
      float g,
      float h,
      float i,
      int j,
      int k,
      int l,
      int m,
      int n,
      int o,
      float p,
      float q,
      float r
   ) {
      GuiRenderState guiRenderState = state(arg);
      if (guiRenderState == null) {
         return false;
      } else {
         Matrix3x2f matrix3x2f = new Matrix3x2f(arg.pose());
         ScreenRectangle screenRect = scissorStack.peek();
         ScreenRectangle screenRect2 = bounds(matrix3x2f, f - q, g - q, f + h + q, g + i + q, screenRect);
         if (screenRect2 == null) {
            return true;
         } else {
            submitElement(guiRenderState, new RoundRectRenderState(renderPipeline, arg2, matrix3x2f, f, g, h, i, l, m, n, o, j, k, p, q, r, screenRect, screenRect2));
            return true;
         }
      }
   }

   public static void submit(GuiGraphics arg, GuiElementRenderState arg2) {
      GuiRenderState guiRenderState = state(arg);
      if (guiRenderState != null) {
         submitElement(guiRenderState, arg2);
      }
   }

   @Nullable
   public static ScreenRectangle bounds(Matrix3x2f matrix3x2f, float f, float g, float h, float i, @Nullable ScreenRectangle arg) {
      int i2 = Mth.floor(f);
      int i3 = Mth.floor(g);
      int i4 = Mth.ceil(h) - i2;
      int i5 = Mth.ceil(i) - i3;
      if (i4 > 0 && i5 > 0) {
         ScreenRectangle screenRect = new ScreenRectangle(i2, i3, i4, i5).transformMaxBounds(matrix3x2f);
         return arg != null ? arg.intersection(screenRect) : screenRect;
      } else {
         return null;
      }
   }

   private static void vanillaFill(GuiGraphics arg, float f, float g, float h, float i, int j, int k, float l) {
      int i2 = Math.round(f);
      int i3 = Math.round(g);
      int i4 = Math.round(f + h);
      int i5 = Math.round(g + i);
      if (l > 0.0F) {
         arg.renderOutline(i2, i3, i4 - i2, i5 - i3, j);
      } else if (j == k) {
         arg.fill(i2, i3, i4, i5, j);
      } else {
         arg.fillGradient(i2, i3, i4, i5, j, k);
      }
   }

   @Nullable
   static GuiRenderState state(GuiGraphics arg) {
      if (renderStateField == null && !renderStateFieldMissing) {
         for (Field field2 : GuiGraphics.class.getDeclaredFields()) {
            if (field2.getType() == GuiRenderState.class) {
               field2.setAccessible(true);
               renderStateField = field2;
               break;
            }
         }

         if (renderStateField == null) {
            renderStateFieldMissing = true;
            System.out.println("DrawContext render state field not found");
         }
      }

      if (renderStateField == null) {
         return null;
      } else if (arg == cachedGuiGraphics) {
         return cachedRenderState;
      } else {
         try {
            GuiRenderState guiRenderState = (GuiRenderState)renderStateField.get(arg);
            cachedGuiGraphics = arg;
            cachedRenderState = guiRenderState;
            return guiRenderState;
         } catch (IllegalAccessException illegalAccessException) {
            return null;
         }
      }
   }
}
