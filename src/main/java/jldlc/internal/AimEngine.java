package jldlc.internal;

import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class AimEngine {
   private static final double tem = 3.0;
   private static final double ten = 8.0;
   private static final double teo = 4.0;
   private final Random random = new Random();
   private final AimTuning style = new AimTuning();
   private final double[] features = new double[32];
   private final double[] deltas = new double[2];
   private final AimTargetWindow solve = new AimTargetWindow();
   private AimModel profile;
   private AimStyleEmulator model;
   private double heightMin = Double.NaN;
   private double heightMax = Double.NaN;
   private Object target;
   private boolean pointTarget;
   private boolean overridePoint;
   private boolean assistCall;
   private double pointRadius = 0.5;
   private double turnCap;
   private double budgetSpent;
   private double overrideU;
   private double overrideV;
   private double blockU;
   private double blockV = 0.5;
   private double reactionScaleFactor = 1.0;
   private double steerYaw;
   private double steerPitch;
   private double steerHalfWidth = 3.0;
   private double steerHalfHeight = 8.0;
   private double aimU;
   private double aimV;
   private double wanderFromU;
   private double wanderToU;
   private double wanderToV;
   private double tft;
   private int wanderStep;
   private int wanderDuration;
   private int wanderHold;
   private int chainIndex = -1;
   private double chainMirror = 1.0;
   private boolean needsReaction;
   private boolean tracking;
   private double lastAimYaw;
   private double lastAimPitch;
   private double motionYaw;
   private double motionPitch;
   private double motionYawPrev;
   private double motionPitchPrev;
   private double motionYawPrev2;
   private double motionPitchPrev2;
   private final double[] deltaHistory = new double[8];
   private double boxHalfWidth;
   private double boxHalfHeight;
   private double targetYawRate;
   private double targetPitchRate;
   private int reactionTicks;
   private int overshootPause;
   private boolean hasRotation;
   private float lastYaw;
   private float lastPitch;
   private double playerTurnYaw;
   private double playerTurnPitch;
   private double turnAccumYaw;
   private double turnAccumPitch;
   private boolean tickMode;
   private boolean verticalAwareEnabled;
   private boolean turning;
   private double deltaYaw;
   private double deltaPitch;
   private double frameStartYaw;
   private double frameStartPitch;
   private double frameAccumYaw;
   private double frameAccumPitch;
   private double carryYaw;
   private double carryPitch;
   private boolean frameTracked;
   private float lastFrameYaw;
   private float lastFramePitch;
   private double sinceTickYaw;
   private double sinceTickPitch;
   private long lastFrameNanos;
   private double framesPerTick = 0.3;
   private double lastPlanSize;
   private long aimUntilMillis;

   public void use(AimModel arg) {
      if (arg != this.profile) {
         this.profile = arg;
         this.model = arg == null ? null : new AimStyleEmulator(arg, this.random);
         this.reset();
      }
   }

   public boolean ready() {
      return this.model != null;
   }

   public Entity target() {
      return this.target instanceof Entity entity ? entity : null;
   }

   public void tune(double d, double e, double f) {
      this.style.speed = d;
      this.style.texture = e;
      this.style.vertical = f;
   }

   public void height(double d, double e) {
      this.heightMin = Math.min(d, e);
      this.heightMax = Math.max(d, e);
   }

   public void verticalAware(boolean bl) {
      this.verticalAwareEnabled = bl;
   }

   public boolean aiming() {
      return this.turning || System.currentTimeMillis() < this.aimUntilMillis;
   }

   public void reset() {
      this.drop();
      this.hasRotation = false;
      this.frameTracked = false;
      this.carryYaw = this.carryPitch = 0.0;
      this.sinceTickYaw = this.sinceTickPitch = 0.0;
      this.turnAccumYaw = this.turnAccumPitch = 0.0;
      this.overshootPause = 0;
      if (this.model != null) {
         this.model.reset();
      }
   }

   public void drop() {
      this.target = null;
      this.turning = false;
      this.tracking = false;
   }

   public void tick(Minecraft arg, LocalPlayer arg2, Entity arg3, int i, boolean bl) {
      this.aimEntity(arg, arg2, arg3, i, bl);
   }

   public void assist(Minecraft arg, LocalPlayer arg2, Entity arg3, int i) {
      this.aimEntity(arg, arg2, arg3, i, false);
   }

   public double lastPlan() {
      return this.lastPlanSize;
   }

   public void cap(double d) {
      this.turnCap = d;
   }

   public void reactionScale(double d) {
      this.reactionScaleFactor = Math.max(0.0, d);
   }

   public void newTick() {
      this.budgetSpent = 0.0;
   }

   public double budgetLeft() {
      return this.turnCap <= 0.0 ? Double.MAX_VALUE : Math.max(0.0, this.turnCap - this.budgetSpent);
   }

   public void spent(double d) {
      this.budgetSpent += d;
   }

   public void pointSize(double d) {
      this.pointRadius = d;
   }

   public void assistAt(Minecraft arg, LocalPlayer arg2, Object object, Vec3 arg3, int i) {
      if (object != null && arg3 != null) {
         this.overridePoint = true;
         this.overrideU = 0.0;
         this.overrideV = 0.5;
         this.assistCall = true;

         try {
            double d = this.pointRadius;
            this.aim(
               arg,
               arg2,
               object,
               new AABB(
                  arg3.x - d,
                  arg3.y - d,
                  arg3.z - d,
                  arg3.x + d,
                  arg3.y + d,
                  arg3.z + d
               ),
               i,
               false
            );
         } finally {
            this.overridePoint = false;
            this.assistCall = false;
         }
      } else {
         this.aim(arg, arg2, null, null, i, false);
      }
   }

   public void assistBlock(Minecraft arg, LocalPlayer arg2, Object object, AABB arg3, Vec3 arg4, int i) {
      if (object != null && arg3 != null && arg4 != null) {
         if (object != this.target) {
            Vec3 vec = arg2.getEyePosition();
            this.blockU = AimAngleMath.hitU(
               vec.x,
               vec.z,
               (arg3.minX + arg3.maxX) * 0.5,
               (arg3.minZ + arg3.maxZ) * 0.5,
               (arg3.maxX - arg3.minX) * 0.5,
               arg4.x,
               arg4.z
            );
            this.blockV = AimAngleMath.hitV(arg3.minY, arg3.maxY - arg3.minY, arg4.y);
         }

         this.overridePoint = true;
         this.overrideU = this.blockU;
         this.overrideV = this.blockV;
         this.assistCall = true;

         try {
            this.aim(arg, arg2, object, arg3, i, false);
         } finally {
            this.overridePoint = false;
            this.assistCall = false;
         }
      } else {
         this.aim(arg, arg2, null, null, i, false);
      }
   }

   private void aimEntity(Minecraft arg, LocalPlayer arg2, Entity arg3, int i, boolean bl) {
      this.aim(arg, arg2, arg3, arg3 == null ? null : arg3.getBoundingBox(), i, bl);
   }

   private void aim(Minecraft arg, LocalPlayer arg2, Object object, AABB arg3, int i, boolean bl) {
      this.tickMode = bl;
      float f = arg2.getYRot();
      float f2 = arg2.getXRot();
      this.updateRotation(f, f2);
      double d = this.sinceTickYaw;
      double d2 = this.sinceTickPitch;
      this.sinceTickYaw = this.sinceTickPitch = 0.0;
      this.turning = false;
      if (this.track(arg2, object, arg3, arg2.getEyePosition(), i, bl, d, d2, f, f2)) {
         double d3 = Math.hypot(this.deltaYaw, this.deltaPitch);
         if (this.turnCap > 0.0 && d3 > this.turnCap) {
            this.deltaYaw = this.deltaYaw * (this.turnCap / d3);
            this.deltaPitch = this.deltaPitch * (this.turnCap / d3);
         }

         this.frameStartYaw = clampToMotion(this.playerTurnYaw, this.deltaYaw);
         this.frameStartPitch = clampToMotion(this.playerTurnPitch, this.deltaPitch);
         this.frameAccumYaw = this.frameAccumPitch = 0.0;
         this.turning = Math.abs(this.deltaYaw) + Math.abs(this.deltaPitch) > 1.0E-6;
         if (this.turning && this.framesPerTick > 0.95) {
            this.applyTurn(arg, arg2, this.deltaYaw, this.deltaPitch);
            this.frameAccumYaw = this.deltaYaw;
            this.frameAccumPitch = this.deltaPitch;
            this.turning = false;
            this.lastFrameYaw = arg2.getYRot();
            this.lastFramePitch = arg2.getXRot();
         }
      }
   }

   public boolean steer(LocalPlayer arg, Object object, AABB arg2, Vec3 arg3, int i, float f, float g, double[] ds) {
      this.updateRotation(f, g);
      this.turning = false;
      if (!this.track(arg, object, arg2, arg3, i, false, 0.0, 0.0, f, g)) {
         return false;
      } else {
         ds[0] = this.deltaYaw;
         ds[1] = this.deltaPitch;
         return true;
      }
   }

   public boolean steerAt(LocalPlayer arg, Object object, AABB arg2, Vec3 arg3, double d, double e, int i, float f, float g, double[] ds) {
      this.overridePoint = true;
      this.overrideU = d;
      this.overrideV = e;

      boolean flag;
      try {
         flag = this.steer(arg, object, arg2, arg3, i, f, g, ds);
      } finally {
         this.overridePoint = false;
      }

      return flag;
   }

   public boolean steerTo(LocalPlayer arg, Object object, double d, double e, int i, float f, float g, double[] ds) {
      this.steerYaw = d;
      this.steerPitch = e;
      return this.steer(arg, object, null, null, i, f, g, ds);
   }

   public boolean steerTo(LocalPlayer arg, Object object, double d, double e, double f, double g, int i, float h, float j, double[] ds) {
      double d2 = this.steerHalfWidth;
      double d3 = this.steerHalfHeight;
      this.steerHalfWidth = f;
      this.steerHalfHeight = g;

      boolean flag;
      try {
         flag = this.steerTo(arg, object, d, e, i, h, j, ds);
      } finally {
         this.steerHalfWidth = d2;
         this.steerHalfHeight = d3;
      }

      return flag;
   }

   public void idle(float f, float g) {
      this.updateRotation(f, g);
      this.turning = false;
      this.drop();
   }

   public void turned(double d, double e) {
      this.turnAccumYaw += d;
      this.turnAccumPitch += e;
   }

   private void updateRotation(float f, float g) {
      this.playerTurnYaw = this.hasRotation ? this.turnAccumYaw : 0.0;
      this.playerTurnPitch = this.hasRotation ? this.turnAccumPitch : 0.0;
      if (this.hasRotation && this.tracking) {
         double d = AimAngleMath.wrap(f - this.lastYaw) - this.turnAccumYaw;
         double d2 = g - this.lastPitch - this.turnAccumPitch;

         for (byte b = 0; b < 8; b += 2) {
            this.deltaHistory[b] = this.deltaHistory[b] - d;
            this.deltaHistory[b + 1] = this.deltaHistory[b + 1] - d2;
         }
      }

      this.turnAccumYaw = this.turnAccumPitch = 0.0;
      if (this.hasRotation && this.model != null) {
         this.model.history(this.playerTurnYaw, this.playerTurnPitch);
      }

      this.lastYaw = f;
      this.lastPitch = g;
      this.hasRotation = true;
   }

   private boolean track(LocalPlayer arg, Object object, AABB arg2, Vec3 arg3, int i, boolean bl, double d, double e, float f, float g) {
      if (this.model == null || object == null) {
         this.drop();
         return false;
      } else if (this.overshootPause > 0) {
         this.overshootPause--;
         this.drop();
         this.model.settle();
         return false;
      } else {
         if (object != this.target) {
            this.needsReaction = arg2 == null || this.needsSnap(arg3, arg2, f, g);
            this.switchTarget(object, arg2 == null, i);
         }

         if (arg2 == null) {
            this.solveExplicit();
         } else {
            if (this.overridePoint) {
               this.aimU = this.overrideU;
               this.aimV = this.overrideV;
            } else if (!this.pointTarget) {
               this.updateWander();
            }

            if (!AimAngleMath.aim(
               arg3.x,
               arg3.y,
               arg3.z,
               (arg2.minX + arg2.maxX) * 0.5,
               arg2.minY,
               (arg2.minZ + arg2.maxZ) * 0.5,
               (arg2.maxX - arg2.minX) * 0.5,
               arg2.maxY - arg2.minY,
               this.aimU,
               this.aimV,
               this.solve
            )) {
               this.tracking = false;
               return false;
            }
         }

         double d2 = AimAngleMath.wrap(this.solve.yaw - f);
         double d3 = this.solve.pitch - g;
         if (!this.tracking) {
            for (byte b = 0; b < 8; b += 2) {
               this.deltaHistory[b] = d2;
               this.deltaHistory[b + 1] = d3;
            }

            this.motionYaw = this.motionPitch = this.motionYawPrev = this.motionPitchPrev = this.motionYawPrev2 = this.motionPitchPrev2 = 0.0;
         }

         this.targetYawRate = this.tracking ? AimAngleMath.wrap(this.solve.yaw - this.lastAimYaw) : 0.0;
         this.targetPitchRate = this.tracking ? this.solve.pitch - this.lastAimPitch : 0.0;
         this.features[2] = this.deltaHistory[2];
         this.features[3] = this.deltaHistory[3];
         this.features[4] = this.deltaHistory[6];
         this.features[5] = this.deltaHistory[7];
         this.features[8] = this.motionYaw;
         this.features[9] = this.motionPitch;
         this.features[10] = this.motionYawPrev;
         this.features[11] = this.motionPitchPrev;
         this.features[12] = this.motionYawPrev2;
         this.features[13] = this.motionPitchPrev2;
         System.arraycopy(this.deltaHistory, 0, this.deltaHistory, 2, 6);
         this.deltaHistory[0] = d2;
         this.deltaHistory[1] = d3;
         this.motionYawPrev2 = this.motionYawPrev;
         this.motionPitchPrev2 = this.motionPitchPrev;
         this.motionYawPrev = this.motionYaw;
         this.motionPitchPrev = this.motionPitch;
         this.motionYaw = this.targetYawRate;
         this.motionPitch = this.targetPitchRate;
         this.lastAimYaw = this.solve.yaw;
         this.lastAimPitch = this.solve.pitch;
         this.tracking = true;
         this.boxHalfWidth = this.solve.halfYawWidth;
         this.boxHalfHeight = this.solve.pitchHeight;
         if (bl) {
            double d5 = Math.hypot(d, e);
            double d4 = Math.hypot(d2, d3);
            if (d5 > Math.max(2.5, 1.3 * this.lastPlanSize) && d * d2 + e * d3 < -0.25 * d5 * d4) {
               this.overshootPause = 8 + this.random.nextInt(7);
               this.drop();
               return false;
            }
         }

         if (this.reactionTicks > 0) {
            this.reactionTicks--;
            return false;
         } else {
            this.features[0] = d2;
            this.features[1] = d3;
            this.features[6] = this.targetYawRate;
            this.features[7] = this.targetPitchRate;
            this.features[22] = this.solve.halfYawWidth;
            this.features[23] = this.solve.pitchHeight;
            this.features[24] = this.aimU;
            this.features[25] = this.aimV;
            this.features[26] = this.solve.dist;
            this.features[27] = arg2 != null && !this.assistCall ? arg.getAttackStrengthScale(0.5F) : 1.0;
            this.features[28] = this.solve.leftYawBound;
            this.features[29] = this.solve.rightYawBound;
            this.features[30] = this.solve.topPitchBound;
            this.features[31] = this.solve.bottomPitchBound;
            double d6 = Math.abs(d2) * Math.cos(Math.toRadians(g));
            this.model.step(this.features, this.style, this.deltas, this.verticalAwareEnabled && Math.abs(d3) > 1.5 * d6 + 2.0);
            this.deltaYaw = this.deltas[0];
            this.deltaPitch = this.deltas[1];
            this.lastPlanSize = Math.hypot(this.deltaYaw, this.deltaPitch);
            this.aimUntilMillis = System.currentTimeMillis() + 300L;
            return true;
         }
      }
   }

   private boolean needsSnap(Vec3 arg, AABB arg2, float f, float g) {
      AimTargetWindow tbm2 = new AimTargetWindow();
      return !AimAngleMath.aim(
            arg.x,
            arg.y,
            arg.z,
            (arg2.minX + arg2.maxX) * 0.5,
            arg2.minY,
            (arg2.minZ + arg2.maxZ) * 0.5,
            (arg2.maxX - arg2.minX) * 0.5,
            arg2.maxY - arg2.minY,
            0.0,
            0.5,
            tbm2
         )
         ? false
         : Math.hypot(AimAngleMath.wrap(tbm2.yaw - f), tbm2.pitch - g) >= 15.0;
   }

   private void switchTarget(Object object, boolean bl, int i) {
      this.target = object;
      this.pointTarget = bl;
      this.tracking = false;
      this.motionYaw = this.motionPitch = this.motionYawPrev = this.motionPitchPrev = this.motionYawPrev2 = this.motionPitchPrev2 = 0.0;
      if (bl) {
         this.aimU = this.wanderFromU = this.wanderToV = 0.0;
         this.aimV = this.wanderToU = this.tft = 0.5;
      } else {
         double[] ds = this.randomAimPoint();
         this.aimU = this.wanderFromU = this.wanderToV = ds[0];
         this.aimV = this.wanderToU = this.tft = ds[1];
      }

      this.wanderStep = this.wanderDuration = 0;
      this.wanderHold = 30 + this.random.nextInt(50);
      if (!bl && this.useChain()) {
         this.chainIndex = this.random.nextInt(this.profile.chainU.length);
         this.chainMirror = this.profile.mirror && this.random.nextBoolean() ? -1.0 : 1.0;
         this.aimU = this.wanderFromU = this.wanderToV = this.chainU(this.chainIndex);
         this.aimV = this.wanderToU = this.tft = this.chainV(this.chainIndex);
      }

      if (i < 0) {
         int i2 = this.profile == null ? -1 : this.profile.reaction(this.random);
         this.reactionTicks = this.needsReaction ? (i2 >= 0 ? i2 : 1 + this.random.nextInt(3)) : 0;
         this.reactionTicks = (int)Math.round(this.reactionTicks * this.reactionScaleFactor);
      } else {
         this.reactionTicks = i == 0 ? 0 : Math.max(0, (int)Math.round(i * (0.7 + this.random.nextDouble() * 0.6)));
      }

      if (this.model != null) {
         this.model.settle();
      }
   }

   private void solveExplicit() {
      this.solve.yaw = this.steerYaw;
      this.solve.pitch = this.steerPitch;
      this.solve.halfYawWidth = this.steerHalfWidth;
      this.solve.pitchHeight = this.steerHalfHeight;
      this.solve.leftYawBound = -this.steerHalfWidth;
      this.solve.rightYawBound = this.steerHalfWidth;
      this.solve.topPitchBound = -this.steerHalfHeight * 0.5;
      this.solve.bottomPitchBound = this.steerHalfHeight * 0.5;
      this.solve.dist = 4.0;
   }

   private double[] randomAimPoint() {
      if (!Double.isNaN(this.heightMin)) {
         double d3 = this.profile != null && this.profile.aimU.length != 0
            ? this.profile.aimU[this.random.nextInt(this.profile.aimU.length)] * (this.profile.mirror && this.random.nextBoolean() ? -1.0 : 1.0)
            : this.random.nextGaussian() * 0.25;
         double d2 = this.heightMin + this.random.nextDouble() * (this.heightMax - this.heightMin);
         return new double[]{Math.max(-0.9, Math.min(0.9, d3)), Math.max(0.02, Math.min(0.98, d2))};
      } else if (this.profile != null && this.profile.aimU.length != 0) {
         int i = this.random.nextInt(this.profile.aimU.length);
         double d = this.profile.aimU[i] * (this.profile.mirror && this.random.nextBoolean() ? -1.0 : 1.0);
         return new double[]{Math.max(-0.9, Math.min(0.9, d)), Math.max(0.1, Math.min(0.95, (double)this.profile.aimV[i]))};
      } else {
         return new double[]{this.random.nextGaussian() * 0.25, 0.62 + this.random.nextDouble() * 0.22};
      }
   }

   private boolean useChain() {
      return this.profile != null && this.profile.ownAim() && Double.isNaN(this.heightMin);
   }

   private double chainU(int i) {
      return Math.max(-0.95, Math.min(0.95, this.profile.chainU[i] * this.chainMirror));
   }

   private double chainV(int i) {
      return Math.max(0.02, Math.min(0.98, (double)this.profile.chainV[i]));
   }

   private void advanceChain() {
      if (this.wanderStep < this.wanderDuration) {
         this.wanderStep++;
         double d = (double)this.wanderStep / this.wanderDuration;
         this.aimU = this.wanderFromU + (this.wanderToV - this.wanderFromU) * d;
         this.aimV = this.wanderToU + (this.tft - this.wanderToU) * d;
      } else {
         int i = this.chainIndex + 1;
         int i2;
         if (i < this.profile.chainU.length && this.profile.chainGap[i] > 0) {
            i2 = this.profile.chainGap[i];
         } else {
            i = this.random.nextInt(this.profile.chainU.length);
            this.chainMirror = this.profile.mirror && this.random.nextBoolean() ? -1.0 : 1.0;
            i2 = this.profile.chainGap[i] > 0 ? this.profile.chainGap[i] : 8 + this.random.nextInt(10);
         }

         this.chainIndex = i;
         this.wanderFromU = this.aimU;
         this.wanderToU = this.aimV;
         this.wanderToV = this.chainU(i);
         this.tft = this.chainV(i);
         this.wanderStep = 0;
         this.wanderDuration = Math.max(1, i2);
      }
   }

   private void updateWander() {
      if (this.useChain() && this.chainIndex >= 0 && this.chainIndex < this.profile.chainU.length) {
         this.advanceChain();
      } else if (this.wanderStep < this.wanderDuration) {
         this.wanderStep++;
         double d2 = (double)this.wanderStep / this.wanderDuration;
         double d = d2 * d2 * (3.0 - 2.0 * d2);
         this.aimU = this.wanderFromU + (this.wanderToV - this.wanderFromU) * d;
         this.aimV = this.wanderToU + (this.tft - this.wanderToU) * d;
      } else {
         if (--this.wanderHold <= 0) {
            double[] ds = this.randomAimPoint();
            this.wanderFromU = this.aimU;
            this.wanderToU = this.aimV;
            this.wanderToV = this.aimU + (ds[0] - this.aimU) * 0.6;
            this.tft = this.aimV + (ds[1] - this.aimV) * 0.6;
            this.wanderStep = 0;
            this.wanderDuration = 8 + this.random.nextInt(8);
            this.wanderHold = 25 + this.random.nextInt(50);
         }
      }
   }

   private static double clampToMotion(double d, double e) {
      if (d * e <= 0.0) {
         return 0.0;
      } else {
         double d2 = 3.0 * Math.abs(e);
         return Math.abs(d) > d2 ? Math.copySign(d2, e) : d;
      }
   }

   private static double hermite(double d, double e, double f) {
      double d2 = d * d;
      double d3 = d2 * d;
      return (d3 - 2.0 * d2 + d) * e + (-2.0 * d3 + 3.0 * d2) * f + (d3 - d2) * f;
   }

   public void frame(Minecraft arg, LocalPlayer arg2) {
      long l = System.nanoTime();
      if (this.lastFrameNanos != 0L) {
         double d = Math.min(0.1, (l - this.lastFrameNanos) / 1.0E9);
         this.framesPerTick = this.framesPerTick + (d / 0.05 - this.framesPerTick) * 0.2;
      }

      this.lastFrameNanos = l;
      float f3 = arg2.getYRot();
      float f = arg2.getXRot();
      if (this.frameTracked) {
         this.sinceTickYaw = this.sinceTickYaw + AimAngleMath.wrap(f3 - this.lastFrameYaw);
         this.sinceTickPitch = this.sinceTickPitch + (f - this.lastFramePitch);
      }

      if (this.turning) {
         float f2 = arg.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         double d2 = Math.max(0.5, Math.min(1.0, 1.0 - this.framesPerTick * 0.9));
         double d3 = Math.min(1.0, f2 / d2);
         double d4 = hermite(d3, this.frameStartYaw, this.deltaYaw) - this.frameAccumYaw;
         double d5 = hermite(d3, this.frameStartPitch, this.deltaPitch) - this.frameAccumPitch;
         double d6 = AimAngleMath.wrap(this.lastAimYaw - f3) + this.targetYawRate * this.style.lead;
         double d7 = this.lastAimPitch - f + this.targetPitchRate * this.style.lead;
         double d8 = this.tickMode ? Math.hypot(d6, d7) : 0.0;
         if (d8 > 1.0E-6) {
            double d9 = d6 / d8;
            double d10 = d7 / d8;
            double d11 = d4 * d9 + d5 * d10;
            double d12 = d8 + 0.18 * (this.boxHalfWidth * Math.abs(d9) + 0.5 * this.boxHalfHeight * Math.abs(d10)) + 0.02;
            if (d11 > d12) {
               d4 -= d9 * (d11 - d12);
               d5 -= d10 * (d11 - d12);
            }
         }

         this.applyTurn(arg, arg2, d4, d5);
         this.frameAccumYaw += d4;
         this.frameAccumPitch += d5;
      }

      this.lastFrameYaw = arg2.getYRot();
      this.lastFramePitch = arg2.getXRot();
      this.frameTracked = true;
   }

   public void tickOnly() {
      this.framesPerTick = 1.0;
      this.lastFrameNanos = 0L;
   }

   public void forgetFrame() {
      this.frameTracked = false;
      this.lastFrameNanos = 0L;
   }

   private void applyTurn(Minecraft arg, LocalPlayer arg2, double d, double e) {
      double d2 = TrainingCoordinator.unit(arg);
      if (!(d2 <= 0.0)) {
         if (this.turnCap > 0.0) {
            double d3 = Math.hypot(d, e);
            double d4 = Math.max(0.0, this.turnCap - this.budgetSpent);
            if (d3 > d4) {
               double d5 = d4 / d3;
               d *= d5;
               e *= d5;
            }
         }

         this.carryYaw += d / d2;
         this.carryPitch += e / d2;
         long l = (long)this.carryYaw;
         long l2 = (long)this.carryPitch;
         this.carryYaw -= l;
         this.carryPitch -= l2;
         if (l != 0L || l2 != 0L) {
            double d6 = d2 / 0.15;
            arg2.turn(l * d6, l2 * d6);
            this.turnAccumYaw += l * d2;
            this.turnAccumPitch += l2 * d2;
            this.budgetSpent = this.budgetSpent + Math.hypot(l * d2, l2 * d2);
         }
      }
   }
}
