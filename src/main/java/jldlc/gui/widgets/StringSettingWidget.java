package jldlc.gui.widgets;

import jldlc.config.settings.StringSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.TextFieldWidget;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.Localization;
import net.minecraft.client.gui.GuiGraphics;

public final class StringSettingWidget extends SettingWidget {
   private static final float BASE_HEIGHT = 22.0F;
   private static final float inw = 8.0F;
   private static final float FIELD_HEIGHT = 16.0F;
   private final StringSetting stringSetting;
   private final TextFieldWidget textField;
   private String cachedExampleLabel = "";
   private String cachedExampleClipped = "";
   private float cachedExampleWidth;

   StringSettingWidget(StringSetting stringSetting) {
      super(stringSetting);
      this.stringSetting = stringSetting;
      this.textField = new TextFieldWidget("", null, stringSetting.maxLength(), TextFieldWidget.ANY);
      this.textField.setText(stringSetting.get());
      this.textField.onChange = stringSetting::set;
   }

   @Override
   public float height() {
      return this.resolveExample() == null ? 22.0F : 30.0F;
   }

   private String resolveExample() {
      String text = this.stringSetting.example();
      if (text != null) {
         return text.isBlank() ? null : text;
      } else {
         String text2 = Localization.s("  or  ", "  или  ");
         String text4 = this.stringSetting.getName();

         String text3 = switch (text4) {
            case "Command" -> "/tpaccept";
            case "Save End" -> "an507";
            case "Loot End" -> "an508" + text2 + "an508, an509";
            case "Save anarchy" -> "an238";
            case "Loot anarchy" -> "an239"
               + text2
               + "an239, an240";
            case "Home name" -> "warden" + text2 + "/home warden";
            case "Warp name" -> this.stringSetting.defaultValue() + text2 + "/warp " + this.stringSetting.defaultValue();
            case "Анка склада" -> "511" + text2 + "an511";
            case "Анка лута" -> "512" + text2 + "an512";
            case "Команда хаба" -> "hub";
            default -> null;
         };
         if (text3 != null) {
            return text3;
         } else {
            text4 = this.stringSetting.defaultValue();
            return text4 != null && !text4.isBlank() ? text4 : null;
         }
      }
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      if (clickGuiScreen.focusedField() != this.textField && !this.textField.text.equals(this.stringSetting.get())) {
         this.textField.setText(this.stringSetting.get());
      }

      float f2 = this.hover.step(this.hovered(f, g) && clickGuiScreen.canHover(), h);
      float f3 = this.y + 11.0F;
      String text2 = Localization.t(this.setting.getName());
      UiKit.LABEL.draw(arg, text2, this.x, UiKit.LABEL.centerTop(f3), Colors.lerp(ThemeManager.textDim, ThemeManager.text, f2));
      float f4 = Math.min(this.w * 0.58F, Math.max(90.0F, this.w - UiKit.LABEL.width(text2) - 12.0F));
      this.textField.x = this.x + this.w - f4;
      this.textField.y = f3 - 8.0F;
      this.textField.w = f4;
      this.textField.h = 16.0F;
      this.textField.render(arg, clickGuiScreen, f, g, h);
      String text3 = this.resolveExample();
      if (text3 != null) {
         String text4 = Localization.s("Example: ", "Пример: ") + text3;
         if (!text4.equals(this.cachedExampleLabel) || f4 != this.cachedExampleWidth) {
            this.cachedExampleLabel = text4;
            this.cachedExampleWidth = f4;
            this.cachedExampleClipped = UiKit.SMALL.ellipsize(text4, f4 - 6.0F);
         }

         UiKit.SMALL.draw(arg, this.cachedExampleClipped, this.textField.x + 6.0F, UiKit.SMALL.centerTop(this.y + 22.0F + 4.0F - 1.5F), ThemeManager.textMuted);
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      return this.textField.mouseClicked(clickGuiScreen, f, g, i);
   }
}
