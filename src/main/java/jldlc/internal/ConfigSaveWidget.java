package jldlc.internal;

import jldlc.config.ConfigManager;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.io.IOException;
import net.minecraft.client.gui.GuiGraphics;

public final class ConfigSaveWidget extends SettingWidget {
   private static final float hus = 26.0F;
   private static final float hut = 78.0F;
   final TextFieldWidget name = new TextFieldWidget("Config name", Icons.LAYERS, 32, TextFieldWidget.ANY);
   private final SmoothDamp saveHover = new SmoothDamp(16.0F);
   private final SmoothDamp pressFlash = new SmoothDamp(9.0F);
   private ClickGuiScreen screen;

   public ConfigSaveWidget() {
      super(null);
      this.name.onSubmit = this::save;
   }

   @Override
   public float height() {
      return 26.0F;
   }

   private float innerHeight() {
      return 17.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      this.screen = clickGuiScreen;
      float f2 = this.y + (26.0F - this.innerHeight()) * 0.5F;
      this.name.x = this.x;
      this.name.y = f2;
      this.name.w = this.w - 78.0F - 6.0F;
      this.name.h = this.innerHeight();
      this.name.render(arg, clickGuiScreen, f, g, h);
      float f3 = this.x + this.w - 78.0F;
      float f4 = this.saveHover.step(clickGuiScreen.canHover() && UiKit.inside(f, g, f3, f2, 78.0F, this.innerHeight()), h);
      float f5 = this.pressFlash.step(0.0F, h);
      String text2 = ConfigManager.sanitize(this.name.text);
      boolean flag = text2 != null && ConfigManager.exists(text2);
      UiKit.primaryButton(
         arg,
         flag
            ? Localization.s("Overwrite", "Перезаписать")
            : Localization.s("Save", "Сохранить"),
         Icons.SAVE,
         f3,
         f2,
         78.0F,
         this.innerHeight(),
         f4,
         f5
      );
      if (f4 > 0.5F) {
         clickGuiScreen.hint(
            flag
               ? Localization.s(
                  "Replace “" + text2 + "” with the current settings",
                  "Заменить «" + text2 + "» текущими настройками"
               )
               : Localization.s(
                  "Save modules, settings and binds",
                  "Сохранить модули, настройки и бинды"
               )
         );
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      this.screen = clickGuiScreen;
      if (this.name.mouseClicked(clickGuiScreen, f, g, i)) {
         return true;
      } else {
         float f2 = this.y + (26.0F - this.innerHeight()) * 0.5F;
         if (i == 0 && UiKit.inside(f, g, this.x + this.w - 78.0F, f2, 78.0F, this.innerHeight())) {
            this.pressFlash.set(1.0F);
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   void save() {
      String text2 = ConfigManager.sanitize(this.name.text);
      if (text2 == null) {
         this.name.error();
         if (this.screen != null) {
            this.screen
               .toast(
                  Localization.s(
                     "Type a name for the config first",
                     "Сначала введите имя конфига"
                  ),
                  Icons.INFO,
                  true
               );
         }
      } else {
         try {
            ConfigManager.save(text2);
            this.name.setText(text2);
            if (this.screen != null) {
               this.screen.focus(null);
               this.screen
                  .toast(
                     Localization.s(
                        "Saved “" + text2 + "”",
                        "Сохранено «" + text2 + "»"
                     ),
                     Icons.SAVE,
                     false
                  );
            }
         } catch (IOException iOException) {
            if (this.screen != null) {
               this.screen
                  .toast(
                     Localization.s("Can't save: ", "Не удалось сохранить: ")
                        + iOException.getMessage(),
                     Icons.INFO,
                     true
                  );
            }
         }
      }
   }
}
