package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.InputHold;
import jldlc.internal.KeyCodes;
import jldlc.internal.SilentInventoryClicker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.combat.AutoTotem;
import jldlc.modules.combat.KeyPearl;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Holder;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult.Type;
import com.mojang.blaze3d.platform.InputConstants.Key;

public class AutoTool extends Module {
   private static final int nup = -1;
   private static final int nuq = -2;
   private static final int nur = -3;
   private static final int nus = 20;
   private static final int nut = 20;
   private static final int nuu = 10;
   private static final float nuv = 0.01F;
   private static final float nuw = 0.3F;
   private final BoolSetting fromInventory = this.add(new BoolSetting("Из инвентаря", true));
   private final BoolSetting returnTool = this.add(new BoolSetting("Возвращать", true));
   private final NumberSetting returnDelayTicks = this.add(
      new NumberSetting("Задержка возврата", 4.0, 0.0, 20.0, 1.0).suffix("ticks")
   );
   private final BoolSetting saveDurability = this.add(new BoolSetting("Беречь прочность", true));
   private static AutoTool INSTANCE;
   private final InputHold inputHold = new InputHold();
   private LocalPlayer player;
   private int savedSlot = -1;
   private int expectedSlot = -1;
   private int storedSlot = -1;
   private ItemStack storedStack = ItemStack.EMPTY;
   private boolean manualSwitch;
   private int noTargetTicks;
   private int pendingSlot = -1;
   private boolean attackSuppressed;
   private boolean replayClick;
   private int waitTicks;
   private int cooldownTicks;

   public AutoTool() {
      super(
         "AutoTool",
         "Takes the best tool while you mine",
         Category.PLAYER
      );
      this.returnDelayTicks.activeWhen(this.returnTool::get);
      INSTANCE = this;
   }

   public static boolean busy() {
      return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.savedSlot >= 0;
   }

   @Override
   protected void onEnable() {
      this.player = null;
      this.reset();
      this.cooldownTicks = 0;
   }

   @Override
   protected void onDisable() {
      this.resetAttempt();
      LocalPlayer player = this.mc.player;
      if (player != null && player == this.player && this.storedSlot >= 0 && SilentInventoryClicker.canClick(player) && this.safeToClick(player)) {
         this.swapBack(player.getInventory());
      }

      this.reset();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != this.player) {
         this.player = player;
         this.reset();
      }

      if (this.cooldownTicks > 0) {
         this.cooldownTicks--;
      }

      if (AncientFarmerModule.busy()) {
         this.resetAttempt();
      } else {
         Inventory playerInventory = player.getInventory();
         if (this.expectedSlot >= 0 && playerInventory.getSelectedSlot() != this.expectedSlot) {
            this.manualSwitch = true;
         }

         BlockState state = this.targetBlock(player);
         this.noTargetTicks = state != null ? 0 : Math.min(this.noTargetTicks + 1, 1000);
         if (player.isAlive() && !player.isSpectator()) {
            int i = this.decideAction(player, state);
            if (i == -1) {
               this.resetAttempt();
            } else if (i == -3) {
               this.reset();
            } else if (i < 9 && i >= 0) {
               this.resetAttempt();
               this.selectSlot(playerInventory, i);
            } else if (i != -2 || this.storedSlot >= 0 && this.stillStored(playerInventory)) {
               if (this.cooldownTicks > 0 || !SilentInventoryClicker.canClick(player) || ServerHelper.busy() || KeyPearl.busy() || AutoTotem.busy()) {
                  this.resetAttempt();
               } else if (this.safeToClick(player)) {
                  this.resetAttempt();
                  this.takeTool(player, i);
               } else if (steppingUp(player)) {
                  this.resetAttempt();
               } else if (++this.waitTicks > 20) {
                  this.resetAttempt();
                  this.cooldownTicks = 20;
               } else {
                  this.suppressAttack(player);
                  this.pendingSlot = i;
               }
            } else {
               this.swapBack(playerInventory);
            }
         } else {
            this.reset();
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (this.pendingSlot != -1) {
         LocalPlayer player = arg.player;
         if (SilentInventoryClicker.canClick(player) && this.safeToClick(player) && !ServerHelper.busy() && !KeyPearl.busy()) {
            int i = this.pendingSlot;
            this.takeTool(player, i);
            this.resetAttempt();
         } else {
            this.restoreAttack();
         }
      }
   }

   private int decideAction(LocalPlayer arg, BlockState arg2) {
      if (arg2 != null) {
         if (this.manualSwitch) {
            return -1;
         } else {
            boolean flag2 = this.fromInventory.get() && (this.safeToClick(arg) || !steppingUp(arg));
            return this.findBestTool(arg, arg2, flag2);
         }
      } else if (this.savedSlot >= 0 && !arg.isUsingItem()) {
         HitResult hit = this.mc.hitResult;
         boolean flag = hit != null && hit.getType() == Type.ENTITY;
         if (!flag && this.noTargetTicks <= this.returnDelayTicks.getInt()) {
            return -1;
         } else {
            return this.returnTool.get() ? -2 : -3;
         }
      } else {
         return -1;
      }
   }

   private BlockState targetBlock(LocalPlayer arg) {
      if (this.mc.screen == null
         && this.mc.level != null
         && !arg.isCreative()
         && !arg.isSpectator()
         && !arg.isUsingItem()
         && this.mc.options.keyAttack.isDown()) {
         this.mc.gameRenderer.pick(1.0F);
         if (this.mc.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = this.mc.level.getBlockState(pos);
            return !state.isAir() && !(state.getDestroySpeed(this.mc.level, pos) <= 0.0F) ? state : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private int findBestTool(LocalPlayer arg, BlockState arg2, boolean bl) {
      Inventory playerInventory = arg.getInventory();
      int i = playerInventory.getSelectedSlot();
      float f = this.toolScore(playerInventory.getItem(i), arg2);
      int i2 = -1;

      for (int i3 = 0; i3 < 9; i3++) {
         if (i3 != i) {
            float f2 = this.toolScore(playerInventory.getItem(i3), arg2);
            if (f2 > f + 0.01F) {
               f = f2;
               i2 = i3;
            }
         }
      }

      if (bl) {
         for (int i4 = 9; i4 < 36; i4++) {
            float f3 = this.toolScore(playerInventory.getItem(i4), arg2);
            if (f3 > f + 0.01F && f3 > 1.0F) {
               f = f3;
               i2 = i4;
            }
         }
      }

      return i2;
   }

   private float toolScore(ItemStack arg, BlockState arg2) {
      if (this.saveDurability.get() && arg.isDamageableItem() && arg.getMaxDamage() - arg.getDamageValue() <= 10) {
         return -1.0F;
      } else {
         float f = arg.getDestroySpeed(arg2);
         if (f > 1.0F) {
            int i = efficiencyLevel(arg);
            if (i > 0) {
               f += i * i + 1;
            }
         }

         return arg2.requiresCorrectToolForDrops() && !arg.isCorrectToolForDrops(arg2) ? f * 0.3F : f;
      }
   }

   private static int efficiencyLevel(ItemStack arg) {
      for (Entry entry : arg.getEnchantments().entrySet()) {
         if (((Holder)entry.getKey()).is(Enchantments.EFFICIENCY)) {
            return entry.getIntValue();
         }
      }

      return 0;
   }

   private void takeTool(LocalPlayer arg, int i) {
      Inventory playerInventory = arg.getInventory();
      if (i == -2) {
         this.swapBack(playerInventory);
      } else {
         if (this.savedSlot < 0) {
            this.savedSlot = playerInventory.getSelectedSlot();
         }

         if (this.storedSlot >= 0 && this.stillStored(playerInventory)) {
            SilentInventoryClicker.click(this.mc, this.storedSlot, this.savedSlot);
            if (i == this.storedSlot) {
               this.storedSlot = -1;
               this.storedStack = ItemStack.EMPTY;
               SilentInventoryClicker.close(this.mc);
               this.selectSlot(playerInventory, this.savedSlot);
               return;
            }
         }

         this.storedStack = playerInventory.getItem(this.savedSlot).copy();
         SilentInventoryClicker.click(this.mc, i, this.savedSlot);
         this.storedSlot = i;
         SilentInventoryClicker.close(this.mc);
         this.selectSlot(playerInventory, this.savedSlot);
      }
   }

   private void swapBack(Inventory arg) {
      if (this.storedSlot >= 0 && this.stillStored(arg)) {
         SilentInventoryClicker.swap(this.mc, this.storedSlot, this.savedSlot);
      }

      if (!this.manualSwitch && this.savedSlot >= 0 && arg.getSelectedSlot() == this.expectedSlot && this.expectedSlot != this.savedSlot) {
         arg.setSelectedSlot(this.savedSlot);
      }

      this.reset();
   }

   private void selectSlot(Inventory arg, int i) {
      if (this.savedSlot < 0) {
         this.savedSlot = arg.getSelectedSlot();
      }

      if (arg.getSelectedSlot() != i) {
         arg.setSelectedSlot(i);
      }

      this.expectedSlot = i;
   }

   private boolean stillStored(Inventory arg) {
      return ItemStack.isSameItemSameComponents(arg.getItem(this.storedSlot), this.storedStack);
   }

   private void suppressAttack(LocalPlayer arg) {
      this.inputHold.hold(this.mc);
      KeyMapping keyBinding = this.mc.options.keyAttack;

      while (keyBinding.consumeClick()) {
         this.replayClick = true;
      }

      keyBinding.setDown(false);
      this.attackSuppressed = true;
      if (arg.isUsingItem()) {
         this.mc.gameMode.releaseUsingItem(arg);
      }
   }

   private void restoreAttack() {
      if (this.attackSuppressed) {
         this.attackSuppressed = false;
         if (this.mc.options != null && this.mc.getWindow() != null) {
            KeyMapping keyBinding = this.mc.options.keyAttack;
            keyBinding.setDown(KeyCodes.isPhysicallyDown(this.mc, keyBinding));
            if (this.replayClick) {
               Key obj = KeyBindingHelper.getBoundKeyOf(keyBinding);
               if (!obj.equals(InputConstants.UNKNOWN)) {
                  KeyMapping.click(obj);
               }
            }
         }
      }

      this.replayClick = false;
   }

   private void resetAttempt() {
      if (this.inputHold.isHeld()) {
         this.inputHold.release(this.mc);
      }

      this.restoreAttack();
      this.pendingSlot = -1;
      this.waitTicks = 0;
   }

   private void reset() {
      this.resetAttempt();
      this.savedSlot = -1;
      this.expectedSlot = -1;
      this.storedSlot = -1;
      this.storedStack = ItemStack.EMPTY;
      this.manualSwitch = false;
   }

   private boolean safeToClick(LocalPlayer arg) {
      return InputHold.serverIdle(arg) && !arg.isUsingItem() && (this.mc.gameMode == null || !this.mc.gameMode.isDestroying());
   }

   private static boolean steppingUp(LocalPlayer arg) {
      boolean flag = arg.isShiftKeyDown() || InputHold.lastSent(arg).shift();
      if (flag && arg.onGround()) {
         AABB box = arg.getBoundingBox();
         Vec3 vec = arg.getDeltaMovement();
         double d = arg.maxUpStep();
         AABB box2 = new AABB(
            box.minX + vec.x + 1.0E-7,
            box.minY - d - 1.0E-7,
            box.minZ + vec.z + 1.0E-7,
            box.maxX + vec.x - 1.0E-7,
            box.minY,
            box.maxZ + vec.z - 1.0E-7
         );
         return arg.level().noCollision(arg, box2);
      } else {
         return false;
      }
   }
}
