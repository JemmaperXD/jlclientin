package jldlc.internal;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;

public final class SilentInventoryClicker {
   private SilentInventoryClicker() {
   }

   public static void swap(Minecraft arg, int i, int j) {
      click(arg, i, j);
      close(arg);
   }

   public static void click(Minecraft arg, int i, int j) {
      LocalPlayer player = arg.player;
      arg.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, slotId(i), j, ClickType.SWAP, player);
   }

   public static void close(Minecraft arg) {
      if (!(arg.screen instanceof AbstractContainerScreen)) {
         LocalPlayer player = arg.player;
         player.connection.send(new ServerboundContainerClosePacket(player.inventoryMenu.containerId));
      }
   }

   public static int slotId(int i) {
      return i < 9 ? 36 + i : i;
   }

   public static int slotId(AbstractContainerMenu arg, Container arg2, int i) {
      for (Slot slot : arg.slots) {
         if (slot.container == arg2 && slot.getContainerSlot() == i) {
            return slot.index;
         }
      }

      return -1;
   }

   public static boolean canClick(LocalPlayer arg) {
      return arg != null && arg.isAlive() && !arg.isSpectator() && arg.containerMenu == arg.inventoryMenu && arg.inventoryMenu.getCarried().isEmpty();
   }
}
