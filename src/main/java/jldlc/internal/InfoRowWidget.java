package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;

public final class InfoRowWidget extends SettingWidget {
   private static final float ROW_HEIGHT = 18.0F;
   private final String labelKey;
   private final Supplier<String> valueSupplier;

   public InfoRowWidget(String string, Supplier<String> supplier) {
      super(null);
      this.labelKey = string;
      this.valueSupplier = supplier;
   }

   @Override
   public float height() {
      return 18.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float f2 = this.y + 9.0F;
      String text2 = Localization.t(this.labelKey);
      UiKit.LABEL.draw(arg, text2, this.x, UiKit.LABEL.centerTop(f2), ThemeManager.textDim);
      String text3 = UiKit.SMALL.ellipsize(this.valueSupplier.get(), this.w - UiKit.LABEL.width(text2) - 20.0F);
      UiKit.drawChip(arg, text3, this.x + this.w, f2, ThemeManager.text, ThemeManager.stroke, 0.0F);
   }
}
