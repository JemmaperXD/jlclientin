package jldlc.internal;

import net.minecraft.client.gui.GuiGraphics;

public final class ScaledFontFace {
   private final FontWeight weight;
   private final float size;
   private final FontFace[] stepFonts = new FontFace[NametagRenderer.scaleSteps.length];

   ScaledFontFace(FontWeight arg, float f) {
      this.weight = arg;
      this.size = f;
   }

   FontFace font() {
      FontFace vdn2 = this.stepFonts[NametagRenderer.step];
      if (vdn2 == null) {
         vdn2 = FontRegistry.get(this.weight, this.size * NametagRenderer.scaleSteps[NametagRenderer.step]);
         this.stepFonts[NametagRenderer.step] = vdn2;
      }

      return vdn2;
   }

   float width(String string) {
      return this.font().width(string) / NametagRenderer.scaleSteps[NametagRenderer.step];
   }

   float capHeight() {
      return this.font().capHeight() / NametagRenderer.scaleSteps[NametagRenderer.step];
   }

   float centerTop(float f) {
      float f2 = NametagRenderer.scaleSteps[NametagRenderer.step];
      return this.font().centerTop(f * f2) / f2;
   }

   float draw(GuiGraphics arg, String string, float f, float g, int i) {
      float f2 = NametagRenderer.scaleSteps[NametagRenderer.step];
      arg.pose().pushMatrix();
      arg.pose().scale(1.0F / f2, 1.0F / f2);
      float f3 = this.font().draw(arg, string, f * f2, g * f2, i);
      arg.pose().popMatrix();
      return f3 / f2;
   }
}
