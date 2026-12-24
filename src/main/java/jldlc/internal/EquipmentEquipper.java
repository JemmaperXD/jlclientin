package jldlc.internal;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.entity.EquipmentSlot;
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

public final class EquipmentEquipper {
   private EquipmentEquipper() {
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static int slotId(EquipmentSlot arg) {
      return switch (arg) {
         case HEAD -> 5;
         case CHEST -> 6;
         case LEGS -> 7;
         default -> 8;
      };
   }

   public static EquipmentSlot wornIn(ItemStack arg) {
      if (arg.isEmpty()) {
         return null;
      } else {
         Equippable equippableComponent = (Equippable)arg.get(DataComponents.EQUIPPABLE);
         if (equippableComponent == null) {
            return null;
         } else {
            EquipmentSlot equipmentSlot = equippableComponent.slot();
            return equipmentSlot != EquipmentSlot.HEAD && equipmentSlot != EquipmentSlot.CHEST && equipmentSlot != EquipmentSlot.LEGS && equipmentSlot != EquipmentSlot.FEET
               ? null
               : equipmentSlot;
         }
      }
   }

   public static int left(ItemStack arg) {
      return arg.isDamageableItem() ? arg.getMaxDamage() - arg.getDamageValue() : Integer.MAX_VALUE;
   }

   public static InventoryStackRef best(Inventory arg, boolean bl, ToIntFunction<ItemStack> toIntFunction) {
      InventoryStackRef vuc2 = null;
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = arg.getItem(i2);
         int i3 = toIntFunction.applyAsInt(stack);
         if (i3 > i) {
            vuc2 = new InventoryStackRef(i2, -1, stack);
            i = i3;
         }

         if (bl) {
            BundleContents bundleContentsComponent = BundleBorrower.contents(stack);
            if (bundleContentsComponent != null) {
               for (int i4 = 0; i4 < bundleContentsComponent.size(); i4++) {
                  ItemStack stack2 = bundleContentsComponent.getItemUnsafe(i4);
                  int i5 = toIntFunction.applyAsInt(stack2);
                  if (i5 > i) {
                     vuc2 = new InventoryStackRef(i2, i4, stack2);
                     i = i5;
                  }
               }
            }
         }
      }

      return vuc2;
   }

   public static boolean roomFor(Inventory arg, InventoryStackRef arg2, ItemStack arg3) {
      if (!arg3.isEmpty() && arg2.inBundle()) {
         ItemStack stack2 = arg.getItem(arg2.index());
         BundleContents bundleContentsComponent = BundleBorrower.contents(stack2);
         if (bundleContentsComponent != null) {
            Fraction fraction = Fraction.ONE.subtract(bundleContentsComponent.weight()).add(Fraction.getFraction(arg2.stack().getCount(), arg2.stack().getMaxStackSize()));
            if (fraction.compareTo(Fraction.getFraction(arg3.getCount(), arg3.getMaxStackSize())) >= 0) {
               return true;
            }
         }

         return freeSlot(arg) >= 0;
      } else {
         return true;
      }
   }

   public static boolean equip(Minecraft arg, EquipmentSlot arg2, InventoryStackRef arg3) {
      LocalPlayer player = arg.player;
      if (!SilentInventoryClicker.canClick(player)) {
         return false;
      } else {
         Inventory playerInventory = player.getInventory();
         int i = slotId(arg2);
         if (arg3.inBundle()) {
            ItemStack stack2 = playerInventory.getItem(arg3.index());
            BundleContents bundleContentsComponent = BundleBorrower.contents(stack2);
            if (bundleContentsComponent == null || arg3.entry() >= bundleContentsComponent.size()) {
               return false;
            }

            selectBundleItem(arg, arg3.index(), arg3.entry());
            pickupClick(arg, SilentInventoryClicker.slotId(arg3.index()), 1);
         } else {
            pickupClick(arg, SilentInventoryClicker.slotId(arg3.index()), 0);
         }

         if (carried(player).isEmpty()) {
            return false;
         } else {
            pickupClick(arg, i, 0);
            if (!carried(player).isEmpty()) {
               pickupClick(arg, SilentInventoryClicker.slotId(arg3.index()), 0);
            }

            if (!carried(player).isEmpty()) {
               int i2 = freeSlot(playerInventory);
               if (i2 >= 0) {
                  pickupClick(arg, SilentInventoryClicker.slotId(i2), 0);
               }
            }

            if (!carried(player).isEmpty()) {
               pickupClick(arg, i, 0);
               pickupClick(arg, SilentInventoryClicker.slotId(arg3.index()), 0);
            }

            SilentInventoryClicker.close(arg);
            return ItemStack.isSameItem(player.getItemBySlot(arg2), arg3.stack());
         }
      }
   }

   public static boolean takeOff(Minecraft arg, EquipmentSlot arg2) {
      LocalPlayer player = arg.player;
      int i = freeSlot(player.getInventory());
      if (i >= 0 && SilentInventoryClicker.canClick(player) && !player.getItemBySlot(arg2).isEmpty()) {
         pickupClick(arg, slotId(arg2), 0);
         pickupClick(arg, SilentInventoryClicker.slotId(i), 0);
         SilentInventoryClicker.close(arg);
         return true;
      } else {
         return false;
      }
   }

   public static boolean matches(ItemStack arg, Predicate<ItemStack> predicate) {
      return !arg.isEmpty() && predicate.test(arg);
   }

   private static ItemStack carried(LocalPlayer arg) {
      return arg.inventoryMenu.getCarried();
   }

   private static int freeSlot(Inventory arg) {
      for (int i = 9; i < 36; i++) {
         if (arg.getItem(i).isEmpty()) {
            return i;
         }
      }

      for (int i2 = 0; i2 < 9; i2++) {
         if (arg.getItem(i2).isEmpty()) {
            return i2;
         }
      }

      return -1;
   }

   private static void selectBundleItem(Minecraft arg, int i, int j) {
      ItemStack stack = arg.player.getInventory().getItem(i);
      BundleContents bundleContentsComponent = BundleBorrower.contents(stack);
      int i2 = bundleContentsComponent == null ? -1 : bundleContentsComponent.getSelectedItem();
      if (bundleContentsComponent != null && i2 != j && (j != 0 || i2 >= 0 && i2 < bundleContentsComponent.size())) {
         BundleItem.toggleSelectedItem(stack, j);
         arg.getConnection().send(new ServerboundSelectBundleItemPacket(SilentInventoryClicker.slotId(i), j));
      }
   }

   private static void pickupClick(Minecraft arg, int i, int j) {
      LocalPlayer player = arg.player;
      arg.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, i, j, ClickType.PICKUP, player);
   }
}
