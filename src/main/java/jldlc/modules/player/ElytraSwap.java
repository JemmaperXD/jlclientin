package jldlc.modules.player;

import jldlc.config.settings.KeybindSetting;
import jldlc.internal.HudManager;
import jldlc.internal.Icons;
import jldlc.internal.InventoryStackRef;
import jldlc.internal.EquipmentEquipper;
import jldlc.internal.InputHold;
import jldlc.internal.ItemUseTask;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.internal.SilentInventoryClicker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.combat.KeyPearl;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;

public class ElytraSwap extends Module {
   private static final int oud = 6;
   private final KeybindSetting swapKey = this.add(new KeybindSetting("Swap key"));
   private final KeybindSetting fireworkKey = this.add(new KeybindSetting("Firework key"));
   private final ItemUseTask firework = new ItemUseTask(Items.FIREWORK_ROCKET);
   private final InputHold inputHold = new InputHold();
   private boolean inputHeld;
   private boolean swapPending;
   private int waitTicks;
   private int jumpHoldTicks;

   public ElytraSwap() {
      super(
         "ElytraSwap",
         "Swaps the chestplate and the elytra on one key, uses a firework on the other",
         Category.PLAYER
      );
   }

   @Override
   protected void onEnable() {
      if (!this.swapKey.isBound() && !this.fireworkKey.isBound() && this.mc.player != null) {
         HudManager.alert(
            this.getName(),
            Localization.s(
               "Bind the keys in its settings",
               "Назначь кнопки в настройках"
            ),
            Icons.KEYBOARD,
            false
         );
      }
   }

   @Override
   protected void onDisable() {
      this.swapPending = false;
      this.releaseInput();
      this.releaseJump();
      this.firework.reset(this.mc);
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (i == this.swapKey.get()) {
         this.swapPending = true;
         this.waitTicks = 0;
      } else if (i == this.fireworkKey.get() && !this.swapPending) {
         this.firework
            .press(arg, i, this.getName(), Localization.s("No fireworks", "Нет фейерверков"));
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.firework.startTick(arg);
      if (this.jumpHoldTicks > 0 && --this.jumpHoldTicks == 0) {
         this.releaseJump();
      }

      if (this.swapPending && !this.inputHeld && arg.player != null && !InputHold.serverIdle(arg.player)) {
         this.inputHold.hold(arg);
         this.inputHeld = true;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.firework.endTick(arg);
      LocalPlayer player = arg.player;
      if (this.swapPending && player != null) {
         if (!SilentInventoryClicker.canClick(player) || arg.screen != null || ServerHelper.busy() || KeyPearl.busy() || this.firework.busy()) {
            if (++this.waitTicks > 6) {
               this.swapPending = false;
               this.releaseInput();
            }
         } else if (!InputHold.serverIdle(player)) {
            if (++this.waitTicks > 6) {
               this.swapPending = false;
               this.releaseInput();
            }
         } else {
            this.swapPending = false;
            this.performSwap(arg, player);
            this.releaseInput();
         }
      }
   }

   private void performSwap(Minecraft arg, LocalPlayer arg2) {
      ItemStack stack = arg2.getItemBySlot(EquipmentSlot.CHEST);
      boolean flag = !stack.is(Items.ELYTRA);
      InventoryStackRef vuc2 = EquipmentEquipper.best(
         arg2.getInventory(),
         true,
         argx -> {
            if (!flag) {
               if (EquipmentEquipper.wornIn(argx) == EquipmentSlot.CHEST && !argx.is(Items.ELYTRA)) {
                  String text = BuiltInRegistries.ITEM.getKey(argx.getItem()).getPath();
                  int var3x = text.startsWith("netherite_")
                     ? 6
                     : (
                        text.startsWith("diamond_")
                           ? 5
                           : (
                              text.startsWith("iron_")
                                 ? 4
                                 : (text.startsWith("chainmail_") ? 3 : (text.startsWith("golden_") ? 2 : 1))
                           )
                     );
                  return var3x * 100000 + Math.min(99999, EquipmentEquipper.left(argx));
               } else {
                  return 0;
               }
            } else {
               return argx.is(Items.ELYTRA) && EquipmentEquipper.left(argx) > 1 ? 1 + Math.min(9999, EquipmentEquipper.left(argx)) : 0;
            }
         }
      );
      if (vuc2 == null) {
         HudManager.alert(
            this.getName(),
            flag
               ? Localization.s("No elytra", "Нет элитр")
               : Localization.s("No chestplate", "Нет нагрудника"),
            Icons.INFO,
            false
         );
      } else if (!EquipmentEquipper.roomFor(arg2.getInventory(), vuc2, stack)) {
         HudManager.alert(
            this.getName(),
            Localization.s("No room in the inventory", "Нет места в инвентаре"),
            Icons.INFO,
            false
         );
      } else {
         if (EquipmentEquipper.equip(arg, EquipmentSlot.CHEST, vuc2) && flag && !arg2.onGround() && !arg2.isFallFlying() && !arg2.getAbilities().flying) {
            arg.options.keyJump.setDown(true);
            this.jumpHoldTicks = 2;
         }
      }
   }

   private void releaseInput() {
      if (this.inputHeld) {
         this.inputHold.release(this.mc);
         this.inputHeld = false;
      }
   }

   private void releaseJump() {
      if (this.mc.options != null && this.mc.getWindow() != null) {
         this.mc.options.keyJump.setDown(KeyCodes.isPhysicallyDown(this.mc, this.mc.options.keyJump));
      }

      this.jumpHoldTicks = 0;
   }
}
