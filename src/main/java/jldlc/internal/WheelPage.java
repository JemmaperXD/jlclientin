package jldlc.internal;

import java.util.List;
import net.minecraft.world.item.ItemStack;

public interface WheelPage {
   String title();

   List<WheelSlot> slots();

   void pick(int i);

   default boolean editable() {
      return false;
   }

   default void assign(int i, ItemStack arg) {
   }
}
