package jldlc.internal;

import jldlc.modules.player.ServerHelper;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.player.LocalPlayer;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class ItemUseTask {
   private static final int TIMEOUT_TICKS = 20;
   private final Item item;
   private final InputHold keys;
   private DonateItemStage state;
   private int slot;
   private boolean inHotbar;
   private int prevSlot;
   private int waits;
   private int tickSlot = -1;

   public ItemUseTask(Item arg) {
      this(arg, false);
   }

   public ItemUseTask(Item arg, boolean bl) {
      this.item = arg;
      this.keys = new InputHold(bl);
   }

   public boolean busy() {
      return this.state != null;
   }

   public void press(Minecraft arg, int i, String string, String string2) {
      if (this.state == null && !ServerHelper.busy()) {
         if (KeyCodes.mods(i) != 0) {
            this.restoreKeySlot(arg, KeyCodes.baseKey(i));
         }

         this.begin(arg, string, string2);
      }
   }

   private void begin(Minecraft arg, String string, String string2) {
      LocalPlayer player = arg.player;
      if (player != null && player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu) {
         int i = this.findSlot(player);
         if (i < 0) {
            HudManager.alert(string, string2, Icons.INFO, false);
         } else {
            Inventory playerInventory = player.getInventory();
            if (player.getCooldowns().isOnCooldown(playerInventory.getItem(i))) {
               HudManager.alert(string, Localization.s("Cooldown", "Кулдаун"), Icons.CLOCK, false);
            } else if (KeyBindingHelper.getBoundKeyOf(arg.options.keyUse).equals(InputConstants.UNKNOWN)) {
               HudManager.alert(
                  string,
                  Localization.s("Right click isn't bound", "Не назначена ПКМ"),
                  Icons.KEYBOARD,
                  false
               );
            } else {
               this.slot = i;
               this.inHotbar = i < 9;
               this.prevSlot = playerInventory.getSelectedSlot();
               this.waits = 0;
               if (this.inHotbar) {
                  this.state = DonateItemStage.USE;
               } else if (this.canClick(player)) {
                  SilentInventoryClicker.swap(arg, this.slot, this.prevSlot);
                  this.state = DonateItemStage.USE;
               } else {
                  this.state = DonateItemStage.PREPARE;
               }
            }
         }
      }
   }

   public void startTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null) {
         this.tickSlot = player.getInventory().getSelectedSlot();
         if (this.state != null) {
            if (player.isAlive() && player.containerMenu == player.inventoryMenu) {
               if (arg.screen != null && this.state != DonateItemStage.SWAP_BACK) {
                  if (this.state != DonateItemStage.USE || this.inHotbar) {
                     this.reset(arg);
                     return;
                  }

                  this.state = DonateItemStage.SWAP_BACK;
               }

               switch (this.state) {
                  case USE:
                     this.useItem(arg, player);
                     break;
                  case RESTORE:
                     this.reset(arg);
                     break;
                  default:
                     this.holdUse(arg, player);
               }
            } else {
               this.reset(arg);
            }
         }
      }
   }

   public void endTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (this.state != null && player != null) {
         if (this.state == DonateItemStage.PREPARE) {
            Inventory playerInventory = player.getInventory();
            if (!playerInventory.getItem(this.slot).is(this.item)) {
               this.reset(arg);
            } else if (this.canClick(player)) {
               this.prevSlot = playerInventory.getSelectedSlot();
               SilentInventoryClicker.swap(arg, this.slot, this.prevSlot);
               this.state = DonateItemStage.USE;
            } else if (++this.waits > 20) {
               this.reset(arg);
            }
         } else if (this.state == DonateItemStage.SWAP_BACK) {
            if (SilentInventoryClicker.canClick(player) && this.keys.idle(player)) {
               SilentInventoryClicker.swap(arg, this.slot, this.prevSlot);
               this.reset(arg);
            } else if (++this.waits > 20) {
               this.reset(arg);
            }
         }
      }
   }

   private void useItem(Minecraft arg, LocalPlayer arg2) {
      Inventory playerInventory = arg2.getInventory();
      if (!this.inHotbar) {
         this.holdUse(arg, arg2);
      } else if (playerInventory.getSelectedSlot() != this.slot) {
         playerInventory.setSelectedSlot(this.slot);
      }

      if (!arg2.getMainHandItem().is(this.item)) {
         this.reset(arg);
      } else {
         if (arg2.isUsingItem()) {
            arg.gameMode.releaseUsingItem(arg2);
         }

         KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyUse));
         this.waits = 0;
         this.state = this.inHotbar ? DonateItemStage.RESTORE : DonateItemStage.SWAP_BACK;
      }
   }

   public void reset(Minecraft arg) {
      this.keys.release(arg);
      LocalPlayer player = arg.player;
      if (this.state != null && this.inHotbar && player != null) {
         Inventory playerInventory = player.getInventory();
         if (playerInventory.getSelectedSlot() == this.slot && this.slot != this.prevSlot) {
            playerInventory.setSelectedSlot(this.prevSlot);
         }
      }

      this.state = null;
   }

   private void restoreKeySlot(Minecraft arg, int i) {
      Inventory playerInventory = arg.player.getInventory();
      int i2 = playerInventory.getSelectedSlot();
      if (this.tickSlot >= 0 && i2 != this.tickSlot && i2 < arg.options.keyHotbarSlots.length) {
         Key obj = KeyBindingHelper.getBoundKeyOf(arg.options.keyHotbarSlots[i2]);
         if (obj.getType() == Type.KEYSYM && obj.getValue() == i) {
            playerInventory.setSelectedSlot(this.tickSlot);
         }
      }
   }

   private void holdUse(Minecraft arg, LocalPlayer arg2) {
      this.keys.hold(arg);
      if (arg2.isUsingItem()) {
         arg.gameMode.releaseUsingItem(arg2);
      }
   }

   private boolean canClick(LocalPlayer arg) {
      return SilentInventoryClicker.canClick(arg) && this.keys.idle(arg) && !arg.isUsingItem();
   }

   private int findSlot(LocalPlayer arg) {
      Inventory playerInventory = arg.getInventory();
      int i = playerInventory.getSelectedSlot();
      if (playerInventory.getItem(i).is(this.item)) {
         return i;
      } else {
         for (int i2 = 0; i2 < 36; i2++) {
            if (playerInventory.getItem(i2).is(this.item)) {
               return i2;
            }
         }

         return -1;
      }
   }
}
