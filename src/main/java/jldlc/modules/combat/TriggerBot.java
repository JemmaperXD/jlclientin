package jldlc.modules.combat;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.FriendList;
import jldlc.internal.PlayerFallPredictor;
import jldlc.internal.TrajectoryPredictor;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.ForwardKeyHold;
import jldlc.internal.SwingPacketCounter;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.movement.NoJumpDelay;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.AutoTool;
import jldlc.modules.player.ServerHelper;
import java.lang.reflect.Field;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.HitResult.Type;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class TriggerBot extends Module {
   private final EnumSetting critMode = this.add(
      new EnumSetting(
         "Crits", "Smart", "Smart", "Off"
      )
   );
   private final BoolSetting predict = this.add(new BoolSetting("Predict", true));
   private final BoolSetting sprintReset = this.add(new BoolSetting("Sprint reset", true));
   private final BoolSetting maceSmash = this.add(new BoolSetting("MaceSmash", true));
   private final NumberSetting reactionMillis = this.add(
      new NumberSetting("Reaction", 0.0, 0.0, 500.0, 10.0).suffix("ms")
   );
   private final NumberSetting delayTicks = this.add(
      new NumberSetting("Delay", 0.0, 0.0, 10.0, 1.0).suffix("ticks")
   );
   private final NumberSetting distance = this.add(new NumberSetting("Distance", 3.0, 2.5, 3.0, 0.05));
   private final BoolSetting players = this.add(new BoolSetting("Players", true));
   private final BoolSetting mobs = this.add(new BoolSetting("Mobs", true));
   private final BoolSetting throughFriends = this.add(new BoolSetting("Through friends", true));
   private static final float CHARGED_THRESHOLD = 0.9F;
   private static final double MACE_FALL_MIN = 1.5;
   private static final int lgp = 2;
   private static final int RECENT_ATTACK_TICKS_CAP = 10;
   private static final int lgr = 2;
   private static final int MAX_CRIT_DELAY_TICKS = 14;
   private static final int lgt = 18;
   private static final int CRIT_WAIT_FALL_TICKS = 30;
   private static final int MAX_HORIZON_TICKS = 4;
   private static final int JUMP_LOOKBACK_TICKS = 26;
   private static final int lgx = 2;
   private static final int MAX_LAND_GRACE_TICKS = 7;
   private static final double MIN_HEADROOM = 0.16;
   private static final int SAME_TARGET_IMMUNE_TICKS = 10;
   private static final double FRONT_RANGE_MARGIN = 0.6;
   private static final double FRONT_DOT_MIN = 0.766;
   private static final double PICK_RADIUS_MARGIN = 0.1;
   private static final double RAY_RANGE_MARGIN = 1.5;
   private static final double RAY_BOX_INFLATE = 0.1;
   private static final Field MISS_TIME_FIELD = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_1771",
      "I"
   );
   private static final Field JUMP_TICKS_FIELD = MappedFieldAccess.find(
      LivingEntity.class, "net.minecraft.class_1309", "field_6228", "I"
   );
   private static final Field CLICK_COUNT_FIELD = MappedFieldAccess.find(
      KeyMapping.class, "net.minecraft.class_304", "field_1661", "I"
   );
   private static TriggerBot INSTANCE;
   private final ForwardKeyHold forwardHold = new ForwardKeyHold();
   private final TrajectoryPredictor trajectory = new TrajectoryPredictor();
   private int tickCount;
   private int delayRemaining;
   private int critWaitTicks;
   private int chargeMarginTicks;
   private int critLeadTicks = 1;
   private int seenTicks;
   private int noTargetTicks;
   private int targetHistory;
   private boolean recentTarget;
   private Entity lastAttacked;
   private int ticksSinceAttack = 10;
   private Entity targetBehindFriend;
   private Vec3 targetHitPos;
   private int ticksSinceSwing = 1000;
   private int swingCount;
   private boolean attackedWhileSprinting;
   private boolean wasSprinting;
   private boolean deferredAttack;
   private int forwardTapPhase;
   private boolean wasOnGround = true;
   private boolean jumpKeyDown;
   private int ticksOnGround;
   private int jumpStartTick = -1000;
   private boolean intentionalJump;
   private int landTick = -1000;
   private double airTimeEstimate = 2.0;

   public TriggerBot() {
      super("TriggerBot", "Hits the target under your crosshair", Category.COMBAT);
      INSTANCE = this;
      this.predict.visibleWhen(() -> this.critMode.is("Smart"));
   }

   static boolean moduleOn() {
      return INSTANCE != null && INSTANCE.isEnabled();
   }

   @Override
   protected void onEnable() {
      if (this.mc.player != null) {
         this.trajectory.sync(this.mc.player);
         this.wasSprinting = ForwardKeyHold.serverSprinting(this.mc.player);
      }

      this.swingCount = SwingPacketCounter.count();
      this.ticksSinceSwing = 1000;
      this.attackedWhileSprinting = false;
      this.deferredAttack = false;
      this.forwardTapPhase = 0;
      this.targetHistory = 0;
      this.jumpStartTick = -1000;
      this.landTick = -1000;
      this.chargeMarginTicks = randomChargeMargin();
      this.critLeadTicks = randomCritLead();
      this.clearTarget();
   }

   @Override
   protected void onDisable() {
      this.cancel(this.mc);
      this.clearTarget();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      this.trajectory.afterMove(player, arg.level);
      boolean flag = ForwardKeyHold.serverSprinting(player);
      if (flag != this.wasSprinting) {
         this.wasSprinting = flag;
         this.attackedWhileSprinting = false;
      }

      boolean flag2 = player.onGround();
      if (this.wasOnGround && !flag2 && this.jumpKeyDown && player.getY() > player.yo + 1.0E-4) {
         if (this.landTick > this.jumpStartTick) {
            this.airTimeEstimate = this.airTimeEstimate * 0.7 + Math.min(10, this.tickCount - this.landTick) * 0.3;
         }

         this.jumpStartTick = this.tickCount;
         this.intentionalJump = this.recentTarget || (this.targetHistory & 1) != 0;
      } else if (!this.wasOnGround && flag2) {
         this.landTick = this.tickCount;
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      this.tickCount++;
      if (this.delayRemaining > 0) {
         this.delayRemaining--;
      }

      if (this.ticksSinceAttack < 10) {
         this.ticksSinceAttack++;
      }

      SwingPacketCounter.ensure(arg);
      int i = SwingPacketCounter.count();
      if (i != this.swingCount) {
         this.swingCount = i;
         this.ticksSinceSwing = 1;
      } else if (this.ticksSinceSwing < 1000) {
         this.ticksSinceSwing++;
      }

      boolean flag = player.onGround();
      this.ticksOnGround = flag ? Math.min(this.ticksOnGround + 1, 1000) : 0;
      this.wasOnGround = flag;
      this.jumpKeyDown = arg.options.keyJump.isDown();
      arg.gameRenderer.pick(1.0F);
      if (this.isBlocked(arg, player)) {
         this.cancel(arg);
         this.clearTarget();
      } else {
         Entity entity = this.pickTarget(arg);
         boolean flag2 = entity != null || this.rayHitsTarget(arg, player);
         this.recentTarget = Integer.bitCount(this.targetHistory) >= 2;
         this.targetHistory = (this.targetHistory << 1 | (flag2 ? 1 : 0)) & 65535;
         boolean flag3 = this.reactionElapsed(entity);
         boolean flag4 = this.maceSmash.get() && player.getMainHandItem().is(Items.MACE);
         boolean flag5 = ForwardKeyHold.serverSprinting(player) && !this.attackedWhileSprinting;
         boolean flag6 = this.sprintReset.get();
         boolean flag7 = this.critMode.is("Smart") && !flag4 && this.critPossible(arg, player) && (flag6 || !flag5);
         this.trajectory.predict(player, arg.level, arg.options.keyJump.isDown(), MappedFieldAccess.getInt(JUMP_TICKS_FIELD, player, 0), NoJumpDelay.active());
         int i2 = flag7 ? this.findCritTick(player, flag5) : -1;
         boolean flag8 = flag7 && this.predict.get() && this.canFallingCrit(arg, player, flag);
         boolean flag9 = entity != null && flag3 && this.delayRemaining == 0;
         if (flag9) {
            Vec3 vec = this.targetBehindFriend != null ? this.targetHitPos : arg.hitResult.getLocation();
            clearMissTime(arg);
            flag9 = canAttack(arg, player, vec) && player.getEyePosition().distanceToSqr(vec) <= this.distance.get() * this.distance.get();
         }

         boolean flag15 = this.isCharged(player, 0);
         if (flag9 && flag15) {
            this.critWaitTicks++;
         }

         boolean flag10 = false;
         if (flag9) {
            if (flag4) {
               flag10 = !this.targetImmune(entity) && this.environmentSafe(arg, player) && this.trajectory.airAt(0) && this.trajectory.fallAt(0) > 1.5 && (flag15 || this.trajectory.landsWithin(0, 2));
            } else if (!flag7) {
               flag10 = flag15 && this.chargedEnough(player) && this.forwardTapPhase == 0;
            } else if (i2 == 0) {
               flag10 = true;
            } else if (flag15) {
               boolean flag11 = !this.tooFarAhead(player, entity, i2 < 0 ? 4 : i2) && !this.willMissTarget(player, entity);
               boolean flag12 = i2 > 0 && (i2 <= 1 || this.recentTarget) && i2 <= 14 && flag11;
               boolean flag13 = i2 < 0 && flag8 && this.recentTarget && flag11;
               boolean flag14 = this.critWaitTicks <= 18 || this.critWaitTicks <= 30 && flag8 && !flag5 && this.trajectory.serverGroundAt(0);
               if ((flag12 || flag13) && flag14) {
                  flag10 = false;
               } else if (this.forwardTapPhase != 0) {
                  flag10 = false;
               } else if (this.canSprintReset(arg, player, flag6) && this.recentTarget && !this.tooFarAhead(player, entity, 2)) {
                  this.forwardTapPhase = 1;
               } else {
                  flag10 = this.chargedEnough(player) || this.critWaitTicks > 18;
               }
            }
         }

         if (!flag10
            && this.forwardTapPhase == 0
            && !this.deferredAttack
            && !flag4
            && this.canSprintReset(arg, player, flag6)
            && i2 < 0
            && !flag8
            && this.isCharged(player, 2)
            && !this.isCharged(player, 1)
            && (entity != null || this.recentTarget)) {
            this.forwardTapPhase = 1;
         }

         if (this.deferredAttack) {
            this.deferredAttack = flag7 && flag6 && i2 >= 0 && i2 <= Math.max(this.critLeadTicks, 1) && (entity != null || this.recentTarget || i2 <= 1 && this.targetNearCrosshair(arg, player));
         } else if (flag7 && flag6 && flag5 && i2 >= 1 && i2 <= this.critLeadTicks && this.forwardTapPhase == 0) {
            this.deferredAttack = entity != null || this.recentTarget || this.predict.get() && this.targetNearCrosshair(arg, player);
         }

         if (flag10) {
            this.attack(arg, player, entity);
            this.deferredAttack = false;
         }

         if (!this.deferredAttack && this.forwardTapPhase != 1) {
            this.forwardHold.release(arg);
         } else {
            this.forwardHold.hold(arg);
         }

         if (this.forwardTapPhase == 1) {
            this.forwardTapPhase = 2;
         } else if (this.forwardTapPhase == 2) {
            this.forwardTapPhase = 0;
         }
      }
   }

   private int findCritTick(LocalPlayer arg, boolean bl) {
      int i = bl ? 1 : 0;
      int i2 = -1;
      int i3 = -1;
      int i4 = -1;

      for (int i5 = i; i5 <= 20; i5++) {
         if (i5 == 20 || i5 > i && this.trajectory.airAt(i5 - 1) && !this.trajectory.airAt(i5)) {
            if (i2 >= 0) {
               return i2;
            }

            if (i4 >= 0 || i5 == 20) {
               return i4;
            }
         } else if (this.trajectory.critAt(i5) && this.isCharged(arg, i5)) {
            if (!this.trajectory.safeAt(i5)) {
               if (i4 < 0) {
                  i4 = i5;
               }
            } else if (i2 < 0) {
               i2 = i5;
               if (this.attackStrength(arg, i5) >= 1.0F) {
                  return i5;
               }
            } else {
               if (i3 >= 0) {
                  return i3;
               }

               if (this.attackStrength(arg, i5) >= 1.0F) {
                  i3 = i5;
               }
            }
         }
      }

      return -1;
   }

   private boolean canFallingCrit(Minecraft arg, LocalPlayer arg2, boolean bl) {
      return this.intentionalJump && this.tickCount - this.jumpStartTick <= 26 && !arg2.isShiftKeyDown() && !arg2.isInWater() && (!bl || this.ticksOnGround <= this.recentLandTicks())
         ? PlayerFallPredictor.headroom(arg2, arg.level, 0.16) >= 0.16
         : false;
   }

   private int recentLandTicks() {
      return Mth.clamp((int)Math.ceil(this.airTimeEstimate) + 2, 2, 7);
   }

   private boolean canSprintReset(Minecraft arg, LocalPlayer arg2, boolean bl) {
      return this.attackedWhileSprinting && bl && arg2.isSprinting() && !ForwardKeyHold.anyHeld() && (!arg2.onGround() || !arg.options.keyJump.isDown());
   }

   private boolean chargedEnough(LocalPlayer arg) {
      return !this.recentTarget || this.attackStrength(arg, -this.chargeMarginTicks) >= 1.0F;
   }

   private void attack(Minecraft arg, LocalPlayer arg2, Entity arg3) {
      if (ForwardKeyHold.serverSprinting(arg2) && !this.attackedWhileSprinting && this.isCharged(arg2, 0) && !(arg3 instanceof LivingEntity living && (living.hurtTime > 0 || living.isBlocking()))) {
         this.attackedWhileSprinting = true;
      }

      if (this.targetBehindFriend != null) {
         arg.gameMode.attack(arg2, this.targetBehindFriend);
         arg2.swing(InteractionHand.MAIN_HAND);
      } else {
         pressAttackKey(arg);
      }

      this.lastAttacked = arg3;
      this.ticksSinceAttack = 0;
      this.critWaitTicks = 0;
      this.delayRemaining = this.delayTicks.getInt();
      this.chargeMarginTicks = randomChargeMargin();
      this.critLeadTicks = randomCritLead();
   }

   private void cancel(Minecraft arg) {
      this.forwardHold.release(arg);
      this.deferredAttack = false;
      this.forwardTapPhase = 0;
   }

   private boolean isCharged(LocalPlayer arg, int i) {
      return this.attackStrength(arg, i) > 0.9F;
   }

   private float attackStrength(LocalPlayer arg, int i) {
      float f = Mth.clamp((this.ticksSinceSwing + 0.5F + i) / arg.getCurrentItemAttackStrengthDelay(), 0.0F, 1.0F);
      return Math.min(arg.getAttackStrengthScale(0.5F + i), f);
   }

   private static void pressAttackKey(Minecraft arg) {
      KeyMapping keyBinding = arg.options.keyAttack;
      int i = MappedFieldAccess.getInt(CLICK_COUNT_FIELD, keyBinding, -1);
      if (i <= 0) {
         if (i != 0 || !MappedFieldAccess.setInt(CLICK_COUNT_FIELD, keyBinding, 1)) {
            Key obj = KeyBindingHelper.getBoundKeyOf(keyBinding);
            if (!obj.equals(InputConstants.UNKNOWN)) {
               KeyMapping.click(obj);
            }
         }
      }
   }

   private static int randomChargeMargin() {
      return ThreadLocalRandom.current().nextDouble() < 0.2 ? 1 : 0;
   }

   private static int randomCritLead() {
      return ThreadLocalRandom.current().nextDouble() < 0.3 ? 2 : 1;
   }

   private boolean tooFarAhead(LocalPlayer arg, Entity arg2, int i) {
      int i2 = Math.min(i, 4);
      double d = Math.min(attackRange(arg), this.distance.get());
      Vec3 vec = arg.getEyePosition().add(this.trajectory.offsetAt(i2));
      AABB box = arg2.getBoundingBox().move((arg2.getX() - arg2.xo) * i2, 0.0, (arg2.getZ() - arg2.zo) * i2);
      return box.distanceToSqr(vec) > d * d;
   }

   private boolean rayHitsTarget(Minecraft arg, LocalPlayer arg2) {
      double d = Math.min(attackRange(arg2), this.distance.get()) + 1.5;
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = vec.add(arg2.getViewVector(1.0F).scale(d));
      Vec3 vec3 = clipRay(arg, arg2, vec, vec2);

      for (Entity entity : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.isValidTarget(arg, arg2x))) {
         if (hitsBoxFirst(entity.getBoundingBox().inflate(entity.getPickRadius()), vec, vec2, vec3)) {
            return true;
         }
      }

      return false;
   }

   private boolean willMissTarget(LocalPlayer arg, Entity arg2) {
      float f = 2.0F * arg.getYRot() - arg.yRotO;
      float f2 = Mth.clamp(2.0F * arg.getXRot() - arg.xRotO, -90.0F, 90.0F);
      Vec3 vec = arg.getEyePosition().add(this.trajectory.offsetAt(1));
      Vec3 vec2 = vec.add(Vec3.directionFromRotation(f2, f).scale(Math.min(attackRange(arg), this.distance.get())));
      AABB box = arg2.getBoundingBox()
         .move(arg2.getX() - arg2.xo, arg2.getY() - arg2.yo, arg2.getZ() - arg2.zo)
         .inflate(arg2.getPickRadius() + 0.1);
      return !box.contains(vec) && box.clip(vec, vec2).isEmpty();
   }

   private boolean targetNearCrosshair(Minecraft arg, LocalPlayer arg2) {
      return this.targetInFront(arg, arg2) || this.targetOnViewRay(arg, arg2);
   }

   private boolean targetInFront(Minecraft arg, LocalPlayer arg2) {
      double d = Math.min(attackRange(arg2), this.distance.get()) + 0.6;
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = arg2.getViewVector(1.0F);

      for (Entity entity : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.isValidTarget(arg, arg2x))) {
         AABB box = entity.getBoundingBox();
         if (!(box.distanceToSqr(vec) > d * d) && box.getCenter().subtract(vec).normalize().dot(vec2) >= 0.766) {
            return true;
         }
      }

      return false;
   }

   private boolean targetOnViewRay(Minecraft arg, LocalPlayer arg2) {
      double d = attackRange(arg2);
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = vec.add(arg2.getViewVector(1.0F).scale(d));
      float f = Mth.clamp(2.0F * arg2.getXRot() - arg2.xRotO, -90.0F, 90.0F);
      float f2 = 2.0F * arg2.getYRot() - arg2.yRotO;
      Vec3 vec3 = vec.add(Vec3.directionFromRotation(f, f2).scale(d));
      Vec3 vec4 = clipRay(arg, arg2, vec, vec2);
      Vec3 vec5 = clipRay(arg, arg2, vec, vec3);

      for (Entity entity : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 2.0), arg2x -> this.isValidTarget(arg, arg2x))) {
         AABB box = entity.getBoundingBox();
         AABB box2 = box.minmax(
               box.move(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo)
            )
            .inflate(0.1);
         if (hitsBoxFirst(box2, vec, vec2, vec4) || hitsBoxFirst(box2, vec, vec3, vec5)) {
            return true;
         }
      }

      return false;
   }

   private static Vec3 clipRay(Minecraft arg, LocalPlayer arg2, Vec3 arg3, Vec3 arg4) {
      BlockHitResult hit = arg.level.clip(new ClipContext(arg3, arg4, Block.OUTLINE, Fluid.NONE, arg2));
      return hit.getType() == Type.MISS ? arg4 : hit.getLocation();
   }

   private static boolean hitsBoxFirst(AABB arg, Vec3 arg2, Vec3 arg3, Vec3 arg4) {
      if (arg.contains(arg2)) {
         return true;
      } else {
         double d = arg2.distanceToSqr(arg4);
         return arg.clip(arg2, arg3).filter(arg2x -> arg2.distanceToSqr(arg2x) <= d).isPresent();
      }
   }

   private boolean reactionElapsed(Entity arg) {
      if (arg == null) {
         if (++this.noTargetTicks > 2) {
            this.seenTicks = 0;
            this.critWaitTicks = 0;
         }

         return false;
      } else {
         this.noTargetTicks = 0;
         return this.seenTicks++ * 50L >= (long)this.reactionMillis.get();
      }
   }

   private static void clearMissTime(Minecraft arg) {
      if (MappedFieldAccess.getInt(MISS_TIME_FIELD, arg, 0) > 10) {
         MappedFieldAccess.setInt(MISS_TIME_FIELD, arg, 0);
      }
   }

   private static boolean canAttack(Minecraft arg, LocalPlayer arg2, Vec3 arg3) {
      if (MappedFieldAccess.getInt(MISS_TIME_FIELD, arg, 0) > 0) {
         return false;
      } else {
         ItemStack stack = arg2.getMainHandItem();
         if (arg2.cannotAttackWithItem(stack, 0)) {
            return false;
         } else {
            AttackRange attackRangeComponent = (AttackRange)stack.get(DataComponents.ATTACK_RANGE);
            return attackRangeComponent == null || attackRangeComponent.isInRange(arg2, arg3);
         }
      }
   }

   private static double attackRange(LocalPlayer arg) {
      AttackRange attackRangeComponent = (AttackRange)arg.getMainHandItem().get(DataComponents.ATTACK_RANGE);
      return attackRangeComponent != null ? attackRangeComponent.effectiveMaxRange(arg) : arg.entityInteractionRange();
   }

   private boolean targetImmune(Entity arg) {
      return arg instanceof LivingEntity living && living.hurtTime > 0 || arg == this.lastAttacked && this.ticksSinceAttack < 10;
   }

   private boolean environmentSafe(Minecraft arg, LocalPlayer arg2) {
      return !arg2.onClimbable()
         && !arg2.isInWater()
         && !arg2.isInLava()
         && !arg2.isPassenger()
         && !arg2.isFallFlying()
         && !arg2.getAbilities().flying
         && !arg2.isInPowderSnow
         && !arg2.hasEffect(MobEffects.LEVITATION)
         && !arg2.hasEffect(MobEffects.SLOW_FALLING)
         && arg.level.getBlockStates(arg2.getBoundingBox().deflate(1.0E-7)).noneMatch(TriggerBot::isHazardBlock);
   }

   private boolean critPossible(Minecraft arg, LocalPlayer arg2) {
      return !arg2.hasEffect(MobEffects.BLINDNESS) && this.environmentSafe(arg, arg2);
   }

   private static boolean isHazardBlock(BlockState arg) {
      return arg.is(Blocks.COBWEB) || arg.is(Blocks.SWEET_BERRY_BUSH) || arg.is(Blocks.POWDER_SNOW);
   }

   private boolean isBlocked(Minecraft arg, LocalPlayer arg2) {
      return arg.screen != null
         || arg2.isSpectator()
         || !arg2.isAlive()
         || arg2.isUsingItem()
         || arg2.isHandsBusy()
         || this.isBreaking(arg)
         || ServerHelper.busy()
         || KeyPearl.busy()
         || AutoTool.busy() && !holdingMelee(arg2)
         || AutoMace.busy()
         || AutoMine.busy()
         || AncientFarmerModule.busy();
   }

   private void clearTarget() {
      this.seenTicks = 0;
      this.noTargetTicks = 0;
      this.critWaitTicks = 0;
      this.targetHistory = 0;
   }

   private boolean isBreaking(Minecraft arg) {
      return arg.gameMode != null && arg.gameMode.isDestroying()
         ? true
         : arg.options.keyAttack.isDown() && arg.hitResult != null && arg.hitResult.getType() == Type.BLOCK;
   }

   private Entity pickTarget(Minecraft arg) {
      this.targetBehindFriend = null;
      HitResult hit = arg.hitResult;
      if (hit != null && hit.getType() == Type.ENTITY) {
         Entity entity = ((EntityHitResult)hit).getEntity();
         if (this.isValidTarget(arg, entity)) {
            return entity;
         } else if (this.throughFriends.get() && entity instanceof Player && FriendList.isFriend(entity)) {
            this.targetBehindFriend = this.findTargetBehindFriend(arg, arg.player);
            return this.targetBehindFriend;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private Entity findTargetBehindFriend(Minecraft arg, LocalPlayer arg2) {
      double d = attackRange(arg2);
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = vec.add(arg2.getViewVector(1.0F).scale(d));
      double d2 = vec.distanceToSqr(clipRay(arg, arg2, vec, vec2));
      Entity entity = null;
      double d3 = Double.MAX_VALUE;

      for (Entity entity2 : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.isValidTarget(arg, arg2x))) {
         AABB box = entity2.getBoundingBox().inflate(entity2.getPickRadius());
         Vec3 vec3 = box.contains(vec) ? vec : (Vec3)box.clip(vec, vec2).orElse(null);
         if (vec3 != null) {
            double d4 = vec.distanceToSqr(vec3);
            if (d4 <= d2 && d4 < d3) {
               entity = entity2;
               d3 = d4;
               this.targetHitPos = vec3;
            }
         }
      }

      return entity;
   }

   private boolean isValidTarget(Minecraft arg, Entity arg2) {
      if (arg2 != null && arg2 != arg.player) {
         if (!(arg2 instanceof LivingEntity living && living.isAlive() && arg2.isAttackable())) {
            return false;
         } else {
            return !(arg2 instanceof Player) ? this.mobs.get() : this.players.get() && !FriendList.protects(arg2);
         }
      } else {
         return false;
      }
   }

   private static boolean holdingMelee(LocalPlayer arg) {
      ItemStack stack = arg.getMainHandItem();
      return stack.is(ItemTags.SWORDS)
         || stack.is(ItemTags.AXES)
         || stack.is(Items.MACE)
         || stack.is(Items.TRIDENT);
   }
}
