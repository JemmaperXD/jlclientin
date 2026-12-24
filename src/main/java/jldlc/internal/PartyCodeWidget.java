package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import jldlc.net.PartyManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class PartyCodeWidget extends SettingWidget {
   private static final FontFace CODE_FONT = FontRegistry.bold(12.0F);
   private static final float ikg = 26.0F;
   private static final float ikh = 18.0F;
   private final SmoothDamp copyHoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp refreshHoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp fieldHoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp copiedDamp = new SmoothDamp(6.0F);
   private int lastNoticeSeq = PartyManager.noticeSeq();
   private long refreshConfirmUntil;

   public PartyCodeWidget() {
      super(null);
   }

   @Override
   public float height() {
      return 45.0F;
   }

   private float copyButtonX() {
      return this.x + this.w - 6.0F - 36.0F - 3.0F;
   }

   private float refreshButtonX() {
      return this.x + this.w - 6.0F - 18.0F;
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      if (PartyManager.noticeSeq() != this.lastNoticeSeq) {
         this.lastNoticeSeq = PartyManager.noticeSeq();
         if (PartyManager.notice() != null) {
            clickGuiScreen.toast(PartyManager.notice(), PartyManager.noticeError() ? Icons.INFO : Icons.FRIENDS, PartyManager.noticeError());
         }
      }

      float f2 = this.y + 4.0F;
      float f3 = ThemeManager.r(6.0F);
      boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f2, this.copyButtonX() - this.x - 4.0F, 26.0F);
      float f4 = this.fieldHoverDamp.step(flag, h);
      Draw2D.round(arg, this.x, f2, this.w, 26.0F, f3, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, f4));
      PanelEffects.rim(arg, this.x, f2, this.w, 26.0F, f3, ThemeManager.lightness(), 0.6F);
      float f5 = f2 + 13.0F;
      String text2 = PartyManager.prettyCode();
      float f6 = this.copiedDamp.step(0.0F, h);
      UiKit.SMALL
         .draw(arg, Localization.s("YOUR CODE", "ВАШ КОД"), this.x + 9.0F, UiKit.SMALL.centerTop(f5 - 6.0F), ThemeManager.textMuted);
      if (text2 != null) {
         CODE_FONT.drawTracked(
            arg, text2, this.x + 9.0F, CODE_FONT.centerTop(f5 + 4.0F), Colors.lerp(ThemeManager.text, ThemeManager.accent() | 0xFF000000, Math.max(f6, f4 * 0.4F)), 1.2F
         );
      } else {
         CODE_FONT.drawTracked(arg, "———-———", this.x + 9.0F, CODE_FONT.centerTop(f5 + 4.0F), ThemeManager.textMuted, 1.2F);
      }

      if (f6 > 0.02F) {
         Draw2D.pushAlpha(f6);
         UiKit.SMALL
            .draw(
               arg,
               Localization.s("Copied", "Скопировано"),
               this.x + 9.0F + CODE_FONT.width(text2 != null ? text2 : "") + 14.0F,
               UiKit.SMALL.centerTop(f5 + 4.0F),
               ThemeManager.accent() | 0xFF000000
            );
         Draw2D.popAlpha();
      }

      boolean flag2 = text2 != null;
      boolean flag3 = clickGuiScreen.canHover() && UiKit.inside(f, g, this.copyButtonX(), f5 - 9.0F, 18.0F, 18.0F);
      boolean flag4 = clickGuiScreen.canHover() && UiKit.inside(f, g, this.refreshButtonX(), f5 - 9.0F, 18.0F, 18.0F);
      boolean flag5 = System.currentTimeMillis() < this.refreshConfirmUntil;
      UiKit.iconButton(arg, Icons.COPY, this.copyButtonX(), f5 - 9.0F, 18.0F, this.copyHoverDamp.step(flag3, h), false, flag2 ? 1.0F : 0.35F);
      UiKit.iconButton(arg, Icons.REFRESH, this.refreshButtonX(), f5 - 9.0F, 18.0F, this.refreshHoverDamp.step(flag4, h), flag5, flag2 ? 1.0F : 0.35F);
      float f7 = f2 + 26.0F + 8.0F;
      if (clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f7 - 5.0F, this.w, 10.0F) && PartyManager.fingerprint() != null) {
         clickGuiScreen.hint(
            Localization.s(
               "Your key fingerprint. Friends see it next to your name: compare it to rule out tampering",
               "Отпечаток вашего ключа. Друзья видят его у вашего ника: сверьте, чтобы исключить подмену"
            )
         );
      }

      if (flag3 || flag) {
         clickGuiScreen.hint(
            Localization.s(
               "Copy the code and send it to a friend",
               "Скопировать код и отправить другу"
            )
         );
      } else if (flag4) {
         clickGuiScreen.hint(
            flag5
               ? Localization.s(
                  "Click again: the old code stops working",
                  "Ещё раз: старый код перестанет работать"
               )
               : Localization.s(
                  "New code (the old one stops working)",
                  "Новый код (старый перестанет работать)"
               )
         );
      }

      float f8 = f2 + 26.0F + 8.0F;
      int i;
      String text3;
      switch (PartyManager.status()) {
         case ONLINE:
            i = -11870592;
            text3 = (
                  PartyManager.inParty()
                     ? (
                        PartyManager.secured()
                           ? Localization.s(
                                 "Encrypted  ·  party of ", "Зашифровано  ·  в пати "
                              )
                              + PartyManager.members().size()
                           : Localization.s("Waiting for the party key", "Ждём ключ пати")
                     )
                     : Localization.s(
                        "Connected  ·  no party yet",
                        "Подключено  ·  пати пока нет"
                     )
               )
               + Localization.s("  ·  key ", "  ·  ключ ")
               + PartyManager.fingerprint();
            break;
         case CONNECTING:
            i = -340971;
            text3 = Localization.s("Connecting…", "Подключение…");
            break;
         case RETRY:
            i = -429290;
            text3 = Localization.s("No connection, retrying", "Нет связи, повтор")
               + (PartyManager.lastError() != null ? "  ·  " + PartyManager.lastError() : "");
            break;
         case REPLACED:
            i = -429290;
            text3 = Localization.s("Connected from another game", "Подключено из другой игры");
            break;
         case NO_SERVER:
            i = ThemeManager.textMuted;
            text3 = Localization.s(
               "Set the party server below", "Укажите сервер пати ниже"
            );
            break;
         default:
            i = ThemeManager.textMuted;
            text3 = Localization.s("Party is off", "Пати выключено");
      }

      Draw2D.circle(arg, this.x + 3.0F, f8, 1.8F, i);
      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text3, this.w - 12.0F), this.x + 8.0F, UiKit.SMALL.centerTop(f8), ThemeManager.textDim);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return false;
      } else {
         float f2 = this.y + 4.0F + 13.0F;
         String text = PartyManager.prettyCode();
         if (UiKit.inside(f, g, this.refreshButtonX(), f2 - 9.0F, 18.0F, 18.0F)) {
            if (text == null) {
               return true;
            } else {
               if (System.currentTimeMillis() < this.refreshConfirmUntil) {
                  this.refreshConfirmUntil = 0L;
                  PartyManager.newCode();
               } else {
                  this.refreshConfirmUntil = System.currentTimeMillis() + 2500L;
               }

               return true;
            }
         } else if (UiKit.inside(f, g, this.x, this.y + 4.0F, this.refreshButtonX() - this.x - 2.0F, 26.0F)) {
            if (text == null) {
               clickGuiScreen.toast(
                  Localization.s(
                     "No code yet: not connected",
                     "Кода пока нет: нет связи"
                  ),
                  Icons.INFO,
                  true
               );
               return true;
            } else {
               Minecraft.getInstance().keyboardHandler.setClipboard(text);
               this.copiedDamp.set(1.0F);
               clickGuiScreen.toast(Localization.s("Code copied: ", "Код скопирован: ") + text, Icons.COPY, false);
               return true;
            }
         } else {
            return false;
         }
      }
   }
}
