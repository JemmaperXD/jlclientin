package jldlc.internal;

import jldlc.config.ConfigShare;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.io.IOException;
import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ConfigImportWidget extends SettingWidget {
   private static final float ROW_HEIGHT = 24.0F;
   private static final float FIELD_HEIGHT = 17.0F;
   private static final float BUTTON_WIDTH = 78.0F;
   private static final IntPredicate CODE_CHARS = i -> Character.isLetterOrDigit(i) || i == 45 || i == 32;
   final TextFieldWidget field = new TextFieldWidget("Find a config by code", Icons.SEARCH, 20, CODE_CHARS);
   private final SmoothDamp hoverAnim = new SmoothDamp(16.0F);
   private final SmoothDamp pressAnim = new SmoothDamp(9.0F);
   private ClickGuiScreen screen;
   private boolean searching;

   public ConfigImportWidget() {
      super(null);
      this.field.onSubmit = this::submit;
   }

   @Override
   public float height() {
      return 24.0F;
   }

   private float buttonX() {
      return this.x + this.w - 78.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.screen = clickGuiScreen;
      float f2 = this.y + 3.5F;
      this.field.x = this.x;
      this.field.y = f2;
      this.field.w = this.w - 78.0F - 6.0F;
      this.field.h = 17.0F;
      this.field.render(arg, clickGuiScreen, f, g, h);
      boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.buttonX(), f2, 78.0F, 17.0F);
      float f3 = this.hoverAnim.step(flag, h);
      UiKit.secondaryButton(
         arg,
         this.searching
            ? Localization.s("Looking…", "Ищем…")
            : Localization.s("Find", "Найти"),
         Icons.DOWNLOAD,
         this.buttonX(),
         f2,
         78.0F,
         17.0F,
         this.searching ? 1.0F : f3,
         this.pressAnim.step(0.0F, h)
      );
      if (flag || clickGuiScreen.canHover() && this.field.contains(f, g)) {
         clickGuiScreen.hint(
            Localization.s(
               "Paste a friend's code: their config shows up in your list",
               "Вставьте код друга: его конфиг появится в вашем списке"
            )
         );
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      this.screen = clickGuiScreen;
      if (this.field.mouseClicked(clickGuiScreen, f, g, i)) {
         return true;
      } else {
         float f2 = this.y + 3.5F;
         if (i == 0 && UiKit.inside(f, g, this.buttonX(), f2, 78.0F, 17.0F)) {
            this.pressAnim.set(1.0F);
            this.submit();
            return true;
         } else {
            return false;
         }
      }
   }

   private void submit() {
      if (!this.searching) {
         if (ConfigShare.normalize(this.field.text) == null) {
            this.field.error();
            if (this.screen != null) {
               this.screen.toast(ConfigShare.describe(new IOException("format")), Icons.SEARCH, true);
            }
         } else {
            this.searching = true;
            ClickGuiScreen clickGuiScreen = this.screen;
            ConfigShare.fetch(this.field.text)
               .whenCompleteAsync(
                  (imported, throwable) -> {
                     this.searching = false;
                     if (throwable != null) {
                        this.field.error();
                        if (clickGuiScreen != null) {
                           clickGuiScreen.toast(ConfigShare.describe(throwable), Icons.INFO, true);
                        }
                     } else {
                        this.field.setText("");
                        if (clickGuiScreen != null) {
                           clickGuiScreen.focus(null);
                           clickGuiScreen.toast(
                              imported.existed()
                                 ? Localization.s(
                                    "You already have it: “" + imported.name() + "”",
                                    "Уже есть у вас: «" + imported.name() + "»"
                                 )
                                 : Localization.s(
                                    "Added “" + imported.name() + "”",
                                    "Добавлен «" + imported.name() + "»"
                                 ),
                              Icons.DOWNLOAD,
                              false
                           );
                        }
                     }
                  },
                  Minecraft.getInstance()
               );
         }
      }
   }
}
