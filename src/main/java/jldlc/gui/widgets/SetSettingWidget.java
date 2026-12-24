package jldlc.gui.widgets;

import jldlc.config.settings.SetSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.SetSettingPickerWindow;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Icons;
import jldlc.internal.Localization;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphics;

public final class SetSettingWidget extends SettingWidget {
   private static final float WIDGET_HEIGHT = 26.0F;
   private static final float BUTTON_WIDTH = 66.0F;
   private static final float BUTTON_HEIGHT = 17.0F;
   private static final int MAX_ICONS = 5;
   private final SetSetting setSetting;
   private final SmoothDamp hoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp pressDamp = new SmoothDamp(10.0F);
   private int lastVersion = -1;
   private final List<ItemStack> iconStacks = new ArrayList<>();

   SetSettingWidget(SetSetting setSetting) {
      super(setSetting);
      this.setSetting = setSetting;
   }

   @Override
   public float height() {
      return 26.0F;
   }

   private void refreshIcons() {
      if (this.lastVersion != this.setSetting.version()) {
         this.lastVersion = this.setSetting.version();
         this.iconStacks.clear();

         for (String text : this.setSetting.ids()) {
            ItemStack stack = SetSettingPickerWindow.iconOf(this.setSetting.kind(), text);
            if (!stack.isEmpty()) {
               this.iconStacks.add(stack);
               if (this.iconStacks.size() >= 5) {
                  break;
               }
            }
         }
      }
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.refreshIcons();
      float f2 = this.y + 13.0F;
      float f3 = this.hover.step(this.hovered(f, g) && clickGuiScreen.canHover(), h);
      UiKit.LABEL.draw(arg, Localization.t(this.setting.getName()), this.x, UiKit.LABEL.centerTop(f2), Colors.lerp(ThemeManager.textDim, ThemeManager.text, f3));
      float f4 = this.x + this.w - 66.0F;
      float f5 = f2 - 8.5F;
      float f6 = this.hoverDamp.step(clickGuiScreen.canHover() && UiKit.inside(f, g, f4, f5, 66.0F, 17.0F), h);
      UiKit.secondaryButton(
         arg,
         Localization.s("Choose", "Выбрать"),
         Icons.SEARCH,
         f4,
         f5,
         66.0F,
         17.0F,
         f6,
         this.pressDamp.step(0.0F, h)
      );
      float f7 = f4 - 6.0F;
      int i = this.setSetting.size();
      if (i > this.iconStacks.size()) {
         String text2 = "+" + (i - this.iconStacks.size());
         f7 = UiKit.drawChip(arg, text2, f7, f2, ThemeManager.textDim, ThemeManager.stroke, f3) - 4.0F;
      } else if (i == 0) {
         String text3 = Localization.s("none", "пусто");
         UiKit.SMALL.draw(arg, text3, f7 - UiKit.SMALL.width(text3), UiKit.SMALL.centerTop(f2), ThemeManager.textMuted);
      }

      float f9 = this.x + UiKit.LABEL.width(Localization.t(this.setting.getName())) + 6.0F;

      for (int i2 = this.iconStacks.size() - 1; i2 >= 0; i2--) {
         float f8 = f7 - 14.0F;
         if (f8 < f9) {
            break;
         }

         arg.pose().pushMatrix();
         arg.pose().translate(f8, f2 - 6.5F);
         arg.pose().scale(0.8125F, 0.8125F);
         arg.renderItem(this.iconStacks.get(i2), 0, 0);
         arg.pose().popMatrix();
         f7 = f8 - 1.5F;
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i == 0 && this.hovered(f, g)) {
         this.pressDamp.set(1.0F);
         clickGuiScreen.openPicker(this.setSetting);
         return true;
      } else {
         return false;
      }
   }
}
