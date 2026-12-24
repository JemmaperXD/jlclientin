package jldlc.gui.widgets;

import jldlc.config.settings.BoolSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Localization;
import net.minecraft.client.gui.GuiGraphics;

public final class BoolSettingWidget extends SettingWidget {
   private static final float inp = 20.0F;
   private final BoolSetting inq;
   private final SmoothDamp inr;

   BoolSettingWidget(BoolSetting boolSetting) {
      super(boolSetting);
      this.inq = boolSetting;
      this.inr = new SmoothDamp(14.0F, boolSetting.get() ? 1.0F : 0.0F);
   }

   @Override
   public float height() {
      return 20.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float f2 = this.hover.step(this.hovered(f, g) && clickGuiScreen.canHover(), h);
      float f3 = this.inr.step(this.inq.get(), h);
      float f4 = this.y + 10.0F;
      UiKit.LABEL.draw(arg, Localization.t(this.setting.getName()), this.x, UiKit.LABEL.centerTop(f4), Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f3 * 0.75F, f2)));
      UiKit.drawSwitch(arg, this.x + this.w - 17.0F, f4 - 4.75F, f3, f2);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i == 0 && this.hovered(f, g)) {
         this.inq.toggle();
         return true;
      } else {
         return false;
      }
   }
}
