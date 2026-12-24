package jldlc.internal;

import java.util.function.Predicate;
import net.minecraft.world.item.component.Bees;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BundleItem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import org.apache.commons.lang3.math.Fraction;

public final class BundleBorrower {
   private static final Fraction BUNDLE_OVERHEAD = Fraction.getFraction(1, 16);
   private int bundleSlot = -1;
   private int placedSlot;
   private int targetSlot;
   private int swapSlot = -1;
   private ItemStack swapStack = ItemStack.EMPTY;
   private boolean active;

   public boolean active() {
      return this.active;
   }

   public boolean cursorHeld(LocalPlayer arg) {
      return this.active && !arg.inventoryMenu.getCarried().isEmpty();
   }

   public static BundleContents contents(ItemStack arg) {
      return arg.getItem() instanceof BundleItem ? (BundleContents)arg.get(DataComponents.BUNDLE_CONTENTS) : null;
   }

   public static int[] locate(Inventory arg, Predicate<ItemStack> predicate) {
      for (int i = 0; i < 36; i++) {
         BundleContents bundleContentsComponent = contents(arg.getItem(i));
         if (bundleContentsComponent != null) {
            for (int i2 = 0; i2 < bundleContentsComponent.size(); i2++) {
               if (predicate.test(bundleContentsComponent.getItemUnsafe(i2))) {
                  return new int[]{i, i2};
               }
            }
         }
      }

      return null;
   }

   public static ItemStack peek(Inventory arg, Predicate<ItemStack> predicate) {
      int[] is = locate(arg, predicate);
      return is == null ? ItemStack.EMPTY : contents(arg.getItem(is[0])).getItemUnsafe(is[1]);
   }

   public static int count(Inventory arg, Predicate<ItemStack> predicate) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         BundleContents bundleContentsComponent = contents(arg.getItem(i2));
         if (bundleContentsComponent != null) {
            for (ItemStack stack : bundleContentsComponent.items()) {
               if (predicate.test(stack)) {
                  i += stack.getCount();
               }
            }
         }
      }

      return i;
   }

   public boolean take(Minecraft arg, Predicate<ItemStack> predicate, int i) {
      LocalPlayer player = arg.player;
      Inventory playerInventory = player.getInventory();
      if (player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty()) {
         int[] is = locate(playerInventory, predicate);
         if (is == null) {
            return false;
         } else {
            int i2 = is[0];
            ItemStack stack = contents(playerInventory.getItem(i2)).getItemUnsafe(is[1]);
            Fraction fraction = freeWeight(playerInventory.getItem(i2)).add(stackWeight(stack));
            ItemStack stack2 = playerInventory.getItem(i);
            int i3 = -1;
            int i4 = -1;
            if (stack2.isEmpty()) {
               i3 = i;
            } else {
               i3 = emptySlotExcluding(playerInventory, -1);
               if (i3 < 0 && canStashInBundle(stack2)) {
                  i4 = findSwapSlot(playerInventory, stack2, i, i2, fraction);
                  if (i4 >= 0) {
                     i3 = i;
                  }
               }

               for (int i5 = 0; i5 < 2 && i3 < 0; i5++) {
                  for (int i6 = i5 == 0 ? 0 : 9; i6 < (i5 == 0 ? 9 : 36) && i3 < 0; i6++) {
                     ItemStack stack3 = playerInventory.getItem(i6);
                     if (i6 != i && i6 != i2 && canStashInBundle(stack3)) {
                        i4 = findSwapSlot(playerInventory, stack3, i6, i2, fraction);
                        if (i4 >= 0) {
                           i3 = i6;
                        }
                     }
                  }
               }

               if (i3 < 0 && contents(stack2) == null) {
                  i3 = i;
               }
            }

            if (i3 < 0) {
               return false;
            } else {
               this.bundleSlot = i2;
               this.placedSlot = i3;
               this.targetSlot = i;
               this.swapSlot = i4;
               this.swapStack = ItemStack.EMPTY;
               this.active = true;
               selectBundleItem(arg, i2, is[1]);
               pickupClick(arg, i2, 1);
               pickupClick(arg, i3, 0);
               if (i4 >= 0) {
                  this.swapStack = player.inventoryMenu.getCarried().copy();
                  pickupClick(arg, i4, 0);
               }

               if (i3 != i && player.inventoryMenu.getCarried().isEmpty()) {
                  SilentInventoryClicker.click(arg, i3, i);
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   public void giveBack(Minecraft arg) {
      if (this.active) {
         this.active = false;
         LocalPlayer player = arg.player;
         if (player != null && player.containerMenu == player.inventoryMenu) {
            Inventory playerInventory = player.getInventory();
            if (this.placedSlot != this.targetSlot && carried(player).isEmpty()) {
               SilentInventoryClicker.click(arg, this.placedSlot, this.targetSlot);
            }

            if (this.swapSlot >= 0 && carried(player).isEmpty()) {
               BundleContents bundleContentsComponent = contents(playerInventory.getItem(this.swapSlot));
               int i = bundleContentsComponent == null ? -1 : indexOfItem(bundleContentsComponent, this.swapStack);
               if (i >= 0) {
                  selectBundleItem(arg, this.swapSlot, i);
                  pickupClick(arg, this.swapSlot, 1);
               }
            }

            if (!carried(player).isEmpty() || !playerInventory.getItem(this.placedSlot).isEmpty()) {
               pickupClick(arg, this.placedSlot, 0);
            }

            if (!carried(player).isEmpty() && contents(playerInventory.getItem(this.bundleSlot)) != null) {
               pickupClick(arg, this.bundleSlot, 0);
            }

            if (!carried(player).isEmpty()) {
               int i2 = emptySlotExcluding(playerInventory, -1);
               if (i2 >= 0) {
                  pickupClick(arg, i2, 0);
               }
            }

            this.swapSlot = -1;
            this.swapStack = ItemStack.EMPTY;
         }
      }
   }

   private static ItemStack carried(LocalPlayer arg) {
      return arg.inventoryMenu.getCarried();
   }

   private static boolean canStashInBundle(ItemStack arg) {
      return BundleContents.canItemBeInBundle(arg) && contents(arg) == null;
   }

   private static int findSwapSlot(Inventory arg, ItemStack arg2, int i, int j, Fraction fraction) {
      Fraction fraction2 = stackWeight(arg2);
      int i2 = -1;

      for (int i3 = 0; i3 < 36; i3++) {
         if (i3 != i) {
            ItemStack stack = arg.getItem(i3);
            BundleContents bundleContentsComponent = contents(stack);
            if (bundleContentsComponent != null && (i3 == j ? fraction : freeWeight(stack)).compareTo(fraction2) >= 0) {
               if (indexOfItem(bundleContentsComponent, arg2) < 0) {
                  return i3;
               }

               if (i2 < 0) {
                  i2 = i3;
               }
            }
         }
      }

      return i2;
   }

   private static int indexOfItem(BundleContents arg, ItemStack arg2) {
      for (int i = 0; i < arg.size(); i++) {
         if (ItemStack.isSameItemSameComponents(arg.getItemUnsafe(i), arg2)) {
            return i;
         }
      }

      return -1;
   }

   private static Fraction freeWeight(ItemStack arg) {
      return Fraction.ONE.subtract(contents(arg).weight());
   }

   private static Fraction stackWeight(ItemStack arg) {
      return unitWeight(arg).multiplyBy(Fraction.getFraction(arg.getCount(), 1));
   }

   private static Fraction unitWeight(ItemStack arg) {
      BundleContents bundleContentsComponent = (BundleContents)arg.get(DataComponents.BUNDLE_CONTENTS);
      if (bundleContentsComponent != null) {
         return BUNDLE_OVERHEAD.add(bundleContentsComponent.weight());
      } else {
         return !((Bees)arg.getOrDefault(DataComponents.BEES, Bees.EMPTY)).bees().isEmpty()
            ? Fraction.ONE
            : Fraction.getFraction(1, arg.getMaxStackSize());
      }
   }

   private static int emptySlotExcluding(Inventory arg, int i) {
      for (int i2 = 0; i2 < 36; i2++) {
         if (i2 != i && arg.getItem(i2).isEmpty()) {
            return i2;
         }
      }

      return -1;
   }

   private static void selectBundleItem(Minecraft arg, int i, int j) {
      ItemStack stack = arg.player.getInventory().getItem(i);
      BundleContents bundleContentsComponent = contents(stack);
      int i2 = bundleContentsComponent.getSelectedItem();
      if (i2 != j && (j != 0 || i2 >= 0 && i2 < bundleContentsComponent.size())) {
         BundleItem.toggleSelectedItem(stack, j);
         arg.getConnection().send(new ServerboundSelectBundleItemPacket(SilentInventoryClicker.slotId(i), j));
      }
   }

   private static void pickupClick(Minecraft arg, int i, int j) {
      LocalPlayer player = arg.player;
      arg.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, SilentInventoryClicker.slotId(i), j, ClickType.PICKUP, player);
   }
}
