package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.InventoryStackRef;
import jldlc.internal.EquipmentEquipper;
import jldlc.internal.InputHold;
import jldlc.internal.SilentInventoryClicker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.combat.KeyPearl;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;

public class AutoArmor extends Module {
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
   private static final int MAX_WAIT_TICKS = 6;
   private final NumberSetting swapBelowDurabilitySetting = this.add(new NumberSetting("Swap below durability", 2.0, 1.0, 100.0, 1.0));
   private final BoolSetting fromBundlesSetting = this.add(new BoolSetting("From bundles", true));
   private final BoolSetting keepElytraSetting = this.add(new BoolSetting("Keep elytra", true));
   private final InputHold inputHold = new InputHold();
   private boolean inputHeld;
   private boolean equipPending;
   private int waitTicks;
   private int cooldownTicks;

   public AutoArmor() {
      super(
         "AutoArmor",
         "Puts on netherite or diamond armour at once, swaps a breaking piece for a repaired one",
         Category.PLAYER
      );
   }

   @Override
   protected void onDisable() {
      if (this.inputHeld) {
         this.inputHold.release(this.mc);
         this.inputHeld = false;
      }

      this.equipPending = false;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (this.equipPending && !this.inputHeld && arg.player != null) {
         this.inputHold.hold(arg);
         this.inputHeld = true;
         this.waitTicks = 0;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null) {
         if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
         }

         boolean flag = this.cooldownTicks == 0 && this.canAct(arg, player) && this.hasUpgrade(player);
         if (!flag) {
            this.equipPending = false;
            this.releaseHold();
         } else if (!InputHold.serverIdle(player) && !isOwnInventoryOpen(arg, player)) {
            this.equipPending = true;
            if (this.inputHeld && ++this.waitTicks > 6) {
               this.releaseHold();
               this.equipPending = false;
               this.cooldownTicks = 10;
            }
         } else {
            this.equipAll(arg, player);
            this.equipPending = false;
            this.releaseHold();
            this.cooldownTicks = 2;
         }
      }
   }

   private void releaseHold() {
      if (this.inputHeld) {
         this.inputHold.release(this.mc);
         this.inputHeld = false;
      }
   }

   private boolean canAct(Minecraft arg, LocalPlayer arg2) {
      if (!arg2.isAlive() || arg2.isSpectator() || !SilentInventoryClicker.canClick(arg2)) {
         return false;
      } else {
         return arg.screen != null && !isOwnInventoryOpen(arg, arg2) ? false : !ServerHelper.busy() && !KeyPearl.busy() && !arg2.isUsingItem();
      }
   }

   private static boolean isOwnInventoryOpen(Minecraft arg, LocalPlayer arg2) {
      return arg.screen instanceof AbstractContainerScreen handledScreen && handledScreen.getMenu() == arg2.inventoryMenu;
   }

   private boolean hasUpgrade(LocalPlayer arg) {
      for (EquipmentSlot equipmentSlot : ARMOR_SLOTS) {
         if (this.findUpgrade(arg, equipmentSlot) != null) {
            return true;
         }
      }

      return false;
   }

   private void equipAll(Minecraft arg, LocalPlayer arg2) {
      for (EquipmentSlot equipmentSlot : ARMOR_SLOTS) {
         InventoryStackRef vuc2 = this.findUpgrade(arg2, equipmentSlot);
         if (vuc2 != null && !EquipmentEquipper.equip(arg, equipmentSlot, vuc2)) {
            return;
         }
      }
   }

   private InventoryStackRef findUpgrade(LocalPlayer arg, EquipmentSlot arg2) {
      ItemStack stack = arg.getItemBySlot(arg2);
      if (arg2 == EquipmentSlot.CHEST && this.keepElytraSetting.get() && stack.is(Items.ELYTRA)) {
         return null;
      } else {
         int i = this.swapBelowDurabilitySetting.getInt();
         boolean flag = stack.isEmpty();
         boolean flag2 = !flag && stack.isDamageableItem() && EquipmentEquipper.left(stack) <= i;
         if (!flag && !flag2) {
            return null;
         } else {
            int i2 = flag ? 0 : EquipmentEquipper.left(stack);
            Inventory playerInventory = arg.getInventory();
            InventoryStackRef vuc2 = EquipmentEquipper.best(playerInventory, this.fromBundlesSetting.get(), arg2x -> {
               if (EquipmentEquipper.wornIn(arg2x) == arg2 && armorTier(arg2x) != 0) {
                  int var5x = EquipmentEquipper.left(arg2x);
                  return var5x > i && (flag || var5x > i2) ? armorTier(arg2x) * 100000 + Math.min(99999, var5x) : 0;
               } else {
                  return 0;
               }
            });
            return vuc2 != null && EquipmentEquipper.roomFor(playerInventory, vuc2, stack) ? vuc2 : null;
         }
      }
   }

   private static int armorTier(ItemStack arg) {
      String text = BuiltInRegistries.ITEM.getKey(arg.getItem()).getPath();
      if (text.startsWith("netherite_")) {
         return 2;
      } else {
         return text.startsWith("diamond_") ? 1 : 0;
      }
   }
}
