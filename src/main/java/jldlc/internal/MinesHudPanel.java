package jldlc.internal;

import jldlc.modules.player.AutoMine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class MinesHudPanel extends HudListPanel<MinesHudEntry> {
   private static final float jfx = 12.0F;
   private static final int jfy = -4932924;
   private static final int jfz = -4160260;
   private static final int jga = -278748;

   MinesHudPanel() {
      super("mines", "Mines", Icons.CLOCK, true, 2, 1, 6.0F, 0.0F);
   }

   @Override
   List<MinesHudEntry> items(boolean bl) {
      ArrayList list = new ArrayList();
      String text = AutoMine.hudStatus();
      if (text == null) {
         if (bl) {
            long l = System.currentTimeMillis();
            list.add(
               new MinesHudEntry(
                  "status",
                  Localization.s(
                     "Waiting for Mythic · 0:19",
                     "Жду Мифическая · 0:19"
                  ),
                  0,
                  null,
                  0L,
                  false
               )
            );
            list.add(new MinesHudEntry("108", null, 108, MineTier.MYTHIC, l + 19000L, true));
            list.add(new MinesHudEntry("112", null, 112, MineTier.LEGENDARY, l + 95000L, false));
            list.add(new MinesHudEntry("109", null, 109, MineTier.COMMON, l + 141000L, false));
         }

         return list;
      } else {
         list.add(new MinesHudEntry("status", text, 0, null, 0L, false));

         for (MineHudRow ney2 : AutoMine.hudRows()) {
            list.add(new MinesHudEntry(String.valueOf(ney2.id()), null, ney2.id(), ney2.tier(), ney2.refreshAt(), ney2.focus()));
         }

         return list;
      }
   }

   String key(MinesHudEntry arg) {
      return arg.key;
   }

   @Override
   float rowHeight() {
      return 12.0F;
   }

   @Override
   long refreshNanos() {
      return 250000000L;
   }

   float rowWidth(MinesHudEntry arg) {
      return arg.status != null
         ? 8.0F + HudManager.TEXT.width(arg.status)
         : 8.0F
            + HudManager.TEXT.width("000")
            + 8.0F
            + HudManager.TEXT.width(Localization.value(arg.tier.title()))
            + 14.0F
            + HudManager.VALUE.width("00:00");
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void drawRow(GuiGraphics arg, MinesHudEntry arg2, float f, float g, float h, float i, float j, float k) {
      float f2 = g + i * 0.5F;
      if (arg2.status != null) {
         Draw2D.circle(arg, f + 1.8F, f2, 1.7F, ThemeManager.accent());
         HudManager.TEXT.draw(arg, HudManager.TEXT.ellipsize(arg2.status, h - 8.0F), f + 7.0F, HudManager.TEXT.centerTop(f2), ThemeManager.text);
      } else {
         if (arg2.focus) {
            Draw2D.shadow(arg, f - 0.2F, f2 - 2.0F, 4.0F, 4.0F, 2.0F, 3.0F, ThemeManager.accent(90));
            Draw2D.circle(arg, f + 1.8F, f2, 1.7F, ThemeManager.accent());
         }

         String text2 = String.valueOf(arg2.mineId);
         float f3 = f + 7.0F;
         HudManager.TEXT.draw(arg, text2, f3, HudManager.TEXT.centerTop(f2), arg2.focus ? ThemeManager.text : ThemeManager.textDim);
         f3 += HudManager.TEXT.width("000") + 8.0F;

         int i2 = switch (arg2.tier) {
            case LEGENDARY -> -278748;
            case MYTHIC -> -4160260;
            default -> -4932924;
         };
         HudManager.TEXT.draw(arg, Localization.value(arg2.tier.title()), f3, HudManager.TEXT.centerTop(f2), i2);
         long l = arg2.refreshAt - System.currentTimeMillis();
         String text3 = l > 0L ? AutoMine.clock(l) : Localization.s("now", "сейчас");
         int i3 = expiring(arg2.focus ? ThemeManager.text : Colors.lerp(ThemeManager.textDim, ThemeManager.text, 0.4F), (float)l / 1000.0F);
         HudManager.VALUE.draw(arg, text3, f + h - HudManager.VALUE.width(text3), HudManager.VALUE.centerTop(f2), i3);
      }
   }
}
