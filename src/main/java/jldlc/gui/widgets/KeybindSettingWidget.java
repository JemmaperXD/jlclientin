package jldlc.gui.widgets;

import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ThemeManager;
import jldlc.internal.KeybindTarget;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Localization;
import net.minecraft.client.gui.GuiGraphics;

public final class KeybindSettingWidget extends SettingWidget {
   private static final float icu = 20.0F;
   private final String label;
   private final KeybindTarget target;
   private final SmoothDamp bindAnim = new SmoothDamp(14.0F);

   public KeybindSettingWidget(String string, KeybindTarget arg) {
      this(null, string, arg);
   }

   KeybindSettingWidget(Setting setting, String string, KeybindTarget arg) {
      super(setting);
      this.label = string;
      this.target = arg;
   }

   @Override
   public float height() {
      return 20.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float f2 = this.hover.step(this.hovered(f, g) && clickGuiScreen.canHover(), h);
      float f3 = this.bindAnim.step(clickGuiScreen.binding() == this.target, h);
      float f4 = this.y + 10.0F;
      UiKit.LABEL.draw(arg, Localization.t(this.label), this.x, UiKit.LABEL.centerTop(f4), Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f2, f3)));
      String text2 = f3 > 0.5F ? "..." : UiKit.keyName(this.target.get());
      float f5 = f3 > 0.01F ? 0.55F + 0.45F * (float)Math.sin(System.nanoTime() / 1.6E8) : 0.0F;
      UiKit.drawChip(
         arg, text2, this.x + this.w, f4, Colors.lerp(ThemeManager.text, ThemeManager.accent(), f3), Colors.lerp(ThemeManager.stroke, ThemeManager.accent((int)(120.0F + 110.0F * f5)), f3), f2
      );
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (this.hovered(f, g) && i == 0) {
         clickGuiScreen.startBinding(this.target);
         return true;
      } else {
         return false;
      }
   }
}
