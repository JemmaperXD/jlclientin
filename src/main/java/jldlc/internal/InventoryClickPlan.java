package jldlc.internal;

import net.minecraft.world.inventory.ClickType;

public final class InventoryClickPlan {
   private final int slot;
   private final int button;
   private final ClickType type;
   private final int cursor;

   public InventoryClickPlan(int slot, int button, ClickType type, int cursor) {
      this.slot = slot;
      this.button = button;
      this.type = type;
      this.cursor = cursor;
   }

   public int slot() {
      return this.slot;
   }

   public int button() {
      return this.button;
   }

   public ClickType type() {
      return this.type;
   }

   public int cursor() {
      return this.cursor;
   }
}
