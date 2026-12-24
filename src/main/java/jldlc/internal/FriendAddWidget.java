package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.function.IntPredicate;
import net.minecraft.client.gui.GuiGraphics;

public final class FriendAddWidget extends SettingWidget {
   private static final float hxw = 17.0F;
   private static final float hxx = 52.0F;
   private static final IntPredicate NAME_CHARS = i -> i > 32 && i != 127 && i != 167;
   final TextFieldWidget name = new TextFieldWidget("Player name", Icons.USER_PLUS, 20, NAME_CHARS);
   private final SmoothDamp hoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp pressDamp = new SmoothDamp(9.0F);
   private ClickGuiScreen screen;

   public FriendAddWidget() {
      super(null);
      this.name.onSubmit = this::submit;
   }

   @Override
   public float height() {
      return 24.0F;
   }

   private float addX() {
      return this.x + this.w - 52.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.screen = clickGuiScreen;
      float f2 = this.y + 4.0F;
      this.name.x = this.x;
      this.name.y = f2;
      this.name.w = this.w - 52.0F - 6.0F;
      this.name.h = 17.0F;
      this.name.render(arg, clickGuiScreen, f, g, h);
      float f3 = this.hoverDamp.step(clickGuiScreen.canHover() && UiKit.inside(f, g, this.addX(), f2, 52.0F, 17.0F), h);
      UiKit.primaryButton(
         arg,
         Localization.s("Add", "Добавить"),
         Icons.PLUS,
         this.addX(),
         f2,
         52.0F,
         17.0F,
         f3,
         this.pressDamp.step(0.0F, h)
      );
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      this.screen = clickGuiScreen;
      if (this.name.mouseClicked(clickGuiScreen, f, g, i)) {
         return true;
      } else if (i == 0 && UiKit.inside(f, g, this.addX(), this.y + 4.0F, 52.0F, 17.0F)) {
         this.pressDamp.set(1.0F);
         this.submit();
         return true;
      } else {
         return false;
      }
   }

   private void submit() {
      String text2 = FriendList.clean(this.name.text);
      if (text2 == null) {
         this.name.error();
         if (this.screen != null) {
            this.screen
               .toast(
                  Localization.s("Type a player name", "Введите ник игрока"),
                  Icons.USER_PLUS,
                  true
               );
         }
      } else if (!FriendList.add(text2)) {
         this.name.error();
         if (this.screen != null) {
            this.screen
               .toast(
                  Localization.s(text2 + " is already a friend", text2 + " уже в друзьях"),
                  Icons.FRIENDS,
                  true
               );
         }
      } else {
         this.name.setText("");
         if (this.screen != null) {
            this.screen.toast(Localization.s("Added ", "Добавлен ") + text2, Icons.FRIENDS, false);
            this.screen.focus(null);
         }
      }
   }
}
