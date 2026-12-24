package jldlc.internal;

import net.minecraft.world.item.ItemStack;

public final class PickerEntry {
   public final String key;
   public final ItemStack iconStack;
   public final String label;
   public final String searchText;

   public PickerEntry(String id, ItemStack icon, String name, String search) {
      this.key = id;
      this.iconStack = icon;
      this.label = name;
      this.searchText = search;
   }

   public String id() {
      return this.key;
   }

   public ItemStack icon() {
      return this.iconStack;
   }

   public String name() {
      return this.label;
   }

   public String search() {
      return this.searchText;
   }
}
