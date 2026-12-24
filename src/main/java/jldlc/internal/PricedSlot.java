package jldlc.internal;

import net.minecraft.world.inventory.Slot;

public final class PricedSlot implements Comparable<PricedSlot> {
   public final Slot targetSlot;
   private final int mgi;

   public PricedSlot(Slot slot, int price) {
      this.targetSlot = slot;
      this.mgi = price;
   }

   public int compareTo(PricedSlot arg) {
      return Integer.compare(this.mgi, arg.mgi);
   }

   public Slot slot() {
      return this.targetSlot;
   }

   public int price() {
      return this.mgi;
   }
}
