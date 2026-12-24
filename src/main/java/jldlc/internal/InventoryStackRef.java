package jldlc.internal;

import net.minecraft.world.item.ItemStack;

public final class InventoryStackRef {
   private final int slotIndex;
   private final int bundleEntry;
   private final ItemStack itemStack;

   public InventoryStackRef(int index, int entry, ItemStack stack) {
      this.slotIndex = index;
      this.bundleEntry = entry;
      this.itemStack = stack;
   }

   public boolean inBundle() {
      return this.bundleEntry >= 0;
   }

   public int index() {
      return this.slotIndex;
   }

   public int entry() {
      return this.bundleEntry;
   }

   public ItemStack stack() {
      return this.itemStack;
   }
}
