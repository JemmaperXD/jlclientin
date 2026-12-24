package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.gui.GuiGraphics;

public final class SpinnerRenderer {
   private SpinnerRenderer() {
   }

   public static void draw(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, float k, int l) {
      Draw2D.arc(arg, f, g, h, i, 0.0F, 1.0F, WordmarkRenderer.rgba(16777215, 0.13F));
      float f2 = j * 1.05F + 0.04F * (float)Math.sin(j * 2.4F);
      float f3 = 0.2F + 0.14F * (0.5F + 0.5F * (float)Math.sin(j * 2.4F - 0.6F));
      float f4 = EasingFunctions.inOutCubic(k);
      f3 += (1.0F - f3) * f4;
      int i2 = WordmarkRenderer.rgba(l, 1.0F);
      int i3 = WordmarkRenderer.rgba(16777215, 1.0F);
      Draw2D.arc(arg, f, g, h, i, f2 - f3, f3, i2, i3, i3, i2);
      if (gpuTextureView != null) {
         Draw2D.additive(true);
         float f5 = 0.35F + 0.5F * (1.0F - Math.abs(k * 2.0F - 1.0F)) * (k > 0.0F ? 1.0F : 0.0F);
         Draw2D.sprite(arg, gpuTextureView, f, g, h * 5.0F, WordmarkRenderer.rgba(l, 0.18F * f5 + 0.06F));
         double d = f2 % 1.0F * Math.PI * 2.0;
         float f6 = f + (float)Math.sin(d) * (h - i * 0.5F);
         float f7 = g - (float)Math.cos(d) * (h - i * 0.5F);
         Draw2D.sprite(arg, gpuTextureView, f6, f7, i * 7.0F, WordmarkRenderer.rgba(16777215, 0.55F * (1.0F - f4)));
         Draw2D.additive(false);
      }
   }
}
