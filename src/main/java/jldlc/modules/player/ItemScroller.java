package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.ContainerSlots;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.Remove;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseScroll;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.lwjgl.glfw.GLFW;

public class ItemScroller extends Module {
   private static ItemScroller instance;
   private final BoolSetting shiftDrag = this.add(new BoolSetting("Shift drag", true));
   private final BoolSetting wheel = this.add(new BoolSetting("Wheel", true));
   private final NumberSetting speed = this.add(
      new NumberSetting("Speed", 2.0, 1.0, 6.0, 1.0).suffix("/tick")
   );
   private final ArrayDeque<Integer> queue = new ArrayDeque<>();
   private final Set<Integer> draggedSlots = new HashSet<>();
   private int containerId = -1;
   private boolean dragging;

   public ItemScroller() {
      super("ItemScroller", "Shift drag and wheel to move stacks", Category.PLAYER);
      instance = this;
   }

   public static void attach(Screen arg) {
      if (arg instanceof AbstractContainerScreen handledScreen && !(arg instanceof CreativeModeInventoryScreen)) {
         ScreenMouseEvents.allowMouseScroll(arg).register((AllowMouseScroll)(arg2, d, e, f, g) -> instance == null || !instance.handleScroll(handledScreen, g));
         ScreenEvents.afterRender(arg).register((AfterRender)(arg2, arg3, i, j, f) -> {
            if (instance != null) {
               instance.handleDrag(handledScreen);
            }
         });
         ScreenEvents.remove(arg).register((Remove)argx -> {
            if (instance != null) {
               instance.queue.clear();
               instance.draggedSlots.clear();
               instance.dragging = false;
            }
         });
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (!this.queue.isEmpty()) {
         if (arg.screen instanceof AbstractContainerScreen handledScreen && arg.player != null && handledScreen.getMenu().containerId == this.containerId) {
            AbstractContainerMenu handler = handledScreen.getMenu();

            for (int i = 0; i < this.speed.getInt() && !this.queue.isEmpty(); i++) {
               int i2 = this.queue.poll();
               if (i2 >= 0 && i2 < handler.slots.size() && ((Slot)handler.slots.get(i2)).hasItem() && handler.getCarried().isEmpty()) {
                  arg.gameMode.handleInventoryMouseClick(handler.containerId, i2, 0, ClickType.QUICK_MOVE, arg.player);
               }
            }
         } else {
            this.queue.clear();
         }
      }
   }

   private boolean handleScroll(AbstractContainerScreen<?> arg, double d) {
      if (this.isEnabled() && this.wheel.get() && d != 0.0) {
         Slot slot = ContainerSlots.hovered(arg);
         if (slot != null && slot.hasItem()) {
            this.queueSlot(arg, slot);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void handleDrag(AbstractContainerScreen<?> arg) {
      Minecraft client = Minecraft.getInstance();
      if (this.isEnabled() && this.shiftDrag.get() && client.getWindow() != null) {
         long l = client.getWindow().handle();
         boolean flag = GLFW.glfwGetKey(l, 340) == 1 || GLFW.glfwGetKey(l, 344) == 1;
         boolean flag2 = GLFW.glfwGetMouseButton(l, 0) == 1;
         if (flag && flag2 && arg.getMenu().getCarried().isEmpty()) {
            Slot slot = ContainerSlots.hovered(arg);
            if (!this.dragging) {
               this.dragging = true;
               this.draggedSlots.clear();
               if (slot != null) {
                  this.draggedSlots.add(slot.index);
               }
            } else {
               if (slot != null && slot.hasItem() && this.draggedSlots.add(slot.index)) {
                  this.queueSlot(arg, slot);
               }
            }
         } else {
            this.dragging = false;
            this.draggedSlots.clear();
         }
      } else {
         this.dragging = false;
      }
   }

   private void queueSlot(AbstractContainerScreen<?> arg, Slot arg2) {
      int i = arg.getMenu().containerId;
      if (i != this.containerId) {
         this.queue.clear();
         this.containerId = i;
      }

      if (!this.queue.contains(arg2.index)) {
         this.queue.add(arg2.index);
      }
   }
}
