package jldlc.gui.widgets;

import jldlc.config.settings.NumberSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.PanelEffects;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Localization;
import net.minecraft.client.gui.GuiGraphics;

public final class NumberSettingWidget extends SettingWidget {
   private static final float imv = 25.0F;
   private static final float imw = 17.5F;
   private static final float imx = 2.5F;
   private final NumberSetting numberSetting;
   private final SmoothDamp valueAnim;
   private final SmoothDamp dragAnim = new SmoothDamp(16.0F);
   private boolean dragging;

   NumberSettingWidget(NumberSetting numberSetting) {
      super(numberSetting);
      this.numberSetting = numberSetting;
      this.valueAnim = new SmoothDamp(18.0F, (float)numberSetting.getFraction());
   }

   @Override
   public float height() {
      return 25.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      if (this.dragging && !clickGuiScreen.isDragging(this)) {
         this.dragging = false;
      }

      float f2 = this.hover.step(this.hovered(f, g) && clickGuiScreen.canHover(), h);
      float f3 = this.dragAnim.step(this.dragging, h);
      float f4 = this.valueAnim.step((float)this.numberSetting.getFraction(), h);
      float f5 = this.y + 7.5F;
      UiKit.LABEL.draw(arg, Localization.t(this.setting.getName()), this.x, UiKit.LABEL.centerTop(f5), Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f2, f3)));
      UiKit.VALUE.drawRight(arg, this.numberSetting.display(), this.x + this.w, UiKit.VALUE.centerTop(f5), Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f3, f2 * 0.6F)));
      float f6 = this.y + 17.5F;
      float f7 = 2.5F + f2 * 0.4F + f3 * 0.4F;
      float f8 = f6 + 1.25F;
      Draw2D.round(arg, this.x, f8 - f7 * 0.5F, this.w, f7, f7 * 0.5F, ThemeManager.track);
      float f9 = Math.max(f7, this.w * f4);
      Draw2D.gradientH(arg, this.x, f8 - f7 * 0.5F, f9, f7, f7 * 0.5F, ThemeManager.accent(), ThemeManager.accent2());
      PanelEffects.inset(arg, this.x, f8 - f7 * 0.5F, this.w, f7, f7 * 0.5F, ThemeManager.lightness());
      float f10 = this.x + this.w * f4;
      float f11 = 3.2F + f2 * 0.4F + f3 * 0.6F;
      Draw2D.shadow(
         arg,
         f10 - f11,
         f8 - f11 + 0.8F + f3 * 0.6F,
         f11 * 2.0F,
         f11 * 2.0F,
         f11,
         1.6F + f3 * 1.6F,
         Colors.withAlpha(0, Math.round(110.0F + 40.0F * f3))
      );
      Draw2D.gradientV(arg, f10 - f11, f8 - f11, f11 * 2.0F, f11 * 2.0F, f11, -1, -2302750);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (!this.hovered(f, g)) {
         return false;
      } else if (i == 1) {
         this.numberSetting.reset();
         return true;
      } else if (i == 0) {
         this.dragging = true;
         clickGuiScreen.startDrag(this);
         this.mouseDragged(f, g);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void mouseDragged(float f, float g) {
      this.numberSetting.setFromFraction((f - this.x) / this.w);
   }
}
