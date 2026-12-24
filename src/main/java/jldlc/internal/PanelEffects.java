package jldlc.internal;

import net.minecraft.client.gui.GuiGraphics;

public final class PanelEffects {
   public static boolean enabled = true;

   private PanelEffects() {
   }

   public static void shadow(GuiGraphics arg, float f, float g, float h, float i, float j, float k, float l) {
      if (enabled) {
         float f2 = 1.0F - 0.55F * l;
         Draw2D.shadow(arg, f, g + 0.6F + 0.3F * k, h, i, j, 1.6F + 0.6F * k, Colors.withAlpha(0, Math.round((70.0F + 12.0F * k) * f2)));
         Draw2D.shadow(arg, f, g + 2.0F + 2.2F * k, h, i, j, 7.0F + 5.0F * k, Colors.withAlpha(0, Math.round((34.0F + 16.0F * k) * f2)));
      }
   }

   public static void rim(GuiGraphics arg, float f, float g, float h, float i, float j, float k, float l) {
      if (enabled) {
         int i2 = Colors.withAlpha(16777215, Math.round(Math.min(255.0F, (44.0F + 150.0F * k) * l)));
         int i3 = k > 0.5F ? Colors.withAlpha(0, Math.round(26.0F * l)) : Colors.withAlpha(16777215, Math.round(7.0F * l));
         Draw2D.outlineGradientV(arg, f, g, h, i, j, 1.0F, i2, i3);
      }
   }

   public static void sheen(GuiGraphics arg, float f, float g, float h, float i, float j, float k) {
      if (enabled) {
         float f2 = Math.min(i, Math.max(j * 2.0F, i * 0.55F));
         int i2 = Colors.withAlpha(16777215, Math.round(14.0F * k));
         Draw2D.gradient(arg, f, g, h, f2, j, j, 0.0F, 0.0F, i2, i2, 16777215, 16777215);
      }
   }

   public static void inset(GuiGraphics arg, float f, float g, float h, float i, float j, float k) {
      if (enabled) {
         int i2 = Colors.withAlpha(0, Math.round(70.0F - 40.0F * k));
         Draw2D.outlineGradientV(arg, f, g, h, i, j, 1.0F, i2, 0);
      }
   }
}
