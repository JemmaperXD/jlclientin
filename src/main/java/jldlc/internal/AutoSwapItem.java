package jldlc.internal;

import jldlc.config.settings.EnumSetting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum AutoSwapItem {
   TOTEM("Totem"),
   ENCH_TOTEM("EnchTotem"),
   SPHERE("Sphere");

   final String title;

   private AutoSwapItem(String string2) {
      this.title = string2;
   }

   public boolean matches(ItemStack arg) {
      return switch (this) {
         case TOTEM -> arg.is(Items.TOTEM_OF_UNDYING) && !arg.hasFoil();
         case ENCH_TOTEM -> arg.is(Items.TOTEM_OF_UNDYING) && arg.hasFoil();
         case SPHERE -> arg.is(Items.PLAYER_HEAD);
      };
   }

   public boolean isTotem() {
      return this != SPHERE;
   }

   public static AutoSwapItem of(EnumSetting enumSetting) {
      for (AutoSwapItem kpx2 : values()) {
         if (enumSetting.is(kpx2.title)) {
            return kpx2;
         }
      }

      return TOTEM;
   }

   public static String[] names() {
      AutoSwapItem[] kpxs = values();
      String[] texts = new String[kpxs.length];

      for (int i = 0; i < kpxs.length; i++) {
         texts[i] = kpxs[i].title;
      }

      return texts;
   }
}
