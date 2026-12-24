package jldlc.internal;

import jldlc.config.ConfigManager;
import jldlc.config.ConfigShare;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ConfigListWidget extends SettingWidget {
   private static final float ROW_HEIGHT = 30.0F;
   private static final float hvs = 3.0F;
   private static final float BUTTON_SIZE = 18.0F;
   private static final Icons[] ACTION_ICONS = new Icons[]{Icons.DOWNLOAD, Icons.SAVE, Icons.PENCIL, Icons.SHARE, Icons.TRASH};
   private static final int SHARE_INDEX = 3;
   private static final int DELETE_INDEX = 4;
   private static final SimpleDateFormat ENGLISH_DATE_FORMAT = new SimpleDateFormat("d MMM, HH:mm", Locale.ROOT);
   private static final SimpleDateFormat RUSSIAN_DATE_FORMAT = new SimpleDateFormat(
      "d MMM, HH:mm", Locale.forLanguageTag("ru")
   );
   private final ConfigSaveWidget saveWidget;
   private List<ConfigManager.Info> configs = new ArrayList<>();
   private Map<String, String> shareCodes = new HashMap<>();
   private String sharingName;
   private int listedVersion = -1;
   private long listedAtMs;
   private final Map<String, ConfigRowAnimations> rowStates = new HashMap<>();
   private String pendingDelete;
   private long deleteDeadlineMs;

   private static String buttonHint(int i, String string) {
      return switch (i) {
         case 0 -> Localization.s("Load this config", "Загрузить этот конфиг");
         case 1 -> Localization.s(
            "Overwrite with the current settings",
            "Перезаписать текущими настройками"
         );
         case 2 -> Localization.s(
            "Rename to the name in the field above",
            "Переименовать в имя из поля выше"
         );
         case 3 -> string != null
            ? Localization.s(
               "Code " + string + ": copy it and send it to a friend",
               "Код " + string + ": скопировать и отправить другу"
            )
            : Localization.s(
               "Share: get a code for a friend", "Поделиться: получить код для друга"
            );
         default -> Localization.s(
            "Delete (click again to confirm)",
            "Удалить (нажмите ещё раз для подтверждения)"
         );
      };
   }

   public ConfigListWidget(ConfigSaveWidget arg) {
      super(null);
      this.saveWidget = arg;
   }

   private List<ConfigManager.Info> refreshConfigs() {
      long l = System.currentTimeMillis();
      if (this.listedVersion != ConfigManager.version() || l - this.listedAtMs > 1500L) {
         this.listedVersion = ConfigManager.version();
         this.listedAtMs = l;
         this.configs = ConfigManager.list();
         this.shareCodes = ConfigShare.codes();
      }

      return this.configs;
   }

   @Override
   public float height() {
      int i = this.refreshConfigs().size();
      return i == 0 ? 58.0F : 2.0F + i * 33.0F;
   }

   private float rowY(int i) {
      return this.y + 2.0F + i * 33.0F;
   }

   private float buttonX(int i) {
      return this.x + this.w - 8.0F - (ACTION_ICONS.length - i) * 22.0F + 4.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = this.refreshConfigs();
      if (list.isEmpty()) {
         this.renderEmptyState(arg);
      } else {
         if (this.pendingDelete != null && System.currentTimeMillis() > this.deleteDeadlineMs) {
            this.pendingDelete = null;
         }

         String text2 = ConfigManager.active();
         float f2 = ThemeManager.r(6.0F);

         for (int i = 0; i < list.size(); i++) {
            ConfigManager.Info info = (ConfigManager.Info)list.get(i);
            ConfigRowAnimations hvn2 = this.rowStates.computeIfAbsent(info.name(), string -> new ConfigRowAnimations());
            float f3 = this.rowY(i);
            float f4 = EasingFunctions.outCubic(hvn2.appear.step(1.0F, h));
            boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f3, this.w, 30.0F);
            float f5 = hvn2.hover.step(flag, h);
            boolean flag2 = info.name().equals(text2);
            Draw2D.pushAlpha(f4);
            arg.pose().pushMatrix();
            arg.pose().translate((1.0F - f4) * 18.0F, 0.0F);
            int i2 = flag2 ? ThemeManager.accent(26) : Colors.withAlpha(ThemeManager.hover, (int)(Colors.alpha(ThemeManager.hover) * (0.6F + 1.4F * f5)));
            Draw2D.round(arg, this.x, f3, this.w, 30.0F, f2, i2);
            if (flag2 || f5 > 0.01F) {
               Draw2D.outline(
                  arg, this.x, f3, this.w, 30.0F, f2, 1.0F, flag2 ? ThemeManager.accent(110) : Colors.withAlpha(ThemeManager.stroke, (int)(Colors.alpha(ThemeManager.stroke) * f5))
               );
            }

            float f6 = this.x + 15.0F;
            float f7 = f3 + 15.0F;
            if (flag2) {
               Draw2D.shadow(arg, f6 - 9.0F, f7 - 9.0F, 18.0F, 18.0F, 9.0F, 5.0F, ThemeManager.accent(80));
               Draw2D.gradient(arg, f6 - 9.0F, f7 - 9.0F, 18.0F, 18.0F, 9.0F, ThemeManager.accent(), ThemeManager.accent2(), ThemeManager.accent2(), ThemeManager.accent());
            } else {
               Draw2D.circle(arg, f6, f7, 9.0F, ThemeManager.field);
            }

            IconRenderer.draw(arg, Icons.LAYERS, f6, f7, 8.0F, flag2 ? ThemeManager.onAccent() : Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, f5));
            float f8 = this.x + 31.0F;
            float f9 = this.buttonX(0) - f8 - 8.0F;
            String text3 = UiKit.CARD_TITLE.ellipsize(info.name(), f9 - (flag2 ? 36.0F : 0.0F));
            float f10 = UiKit.CARD_TITLE.draw(arg, text3, f8, UiKit.CARD_TITLE.centerTop(f7 - 4.5F), ThemeManager.text);
            if (flag2) {
               Draw2D.round(arg, f10 + 5.0F, f7 - 9.0F, 30.0F, 9.0F, 4.5F, ThemeManager.accent(45));
               UiKit.SMALL
                  .drawCentered(
                     arg, Localization.s("Active", "Активен"), f10 + 20.0F, UiKit.SMALL.centerTop(f7 - 4.5F), ThemeManager.accent()
                  );
            }

            String text4 = this.shareCodes.get(info.name());
            String text5 = (Localization.ru() ? RUSSIAN_DATE_FORMAT : ENGLISH_DATE_FORMAT).format(new Date(info.modified()))
               + "  ·  "
               + info.enabled()
               + Localization.s(" of ", " из ")
               + info.modules()
               + Localization.s(" on", " вкл")
               + (text4 != null ? Localization.s("  ·  code ", "  ·  код ") + text4 : "");
            UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text5, f9), f8, UiKit.SMALL.centerTop(f7 + 5.5F), ThemeManager.textMuted);
            float f11 = 0.45F + 0.55F * f5;

            for (int i3 = 0; i3 < ACTION_ICONS.length; i3++) {
               float f12 = this.buttonX(i3);
               float f13 = f7 - 9.0F;
               boolean flag3 = clickGuiScreen.canHover() && UiKit.inside(f, g, f12, f13, 18.0F, 18.0F);
               float f14 = hvn2.buttons[i3].step(flag3, h);
               boolean flag4 = i3 == 4 && info.name().equals(this.pendingDelete);
               boolean flag5 = i3 == 3 && info.name().equals(this.sharingName);
               UiKit.iconButton(arg, ACTION_ICONS[i3], f12, f13, 18.0F, flag5 ? 1.0F : f14, flag4, !flag4 && !flag5 ? f11 : 1.0F);
               if (flag3) {
                  clickGuiScreen.hint(
                     flag4
                        ? Localization.s(
                           "Click again to delete “" + info.name() + "”",
                           "Нажмите ещё раз, чтобы удалить «" + info.name() + "»"
                        )
                        : buttonHint(i3, text4)
                  );
               }
            }

            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }
      }
   }

   private void renderEmptyState(GuiGraphics arg) {
      float f = this.x + this.w * 0.5F;
      Draw2D.circle(arg, f, this.y + 17.0F, 12.0F, ThemeManager.hover);
      IconRenderer.draw(arg, Icons.LAYERS, f, this.y + 17.0F, 11.0F, ThemeManager.textMuted);
      UiKit.LABEL
         .drawCentered(
            arg,
            Localization.s("No configs yet", "Конфигов пока нет"),
            f,
            UiKit.LABEL.centerTop(this.y + 38.0F),
            ThemeManager.textDim
         );
      UiKit.SMALL
         .drawCentered(
            arg,
            Localization.s(
               "Type a name above and press Save",
               "Введите имя выше и нажмите «Сохранить»"
            ),
            f,
            UiKit.SMALL.centerTop(this.y + 49.0F),
            ThemeManager.textMuted
         );
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      List list = this.refreshConfigs();

      for (int i2 = 0; i2 < list.size(); i2++) {
         float f2 = this.rowY(i2);
         if (UiKit.inside(f, g, this.x, f2, this.w, 30.0F)) {
            String text = ((ConfigManager.Info)list.get(i2)).name();
            float f3 = f2 + 15.0F;

            for (int i3 = 0; i3 < ACTION_ICONS.length; i3++) {
               if (i == 0 && UiKit.inside(f, g, this.buttonX(i3), f3 - 9.0F, 18.0F, 18.0F)) {
                  this.handleAction(clickGuiScreen, i3, text);
                  return true;
               }
            }

            this.saveWidget.name.setText(text);
            return true;
         }
      }

      return false;
   }

   private void handleAction(ClickGuiScreen clickGuiScreen, int i, String string) {
      try {
         switch (i) {
            case 0:
               ConfigManager.load(string);
               clickGuiScreen.toast(
                  Localization.s("Loaded “" + string + "”", "Загружен «" + string + "»"),
                  Icons.DOWNLOAD,
                  false
               );
               break;
            case 1:
               ConfigManager.save(string);
               clickGuiScreen.toast(
                  Localization.s(
                     "Saved “" + string + "”", "Сохранено «" + string + "»"
                  ),
                  Icons.SAVE,
                  false
               );
               break;
            case 2:
               String text2 = ConfigManager.sanitize(this.saveWidget.name.text);
               if (text2 != null && !text2.equals(string)) {
                  ConfigManager.rename(string, text2);
                  this.rowStates.put(text2, this.rowStates.remove(string));
                  clickGuiScreen.toast(
                     Localization.s(
                        "Renamed to “" + text2 + "”",
                        "Переименован в «" + text2 + "»"
                     ),
                     Icons.PENCIL,
                     false
                  );
                  break;
               }

               this.saveWidget.name.error();
               clickGuiScreen.focus(this.saveWidget.name);
               clickGuiScreen.toast(
                  Localization.s(
                     "Type the new name in the field above, then press the pencil",
                     "Введите новое имя в поле выше и нажмите карандаш"
                  ),
                  Icons.PENCIL,
                  true
               );
               return;
            case 3:
               this.shareConfig(clickGuiScreen, string);
               break;
            case 4:
               if (!string.equals(this.pendingDelete)) {
                  this.pendingDelete = string;
                  this.deleteDeadlineMs = System.currentTimeMillis() + 2500L;
                  return;
               }

               this.pendingDelete = null;
               ConfigManager.delete(string);
               this.rowStates.remove(string);
               clickGuiScreen.toast(
                  Localization.s("Deleted “" + string + "”", "Удалён «" + string + "»"),
                  Icons.TRASH,
                  false
               );
         }
      } catch (RuntimeException | IOException iOException) {
         clickGuiScreen.toast(
            Localization.s("Failed: ", "Ошибка: ") + iOException.getMessage(), Icons.INFO, true
         );
      }

      this.listedVersion = -1;
   }

   private void shareConfig(ClickGuiScreen clickGuiScreen, String string) {
      if (this.sharingName == null) {
         this.sharingName = string;
         ConfigShare.share(string)
            .whenCompleteAsync(
               (stringx, throwable) -> {
                  this.sharingName = null;
                  this.listedVersion = -1;
                  if (throwable != null) {
                     clickGuiScreen.toast(ConfigShare.describe(throwable), Icons.INFO, true);
                  } else {
                     Minecraft.getInstance().keyboardHandler.setClipboard(stringx);
                     clickGuiScreen.toast(
                        Localization.s(
                           "Code copied: " + stringx,
                           "Код скопирован: " + stringx
                        ),
                        Icons.SHARE,
                        false
                     );
                  }
               },
               Minecraft.getInstance()
            );
      }
   }
}
