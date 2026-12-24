package jldlc.internal;

import java.util.Random;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class RouteFollower {
   public static final int WALK = 0;
   public static final int DONE = 1;
   public static final int OFF = 2;
   private static final float[][] MOVE_DIRECTIONS = new float[][]{
      {1.0F, 0.0F}, {1.0F, 1.0F}, {1.0F, -1.0F}, {0.0F, 1.0F}, {0.0F, -1.0F}, {-1.0F, 0.0F}, {-1.0F, 1.0F}, {-1.0F, -1.0F}
   };
   private static final double[] DIRECTION_PENALTY = new double[]{0.0, 6.0, 6.0, 22.0, 22.0, 40.0, 44.0, 44.0};
   private final Random random = new Random();
   private double speedScale = 1.0;
   private double yawGain = 0.13;
   private double yawDamp = 0.5;
   private double maxTurnRate = 30.0;
   private double pitchAimBias = 14.0;
   private double jumpBurstChance = 0.4;
   private boolean airJump = true;
   private RouteStyle walkStyle = new RouteStyle();
   private WalkTrackBuilder activeRoute;
   private int nearestIndex;
   private double trackProgress;
   private int offTrackTicks;
   private int stillTicks;
   private long lastDriveAt;
   private double yawVel;
   private double pitchVel;
   private double yawNoise;
   private double pitchNoise;
   private int lastDirIndex = -1;
   private int glanceLeft;
   private int glanceLength;
   private int glanceCooldown = 240;
   private double glanceYaw;
   private int jumpBurstTicks;
   private int jumpCooldown = 40;
   private int collisionTicks;
   private int strafeSign = 1;
   private int jumpHoldTicks;
   private boolean wasOnGround = true;
   private final DriveControls inputState = new DriveControls();
   private final double[] scratchVec = new double[3];
   private final double[] scratchOut = new double[1];

   public void personalize(long l) {
      Random random = new Random(l ^ 4354685564936845355L);
      this.speedScale = 0.85 + random.nextDouble() * 0.35;
      this.yawGain = 0.1 + random.nextDouble() * 0.07;
      this.yawDamp = 0.44 + random.nextDouble() * 0.16;
      this.maxTurnRate = 24.0 + random.nextDouble() * 16.0;
      this.pitchAimBias = 8.0 + random.nextDouble() * 14.0;
      this.jumpBurstChance = random.nextDouble() < 0.3 ? 0.0 : 0.2 + random.nextDouble() * 0.7;
      this.airJump = random.nextDouble() < 0.6;
      this.walkStyle = RouteStyle.of(l);
   }

   public RouteStyle routeStyle() {
      return this.walkStyle;
   }

   public void reset() {
      this.activeRoute = null;
      this.nearestIndex = 0;
      this.trackProgress = 0.0;
      this.offTrackTicks = 0;
      this.yawVel = 0.0;
      this.pitchVel = 0.0;
      this.lastDirIndex = -1;
      this.jumpBurstTicks = 0;
      this.collisionTicks = 0;
      this.jumpHoldTicks = 0;
      this.glanceLeft = 0;
   }

   public WalkTrackBuilder route() {
      return this.activeRoute;
   }

   public int at() {
      return this.nearestIndex;
   }

   public double progress() {
      return this.trackProgress;
   }

   public int track(Player arg, WalkTrackBuilder arg2) {
      WalkTrack tvt2 = arg2.track;
      double d = arg.getX();
      double d2 = arg.getY();
      double d3 = arg.getZ();
      if (arg2 != this.activeRoute) {
         this.activeRoute = arg2;
         this.nearestIndex = tvt2.closest(d, d2, d3, 0, 0, tvt2.n);
         this.offTrackTicks = 0;
      } else {
         this.nearestIndex = tvt2.closest(d, d2, d3, this.nearestIndex, 6, 56);
      }

      this.trackProgress = tvt2.project(d, d3, this.nearestIndex);
      double d4 = tvt2.offset(d, d3, this.trackProgress);
      double d5 = d2 - tvt2.y[this.nearestIndex];
      boolean flag = arg.onGround() || arg.isInWater();
      if (!flag || !(d4 > 2.2) && !(d5 < -1.9) && !(d5 > 2.6)) {
         if (d4 < 1.6 && d5 > -1.6) {
            this.offTrackTicks = 0;
         }
      } else {
         this.offTrackTicks++;
      }

      if (this.offTrackTicks > 3) {
         return 2;
      } else {
         double d6 = tvt2.length() - this.trackProgress;
         double d7 = Math.hypot(d - arg.xo, d3 - arg.zo);
         this.stillTicks = d7 < 0.02 ? this.stillTicks + 1 : 0;
         return !flag || !(Math.abs(d5) < 1.2) || !(d6 < 0.32) && (!(d6 < 1.3) || this.stillTicks < 3) ? 0 : 1;
      }
   }

   public DriveControls drive(Player arg, Level arg2, float f, float g, Vec3 arg3, boolean bl, boolean bl2) {
      long l = System.currentTimeMillis();
      if (l - this.lastDriveAt > 160L) {
         this.yawVel = 0.0;
         this.pitchVel = 0.0;
         this.lastDirIndex = -1;
         this.jumpBurstTicks = 0;
         this.jumpHoldTicks = 0;
      }

      this.lastDriveAt = l;
      WalkTrack tvt2 = this.activeRoute.track;
      double d = arg.getX();
      double d2 = arg.getY();
      double d3 = arg.getZ();
      double d4 = d - arg.xo;
      double d5 = d3 - arg.zo;
      double d6 = Math.hypot(d4, d5);
      boolean flag = arg.onGround();
      boolean flag2 = arg.isInWater();
      double d7 = tvt2.length() - this.trackProgress;
      double d8 = clampRange(1.05 + 5.0 * d6, 1.25, 2.7) * this.speedScale;
      tvt2.at(this.trackProgress + d8, this.scratchVec);

      for (int i = 0; i < 3 && d8 > 0.7 && !pathClear(arg2, arg, d, d2, d3, this.scratchVec); i++) {
         d8 *= 0.6;
         tvt2.at(this.trackProgress + d8, this.scratchVec);
      }

      double d31 = this.scratchVec[0] - d;
      double d9 = this.scratchVec[2] - d3;
      double d10 = Math.hypot(d31, d9) > 0.15 ? WalkTrack.yawOf(d31, d9) : tvt2.heading(this.trackProgress);
      double d11 = this.trackProgress + d8 + 1.3 + 3.0 * d6;
      tvt2.at(d11, this.scratchVec);
      double d12 = this.scratchVec[0] - d;
      double d13 = this.scratchVec[2] - d3;
      double d14 = Math.hypot(d12, d13) > 0.3 ? WalkTrack.yawOf(d12, d13) : d10;
      double d15 = d10 + clampAbs(WalkTrack.wrap(d14 - d10) * 0.45, 24.0);
      Vec3 vec = arg.getEyePosition();
      double d16;
      if (arg3 != null) {
         double d17 = arg3.x - vec.x;
         double d18 = arg3.y - vec.y;
         double d19 = arg3.z - vec.z;
         d15 = WalkTrack.yawOf(d17, d19);
         d16 = -Math.toDegrees(Math.atan2(d18, Math.max(0.2, Math.hypot(d17, d19))));
         this.glanceLeft = 0;
      } else {
         tvt2.at(this.trackProgress + 3.2 + 5.5 * d6, this.scratchVec);
         double d32 = Math.max(1.5, Math.hypot(this.scratchVec[0] - d, this.scratchVec[2] - d3));
         double d34 = Math.toDegrees(Math.atan2(vec.y - this.scratchVec[1], d32));
         d16 = clampRange(0.55 * this.pitchAimBias + 0.45 * d34, -12.0, 50.0);
         this.maybeGlance(tvt2, d7, bl);
         if (this.glanceLeft > 0) {
            int i5 = this.glanceLength - this.glanceLeft;
            double d20 = Math.min(1.0, Math.min(i5 / 4.0, this.glanceLeft / 4.0));
            d15 += this.glanceYaw * d20;
            this.glanceLeft--;
         }
      }

      this.yawNoise = this.yawNoise * 0.965 + this.random.nextGaussian() * 0.42;
      this.pitchNoise = this.pitchNoise * 0.985 + this.random.nextGaussian() * 0.18;
      d15 += this.yawNoise;
      d16 += this.pitchNoise;
      double d33 = WalkTrack.wrap(d15 - f);
      double d35 = clampAbs(this.yawGain * d33 - this.yawDamp * this.yawVel, 4.0 + 0.3 * Math.abs(d33));
      this.yawVel = clampAbs(this.yawVel + d35, this.maxTurnRate);
      double d36 = this.yawVel + this.random.nextGaussian() * (0.03 * Math.abs(this.yawVel) + 0.02);
      double d21 = d16 - g;
      double d22 = clampAbs(0.08 * d21 - 0.5 * this.pitchVel, 2.5);
      this.pitchVel = clampAbs(this.pitchVel + d22, 9.0);
      double d23 = this.pitchVel;
      double d24 = f + d36;
      DriveControls pvb2 = this.inputState;
      pvb2.forward = false;
      pvb2.back = false;
      pvb2.left = false;
      pvb2.right = false;
      pvb2.jump = false;
      pvb2.sprint = false;
      pvb2.dyaw = d36;
      pvb2.dpitch = d23;
      pvb2.moveYaw = d10;
      double d25 = 1.25 * d6 + 0.1;
      double d26 = Math.abs(WalkTrack.wrap(d10 - d24));
      boolean flag3 = !bl && d26 > 120.0 && arg3 == null;
      if (!(d7 < d25) && !flag3) {
         int i2 = 0;
         double d27 = Double.MAX_VALUE;

         for (int i3 = 0; i3 < MOVE_DIRECTIONS.length; i3++) {
            double d28 = inputYawDelta(i3, d24, d10) + (bl ? DIRECTION_PENALTY[i3] * 0.5 : DIRECTION_PENALTY[i3]);
            if (d28 < d27) {
               d27 = d28;
               i2 = i3;
            }
         }

         if (this.lastDirIndex >= 0 && inputYawDelta(this.lastDirIndex, d24, d10) + DIRECTION_PENALTY[this.lastDirIndex] <= d27 + 12.0) {
            i2 = this.lastDirIndex;
         }

         double d37 = tvt2.next(this.trackProgress, 2.5, (byte)2, d2, this.scratchOut);
         double d29 = d37 >= 0.0 ? this.scratchOut[0] : 0.0;
         boolean flag4 = arg.horizontalCollision;
         this.collisionTicks = flag4 && flag ? this.collisionTicks + 1 : 0;
         if (this.collisionTicks >= 3 && MOVE_DIRECTIONS[i2][0] > 0.0F) {
            int i4 = freeStrafeSide(arg2, arg, d10);
            if (i4 != 0) {
               this.strafeSign = i4;
            } else if (this.collisionTicks % 14 == 0) {
               this.strafeSign = -this.strafeSign;
            }

            i2 = this.strafeSign > 0 ? 1 : 2;
         }

         this.lastDirIndex = i2;
         float f3 = MOVE_DIRECTIONS[i2][0];
         float f2 = MOVE_DIRECTIONS[i2][1];
         pvb2.forward = f3 > 0.0F;
         pvb2.back = f3 < 0.0F;
         pvb2.left = f2 > 0.0F;
         pvb2.right = f2 < 0.0F;
         boolean flag5 = arg.isSprinting();
         pvb2.sprint = bl2 && pvb2.forward && !flag2 && (bl || d7 > 1.4 + 5.0 * d6) && d29 <= 2.0;
         boolean flag6 = false;
         if (flag2) {
            tvt2.at(this.trackProgress + 1.0, this.scratchVec);
            flag6 = this.scratchVec[1] >= d2 - 0.2 || flag4;
         } else if (flag) {
            double d30 = tvt2.next(this.trackProgress, 2.2, (byte)1, d2, this.scratchOut);
            if (d30 >= 0.0 && d30 < 0.95 + (flag5 ? 0.3 : 0.15)) {
               flag6 = true;
            } else if (flag4 && this.collisionTicks >= 1 && PlayerPhysicsSimulator.jumpHelps(arg, (float)d10, flag5, 3)) {
               flag6 = true;
            } else if (this.maybeJumpBurst(arg, tvt2, d7, bl, bl2 && flag5, d37, d10)) {
               flag6 = true;
            }
         } else if (this.jumpBurstTicks > 0 && this.airJump) {
            flag6 = true;
         }

         if (flag6 && flag) {
            this.jumpHoldTicks = 1 + this.random.nextInt(3);
         }

         if (this.jumpHoldTicks > 0) {
            this.jumpHoldTicks--;
            flag6 = true;
         }

         if (d37 >= 0.0 && d37 < 1.2 && tvt2.next(this.trackProgress, 1.6, (byte)1, d2, this.scratchOut) < 0.0 && !flag2) {
            flag6 = false;
            this.jumpHoldTicks = 0;
         }

         if (flag && !this.wasOnGround && this.jumpBurstTicks > 0) {
            this.jumpBurstTicks--;
         }

         this.wasOnGround = flag;
         pvb2.jump = flag6;
         return pvb2;
      } else {
         this.lastDirIndex = -1;
         this.wasOnGround = flag;
         return pvb2;
      }
   }

   public double aheadYaw(Player arg, double d) {
      if (this.activeRoute == null) {
         return arg.getYRot();
      } else {
         this.activeRoute.track.at(this.trackProgress + d, this.scratchVec);
         double d2 = this.scratchVec[0] - arg.getX();
         double d3 = this.scratchVec[2] - arg.getZ();
         return Math.hypot(d2, d3) < 0.1 ? this.activeRoute.track.heading(this.trackProgress) : WalkTrack.yawOf(d2, d3);
      }
   }

   public boolean mustJump(Player arg, double d) {
      if (this.activeRoute != null && arg.onGround() && !arg.isInWater()) {
         boolean flag = arg.isSprinting();
         double d2 = this.activeRoute.track.next(this.trackProgress, 2.2, (byte)1, arg.getY(), this.scratchOut);
         return d2 >= 0.0 && d2 < 0.95 + (flag ? 0.3 : 0.15) ? true : arg.horizontalCollision && PlayerPhysicsSimulator.jumpHelps(arg, (float)d, flag, 3);
      } else {
         return false;
      }
   }

   public boolean safe(Player arg, Level arg2, boolean bl, boolean bl2, boolean bl3, boolean bl4, boolean bl5, boolean bl6, double d) {
      return this.safe(arg, arg2, bl, bl2, bl3, bl4, bl5, bl6, d, 6);
   }

   public boolean safe(Player arg, Level arg2, boolean bl, boolean bl2, boolean bl3, boolean bl4, boolean bl5, boolean bl6, double d, int i) {
      if (this.activeRoute != null && (bl || bl2 || bl3 || bl4)) {
         float f = bl ? 1.0F : (bl2 ? -1.0F : 0.0F);
         float f2 = bl3 ? 1.0F : (bl4 ? -1.0F : 0.0F);
         double d2 = Math.toDegrees(SilentView.inputDirection((float)d, f, f2));
         WalkSimResult pxa2 = PlayerPhysicsSimulator.run(arg, (float)d2, bl5 && bl, bl6 && arg.onGround(), i);
         double d3 = pxa2.endX;
         double d4 = pxa2.endZ;
         WalkTrack tvt2 = this.activeRoute.track;
         int i2 = tvt2.closest(d3, pxa2.endY, d4, this.nearestIndex, 4, 40);
         double d5 = tvt2.project(d3, d4, i2);
         if (tvt2.offset(d3, d4, d5) > 2.4) {
            return false;
         } else {
            double d6 = Math.min(tvt2.y[i2], tvt2.y[Math.max(0, i2 - 2)]);
            return pxa2.minY < d6 - 0.9 && pxa2.minY < arg.getY() - 0.9 ? false : !WalkProbe.hazard(arg2, d3, pxa2.endY, d4);
         }
      } else {
         return true;
      }
   }

   private void maybeGlance(WalkTrack arg, double d, boolean bl) {
      if (this.glanceLeft <= 0) {
         if (this.glanceCooldown > 0) {
            this.glanceCooldown--;
         } else {
            this.glanceCooldown = 260 + this.random.nextInt(900);
            if (!bl && !(d < 10.0) && !(arg.bend(this.trackProgress, 6.0) > 20.0) && this.jumpBurstTicks <= 0 && !(this.random.nextDouble() < 0.4)) {
               this.glanceLength = 10 + this.random.nextInt(18);
               this.glanceLeft = this.glanceLength;
               this.glanceYaw = (this.random.nextBoolean() ? 1.0 : -1.0) * (16.0 + this.random.nextDouble() * 34.0);
            }
         }
      }
   }

   private boolean maybeJumpBurst(Player arg, WalkTrack arg2, double d, boolean bl, boolean bl2, double e, double f) {
      double d2 = bl ? Math.max(0.75, this.jumpBurstChance) : this.jumpBurstChance;
      if (bl2 && !(d2 <= 0.0) && arg.getFoodData().getFoodLevel() >= 14) {
         boolean flag = d > 6.0 && arg2.flatAhead(this.trackProgress, 6.0, arg.getY()) >= 5.5 && arg2.bend(this.trackProgress, 6.0) < 14.0 && (e < 0.0 || e > 5.0);
         if (!flag) {
            this.jumpBurstTicks = 0;
            return false;
         } else {
            if (this.jumpBurstTicks <= 0) {
               if (this.jumpCooldown > 0) {
                  this.jumpCooldown--;
                  return false;
               }

               this.jumpCooldown = 15 + this.random.nextInt(40);
               if (this.random.nextDouble() > d2) {
                  return false;
               }

               this.jumpBurstTicks = 2 + this.random.nextInt(bl ? 10 : 6);
            }

            WalkSimResult pxa2 = PlayerPhysicsSimulator.run(arg, (float)f, true, true, 12);
            if (pxa2.firstBlockTick >= 0) {
               this.jumpBurstTicks = 0;
               return false;
            } else {
               return true;
            }
         }
      } else {
         this.jumpBurstTicks = 0;
         return false;
      }
   }

   private static boolean pathClear(Level arg, Player arg2, double d, double e, double f, double[] ds) {
      double d2 = ds[0] - d;
      double d3 = ds[2] - f;
      double d4 = Math.hypot(d2, d3);
      int i = Math.max(1, (int)Math.ceil(d4 / 0.3));
      double d5 = e;

      for (int i2 = 1; i2 <= i; i2++) {
         double d6 = (double)i2 / i;
         double d7 = d + d2 * d6;
         double d8 = f + d3 * d6;
         double d9 = WalkProbe.standAt(arg, d7, Math.max(d5, e + (ds[1] - e) * d6), d8, 1.25);
         if (Double.isNaN(d9) || WalkProbe.hazard(arg, d7, d9, d8)) {
            return false;
         }

         d5 = d9;
      }

      return true;
   }

   public DriveControls cautious(Player arg, Level arg2, float f) {
      WalkTrack tvt2 = this.activeRoute.track;
      tvt2.at(this.trackProgress + 0.7, this.scratchVec);
      double d = WalkTrack.yawOf(this.scratchVec[0] - arg.getX(), this.scratchVec[2] - arg.getZ());
      DriveControls pvb2 = this.inputState;
      pvb2.forward = false;
      pvb2.back = false;
      pvb2.left = false;
      pvb2.right = false;
      pvb2.jump = false;
      pvb2.sprint = false;
      pvb2.moveYaw = d;
      int i = 0;
      double d2 = Double.MAX_VALUE;

      for (int i2 = 0; i2 < 5; i2++) {
         double d3 = inputYawDelta(i2, f + pvb2.dyaw, d);
         if (d3 < d2) {
            d2 = d3;
            i = i2;
         }
      }

      boolean flag2 = MOVE_DIRECTIONS[i][0] > 0.0F;
      boolean flag3 = MOVE_DIRECTIONS[i][1] > 0.0F;
      boolean flag = MOVE_DIRECTIONS[i][1] < 0.0F;
      if (this.safe(arg, arg2, flag2, false, flag3, flag, false, false, f + pvb2.dyaw, 3)) {
         pvb2.forward = flag2;
         pvb2.left = flag3;
         pvb2.right = flag;
      }

      this.lastDirIndex = -1;
      return pvb2;
   }

   private static int freeStrafeSide(Level arg, Player arg2, double d) {
      double d2 = Math.toRadians(d);
      double d3 = -Math.sin(d2);
      double d4 = Math.cos(d2);
      double d5 = -d4;
      double d6 = arg2.getX() + d3 * 0.5;
      double d7 = arg2.getZ() + d4 * 0.5;
      double d8 = arg2.getY();
      boolean flag = WalkProbe.bodyFits(arg, arg2, d6 + d5 * 0.5, d7 + d3 * 0.5, d8, 0.3)
         && !Double.isNaN(WalkProbe.standAt(arg, d6 + d5 * 0.5, d8, d7 + d3 * 0.5, 1.0));
      boolean flag2 = WalkProbe.bodyFits(arg, arg2, d6 - d5 * 0.5, d7 - d3 * 0.5, d8, 0.3)
         && !Double.isNaN(WalkProbe.standAt(arg, d6 - d5 * 0.5, d8, d7 - d3 * 0.5, 1.0));
      if (flag == flag2) {
         return 0;
      } else {
         return flag ? -1 : 1;
      }
   }

   private static double inputYawDelta(int i, double d, double e) {
      double d2 = Math.toDegrees(SilentView.inputDirection((float)d, MOVE_DIRECTIONS[i][0], MOVE_DIRECTIONS[i][1]));
      return Math.abs(WalkTrack.wrap(d2 - e));
   }

   private static double clampAbs(double d, double e) {
      return d > e ? e : (d < -e ? -e : d);
   }

   private static double clampRange(double d, double e, double f) {
      return d < e ? e : (d > f ? f : d);
   }
}
