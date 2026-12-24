package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;

public final class PaintListWidget extends SettingWidget {
   private static final float ROW_HEIGHT = 16.0F;
   private static final float PICKER_HEIGHT = 56.0F;
   private static final float PANEL_HEIGHT = 80.0F;
   private static final float HUE_BAR_WIDTH = 9.0F;
   private static final float GAP = 6.0F;
   private static final float SWATCH_RADIUS = 4.3F;
   private static final int PAINT_COUNT = Math.max(ThemeManager.MENU_PAINTS.length, ThemeManager.HUD_PAINTS.length);
   private final SmoothDamp[] rowHoverDamps = new SmoothDamp[PAINT_COUNT];
   private final SmoothDamp[] expandDamps = new SmoothDamp[PAINT_COUNT];
   private final SmoothDamp chipDamp = new SmoothDamp(16.0F);
   private String lastPaintKey = "";
   private int openIndex = -1;
   private float editHue;
   private float editSat;
   private float editBrightness;
   private float editAlpha = 1.0F;
   private int dragMode;
   private float dragOriginY;

   public PaintListWidget() {
      super(null);

      for (int i = 0; i < PAINT_COUNT; i++) {
         this.rowHoverDamps[i] = new SmoothDamp(16.0F);
         this.expandDamps[i] = new SmoothDamp(13.0F);
      }
   }

   private static ThemePaint[] hue() {
      return ThemeManager.PAINT.is("HUD") ? ThemeManager.HUD_PAINTS : ThemeManager.MENU_PAINTS;
   }

   @Override
   public float height() {
      float f = 4.0F;
      ThemePaint[] iogs = hue();

      for (int i = 0; i < iogs.length; i++) {
         f += 16.0F + 80.0F * this.expandDamps[i].get();
      }

      return f;
   }

   private float rowY(int i) {
      float f = this.y + 2.0F;

      for (int i2 = 0; i2 < i; i2++) {
         f += 16.0F + 80.0F * this.expandDamps[i2].get();
      }

      return f;
   }

   private float pickerWidth(ThemePaint arg) {
      return this.w - 15.0F * (arg.hasAlpha() ? 2.0F : 1.0F);
   }

   private void resetIfThemeChanged() {
      if (!ThemeManager.PAINT.get().equals(this.lastPaintKey)) {
         this.lastPaintKey = ThemeManager.PAINT.get();
         this.openIndex = -1;
         this.dragMode = 0;

         for (SmoothDamp vcj2 : this.expandDamps) {
            vcj2.set(0.0F);
         }
      }
   }

   private void loadPaintValues(ThemePaint arg, boolean bl) {
      int i = ThemeManager.paintColor(arg);
      if (bl || this.currentColor(arg) != (arg.hasAlpha() ? i : i | 0xFF000000)) {
         if (!arg.hud() && arg.slot() == 0) {
            this.editHue = (float)ThemeManager.BG_HUE.get();
            this.editSat = (float)ThemeManager.BG_SATURATION.get();
            this.editBrightness = (float)ThemeManager.BG_BRIGHTNESS.get();
            this.editAlpha = 1.0F;
         } else {
            float[] fs = Color.RGBtoHSB(i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF, null);
            if (fs[1] > 0.001F && fs[2] > 0.001F) {
               this.editHue = fs[0];
            }

            this.editSat = fs[1];
            this.editBrightness = fs[2];
            this.editAlpha = arg.hasAlpha() ? Colors.alpha(i) / 255.0F : 1.0F;
         }
      }
   }

   private int currentColor(ThemePaint arg) {
      return Colors.withAlpha(Colors.hsv(this.editHue, this.editSat, this.editBrightness), arg.hasAlpha() ? Math.round(this.editAlpha * 255.0F) : 255);
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.resetIfThemeChanged();
      if (this.dragMode != 0 && !clickGuiScreen.isDragging(this)) {
         this.dragMode = 0;
      }

      ThemePaint[] iogs = hue();
      float f2 = this.y + 2.0F;

      for (int i = 0; i < iogs.length; i++) {
         ThemePaint iog2 = iogs[i];
         float f3 = this.expandDamps[i].step(i == this.openIndex, h);
         boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.x - 3.0F, f2, this.w + 6.0F, 16.0F);
         float f4 = this.rowHoverDamps[i].step(flag, h);
         this.drawRow(arg, iog2, f2, f4, f3);
         if (flag) {
            clickGuiScreen.hint(
               Localization.t(iog2.name())
                  + Localization.s(
                     "  ·  click: pick  ·  right click: Auto",
                     "  ·  клик: выбрать  ·  ПКМ: авто"
                  )
            );
         }

         f2 += 16.0F;
         if (f3 > 0.01F) {
            float f5 = 80.0F * f3;
            if (i == this.openIndex) {
               Draw2D.pushScissor(arg, this.x - 3.0F, f2, this.w + 6.0F, f5);
               Draw2D.pushAlpha(Math.min(1.0F, f3 * 1.4F));
               if (this.dragMode == 0) {
                  this.loadPaintValues(iog2, false);
               }

               this.dragOriginY = f2 + 4.0F;
               this.drawPicker(arg, clickGuiScreen, iog2, f2 + 4.0F, f, g, h);
               Draw2D.popAlpha();
               Draw2D.popScissor(arg);
            }

            f2 += f5;
         }
      }
   }

   private void drawRow(GuiGraphics arg, ThemePaint arg2, float f, float g, float h) {
      float f2 = f + 8.0F;
      float f3 = ThemeManager.r(4.0F);
      float f4 = Math.max(g, h * 0.6F);
      if (f4 > 0.01F) {
         Draw2D.round(arg, this.x - 3.0F, f + 0.5F, this.w + 6.0F, 15.0F, f3, Colors.withAlpha(ThemeManager.hover, Math.round(Colors.alpha(ThemeManager.hover) * 2.0F * f4)));
      }

      int i = ThemeManager.paintColor(arg2);
      drawSwatch(arg, this.x + 4.3F + 1.0F, f2, 4.3F, i);
      UiKit.LABEL
         .draw(
            arg,
            UiKit.LABEL.ellipsize(Localization.t(arg2.name()), this.w * 0.62F),
            this.x + 8.6F + 7.0F,
            UiKit.LABEL.centerTop(f2),
            Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(g, h))
         );
      boolean flag = ThemeManager.isPainted(arg2);
      String text2 = flag ? colorLabel(i, arg2.hasAlpha()) : Localization.value("Auto");
      UiKit.SMALL
         .drawRight(arg, text2, this.x + this.w, UiKit.SMALL.centerTop(f2), flag ? Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, 0.6F + 0.4F * g) : ThemeManager.textMuted);
   }

   private static void drawSwatch(GuiGraphics arg, float f, float g, float h, int i) {
      if (Colors.alpha(i) < 250) {
         Draw2D.round(arg, f - h, g - h, h, h * 2.0F, h, 0.0F, 0.0F, h, -4934468);
         Draw2D.round(arg, f, g - h, h, h * 2.0F, 0.0F, h, h, 0.0F, -13750732);
      }

      Draw2D.circle(arg, f, g, h, i);
      Draw2D.circleOutline(arg, f, g, h, 0.8F, Colors.withAlpha(ThemeManager.textMuted, 110));
   }

   private static String colorLabel(int i, boolean bl) {
      String text = String.format(Locale.ROOT, "#%06X", i & 16777215);
      int i2 = Colors.alpha(i);
      return bl && i2 < 255 ? text + "  " + Math.round(i2 / 2.55F) + "%" : text;
   }

   private void drawPicker(GuiGraphics arg, ClickGuiScreen clickGuiScreen, ThemePaint arg2, float f, float g, float h, float i) {
      float f2 = this.editHue;
      float f3 = this.editSat;
      float f4 = this.editBrightness;
      float f5 = this.editAlpha;
      float f6 = this.pickerWidth(arg2);
      float f7 = ThemeManager.r(4.0F);
      int i2 = Colors.hsv(f2, 1.0F, 1.0F);
      Draw2D.gradient(arg, this.x, f, f6, 56.0F, f7, -1, i2, -16777216, -16777216);
      Draw2D.outline(arg, this.x, f, f6, 56.0F, f7, 1.0F, ThemeManager.stroke);
      float f8 = this.x + f3 * f6;
      float f9 = f + (1.0F - f4) * 56.0F;
      int i3 = Colors.hsv(f2, f3, f4);
      Draw2D.shadow(arg, f8 - 3.5F, f9 - 3.5F, 7.0F, 7.0F, 3.5F, 2.0F, 1610612736);
      Draw2D.circle(arg, f8, f9, 3.5F, -1);
      Draw2D.circle(arg, f8, f9, 2.3F, i3);
      float f10 = this.x + f6 + 6.0F;
      float f11 = 9.333333F;
      float f12 = 4.5F;
      Draw2D.gradientV(arg, f10, f, 9.0F, f11 + f12, f12, Colors.hsv(0.0F, 1.0F, 1.0F), Colors.hsv((f11 + f12) / 56.0F, 1.0F, 1.0F));
      Draw2D.gradientV(
         arg, f10, f + 56.0F - f11 - f12, 9.0F, f11 + f12, f12, Colors.hsv((56.0F - f11 - f12) / 56.0F, 1.0F, 1.0F), Colors.hsv(1.0F, 1.0F, 1.0F)
      );

      for (int i4 = 1; i4 < 5; i4++) {
         Draw2D.gradientV(arg, f10, f + f11 * i4, 9.0F, f11, 0.0F, Colors.hsv(i4 / 6.0F, 1.0F, 1.0F), Colors.hsv((i4 + 1) / 6.0F, 1.0F, 1.0F));
      }

      drawHandle(arg, f10, f + f2 * 56.0F);
      if (arg2.hasAlpha()) {
         float f16 = f10 + 9.0F + 6.0F;
         Draw2D.pushScissor(arg, f16, f, 9.0F, 56.0F);
         float f13 = 4.5F;

         for (int i5 = 0; i5 * f13 < 56.0F; i5++) {
            for (int i6 = 0; i6 < 2; i6++) {
               Draw2D.rect(
                  arg, f16 + i6 * f13, f + i5 * f13, f13, Math.min(f13, 56.0F - i5 * f13), (i5 + i6) % 2 == 0 ? -1644822 : -6645086
               );
            }
         }

         Draw2D.popScissor(arg);
         Draw2D.gradientV(arg, f16, f, 9.0F, 56.0F, 0.0F, i3, Colors.withAlpha(i3, 0));
         Draw2D.outline(arg, f16, f, 9.0F, 56.0F, Math.min(f12, ThemeManager.r(3.0F)), 1.0F, ThemeManager.stroke);
         drawHandle(arg, f16, f + (1.0F - f5) * 56.0F);
      }

      float f17 = f + 56.0F + 10.0F;
      int i7 = Colors.withAlpha(i3, arg2.hasAlpha() ? Math.round(f5 * 255.0F) : 255);
      drawSwatch(arg, this.x + 4.0F, f17, 3.5F, i7);
      UiKit.VALUE.draw(arg, colorLabel(i7, arg2.hasAlpha()), this.x + 11.0F, UiKit.VALUE.centerTop(f17), ThemeManager.textDim);
      boolean flag = !arg2.hud() && arg2.slot() == 0;
      if (flag || ThemeManager.isPainted(arg2)) {
         String text2 = flag
            ? Localization.s("Default", "По умолчанию")
            : Localization.value("Auto");
         float f14 = Math.max(16.0F, UiKit.SMALL.width(text2) + 9.0F);
         float f15 = this.chipDamp.step(clickGuiScreen.canHover() && UiKit.inside(g, h, this.x + this.w - f14, f17 - 5.5F, f14, 11.0F), i);
         UiKit.drawChip(arg, text2, this.x + this.w, f17, Colors.lerp(ThemeManager.textDim, ThemeManager.text, f15), Colors.lerp(ThemeManager.stroke, ThemeManager.accent(150), f15), f15);
      }
   }

   private static void drawHandle(GuiGraphics arg, float f, float g) {
      Draw2D.shadow(arg, f - 1.5F, g - 2.0F, 12.0F, 4.0F, 2.0F, 2.0F, 1610612736);
      Draw2D.outline(arg, f - 1.5F, g - 2.0F, 12.0F, 4.0F, 2.0F, 1.3F, -1);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      ThemePaint[] iogs = hue();

      for (int i2 = 0; i2 < iogs.length; i2++) {
         ThemePaint iog2 = iogs[i2];
         float f2 = this.rowY(i2);
         if (UiKit.inside(f, g, this.x - 3.0F, f2, this.w + 6.0F, 16.0F)) {
            if (i == 1) {
               ThemeManager.clearPaint(iog2);
               if (i2 == this.openIndex) {
                  this.loadPaintValues(iog2, true);
               }

               return true;
            }

            if (i != 0) {
               return false;
            }

            this.openIndex = this.openIndex == i2 ? -1 : i2;
            if (this.openIndex == i2) {
               this.loadPaintValues(iog2, true);
            }

            return true;
         }

         if (i2 == this.openIndex && this.expandDamps[i2].get() > 0.9F && i == 0 && this.tryStartDrag(clickGuiScreen, iog2, f2 + 16.0F + 4.0F, f, g)) {
            return true;
         }
      }

      return false;
   }

   private boolean tryStartDrag(ClickGuiScreen clickGuiScreen, ThemePaint arg, float f, float g, float h) {
      float f2 = this.pickerWidth(arg);
      float f3 = this.x + f2 + 6.0F;
      this.dragOriginY = f;
      if (UiKit.inside(g, h, this.x - 2.0F, f - 2.0F, f2 + 4.0F, 60.0F)) {
         this.dragMode = 1;
      } else if (UiKit.inside(g, h, f3 - 3.0F, f - 3.0F, 15.0F, 62.0F)) {
         this.dragMode = 2;
      } else {
         if (!arg.hasAlpha() || !UiKit.inside(g, h, f3 + 9.0F + 6.0F - 3.0F, f - 3.0F, 15.0F, 62.0F)) {
            float f4 = f + 56.0F + 10.0F;
            boolean flag = !arg.hud() && arg.slot() == 0;
            String text = flag ? Localization.s("Default", "По умолчанию") : Localization.value("Auto");
            float f5 = Math.max(16.0F, UiKit.SMALL.width(text) + 9.0F);
            if ((flag || ThemeManager.isPainted(arg)) && UiKit.inside(g, h, this.x + this.w - f5, f4 - 5.5F, f5, 11.0F)) {
               ThemeManager.clearPaint(arg);
               this.loadPaintValues(arg, true);
               return true;
            }

            return false;
         }

         this.dragMode = 3;
      }

      clickGuiScreen.startDrag(this);
      this.mouseDragged(g, h);
      return true;
   }

   @Override
   public void mouseDragged(float f, float g) {
      ThemePaint[] iogs = hue();
      if (this.openIndex >= 0 && this.openIndex < iogs.length && this.dragMode != 0) {
         ThemePaint iog2 = iogs[this.openIndex];
         float f2 = clamp01((g - this.dragOriginY) / 56.0F);
         switch (this.dragMode) {
            case 1:
               this.editSat = clamp01((f - this.x) / this.pickerWidth(iog2));
               this.editBrightness = 1.0F - f2;
               break;
            case 2:
               this.editHue = Math.min(0.999F, f2);
               break;
            default:
               this.editAlpha = 1.0F - f2;
         }

         if (this.dragMode != 3 && iog2.hasAlpha() && !ThemeManager.isPainted(iog2) && this.editAlpha < 0.35F) {
            this.editAlpha = 1.0F;
         }

         ThemeManager.setPaint(iog2, this.currentColor(iog2), this.editHue, this.editSat, this.editBrightness);
      }
   }

   private static float clamp01(float f) {
      return Math.max(0.0F, Math.min(1.0F, f));
   }
}
