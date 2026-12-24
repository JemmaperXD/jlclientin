package jldlc.modules.combat;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.FriendList;
import jldlc.internal.HitboxAimSampler;
import jldlc.internal.FallTrajectory;
import jldlc.internal.FallDistanceTracker;
import jldlc.internal.SilentRotationController;
import jldlc.internal.MaceAttackParams;
import jldlc.internal.MaceSwingPlan;
import jldlc.internal.MaceSmashPlanner;
import jldlc.internal.AimModel;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.InputHold;
import jldlc.internal.SilentInventoryClicker;
import jldlc.internal.ForwardKeyHold;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.AutoTool;
import jldlc.modules.player.FreeCam;
import jldlc.modules.player.ServerHelper;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.MaceItem;

public class AutoMace extends Module {
   private static final int STRIKE_COOLDOWN_TICKS = 10;
   private static final int kna = 1;
   private static final int knb = 3;
   private static final double knc = 0.05;
   private static final boolean knd = true;
   private static final int kne = 3;
   private static final Field missTimeField = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_1771",
      "I"
   );
   private static AutoMace instance;
   private final NumberSetting speedSetting = this.add(new NumberSetting("Скорость", 1.0, 0.3, 1.6, 0.05).percent());
   private final NumberSetting spreadSetting = this.add(new NumberSetting("Разброс", 0.6, 0.0, 0.9, 0.05).percent());
   private final NumberSetting distanceSetting = this.add(new NumberSetting("Дистанция", 3.0, 2.0, 3.0, 0.05).suffix("m"));
   private final NumberSetting minHeightSetting = this.add(
      new NumberSetting("Мин. высота удара", 3.0, 1.5, 40.0, 0.5).suffix("m")
   );
   private final NumberSetting maxHeightSetting = this.add(new NumberSetting("Макс. высота удара", 40.0, 2.0, 60.0, 0.5).suffix("m"));
   private final BoolSetting critsSetting = this.add(new BoolSetting("Криты", true));
   private final BoolSetting swapToMaceSetting = this.add(new BoolSetting("Свап на булаву", true));
   private final BoolSetting restoreSlotSetting = this.add(new BoolSetting("Вернуть слот", true));
   private final BoolSetting maceAfterChargeSetting = this.add(new BoolSetting("Булава после заряда", true));
   private final BoolSetting maceWhileFallingSetting = this.add(new BoolSetting("Булава в падении", false));
   private final BoolSetting playersSetting = this.add(new BoolSetting("Игроки", true));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Мобы", false));
   private final FallDistanceTracker fallTracker = new FallDistanceTracker();
   private final MaceSmashPlanner planner = new MaceSmashPlanner();
   private final SilentRotationController rotationController = new SilentRotationController();
   private final ForwardKeyHold forwardHold = new ForwardKeyHold();
   private final Random random = new Random();
   private MaceSwingPlan plan;
   private LivingEntity lastHitTarget;
   private int ticksSinceStrike = 10;
   private int savedHotbarSlot = -1;
   private int switchedSlot = -1;
   private int strikeCount;
   private String missReason = "-";
   private static final int SWAP_STATE_NONE = 0;
   private static final int SWAP_STATE_TO_MACE = 1;
   private static final int SWAP_STATE_BACK = 2;
   private static ItemStack windChargeStack;
   private final InputHold swapInputHold = new InputHold();
   private boolean hadWindChargeCooldown;
   private boolean maceSwapPending;
   private int maceSlot = -1;
   private int prevSelectedSlot = -1;
   private int swapState = 0;
   private boolean swapHoldActive;
   private boolean wasAirborne;
   private int groundTicks;
   private long chargeStart;
   private boolean fallSwapTriggered;
   private final InputHold combatSwapHold = new InputHold();
   private boolean combatSwapActive;
   private boolean wantsCombatSwap;
   private int combatMaceSlot = -1;
   private int combatPrevSlot = -1;
   private int combatSwapTicks;

   public AutoMace() {
      super("AutoMace", "Mace smash timed to your fall", Category.COMBAT);
      instance = this;
      this.restoreSlotSetting.visibleWhen(this.swapToMaceSetting::get);
      this.maceWhileFallingSetting.visibleWhen(this.swapToMaceSetting::get);
   }

   public static boolean busy() {
      return instance != null && instance.isEnabled() && (instance.plan != null || !instance.rotationController.idle());
   }

   public static boolean takesWindMace() {
      return instance != null && instance.isEnabled() && instance.maceAfterChargeSetting.get();
   }

   public static int strikes() {
      return instance == null ? 0 : instance.strikeCount;
   }

   public static String debug() {
      if (instance == null) {
         return "off";
      } else {
         MaceSwingPlan lpp2 = instance.plan;
         LocalPlayer player = Minecraft.getInstance().player;
         String text = player == null ? "" : String.format(Locale.ROOT, " view=%.1f/%.1f", instance.rotationController.serverYaw(player), instance.rotationController.serverPitch(player));
         return (
               lpp2 == null
                  ? "plan=none"
                  : "plan="
                     + lpp2.tick()
                     + (lpp2.crit() ? "c" : "")
                     + " target="
                     + lpp2.target().getId()
                     + String.format(Locale.ROOT, " aim=%.1f/%.1f", lpp2.yaw(), lpp2.pitch())
            )
            + text
            + " miss="
            + instance.missReason
            + " offset="
            + String.format(Locale.ROOT, "%.1f", instance.rotationController.offset())
            + " fall="
            + String.format(Locale.ROOT, "%.2f", instance.fallTracker.get())
            + " strikes="
            + instance.strikeCount;
      }
   }

   @Override
   protected void onEnable() {
      this.fallTracker.reset();
      this.plan = null;
      this.planner.forget();
      this.rotationController.reset();
      this.ticksSinceStrike = 10;
      this.savedHotbarSlot = -1;
      this.switchedSlot = -1;
      this.maceSwapPending = false;
      this.maceSlot = -1;
      this.swapState = 0;
      this.hadWindChargeCooldown = this.mc.player != null && windChargeOnCooldown(this.mc.player);
      this.fallSwapTriggered = false;
      this.combatMaceSlot = -1;
      this.wantsCombatSwap = false;
   }

   @Override
   protected void onDisable() {
      this.rotationController.end(this.mc.player);
      this.rotationController.reset();
      this.forwardHold.release(this.mc);
      this.plan = null;
      this.planner.forget();
      this.savedHotbarSlot = -1;
      if (this.swapHoldActive) {
         this.swapInputHold.release(this.mc);
         this.swapHoldActive = false;
      }

      this.maceSwapPending = false;
      this.maceSlot = -1;
      this.swapState = 0;
      if (this.mc.player != null) {
         this.restoreCombatSlot(this.mc, this.mc.player, true);
      }

      this.wantsCombatSwap = false;
      if (this.combatSwapActive) {
         this.combatSwapHold.release(this.mc);
         this.combatSwapActive = false;
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (this.swapState != 0 && !this.swapHoldActive) {
         this.swapInputHold.hold(arg);
         this.swapHoldActive = true;
      }

      if (this.wantsCombatSwap && !this.combatSwapActive && !this.swapHoldActive && player != null) {
         this.combatSwapHold.hold(arg);
         this.combatSwapActive = true;
         this.combatSwapTicks = 0;
      }

      this.rotationController.mode(true, player);
      this.rotationController.begin(player);
      if (this.ticksSinceStrike < 10) {
         this.ticksSinceStrike++;
      }

      MaceSwingPlan lpp2 = this.plan;
      if (lpp2 == null || lpp2.tick() > 1) {
         this.restoreSavedSlot(player);
      }

      if (lpp2 != null && this.canAct(arg, player)) {
         if (lpp2.crit() && lpp2.tick() <= 1) {
            this.forwardHold.hold(arg);
         } else {
            this.forwardHold.release(arg);
         }

         if (lpp2.tick() == 0) {
            this.strike(arg, player, lpp2);
         }
      } else {
         this.forwardHold.release(arg);
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      this.tickPlan(arg, player);
      this.tickCombatSwap(arg, player);
   }

   private void tickPlan(Minecraft arg, LocalPlayer arg2) {
      this.tickWindChargeSwap(arg, arg2);
      this.rotationController.end(arg2);
      this.rotationController.newTick(arg2);
      this.fallTracker.update(arg2);
      if (arg2.onGround()) {
         this.fallSwapTriggered = false;
      }

      this.rotationController.use(AimModel.profile1(), this.speedSetting.get());
      if (!this.canAct(arg, arg2)) {
         this.plan = null;
         this.planner.forget();
         if (!arg2.isAlive()) {
            this.rotationController.forget();
         } else {
            this.aimHome(arg, arg2);
         }
      } else {
         double d = this.attackRange(arg2);
         MaceAttackParams lpc2 = new MaceAttackParams(
            d,
            this.critsSetting.get(),
            ForwardKeyHold.serverSprinting(arg2),
            true,
            this.spreadSetting.get(),
            this.rotationController.serverYaw(arg2),
            this.rotationController.serverPitch(arg2),
            this.rotationController.maxTurn(),
            this.minHeightSetting.get(),
            Math.max(this.maxHeightSetting.get(), this.minHeightSetting.get() + 0.5)
         );
         this.plan = this.planner.plan(arg2, arg.level, this.fallTracker.get(), this.collectTargets(arg, arg2, d), this::targetHurtTime, lpc2);
         this.trySwapWhileFalling(arg2);
         if (this.plan == null) {
            this.aimHome(arg, arg2);
         } else {
            AABB box2 = this.plan.tick() <= 3 ? this.plan.box() : this.plan.target().getBoundingBox();
            if (!this.rotationController.approach(arg, arg2, this.plan, box2)) {
               this.aimHome(arg, arg2);
            }
         }
      }
   }

   private void tickCombatSwap(Minecraft arg, LocalPlayer arg2) {
      if (arg2 != null) {
         if (this.combatSwapActive) {
            this.combatSwapTicks++;
         }

         if (this.combatMaceSlot >= 0 && (this.plan == null || this.plan.tick() > 1 || this.combatSwapTicks > 8 || !arg2.isAlive())) {
            this.restoreCombatSlot(arg, arg2, false);
         }

         boolean flag = this.combatMaceSlot < 0
            && this.swapToMaceSetting.get()
            && this.plan != null
            && this.plan.tick() <= 2
            && arg2.isAlive()
            && this.maceHotbarSlot(arg2) < 0
            && findMaceSlot(arg2) >= 0
            && this.swapState == 0;
         this.wantsCombatSwap = flag;
         if (this.combatSwapActive && this.combatMaceSlot < 0 && (!flag || this.combatSwapTicks > 8)) {
            this.combatSwapHold.release(arg);
            this.combatSwapActive = false;
         }
      }
   }

   private void restoreCombatSlot(Minecraft arg, LocalPlayer arg2, boolean bl) {
      if (this.combatMaceSlot >= 0) {
         Inventory playerInventory = arg2.getInventory();
         if (arg2.isAlive() && isMace(playerInventory.getItem(this.combatPrevSlot)) && SilentInventoryClicker.canClick(arg2) && arg.screen == null && (bl || InputHold.serverIdle(arg2))) {
            SilentInventoryClicker.swap(arg, this.combatMaceSlot, this.combatPrevSlot);
         }

         this.combatMaceSlot = -1;
         this.combatPrevSlot = -1;
      }
   }

   private static int findMaceSlot(LocalPlayer arg) {
      Inventory playerInventory = arg.getInventory();

      for (int i = 9; i < 36; i++) {
         if (isMace(playerInventory.getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private static boolean windChargeOnCooldown(LocalPlayer arg) {
      if (windChargeStack == null) {
         windChargeStack = new ItemStack(Items.WIND_CHARGE);
      }

      return arg.getCooldowns().isOnCooldown(windChargeStack);
   }

   private void tickWindChargeSwap(Minecraft arg, LocalPlayer arg2) {
      if (this.swapHoldActive) {
         if (arg2.isAlive() && SilentInventoryClicker.canClick(arg2) && InputHold.serverIdle(arg2) && arg.screen == null) {
            Inventory playerInventory = arg2.getInventory();
            if (this.swapState == 1 && isMace(playerInventory.getItem(this.maceSlot))) {
               SilentInventoryClicker.swap(arg, this.maceSlot, this.prevSelectedSlot);
            } else if (this.swapState == 2 && isMace(playerInventory.getItem(this.prevSelectedSlot))) {
               SilentInventoryClicker.swap(arg, this.maceSlot, this.prevSelectedSlot);
               this.maceSlot = -1;
            } else {
               this.maceSlot = -1;
            }
         } else if (this.swapState == 1) {
            this.maceSlot = -1;
         }

         this.swapInputHold.release(arg);
         this.swapHoldActive = false;
         this.swapState = 0;
      }

      boolean flag3 = windChargeOnCooldown(arg2);
      if (flag3 && !this.hadWindChargeCooldown && this.maceAfterChargeSetting.get() && arg2.isAlive()) {
         this.chargeStart = System.currentTimeMillis();
         this.wasAirborne = !arg2.onGround();
         this.groundTicks = 0;
         if (this.maceSlot < 0) {
            this.maceSwapPending = true;
         }
      }

      this.hadWindChargeCooldown = flag3;
      if ((this.maceAfterChargeSetting.get() || this.maceWhileFallingSetting.get()) && arg2.isAlive()) {
         if (this.maceSwapPending && this.swapState == 0 && !ServerHelper.busy() && !KeyPearl.busy() && arg.screen == null && SilentInventoryClicker.canClick(arg2)) {
            this.maceSwapPending = false;
            this.equipMace(arg2);
         } else if (this.maceSlot >= 0 && this.swapState == 0) {
            if (!arg2.onGround()) {
               this.wasAirborne = true;
               this.groundTicks = 0;
            } else {
               this.groundTicks++;
            }

            long l = System.currentTimeMillis() - this.chargeStart;
            boolean flag = this.wasAirborne && this.groundTicks >= 2;
            boolean flag2 = !this.wasAirborne && l > 1500L;
            if ((flag || flag2 || l > 8000L) && arg2.onGround() && this.plan == null) {
               this.restoreAfterCharge(arg2);
            }
         }
      } else {
         this.maceSwapPending = false;
         if (!arg2.isAlive()) {
            this.maceSlot = -1;
         }
      }
   }

   private void trySwapWhileFalling(LocalPlayer arg) {
      if (this.maceWhileFallingSetting.get()
         && this.swapToMaceSetting.get()
         && !this.fallSwapTriggered
         && !arg.onGround()
         && this.maceSlot < 0
         && !this.maceSwapPending
         && this.swapState == 0
         && !(arg.getDeltaMovement().y >= 0.0)
         && !(this.fallTracker.get() < this.minHeightSetting.get())) {
         this.fallSwapTriggered = true;
         if (!isMace(arg.getMainHandItem())) {
            this.chargeStart = System.currentTimeMillis();
            this.wasAirborne = true;
            this.groundTicks = 0;
            if (this.maceHotbarSlot(arg) < 0 && !SilentInventoryClicker.canClick(arg)) {
               this.maceSwapPending = true;
            } else {
               this.equipMace(arg);
            }
         }
      }
   }

   private void equipMace(LocalPlayer arg) {
      Inventory playerInventory = arg.getInventory();
      int i = playerInventory.getSelectedSlot();
      if (!isMace(playerInventory.getItem(i))) {
         for (int i2 = 0; i2 < 36; i2++) {
            if (isMace(playerInventory.getItem(i2))) {
               if (i2 < 9) {
                  this.maceSlot = i2;
                  this.prevSelectedSlot = i;
                  playerInventory.setSelectedSlot(i2);
               } else {
                  this.maceSlot = i2;
                  this.prevSelectedSlot = i;
                  this.swapState = 1;
               }

               return;
            }
         }
      }
   }

   private void restoreAfterCharge(LocalPlayer arg) {
      Inventory playerInventory = arg.getInventory();
      if (this.maceSlot < 9) {
         if (playerInventory.getSelectedSlot() == this.maceSlot && this.prevSelectedSlot >= 0) {
            playerInventory.setSelectedSlot(this.prevSelectedSlot);
         }

         this.maceSlot = -1;
      } else {
         if (isMace(playerInventory.getItem(this.prevSelectedSlot)) && SilentInventoryClicker.canClick(arg)) {
            this.swapState = 2;
         } else {
            this.maceSlot = -1;
         }
      }
   }

   private void strike(Minecraft arg, LocalPlayer arg2, MaceSwingPlan arg3) {
      Inventory playerInventory = arg2.getInventory();
      int i = this.maceHotbarSlot(arg2);
      if (i < 0) {
         int i2 = this.swapToMaceSetting.get() ? findMaceSlot(arg2) : -1;
         if (i2 < 0 || !this.combatSwapActive || !SilentInventoryClicker.canClick(arg2) || !InputHold.serverIdle(arg2)) {
            this.missReason = "swap";
            return;
         }

         int i3 = playerInventory.getSelectedSlot();
         SilentInventoryClicker.swap(arg, i2, i3);
         this.combatMaceSlot = i2;
         this.combatPrevSlot = i3;
         i = i3;
      }

      int i4 = playerInventory.getSelectedSlot();
      if (i != i4) {
         playerInventory.setSelectedSlot(i);
         this.switchedSlot = i;
         if (this.restoreSlotSetting.get() && this.savedHotbarSlot < 0) {
            this.savedHotbarSlot = i4;
         }
      }

      arg.gameRenderer.pick(1.0F);
      if (!crosshairOnTarget(arg, arg3)) {
         Vec3 vec2 = this.planner.aimNow(arg.level, arg2, arg3.target(), this.attackRange(arg2));
         if (vec2 == null) {
            vec2 = arg3.aim();
         }

         Vec3 vec = arg2.getEyePosition();
         this.rotationController.snap(arg, arg2, HitboxAimSampler.yaw(vec, vec2), HitboxAimSampler.pitch(vec, vec2));
         arg.gameRenderer.pick(1.0F);
      }

      this.missReason = !crosshairOnTarget(arg, arg3)
         ? "aim"
         : (
            !canAttack(arg, arg2)
               ? "charge"
               : (!(this.fallTracker.get() <= this.planner.path().threshold()) && !arg2.onGround() ? "-" : "fall")
         );
      if ("-".equals(this.missReason)) {
         KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyAttack));
         this.rotationController.hit(1 + this.random.nextInt(3));
         this.fallTracker.landed();
         this.lastHitTarget = arg3.target();
         this.ticksSinceStrike = 0;
         this.strikeCount++;
         this.plan = null;
         this.planner.hit();
         this.forwardHold.release(arg);
      }
   }

   private static boolean crosshairOnTarget(Minecraft arg, MaceSwingPlan arg2) {
      return arg.hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() == arg2.target();
   }

   private void aimHome(Minecraft arg, LocalPlayer arg2) {
      this.rotationController.home(arg, arg2);
   }

   private void restoreSavedSlot(LocalPlayer arg) {
      if (this.savedHotbarSlot >= 0) {
         Inventory playerInventory = arg.getInventory();
         if (playerInventory.getSelectedSlot() == this.switchedSlot) {
            playerInventory.setSelectedSlot(this.savedHotbarSlot);
         }

         this.savedHotbarSlot = -1;
         this.switchedSlot = -1;
      }
   }

   private int targetHurtTime(LivingEntity arg) {
      int i = arg == this.lastHitTarget ? 10 - this.ticksSinceStrike - 1 : 0;
      return Math.max(arg.hurtTime, i);
   }

   private boolean canAct(Minecraft arg, LocalPlayer arg2) {
      return arg.screen == null
         && arg2.isAlive()
         && !arg2.isSpectator()
         && !arg2.isUsingItem()
         && !arg2.isHandsBusy()
         && !FreeCam.active()
         && !ServerHelper.busy()
         && !KeyPearl.busy()
         && !AutoTool.busy()
         && (arg.gameMode == null || !arg.gameMode.isDestroying())
         && (this.maceHotbarSlot(arg2) >= 0 || this.combatMaceSlot >= 0 || this.swapToMaceSetting.get() && findMaceSlot(arg2) >= 0)
         && FallTrajectory.environment(arg2, arg.level);
   }

   private int maceHotbarSlot(LocalPlayer arg) {
      Inventory playerInventory = arg.getInventory();
      if (isMace(arg.getMainHandItem())) {
         return playerInventory.getSelectedSlot();
      } else if (!this.swapToMaceSetting.get()) {
         return -1;
      } else {
         for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            if (isMace(playerInventory.getItem(i))) {
               return i;
            }
         }

         return -1;
      }
   }

   private static boolean isMace(ItemStack arg) {
      return arg.is(Items.MACE) || arg.getItem() instanceof MaceItem;
   }

   private double attackRange(LocalPlayer arg) {
      int i = this.maceHotbarSlot(arg);
      if (i < 0 && this.swapToMaceSetting.get()) {
         i = findMaceSlot(arg);
      }

      ItemStack stack = i >= 0 ? arg.getInventory().getItem(i) : arg.getMainHandItem();
      AttackRange attackRangeComponent = (AttackRange)stack.get(DataComponents.ATTACK_RANGE);
      double d = attackRangeComponent != null ? attackRangeComponent.effectiveMaxRange(arg) : arg.entityInteractionRange();
      return Math.min(this.distanceSetting.get(), d) - 0.05;
   }

   private List<LivingEntity> collectTargets(Minecraft arg, LocalPlayer arg2, double d) {
      double d2 = Math.max(4.0, Math.abs(Math.min(0.0, arg2.getDeltaMovement().y)) * 16.0 + 8.0);
      AABB box = arg2.getBoundingBox().expandTowards(0.0, -d2, 0.0).inflate(d + 2.5);
      ArrayList list = new ArrayList();

      for (Entity entity : arg.level.getEntities(arg2, box, arg2x -> this.isValidTarget(arg2, arg2x))) {
         list.add((LivingEntity)entity);
      }

      return list;
   }

   private boolean isValidTarget(LocalPlayer arg, Entity arg2) {
      if (!(arg2 != arg && arg2 instanceof LivingEntity living) || !living.isAlive() || !arg2.isAttackable()) {
         return false;
      } else {
         return arg2 instanceof Player player ? this.playersSetting.get() && !player.isSpectator() && !FriendList.protects(player) : this.mobsSetting.get() && arg2 instanceof Mob;
      }
   }

   private static boolean canAttack(Minecraft arg, LocalPlayer arg2) {
      if (MappedFieldAccess.getInt(missTimeField, arg, 0) > 0) {
         return false;
      } else {
         ItemStack stack = arg2.getMainHandItem();
         if (arg2.cannotAttackWithItem(stack, 0)) {
            return false;
         } else {
            AttackRange attackRangeComponent = (AttackRange)stack.get(DataComponents.ATTACK_RANGE);
            return attackRangeComponent == null || attackRangeComponent.isInRange(arg2, arg.hitResult.getLocation());
         }
      }
   }
}
