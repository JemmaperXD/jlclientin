package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class AccentPickerWidget extends SettingWidget {
   private static final float hht = 22.0F;
   private static final float hhu = 12.0F;
   private final SmoothDamp[] hoverAnims;
   private final SmoothDamp[] selectAnims;

   public AccentPickerWidget() {
      super(ThemeManager.ACCENT);
      int i = ThemeManager.ACCENT.getModes().size();
      this.hoverAnims = new SmoothDamp[i];
      this.selectAnims = new SmoothDamp[i];

      for (int i2 = 0; i2 < i; i2++) {
         this.hoverAnims[i2] = new SmoothDamp(16.0F);
         this.selectAnims[i2] = new SmoothDamp(14.0F, i2 == ThemeManager.ACCENT.index() ? 1.0F : 0.0F);
      }
   }

   @Override
   public float height() {
      return 22.0F;
   }

   private float dotX(int i, int j) {
      float f = (this.w - 12.0F * j) / (j - 1);
      return this.x + 6.0F + i * (12.0F + f);
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = ThemeManager.ACCENT.getModes();
      int i = list.size();
      float f2 = this.y + 11.0F;
      int i2 = -1;
      ThemePreset iom2 = ThemeManager.preset();

      for (int i3 = 0; i3 < i; i3++) {
         float f3 = this.dotX(i3, i);
         boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, f3 - 6.0F - 2.0F, f2 - 6.0F - 2.0F, 16.0F, 16.0F);
         if (flag) {
            i2 = i3;
         }

         float f4 = this.hoverAnims[i3].step(flag, h);
         float f5 = this.selectAnims[i3].step(i3 == ThemeManager.ACCENT.index(), h);
         float f6 = 6.0F + f4 * 0.8F - f5 * 1.2F;
         boolean flag2 = i3 == i - 1;
         boolean flag3 = i3 == 0;
         int[] is = ThemeManager.accentPair(i3, iom2);
         if (f5 > 0.01F) {
            Draw2D.circleOutline(arg, f3, f2, 7.8F, 1.2F, Colors.mulAlpha(ThemeManager.text, f5 * 0.9F));
         }

         if (flag2) {
            Draw2D.gradient(arg, f3 - f6, f2 - f6, f6 * 2.0F, f6 * 2.0F, f6, -45715, -11930, -16329056, -11698945);
            Draw2D.circle(arg, f3, f2, f6 * 0.5F, is[0]);
         } else if (flag3) {
            Draw2D.circle(arg, f3, f2, f6, Colors.withAlpha(ThemeManager.window, 255));
            Draw2D.circleOutline(arg, f3, f2, f6, 0.8F, ThemeManager.stroke);
            Draw2D.gradient(arg, f3 - f6 * 0.55F, f2 - f6 * 0.55F, f6 * 1.1F, f6 * 1.1F, f6 * 0.55F, is[0], is[1], is[1], is[0]);
         } else {
            Draw2D.gradient(arg, f3 - f6, f2 - f6, f6 * 2.0F, f6 * 2.0F, f6, is[0], is[1], is[1], is[0]);
         }
      }

      if (i2 >= 0) {
         clickGuiScreen.hint(
            i2 == 0
               ? Localization.s("Auto  ·  the theme's own accent", "Авто  ·  акцент самой темы")
               : Localization.value((String)list.get(i2))
         );
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return false;
      } else {
         List list = ThemeManager.ACCENT.getModes();
         int i2 = list.size();
         float f2 = this.y + 11.0F;

         for (int i3 = 0; i3 < i2; i3++) {
            float f3 = this.dotX(i3, i2);
            if (UiKit.inside(f, g, f3 - 6.0F - 2.0F, f2 - 6.0F - 2.0F, 16.0F, 16.0F)) {
               ThemeManager.ACCENT.set((String)list.get(i3));
               return true;
            }
         }

         return false;
      }
   }
}
