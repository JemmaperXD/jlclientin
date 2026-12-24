package jldlc.internal;

import net.minecraft.world.inventory.ClickType;

public final class SlotClick {
   private final int qpr;
   private final int qps;
   private final ClickType qpt;

   public SlotClick(int slot, int button, ClickType type) {
      this.qpr = slot;
      this.qps = button;
      this.qpt = type;
   }

   public int slot() {
      return this.qpr;
   }

   public int button() {
      return this.qps;
   }

   public ClickType type() {
      return this.qpt;
   }
}
