package jldlc.internal;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.MenuType;

public class ReadOnlyChestMenu extends ChestMenu {
   ReadOnlyChestMenu(MenuType arg, int i, Inventory arg2, Container arg3, int j) {
      super(arg, i, arg2, arg3, j);
   }

   public void clicked(int i, int j, ClickType arg, Player arg2) {
      this.broadcastChanges();
      this.sendAllDataToRemote();
   }

   public ItemStack quickMoveStack(Player arg, int i) {
      return ItemStack.EMPTY;
   }
}
