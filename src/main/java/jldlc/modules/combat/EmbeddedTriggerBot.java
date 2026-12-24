package jldlc.modules.combat;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.FriendList;
import jldlc.internal.StopJumpPhase;
import jldlc.internal.PlayerFallPredictor;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.PacketSendJitter;
import jldlc.internal.ForwardKeyHold;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.movement.NoJumpDelay;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.AutoTool;
import jldlc.modules.player.ServerHelper;
import java.lang.reflect.Field;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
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
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public final class EmbeddedTriggerBot extends Module {
   private final EnumSetting crits = this.add(
      new EnumSetting("Crits", "Smart", "Smart", "Off")
   );
   private final BoolSetting predict = this.add(new BoolSetting("Predict", true));
   private final BoolSetting sprintReset = this.add(new BoolSetting("SprintReset", false));
   private final BoolSetting keepSprint = this.add(new BoolSetting("Keep sprint", true));
   private final BoolSetting maceSmash = this.add(new BoolSetting("MaceSmash", true));
   private final NumberSetting reaction = this.add(
      new NumberSetting("Reaction", 0.0, 0.0, 500.0, 10.0).suffix("ms")
   );
   private final NumberSetting delay = this.add(new NumberSetting("Delay", 0.0, 0.0, 10.0, 1.0).suffix("ticks"));
   private final BoolSetting players = this.add(new BoolSetting("Players", true));
   private final BoolSetting mobs = this.add(new BoolSetting("Mobs", true));
   private final BoolSetting throughFriends = this.add(new BoolSetting("Through friends", true));
   private static final int kkb = 12;
   private static final int kkc = 1;
   private static final int kkd = 2;
   private static final int ATTACK_MEMORY_TICKS = 10;
   private static final int kkf = 2;
   private static final double kkg = 0.1;
   private static final double kkh = 1.0;
   private static final int kki = 3;
   private static final float CHARGE_THRESHOLD = 0.9F;
   private static final double kkk = 1.25;
   private static final int kkl = 5;
   private static final int LOOKAHEAD_TICKS = 20;
   private static final Field missTimeField = MappedFieldAccess.find(
      Minecraft.class, "net.minecraft.class_310", "field_1771", "I"
   );
   private static final Field noJumpDelayField = MappedFieldAccess.find(
      LivingEntity.class,
      "net.minecraft.class_1309",
      "field_6228",
      "I"
   );
   private final PlayerFallPredictor fallPredictor = new PlayerFallPredictor();
   private StopJumpPhase stopJumpPhase = StopJumpPhase.NONE;
   private int stopJumpTicks;
   private int sprintResetTicks = 1;
   private boolean sprintSpent;
   private int sprintResetTimer;
   private boolean sprintResetDone;
   private double critFallTarget;
   private boolean wasOnGround = true;
   private int chargeLead;
   private int delayTicks;
   private double fallDistance;
   private double lastY = Double.NaN;
   private int groundTicks = Integer.MAX_VALUE;
   private Entity trackedTarget;
   private int targetSeenTicks;
   private int targetLostTicks;
   private int ticksSinceEngage = 3;
   private int targetHistory;
   private boolean engaged;
   private Entity lastAttacked;
   private int ticksSinceAttack = 10;
   private final ForwardKeyHold forwardHold = new ForwardKeyHold();
   private Predicate<Entity> targetFilter;
   private Entity attackTarget;
   private Vec3 targetHitPoint;
   private boolean hasTarget;
   private boolean canStrike;
   private int strikeTick = -1;
   private StopJumpPhase rearmPhase = StopJumpPhase.NONE;
   private boolean hopCrit;

   private EmbeddedTriggerBot(Predicate<Entity> predicate) {
      super("TriggerBot", "", Category.COMBAT);
      this.targetFilter = predicate;
   }

   static EmbeddedTriggerBot embedded(Predicate<Entity> predicate) {
      return new EmbeddedTriggerBot(predicate);
   }

   String trace() {
      return "target="
         + this.hasTarget
         + " can="
         + this.canStrike
         + " crit="
         + this.strikeTick
         + " engaged="
         + this.engaged
         + " rearm="
         + this.rearmPhase
         + " hop="
         + this.hopCrit
         + " spent="
         + this.sprintSpent;
   }

   int strikeIn(Minecraft arg, LocalPlayer arg2, Entity arg3, boolean bl) {
      this.fallPredictor.predict(arg2, arg.level, arg.options.keyJump.isDown(), MappedFieldAccess.getInt(noJumpDelayField, arg2, 0), NoJumpDelay.active(), this.fallDistance);
      int i = ForwardKeyHold.serverSprinting(arg2) ? 1 : 0;
      if (bl && this.critPossible(arg, arg2)) {
         int i2 = this.firstCritTick(arg2, i, true, false);
         if (i2 < 0) {
            i2 = this.firstCritTick(arg2, i, false, false);
         }

         if (i2 > 0 && chargedIn(arg2, 0) && this.strikeTooLate(arg2, arg3, i2)) {
            i2 = -1;
         }

         if (i2 >= 0) {
            return i2;
         }
      }

      for (int i3 = 0; i3 < 20; i3++) {
         if (chargedIn(arg2, i3)) {
            return i3;
         }
      }

      return 20;
   }

   Vec3 selfOffset(int i) {
      return this.fallPredictor.offsetAt(i);
   }

   void crits(boolean bl) {
      this.crits.set(bl ? "Smart" : "Off");
   }

   @Override
   protected void onEnable() {
      this.fallDistance = 0.0;
      this.lastY = Double.NaN;
      this.groundTicks = Integer.MAX_VALUE;
      this.sprintSpent = false;
      this.sprintResetTicks = randomSprintResetTicks();
      this.critFallTarget = randomFallTarget();
      this.chargeLead = randomChargeLead();
   }

   @Override
   protected void onDisable() {
      this.reset(this.mc);
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      double d = player.getY();
      double d2 = Double.isNaN(this.lastY) ? 0.0 : d - this.lastY;
      this.lastY = d;
      if (d2 > 0.0 || d2 < -4.0) {
         this.fallDistance = 0.0;
      } else if (d2 < 0.0 && !player.isInWater()) {
         this.fallDistance -= d2;
      }

      this.fallDistance = Math.min(this.fallDistance, player.fallDistance);
      this.groundTicks = player.onGround() ? Math.min(this.groundTicks, 2147483646) + 1 : 0;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (this.delayTicks > 0) {
         this.delayTicks--;
      }

      if (this.ticksSinceAttack < 10) {
         this.ticksSinceAttack++;
      }

      if (arg.screen == null
         && !player.isSpectator()
         && player.isAlive()
         && !player.isUsingItem()
         && !player.isHandsBusy()
         && !this.isMining(arg)
         && !ServerHelper.busy()
         && !KeyPearl.busy()
         && !AutoTool.busy()
         && !AutoMace.busy()
         && !AutoMine.busy()
         && !AncientFarmerModule.busy()) {
         boolean flag = ForwardKeyHold.serverSprinting(player);
         if (!flag) {
            this.sprintSpent = false;
         } else if (this.sprintSpent) {
            if (!player.isSprinting()) {
               this.sprintResetDone = true;
            }

            if (!this.sprintResetDone && ++this.sprintResetTimer > 20) {
               this.sprintSpent = false;
            }
         }

         boolean flag2 = player.onGround();
         if (this.wasOnGround && !flag2) {
            this.critFallTarget = randomFallTarget();
         }

         this.wasOnGround = flag2;
         boolean flag3 = this.keepSprint.get();
         StopJumpPhase kjn2 = flag3 ? StopJumpPhase.NONE : this.stopJumpPhase;
         if (kjn2 == StopJumpPhase.STOP && player.onGround() && arg.options.keyJump.isDown()) {
            kjn2 = StopJumpPhase.START;
         }

         arg.gameRenderer.pick(1.0F);
         Entity entity = this.findTarget(arg);
         this.engaged = Integer.bitCount(this.targetHistory) >= 2;
         this.targetHistory = (this.targetHistory << 1 | (entity != null ? 1 : 0)) & 65535;
         boolean flag4 = this.reactionPassed(entity);
         boolean flag5 = this.maceSmash.get() && player.getMainHandItem().is(Items.MACE);
         boolean flag6 = entity != null
            && flag4
            && this.delayTicks == 0
            && canAttackAt(arg, player, this.attackTarget != null ? this.targetHitPoint : arg.hitResult.getLocation())
            && (!flag5 || !this.recentlyHit(entity));
         boolean flag7 = this.crits.is("Smart") && this.critPossible(arg, player) && (!flag3 || !flag || this.sprintSpent);
         boolean flag8 = flag5 && this.smashReady(arg, player);
         if (flag7 || flag8) {
            this.fallPredictor.predict(player, arg.level, arg.options.keyJump.isDown(), MappedFieldAccess.getInt(noJumpDelayField, player, 0), NoJumpDelay.active(), this.fallDistance);
         }

         int i = !flag3 && flag ? 1 : 0;
         int i2 = -1;
         boolean flag9 = flag8 && this.fallPredictor.smashAt(0);
         boolean flag10 = false;
         if (flag5) {
            if (flag7 && flag8) {
               i2 = this.firstCritTick(player, i, true, true);
            }

            if (i2 > 0 && flag9 && this.strikeTooLate(player, entity, i2)) {
               i2 = -1;
            }
         } else if (flag7) {
            i2 = this.findCritTick(player, i, true);
            if (i2 < 0) {
               i2 = this.findCritTick(player, i, false);
            }

            flag10 = i2 < 0 && player.onGround() && this.groundTicks <= 5 && this.engaged && PlayerFallPredictor.headroom(player, arg.level, 1.25) < 1.25;
            if (i2 > 0 && chargedIn(player, 0) && this.strikeTooLate(player, entity, i2)) {
               int i3 = this.firstCritTick(player, i, true, false);
               if (i3 < 0) {
                  i3 = this.firstCritTick(player, i, false, false);
               }

               i2 = i3 >= 0 && i3 < i2 && !this.strikeTooLate(player, entity, i3) ? i3 : -1;
            }
         }

         if (!flag3 && kjn2 == StopJumpPhase.NONE && this.sprintSpent && this.sprintReset.get() && i2 < 0) {
            int i4 = this.sprintResetTick(arg, player);
            if (i4 > 0) {
               kjn2 = StopJumpPhase.STOP;
               this.stopJumpTicks = i4;
            }
         }

         boolean flag13 = i2 == 0 || i2 == 1;
         boolean flag11 = entity != null || flag13 && this.predict.get() && (this.targetWithinReach(arg, player) || this.targetEnteringCrosshair(arg, player));
         this.ticksSinceEngage = flag11 ? 0 : this.ticksSinceEngage + 1;
         boolean flag12 = !flag3 && flag13 && this.ticksSinceEngage <= 2;
         if (kjn2 != StopJumpPhase.STOP && !flag12) {
            this.forwardHold.release(arg);
         } else {
            this.forwardHold.hold(arg);
         }
         this.stopJumpPhase = switch (kjn2) {
            case NONE, START -> StopJumpPhase.NONE;
            case STOP -> --this.stopJumpTicks > 0 ? StopJumpPhase.STOP : StopJumpPhase.START;
         };
         this.hasTarget = entity != null;
         this.canStrike = flag6;
         this.strikeTick = i2;
         this.rearmPhase = kjn2;
         this.hopCrit = flag10;
         if (flag6) {
            if (i2 == 0) {
               this.attack(arg);
               this.critFallTarget = randomFallTarget();
               this.forwardHold.release(arg);
               if (flag5) {
                  this.fallDistance = 0.0;
               }
            } else {
               if (i2 > 0) {
                  return;
               }

               if (flag5) {
                  if (!flag9) {
                     return;
                  }

                  this.attack(arg);
                  this.fallDistance = 0.0;
               } else {
                  if (!chargedIn(player, 0) || !chargedWithLead(player, this.chargeLead) || kjn2 != StopJumpPhase.NONE || flag10) {
                     return;
                  }

                  this.attack(arg);
               }
            }

            this.delayTicks = this.delay.getInt();
         }
      } else {
         this.reset(arg);
      }
   }

   private int findCritTick(LocalPlayer arg, int i, boolean bl) {
      if (!this.engaged) {
         return this.firstCritTick(arg, i, bl, false);
      } else {
         int i2 = -1;

         for (int i3 = i; i3 < 20; i3++) {
            boolean flag = bl ? this.fallPredictor.critAt(i3) : this.fallPredictor.rawCritAt(i3);
            if (!flag) {
               if (i2 >= 0) {
                  break;
               }
            } else if (chargedIn(arg, i3)) {
               if (i2 < 0) {
                  i2 = i3;
               }

               if (this.fallPredictor.fallAt(i3) >= this.critFallTarget) {
                  return i3;
               }
            }
         }

         return i2;
      }
   }

   private static double randomFallTarget() {
      double d = ThreadLocalRandom.current().nextDouble();
      return d < 0.3 ? 0.0 : (d < 0.65 ? 0.15 : (d < 0.9 ? 0.35 : 0.6));
   }

   private static int randomChargeLead() {
      double d = ThreadLocalRandom.current().nextDouble();
      return d < 0.5 ? 0 : (d < 0.85 ? 1 : 2);
   }

   private static boolean chargedWithLead(LocalPlayer arg, int i) {
      return arg.getAttackStrengthScale(0.5F - i) > 0.9F;
   }

   private int firstCritTick(LocalPlayer arg, int i, boolean bl, boolean bl2) {
      for (int i2 = i; i2 < 20; i2++) {
         boolean flag = bl ? this.fallPredictor.critAt(i2) : this.fallPredictor.rawCritAt(i2);
         if (flag && (!bl2 || this.fallPredictor.smashAt(i2)) && chargedIn(arg, i2)) {
            return i2;
         }
      }

      return -1;
   }

   private boolean strikeTooLate(LocalPlayer arg, Entity arg2, int i) {
      return i > (this.engaged ? 12 : 1) || arg2 != null && this.escapesRange(arg, arg2, i);
   }

   private boolean reactionPassed(Entity arg) {
      if (arg == null) {
         if (this.trackedTarget != null && ++this.targetLostTicks > 2) {
            this.trackedTarget = null;
         }

         return false;
      } else {
         if (arg != this.trackedTarget) {
            this.trackedTarget = arg;
            this.targetSeenTicks = 0;
         }

         this.targetLostTicks = 0;
         return this.targetSeenTicks++ * 50L >= (long)this.reaction.get();
      }
   }

   private static boolean chargedIn(LocalPlayer arg, int i) {
      return arg.getAttackStrengthScale(0.5F + i) > 0.9F;
   }

   private static boolean canAttackAt(Minecraft arg, LocalPlayer arg2, Vec3 arg3) {
      if (MappedFieldAccess.getInt(missTimeField, arg, 0) > 0) {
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

   private boolean escapesRange(LocalPlayer arg, Entity arg2, int i) {
      int i2 = Math.min(i, 3);
      double d = attackRange(arg);
      Vec3 vec = arg.getEyePosition().add(this.fallPredictor.offsetAt(i2));
      AABB box = arg2.getBoundingBox().move((arg2.getX() - arg2.xo) * i2, 0.0, (arg2.getZ() - arg2.zo) * i2);
      return box.distanceToSqr(vec) > d * d;
   }

   private boolean targetWithinReach(Minecraft arg, LocalPlayer arg2) {
      double d = attackRange(arg2) + 1.0;
      Vec3 vec = arg2.getEyePosition();

      for (Entity entity : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.validTarget(arg, arg2x))) {
         if (entity.getBoundingBox().distanceToSqr(vec) <= d * d) {
            return true;
         }
      }

      return false;
   }

   private boolean targetEnteringCrosshair(Minecraft arg, LocalPlayer arg2) {
      double d = attackRange(arg2);
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = vec.add(arg2.getViewVector(1.0F).scale(d));
      float f = Mth.clamp(2.0F * arg2.getXRot() - arg2.xRotO, -90.0F, 90.0F);
      float f2 = 2.0F * arg2.getYRot() - arg2.yRotO;
      Vec3 vec3 = vec.add(Vec3.directionFromRotation(f, f2).scale(d));
      Vec3 vec4 = clipToPoint(arg, arg2, vec, vec2);
      Vec3 vec5 = clipToPoint(arg, arg2, vec, vec3);
      AABB box = arg2.getBoundingBox().inflate(d + 2.0);

      for (Entity entity : arg.level.getEntities(arg2, box, arg2x -> this.validTarget(arg, arg2x))) {
         AABB box2 = entity.getBoundingBox();
         AABB box3 = box2.minmax(
               box2.move(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo)
            )
            .inflate(0.1);
         if (segmentHitsBox(box3, vec, vec2, vec4) || segmentHitsBox(box3, vec, vec3, vec5)) {
            return true;
         }
      }

      return false;
   }

   private static Vec3 clipToPoint(Minecraft arg, LocalPlayer arg2, Vec3 arg3, Vec3 arg4) {
      BlockHitResult hit = arg.level.clip(new ClipContext(arg3, arg4, Block.OUTLINE, Fluid.NONE, arg2));
      return hit.getType() == Type.MISS ? arg4 : hit.getLocation();
   }

   private static boolean segmentHitsBox(AABB arg, Vec3 arg2, Vec3 arg3, Vec3 arg4) {
      if (arg.contains(arg2)) {
         return true;
      } else {
         double d = arg2.distanceToSqr(arg4);
         return arg.clip(arg2, arg3).filter(arg2x -> arg2.distanceToSqr(arg2x) <= d).isPresent();
      }
   }

   private void attack(Minecraft arg) {
      PacketSendJitter.hold(arg, randomJitterNanos());
      LocalPlayer player = arg.player;
      if (ForwardKeyHold.serverSprinting(player) && player.getAttackStrengthScale(0.5F) > 0.9F) {
         this.sprintSpent = true;
         this.sprintResetTimer = 0;
         this.sprintResetDone = false;
         this.sprintResetTicks = randomSprintResetTicks();
      }

      this.chargeLead = randomChargeLead();
      if (this.attackTarget != null) {
         arg.gameMode.attack(arg.player, this.attackTarget);
         arg.player.swing(InteractionHand.MAIN_HAND);
         this.lastAttacked = this.attackTarget;
      } else {
         KeyMapping.click(KeyBindingHelper.getBoundKeyOf(arg.options.keyAttack));
         this.lastAttacked = this.findTarget(arg);
      }

      this.ticksSinceAttack = 0;
   }

   private static long randomJitterNanos() {
      return ThreadLocalRandom.current().nextLong(1000000L, 10000001L);
   }

   private static int randomSprintResetTicks() {
      return ThreadLocalRandom.current().nextInt(1, 3);
   }

   private int sprintResetTick(Minecraft arg, LocalPlayer arg2) {
      for (int i = this.sprintResetTicks; i > 0; i--) {
         if (!chargedIn(arg2, i) && (!arg2.onGround() || chargedIn(arg2, i + 1) && !arg.options.keyJump.isDown())) {
            return i;
         }
      }

      return 0;
   }

   private boolean recentlyHit(Entity arg) {
      return arg instanceof LivingEntity living && living.hurtTime > 0 || arg == this.lastAttacked && this.ticksSinceAttack < 10;
   }

   private boolean smashReady(Minecraft arg, LocalPlayer arg2) {
      return !arg2.onClimbable()
         && !arg2.isInWater()
         && !arg2.isInLava()
         && !arg2.isPassenger()
         && !arg2.isFallFlying()
         && !arg2.getAbilities().flying
         && !arg2.isInPowderSnow
         && !arg2.hasEffect(MobEffects.LEVITATION)
         && !arg2.hasEffect(MobEffects.SLOW_FALLING)
         && arg.level.getBlockStates(arg2.getBoundingBox().deflate(1.0E-7)).noneMatch(EmbeddedTriggerBot::blocksCrit);
   }

   private boolean critPossible(Minecraft arg, LocalPlayer arg2) {
      return !arg2.hasEffect(MobEffects.BLINDNESS) && this.smashReady(arg, arg2);
   }

   private static boolean blocksCrit(BlockState arg) {
      return arg.is(Blocks.COBWEB) || arg.is(Blocks.SWEET_BERRY_BUSH) || arg.is(Blocks.POWDER_SNOW);
   }

   private void reset(Minecraft arg) {
      this.forwardHold.release(arg);
      this.stopJumpPhase = StopJumpPhase.NONE;
      this.trackedTarget = null;
      this.targetSeenTicks = 0;
      this.targetLostTicks = 0;
      this.ticksSinceEngage = 3;
      this.targetHistory = 0;
   }

   private boolean isMining(Minecraft arg) {
      return arg.gameMode != null && arg.gameMode.isDestroying()
         ? true
         : arg.options.keyAttack.isDown() && arg.hitResult != null && arg.hitResult.getType() == Type.BLOCK;
   }

   private Entity findTarget(Minecraft arg) {
      this.attackTarget = null;
      HitResult hit = arg.hitResult;
      if (hit != null && hit.getType() == Type.ENTITY) {
         Entity entity = ((EntityHitResult)hit).getEntity();
         if (this.validTarget(arg, entity)) {
            return entity;
         } else if (this.throughFriends.get() && entity instanceof Player && FriendList.isFriend(entity)) {
            this.attackTarget = this.findTargetBehindFriend(arg, arg.player);
            return this.attackTarget;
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
      double d2 = vec.distanceToSqr(clipToPoint(arg, arg2, vec, vec2));
      Entity entity = null;
      double d3 = Double.MAX_VALUE;

      for (Entity entity2 : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.validTarget(arg, arg2x))) {
         AABB box = entity2.getBoundingBox().inflate(entity2.getPickRadius());
         Vec3 vec3 = box.contains(vec) ? vec : (Vec3)box.clip(vec, vec2).orElse(null);
         if (vec3 != null) {
            double d4 = vec.distanceToSqr(vec3);
            if (d4 <= d2 && d4 < d3) {
               entity = entity2;
               d3 = d4;
               this.targetHitPoint = vec3;
            }
         }
      }

      return entity;
   }

   private boolean validTarget(Minecraft arg, Entity arg2) {
      if (arg2 != null && arg2 != arg.player) {
         if (!(arg2 instanceof LivingEntity living && living.isAlive() && arg2.isAttackable())) {
            return false;
         } else if (this.targetFilter != null) {
            return this.targetFilter.test(arg2);
         } else {
            return !(arg2 instanceof Player) ? this.mobs.get() : this.players.get() && !FriendList.protects(arg2);
         }
      } else {
         return false;
      }
   }
}
