package jldlc.internal;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.MenuType;

public class FakeBuyerMenu extends ChestMenu {
   private final SimpleContainer val$menu;

   private boolean sectionOpen;

   FakeBuyerMenu(MenuType arg, int i, Inventory arg2, Container arg3, int j, SimpleContainer arg4) {
      super(arg, i, arg2, arg3, j);
      this.val$menu = arg4;
   }

   public void clicked(int i, int j, ClickType arg, Player arg2) {
      if (i >= 0 && i < 27) {
         if (this.sectionOpen) {
            ItemStack stack = this.val$menu.getItem(i);
            if (arg == ClickType.THROW && !stack.isEmpty()) {
               if (stack.is(Items.IRON_INGOT) && MineBaseSelfTest.ironRejects-- > 0) {
                  return;
               }

               if (MineBaseSelfTest.boughtItems.contains(stack.getItem())) {
                  MineBaseSelfTest.boughtItems.remove(stack.getItem());
               } else {
                  MineBaseSelfTest.boughtItems.add(stack.getItem());
               }

               this.val$menu.setItem(i, MineBaseSelfTest.pricedItem(stack.getItem()));
            }
         } else {
            if (i == 13 && arg == ClickType.PICKUP) {
               this.sectionOpen = true;
               this.val$menu.clearContent();
               Item[] items = new Item[]{Items.REDSTONE, Items.LAPIS_LAZULI, Items.COAL, Items.IRON_INGOT};

               for (int i2 = 0; i2 < items.length; i2++) {
                  this.val$menu.setItem(10 + i2 * 2, MineBaseSelfTest.pricedItem(items[i2]));
               }
            }
         }
      }
   }
}
