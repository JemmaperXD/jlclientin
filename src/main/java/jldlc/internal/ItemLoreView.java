package jldlc.internal;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;

public final class ItemLoreView {
   private final ItemStack stack;
   private String cachedLore;

   public ItemLoreView(ItemStack arg) {
      this.stack = arg;
   }

   public ItemStack stack() {
      return this.stack;
   }

   public String lore() {
      if (this.cachedLore == null) {
         List list = ItemPriceParser.tooltip(this.stack);
         StringBuilder stringBuilder = new StringBuilder();

         for (int i = 1; i < list.size(); i++) {
            if (stringBuilder.length() > 0) {
               stringBuilder.append('\n');
            }

            stringBuilder.append(ItemTextNormalizer.normalize(((Component)list.get(i)).getString()));
         }

         this.cachedLore = stringBuilder.toString();
      }

      return this.cachedLore;
   }
}
