package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.PlayerSkin;

public final class FriendListWidget extends SettingWidget {
   private static final float hyk = 26.0F;
   private static final float hyl = 3.0F;
   private static final float hym = 16.0F;
   private static final float hyn = 18.0F;
   static final int HERE = -11870592;
   private final Map<String, FriendRowAnimations> rowAnim = new HashMap<>();
   private String pendingRemove;
   private long pendingRemoveUntil;

   public FriendListWidget() {
      super(null);
   }

   @Override
   public float height() {
      int i = FriendList.all().size();
      return i == 0 ? 58.0F : 2.0F + i * 29.0F;
   }

   private float rowY(int i) {
      return this.y + 2.0F + i * 29.0F;
   }

   private float removeX() {
      return this.x + this.w - 6.0F - 18.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = FriendList.all();
      if (list.isEmpty()) {
         this.rowAnim.clear();
         float f11 = this.x + this.w * 0.5F;
         Draw2D.circle(arg, f11, this.y + 17.0F, 12.0F, ThemeManager.hover);
         IconRenderer.draw(arg, Icons.FRIENDS, f11, this.y + 17.0F, 11.0F, ThemeManager.textMuted);
         UiKit.LABEL
            .drawCentered(
               arg,
               Localization.s("No friends yet", "Друзей пока нет"),
               f11,
               UiKit.LABEL.centerTop(this.y + 38.0F),
               ThemeManager.textDim
            );
         UiKit.SMALL
            .drawCentered(
               arg,
               Localization.s(
                  "Middle click a player, or add a name",
                  "СКМ по игроку или добавьте ник"
               ),
               f11,
               UiKit.SMALL.centerTop(this.y + 49.0F),
               ThemeManager.textMuted
            );
      } else {
         if (this.pendingRemove != null && System.currentTimeMillis() > this.pendingRemoveUntil) {
            this.pendingRemove = null;
         }

         Minecraft client = Minecraft.getInstance();
         float f2 = ThemeManager.r(6.0F);

         for (int i = 0; i < list.size(); i++) {
            FriendEntry hhc2 = (FriendEntry)list.get(i);
            String text2 = hhc2.name.toLowerCase(Locale.ROOT);
            FriendRowAnimations hyg2 = this.rowAnim.computeIfAbsent(text2, string -> new FriendRowAnimations());
            float f3 = this.rowY(i);
            float f4 = EasingFunctions.outCubic(hyg2.appear.step(1.0F, h));
            boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f3, this.w, 26.0F);
            float f5 = hyg2.hover.step(flag, h);
            Draw2D.pushAlpha(f4);
            arg.pose().pushMatrix();
            arg.pose().translate((1.0F - f4) * 18.0F, 0.0F);
            Draw2D.round(arg, this.x, f3, this.w, 26.0F, f2, Colors.withAlpha(ThemeManager.hover, (int)(Colors.alpha(ThemeManager.hover) * (0.6F + 1.4F * f5))));
            float f6 = f3 + 13.0F;
            Player player2 = FriendList.inWorld(hhc2.name);
            boolean flag2 = player2 != null || FriendList.listEntry(hhc2.name) != null;
            face(arg, hhc2.name, FriendList.skinOf(hhc2.name), this.x + 5.0F, f6 - 8.0F, flag2);
            float f7 = this.x + 5.0F + 16.0F + 7.0F;
            float f8 = this.removeX() - f7 - 4.0F;
            UiKit.CARD_TITLE.draw(arg, UiKit.CARD_TITLE.ellipsize(hhc2.name, f8), f7, UiKit.CARD_TITLE.centerTop(f6 - 4.0F), ThemeManager.text);
            String text3;
            int i2;
            if (player2 != null && client.player != null) {
               double d = Math.sqrt(client.player.distanceToSqr(player2));
               text3 = player2 == client.player
                  ? Localization.s("You", "Вы")
                  : Localization.s("Here  ·  ", "Рядом  ·  ")
                     + Math.round(d)
                     + Localization.unit("m");
               i2 = -11870592;
            } else if (flag2) {
               text3 = Localization.s("Online", "В сети");
               i2 = Colors.lerp(-11870592, ThemeManager.textDim, 0.4F);
            } else {
               text3 = Localization.s("Not here", "Не здесь");
               i2 = ThemeManager.textMuted;
            }

            Draw2D.circle(arg, f7 + 1.6F, f6 + 5.0F, 1.6F, i2);
            UiKit.SMALL.draw(arg, text3, f7 + 5.5F, UiKit.SMALL.centerTop(f6 + 5.0F), i2);
            boolean flag4 = text2.equals(this.pendingRemove);
            float f9 = this.removeX() + (1.0F - f5) * 6.0F;
            boolean flag3 = clickGuiScreen.canHover() && UiKit.inside(f, g, f9, f6 - 9.0F, 18.0F, 18.0F);
            float f10 = hyg2.button.step(flag3, h);
            UiKit.iconButton(arg, Icons.TRASH, f9, f6 - 9.0F, 18.0F, f10, flag4, flag4 ? 1.0F : f5);
            if (flag3 && f5 > 0.5F) {
               clickGuiScreen.hint(
                  flag4
                     ? Localization.s(
                           "Click again to remove ",
                           "Нажмите ещё раз, чтобы удалить "
                        )
                        + hhc2.name
                     : Localization.s("Remove from friends", "Удалить из друзей")
               );
            }

            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }
      }
   }

   static void face(GuiGraphics arg, String string, PlayerSkin arg2, float f, float g, boolean bl) {
      float f2 = Math.min(8.0F, ThemeManager.r(4.5F));
      PanelEffects.shadow(arg, f, g, 16.0F, 16.0F, f2, 0.5F, ThemeManager.lightness());
      boolean flag = arg2 != null && PlayerHeadRenderer.draw(arg, arg2, f, g, 16.0F, f2, bl ? -1 : -6645086);
      if (!flag) {
         Draw2D.round(arg, f, g, 16.0F, 16.0F, f2, ThemeManager.field);
         UiKit.AVATAR.drawCentered(arg, string.substring(0, 1).toUpperCase(Locale.ROOT), f + 8.0F, UiKit.AVATAR.centerTop(g + 8.0F), ThemeManager.textDim);
      }

      Draw2D.outlineGradientV(arg, f, g, 16.0F, 16.0F, f2, 1.0F, 889192447, 150994943);
      if (bl) {
         float f3 = 5.0F;
         Draw2D.circle(arg, f + 16.0F - 1.0F, g + 16.0F - 1.0F, f3 * 0.5F + 1.0F, ThemeManager.card | 0xFF000000);
         Draw2D.circle(arg, f + 16.0F - 1.0F, g + 16.0F - 1.0F, f3 * 0.5F, -11870592);
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      List list = FriendList.all();

      for (int i2 = 0; i2 < list.size(); i2++) {
         float f2 = this.rowY(i2);
         if (UiKit.inside(f, g, this.x, f2, this.w, 26.0F)) {
            FriendEntry hhc2 = (FriendEntry)list.get(i2);
            String text = hhc2.name.toLowerCase(Locale.ROOT);
            float f3 = f2 + 13.0F;
            if (i == 0 && UiKit.inside(f, g, this.removeX(), f3 - 9.0F, 18.0F, 18.0F)) {
               if (!text.equals(this.pendingRemove)) {
                  this.pendingRemove = text;
                  this.pendingRemoveUntil = System.currentTimeMillis() + 2500L;
               } else {
                  this.pendingRemove = null;
                  String text2 = hhc2.name;
                  FriendList.remove(text2);
                  clickGuiScreen.toast(Localization.s("Removed ", "Удалён ") + text2, Icons.TRASH, false);
               }
            }

            return true;
         }
      }

      return false;
   }
}
