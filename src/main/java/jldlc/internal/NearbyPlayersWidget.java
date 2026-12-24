package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import jldlc.modules.misc.NameProtect;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;

public final class NearbyPlayersWidget extends SettingWidget {
   private static final int ifk = 6;
   private static final float ifl = 24.0F;
   private static final float ifm = 2.0F;
   private static final float ifn = 16.0F;
   private static final float ifo = 18.0F;
   private final Map<Integer, SmoothDamp[]> playerAnims = new HashMap<>();

   public NearbyPlayersWidget() {
      super(null);
   }

   private static List<Player> nearbyPlayers() {
      Minecraft client = Minecraft.getInstance();
      ArrayList<Player> list = new ArrayList<>();
      if (client.level != null && client.player != null) {
         for (Player player : client.level.players()) {
            if (player != client.player && !player.isSpectator()) {
               list.add(player);
            }
         }

         list.sort(Comparator.comparingDouble(arg2 -> arg2.distanceToSqr(client.player)));
         return (List<Player>)(list.size() > 6 ? list.subList(0, 6) : list);
      } else {
         return list;
      }
   }

   @Override
   public float height() {
      int i = nearbyPlayers().size();
      return i == 0 ? 30.0F : 2.0F + i * 26.0F;
   }

   private float rowY(int i) {
      return this.y + 2.0F + i * 26.0F;
   }

   private float friendButtonX() {
      return this.x + this.w - 5.0F - 18.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = nearbyPlayers();
      if (list.isEmpty()) {
         this.playerAnims.clear();
         IconRenderer.draw(arg, Icons.PLAYER, this.x + 8.0F, this.y + 15.0F, 9.0F, ThemeManager.textMuted);
         UiKit.LABEL
            .draw(
               arg,
               Localization.s("Nobody around", "Вокруг никого"),
               this.x + 18.0F,
               UiKit.LABEL.centerTop(this.y + 15.0F),
               ThemeManager.textDim
            );
      } else {
         Minecraft client = Minecraft.getInstance();
         float f2 = ThemeManager.r(6.0F);

         for (int i = 0; i < list.size(); i++) {
            Player player = (Player)list.get(i);
            SmoothDamp[] vcjs = this.playerAnims.computeIfAbsent(player.getId(), integer -> new SmoothDamp[]{new SmoothDamp(14.0F), new SmoothDamp(18.0F)});
            float f3 = this.rowY(i);
            float f4 = f3 + 12.0F;
            boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f3, this.w, 24.0F);
            float f5 = vcjs[0].step(flag, h);
            if (f5 > 0.01F) {
               Draw2D.round(arg, this.x, f3, this.w, 24.0F, f2, Colors.withAlpha(ThemeManager.hover, (int)(Colors.alpha(ThemeManager.hover) * 1.6F * f5)));
            }

            String text2 = FriendList.nameOf(player);
            boolean flag2 = FriendList.isFriend(text2);
            FriendListWidget.face(arg, text2, player instanceof AbstractClientPlayer abstractClientPlayer ? abstractClientPlayer.getSkin() : null, this.x + 4.0F, f4 - 8.0F, false);
            float f9 = this.x + 4.0F + 16.0F + 7.0F;
            String text3 = Math.round(Math.sqrt(player.distanceToSqr(client.player))) + Localization.unit("m");
            float f6 = this.friendButtonX() - f9 - UiKit.SMALL.width(text3) - 10.0F;
            float f7 = UiKit.NAME
               .draw(arg, UiKit.NAME.ellipsize(NameProtect.protect(text2), f6), f9, UiKit.NAME.centerTop(f4), flag2 ? -11870592 : ThemeManager.text);
            UiKit.SMALL.draw(arg, text3, f7 + 5.0F, UiKit.SMALL.centerTop(f4 + 0.4F), ThemeManager.textMuted);
            boolean flag3 = clickGuiScreen.canHover() && UiKit.inside(f, g, this.friendButtonX(), f4 - 9.0F, 18.0F, 18.0F);
            float f8 = vcjs[1].step(flag3, h);
            if (flag2) {
               Draw2D.round(arg, this.friendButtonX(), f4 - 9.0F, 18.0F, 18.0F, ThemeManager.r(4.0F), Colors.withAlpha(-11870592, (int)(40.0F + 30.0F * f8)));
               IconRenderer.draw(arg, f8 > 0.5F ? Icons.CLOSE : Icons.HEART, this.friendButtonX() + 9.0F, f4, 7.5F, -11870592);
            } else {
               UiKit.iconButton(arg, Icons.USER_PLUS, this.friendButtonX(), f4 - 9.0F, 18.0F, f8, false, 0.55F + 0.45F * Math.max(f5, f8));
            }

            if (flag3) {
               clickGuiScreen.hint(
                  flag2
                     ? Localization.s(
                        "Remove " + text2 + " from friends",
                        "Убрать " + text2 + " из друзей"
                     )
                     : Localization.s(
                        "Add " + text2 + " to friends",
                        "Добавить " + text2 + " в друзья"
                     )
               );
            }
         }
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      List list = nearbyPlayers();

      for (int i2 = 0; i2 < list.size(); i2++) {
         float f2 = this.rowY(i2);
         if (UiKit.inside(f, g, this.x, f2, this.w, 24.0F)) {
            if (i == 0) {
               String text = FriendList.nameOf((Player)list.get(i2));
               boolean flag = FriendList.toggle(text);
               clickGuiScreen.toast(
                  flag
                     ? Localization.s("Added ", "Добавлен ") + text
                     : Localization.s("Removed ", "Удалён ") + text,
                  flag ? Icons.FRIENDS : Icons.TRASH,
                  false
               );
            }

            return true;
         }
      }

      return false;
   }
}
