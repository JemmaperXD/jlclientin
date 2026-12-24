package jldlc.modules.combat;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.InputHold;
import jldlc.internal.SilentInventoryClicker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.ServerHelper;
import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;

public class AutoTotem extends Module {
   private static final int HISTORY_SIZE = 20;
   private static final int MAX_WAIT_TICKS = 8;
   private static final int krg = 1;
   private static final int krh = 10;
   private static final float HP_HYSTERESIS = 0.5F;
   private static AutoTotem instance;
   private final NumberSetting healthThresholdSetting = this.add(
      new NumberSetting("Порог здоровья", 6.0, 1.0, 20.0, 0.5).suffix("HP")
   );
   private final BoolSetting returnItemSetting = this.add(new BoolSetting("Возвращать предмет", true));
   private final BoolSetting plainTotemsFirstSetting = this.add(new BoolSetting("Сначала обычные тотемы", true));
   private final BoolSetting notWhileEatingSetting = this.add(new BoolSetting("Не во время еды", false));
   private final BoolSetting smartSwapSetting = this.add(new BoolSetting("Умное перемещение", true));
   private final InputHold inputHold = new InputHold();
   private final float[] healthHistory = new float[20];
   private LocalPlayer lastPlayer;
   private boolean needTotem;
   private ItemStack savedOffhandStack = ItemStack.EMPTY;
   private int savedSlot = -1;
   private boolean swapPending;
   private int waitTicks;
   private int cooldownTicks = 1;

   public AutoTotem() {
      super("AutoTotem", "Keeps a totem in the offhand", Category.COMBAT);
      instance = this;
   }

   public static boolean busy() {
      return instance != null && instance.swapPending;
   }

   public static boolean needsTotem() {
      return instance != null && instance.isEnabled() && instance.needTotem;
   }

   @Override
   protected void onEnable() {
      this.lastPlayer = null;
      this.needTotem = false;
      this.clearSavedItem();
      this.swapPending = false;
      this.waitTicks = 0;
      this.cooldownTicks = 1;
   }

   @Override
   protected void onDisable() {
      this.releaseHold();
      this.needTotem = false;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != this.lastPlayer) {
         this.onPlayerChanged(player);
      }

      this.recordHealth(player);
      if (this.cooldownTicks < 1) {
         this.cooldownTicks++;
      }

      if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
         this.releaseHold();
      } else if (this.notWhileEatingSetting.get() && isEating(player)) {
         this.releaseHold();
      } else {
         Boolean bool = this.checkNeedTotem(player);
         if (bool != null) {
            this.needTotem = bool;
         }

         int i = this.findSlot(player);
         if (i < 0 || this.cooldownTicks < 1 || !canUseInventory(arg, player) || this.blockedByOtherModule()) {
            this.releaseHold();
         } else if (playerIdle(player)) {
            this.swapToOffhand(arg, player, i);
         } else if (++this.waitTicks > 8) {
            this.releaseHold();
            this.cooldownTicks = -10;
         } else {
            this.inputHold.hold(arg);
            if (player.isUsingItem()) {
               arg.gameMode.releaseUsingItem(player);
            }

            this.swapPending = true;
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (this.swapPending) {
         LocalPlayer player = arg.player;
         int i = this.findSlot(player);
         if (i >= 0 && canUseInventory(arg, player)) {
            if (playerIdle(player) && !this.blockedByOtherModule()) {
               this.swapToOffhand(arg, player, i);
            }
         } else {
            this.releaseHold();
         }
      }
   }

   private boolean blockedByOtherModule() {
      return !this.needTotem && (ServerHelper.busy() || KeyPearl.busy());
   }

   private void onPlayerChanged(LocalPlayer arg) {
      boolean flag = this.lastPlayer != null && this.lastPlayer.isAlive();
      this.lastPlayer = arg;
      Arrays.fill(this.healthHistory, effectiveHealth(arg));
      if (!flag) {
         this.needTotem = false;
         this.clearSavedItem();
      }

      this.releaseHold();
      this.cooldownTicks = 1;
   }

   private void recordHealth(LocalPlayer arg) {
      System.arraycopy(this.healthHistory, 0, this.healthHistory, 1, 19);
      this.healthHistory[0] = effectiveHealth(arg);
   }

   private static float effectiveHealth(LocalPlayer arg) {
      float f = arg.hasEffect(MobEffects.ABSORPTION) ? arg.getAbsorptionAmount() : 0.0F;
      return arg.getHealth() + f;
   }

   private Boolean checkNeedTotem(LocalPlayer arg) {
      if (arg.getCooldowns().isOnCooldown(Items.TOTEM_OF_UNDYING.getDefaultInstance())) {
         return Boolean.FALSE;
      } else {
         if (this.smartSwapSetting.get() && isEating(arg) && arg.getUseItem().getUseDuration(arg) > 5) {
            int i = arg.getUseItemRemainingTicks();
            if (i < 10) {
               return null;
            }

            float f = this.healthHistory[19] - this.healthHistory[0];
            if (i < 30 && f / 20.0F * i < this.healthHistory[0]) {
               return null;
            }
         }

         float f2 = (float)this.healthThresholdSetting.get();
         if (this.healthHistory[0] <= f2) {
            return Boolean.TRUE;
         } else {
            return this.healthHistory[0] >= f2 + 0.5F ? Boolean.FALSE : null;
         }
      }
   }

   private static boolean isEating(LocalPlayer arg) {
      ItemStack stack = arg.getUseItem();
      return arg.isUsingItem() && !stack.isEmpty() && stack.get(DataComponents.FOOD) != null;
   }

   private int findSlot(LocalPlayer arg) {
      return this.needTotem ? this.findTotemSlot(arg) : this.findSavedSlot(arg);
   }

   private int findTotemSlot(LocalPlayer arg) {
      ItemStack stack = arg.getOffhandItem();
      boolean flag = this.plainTotemsFirstSetting.get();
      boolean flag2 = stack.is(Items.TOTEM_OF_UNDYING);
      if (!flag2 || flag && stack.hasFoil()) {
         int i = flag ? findInventorySlot(arg, argx -> argx.is(Items.TOTEM_OF_UNDYING) && !argx.hasFoil()) : -1;
         if (i < 0 && !flag2) {
            i = findInventorySlot(arg, argx -> argx.is(Items.TOTEM_OF_UNDYING));
         }

         return i;
      } else {
         return -1;
      }
   }

   private int findSavedSlot(LocalPlayer arg) {
      if (this.savedOffhandStack.isEmpty()) {
         return -1;
      } else {
         ItemStack stack = arg.getOffhandItem();
         if (this.returnItemSetting.get() && (stack.isEmpty() || stack.is(Items.TOTEM_OF_UNDYING))) {
            Inventory playerInventory = arg.getInventory();
            if (this.savedSlot >= 0 && ItemStack.isSameItemSameComponents(playerInventory.getItem(this.savedSlot), this.savedOffhandStack)) {
               return this.savedSlot;
            } else {
               int i = findInventorySlot(arg, argx -> ItemStack.isSameItemSameComponents(argx, this.savedOffhandStack));
               if (i < 0) {
                  i = findInventorySlot(arg, argx -> argx.is(this.savedOffhandStack.getItem()));
               }

               if (i < 0) {
                  this.clearSavedItem();
               }

               return i;
            }
         } else {
            this.clearSavedItem();
            return -1;
         }
      }
   }

   private void swapToOffhand(Minecraft arg, LocalPlayer arg2, int i) {
      ItemStack stack = arg2.getOffhandItem();
      if (!this.needTotem) {
         this.clearSavedItem();
      } else if (this.returnItemSetting.get() && this.savedOffhandStack.isEmpty() && !stack.isEmpty() && !stack.is(Items.TOTEM_OF_UNDYING)) {
         this.savedOffhandStack = stack.copy();
         this.savedSlot = i;
      }

      AbstractContainerMenu handler = arg2.containerMenu;
      int i2 = SilentInventoryClicker.slotId(handler, arg2.getInventory(), i);
      if (i2 >= 0) {
         arg.gameMode.handleInventoryMouseClick(handler.containerId, i2, 40, ClickType.SWAP, arg2);
         if (handler == arg2.inventoryMenu) {
            SilentInventoryClicker.close(arg);
         }
      }

      this.cooldownTicks = 0;
      this.releaseHold();
   }

   private void releaseHold() {
      if (this.swapPending || this.inputHold.isHeld()) {
         this.inputHold.release(this.mc);
      }

      this.swapPending = false;
      this.waitTicks = 0;
   }

   private void clearSavedItem() {
      this.savedOffhandStack = ItemStack.EMPTY;
      this.savedSlot = -1;
   }

   private static boolean canUseInventory(Minecraft arg, LocalPlayer arg2) {
      AbstractContainerMenu handler = arg2.containerMenu;
      return handler != null && handler.getCarried().isEmpty()
         ? handler == arg2.inventoryMenu || arg.screen instanceof AbstractContainerScreen handledScreen && handledScreen.getMenu() == handler
         : false;
   }

   private static boolean playerIdle(LocalPlayer arg) {
      return InputHold.serverIdle(arg) && !arg.isUsingItem();
   }

   private static int findInventorySlot(LocalPlayer arg, Predicate<ItemStack> predicate) {
      Inventory playerInventory = arg.getInventory();
      int i = playerInventory.getSelectedSlot();

      for (int i2 = 9; i2 < 36; i2++) {
         if (predicate.test(playerInventory.getItem(i2))) {
            return i2;
         }
      }

      for (int i3 = 0; i3 < 9; i3++) {
         if (i3 != i && predicate.test(playerInventory.getItem(i3))) {
            return i3;
         }
      }

      return predicate.test(playerInventory.getItem(i)) ? i : -1;
   }
}
