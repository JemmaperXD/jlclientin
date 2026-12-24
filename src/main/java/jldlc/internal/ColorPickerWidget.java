package jldlc.internal;

import jldlc.config.settings.NumberSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;

public final class ColorPickerWidget extends SettingWidget {
   private static final float ima = 67.0F;
   private static final float imb = 50.0F;
   private static final float imc = 9.0F;
   private static final float imd = 7.0F;
   private final NumberSetting hue;
   private final NumberSetting saturation;
   private final NumberSetting brightness;
   private int dragMode;

   public ColorPickerWidget() {
      this(ThemeManager.HUE, ThemeManager.SATURATION, ThemeManager.BRIGHTNESS);
   }

   ColorPickerWidget(NumberSetting numberSetting, NumberSetting numberSetting2, NumberSetting numberSetting3) {
      super(null);
      this.hue = numberSetting;
      this.saturation = numberSetting2;
      this.brightness = numberSetting3;
   }

   @Override
   public float height() {
      return 67.0F;
   }

   private float topY() {
      return this.y + 3.0F;
   }

   private float squareWidth() {
      return this.w - 9.0F - 7.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      if (this.dragMode != 0 && !clickGuiScreen.isDragging(this)) {
         this.dragMode = 0;
      }

      float f2 = (float)this.hue.get();
      float f3 = (float)this.saturation.get();
      float f4 = (float)this.brightness.get();
      float f5 = this.topY();
      float f6 = this.squareWidth();
      float f7 = ThemeManager.r(4.0F);
      int i = Colors.hsv(f2, 1.0F, 1.0F);
      Draw2D.gradient(arg, this.x, f5, f6, 50.0F, f7, -1, i, -16777216, -16777216);
      Draw2D.outline(arg, this.x, f5, f6, 50.0F, f7, 1.0F, ThemeManager.stroke);
      float f8 = this.x + f3 * f6;
      float f9 = f5 + (1.0F - f4) * 50.0F;
      Draw2D.shadow(arg, f8 - 3.5F, f9 - 3.5F, 7.0F, 7.0F, 3.5F, 2.0F, 1610612736);
      Draw2D.circle(arg, f8, f9, 3.5F, -1);
      Draw2D.circle(arg, f8, f9, 2.3F, Colors.hsv(f2, f3, f4));
      float f10 = this.x + f6 + 7.0F;
      float f11 = 8.333333F;
      float f12 = 4.5F;
      Draw2D.gradientV(arg, f10, f5, 9.0F, f11 + f12, f12, Colors.hsv(0.0F, 1.0F, 1.0F), Colors.hsv((f11 + f12) / 50.0F, 1.0F, 1.0F));
      Draw2D.gradientV(
         arg, f10, f5 + 50.0F - f11 - f12, 9.0F, f11 + f12, f12, Colors.hsv((50.0F - f11 - f12) / 50.0F, 1.0F, 1.0F), Colors.hsv(1.0F, 1.0F, 1.0F)
      );

      for (int i2 = 1; i2 < 5; i2++) {
         Draw2D.gradientV(arg, f10, f5 + f11 * i2, 9.0F, f11, 0.0F, Colors.hsv(i2 / 6.0F, 1.0F, 1.0F), Colors.hsv((i2 + 1) / 6.0F, 1.0F, 1.0F));
      }

      float f14 = f5 + f2 * 50.0F;
      Draw2D.shadow(arg, f10 - 1.5F, f14 - 2.0F, 12.0F, 4.0F, 2.0F, 2.0F, 1610612736);
      Draw2D.outline(arg, f10 - 1.5F, f14 - 2.0F, 12.0F, 4.0F, 2.0F, 1.3F, -1);
      int i3 = Colors.hsv(f2, f3, f4);
      String text = String.format(Locale.ROOT, "#%06X", i3 & 16777215);
      float f13 = f5 + 50.0F + 9.0F;
      Draw2D.circle(arg, this.x + 4.0F, f13, 3.5F, i3);
      UiKit.VALUE.draw(arg, text, this.x + 11.0F, UiKit.VALUE.centerTop(f13), ThemeManager.textDim);
      UiKit.SMALL
         .drawRight(
            arg,
            Math.round(f2 * 360.0F)
               + "°  "
               + Math.round(f3 * 100.0F)
               + "%  "
               + Math.round(f4 * 100.0F)
               + "%",
            this.x + this.w,
            UiKit.SMALL.centerTop(f13),
            ThemeManager.textMuted
         );
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return false;
      } else {
         float f2 = this.topY();
         if (UiKit.inside(f, g, this.x - 2.0F, f2 - 2.0F, this.squareWidth() + 4.0F, 54.0F)) {
            this.dragMode = 1;
         } else {
            if (!UiKit.inside(f, g, this.x + this.squareWidth() + 7.0F - 3.0F, f2 - 3.0F, 15.0F, 56.0F)) {
               return false;
            }

            this.dragMode = 2;
         }

         clickGuiScreen.startDrag(this);
         this.mouseDragged(f, g);
         return true;
      }
   }

   @Override
   public void mouseDragged(float f, float g) {
      float f2 = this.topY();
      if (this.dragMode == 1) {
         this.saturation.set(clamp01((f - this.x) / this.squareWidth()));
         this.brightness.set(1.0F - clamp01((g - f2) / 50.0F));
      } else if (this.dragMode == 2) {
         this.hue.set(Math.min(0.999F, clamp01((g - f2) / 50.0F)));
      }
   }

   private static float clamp01(float f) {
      return Math.max(0.0F, Math.min(1.0F, f));
   }
}
