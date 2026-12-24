package jldlc.gui.widgets;

import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Localization;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class ThemeSettingWidget extends SettingWidget {
   private static final float WIDGET_HEIGHT = 30.0F;
   private static final float SWATCH_GAP = 10.0F;
   private final ThemeSetting themeSetting;
   private final SmoothDamp[] hoverDamps;
   private final SmoothDamp[] selectionDamps;

   ThemeSettingWidget(ThemeSetting themeSetting) {
      super(themeSetting);
      this.themeSetting = themeSetting;
      int i = themeSetting.getModes().size();
      this.hoverDamps = new SmoothDamp[i];
      this.selectionDamps = new SmoothDamp[i];

      for (int i2 = 0; i2 < i; i2++) {
         this.hoverDamps[i2] = new SmoothDamp(16.0F);
         this.selectionDamps[i2] = new SmoothDamp(14.0F, i2 == themeSetting.index() ? 1.0F : 0.0F);
      }
   }

   @Override
   public float height() {
      return 30.0F;
   }

   private float swatchX(int i, int j) {
      float f = (this.w - 10.0F * j) / (j - 1);
      return this.x + 5.0F + i * (10.0F + f);
   }

   private float swatchY() {
      return this.y + 30.0F - 5.0F - 4.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = this.themeSetting.getModes();
      int i = list.size();
      float f2 = this.swatchY();
      int i2 = -1;

      for (int i3 = 0; i3 < i; i3++) {
         float f3 = this.swatchX(i3, i);
         boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, f3 - 5.0F - 2.0F, f2 - 5.0F - 2.0F, 14.0F, 14.0F);
         if (flag) {
            i2 = i3;
         }

         float f4 = this.hoverDamps[i3].step(flag, h);
         float f5 = this.selectionDamps[i3].step(i3 == this.themeSetting.index(), h);
         float f6 = 5.0F + f4 * 0.7F - f5 * 1.1F;
         int[] is = ThemeSetting.pair(i3);
         if (f5 > 0.01F) {
            Draw2D.circleOutline(arg, f3, f2, 6.7F, 1.1F, Colors.mulAlpha(ThemeManager.text, f5 * 0.9F));
         }

         if (i3 == 0) {
            Draw2D.circle(arg, f3, f2, f6, Colors.withAlpha(ThemeManager.window, 255));
            Draw2D.circleOutline(arg, f3, f2, f6, 0.8F, ThemeManager.stroke);
            float f7 = f6 * 0.55F;
            Draw2D.gradient(arg, f3 - f7, f2 - f7, f7 * 2.0F, f7 * 2.0F, f7, is[0], is[1], is[1], is[0]);
         } else {
            Draw2D.gradient(arg, f3 - f6, f2 - f6, f6 * 2.0F, f6 * 2.0F, f6, is[0], is[1], is[1], is[0]);
         }
      }

      UiKit.LABEL.draw(arg, Localization.t(this.setting.getName()), this.x, UiKit.LABEL.centerTop(this.y + 7.0F), i2 >= 0 ? ThemeManager.text : ThemeManager.textDim);
      String text2 = Localization.value(i2 >= 0 ? (String)list.get(i2) : this.themeSetting.get());
      UiKit.SMALL.drawRight(arg, text2, this.x + this.w, UiKit.SMALL.centerTop(this.y + 7.0F), i2 >= 0 ? ThemeManager.textDim : ThemeManager.textMuted);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (!this.hovered(f, g)) {
         return false;
      } else if (i == 1) {
         this.themeSetting.cyclePrev();
         return true;
      } else if (i != 0) {
         return false;
      } else {
         List list = this.themeSetting.getModes();
         int i2 = list.size();
         float f2 = this.swatchY();

         for (int i3 = 0; i3 < i2; i3++) {
            float f3 = this.swatchX(i3, i2);
            if (UiKit.inside(f, g, f3 - 5.0F - 2.0F, f2 - 5.0F - 2.0F, 14.0F, 14.0F)) {
               this.themeSetting.set((String)list.get(i3));
               return true;
            }
         }

         return false;
      }
   }
}
