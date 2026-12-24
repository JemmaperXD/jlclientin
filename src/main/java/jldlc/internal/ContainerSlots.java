package jldlc.internal;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;

public final class ContainerSlots {
   private static Field hoveredSlotField;
   private static boolean resolved;

   private ContainerSlots() {
   }

   public static boolean isStorage(Screen arg) {
      return arg instanceof ContainerScreen || arg instanceof ShulkerBoxScreen || arg instanceof HopperScreen || arg instanceof DispenserScreen;
   }

   public static Slot hovered(AbstractContainerScreen<?> arg) {
      if (!resolved) {
         resolved = true;
         hoveredSlotField = MappedFieldAccess.find(
            AbstractContainerScreen.class,
            "net.minecraft.class_465",
            "field_2787",
            "Lnet/minecraft/class_1735;"
         );
      }

      if (hoveredSlotField == null) {
         return null;
      } else {
         try {
            return (Slot)hoveredSlotField.get(arg);
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            return null;
         }
      }
   }

   public static List<Slot> own(AbstractContainerMenu arg, Inventory arg2) {
      ArrayList list = new ArrayList();

      for (Slot slot : arg.slots) {
         if (slot.container != arg2) {
            list.add(slot);
         }
      }

      return list;
   }

   public static Slot room(AbstractContainerMenu arg, Inventory arg2, ItemStack arg3, boolean bl) {
      for (Slot slot : arg.slots) {
         if (slot.container == arg2 && isInventorySlot(slot, bl) && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            if (ItemStack.isSameItemSameComponents(arg3, stack) && stack.getCount() < stack.getMaxStackSize()) {
               return slot;
            }
         }
      }

      for (Slot slot2 : arg.slots) {
         if (slot2.container == arg2 && isInventorySlot(slot2, bl) && !slot2.hasItem()) {
            return slot2;
         }
      }

      return null;
   }

   private static boolean isInventorySlot(Slot arg, boolean bl) {
      int i = arg.getContainerSlot();
      return i >= 9 && i < 36 || bl && i >= 0 && i < 9;
   }

   public static boolean hasRoom(AbstractContainerMenu arg, Inventory arg2, ItemStack arg3) {
      return room(arg, arg2, arg3, true) != null;
   }

   public static void click(Minecraft arg, AbstractContainerMenu arg2, int i, int j, ClickType arg3) {
      arg.gameMode.handleInventoryMouseClick(arg2.containerId, i, j, arg3, arg.player);
   }
}
