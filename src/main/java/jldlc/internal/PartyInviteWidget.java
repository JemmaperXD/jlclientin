package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import jldlc.net.PartyManager;
import java.util.function.IntPredicate;
import net.minecraft.client.gui.GuiGraphics;

public final class PartyInviteWidget extends SettingWidget {
   private static final float ikt = 17.0F;
   private static final float iku = 64.0F;
   private static final IntPredicate ALLOWED_CHARS = i -> Character.isLetterOrDigit(i) || i == 45 || i == 32;
   final TextFieldWidget field = new TextFieldWidget("Friend's code", Icons.USER_PLUS, 9, ALLOWED_CHARS);
   private final SmoothDamp buttonHover = new SmoothDamp(16.0F);
   private final SmoothDamp clickFlash = new SmoothDamp(9.0F);
   private ClickGuiScreen screen;

   public PartyInviteWidget() {
      super(null);
      this.field.onSubmit = this::submit;
   }

   @Override
   public float height() {
      return 24.0F;
   }

   private float buttonX() {
      return this.x + this.w - 64.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.screen = clickGuiScreen;
      float f2 = this.y + 4.0F;
      this.field.x = this.x;
      this.field.y = f2;
      this.field.w = this.w - 64.0F - 6.0F;
      this.field.h = 17.0F;
      this.field.render(arg, clickGuiScreen, f, g, h);
      float f3 = this.buttonHover.step(clickGuiScreen.canHover() && UiKit.inside(f, g, this.buttonX(), f2, 64.0F, 17.0F), h);
      UiKit.primaryButton(
         arg,
         Localization.s("Invite", "Пригласить"),
         Icons.PLUS,
         this.buttonX(),
         f2,
         64.0F,
         17.0F,
         f3,
         this.clickFlash.step(0.0F, h)
      );
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      this.screen = clickGuiScreen;
      if (this.field.mouseClicked(clickGuiScreen, f, g, i)) {
         return true;
      } else if (i == 0 && UiKit.inside(f, g, this.buttonX(), this.y + 4.0F, 64.0F, 17.0F)) {
         this.clickFlash.set(1.0F);
         this.submit();
         return true;
      } else {
         return false;
      }
   }

   private void submit() {
      if (PartyManager.normalize(this.field.text) == null) {
         this.field.error();
         if (this.screen != null) {
            this.screen
               .toast(
                  Localization.s("Codes look like ABC-234", "Код выглядит как ABC-234"),
                  Icons.USER_PLUS,
                  true
               );
         }
      } else {
         PartyManager.invite(this.field.text);
         this.field.setText("");
         if (this.screen != null) {
            this.screen.focus(null);
         }
      }
   }
}
