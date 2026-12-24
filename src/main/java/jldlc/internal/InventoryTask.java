package jldlc.internal;

import net.minecraft.world.item.Item;

public final class InventoryTask {
   final CraftStepKind kind;
   final Item item;
   final Item result;
   int amount;
   boolean started;

   InventoryTask(CraftStepKind arg, Item arg2, Item arg3, int i) {
      this.kind = arg;
      this.item = arg2;
      this.result = arg3;
      this.amount = i;
   }
}
