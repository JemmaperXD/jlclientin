package jldlc.internal;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public final class ItemDropGroup {
   final ItemEntity first;
   final ItemStack stack;
   int count;
   String name;
   int color;
   final float[] screen = new float[2];
   double distance;
   int widthStep = -1;
   float nameW;
   String countText;
   float countW;

   ItemDropGroup(ItemEntity arg) {
      this.first = arg;
      this.stack = arg.getItem();
      this.count = this.stack.getCount();
   }
}
