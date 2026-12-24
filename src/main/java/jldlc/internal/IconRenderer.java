package jldlc.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;

public final class IconRenderer {
   private static final float vjg = 1.8F;
   private static final float vjh = 1.15F;
   private static final int vji = 1;
   private static final int vjj = 12;
   private static final Map<Long, IconAtlas> atlasCache = new LinkedHashMap<>(16, 0.75F, true);
   private static final List<RetiredIconAtlas> retiredAtlases = new ArrayList<>();
   private static boolean unavailable;

   private IconRenderer() {
   }

   public static void draw(GuiGraphics arg, Icons arg2, float f, float g, float h, int i) {
      int i2 = Draw2D.fade(i);
      if (i2 >>> 24 != 0 && !(h <= 0.0F) && !unavailable) {
         FrameClock.observe(arg);
         releaseStaleAtlases();
         float f2 = totalScale();
         IconAtlas vjb2 = obtainAtlas(h, f2);
         if (vjb2 != null) {
            float f3 = vjb2.px / f2;
            float f4 = 1.0F / f2;
            float f5 = Math.round((f - f3 * 0.5F) * f2) / f2 - f4;
            float f6 = Math.round((g - f3 * 0.5F) * f2) / f2 - f4;
            float f7 = f5 + f3 + f4 * 2.0F;
            float f8 = f6 + f3 + f4 * 2.0F;
            int i3 = arg2.ordinal();
            float[] fs = vjb2.uv(i3);
            Matrix3x2f matrix3x2f = new Matrix3x2f(arg.pose());
            ScreenRectangle screenRect = Draw2D.scissor();
            ScreenRectangle screenRect2 = Draw2D.bounds(matrix3x2f, f5, f6, f7, f8, screenRect);
            if (screenRect2 != null) {
               TextureSetup textureSetup = TextureSetup.singleTexture(vjb2.view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               float[] fs2 = new float[]{f5, f6, f7, f8, fs[0], fs[1], fs[2], fs[3]};
               Draw2D.submit(arg, new BatchedQuadRenderState(textureSetup, matrix3x2f, fs2, new int[]{i2}, 1, screenRect, screenRect2));
            }
         }
      }
   }

   private static float totalScale() {
      Minecraft client = Minecraft.getInstance();
      int i = client.getWindow() != null ? client.getWindow().getGuiScale() : 2;
      return Math.max(1, i) * FontFace.renderScale();
   }

   private static IconAtlas obtainAtlas(float f, float g) {
      int i = Math.max(6, Math.round(f * g));
      IconAtlas vjb2 = atlasCache.get((long)i);
      if (vjb2 != null) {
         return vjb2;
      } else if (!RenderSystem.isOnRenderThread()) {
         return null;
      } else {
         try {
            vjb2 = IconAtlas.build(i);
         } catch (Throwable throwable) {
            unavailable = true;
            System.out.println("icons unavailable: " + throwable);
            return null;
         }

         atlasCache.put((long)i, vjb2);

         while (atlasCache.size() > 12) {
            Long num = atlasCache.keySet().iterator().next();
            retiredAtlases.add(new RetiredIconAtlas(atlasCache.remove(num), FrameClock.frame()));
         }

         return vjb2;
      }
   }

   private static void releaseStaleAtlases() {
      if (!retiredAtlases.isEmpty()) {
         long l = FrameClock.frame();
         retiredAtlases.removeIf(arg -> {
            if (l - arg.viy > 2L) {
               arg.vix.close();
               return true;
            } else {
               return false;
            }
         });
      }
   }
}
