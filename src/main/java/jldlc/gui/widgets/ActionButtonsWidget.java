package jldlc.gui.widgets;

import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.ActionButtonEntry;
import jldlc.internal.UiKit;
import jldlc.internal.SmoothDamp;
import jldlc.internal.Icons;
import jldlc.internal.Localization;
import net.minecraft.client.gui.GuiGraphics;

public final class ActionButtonsWidget extends SettingWidget {
   private static final float WIDGET_HEIGHT = 24.0F;
   private static final float BUTTON_HEIGHT = 17.0F;
   private static final float BUTTON_GAP = 6.0F;
   private final ActionButtonEntry[] buttons;
   private final SmoothDamp[] hoverDamps;
   private final SmoothDamp[] pressDamps;

   public ActionButtonsWidget(String string, Icons arg, Runnable runnable) {
      this(new ActionButtonEntry(string, arg, runnable));
   }

   public ActionButtonsWidget(ActionButtonEntry... args) {
      this(null, args);
   }

   ActionButtonsWidget(ActionButtonsSetting actionButtonsSetting) {
      this(actionButtonsSetting, actionButtonsSetting.buttons().stream().map(arg -> new ActionButtonEntry(arg.label(), arg.icon(), arg.action())).toArray(ActionButtonEntry[]::new));
   }

   private ActionButtonsWidget(Setting setting, ActionButtonEntry[] args) {
      super(setting);
      this.buttons = args;
      this.hoverDamps = new SmoothDamp[args.length];
      this.pressDamps = new SmoothDamp[args.length];

      for (int i = 0; i < args.length; i++) {
         this.hoverDamps[i] = new SmoothDamp(16.0F);
         this.pressDamps[i] = new SmoothDamp(10.0F);
      }
   }

   @Override
   public float height() {
      return 24.0F;
   }

   private float buttonWidth() {
      return (this.w - 6.0F * (this.buttons.length - 1)) / this.buttons.length;
   }

   private float buttonX(int i) {
      return this.x + i * (this.buttonWidth() + 6.0F);
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float f2 = this.y + 3.5F;
      float f3 = this.buttonWidth();

      for (int i = 0; i < this.buttons.length; i++) {
         ActionButtonEntry hip2 = this.buttons[i];
         float f4 = this.buttonX(i);
         float f5 = this.hoverDamps[i].step(clickGuiScreen.canHover() && UiKit.inside(f, g, f4, f2, f3, 17.0F), h);
         String text = UiKit.VALUE.ellipsize(Localization.t(hip2.label()), f3 - 8.0F - (hip2.icon() != null ? 11.0F : 0.0F));
         UiKit.secondaryButton(arg, text, hip2.icon(), f4, f2, f3, 17.0F, f5, this.pressDamps[i].step(0.0F, h));
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      float f2 = this.y + 3.5F;
      if (i != 0) {
         return false;
      } else {
         for (int i2 = 0; i2 < this.buttons.length; i2++) {
            if (UiKit.inside(f, g, this.buttonX(i2), f2, this.buttonWidth(), 17.0F)) {
               this.buttons[i2].action().run();
               this.pressDamps[i2].set(1.0F);
               return true;
            }
         }

         return false;
      }
   }
}
