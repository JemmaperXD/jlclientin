package jldlc.internal;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2LongMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.HitResult.Type;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.world.level.ClipContext.Fluid;

public final class MinerWalker {
   private static final double qea = 4.4;
   private static final int qeb = 20;
   private static final int qec = 30;
   private static final int STUCK_TICKS = 50;
   private static final double qee = 0.12;
   private static final double qef = 0.35;
   private static final int MAX_CANDIDATES = 32;
   private static final int qeh = 10;
   private static final double[][] AIM_PROBE_OFFSETS = new double[][]{{0.14, 0.0}, {-0.14, 0.0}, {0.0, 0.14}, {0.0, -0.14}};
   private static final double[][] AIM_FACE_OFFSETS = new double[][]{
      {0.0, 0.0}, {0.27, 0.27}, {-0.27, 0.27}, {0.27, -0.27}, {-0.27, -0.27}, {0.3, 0.0}, {-0.3, 0.0}, {0.0, 0.3}, {0.0, -0.3}
   };
   private static final Field YAW_FIELD = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3941", "F"
   );
   private static final Field PITCH_FIELD = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3925",
      "F"
   );
   private static final double qem = 0.9;
   private static final int qen = 3;
   private static final int qeo = 6;
   private final Random random = new Random();
   private final MineGrid pathfinder = new MineGrid();
   private final OreVeinRoute routeStops = new OreVeinRoute();
   private final MiningStylePredictor dozer = new MiningStylePredictor();
   private final GhostBlockTracker ghosts = new GhostBlockTracker();
   private boolean predicting;
   private final LongOpenHashSet banned = new LongOpenHashSet();
   private final Long2LongOpenHashMap skipUntil = new Long2LongOpenHashMap();
   private final LongOpenHashSet blocked = new LongOpenHashSet();
   private final List<BrokenBlock> recentBreaks = new ArrayList<>();
   private final Long2IntOpenHashMap seenAt = new Long2IntOpenHashMap();
   private final Long2IntOpenHashMap breakCounts = new Long2IntOpenHashMap();
   private final Long2IntOpenHashMap pendingOpens = new Long2IntOpenHashMap();
   private final LongOpenHashSet oreTargets = new LongOpenHashSet();
   private final List<BlockCluster> recentClusters = new ArrayList<>();
   public static volatile Consumer<String> trace;
   private Predicate<BlockState> targetTest = arg -> false;
   private Predicate<ItemStack> junkTest = arg -> false;
   public MineBounds area;
   private WalkerStatus status = WalkerStatus.IDLE;
   private int tick;
   private MinePath route;
   private int routeIndex;
   private boolean replan = true;
   private int replanAt;
   private int idleTicks;
   private boolean unreachable;
   private int minedCount;
   private int revertCount;
   private BlockPos breakTarget;
   private Block breakBlock;
   private boolean breakIsOre;
   private Vec3 aimPoint;
   private Object aimToken;
   private int breakSince;
   private Vec3 walkTarget;
   private boolean walkUphill;
   private boolean walkClose;
   private Vec3 lookPoint;
   private Object lookToken;
   private long lookKey = Long.MIN_VALUE;
   private boolean attacking;
   private int failedClicks;
   private BlockPos clickedTarget;
   private BlockPos clickedPos;
   private Direction clickFace;
   private float clickYaw;
   private float clickPitch;
   private int aimMissTicks;
   private boolean holdingMoveKeys;
   private Vec3 lastPosition;
   private int stillTicks;
   private int stuckRounds;
   private Vec3 avoidPoint;
   private int avoidUntil;
   private SilentAimController aimProfile;
   private NeuralMinerController walkBrain;
   private double brainBoost;
   private boolean legsActive;
   private int legsStuck;
   private int legsCooldown;
   private boolean sprintAllowed;
   private boolean wideTunnels;
   private boolean walkWhileBreaking;
   private boolean holdingSprint;
   private boolean holdingSneak;
   private BlockPos parkTarget;
   private boolean parked;
   private boolean parkLost;
   private boolean guarding;
   private boolean sitWhenParked;
   private BlockPos seatBlock;
   private Vec3 seatPoint;
   private Object seatToken;
   private int sitAttempts;
   private int sitCooldown;
   private Runnable sitCallback = () -> {};
   private static final int qhn = Integer.MIN_VALUE;
   private int descendToY = Integer.MIN_VALUE;
   private int walkSince;
   private long waypointKey = Long.MIN_VALUE;
   private int aimDelay;
   private static final List<AABB> pickEntityBoxes = new ArrayList<>();
   private static final int qht = 4;
   private static final int qhu = 14;
   private static final double qhv = 3.6;
   public static final int[][] GRID_DIRS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
   private static final int SWEEP_PICK = 0;
   private static final int SWEEP_WALK = 1;
   private static final int SWEEP_COLLECT = 2;
   private static final int SWEEP_DOWN = 3;
   private static final int SWEEP_FALL = 4;
   private static final int SWEEP_IDLE = 5;
   private static final int SWEEP_BREAKING = 6;
   private final int[] sweepCounts = new int[7];
   private int lastSweptY = Integer.MIN_VALUE;
   private static final int qig = 4;
   private int nextCountTick;
   private int diamondsLeft = -1;

   public void configure(SilentAimController arg, boolean bl, boolean bl2) {
      this.aimProfile = arg;
      this.sprintAllowed = bl;
      this.wideTunnels = bl2;
      this.dozer.wide(bl2);
      this.pathfinder.tune(bl ? 3.6F : 4.6F, arg == null ? 4.0F : (bl2 ? 0.8F : 1.5F), arg != null ? arg.cap() : 22.0, bl2 ? 0.6F : 0.0F);
   }

   public void target(Predicate<BlockState> predicate) {
      this.targetTest = predicate;
   }

   public void brain(MineModel arg) {
      if (arg == null) {
         this.walkBrain = null;
         this.legsActive = false;
      } else if (this.walkBrain == null || this.walkBrain.model != arg) {
         this.walkBrain = new NeuralMinerController(arg);
      }

      if (this.walkBrain != null) {
         this.walkBrain.boost(this.brainBoost);
      }
   }

   public void boost(double d) {
      this.brainBoost = d;
      if (this.walkBrain != null) {
         this.walkBrain.boost(d);
      }
   }

   public boolean hasBrain() {
      return this.walkBrain != null;
   }

   public NeuralMinerController brain() {
      return this.walkBrain;
   }

   private double turnRate() {
      return this.aimProfile != null ? this.aimProfile.cap() : (this.walkBrain != null ? this.walkBrain.turnRate() : 22.0);
   }

   private static double angleTo(LocalPlayer arg, Vec3 arg2) {
      Vec3 vec = arg2.subtract(arg.getEyePosition());
      double d = AimAngleMath.yawTo(vec.x, vec.z);
      double d2 = AimAngleMath.pitchTo(vec.y, Math.sqrt(vec.x * vec.x + vec.z * vec.z));
      return Math.hypot(Mth.wrapDegrees(d - arg.getYRot()), d2 - arg.getXRot());
   }

   public void predict(boolean bl, Minecraft arg) {
      if (this.predicting && !bl && arg != null) {
         this.ghosts.restore(arg.level);
      }

      this.predicting = bl;
   }

   public void echo(Packet<?> arg) {
      this.ghosts.echo(arg);
   }

   public String predicted() {
      return this.ghosts.describe();
   }

   public void junk(Predicate<ItemStack> predicate) {
      this.junkTest = predicate;
   }

   public void onSit(Runnable runnable) {
      this.sitCallback = runnable;
   }

   public void park(MineBounds arg, BlockPos arg2, boolean bl) {
      this.start(arg);
      this.parkTarget = arg2.immutable();
      this.sitWhenParked = bl;
   }

   public boolean parking() {
      return this.parkTarget != null;
   }

   public boolean parked() {
      return this.parkTarget != null && this.parked;
   }

   public boolean parkLost() {
      return this.parkTarget != null && this.parkLost;
   }

   public void guard(MineBounds arg) {
      this.start(arg);
      this.guarding = true;
   }

   public boolean guarding() {
      return this.guarding && this.status == WalkerStatus.WORKING;
   }

   public void start(MineBounds arg) {
      this.guarding = false;
      this.parkTarget = null;
      this.parked = false;
      this.parkLost = false;
      this.seatBlock = null;
      this.seatPoint = null;
      this.sitAttempts = 0;
      this.sitCooldown = 0;
      this.descendToY = Integer.MIN_VALUE;
      this.waypointKey = Long.MIN_VALUE;
      this.aimDelay = 0;
      this.lastSweptY = Integer.MIN_VALUE;
      this.diamondsLeft = -1;
      this.nextCountTick = 0;
      if (this.area == null || arg == null || !this.area.covers(arg) || !arg.covers(this.area)) {
         this.banned.clear();
      }

      this.breakCounts.clear();
      this.seenAt.clear();
      this.routeStops.clear();
      this.area = arg;
      this.status = arg == null ? WalkerStatus.IDLE : WalkerStatus.WORKING;
      this.skipUntil.clear();
      this.pendingOpens.clear();
      this.recentBreaks.clear();
      this.recentClusters.clear();
      this.oreTargets.clear();
      this.route = null;
      this.replan = true;
      this.idleTicks = 0;
      this.unreachable = false;
      this.breakTarget = null;
      this.walkTarget = null;
      this.stuckRounds = 0;
   }

   public void avoid(Vec3 arg, int i) {
      this.avoidPoint = arg;
      this.avoidUntil = this.tick + i;
      this.replan = true;
   }

   public MineBounds area() {
      return this.area;
   }

   public WalkerStatus status() {
      return this.status;
   }

   public int mined() {
      return this.minedCount;
   }

   public int reverts() {
      return this.revertCount;
   }

   public boolean breaking() {
      return this.breakTarget != null;
   }

   public String dozer() {
      return this.dozer.describe();
   }

   public BlockPos focus() {
      if (this.status != WalkerStatus.WORKING || this.parkTarget != null || this.guarding) {
         return null;
      } else if (this.breakTarget != null && this.breakIsOre) {
         return this.breakTarget;
      } else {
         return this.route == null ? null : this.route.target();
      }
   }

   public String action() {
      if (this.breakTarget != null) {
         return "break " + this.breakTarget.toShortString() + " aim " + formatVec(this.aimPoint);
      } else {
         return this.walkTarget != null
            ? "walk " + formatVec(this.walkTarget) + " look " + formatVec(this.lookPoint)
            : "none";
      }
   }

   private static String formatVec(Vec3 arg) {
      return arg == null
         ? "-"
         : String.format(Locale.ROOT, "%.2f,%.2f,%.2f", arg.x, arg.y, arg.z);
   }

   public void resetCounters() {
      this.minedCount = 0;
      this.revertCount = 0;
      Arrays.fill(this.sweepCounts, 0);
   }

   public void stop(Minecraft arg) {
      this.status = WalkerStatus.IDLE;
      this.routeStops.clear();
      this.area = null;
      this.route = null;
      this.breakTarget = null;
      this.walkTarget = null;
      this.oreTargets.clear();
      if (arg != null) {
         this.ghosts.restore(arg.level);
      }

      this.releaseKeys(arg);
   }

   public void endTick(Minecraft arg, LocalPlayer arg2, AimEngine arg3) {
      this.tick++;
      this.legsActive = false;
      ClientLevel world = arg.level;
      if (world != null) {
         this.ghosts.tick(world, this.tick);
      }

      if (this.area != null && world != null && this.status != WalkerStatus.IDLE) {
         refreshEntityBoxes(world, arg2);
         this.verifyBreaks(world);
         this.collectOres(world, arg2);
         this.recentClusters.removeIf(argx -> this.tick - argx.tick() > this.dozer.lag() + 6);
         if (this.walkBrain != null) {
            this.walkBrain.tick(world, arg2, this.area);
         }

         if (this.area.distanceTo(arg2.position()) > 40.0) {
            this.status = WalkerStatus.FAR;
            this.breakTarget = null;
            this.walkTarget = null;
            this.aimAt(arg, arg2, arg3, null, null);
         } else if (arg.screen == null && arg2.isAlive()) {
            this.trackStillness(arg2);
            if (this.breakTarget != null && this.parkTarget == null && !this.guarding) {
               this.recordSweep(6);
            }

            if (this.breakTarget != null && !this.keepBreaking(world, arg2)) {
               this.breakTarget = null;
               this.replan = this.replan || this.aimProfile == null;
            }

            this.dozer.tick(this.tick, l -> !this.ghosts.isGhost(l) && world.getBlockState(BlockPos.of(l)).isAir());
            BlockPos pos = trapped(world, arg2);
            if (pos != null && this.area.maxX >= this.area.minX && !this.area.contains(pos)) {
               pos = null;
            }

            if (pos != null && !pos.equals(this.breakTarget)) {
               this.trace("trapped in " + pos.toShortString());
               this.startBreak(pos, world.getBlockState(pos).getBlock(), false, quickAimPoint(arg2, pos));
               Inventory playerInventory = arg2.getInventory();
               if (!arg2.getMainHandItem().is(ItemTags.PICKAXES)) {
                  for (int i = 0; i < 9; i++) {
                     if (playerInventory.getItem(i).is(ItemTags.PICKAXES)) {
                        playerInventory.setSelectedSlot(i);
                        break;
                     }
                  }
               }
            }

            if (this.breakTarget == null) {
               this.plan(world, arg2);
            }

            if (this.parked && this.sitWhenParked && this.breakTarget == null && this.walkTarget == null && !arg2.isPassenger()) {
               this.findSeat(world, arg2);
               Vec3 vec = arg2.getEyePosition();
               if (this.seatPoint != null && Math.hypot(this.seatPoint.x - vec.x, this.seatPoint.z - vec.z) > 1.2) {
                  this.aimAt(arg, arg2, arg3, this.seatToken, new Vec3(this.seatPoint.x, vec.y - 0.35, this.seatPoint.z));
               } else {
                  this.aimAt(arg, arg2, arg3, null, null);
               }
            } else {
               if (this.breakTarget != null) {
                  if (!this.walkWhileBreaking) {
                     this.walkTarget = null;
                  }

                  this.aimAt(arg, arg2, arg3, this.aimToken, this.aimPoint);
                  if (this.aimProfile == null) {
                     this.nudgeAim(arg, arg2, arg3);
                  }
               } else if (this.lookPoint != null) {
                  this.aimAt(arg, arg2, arg3, this.lookToken, this.lookPoint);
               } else {
                  this.aimAt(arg, arg2, arg3, null, null);
               }

               this.tickLegs(world, arg2);
            }
         } else {
            this.breakTarget = null;
            this.walkTarget = null;
            this.aimAt(arg, arg2, arg3, null, null);
         }
      } else {
         this.aimAt(arg, arg2, arg3, null, null);
      }
   }

   private void tickLegs(Level arg, LocalPlayer arg2) {
      this.legsActive = false;
      if (this.walkBrain != null) {
         boolean flag = this.walkBrain.hasLegs()
            && this.aimProfile == null
            && this.parkTarget == null
            && !this.guarding
            && this.area.maxX >= this.area.minX
            && this.descendToY == Integer.MIN_VALUE
            && this.walkTarget == null
            && this.tick >= this.legsCooldown
            && !arg2.isPassenger();
         double d = arg2.getX();
         double d2 = arg2.getZ();
         if (flag && (d < this.area.minX - 0.5 || d > this.area.maxX + 1.5 || d2 < this.area.minZ - 0.5 || d2 > this.area.maxZ + 1.5)) {
            flag = false;
         }

         if (!flag) {
            this.walkBrain.stopLegs();
            this.legsStuck = 0;
         } else {
            int i = this.walkBrain.move();
            double d3 = Math.hypot(arg2.getX() - arg2.xo, arg2.getZ() - arg2.zo);
            if (i != 0 && d3 < 0.02) {
               if (++this.legsStuck >= 20) {
                  this.legsStuck = 0;
                  this.legsCooldown = this.tick + 30;
                  this.walkBrain.stopLegs();
                  this.trace("legs stuck at " + arg2.blockPosition().toShortString());
                  return;
               }
            } else {
               this.legsStuck = 0;
            }

            this.walkBrain.planLegs(arg, arg2, this.breakTarget);
            this.legsActive = true;
         }
      }
   }

   private static boolean stepHasFloor(Level arg, LocalPlayer arg2, int i) {
      double d = Math.toRadians(arg2.getYRot());
      double d2 = MineWalkPolicyNet.FWD[i] * -Math.sin(d) + MineWalkPolicyNet.LEFT[i] * Math.cos(d);
      double d3 = MineWalkPolicyNet.FWD[i] * Math.cos(d) + MineWalkPolicyNet.LEFT[i] * Math.sin(d);
      double d4 = Math.hypot(d2, d3);
      if (d4 < 1.0E-6) {
         return false;
      } else {
         int i2 = Mth.floor(arg2.getX() + d2 / d4 * 0.9);
         int i3 = Mth.floor(arg2.getZ() + d3 / d4 * 0.9);
         int i4 = standing(arg, arg2).getY();

         for (int i5 = i4 - 1; i5 >= i4 - 4; i5--) {
            if (!qjs(arg, new BlockPos(i2, i5, i3))) {
               return false;
            }
         }

         return true;
      }
   }

   private void aimAt(Minecraft arg, LocalPlayer arg2, AimEngine arg3, Object object, Vec3 arg4) {
      if (this.aimProfile != null) {
         arg3.assistAt(arg, arg2, null, null, 1);
         this.aimProfile.aim(arg, arg2, object, arg4);
      } else if (this.walkBrain != null && object != null && object == this.aimToken && this.breakTarget != null) {
         arg3.assistBlock(arg, arg2, object, new AABB(this.breakTarget), arg4, -1);
      } else {
         arg3.assistAt(arg, arg2, object, arg4, this.walkBrain != null ? -1 : 1);
      }
   }

   private void nudgeAim(Minecraft arg, LocalPlayer arg2, AimEngine arg3) {
      if (this.aimMissTicks >= 3 && this.tick - this.breakSince >= 4) {
         Vec3 vec = this.aimPoint.subtract(arg2.getEyePosition());
         double d = AimAngleMath.yawTo(vec.x, vec.z);
         double d2 = AimAngleMath.pitchTo(vec.y, Math.sqrt(vec.x * vec.x + vec.z * vec.z));
         double d3 = Mth.wrapDegrees(d - arg2.getYRot());
         double d4 = d2 - arg2.getXRot();
         double d5 = Math.hypot(d3, d4);
         if (!(d5 > 9.0) && !(d5 < 0.05)) {
            double d6 = Math.min(0.55 + this.random.nextDouble() * 0.3, Math.min(3.5, arg3.budgetLeft()) / d5);
            if (!(d6 <= 0.0)) {
               double d7 = TrainingCoordinator.unit(arg);
               if (!(d7 <= 0.0)) {
                  long l = Math.round(d3 * d6 / d7);
                  long l2 = Math.round(d4 * d6 / d7);
                  if (l == 0L && l2 == 0L) {
                     if (Math.abs(d3) >= Math.abs(d4)) {
                        l = (long)Math.signum(d3);
                     } else {
                        l2 = (long)Math.signum(d4);
                     }
                  }

                  double d8 = d7 / 0.15;
                  arg2.turn(l * d8, l2 * d8);
                  arg3.spent(Math.hypot(l * d7, l2 * d7));
               }
            }
         }
      }
   }

   public void startTick(Minecraft arg, LocalPlayer arg2) {
      if (this.status == WalkerStatus.WORKING && arg.screen == null && arg2 != null && arg2.isAlive()) {
         Options options = arg.options;
         if (arg2.isPassenger() && this.parkTarget == null) {
            options.keyUp.setDown(false);
            options.keyDown.setDown(false);
            options.keyLeft.setDown(false);
            options.keyRight.setDown(false);
            options.keyJump.setDown(false);
            this.setSprint(arg, false);
            this.setSneak(arg, true);
            this.holdingMoveKeys = true;
            if (this.attacking) {
               options.keyAttack.setDown(false);
               this.attacking = false;
            }
         } else {
            if (this.holdingSneak) {
               this.setSneak(arg, false);
            }

            if (this.parked && this.sitWhenParked && !arg2.isPassenger()) {
               this.driveToSeat(arg, arg2);
            } else {
               boolean flag = false;
               boolean flag2 = false;
               boolean flag3 = false;
               boolean flag4 = false;
               boolean flag5 = false;
               boolean flag6 = false;
               boolean flag7 = false;
               if ((this.breakTarget == null || this.walkWhileBreaking) && this.walkTarget != null) {
                  Vec3 vec2 = arg2.position();
                  double d = this.walkTarget.x - vec2.x;
                  double d2 = this.walkTarget.z - vec2.z;
                  double d3 = Math.sqrt(d * d + d2 * d2);
                  Vec3 vec = arg2.getDeltaMovement();
                  double d4 = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
                  boolean flag8 = this.walkClose && arg2.onGround() && d3 < d4 * 1.3 + 0.05;
                  if (d3 > 0.12 && !flag8) {
                     double d5 = AimAngleMath.yawTo(d, d2);
                     double d6 = Mth.wrapDegrees(d5 - arg2.getYRot());
                     flag = Math.abs(d6) < 67.5;
                     flag2 = Math.abs(d6) > 112.5;
                     flag4 = d6 > 22.5 && d6 < 157.5;
                     flag3 = d6 < -22.5 && d6 > -157.5;
                  }

                  flag6 = this.walkClose && d3 < 1.6;
                  flag5 = this.walkUphill && arg2.onGround() && d3 < 1.25
                     || this.stillTicks >= 10 && this.stillTicks % 10 == 0 && arg2.onGround() && (flag || flag2 || flag3 || flag4);
               } else if (this.legsActive && this.walkBrain != null && arg.level != null) {
                  int i = this.walkBrain.move();
                  flag = MineWalkPolicyNet.FWD[i] > 0;
                  flag2 = MineWalkPolicyNet.FWD[i] < 0;
                  flag3 = MineWalkPolicyNet.LEFT[i] > 0;
                  flag4 = MineWalkPolicyNet.LEFT[i] < 0;
                  if ((flag || flag2 || flag3 || flag4) && stepHasFloor(arg.level, arg2, i)) {
                     flag4 = false;
                     flag3 = false;
                     flag2 = false;
                     flag = false;
                  }

                  flag5 = this.walkBrain.jump() && arg2.onGround();
                  flag7 = true;
               }

               options.keyUp.setDown(flag);
               options.keyDown.setDown(flag2);
               options.keyLeft.setDown(flag3);
               options.keyRight.setDown(flag4);
               options.keyJump.setDown(flag5);
               this.holdingMoveKeys = flag || flag2 || flag3 || flag4 || flag5;
               this.setSprint(arg, flag7 ? this.walkBrain.sprint() && flag && !flag2 : this.sprintAllowed && flag && !flag2 && !flag6);
               KeyMapping keyBinding = options.keyAttack;
               boolean flag9 = false;
               BlockHitResult hit = null;
               if (this.breakTarget != null) {
                  arg.gameRenderer.pick(1.0F);
                  HitResult hit3 = arg.hitResult;
                  if (hit3 instanceof BlockHitResult hit2 && hit3.getType() == Type.BLOCK && hit2.getBlockPos().equals(this.breakTarget)) {
                     flag9 = true;
                     hit = hit2;
                  }
               }

               if (flag9 && this.aimDelay > 0) {
                  this.aimDelay--;
                  flag9 = false;
                  this.aimMissTicks = 0;
                  if (this.attacking) {
                     keyBinding.setDown(false);
                     this.attacking = false;
                  }
               } else {
                  this.aimMissTicks = this.breakTarget != null && !flag9 ? this.aimMissTicks + 1 : 0;
                  if (flag9 && this.attacking && this.breakTarget.equals(this.clickedTarget) && !arg.gameMode.isDestroying()) {
                     if (++this.failedClicks >= 2) {
                        this.failedClicks = 0;
                        flag9 = false;
                        this.clickedTarget = null;
                     }
                  } else {
                     this.failedClicks = 0;
                  }

                  if (flag9) {
                     if (!this.breakTarget.equals(this.clickedTarget)) {
                        Key obj = KeyBindingHelper.getBoundKeyOf(keyBinding);
                        if (!obj.equals(InputConstants.UNKNOWN)) {
                           KeyMapping.click(obj);
                        }

                        this.clickedTarget = this.breakTarget.immutable();
                        this.clickedPos = this.clickedTarget;
                        this.clickFace = hit.getDirection();
                        this.clickYaw = MappedFieldAccess.getFloat(YAW_FIELD, arg2, arg2.getYRot());
                        this.clickPitch = MappedFieldAccess.getFloat(PITCH_FIELD, arg2, arg2.getXRot());
                     }

                     keyBinding.setDown(true);
                     this.attacking = true;
                  } else if (this.attacking) {
                     keyBinding.setDown(false);
                     this.attacking = false;
                  }
               }
            }
         }
      } else {
         this.releaseKeys(arg);
      }
   }

   private void setSneak(Minecraft arg, boolean bl) {
      KeyMapping keyBinding = arg.options.keyShift;
      if ((Boolean)arg.options.toggleCrouch().get()) {
         if (bl != keyBinding.isDown()) {
            keyBinding.setDown(true);
         }
      } else {
         keyBinding.setDown(bl);
      }

      this.holdingSneak = bl;
   }

   private void driveToSeat(Minecraft arg, LocalPlayer arg2) {
      Options options = arg.options;
      this.setSprint(arg, false);
      if (this.attacking) {
         options.keyAttack.setDown(false);
         this.attacking = false;
      }

      boolean flag = false;
      boolean flag2 = false;
      boolean flag3 = false;
      boolean flag4 = false;
      boolean flag5 = false;
      boolean flag6 = false;
      if (this.seatPoint != null && this.sitAttempts < 3) {
         double d = this.seatPoint.x - arg2.getX();
         double d2 = this.seatPoint.z - arg2.getZ();
         double d3 = Math.sqrt(d * d + d2 * d2);
         Vec3 vec = arg2.getDeltaMovement();
         double d4 = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
         if (d3 > 0.2) {
            double d5 = Mth.wrapDegrees(AimAngleMath.yawTo(d, d2) - arg2.getYRot());
            boolean flag7 = arg2.onGround() && d3 < d4 * 1.5 + 0.04;
            if (!flag7) {
               flag = Math.abs(d5) < 67.5;
               flag2 = Math.abs(d5) > 112.5;
               flag4 = d5 > 22.5 && d5 < 157.5;
               flag3 = d5 < -22.5 && d5 > -157.5;
            }

            flag6 = d3 < 0.9;
            flag5 = arg2.onGround() && arg2.horizontalCollision && this.seatPoint.y > arg2.getY() + 0.6;
            this.sitCooldown = Math.max(this.sitCooldown, 6);
         } else if (arg2.onGround()
            && d4 < 0.02
            && Math.abs(arg2.getX() - arg2.xo) + Math.abs(arg2.getZ() - arg2.zo) < 0.003) {
            if (this.sitCooldown > 0) {
               this.sitCooldown--;
            } else {
               this.sitCallback.run();
               this.sitAttempts++;
               this.sitCooldown = 40;
               this.trace("/sit at " + arg2.blockPosition().toShortString() + " try " + this.sitAttempts);
            }
         }
      }

      options.keyUp.setDown(flag);
      options.keyDown.setDown(flag2);
      options.keyLeft.setDown(flag3);
      options.keyRight.setDown(flag4);
      options.keyJump.setDown(flag5);
      this.holdingMoveKeys = flag || flag2 || flag3 || flag4 || flag5;
      this.setSneak(arg, flag6);
   }

   private void findSeat(Level arg, LocalPlayer arg2) {
      if (!arg2.isPassenger() && this.parkTarget != null) {
         if (this.seatPoint == null || this.seatBlock != null && !isSeatBlock(arg.getBlockState(this.seatBlock))) {
            this.seatBlock = null;
            if (isSeatBlock(arg.getBlockState(this.parkTarget)) && hasHeadroom(arg, this.parkTarget)) {
               this.seatBlock = this.parkTarget;
            } else if (isSeatBlock(arg.getBlockState(this.parkTarget.below())) && hasHeadroom(arg, this.parkTarget.below())) {
               this.seatBlock = this.parkTarget.below();
            } else {
               Vec3 vec = Vec3.atCenterOf(this.parkTarget);
               double d = Double.MAX_VALUE;

               for (int i = -3; i <= 3; i++) {
                  for (int i2 = -2; i2 <= 2; i2++) {
                     for (int i3 = -3; i3 <= 3; i3++) {
                        BlockPos pos = this.parkTarget.offset(i, i2, i3);
                        BlockState state = arg.getBlockState(pos);
                        if (isSeatBlock(state) && hasHeadroom(arg, pos)) {
                           double d2 = Vec3.atCenterOf(pos).distanceTo(vec) + (state.getBlock() instanceof StairBlock ? 0.0 : 1.5);
                           if (d2 < d) {
                              d = d2;
                              this.seatBlock = pos.immutable();
                           }
                        }
                     }
                  }
               }
            }

            if (this.seatBlock != null) {
               VoxelShape voxelShape = arg.getBlockState(this.seatBlock).getCollisionShape(arg, this.seatBlock);
               double d3 = voxelShape.isEmpty() ? 0.0 : voxelShape.max(Axis.Y);
               this.seatPoint = new Vec3(this.seatBlock.getX() + 0.5, this.seatBlock.getY() + d3, this.seatBlock.getZ() + 0.5);
            } else {
               this.seatPoint = new Vec3(this.parkTarget.getX() + 0.5, this.parkTarget.getY(), this.parkTarget.getZ() + 0.5);
            }

            this.seatToken = new Object();
            this.trace(
               "seat "
                  + (this.seatBlock == null ? "spot " + this.parkTarget.toShortString() : this.seatBlock.toShortString())
            );
         }
      }
   }

   private static boolean hasHeadroom(Level arg, BlockPos arg2) {
      return arg.getBlockState(arg2.above()).getCollisionShape(arg, arg2.above()).isEmpty()
         && arg.getBlockState(arg2.above(2)).getCollisionShape(arg, arg2.above(2)).isEmpty();
   }

   private static boolean isSeatBlock(BlockState arg) {
      return arg.getBlock() instanceof StairBlock || arg.getBlock() instanceof SlabBlock;
   }

   private void setSprint(Minecraft arg, boolean bl) {
      KeyMapping keyBinding = arg.options.keySprint;
      if ((Boolean)arg.options.toggleSprint().get()) {
         if (bl != keyBinding.isDown()) {
            keyBinding.setDown(true);
         }
      } else {
         keyBinding.setDown(bl);
      }

      this.holdingSprint = bl;
   }

   public void releaseKeys(Minecraft arg) {
      if (arg != null && arg.options != null && arg.getWindow() != null) {
         Options options = arg.options;
         if (this.holdingSneak) {
            if ((Boolean)options.toggleCrouch().get()) {
               if (options.keyShift.isDown()) {
                  options.keyShift.setDown(true);
               }
            } else {
               options.keyShift.setDown(KeyCodes.isPhysicallyDown(arg, options.keyShift));
            }

            this.holdingSneak = false;
         }

         if (this.holdingSprint) {
            if ((Boolean)options.toggleSprint().get()) {
               if (options.keySprint.isDown()) {
                  options.keySprint.setDown(true);
               }
            } else {
               options.keySprint.setDown(KeyCodes.isPhysicallyDown(arg, options.keySprint));
            }

            this.holdingSprint = false;
         }

         if (this.holdingMoveKeys) {
            for (KeyMapping keyBinding : new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump}) {
               keyBinding.setDown(KeyCodes.isPhysicallyDown(arg, keyBinding));
            }

            this.holdingMoveKeys = false;
         }

         if (this.attacking) {
            options.keyAttack.setDown(KeyCodes.isPhysicallyDown(arg, options.keyAttack));
            this.attacking = false;
         }

         this.clickedTarget = null;
      }
   }

   private boolean keepBreaking(Level arg, LocalPlayer arg2) {
      BlockState state = arg.getBlockState(this.breakTarget);
      if (!state.isAir() && state.getBlock() == this.breakBlock && isSolid(arg, this.breakTarget)) {
         if (this.tick - this.breakSince <= 200 && this.aimMissTicks <= (this.aimProfile != null ? 12 : (this.walkBrain != null ? 14 : 80))) {
            if (this.aimProfile != null ? this.aimMissTicks == 4 || this.aimMissTicks == 8 : (this.walkBrain != null ? this.aimMissTicks == 5 || this.aimMissTicks == 10 : this.aimMissTicks == 30 || this.aimMissTicks == 55)) {
               Vec3 vec = this.bestAim(arg, arg2, this.breakTarget);
               if (vec == null) {
                  return false;
               }

               this.aimPoint = vec;
               this.aimToken = new Object();
            }

            if ((this.tick - this.breakSince) % 5 == 0 || this.aimProfile != null && this.aimMissTicks > 0) {
               Vec3 vec3 = arg2.getEyePosition();
               if (this.aimPoint.distanceTo(vec3) > 4.4 || !lineOfSight(arg, arg2, vec3, this.breakTarget, this.aimPoint)) {
                  Vec3 vec2 = this.bestAim(arg, arg2, this.breakTarget);
                  if (vec2 == null) {
                     return false;
                  }

                  this.aimPoint = vec2;
               }
            }

            return true;
         } else {
            this.trace(
               (this.tick - this.breakSince > 200 ? "break timeout " : "aim failed ")
                  + this.breakTarget.toShortString()
            );
            this.skipFor(this.breakTarget, this.aimProfile != null ? 100 : (this.walkBrain != null ? 200 : 600));
            if (this.route != null && this.aimProfile == null && this.walkBrain == null) {
               this.skipFor(this.route.target(), 600);
            }

            return false;
         }
      } else {
         if (state.isAir()) {
            this.onBlockBroken(arg, arg2);
         }

         return false;
      }
   }

   private void onBlockBroken(Level arg, LocalPlayer arg2) {
      long l2 = this.breakTarget.asLong();
      this.recentBreaks.add(new BrokenBlock(l2, this.breakBlock, this.tick));
      if (this.wideTunnels && this.clickFace != null && this.breakTarget.equals(this.clickedPos)) {
         this.clickedPos = null;
         int i6 = this.clickFace.getAxis().ordinal();
         double[] ds = MiningStylePredictor.lookAxes(this.clickYaw, this.clickPitch);
         LongOpenHashSet longOpenHashSet2 = new LongOpenHashSet();
         int i = this.dozer.lag() + 3;

         for (int i2 = -1; i2 <= 1; i2++) {
            for (int i3 = -1; i3 <= 1; i3++) {
               for (int i4 = -1; i4 <= 1; i4++) {
                  if (i2 != 0 || i3 != 0 || i4 != 0) {
                     int[] is = new int[]{i2, i3, i4};
                     boolean flag = is[i6] == 0;

                     for (int i5 = 0; i5 < 3 && !flag; i5++) {
                        flag = ds[i5] > 0.0 && is[i5] == 0;
                     }

                     long l3 = BlockPos.offset(l2, i2, i3, i4);
                     if (flag && this.area.contains(BlockPos.getX(l3), BlockPos.getY(l3), BlockPos.getZ(l3))) {
                        longOpenHashSet2.add(l3);
                        if (this.dozer.expect(l3, l2, i6, ds) >= 0.5) {
                           this.pendingOpens.put(l3, this.tick + i);
                        }
                     }
                  }
               }
            }
         }

         longOpenHashSet2.add(l2);
         this.dozer.exclude(longOpenHashSet2);
         if (!this.dozer.probing()) {
            LongOpenHashSet longOpenHashSet3 = new LongOpenHashSet();

            for (BlockCluster qdo2 : this.recentClusters) {
               longOpenHashSet3.addAll(qdo2.blocks());
            }

            this.dozer.open(l2, this.tick, i6, ds, l -> this.canMine(arg, l), longOpenHashSet3);
         }

         this.recentClusters.add(new BlockCluster(this.tick, longOpenHashSet2));
         this.placeGhosts(arg, arg2, l2, i6, ds, longOpenHashSet2);
      } else {
         LongOpenHashSet longOpenHashSet = new LongOpenHashSet();
         longOpenHashSet.add(l2);
         this.dozer.exclude(longOpenHashSet);
      }
   }

   private void placeGhosts(Level arg, LocalPlayer arg2, long l, int i, double[] ds, LongOpenHashSet longOpenHashSet) {
      if (this.predicting && this.dozer.votes() >= 3 && arg2 != null) {
         LongOpenHashSet longOpenHashSet2 = floorBelow(arg, arg2, standing(arg, arg2).getY());
         AABB box = arg2.getBoundingBox().inflate(0.05);
         int i2 = this.tick + this.dozer.lag() * 2 + 6;
         LongIterator longIterator = longOpenHashSet.iterator();

         while (longIterator.hasNext()) {
            long l2 = longIterator.nextLong();
            if (l2 != l && !longOpenHashSet2.contains(l2) && this.canMine(arg, l2) && !(this.dozer.expect(l2, l, i, ds) < 0.9)) {
               BlockPos pos = BlockPos.of(l2);
               if (!new AABB(pos).intersects(box)) {
                  this.ghosts.ghost(arg, pos, i2);
               }
            }
         }
      }
   }

   private boolean canMine(Level arg, long l) {
      BlockPos pos = BlockPos.of(l);
      if (this.area != null && this.area.contains(pos) && !this.banned.contains(l)) {
         BlockState state = arg.getBlockState(pos);
         return !state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(arg, pos) >= 0.0F;
      } else {
         return false;
      }
   }

   private void collectOres(Level arg, LocalPlayer arg2) {
      if (!this.oreTargets.isEmpty()) {
         Vec3 vec = arg2.getEyePosition();
         LongIterator longIterator = this.oreTargets.iterator();

         while (longIterator.hasNext()) {
            long l = longIterator.nextLong();
            BlockPos pos = BlockPos.of(l);
            BlockState state = arg.getBlockState(pos);
            if (state.isAir()) {
               if (!this.ghosts.isGhost(l)) {
                  this.minedCount++;
                  longIterator.remove();
               }
            } else if (!this.targetTest.test(state) || Vec3.atCenterOf(pos).distanceToSqr(vec) > 81.0) {
               longIterator.remove();
            }
         }
      }
   }

   private void plan(Level arg, LocalPlayer arg2) {
      if (this.guarding) {
         this.walkTarget = null;
         this.lookPoint = null;
      } else if (this.parkTarget != null && this.parked && standing(arg, arg2).distSqr(this.parkTarget) <= 25.0) {
         this.walkTarget = null;
         this.lookPoint = null;
      } else if (this.parkTarget == null && (this.aimProfile != null || this.walkBrain != null) && this.area.maxX >= this.area.minX) {
         this.sweepTick(arg, arg2);
      } else if (this.parkTarget == null && this.aimProfile != null && this.pickBest(arg, arg2)) {
         this.idleTicks = 0;
      } else if (arg2.onGround() || arg2.isInWater() || arg2.onClimbable()) {
         BlockPos pos = standing(arg, arg2);
         if (this.route != null && !this.replan && this.tick < this.replanAt) {
            int i = this.indexOnPath(pos);
            if (i < 0) {
               this.trace("off path at " + pos.toShortString());
               this.replan = true;
            } else {
               this.routeIndex = i;
            }
         }

         if (this.parkTarget == null && this.route != null && !this.replan && !this.targetStillThere(arg, this.route.target())) {
            this.trace("target gone " + this.route.target().toShortString());
            this.replan = true;
         }

         if (this.route == null || this.replan || this.tick >= this.replanAt) {
            this.replan(arg, arg2);
         }

         if (this.parkTarget != null) {
            if (this.route == null) {
               this.walkTarget = null;
               this.lookPoint = null;
               if (pos.distSqr(this.parkTarget) <= 25.0) {
                  this.parked = true;
               } else if (!this.parked) {
                  this.parkLost = true;
               }
            } else if (this.routeIndex >= this.pathLength() - 1) {
               if (!this.parked) {
                  this.trace("parked at " + pos.toShortString());
               }

               this.parked = true;
               this.walkTarget = null;
               this.lookPoint = null;
            } else {
               this.parked = false;
               this.followPath(arg, arg2, false);
            }
         } else if (this.route == null) {
            this.walkTarget = null;
            this.lookPoint = null;
            if (!this.unreachable && ++this.idleTicks > 30) {
               this.status = WalkerStatus.DONE;
            }
         } else {
            this.idleTicks = 0;
            BlockPos pos3 = this.route.target();
            if (this.pendingOpens.getOrDefault(pos3.asLong(), 0) > this.tick) {
               this.walkTarget = null;
            } else {
               Vec3 vec = arg2.getEyePosition();
               boolean flag = this.routeIndex >= this.pathLength() - 1;
               if (flag || Vec3.atCenterOf(pos3).distanceTo(vec) <= 4.2) {
                  Vec3 vec2 = this.bestAim(arg, arg2, pos3);
                  if (vec2 != null) {
                     this.startBreak(pos3, arg.getBlockState(pos3).getBlock(), true, vec2);
                     return;
                  }

                  if (flag) {
                     BlockPos pos2 = obstructingBlock(arg, arg2, vec, pos3);
                     if (pos2 != null && this.canBreak(arg, pos2)) {
                        this.breakWithFallback(arg, arg2, pos2, false);
                        if (this.breakTarget != null) {
                           return;
                        }
                     }

                     this.skipFor(pos3, 400);
                     this.replan = true;
                     this.walkTarget = null;
                     return;
                  }
               }

               this.followPath(arg, arg2, true);
            }
         }
      }
   }

   private void sweepTick(Level arg, LocalPlayer arg2) {
      boolean flag = arg2.onGround() || arg2.isInWater() || arg2.onClimbable();
      if (!flag) {
         this.walkTarget = null;
         this.lookPoint = null;
         if (this.descendToY != Integer.MIN_VALUE) {
            int i2 = this.blockingYBelow(arg, arg2);
            if (i2 != Integer.MIN_VALUE && i2 + 1 > this.descendToY) {
               this.tryBreak(arg, arg2, this.blockingBlockAt(arg, arg2, i2));
            }
         }

         this.recordSweep(4);
      } else {
         BlockPos pos = standing(arg, arg2);
         int i = pos.getY();
         if (this.descendToY != Integer.MIN_VALUE) {
            if (i > this.descendToY && this.tryBreak(arg, arg2, this.blockingBlockAt(arg, arg2, i - 1))) {
               this.idleTicks = 0;
               this.recordSweep(3);
               return;
            }

            this.descendToY = Integer.MIN_VALUE;
         }

         if (this.tick >= this.nextCountTick) {
            this.nextCountTick = this.tick + 20;
            this.diamondsLeft = this.countTargets(arg);
         }

         if (this.diamondsLeft >= 0 && this.diamondsLeft <= 4) {
            this.trace("only " + this.diamondsLeft + " diamonds left: done");
            this.walkTarget = null;
            this.lookPoint = null;
            this.status = WalkerStatus.DONE;
         } else {
            boolean flag2 = this.walkTarget != null && this.tick - this.walkSince < 8;
            if (this.walkBrain != null ? !this.pickRanked(arg, arg2, i, flag2) && !this.pickReachable(arg, arg2, i, flag2) : !this.pickReachable(arg, arg2, i, flag2)) {
               if (this.walkNearby(arg, arg2, i)) {
                  this.idleTicks = 0;
                  this.recordSweep(1);
               } else if (this.refreshSkips(arg, i)) {
                  this.recordSweep(5);
               } else {
                  if (i > this.area.minY) {
                     BlockPos pos2 = this.blockingBlockAt(arg, arg2, i - 1);
                     if (pos2 != null && this.tryBreak(arg, arg2, pos2)) {
                        this.descendToY = Math.max(this.area.minY, i - 3);
                        this.idleTicks = 0;
                        this.trace("down from " + i + " to " + this.descendToY);
                        this.recordSweep(3);
                        return;
                     }

                     if (this.walkFloor(arg, arg2, i)) {
                        this.idleTicks = 0;
                        this.recordSweep(1);
                        return;
                     }
                  }

                  this.walkTarget = null;
                  this.lookPoint = null;
                  this.recordSweep(5);
                  if (++this.idleTicks > 30) {
                     this.status = WalkerStatus.DONE;
                  }
               }
            } else {
               this.idleTicks = 0;
               this.recordSweep(0);
            }
         }
      }
   }

   private void recordSweep(int i) {
      this.sweepCounts[i]++;
   }

   private int countTargets(Level arg) {
      int i = 0;
      MutableBlockPos obj = new MutableBlockPos();

      for (int i2 = this.area.minX; i2 <= this.area.maxX; i2++) {
         for (int i3 = this.area.minZ; i3 <= this.area.maxZ; i3++) {
            for (int i4 = this.area.minY; i4 <= this.area.maxY; i4++) {
               if (this.targetTest.test(arg.getBlockState(obj.set(i2, i4, i3))) && !this.banned.contains(obj.asLong())) {
                  i++;
               }
            }
         }
      }

      return i;
   }

   public int diamondsLeft() {
      return this.diamondsLeft;
   }

   public String sweepStats() {
      String[] texts = new String[]{
         "pick",
         "walk",
         "collect",
         "down",
         "fall",
         "idle",
         "breaking"
      };
      StringBuilder stringBuilder = new StringBuilder();

      for (int i = 0; i < texts.length; i++) {
         stringBuilder.append(texts[i]).append(' ').append(this.sweepCounts[i]).append(i + 1 < texts.length ? " " : "");
      }

      return stringBuilder.toString();
   }

   private boolean refreshSkips(Level arg, int i) {
      if (this.lastSweptY == i) {
         return false;
      } else {
         this.lastSweptY = i;
         boolean flag = false;
         int i2 = Math.min(this.area.maxY, i + 4);
         ObjectIterator objectIterator = this.skipUntil.long2LongEntrySet().fastIterator();

         while (objectIterator.hasNext()) {
            Entry entry = (Entry)objectIterator.next();
            int i3 = BlockPos.getY(entry.getLongKey());
            if (entry.getLongValue() > this.tick && i3 >= i && i3 <= i2) {
               objectIterator.remove();
               flag = true;
            }
         }

         return flag;
      }
   }

   private BlockPos blockingBlockAt(Level arg, LocalPlayer arg2, int i) {
      AABB box = arg2.getBoundingBox();
      BlockPos pos = null;
      double d = Double.MAX_VALUE;

      for (int i2 = Mth.floor(box.minX + 0.001); i2 <= Mth.floor(box.maxX - 0.001); i2++) {
         for (int i3 = Mth.floor(box.minZ + 0.001); i3 <= Mth.floor(box.maxZ - 0.001); i3++) {
            BlockPos pos2 = new BlockPos(i2, i, i3);
            BlockState state = arg.getBlockState(pos2);
            if (!state.getCollisionShape(arg, pos2).isEmpty()) {
               if (!this.area.contains(pos2)
                  || !isMineable(arg, pos2, state)
                  || this.banned.contains(pos2.asLong())
                  || this.skipUntil.getOrDefault(pos2.asLong(), 0L) > this.tick) {
                  return null;
               }

               double d2 = (i2 + 0.5 - arg2.getX()) * (i2 + 0.5 - arg2.getX())
                  + (i3 + 0.5 - arg2.getZ()) * (i3 + 0.5 - arg2.getZ());
               if (d2 < d) {
                  d = d2;
                  pos = pos2;
               }
            }
         }
      }

      return pos;
   }

   private int blockingYBelow(Level arg, LocalPlayer arg2) {
      AABB box = arg2.getBoundingBox();
      int i = Mth.floor(arg2.getY() - 0.001);

      for (int i2 = i; i2 >= i - 4; i2--) {
         for (int i3 = Mth.floor(box.minX + 0.001); i3 <= Mth.floor(box.maxX - 0.001); i3++) {
            for (int i4 = Mth.floor(box.minZ + 0.001); i4 <= Mth.floor(box.maxZ - 0.001); i4++) {
               BlockPos pos = new BlockPos(i3, i2, i4);
               if (!arg.getBlockState(pos).getCollisionShape(arg, pos).isEmpty()) {
                  return i2;
               }
            }
         }
      }

      return Integer.MIN_VALUE;
   }

   private boolean tryBreak(Level arg, LocalPlayer arg2, BlockPos arg3) {
      if (arg3 == null) {
         return false;
      } else if (this.pendingOpens.getOrDefault(arg3.asLong(), 0) > this.tick) {
         this.walkTarget = null;
         return true;
      } else {
         Vec3 vec = null;

         for (BlockAimOption qda2 : this.aimOptions(arg, arg2, arg3)) {
            if (qda2.axis() == Axis.Y.ordinal() && qda2.point().y < arg2.getEyeY()) {
               vec = qda2.point();
               break;
            }
         }

         if (vec == null) {
            vec = this.bestAim(arg, arg2, arg3);
         }

         if (vec == null) {
            return false;
         } else {
            BlockState state = arg.getBlockState(arg3);
            this.startBreak(arg3, state.getBlock(), this.targetTest.test(state), vec);
            this.walkTarget = null;
            this.lookPoint = null;
            return true;
         }
      }
   }

   private boolean pickReachable(Level arg, LocalPlayer arg2, int i, boolean bl) {
      Vec3 vec = arg2.getEyePosition();
      int i2 = Mth.floor(vec.x);
      int i3 = Mth.floor(vec.z);
      int i4 = Math.max(this.area.minY, i);
      int i5 = Math.min(this.area.maxY, Mth.floor(vec.y + 4.4));
      LongOpenHashSet longOpenHashSet = floorBelow(arg, arg2, i);
      LongArrayList longArrayList = new LongArrayList();
      DoubleArrayList doubleArrayList = new DoubleArrayList();
      MutableBlockPos obj = new MutableBlockPos();
      double d = 24.010000000000005;

      for (int i6 = i2 - 5; i6 <= i2 + 5; i6++) {
         for (int i7 = i3 - 5; i7 <= i3 + 5; i7++) {
            for (int i8 = i4; i8 <= i5; i8++) {
               if (this.area.contains(i6, i8, i7)) {
                  BlockState state = arg.getBlockState(obj.set(i6, i8, i7));
                  if (isMineable(arg, obj, state)) {
                     long l = BlockPos.asLong(i6, i8, i7);
                     if (this.targetTest.test(state)) {
                        this.oreTargets.add(l);
                     }

                     double d2 = i6 + 0.5 - vec.x;
                     double d3 = i8 + 0.5 - vec.y;
                     double d4 = i7 + 0.5 - vec.z;
                     if (!(d2 * d2 + d3 * d3 + d4 * d4 > d) && !this.isBlocked(l) && hasOpenSide(arg, obj)) {
                        double d5 = angleTo(arg2, new Vec3(i6 + 0.5, i8 + 0.5, i7 + 0.5));
                        double d6 = i8 == i + 1 ? 3.0 : (i8 == i ? 1.2 : 1.8);
                        longArrayList.add(l);
                        doubleArrayList.add(this.oreValue(state) * d6 / turnPenalty(d5));
                     }
                  }
               }
            }
         }
      }

      if (longArrayList.isEmpty()) {
         return false;
      } else {
         Integer[] nums = new Integer[longArrayList.size()];

         for (int i10 = 0; i10 < nums.length; i10++) {
            nums[i10] = i10;
         }

         Arrays.sort(nums, (integer, integer2) -> Double.compare(doubleArrayList.getDouble(integer2), doubleArrayList.getDouble(integer)));
         BlockAimOption qda3 = null;
         double d9 = 0.0;
         boolean flag = false;

         for (int i9 = 0; i9 < Math.min(14, nums.length); i9++) {
            long l2 = longArrayList.getLong(nums[i9]);
            BlockPos pos2 = BlockPos.of(l2);
            BlockState state2 = arg.getBlockState(pos2);

            for (BlockAimOption qda2 : this.aimOptions(arg, arg2, pos2)) {
               double d10 = turnPenalty(qda2.turn());
               double d11 = this.veinValue(arg, pos2, state2, qda2.axis(), qda2.look(), i, longOpenHashSet, obj) / d10;
               double d7 = qda2.turn() < 2.0
                  ? 0.0
                  : this.veinValue(arg, pos2, state2, qda2.axis(), MiningStylePredictor.lookAxes(qda2.yaw(), qda2.pitch()), i, longOpenHashSet, obj) / (d10 + 1.0);
               double d8 = Math.max(d11, d7);
               if (d8 > d9) {
                  d9 = d8;
                  qda3 = qda2;
                  flag = d7 > d11;
               }
            }
         }

         if (qda3 == null) {
            return false;
         } else {
            BlockState state3 = arg.getBlockState(qda3.pos());
            this.beginBreak(qda3.pos(), state3.getBlock(), this.targetTest.test(state3), qda3.point(), bl);
            this.aimDelay = flag ? 1 : 0;
            return true;
         }
      }
   }

   private boolean pickRanked(Level arg, LocalPlayer arg2, int i, boolean bl) {
      BlockPos pos2 = null;
      if (!this.recentBreaks.isEmpty()) {
         BrokenBlock qcu2 = this.recentBreaks.get(this.recentBreaks.size() - 1);
         if (this.tick - qcu2.tick() <= 40) {
            pos2 = BlockPos.of(qcu2.pos());
         }
      }

      long[] ls = this.walkBrain
         .rank(arg, arg2, this.area, l -> this.skipUntil.getOrDefault(l, 0L) > this.tick || this.banned.contains(l), l -> this.pendingOpens.getOrDefault(l, 0) > this.tick, pos2, 6);
      if (ls.length == 0) {
         return false;
      } else {
         LongOpenHashSet longOpenHashSet = floorBelow(arg, arg2, i);
         MutableBlockPos obj = new MutableBlockPos();

         for (long l2 : ls) {
            BlockPos pos3 = BlockPos.of(l2);
            BlockState state = arg.getBlockState(pos3);
            if (this.area.contains(pos3) && !this.isBlocked(l2) && isMineable(arg, pos3, state)) {
               BlockAimOption qda2 = null;
               double d = Double.NEGATIVE_INFINITY;
               boolean flag = false;

               for (BlockAimOption qda3 : this.aimOptions(arg, arg2, pos3)) {
                  double d2 = turnPenalty(qda3.turn());
                  double d3 = this.veinValue(arg, pos3, state, qda3.axis(), qda3.look(), i, longOpenHashSet, obj) / d2;
                  double d4 = qda3.turn() < 2.0
                     ? Double.NEGATIVE_INFINITY
                     : this.veinValue(arg, pos3, state, qda3.axis(), MiningStylePredictor.lookAxes(qda3.yaw(), qda3.pitch()), i, longOpenHashSet, obj) / (d2 + 1.0);
                  double d5 = Math.max(d3, d4);
                  if (qda2 == null || d5 > d) {
                     qda2 = qda3;
                     d = d5;
                     flag = d4 > d3;
                  }
               }

               if (qda2 != null) {
                  this.beginBreak(pos3, state.getBlock(), this.targetTest.test(state), qda2.point(), bl);
                  this.aimDelay = flag ? 1 : 0;
                  return true;
               }
            }
         }

         return false;
      }
   }

   private double veinValue(Level arg, BlockPos arg2, BlockState arg3, int i, double[] ds, int j, LongOpenHashSet longOpenHashSet, MutableBlockPos arg4) {
      long l = arg2.asLong();
      double d = this.oreValue(arg3);

      for (int i2 = -1; i2 <= 1; i2++) {
         for (int i3 = -1; i3 <= 1; i3++) {
            for (int i4 = -1; i4 <= 1; i4++) {
               if (i2 != 0 || i3 != 0 || i4 != 0) {
                  int i5 = arg2.getX() + i2;
                  int i6 = arg2.getY() + i3;
                  int i7 = arg2.getZ() + i4;
                  if (this.area.contains(i5, i6, i7)) {
                     long l2 = BlockPos.asLong(i5, i6, i7);
                     if (!this.isBlocked(l2)) {
                        BlockState state = arg.getBlockState(arg4.set(i5, i6, i7));
                        if (isMineable(arg, arg4, state)) {
                           double d2 = this.dozer.expect(l2, l, i, ds);
                           if (!(d2 <= 0.0)) {
                              if (i6 < j) {
                                 d -= (longOpenHashSet.contains(l2) ? 8.0 : 0.7) * d2;
                              } else {
                                 d += this.oreValue(state) * d2;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return d;
   }

   private static double turnPenalty(double d) {
      return 1.0 + d / 55.0 + Math.max(0.0, d - 60.0) / 40.0;
   }

   private static LongOpenHashSet floorBelow(Level arg, LocalPlayer arg2, int i) {
      LongOpenHashSet longOpenHashSet = new LongOpenHashSet();
      AABB box = arg2.getBoundingBox();

      for (int i2 = Mth.floor(box.minX + 0.001); i2 <= Mth.floor(box.maxX - 0.001); i2++) {
         for (int i3 = Mth.floor(box.minZ + 0.001); i3 <= Mth.floor(box.maxZ - 0.001); i3++) {
            longOpenHashSet.add(BlockPos.asLong(i2, i - 1, i3));
         }
      }

      return longOpenHashSet;
   }

   private static boolean isMineable(Level arg, BlockPos arg2, BlockState arg3) {
      return !arg3.isAir() && arg3.getFluidState().isEmpty() && arg3.getDestroySpeed(arg, arg2) >= 0.0F && !arg3.getCollisionShape(arg, arg2).isEmpty();
   }

   private static boolean hasOpenSide(Level arg, BlockPos arg2) {
      for (Direction direction : Direction.values()) {
         BlockPos pos = arg2.relative(direction);
         if (arg.getBlockState(pos).getShape(arg, pos).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public static boolean qjs(Level arg, BlockPos arg2) {
      return arg.getBlockState(arg2).getCollisionShape(arg, arg2).isEmpty();
   }

   private boolean walkNearby(Level arg, LocalPlayer arg2, int i) {
      WalkableGrid qdk2 = new WalkableGrid(this, arg, arg2, i);
      if (qdk2.start < 0) {
         return false;
      } else {
         long[] ls = new long[qdk2.w * qdk2.d];
         Arrays.fill(ls, Long.MIN_VALUE);
         MutableBlockPos obj = new MutableBlockPos();
         int i2 = Math.min(this.area.maxY, i + 4);
         boolean flag = false;

         for (int i3 = this.area.minX; i3 <= this.area.maxX; i3++) {
            for (int i4 = this.area.minZ; i4 <= this.area.maxZ; i4++) {
               for (int i5 = Math.max(this.area.minY, i); i5 <= i2; i5++) {
                  long l = BlockPos.asLong(i3, i5, i4);
                  if (!this.isBlocked(l) && isMineable(arg, obj.set(i3, i5, i4), arg.getBlockState(obj))) {
                     flag = true;

                     for (int i6 = i3 - 3; i6 <= i3 + 3; i6++) {
                        for (int i7 = i4 - 3; i7 <= i4 + 3; i7++) {
                           int i8 = qdk2.index(i6, i7);
                           if (i8 >= 0 && ls[i8] == Long.MIN_VALUE) {
                              double d2 = i3 - i6;
                              double d3 = i5 + 0.5 - (i + 1.62);
                              double d4 = i4 - i7;
                              if (d2 * d2 + d3 * d3 + d4 * d4 <= 12.96) {
                                 ls[i8] = l;
                              }
                           }
                        }
                     }
                     break;
                  }
               }
            }
         }

         if (!flag) {
            return false;
         } else {
            if (this.waypointKey != Long.MIN_VALUE && this.tick - this.walkSince <= 2) {
               BlockPos pos = BlockPos.of(this.waypointKey);
               if (Vec3.atCenterOf(pos).distanceTo(arg2.getEyePosition()) <= 3.9) {
                  this.skipFor(pos, 400);
                  this.waypointKey = Long.MIN_VALUE;
               }
            }

            int[] is = qdk2.path(ix -> ix != qdk2.start && ls[ix] != Long.MIN_VALUE && this.skipUntil.getOrDefault(ls[ix], 0L) <= this.tick);
            if (is == null) {
               return false;
            } else {
               long l2 = ls[is[is.length - 1]];
               this.setWalkTarget(qdk2.waypoint(arg2, is), is.length <= 3, l2, Vec3.atCenterOf(BlockPos.of(l2)));
               return true;
            }
         }
      }
   }

   private boolean walkFloor(Level arg, LocalPlayer arg2, int i) {
      WalkableGrid qdk2 = new WalkableGrid(this, arg, arg2, i);
      if (qdk2.start < 0) {
         return false;
      } else {
         MutableBlockPos obj = new MutableBlockPos();
         int[] is = qdk2.path(
            j -> {
               if (j == qdk2.start) {
                  return false;
               } else {
                  int var6x = qdk2.cellX(j);
                  int var7x = qdk2.cellZ(j);
                  return this.area.contains(var6x, i - 1, var7x) && !this.isBlocked(BlockPos.asLong(var6x, i - 1, var7x))
                     ? isMineable(arg, obj.set(var6x, i - 1, var7x), arg.getBlockState(obj))
                     : false;
               }
            }
         );
         if (is == null) {
            return false;
         } else {
            int i2 = is[is.length - 1];
            Vec3 vec = is.length <= 2 ? new Vec3(qdk2.cellX(i2) + 0.5, i, qdk2.cellZ(i2) + 0.5) : qdk2.waypoint(arg2, is);
            this.setWalkTarget(
               vec,
               true,
               BlockPos.asLong(qdk2.cellX(i2), i - 1, qdk2.cellZ(i2)),
               new Vec3(qdk2.cellX(i2) + 0.5, i - 0.5, qdk2.cellZ(i2) + 0.5)
            );
            return true;
         }
      }
   }

   private void setWalkTarget(Vec3 arg, boolean bl, long l, Vec3 arg2) {
      if (l != this.waypointKey) {
         this.waypointKey = l;
         this.lookToken = new Object();
      } else if (this.stillTicks > 40) {
         this.stillTicks = 0;
         this.skipFor(BlockPos.of(l), 400);
      }

      this.walkTarget = arg;
      this.walkSince = this.tick;
      this.walkUphill = false;
      this.walkClose = bl;
      this.lookPoint = arg2;
   }

   private void followPath(Level arg, LocalPlayer arg2, boolean bl) {
      BlockPos pos = this.route.target();
      int i = this.route.path()[this.routeIndex * 3];
      int i2 = this.route.path()[this.routeIndex * 3 + 1];
      int i3 = this.route.path()[this.routeIndex * 3 + 2];
      int i4 = this.route.path()[(this.routeIndex + 1) * 3];
      int i5 = this.route.path()[(this.routeIndex + 1) * 3 + 1];
      int i6 = this.route.path()[(this.routeIndex + 1) * 3 + 2];
      int i7 = this.extendStepIndex(arg, i, i2, i3, i4, i5, i6);
      int i8 = this.route.path()[i7 * 3];
      int i9 = this.route.path()[i7 * 3 + 2];
      Vec3 vec = new Vec3(i8 + 0.5, i5, i9 + 0.5);
      if (bl && this.usesClearStep()) {
         int i12 = this.clearStep(arg, arg2);
         if (i12 < 0) {
            this.trace(
               "blocked step "
                  + i
                  + ","
                  + i2
                  + ","
                  + i3
                  + " -> "
                  + i4
                  + ","
                  + i5
                  + ","
                  + i6
            );
            this.replan = true;
            this.walkTarget = null;
            return;
         }

         if (i12 > 0) {
            this.walkTarget = i12 == 2 ? null : vec;
            this.walkUphill = i5 > i2;
            this.walkClose = true;
            return;
         }
      } else {
         for (BlockPos pos2 : this.stepBlocks(i, i2, i3, i4, i5, i6)) {
            if (blocksStep(arg, pos2)) {
               if (!this.canBreak(arg, pos2)) {
                  this.trace(
                     "blocked "
                        + pos2.toShortString()
                        + " step "
                        + i
                        + ","
                        + i2
                        + ","
                        + i3
                        + " -> "
                        + i4
                        + ","
                        + i5
                        + ","
                        + i6
                  );
                  this.replan = true;
                  this.walkTarget = null;
                  return;
               }

               this.breakWithFallback(arg, arg2, pos2, false);
               if (this.breakTarget != null) {
                  return;
               }

               this.trace(
                  "no aim "
                     + pos2.toShortString()
                     + " step "
                     + i
                     + ","
                     + i2
                     + ","
                     + i3
                     + " -> "
                     + i4
                     + ","
                     + i5
                     + ","
                     + i6
               );
               this.replan = true;
               return;
            }
         }
      }

      if (this.stillTicks > 50) {
         this.trace(
            "stuck at "
               + arg2.blockPosition().toShortString()
               + " to "
               + i4
               + ","
               + i5
               + ","
               + i6
         );
         this.stillTicks = 0;
         if (++this.stuckRounds >= 3) {
            if (this.parkTarget != null) {
               this.parked = true;
            } else {
               this.skipFor(pos, 600);
            }

            this.stuckRounds = 0;
         }

         this.replan = true;
         this.walkTarget = null;
      } else {
         this.walkClose = i5 <= i2 && (i7 >= this.pathLength() - 1 || this.isCorner(i7));
         if (this.walkTarget == null || this.walkTarget.x != vec.x || this.walkTarget.y != vec.y || this.walkTarget.z != vec.z) {
            this.trace(
               "walk "
                  + i
                  + ","
                  + i2
                  + ","
                  + i3
                  + " -> "
                  + i8
                  + ","
                  + i5
                  + ","
                  + i9
            );
         }

         this.walkTarget = vec;
         this.walkUphill = i5 > i2;
         int i13 = Math.min(this.pathLength() - 1, this.routeIndex + 3);
         int i14 = this.route.path()[i13 * 3];
         int i10 = this.route.path()[i13 * 3 + 1];
         int i11 = this.route.path()[i13 * 3 + 2];
         Vec3 vec2 = arg2.getEyePosition();
         if (bl && this.aimProfile != null && sameDirection(vec2, i14, i11, pos)) {
            long l2 = pos.asLong() ^ 25214903917L;
            if (l2 != this.lookKey || this.lookPoint == null) {
               this.lookKey = l2;
               this.lookToken = new Object();
               this.lookPoint = Vec3.atCenterOf(pos);
            }
         } else {
            long l = BlockPos.asLong(i14, i10, i11);
            if (l != this.lookKey || this.lookPoint == null) {
               this.lookKey = l;
               this.lookToken = new Object();
               Vec3 vec3 = new Vec3(i14 + 0.5, i10 + (this.aimProfile != null ? 1.45 : 0.9), i11 + 0.5);
               Vec3 vec4 = vec3.subtract(vec2);
               double d = Math.sqrt(vec4.x * vec4.x + vec4.z * vec4.z);
               if (d < 1.5) {
                  double d2 = i4 - i;
                  double d3 = i6 - i3;
                  double d4 = Math.sqrt(d2 * d2 + d3 * d3);
                  if (d4 < 0.5) {
                     double d5 = Math.toRadians(arg2.getYRot());
                     d2 = -Math.sin(d5);
                     d3 = Math.cos(d5);
                     d4 = 1.0;
                  }

                  vec3 = new Vec3(
                     vec2.x + d2 / d4 * 3.0, vec2.y - (i5 < i2 ? 1.6 : 0.4), vec2.z + d3 / d4 * 3.0
                  );
               }

               this.lookPoint = vec3;
            }
         }
      }
   }

   private static boolean sameDirection(Vec3 arg, int i, int j, BlockPos arg2) {
      double d = i + 0.5 - arg.x;
      double d2 = j + 0.5 - arg.z;
      double d3 = arg2.getX() + 0.5 - arg.x;
      double d4 = arg2.getZ() + 0.5 - arg.z;
      double d5 = Math.sqrt(d * d + d2 * d2);
      double d6 = Math.sqrt(d3 * d3 + d4 * d4);
      return !(d5 < 0.5) && !(d6 < 0.5) && !(Math.abs(arg2.getY() + 0.5 - arg.y) > d6 * 0.7)
         ? (d * d3 + d2 * d4) / (d5 * d6) > 0.34
         : false;
   }

   private int extendStepIndex(Level arg, int i, int j, int k, int l, int m, int n) {
      int i2 = this.routeIndex + 1;
      if (m != j) {
         return i2;
      } else {
         int i3 = l - i;
         int i4 = n - k;
         int i5 = i2;

         for (int[] is = this.route.path(); i5 + 1 < this.pathLength() && i5 + 1 <= this.routeIndex + 4; i5++) {
            int i6 = is[i5 * 3];
            int i7 = is[i5 * 3 + 1];
            int i8 = is[i5 * 3 + 2];
            int i9 = is[(i5 + 1) * 3];
            int i10 = is[(i5 + 1) * 3 + 1];
            int i11 = is[(i5 + 1) * 3 + 2];
            if (i10 != i7 || i9 - i6 != i3 || i11 - i8 != i4) {
               break;
            }

            boolean flag = true;

            for (BlockPos pos : this.stepBlocks(i6, i7, i8, i9, i10, i11)) {
               if (blocksStep(arg, pos)) {
                  flag = false;
                  break;
               }
            }

            if (!flag || !blocksStep(arg, new BlockPos(i9, i10 - 1, i11))) {
               break;
            }
         }

         return i5;
      }
   }

   private boolean usesClearStep() {
      return this.aimProfile != null && this.wideTunnels;
   }

   private double oreValue(BlockState arg) {
      return 1.0 + MineGrid.value(arg) / 15.0;
   }

   private boolean isBlocked(long l) {
      return this.pendingOpens.getOrDefault(l, 0) > this.tick || this.skipUntil.getOrDefault(l, 0L) > this.tick || this.banned.contains(l);
   }

   private int breakTicks(Level arg, LocalPlayer arg2, BlockPos arg3, BlockState arg4) {
      float f = arg4.getDestroyProgress(arg2, arg, arg3);
      return f <= 0.0F ? 600 : Math.max(1, (int)Math.ceil(1.0F / f));
   }

   private double turnTicks(double d) {
      return d / Math.max(10.0, this.turnRate());
   }

   private boolean pickBest(Level arg, LocalPlayer arg2) {
      if (this.area != null && this.area.maxX >= this.area.minX) {
         Vec3 vec = arg2.getEyePosition();
         int i = Mth.floor(vec.x);
         int i2 = Mth.floor(vec.y);
         int i3 = Mth.floor(vec.z);
         double d2 = 6.0;
         Long2DoubleOpenHashMap long2DoubleOpenHashMap = new Long2DoubleOpenHashMap();
         MutableBlockPos obj = new MutableBlockPos();

         for (int i4 = i - 6; i4 <= i + 6; i4++) {
            for (int i5 = i2 - 6; i5 <= i2 + 5; i5++) {
               for (int i6 = i3 - 6; i6 <= i3 + 6; i6++) {
                  if (this.area.contains(i4, i5, i6)) {
                     double d3 = i4 + 0.5 - vec.x;
                     double d4 = i5 + 0.5 - vec.y;
                     double d5 = i6 + 0.5 - vec.z;
                     if (!(d3 * d3 + d4 * d4 + d5 * d5 > d2 * d2)) {
                        long l3 = BlockPos.asLong(i4, i5, i6);
                        if (!this.isBlocked(l3)) {
                           BlockState state = arg.getBlockState(obj.set(i4, i5, i6));
                           if (!state.isAir() && this.targetTest.test(state)) {
                              long2DoubleOpenHashMap.put(l3, this.oreValue(state));
                              this.oreTargets.add(l3);
                           }
                        }
                     }
                  }
               }
            }
         }

         if (long2DoubleOpenHashMap.isEmpty()) {
            return false;
         } else {
            Long2DoubleOpenHashMap long2DoubleOpenHashMap2 = new Long2DoubleOpenHashMap();
            LongOpenHashSet longOpenHashSet = new LongOpenHashSet();
            ObjectIterator objectIterator3 = long2DoubleOpenHashMap.long2DoubleEntrySet().iterator();

            while (objectIterator3.hasNext()) {
               it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry entry3 = (it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry)objectIterator3.next();
               long l2 = entry3.getLongKey();

               for (int i7 = -1; i7 <= 1; i7++) {
                  for (int i9 = -1; i9 <= 1; i9++) {
                     for (int i8 = -1; i8 <= 1; i8++) {
                        if (i7 == 0 && i9 == 0 && i8 == 0 || this.wideTunnels) {
                           longOpenHashSet.add(BlockPos.offset(l2, i7, i9, i8));
                        }
                     }
                  }
               }

               BlockPos pos2 = BlockPos.of(l2);
               if (Vec3.atCenterOf(pos2).distanceTo(vec) <= 4.7) {
                  BlockPos pos3 = obstructingBlock(arg, arg2, vec, pos2);
                  if (pos3 != null && blockDist(pos3.asLong(), l2) > (this.wideTunnels ? 1 : 0)) {
                     longOpenHashSet.add(pos3.asLong());
                     double d11 = 0.45 * entry3.getDoubleValue();
                     if (d11 > long2DoubleOpenHashMap2.get(pos3.asLong())) {
                        long2DoubleOpenHashMap2.put(pos3.asLong(), d11);
                     }
                  }
               }
            }

            boolean flag = this.wideTunnels && this.dozer.p(2) < 0.98;
            LongArrayList longArrayList = new LongArrayList();
            Long2DoubleOpenHashMap long2DoubleOpenHashMap3 = new Long2DoubleOpenHashMap();
            LongIterator longIterator = longOpenHashSet.iterator();

            while (longIterator.hasNext()) {
               long l8 = longIterator.nextLong();
               BlockPos pos4 = BlockPos.of(l8);
               if (this.area.contains(pos4) && !this.isBlocked(l8)) {
                  Vec3 vec2 = Vec3.atCenterOf(pos4);
                  double d6 = vec2.distanceTo(vec);
                  if (!(d6 > 4.45)) {
                     BlockState state2 = arg.getBlockState(pos4);
                     if (!state2.isAir() && state2.getFluidState().isEmpty() && !(state2.getDestroySpeed(arg, pos4) < 0.0F)) {
                        double d7 = long2DoubleOpenHashMap.get(l8) + long2DoubleOpenHashMap2.get(l8);
                        if (flag) {
                           ObjectIterator objectIterator = long2DoubleOpenHashMap.long2DoubleEntrySet().iterator();

                           while (objectIterator.hasNext()) {
                              it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry entry = (it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry)objectIterator.next();
                              long l4 = entry.getLongKey();
                              if (l4 != l8 && blockDist(l4, l8) <= 1 && sharesAxis(l4, l8)) {
                                 d7 += entry.getDoubleValue();
                              }
                           }
                        }

                        if (!(d7 <= 0.0)) {
                           double d14 = Math.toDegrees(Math.atan2(0.6, Math.max(0.6, d6)));
                           double d15 = this.breakTicks(arg, arg2, pos4, state2) + this.turnTicks(Math.max(0.0, this.aimProfile.error(arg2, vec2) - d14)) + 0.35;
                           long2DoubleOpenHashMap3.put(l8, d7 / d15);
                           longArrayList.add(l8);
                        }
                     }
                  }
               }
            }

            if (longArrayList.isEmpty()) {
               return false;
            } else {
               longArrayList.sort((l, m) -> Double.compare(long2DoubleOpenHashMap3.get(m), long2DoubleOpenHashMap3.get(l)));
               long l7 = standing(arg, arg2).below().asLong();
               ArrayList list = new ArrayList();
               int i10 = 0;

               for (int i11 = 0; i11 < longArrayList.size() && i10 < 32; i11++) {
                  long l9 = longArrayList.getLong(i11);
                  if (list.size() >= 10 && long2DoubleOpenHashMap3.get(l9) <= ((BreakCandidate)list.get(9)).rate()) {
                     break;
                  }

                  i10++;
                  BlockPos pos5 = BlockPos.of(l9);
                  BlockState state3 = arg.getBlockState(pos5);
                  double d8 = this.breakTicks(arg, arg2, pos5, state3);
                  BreakCandidate qdt5 = null;

                  for (BlockAimOption qda2 : this.aimOptions(arg, arg2, pos5)) {
                     BreakCandidate qdt2 = new BreakCandidate(qda2, long2DoubleOpenHashMap.get(l9) + long2DoubleOpenHashMap2.get(l9), d8);
                     qdt2.value = qdt2.own;
                     if (long2DoubleOpenHashMap.containsKey(l9)) {
                        qdt2.caught.add(l9);
                        qdt2.chance.add(1.0);
                     }

                     if (flag) {
                        ObjectIterator objectIterator2 = long2DoubleOpenHashMap.long2DoubleEntrySet().iterator();

                        while (objectIterator2.hasNext()) {
                           it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry entry2 = (it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry)objectIterator2.next();
                           long l5 = entry2.getLongKey();
                           if (l5 != l9 && blockDist(l5, l9) <= 1) {
                              double d9 = this.dozer.expect(l5, l9, qda2.axis(), qda2.look());
                              if (d9 > 0.0) {
                                 qdt2.value = qdt2.value + entry2.getDoubleValue() * d9;
                                 qdt2.caught.add(l5);
                                 qdt2.chance.add(d9);
                              }
                           }
                        }
                     }

                     double d17 = l7 == l9 ? 1.0 : (flag ? this.dozer.expect(l7, l9, qda2.axis(), qda2.look()) : 0.0);
                     qdt2.time = d8 + this.turnTicks(qda2.turn()) + 0.35 + d17 * 0.8;
                     if (qdt5 == null || qdt2.rate() > qdt5.rate()) {
                        qdt5 = qdt2;
                     }
                  }

                  if (qdt5 != null && !(qdt5.value <= 0.0)) {
                     int i12 = 0;

                     while (i12 < list.size() && ((BreakCandidate)list.get(i12)).rate() >= qdt5.rate()) {
                        i12++;
                     }

                     list.add(i12, qdt5);
                     if (list.size() > 10) {
                        list.remove(list.size() - 1);
                     }
                  }
               }

               if (list.isEmpty()) {
                  return false;
               } else {
                  BreakCandidate qdt3 = null;
                  double d12 = 0.0;

                  for (BreakCandidate qdt4 : (Iterable<BreakCandidate>)(list)) {
                     double d13 = qdt4.rate();

                     for (BreakCandidate qdt6 : (Iterable<BreakCandidate>)(list)) {
                        if (qdt6 != qdt4
                           && !(qdt4.chanceOf(qdt6.key) >= 0.5)
                           && (!flag || !(this.dozer.expect(qdt6.key, qdt4.key, qdt4.hit.axis(), qdt4.hit.look()) >= 0.5))) {
                           double[] ds = MiningStylePredictor.lookAxes(qdt4.hit.yaw(), qdt4.hit.pitch());
                           double d16 = qdt6.own * (1.0 - qdt4.chanceOf(qdt6.key));
                           if (flag) {
                              ObjectIterator objectIterator4 = long2DoubleOpenHashMap.long2DoubleEntrySet().iterator();

                              while (objectIterator4.hasNext()) {
                                 it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry entry4 = (it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry)objectIterator4.next();
                                 long l6 = entry4.getLongKey();
                                 if (l6 != qdt6.key && blockDist(l6, qdt6.key) <= 1) {
                                    double d10 = this.dozer.expect(l6, qdt6.key, qdt6.hit.axis(), ds);
                                    d16 += entry4.getDoubleValue() * d10 * (1.0 - qdt4.chanceOf(l6));
                                 }
                              }
                           }

                           double d18 = angleBetween(vec, qdt4.hit.point(), qdt6.hit.point());
                           double d19 = (qdt4.value + d16) / (qdt4.time + qdt6.ticks + this.turnTicks(d18) + 0.35);
                           d13 = Math.max(d13, d19);
                        }
                     }

                     if (d13 > d12) {
                        d12 = d13;
                        qdt3 = qdt4;
                     }
                  }

                  if (qdt3 != null && !(d12 < 0.12)) {
                     BlockPos pos6 = qdt3.hit.pos();
                     BlockState state4 = arg.getBlockState(pos6);
                     this.beginBreak(pos6, state4.getBlock(), long2DoubleOpenHashMap.containsKey(qdt3.key), qdt3.hit.point(), this.walkTarget != null && this.route != null);
                     if (trace != null) {
                        this.trace(
                           String.format(
                              Locale.ROOT,
                              "pick %s v=%.2f t=%.2f turn=%.0f score=%.2f of %d (%s)",
                              pos6.toShortString(),
                              qdt3.value,
                              qdt3.time,
                              qdt3.hit.turn(),
                              d12,
                              list.size(),
                              this.dozer.describe()
                           )
                        );
                     }

                     return true;
                  } else {
                     return false;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   private static double angleBetween(Vec3 arg, Vec3 arg2, Vec3 arg3) {
      Vec3 vec = arg2.subtract(arg).normalize();
      Vec3 vec2 = arg3.subtract(arg).normalize();
      return Math.toDegrees(Math.acos(Mth.clamp(vec.dot(vec2), -1.0, 1.0)));
   }

   private static int blockDist(long l, long m) {
      return Math.max(
         Math.abs(BlockPos.getX(l) - BlockPos.getX(m)),
         Math.max(Math.abs(BlockPos.getY(l) - BlockPos.getY(m)), Math.abs(BlockPos.getZ(l) - BlockPos.getZ(m)))
      );
   }

   private static boolean sharesAxis(long l, long m) {
      return BlockPos.getX(l) == BlockPos.getX(m)
         || BlockPos.getY(l) == BlockPos.getY(m)
         || BlockPos.getZ(l) == BlockPos.getZ(m);
   }

   private List<BlockAimOption> aimOptions(Level arg, LocalPlayer arg2, BlockPos arg3) {
      ArrayList list = new ArrayList(3);
      Vec3 vec = arg2.getEyePosition();
      double d = (this.random.nextDouble() - 0.5) * 0.3;
      double d2 = (this.random.nextDouble() - 0.5) * 0.3;

      for (Direction direction : Direction.values()) {
         BlockPos pos = arg3.relative(direction);
         if (arg.getBlockState(pos).getShape(arg, pos).isEmpty()) {
            Vec3 vec2 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
            Vec3 vec3 = Vec3.atCenterOf(arg3).add(vec2.scale(0.5));
            if (!(vec.subtract(vec3).dot(vec2) <= 0.02)) {
               Vec3 vec4 = direction.getAxis() == Axis.X ? new Vec3(0.0, 0.0, 1.0) : new Vec3(1.0, 0.0, 0.0);
               Vec3 vec5 = direction.getAxis() == Axis.Y ? new Vec3(0.0, 0.0, 1.0) : new Vec3(0.0, 1.0, 0.0);

               for (double[] ds : AIM_FACE_OFFSETS) {
                  double d3 = ds[0] == 0.0 && ds[1] == 0.0 ? d : ds[0];
                  double d4 = ds[0] == 0.0 && ds[1] == 0.0 ? d2 : ds[1];
                  Vec3 vec6 = vec3.add(vec4.scale(d3)).add(vec5.scale(d4));
                  Vec3 vec7 = vec6.subtract(vec);
                  double d5 = vec7.length();
                  if (!(d5 > 4.4) && !(d5 < 0.3)) {
                     double d6 = Math.sqrt(vec7.x * vec7.x + vec7.z * vec7.z);
                     if (!(d6 < 0.25) && lineOfSight(arg, arg2, vec, arg3, vec6)) {
                        float f = (float)AimAngleMath.yawTo(vec7.x, vec7.z);
                        float f2 = (float)AimAngleMath.pitchTo(vec7.y, d6);
                        double d7 = Math.hypot(Mth.wrapDegrees(f - arg2.getYRot()), f2 - arg2.getXRot());
                        list.add(new BlockAimOption(arg3.immutable(), vec6, direction.getAxis().ordinal(), this.aimLookAxes(arg2, f, f2, d7), d7, f, f2));
                        break;
                     }
                  }
               }
            }
         }
      }

      return list;
   }

   private double[] aimLookAxes(LocalPlayer arg, float f, float g, double d) {
      float f2 = arg.getYRot();
      float f3 = arg.getXRot();
      double d2 = this.turnRate();
      if (d <= d2 * 0.97) {
         return MiningStylePredictor.lookAxes(f2, f3);
      } else {
         double d3 = d2 / d;
         return MiningStylePredictor.lookAxes((float)(f2 + Mth.wrapDegrees(f - f2) * d3), (float)(f3 + (g - f3) * d3));
      }
   }

   private int clearStep(Level arg, LocalPlayer arg2) {
      int i = this.pathLength();
      int[] is = this.route.path();
      LongArrayList longArrayList = new LongArrayList();
      DoubleArrayList doubleArrayList = new DoubleArrayList();
      boolean flag = false;

      label151:
      for (int i2 = this.routeIndex; i2 < Math.min(i - 1, this.routeIndex + 3); i2++) {
         for (BlockPos pos2 : this.stepBlocks(
            is[i2 * 3], is[i2 * 3 + 1], is[i2 * 3 + 2], is[(i2 + 1) * 3], is[(i2 + 1) * 3 + 1], is[(i2 + 1) * 3 + 2]
         )) {
            if (blocksStep(arg, pos2)) {
               long l = pos2.asLong();
               if (this.pendingOpens.getOrDefault(l, 0) > this.tick) {
                  flag |= i2 == this.routeIndex;
               } else {
                  if (!this.canBreak(arg, pos2)) {
                     if (i2 == this.routeIndex) {
                        return -1;
                     }
                     break label151;
                  }

                  if (!longArrayList.contains(l)) {
                     longArrayList.add(l);
                     doubleArrayList.add(i2 == this.routeIndex ? 1.5 : (i2 == this.routeIndex + 1 ? 1.0 : 0.6));
                  }
               }
            }
         }
      }

      if (longArrayList.isEmpty()) {
         return flag ? 2 : 0;
      } else {
         LongOpenHashSet longOpenHashSet = new LongOpenHashSet();
         longOpenHashSet.add(standing(arg, arg2).below().asLong());

         for (int i4 = this.routeIndex; i4 < Math.min(i, this.routeIndex + 5); i4++) {
            longOpenHashSet.add(BlockPos.asLong(is[i4 * 3], is[i4 * 3 + 1] - 1, is[i4 * 3 + 2]));
         }

         for (int i5 = 0; i5 < longArrayList.size(); i5++) {
            longOpenHashSet.remove(longArrayList.getLong(i5));
         }

         LongOpenHashSet longOpenHashSet2 = new LongOpenHashSet();

         for (int i6 = 0; i6 < longArrayList.size(); i6++) {
            long l3 = longArrayList.getLong(i6);
            longOpenHashSet2.add(l3);
            if (this.wideTunnels) {
               longOpenHashSet2.add(BlockPos.offset(l3, 0, 1, 0));
               longOpenHashSet2.add(BlockPos.offset(l3, 0, -1, 0));
            }
         }

         Vec3 vec = arg2.getEyePosition();
         BlockAimOption qda3 = null;
         double d = 0.0;
         LongIterator longIterator = longOpenHashSet2.iterator();

         while (longIterator.hasNext()) {
            long l2 = longIterator.nextLong();
            BlockPos pos3 = BlockPos.of(l2);
            if (!longOpenHashSet.contains(l2)
               && this.pendingOpens.getOrDefault(l2, 0) <= this.tick
               && this.canBreak(arg, pos3)
               && !(Vec3.atCenterOf(pos3).distanceTo(vec) > 4.5)) {
               BlockState state = arg.getBlockState(pos3);
               double d2 = this.breakTicks(arg, arg2, pos3, state);

               for (BlockAimOption qda2 : this.aimOptions(arg, arg2, pos3)) {
                  double d3 = 0.0;

                  for (int i3 = 0; i3 < longArrayList.size(); i3++) {
                     d3 += doubleArrayList.getDouble(i3) * this.dozer.expect(longArrayList.getLong(i3), l2, qda2.axis(), qda2.look());
                  }

                  double d4 = 0.0;
                  LongIterator longIterator2 = longOpenHashSet.iterator();

                  while (longIterator2.hasNext()) {
                     d4 += this.dozer.expect(longIterator2.nextLong(), l2, qda2.axis(), qda2.look());
                  }

                  double d5 = (d3 - 2.5 * d4) / (d2 + this.turnTicks(qda2.turn()) + 0.35);
                  if (d5 > d) {
                     d = d5;
                     qda3 = qda2;
                  }
               }
            }
         }

         if (qda3 == null) {
            BlockPos pos4 = BlockPos.of(longArrayList.getLong(0));
            this.breakWithFallback(arg, arg2, pos4, false);
            if (this.breakTarget == null) {
               return -1;
            } else {
               this.walkWhileBreaking = true;
               return 1;
            }
         } else {
            BlockState state2 = arg.getBlockState(qda3.pos());
            this.beginBreak(qda3.pos(), state2.getBlock(), this.targetTest.test(state2), qda3.point(), true);
            return 1;
         }
      }
   }

   private int pathLength() {
      return this.route.path().length / 3;
   }

   private int indexOnPath(BlockPos arg) {
      int i = this.pathLength();

      for (int i2 = this.routeIndex; i2 < Math.min(i, this.routeIndex + 4); i2++) {
         int i3 = this.route.path()[i2 * 3];
         int i4 = this.route.path()[i2 * 3 + 1];
         int i5 = this.route.path()[i2 * 3 + 2];
         if (arg.getX() == i3 && arg.getY() == i4 && arg.getZ() == i5) {
            if (i2 != this.routeIndex && this.isCorner(i2) && !this.wasNearCell(arg, i3, i5)) {
               return i2 - 1;
            }

            return i2;
         }

         if (i2 > 0
            && arg.getX() == i3
            && arg.getZ() == i5
            && arg.getY() > i4
            && arg.getY() <= this.route.path()[(i2 - 1) * 3 + 1]) {
            return i2 - 1;
         }
      }

      return -1;
   }

   private boolean wasNearCell(BlockPos arg, int i, int j) {
      return this.lastPosition != null && Math.abs(this.lastPosition.x - (i + 0.5)) < 0.32 && Math.abs(this.lastPosition.z - (j + 0.5)) < 0.32;
   }

   private boolean isCorner(int i) {
      int i2 = this.pathLength();
      if (i > 0 && i < i2 - 1) {
         int[] is = this.route.path();
         int i3 = is[i * 3] - is[(i - 1) * 3];
         int i4 = is[i * 3 + 2] - is[(i - 1) * 3 + 2];
         int i5 = is[(i + 1) * 3] - is[i * 3];
         int i6 = is[(i + 1) * 3 + 2] - is[i * 3 + 2];
         return i3 != i5 || i4 != i6;
      } else {
         return false;
      }
   }

   private List<Vec3> extraTargets(Level arg) {
      ArrayList list = new ArrayList();
      if (this.avoidPoint != null && this.tick < this.avoidUntil) {
         list.add(this.avoidPoint);
      }

      AABB box = new AABB(this.area.minX - 4, this.area.minY - 2, this.area.minZ - 4, this.area.maxX + 5, this.area.maxY + 6, this.area.maxZ + 5);
      if (this.parkTarget != null) {
         box = box.minmax(new AABB(this.parkTarget).inflate(6.0));
      }

      for (ItemEntity item : arg.getEntitiesOfClass(ItemEntity.class, box, argx -> this.junkTest.test(argx.getItem()))) {
         if (list.size() < 40) {
            list.add(item.position());
         }
      }

      return list;
   }

   private void replan(Level arg, LocalPlayer arg2) {
      this.replan = false;
      this.replanAt = this.tick + 20;
      this.unreachable = false;
      this.blocked.clear();
      LongOpenHashSet longOpenHashSet = new LongOpenHashSet();
      ObjectIterator objectIterator = this.pendingOpens.long2IntEntrySet().fastIterator();

      while (objectIterator.hasNext()) {
         it.unimi.dsi.fastutil.longs.Long2IntMap.Entry entry = (it.unimi.dsi.fastutil.longs.Long2IntMap.Entry)objectIterator.next();
         if (entry.getIntValue() <= this.tick) {
            objectIterator.remove();
         } else {
            this.blocked.add(entry.getLongKey());
         }
      }

      objectIterator = this.skipUntil.long2LongEntrySet().fastIterator();

      while (objectIterator.hasNext()) {
         Entry entry2 = (Entry)objectIterator.next();
         if (entry2.getLongValue() <= this.tick) {
            objectIterator.remove();
         } else {
            this.blocked.add(entry2.getLongKey());
            longOpenHashSet.add(entry2.getLongKey());
         }
      }

      if (this.parkTarget != null) {
         this.pathfinder.build(arg, arg2, this.area, this.targetTest, this.banned, this.extraTargets(arg), this.parkTarget);
         this.pathfinder.search(standing(arg, arg2));
         this.route = this.pathfinder.toward(this.parkTarget, 3);
         this.routeIndex = 0;
         this.lookKey = Long.MIN_VALUE;
         this.trace(
            this.route == null
               ? "park: no way to " + this.parkTarget.toShortString()
               : "park: path " + this.route.path().length / 3 + " nodes to " + this.parkTarget.toShortString()
         );
      } else {
         this.pathfinder.build(arg, arg2, this.area, this.targetTest, this.banned, this.extraTargets(arg));
         this.pathfinder.search(standing(arg, arg2));
         Vec3 vec = arg2.getEyePosition();
         Vec3 vec2 = arg2.getViewVector(1.0F);
         LongArrayList longArrayList = new LongArrayList();

         for (int i = 0; i < this.pathfinder.targetCount(); i++) {
            long l = this.pathfinder.targetKey(i);
            if (!longOpenHashSet.contains(l)) {
               longArrayList.add(l);
            }
         }

         Vec3 vec3 = arg2.position();
         this.routeStops.update(longArrayList, vec3.x, vec3.y, vec3.z);
         this.route = null;

         for (int i2 = 0; i2 < 4 && this.route == null && !this.routeStops.isEmpty(); i2++) {
            LongOpenHashSet longOpenHashSet2 = this.routeStops.head();
            this.route = this.pathfinder.best(vec, vec2, this.blocked, longOpenHashSet2);
            if (this.route != null) {
               break;
            }

            boolean flag = true;
            LongIterator longIterator = longOpenHashSet2.iterator();

            while (longIterator.hasNext() && flag) {
               flag = this.pendingOpens.getOrDefault(longIterator.nextLong(), 0) > this.tick;
            }

            if (flag) {
               this.unreachable = true;
               break;
            }

            this.trace("route: can't reach stop at " + this.routeStops.headCenter().toShortString());
            longIterator = longOpenHashSet2.iterator();

            while (longIterator.hasNext()) {
               long l2 = longIterator.nextLong();
               if (this.pendingOpens.getOrDefault(l2, 0) <= this.tick) {
                  this.skipFor(BlockPos.of(l2), 600);
                  this.blocked.add(l2);
               }
            }

            this.routeStops.dropHead();
         }

         if (this.route == null && !this.unreachable) {
            this.route = this.pathfinder.best(vec, vec2, this.blocked);
         }

         if (this.route == null) {
            this.replanAt = this.tick + 4;
         }

         this.routeIndex = 0;
         if (trace != null) {
            this.trace(
               this.route == null
                  ? "plan none ("
                     + this.pathfinder.targetCount()
                     + " targets"
                     + (this.unreachable ? ", 3x3 pending" : "")
                     + ")"
                  : "plan "
                     + this.route.target().toShortString()
                     + " nodes="
                     + this.route.path().length / 3
                     + " cost="
                     + (int)this.route.cost()
                     + " targets="
                     + this.pathfinder.targetCount()
                     + " stops="
                     + this.routeStops.size()
                     + " at "
                     + arg2.blockPosition().toShortString()
            );
         }

         this.lookKey = Long.MIN_VALUE;
      }
   }

   private boolean targetStillThere(Level arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      return !state.isAir() && this.targetTest.test(state) && !this.skipUntil.containsKey(arg2.asLong());
   }

   private List<BlockPos> stepBlocks(int i, int j, int k, int l, int m, int n) {
      ArrayList list = new ArrayList(3);
      if (l == i && n == k) {
         if (m < j) {
            list.add(new BlockPos(i, j - 1, k));
         }

         return list;
      } else if (m > j) {
         list.add(new BlockPos(i, j + 2, k));
         list.add(new BlockPos(l, m + 1, n));
         list.add(new BlockPos(l, m, n));
         return list;
      } else {
         list.add(new BlockPos(l, j + 1, n));
         list.add(new BlockPos(l, j, n));
         return list;
      }
   }

   private void breakWithFallback(Level arg, LocalPlayer arg2, BlockPos arg3, boolean bl) {
      Vec3 vec = this.bestAim(arg, arg2, arg3);
      if (vec == null) {
         BlockPos pos = obstructingBlock(arg, arg2, arg2.getEyePosition(), arg3);
         if (pos != null && !pos.equals(arg3) && this.canBreak(arg, pos)) {
            vec = this.bestAim(arg, arg2, pos);
            if (vec != null) {
               this.startBreak(pos, arg.getBlockState(pos).getBlock(), this.targetTest.test(arg.getBlockState(pos)), vec);
            }
         }
      } else {
         this.startBreak(arg3, arg.getBlockState(arg3).getBlock(), bl || this.targetTest.test(arg.getBlockState(arg3)), vec);
      }
   }

   private void startBreak(BlockPos arg, Block arg2, boolean bl, Vec3 arg3) {
      this.beginBreak(arg, arg2, bl, arg3, false);
   }

   private void beginBreak(BlockPos arg, Block arg2, boolean bl, Vec3 arg3, boolean bl2) {
      if (!arg.equals(this.breakTarget)) {
         this.walkWhileBreaking = bl2;
         this.trace(
            "break "
               + arg.toShortString()
               + " "
               + arg2.getDescriptionId().replace("block.minecraft.", "")
               + (bl ? " T" : "")
         );
         this.breakTarget = arg.immutable();
         this.breakBlock = arg2;
         this.breakIsOre = bl;
         if (bl) {
            this.oreTargets.add(this.breakTarget.asLong());
         }

         this.aimPoint = arg3;
         this.aimToken = new Object();
         this.breakSince = this.tick;
         this.aimMissTicks = 0;
         if (!bl2) {
            this.walkTarget = null;
         }
      }
   }

   private static Vec3 quickAimPoint(LocalPlayer arg, BlockPos arg2) {
      Vec3 vec = arg.getEyePosition();
      Vec3 vec2 = arg.getViewVector(1.0F);
      if (BlockPos.containing(vec).equals(arg2)) {
         return vec.add(vec2.x * 0.6, -0.3, vec2.z * 0.6);
      } else {
         double d = Math.max(0.001, Math.sqrt(vec2.x * vec2.x + vec2.z * vec2.z));
         return new Vec3(
            arg2.getX() + 0.5 + vec2.x / d * 0.25, arg2.getY() + 1.0, arg2.getZ() + 0.5 + vec2.z / d * 0.25
         );
      }
   }

   private Vec3 bestAim(Level arg, LocalPlayer arg2, BlockPos arg3) {
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = arg2.getViewVector(1.0F);
      Vec3 vec3 = null;
      double d = Double.MAX_VALUE;
      double d2 = (this.random.nextDouble() - 0.5) * 0.3;
      double d3 = (this.random.nextDouble() - 0.5) * 0.3;

      for (Direction direction : Direction.values()) {
         BlockPos pos = arg3.relative(direction);
         if (arg.getBlockState(pos).getShape(arg, pos).isEmpty()) {
            Vec3 vec4 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
            Vec3 vec5 = Vec3.atCenterOf(arg3).add(vec4.scale(0.5));
            if (!(vec.subtract(vec5).dot(vec4) <= 0.02)) {
               Vec3 vec6 = direction.getAxis() == Axis.X ? new Vec3(0.0, 0.0, 1.0) : new Vec3(1.0, 0.0, 0.0);
               Vec3 vec7 = direction.getAxis() == Axis.Y ? new Vec3(0.0, 0.0, 1.0) : new Vec3(0.0, 1.0, 0.0);

               for (double[] ds : AIM_FACE_OFFSETS) {
                  double d4 = ds[0] == 0.0 && ds[1] == 0.0 ? d2 : ds[0];
                  double d5 = ds[0] == 0.0 && ds[1] == 0.0 ? d3 : ds[1];
                  Vec3 vec8 = vec5.add(vec6.scale(d4)).add(vec7.scale(d5));
                  Vec3 vec9 = vec8.subtract(vec);
                  double d6 = vec9.length();
                  if (!(d6 > 4.4) && !(d6 < 0.3)) {
                     double d7 = Math.sqrt(vec9.x * vec9.x + vec9.z * vec9.z);
                     if (!(d7 < 0.25) && lineOfSight(arg, arg2, vec, arg3, vec8)) {
                        int i = 0;

                        for (double[] ds2 : AIM_PROBE_OFFSETS) {
                           double d8 = Mth.clamp(d4 + ds2[0], -0.47, 0.47);
                           double d9 = Mth.clamp(d5 + ds2[1], -0.47, 0.47);
                           if (lineOfSight(arg, arg2, vec, arg3, vec5.add(vec6.scale(d8)).add(vec7.scale(d9)))) {
                              i++;
                           }
                        }

                        double d10 = Math.acos(Mth.clamp(vec9.scale(1.0 / d6).dot(vec2), -1.0, 1.0));
                        double d11 = d7 / Math.max(0.05, Math.abs(vec9.y));
                        double d12 = d10 + (AIM_PROBE_OFFSETS.length - i) * 0.35 + (d11 < 0.4 ? (0.4 - d11) * 2.0 : 0.0);
                        if (d12 < d) {
                           d = d12;
                           vec3 = vec8;
                        }

                        if (i == AIM_PROBE_OFFSETS.length) {
                           break;
                        }
                     }
                  }
               }
            }
         }
      }

      return vec3;
   }

   private static boolean lineOfSight(Level arg, LocalPlayer arg2, Vec3 arg3, BlockPos arg4, Vec3 arg5) {
      Vec3 vec = arg5.subtract(arg3);
      double d = vec.length();
      if (d < 1.0E-4) {
         return false;
      } else {
         Vec3 vec2 = arg5.add(vec.scale(0.08 / d));
         BlockHitResult hit = arg.clip(new ClipContext(arg3, vec2, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, arg2));
         if (hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg4)) {
            for (AABB box : pickEntityBoxes) {
               if (box.contains(arg3) || box.clip(arg3, vec2).isPresent()) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static void refreshEntityBoxes(Level arg, LocalPlayer arg2) {
      pickEntityBoxes.clear();

      for (Entity entity : arg.getEntities(arg2, arg2.getBoundingBox().inflate(7.0), EntitySelector.CAN_BE_PICKED)) {
         pickEntityBoxes.add(entity.getBoundingBox().inflate(entity.getPickRadius()));
      }
   }

   private static BlockPos obstructingBlock(Level arg, LocalPlayer arg2, Vec3 arg3, BlockPos arg4) {
      BlockHitResult hit = arg.clip(new ClipContext(arg3, Vec3.atCenterOf(arg4), net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, arg2));
      return hit.getType() == Type.BLOCK && !hit.getBlockPos().equals(arg4) ? hit.getBlockPos() : null;
   }

   static BlockPos standing(Level arg, LocalPlayer arg2) {
      BlockPos pos = arg2.blockPosition();
      return arg2.getY() - pos.getY() >= 0.49 && !arg.getBlockState(pos).getCollisionShape(arg, pos).isEmpty() ? pos.above() : pos;
   }

   public static BlockPos trapped(Level arg, LocalPlayer arg2) {
      AABB box = arg2.getBoundingBox().deflate(0.001);
      if (!arg.noCollision(arg2, box)) {
         BlockPos pos4 = BlockPos.containing(arg2.getEyePosition());
         if (isFullSolid(arg, pos4)) {
            return pos4;
         } else {
            BlockPos pos2 = BlockPos.containing(arg2.getX(), box.minY, arg2.getZ());
            if (isFullSolid(arg, pos2)) {
               return pos2;
            } else {
               for (BlockPos pos3 : BlockPos.betweenClosed(
                  BlockPos.containing(box.minX, box.minY, box.minZ),
                  BlockPos.containing(box.maxX, box.maxY, box.maxZ)
               )) {
                  if (isFullSolid(arg, pos3) && arg.getBlockState(pos3).getCollisionShape(arg, pos3).bounds().move(pos3).intersects(box)) {
                     return pos3.immutable();
                  }
               }

               return null;
            }
         }
      } else {
         BlockPos pos = BlockPos.containing(arg2.getX(), box.minY, arg2.getZ()).above();
         return arg2.isVisuallyCrawling() && isFullSolid(arg, pos) ? pos : null;
      }
   }

   private static boolean isFullSolid(Level arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      return !state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(arg, arg2) >= 0.0F && state.isCollisionShapeFullBlock(arg, arg2);
   }

   private boolean canBreak(Level arg, BlockPos arg2) {
      if (this.area != null && this.area.contains(arg2) && !this.banned.contains(arg2.asLong())) {
         BlockState state = arg.getBlockState(arg2);
         return !state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(arg, arg2) >= 0.0F;
      } else {
         return false;
      }
   }

   private static boolean isSolid(Level arg, BlockPos arg2) {
      return !arg.getBlockState(arg2).getCollisionShape(arg, arg2).isEmpty();
   }

   private static boolean blocksStep(Level arg, BlockPos arg2) {
      VoxelShape voxelShape = arg.getBlockState(arg2).getCollisionShape(arg, arg2);
      return !voxelShape.isEmpty() && voxelShape.max(Axis.Y) > 0.25;
   }

   private void skipFor(BlockPos arg, int i) {
      this.trace("skip " + arg.toShortString() + " " + i);
      this.skipUntil.put(arg.asLong(), this.tick + i);
   }

   private void trackStillness(LocalPlayer arg) {
      Vec3 vec = arg.position();
      if (this.walkTarget != null && this.breakTarget == null && this.lastPosition != null && vec.distanceToSqr(this.lastPosition) < 4.0E-4) {
         this.stillTicks++;
      } else {
         this.stillTicks = 0;
      }

      this.lastPosition = vec;
   }

   private void verifyBreaks(Level arg) {
      Iterator iter = this.recentBreaks.iterator();

      while (iter.hasNext()) {
         BrokenBlock qcu2 = (BrokenBlock)iter.next();
         if (this.tick - qcu2.tick() > 60) {
            iter.remove();
         } else {
            BlockPos pos2 = BlockPos.of(qcu2.pos());
            if (arg.getBlockState(pos2).getBlock() != qcu2.block()) {
               this.seenAt.remove(qcu2.pos());
            } else {
               int i = this.seenAt.getOrDefault(qcu2.pos(), -1);
               if (i < 0) {
                  this.seenAt.put(qcu2.pos(), this.tick);
                  int i2 = this.breakCounts.addTo(qcu2.pos(), 1) + 1;
                  if (i2 >= 2) {
                     this.banPosition(qcu2.pos(), "twice");
                     iter.remove();
                  }
               } else if (this.tick - i > 25) {
                  this.banPosition(qcu2.pos(), "stayed");
                  iter.remove();
               }
            }
         }
      }
   }

   private void banPosition(long l, String string) {
      this.banned.add(l);
      this.seenAt.remove(l);
      this.revertCount++;
      this.replan = true;
      this.trace("ban " + BlockPos.of(l).toShortString() + " " + string);
   }

   private void trace(String string) {
      Consumer consumer = trace;
      if (consumer != null) {
         consumer.accept(this.tick + " " + string);
      }
   }
}
