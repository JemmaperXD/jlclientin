package jldlc.gui.widgets;

import jldlc.config.settings.EnumSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.PanelEffects;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.Localization;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class EnumSettingWidget extends SettingWidget {
   private static final float ROW_HEIGHT = 21.0F;
   private static final float BOX_HEIGHT = 14.0F;
   private static final float PILL_HEIGHT = 11.0F;
   private final EnumSetting enumSetting;
   private final SmoothDamp dropdownDamp = new SmoothDamp(16.0F);
   private final SmoothDamp pillXDamp = new SmoothDamp(18.0F, -1.0F);
   private final SmoothDamp pillWidthDamp = new SmoothDamp(18.0F, -1.0F);
   private boolean inline;
   private float boxX;
   private float boxY;
   private float boxWidth;

   EnumSettingWidget(EnumSetting enumSetting) {
      super(enumSetting);
      this.enumSetting = enumSetting;
   }

   @Override
   public float height() {
      return 21.0F;
   }

   private float modeWidth(String string) {
      return UiKit.VALUE.width(Localization.value(string)) + 11.0F;
   }

   private void layout() {
      List list = this.enumSetting.getModes();
      float f = 3.0F;

      for (String text : (Iterable<String>)(list)) {
         f += this.modeWidth(text);
      }

      float f2 = this.w - UiKit.LABEL.width(Localization.t(this.setting.getName())) - 10.0F;
      this.inline = list.size() <= 3 && f <= f2;
      if (this.inline) {
         this.boxWidth = f;
      } else {
         float f3 = 0.0F;

         for (String text2 : (Iterable<String>)(list)) {
            f3 = Math.max(f3, UiKit.VALUE.width(Localization.value(text2)));
         }

         this.boxWidth = Math.min(this.w * 0.6F, Math.max(60.0F, f3 + 24.0F));
      }

      this.boxX = this.x + this.w - this.boxWidth;
      this.boxY = this.y + 3.5F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.layout();
      boolean flag = UiKit.inside(f, g, this.boxX, this.boxY, this.boxWidth, 14.0F) && clickGuiScreen.canHover();
      float f2 = this.hover.step(flag, h);
      float f3 = this.dropdownDamp.step(clickGuiScreen.isDropdownFor(this.enumSetting), h);
      UiKit.LABEL.draw(arg, Localization.t(this.setting.getName()), this.x, UiKit.LABEL.centerTop(this.y + 10.5F), Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f2, f3)));
      float f4 = ThemeManager.r(4.0F);
      Draw2D.round(arg, this.boxX, this.boxY, this.boxWidth, 14.0F, f4, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, f2));
      Draw2D.outline(arg, this.boxX, this.boxY, this.boxWidth, 14.0F, f4, 1.0F, Colors.lerp(ThemeManager.stroke, ThemeManager.accent(150), f3));
      PanelEffects.inset(arg, this.boxX, this.boxY, this.boxWidth, 14.0F, f4, ThemeManager.lightness());
      if (this.inline) {
         this.renderTabs(arg, f, g, h);
      } else {
         this.renderDropdown(arg, f2, f3);
      }
   }

   private void renderTabs(GuiGraphics arg, float f, float g, float h) {
      List list = this.enumSetting.getModes();
      float f2 = this.boxX + 1.5F;
      float f3 = f2;
      float f4 = this.modeWidth((String)list.get(0));

      for (String text2 : (Iterable<String>)(list)) {
         float f5 = this.modeWidth(text2);
         if (text2.equals(this.enumSetting.get())) {
            f3 = f2;
            f4 = f5;
         }

         f2 += f5;
      }

      if (this.pillXDamp.get() < 0.0F) {
         this.pillXDamp.set(f3 - this.boxX);
         this.pillWidthDamp.set(f4);
      }

      float f12 = this.boxX + this.pillXDamp.step(f3 - this.boxX, h);
      float f13 = this.pillWidthDamp.step(f4, h);
      float f14 = ThemeManager.r(3.2F);
      float f6 = ThemeManager.lightness();
      float f7 = this.boxY + 1.5F;
      float f8 = 11.0F;
      Draw2D.shadow(arg, f12, f7 + 0.6F, f13, f8, f14, 1.4F, Colors.withAlpha(0, Math.round(110.0F - 70.0F * f6)));
      Draw2D.round(arg, f12, f7, f13, f8, f14, Colors.lerp(ThemeManager.cardHover, -1, 0.1F + 0.9F * f6));
      PanelEffects.sheen(arg, f12, f7, f13, f8, f14, 1.4F * (1.0F - 0.7F * f6));
      PanelEffects.rim(arg, f12, f7, f13, f8, f14, f6, 1.1F);
      f2 = this.boxX + 1.5F;
      float f9 = this.boxY + 7.0F;

      for (String text3 : (Iterable<String>)(list)) {
         float f10 = this.modeWidth(text3);
         float f11 = Math.max(0.0F, Math.min(f12 + f13, f2 + f10) - Math.max(f12, f2)) / f10;
         boolean flag = UiKit.inside(f, g, f2, this.boxY, f10, 14.0F);
         int i = flag ? ThemeManager.textDim : ThemeManager.textMuted;
         UiKit.VALUE.drawCentered(arg, Localization.value(text3), f2 + f10 * 0.5F, UiKit.VALUE.centerTop(f9), Colors.lerp(i, ThemeManager.text, f11));
         f2 += f10;
      }
   }

   private void renderDropdown(GuiGraphics arg, float f, float g) {
      String text2 = UiKit.VALUE.ellipsize(Localization.value(this.enumSetting.get()), this.boxWidth - 22.0F);
      float f2 = this.boxY + 7.0F;
      UiKit.VALUE.draw(arg, text2, this.boxX + 7.0F, UiKit.VALUE.centerTop(f2), Colors.lerp(ThemeManager.textDim, ThemeManager.text, 0.6F + f * 0.4F));
      float f3 = this.boxX + this.boxWidth - 8.5F;
      int i = Colors.lerp(ThemeManager.textMuted, ThemeManager.accent(), Math.max(g, f * 0.5F));
      arg.pose().pushMatrix();
      arg.pose().translate(f3, f2);
      arg.pose().rotate((float) Math.PI * g);
      IconRenderer.draw(arg, Icons.CHEVRON_DOWN, 0.0F, 0.0F, 7.0F, i);
      arg.pose().popMatrix();
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (!this.hovered(f, g)) {
         return false;
      } else if (i == 1) {
         this.enumSetting.cyclePrev();
         return true;
      } else if (i != 0) {
         return false;
      } else {
         if (this.inline) {
            float f2 = this.boxX + 1.5F;

            for (String text : this.enumSetting.getModes()) {
               float f3 = this.modeWidth(text);
               if (f >= f2 && f < f2 + f3) {
                  this.enumSetting.set(text);
                  return true;
               }

               f2 += f3;
            }

            this.enumSetting.cycle();
         } else {
            clickGuiScreen.openDropdown(this.enumSetting, this.boxX, this.boxY + 14.0F + 3.0F, this.boxWidth, this.boxY);
         }

         return true;
      }
   }
}
