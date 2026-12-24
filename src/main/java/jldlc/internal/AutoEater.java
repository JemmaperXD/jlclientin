package jldlc.internal;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.player.LocalPlayer;
import com.mojang.blaze3d.platform.InputConstants.Key;

public final class AutoEater {
   private int ticks = -1;
   private int restoreSlot = -1;
   private int startFoodLevel;
   private boolean holdingUse;

   public boolean active() {
      return this.ticks >= 0;
   }

   public static boolean hungry(LocalPlayer arg) {
      int i = arg.getFoodData().getFoodLevel();
      return i <= 14 || i < 20 && arg.getHealth() < arg.getMaxHealth() * 0.6F;
   }

   public static boolean canEat(LocalPlayer arg) {
      if (InventoryLayoutPlanner.isFood(arg.getOffhandItem())) {
         return true;
      } else {
         Inventory playerInventory = arg.getInventory();

         for (int i = 0; i < 9; i++) {
            if (InventoryLayoutPlanner.isFood(playerInventory.getItem(i))) {
               return true;
            }
         }

         return false;
      }
   }

   public static int stored(LocalPlayer arg) {
      Inventory playerInventory = arg.getInventory();
      int i = InventoryLayoutPlanner.find(playerInventory, Items.GOLDEN_CARROT);
      if (i >= 9) {
         return i;
      } else {
         for (int i2 = 9; i2 < 36; i2++) {
            if (InventoryLayoutPlanner.isFood(playerInventory.getItem(i2))) {
               return i2;
            }
         }

         return -1;
      }
   }

   public boolean start(LocalPlayer arg) {
      if (!this.active() && !arg.isUsingItem()) {
         this.restoreSlot = -1;
         if (!InventoryLayoutPlanner.isFood(arg.getOffhandItem())) {
            Inventory playerInventory = arg.getInventory();
            int i = -1;

            for (int i2 = 0; i2 < 9; i2++) {
               if (playerInventory.getItem(i2).is(Items.GOLDEN_CARROT) || i < 0 && InventoryLayoutPlanner.isFood(playerInventory.getItem(i2))) {
                  i = i2;
               }
            }

            if (i < 0) {
               return false;
            }

            if (playerInventory.getSelectedSlot() != i) {
               this.restoreSlot = playerInventory.getSelectedSlot();
               playerInventory.setSelectedSlot(i);
            }
         }

         this.ticks = 0;
         this.startFoodLevel = arg.getFoodData().getFoodLevel();
         return true;
      } else {
         return false;
      }
   }

   public void startTick(Minecraft arg) {
      if (this.active()) {
         arg.options.keyUse.setDown(true);
         this.holdingUse = true;
      }
   }

   public void endTick(Minecraft arg, LocalPlayer arg2) {
      if (this.active()) {
         this.ticks++;
         if (this.ticks == 1 || this.ticks == 12 && !arg2.isUsingItem()) {
            Key obj = KeyBindingHelper.getBoundKeyOf(arg.options.keyUse);
            if (!obj.equals(InputConstants.UNKNOWN)) {
               KeyMapping.click(obj);
            }
         }

         boolean flag = arg2.getFoodData().getFoodLevel() > this.startFoodLevel && !arg2.isUsingItem();
         if (flag || this.ticks > 70 || this.ticks > 24 && !arg2.isUsingItem() || !arg2.isAlive()) {
            this.stop(arg, arg2);
         }
      }
   }

   public void stop(Minecraft arg, LocalPlayer arg2) {
      if (this.holdingUse && arg.options != null && arg.getWindow() != null) {
         arg.options.keyUse.setDown(KeyCodes.isPhysicallyDown(arg, arg.options.keyUse));
      }

      this.holdingUse = false;
      if (this.restoreSlot >= 0 && arg2 != null) {
         arg2.getInventory().setSelectedSlot(this.restoreSlot);
      }

      this.restoreSlot = -1;
      this.ticks = -1;
   }
}
