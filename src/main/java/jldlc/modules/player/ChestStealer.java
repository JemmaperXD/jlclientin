package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.AutoEndModule;
import jldlc.internal.AutoWarden;
import jldlc.internal.ContainerSlots;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Random;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public class ChestStealer extends Module {
   private final NumberSetting delay = this.add(new NumberSetting("Delay", 60.0, 0.0, 500.0, 10.0).suffix("ms"));
   private final NumberSetting randomDelay = this.add(
      new NumberSetting("Random", 40.0, 0.0, 300.0, 10.0).suffix("ms")
   );
   private final BoolSetting autoClose = this.add(new BoolSetting("Auto close", true));
   private final BoolSetting noHotbar = this.add(new BoolSetting("No hotbar", false));
   private static final long OPEN_DELAY_MS = 180L;
   private static final long CLOSE_IDLE_MS = 300L;
   private final Random random = new Random();
   private Screen lastScreen;
   private long screenOpenTime;
   private long nextTakeTime;
   private long lastTakeTime;

   public ChestStealer() {
      super("ChestStealer", "Empties the chests you open", Category.PLAYER);
   }

   @Override
   public void onEndTick(Minecraft arg) {
      Screen screen = arg.screen;
      long l = System.currentTimeMillis();
      if (screen != this.lastScreen) {
         this.lastScreen = screen;
         this.screenOpenTime = l;
         this.lastTakeTime = l;
         this.nextTakeTime = l + 180L;
      }

      if (screen instanceof AbstractContainerScreen handledScreen && ContainerSlots.isStorage(screen) && !ChestLooter.busy() && !ChestSorter.busy() && !autoModuleBusy()) {
         AbstractContainerMenu handler = handledScreen.getMenu();
         if (handler.getCarried().isEmpty() && l >= this.nextTakeTime) {
            Inventory playerInventory = arg.player.getInventory();

            for (Slot slot : ContainerSlots.own(handler, playerInventory)) {
               if (slot.hasItem() && slot.mayPickup(arg.player) && ContainerSlots.room(handler, playerInventory, slot.getItem(), !this.noHotbar.get()) != null) {
                  if (this.noHotbar.get()) {
                     Slot slot2 = ContainerSlots.room(handler, playerInventory, slot.getItem(), false);
                     ContainerSlots.click(arg, handler, slot.index, 0, ClickType.PICKUP);
                     ContainerSlots.click(arg, handler, slot2.index, 0, ClickType.PICKUP);
                     if (!handler.getCarried().isEmpty()) {
                        ContainerSlots.click(arg, handler, slot.index, 0, ClickType.PICKUP);
                     }
                  } else {
                     ContainerSlots.click(arg, handler, slot.index, 0, ClickType.QUICK_MOVE);
                  }

                  this.lastTakeTime = l;
                  this.nextTakeTime = l + this.delay.getInt() + (this.randomDelay.getInt() > 0 ? this.random.nextInt(this.randomDelay.getInt() + 1) : 0);
                  return;
               }
            }

            if (this.autoClose.get() && l - this.lastTakeTime > 300L && l - this.screenOpenTime > 480L) {
               handledScreen.onClose();
            }
         }
      }
   }

   private static boolean autoModuleBusy() {
      AutoWarden nxa2 = AutoWarden.mainInstance();
      if (nxa2 != null && nxa2.isEnabled() && nxa2.busy()) {
         return true;
      } else {
         AutoEndModule mpq2 = AutoEndModule.mainInstance();
         return mpq2 != null && mpq2.isEnabled() && mpq2.busy();
      }
   }
}
