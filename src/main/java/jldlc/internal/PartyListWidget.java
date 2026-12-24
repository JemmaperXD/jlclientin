package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import jldlc.modules.misc.NameProtect;
import jldlc.net.PartyManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class PartyListWidget extends SettingWidget {
   private static final float ile = 26.0F;
   private static final float ilf = 3.0F;
   private static final float ilg = 16.0F;
   private static final float ilh = 18.0F;
   private static final float ili = 24.0F;
   private static final float ilj = 58.0F;
   private final Map<String, SmoothDamp[]> rowAnims = new HashMap<>();
   private final SmoothDamp leaveDamp = new SmoothDamp(16.0F);
   private String kickTarget;
   private long kickDeadline;

   public PartyListWidget() {
      super(null);
   }

   private static List<PartyInvite> invites() {
      return PartyManager.invites();
   }

   private static List<PartyMemberInfo> members() {
      return PartyManager.inParty() ? PartyManager.members() : List.of();
   }

   @Override
   public float height() {
      int i = invites().size() + members().size();
      return i == 0 ? 58.0F : 2.0F + i * 29.0F + (PartyManager.inParty() ? 24.0F : 0.0F);
   }

   private float rowY(int i) {
      return this.y + 2.0F + i * 29.0F;
   }

   private SmoothDamp[] animsFor(String string) {
      return this.rowAnims.computeIfAbsent(string, stringx -> new SmoothDamp[]{new SmoothDamp(9.0F), new SmoothDamp(14.0F), new SmoothDamp(18.0F), new SmoothDamp(18.0F)});
   }

   private float rightIconX() {
      return this.x + this.w - 6.0F - 18.0F;
   }

   private float acceptX() {
      return this.rightIconX() - 18.0F - 3.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = invites();
      List list2 = members();
      if (list.isEmpty() && list2.isEmpty()) {
         this.rowAnims.clear();
         float f4 = this.x + this.w * 0.5F;
         Draw2D.circle(arg, f4, this.y + 17.0F, 12.0F, ThemeManager.hover);
         IconRenderer.draw(arg, Icons.FRIENDS, f4, this.y + 17.0F, 11.0F, ThemeManager.textMuted);
         UiKit.LABEL
            .drawCentered(
               arg,
               Localization.s("No party yet", "Пати пока нет"),
               f4,
               UiKit.LABEL.centerTop(this.y + 38.0F),
               ThemeManager.textDim
            );
         UiKit.SMALL
            .drawCentered(
               arg,
               Localization.s(
                  "Invite a friend by their code",
                  "Пригласите друга по его коду"
               ),
               f4,
               UiKit.SMALL.centerTop(this.y + 49.0F),
               ThemeManager.textMuted
            );
      } else {
         if (this.kickTarget != null && System.currentTimeMillis() > this.kickDeadline) {
            this.kickTarget = null;
         }

         int i = 0;

         for (PartyInvite ubg2 : (Iterable<PartyInvite>)(list)) {
            this.renderInvite(arg, clickGuiScreen, ubg2, this.rowY(i++), f, g, h);
         }

         for (PartyMemberInfo ubm2 : (Iterable<PartyMemberInfo>)(list2)) {
            this.renderMember(arg, clickGuiScreen, ubm2, this.rowY(i++), f, g, h);
         }

         if (PartyManager.inParty()) {
            float f5 = this.rowY(i) + 2.0F;
            float f6 = Math.min(this.w, 110.0F);
            float f2 = this.x + (this.w - f6) * 0.5F;
            float f3 = this.leaveDamp.step(clickGuiScreen.canHover() && UiKit.inside(f, g, f2, f5, f6, 17.0F), h);
            UiKit.secondaryButton(
               arg,
               Localization.s("Leave party", "Выйти из пати"),
               Icons.LOGIN,
               f2,
               f5,
               f6,
               17.0F,
               f3,
               0.0F
            );
         }
      }
   }

   private void renderInvite(GuiGraphics arg, ClickGuiScreen clickGuiScreen, PartyInvite arg2, float f, float g, float h, float i) {
      SmoothDamp[] vcjs = this.animsFor("i:" + arg2.party);
      float f2 = EasingFunctions.outCubic(vcjs[0].step(1.0F, i));
      boolean flag = clickGuiScreen.canHover() && UiKit.inside(g, h, this.x, f, this.w, 26.0F);
      float f3 = vcjs[1].step(flag, i);
      Draw2D.pushAlpha(f2);
      float f4 = ThemeManager.r(6.0F);
      int i2 = ThemeManager.accent() | 0xFF000000;
      Draw2D.round(arg, this.x, f, this.w, 26.0F, f4, Colors.withAlpha(i2, Math.round(34.0F + 20.0F * f3)));
      Draw2D.outline(arg, this.x, f, this.w, 26.0F, f4, 1.0F, Colors.withAlpha(i2, 90));
      float f5 = f + 13.0F;
      FriendListWidget.face(arg, arg2.name, FriendList.skinOf(arg2.name), this.x + 5.0F, f5 - 8.0F, false);
      float f6 = this.x + 5.0F + 16.0F + 7.0F;
      float f7 = this.acceptX() - f6 - 4.0F;
      UiKit.CARD_TITLE.draw(arg, UiKit.CARD_TITLE.ellipsize(NameProtect.protect(arg2.name), f7), f6, UiKit.CARD_TITLE.centerTop(f5 - 4.0F), ThemeManager.text);
      long l = Math.max(0L, (arg2.until - System.currentTimeMillis()) / 1000L);
      UiKit.SMALL
         .draw(
            arg,
            UiKit.SMALL
               .ellipsize(
                  Localization.s("Invites you  ·  ", "Зовёт в пати  ·  ")
                     + l
                     + Localization.s("s", "с"),
                  f7
               ),
            f6,
            UiKit.SMALL.centerTop(f5 + 5.0F),
            i2
         );
      boolean flag2 = clickGuiScreen.canHover() && UiKit.inside(g, h, this.acceptX(), f5 - 9.0F, 18.0F, 18.0F);
      boolean flag3 = clickGuiScreen.canHover() && UiKit.inside(g, h, this.rightIconX(), f5 - 9.0F, 18.0F, 18.0F);
      float f8 = vcjs[2].step(flag2, i);
      Draw2D.round(arg, this.acceptX(), f5 - 9.0F, 18.0F, 18.0F, ThemeManager.r(4.0F), Colors.withAlpha(-11870592, Math.round(60.0F + 80.0F * f8)));
      IconRenderer.draw(arg, Icons.CHECK, this.acceptX() + 9.0F, f5, 7.5F, -1);
      UiKit.iconButton(arg, Icons.CLOSE, this.rightIconX(), f5 - 9.0F, 18.0F, vcjs[3].step(flag3, i), false, 1.0F);
      if (flag && !flag2 && !flag3) {
         clickGuiScreen.hint(
            Localization.s("Key fingerprint ", "Отпечаток ключа ")
               + arg2.fingerprint
               + Localization.s(
                  ": ask them to confirm it",
                  ": попросите друга подтвердить"
               )
         );
      }

      if (flag2) {
         clickGuiScreen.hint(Localization.s("Join ", "Вступить в пати ") + arg2.name);
      } else if (flag3) {
         clickGuiScreen.hint(Localization.s("Decline", "Отклонить"));
      }

      Draw2D.popAlpha();
   }

   private void renderMember(GuiGraphics arg, ClickGuiScreen clickGuiScreen, PartyMemberInfo arg2, float f, float g, float h, float i) {
      SmoothDamp[] vcjs = this.animsFor("m:" + arg2.code);
      float f2 = EasingFunctions.outCubic(vcjs[0].step(1.0F, i));
      boolean flag = clickGuiScreen.canHover() && UiKit.inside(g, h, this.x, f, this.w, 26.0F);
      float f3 = vcjs[1].step(flag, i);
      Draw2D.pushAlpha(f2);
      arg.pose().pushMatrix();
      arg.pose().translate((1.0F - f2) * 18.0F, 0.0F);
      float f4 = ThemeManager.r(6.0F);
      Draw2D.round(arg, this.x, f, this.w, 26.0F, f4, Colors.withAlpha(ThemeManager.hover, (int)(Colors.alpha(ThemeManager.hover) * (0.6F + 1.4F * f3))));
      float f5 = f + 13.0F;
      boolean flag2 = arg2.code.equals(PartyManager.code());
      FriendListWidget.face(arg, arg2.name, FriendList.skinOf(arg2.name), this.x + 5.0F, f5 - 8.0F, arg2.online);
      Draw2D.round(arg, this.x + 1.5F, f5 - 6.0F, 2.0F, 12.0F, 1.0F, arg2.color | 0xFF000000);
      float f6 = this.x + 5.0F + 16.0F + 7.0F;
      float f7 = this.rightIconX() - f6 - 4.0F;
      boolean flag3 = arg2.code.equals(PartyManager.leader());
      float f8 = UiKit.CARD_TITLE
         .draw(
            arg,
            UiKit.CARD_TITLE.ellipsize(NameProtect.protect(arg2.name), f7 - (flag3 ? 12.0F : 0.0F)),
            f6,
            UiKit.CARD_TITLE.centerTop(f5 - 4.0F),
            ThemeManager.text
         );
      if (flag3) {
         IconRenderer.draw(arg, Icons.CROWN, f8 + 6.0F, f5 - 4.0F, 7.0F, -340971);
      }

      Player player = FriendList.inWorld(arg2.name);
      Minecraft client = Minecraft.getInstance();
      String text2;
      int i2;
      if (flag2) {
         text2 = Localization.s("You", "Вы");
         i2 = -11870592;
      } else if (arg2.sealed) {
         text2 = Localization.s("No key yet", "Нет ключа");
         i2 = -429290;
      } else if (!arg2.online) {
         text2 = Localization.s("Offline", "Не в сети");
         i2 = ThemeManager.textMuted;
      } else if (player != null && client.player != null) {
         text2 = Localization.s("Here  ·  ", "Рядом  ·  ") + WaypointHudRenderer.formatDistance(Math.sqrt(client.player.distanceToSqr(player)));
         i2 = -11870592;
      } else if (PartyManager.sameWorld(arg2)) {
         text2 = Localization.s("On this server", "На этом сервере");
         i2 = Colors.lerp(-11870592, ThemeManager.textDim, 0.4F);
      } else if (arg2.world == null) {
         text2 = Localization.s("Online  ·  in the menu", "В сети  ·  в меню");
         i2 = ThemeManager.textDim;
      } else {
         text2 = Localization.s("Online  ·  ", "В сети  ·  ") + worldLabel(arg2.world);
         i2 = ThemeManager.textDim;
      }

      Draw2D.circle(arg, f6 + 1.6F, f5 + 5.0F, 1.6F, i2);
      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, f7 - 6.0F), f6 + 5.5F, UiKit.SMALL.centerTop(f5 + 5.0F), i2);
      if (flag && arg2.fingerprint != null) {
         clickGuiScreen.hint(
            (
                  flag2
                     ? Localization.s("Your key ", "Ваш ключ ")
                     : Localization.s("Key fingerprint ", "Отпечаток ключа ")
               )
               + arg2.fingerprint
               + (
                  flag2
                     ? ""
                     : Localization.s(
                        ": compare with " + arg2.name,
                        ": сверьте с " + arg2.name
                     )
               )
         );
      }

      if (PartyManager.isLeader() && !flag2) {
         boolean flag4 = arg2.code.equals(this.kickTarget);
         float f9 = this.rightIconX() + (1.0F - f3) * 6.0F;
         boolean flag5 = clickGuiScreen.canHover() && UiKit.inside(g, h, f9, f5 - 9.0F, 18.0F, 18.0F);
         UiKit.iconButton(arg, Icons.CLOSE, f9, f5 - 9.0F, 18.0F, vcjs[2].step(flag5, i), flag4, flag4 ? 1.0F : f3);
         if (flag5 && f3 > 0.5F) {
            clickGuiScreen.hint(
               flag4
                  ? Localization.s("Click again to remove ", "Ещё раз, чтобы исключить ")
                     + arg2.name
                  : Localization.s("Remove from the party", "Исключить из пати")
            );
         }
      }

      arg.pose().popMatrix();
      Draw2D.popAlpha();
   }

   private static String worldLabel(String string) {
      if (string.startsWith("mp:")) {
         return string.substring(3);
      } else {
         return string.startsWith("sp:") ? Localization.s("singleplayer", "одиночная игра") : string;
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return this.hovered(f, g);
      } else {
         List list = invites();
         List list2 = members();
         int i2 = 0;

         for (PartyInvite ubg2 : (Iterable<PartyInvite>)(List.copyOf(list))) {
            float f2 = this.rowY(i2++) + 13.0F;
            if (UiKit.inside(f, g, this.acceptX(), f2 - 9.0F, 18.0F, 18.0F)) {
               if (!PartyManager.online()) {
                  clickGuiScreen.toast(
                     Localization.s(
                        "Not connected to the party server",
                        "Нет связи с сервером пати"
                     ),
                     Icons.INFO,
                     true
                  );
                  return true;
               }

               PartyManager.accept(ubg2);
               return true;
            }

            if (UiKit.inside(f, g, this.rightIconX(), f2 - 9.0F, 18.0F, 18.0F)) {
               PartyManager.decline(ubg2);
               return true;
            }
         }

         for (PartyMemberInfo ubm2 : (Iterable<PartyMemberInfo>)(List.copyOf(list2))) {
            float f5 = this.rowY(i2++) + 13.0F;
            if (PartyManager.isLeader() && !ubm2.code.equals(PartyManager.code()) && UiKit.inside(f, g, this.rightIconX(), f5 - 9.0F, 18.0F, 18.0F)) {
               if (ubm2.code.equals(this.kickTarget)) {
                  this.kickTarget = null;
                  PartyManager.kick(ubm2);
               } else {
                  this.kickTarget = ubm2.code;
                  this.kickDeadline = System.currentTimeMillis() + 2500L;
               }

               return true;
            }
         }

         if (PartyManager.inParty()) {
            float f3 = this.rowY(i2) + 2.0F;
            float f4 = Math.min(this.w, 110.0F);
            float f6 = this.x + (this.w - f4) * 0.5F;
            if (UiKit.inside(f, g, f6, f3, f4, 17.0F)) {
               PartyManager.leave();
               return true;
            }
         }

         return this.hovered(f, g);
      }
   }
}
