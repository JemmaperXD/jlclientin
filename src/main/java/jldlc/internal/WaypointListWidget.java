package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class WaypointListWidget extends SettingWidget {
   private static final float ROW_HEIGHT = 30.0F;
   private static final float BUTTON_COUNT = 3.0F;
   private static final float BUTTON_SIZE = 18.0F;
   private final WaypointEditorWidget editor;
   private final Map<WaypointData, WaypointRowAnimations> rowAnims = new IdentityHashMap<>();
   private WaypointData confirmDelete;
   private long confirmUntil;

   public WaypointListWidget(WaypointEditorWidget arg) {
      super(null);
      this.editor = arg;
   }

   @Override
   public float height() {
      int i = WaypointStore.inWorld().size();
      return i == 0 ? 58.0F : 2.0F + i * 33.0F;
   }

   private float rowY(int i) {
      return this.y + 2.0F + i * 33.0F;
   }

   private float buttonX(int i) {
      return this.x + this.w - 6.0F - (3 - i) * 21.0F + 3.0F;
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = WaypointStore.inWorld();
      this.rowAnims.keySet().retainAll(list);
      if (list.isEmpty()) {
         float f13 = this.x + this.w * 0.5F;
         Draw2D.circle(arg, f13, this.y + 17.0F, 12.0F, ThemeManager.hover);
         IconRenderer.draw(arg, Icons.PIN, f13, this.y + 17.0F, 11.0F, ThemeManager.textMuted);
         UiKit.LABEL
            .drawCentered(
               arg,
               Localization.s("No waypoints yet", "Меток пока нет"),
               f13,
               UiKit.LABEL.centerTop(this.y + 38.0F),
               ThemeManager.textDim
            );
         UiKit.SMALL
            .drawCentered(
               arg,
               Localization.s(
                  "Add one with the form on the left",
                  "Добавьте через форму слева"
               ),
               f13,
               UiKit.SMALL.centerTop(this.y + 49.0F),
               ThemeManager.textMuted
            );
      } else {
         if (this.confirmDelete != null && System.currentTimeMillis() > this.confirmUntil) {
            this.confirmDelete = null;
         }

         Minecraft client = Minecraft.getInstance();
         String text2 = WaypointStore.dimensionId();
         float f2 = ThemeManager.r(6.0F);

         for (int i = 0; i < list.size(); i++) {
            WaypointData wkq2 = (WaypointData)list.get(i);
            WaypointRowAnimations ivh2 = this.rowAnims.computeIfAbsent(wkq2, argx -> new WaypointRowAnimations());
            float f3 = this.rowY(i);
            float f4 = EasingFunctions.outCubic(ivh2.appear.step(1.0F, h));
            boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, this.x, f3, this.w, 30.0F);
            float f5 = ivh2.hover.step(flag, h);
            float f6 = ivh2.shown.step(wkq2.visible, h);
            int i2 = WaypointStore.colorOf(wkq2);
            Draw2D.pushAlpha(f4 * (0.5F + 0.5F * f6));
            arg.pose().pushMatrix();
            arg.pose().translate((1.0F - f4) * 18.0F, 0.0F);
            Draw2D.round(arg, this.x, f3, this.w, 30.0F, f2, Colors.withAlpha(ThemeManager.hover, (int)(Colors.alpha(ThemeManager.hover) * (0.6F + 1.4F * f5))));
            float f7 = f3 + 15.0F;
            WaypointHudRenderer.pin(arg, this.x + 12.0F, f7 - 0.8F * f5, 15.0F, i2, 0.5F + 0.5F * f5);
            float f8 = this.x + 24.0F;
            float f9 = this.buttonX(0) - f8 - 6.0F;
            UiKit.CARD_TITLE.draw(arg, UiKit.CARD_TITLE.ellipsize(wkq2.name, f9), f8, UiKit.CARD_TITLE.centerTop(f7 - 4.5F), ThemeManager.text);
            String text3 = (int)Math.floor(wkq2.x)
               + "  "
               + (int)Math.floor(wkq2.y)
               + "  "
               + (int)Math.floor(wkq2.z);
            boolean flag2 = text2 != null && text2.equals(wkq2.dimension);
            if (!flag2) {
               text3 = text3 + "  ·  " + WaypointStore.dimensionName(wkq2.dimension);
            }

            UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text3, f9), f8, UiKit.SMALL.centerTop(f7 + 5.5F), ThemeManager.textMuted);
            WaypointData wkq3 = flag2 ? wkq2 : WaypointStore.here(wkq2);
            if (f5 < 0.99F && wkq3 != null && client.player != null) {
               double d = Math.sqrt(client.player.distanceToSqr(wkq3.cx(), wkq3.cy(), wkq3.cz()));
               Draw2D.pushAlpha(1.0F - f5);
               UiKit.drawChip(
                  arg, WaypointHudRenderer.formatDistance(d), this.x + this.w - 6.0F + f5 * 6.0F, f7, Colors.lerp(i2, ThemeManager.text, 0.5F), Colors.withAlpha(i2, 90), 0.0F
               );
               Draw2D.popAlpha();
            }

            Icons[] vhzs = new Icons[]{wkq2.visible ? Icons.RENDER : Icons.EYE_OFF, Icons.PENCIL, Icons.TRASH};
            String[] texts = new String[]{
               wkq2.visible
                  ? Localization.s("Hide from the world", "Скрыть в мире")
                  : Localization.s("Show in the world", "Показать в мире"),
               Localization.s("Edit in the form", "Изменить в форме"),
               Localization.s(
                  "Delete (click again to confirm)",
                  "Удалить (нажмите ещё раз для подтверждения)"
               )
            };

            for (int i3 = 0; i3 < 3; i3++) {
               float f10 = this.buttonX(i3) + (1.0F - f5) * 6.0F;
               float f11 = f7 - 9.0F;
               boolean flag3 = clickGuiScreen.canHover() && UiKit.inside(f, g, f10, f11, 18.0F, 18.0F);
               float f12 = ivh2.buttons[i3].step(flag3, h);
               boolean flag4 = i3 == 2 && wkq2 == this.confirmDelete;
               UiKit.iconButton(arg, vhzs[i3], f10, f11, 18.0F, f12, flag4, flag4 ? 1.0F : f5);
               if (flag3 && f5 > 0.5F) {
                  clickGuiScreen.hint(
                     flag4
                        ? Localization.s(
                           "Click again to delete “" + wkq2.name + "”",
                           "Нажмите ещё раз, чтобы удалить «" + wkq2.name + "»"
                        )
                        : texts[i3]
                  );
               }
            }

            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      List list = WaypointStore.inWorld();

      for (int i2 = 0; i2 < list.size(); i2++) {
         float f2 = this.rowY(i2);
         if (UiKit.inside(f, g, this.x, f2, this.w, 30.0F)) {
            WaypointData wkq2 = (WaypointData)list.get(i2);
            float f3 = f2 + 15.0F;

            for (int i3 = 0; i3 < 3; i3++) {
               if (i == 0 && UiKit.inside(f, g, this.buttonX(i3), f3 - 9.0F, 18.0F, 18.0F)) {
                  switch (i3) {
                     case 0:
                        wkq2.visible = !wkq2.visible;
                        WaypointStore.changed();
                        break;
                     case 1:
                        this.editor.edit(wkq2);
                        break;
                     default:
                        if (wkq2 != this.confirmDelete) {
                           this.confirmDelete = wkq2;
                           this.confirmUntil = System.currentTimeMillis() + 2500L;
                        } else {
                           this.confirmDelete = null;
                           WaypointStore.remove(wkq2);
                           clickGuiScreen.toast(
                              Localization.s(
                                 "Deleted “" + wkq2.name + "”",
                                 "Удалена «" + wkq2.name + "»"
                              ),
                              Icons.TRASH,
                              false
                           );
                        }
                  }

                  return true;
               }
            }

            if (i == 0) {
               this.editor.edit(wkq2);
            }

            return true;
         }
      }

      return false;
   }
}
