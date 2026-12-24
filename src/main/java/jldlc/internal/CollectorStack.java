package jldlc.internal;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;

public final class CollectorStack {
   final ItemStack stack;
   private String normalizedName;
   private String normalizedLore;

   CollectorStack(ItemStack arg) {
      this.stack = arg;
   }

   boolean is(Item... args) {
      for (Item item : args) {
         if (this.stack.is(item)) {
            return true;
         }
      }

      return false;
   }

   String name() {
      if (this.normalizedName == null) {
         this.normalizedName = LootItemCatalog.norm(this.stack.getHoverName().getString());
      }

      return this.normalizedName;
   }

   String lore() {
      if (this.normalizedLore == null) {
         StringBuilder stringBuilder = new StringBuilder();
         ItemLore loreComponent = (ItemLore)this.stack.get(DataComponents.LORE);
         if (loreComponent != null) {
            for (Component message : loreComponent.lines()) {
               stringBuilder.append(message.getString()).append('\n');
            }
         }

         this.normalizedLore = LootItemCatalog.norm(stringBuilder.toString());
      }

      return this.normalizedLore;
   }

   boolean named(String... strings) {
      String text = this.name();

      for (String text2 : strings) {
         if (!text.contains(text2)) {
            return false;
         }
      }

      return true;
   }

   boolean says(String string) {
      return this.name().contains(string) || this.lore().contains(string);
   }

   boolean potion() {
      return this.is(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);
   }
}
