package jldlc.gui.widgets;

import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.StringSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.KeybindTarget;
import jldlc.internal.UiKit;
import jldlc.internal.SmoothDamp;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;

public abstract class SettingWidget {
   public final Setting setting;
   final SmoothDamp hover = new SmoothDamp(16.0F);
   private final SmoothDamp visibleAnim = new SmoothDamp(14.0F, 1.0F);
   private final SmoothDamp activeAnim = new SmoothDamp(12.0F, 1.0F);
   private BooleanSupplier visibleCondition = () -> true;
   private BooleanSupplier activeCondition = () -> true;
   public float x;
   public float y;
   public float w;

   public SettingWidget(Setting setting) {
      this.setting = setting;
   }

   public static SettingWidget of(Setting setting) {
      Object obj;
      if (setting instanceof BoolSetting boolSetting) {
         obj = new BoolSettingWidget(boolSetting);
      } else if (setting instanceof NumberSetting numberSetting) {
         obj = new NumberSettingWidget(numberSetting);
      } else if (setting instanceof ThemeSetting themeSetting) {
         obj = new ThemeSettingWidget(themeSetting);
      } else if (setting instanceof EnumSetting enumSetting) {
         obj = new EnumSettingWidget(enumSetting);
      } else if (setting instanceof KeybindSetting keybindSetting) {
         obj = new KeybindSettingWidget(keybindSetting, keybindSetting.getName(), new KeybindTarget(keybindSetting.getName(), keybindSetting::get, keybindSetting::set, true));
      } else if (setting instanceof StringSetting stringSetting) {
         obj = new StringSettingWidget(stringSetting);
      } else if (setting instanceof ActionButtonsSetting actionButtonsSetting) {
         obj = new ActionButtonsWidget(actionButtonsSetting);
      } else {
         if (!(setting instanceof SetSetting setSetting)) {
            return null;
         }

         obj = new SetSettingWidget(setSetting);
      }

      if (setting.activeCondition() != null) {
         ((SettingWidget)obj).activeWhen(setting.activeCondition());
      }

      if (setting.visibleCondition() != null) {
         ((SettingWidget)obj).visibleWhen(setting.visibleCondition());
      }

      return (SettingWidget)obj;
   }

   public SettingWidget visibleWhen(BooleanSupplier booleanSupplier) {
      this.visibleCondition = booleanSupplier;
      this.visibleAnim.set(booleanSupplier.getAsBoolean() ? 1.0F : 0.0F);
      return this;
   }

   public SettingWidget activeWhen(BooleanSupplier booleanSupplier) {
      this.activeCondition = booleanSupplier;
      this.activeAnim.set(booleanSupplier.getAsBoolean() ? 1.0F : 0.0F);
      return this;
   }

   public abstract float height();

   public final float currentHeight() {
      return this.height() * this.visibleAnim.get();
   }

   public final float targetHeight() {
      return this.visibleCondition.getAsBoolean() ? this.height() : 0.0F;
   }

   public final void animate(float f) {
      this.visibleAnim.step(this.visibleCondition.getAsBoolean(), f);
      this.activeAnim.step(this.activeCondition.getAsBoolean(), f);
   }

   public final float opacity() {
      return Math.min(1.0F, this.visibleAnim.get() * 1.3F) * (0.38F + 0.62F * this.activeAnim.get());
   }

   public final boolean interactive() {
      return this.visibleAnim.get() > 0.6F && this.visibleCondition.getAsBoolean();
   }

   public abstract void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h);

   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      return false;
   }

   public void mouseDragged(float f, float g) {
   }

   public boolean hovered(float f, float g) {
      return UiKit.inside(f, g, this.x, this.y, this.w, this.height());
   }
}
