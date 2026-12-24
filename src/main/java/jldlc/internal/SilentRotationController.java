package jldlc.internal;

import java.util.Locale;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class SilentRotationController {
   private static final double BASE_TURN_SPEED = 30.0;
   private static final int MIN_APPROACH_TICKS = 10;
   private static final double NEAR_TARGET_RATE = 8.0;
   private static final double DEFAULT_MAX_STEP = 45.0;
   private static final int APPROACH_TURN_TICKS = 1;
   private static final int HOME_TURN_TICKS = 2;
   private static final double lnn = 1.0;
   private static final double NEAR_HOME_OFFSET = 4.0;
   private static final double HOME_DECAY_CAP = 4.0;
   private static final int HOME_GRACE_TICKS = 12;
   private static final double HOME_YAW_STEP_CAP = 150.0;
   private static final double ARRIVE_SENSITIVITY = 1.5;
   private static final Object homeMarker = new Object();
   private final AimEngine aimSolver = new AimEngine();
   private final Random random = new Random();
   private final double[] turnDeltas = new double[2];
   private boolean silent;
   private double speed = 1.0;
   private double maxStep = 45.0;
   private double yawOffset;
   private double pitchOffset;
   private double yawAccum;
   private double pitchAccum;
   private boolean cameraFrozen;
   private float frozenYaw;
   private float frozenPitch;
   private float frozenYBob;
   private float frozenXBob;
   private boolean engaged;
   private Entity turnTarget;
   private int holdTicks;
   private int homeTicks;
   private double turnUsed;
   private LocalPlayer lastPlayer;
   private float lastYaw;
   private float lastPitch;
   private double yawTurned;
   private double pitchTurned;

   public void use(AimModel arg, double d) {
      this.speed = d;
      this.aimSolver.use(arg);
      this.aimSolver.tune(d, 1.0, 1.0);
      this.aimSolver.verticalAware(true);
   }

   public void vertical(double d) {
      this.aimSolver.tune(this.speed, 1.0, d);
   }

   public void height(double d, double e) {
      this.aimSolver.height(d, e);
   }

   public void stepCap(double d) {
      this.maxStep = d;
   }

   public void verticalAware(boolean bl) {
      this.aimSolver.verticalAware(bl);
   }

   public Entity target() {
      return this.engaged ? (this.turnTarget != null ? this.turnTarget : this.aimSolver.target()) : null;
   }

   public float cameraYaw(LocalPlayer arg) {
      return this.cameraFrozen ? this.frozenYaw : arg.getYRot();
   }

   public double maxTurn() {
      return 30.0 * this.speed;
   }

   public boolean idle() {
      return this.yawOffset == 0.0 && this.pitchOffset == 0.0;
   }

   public String debugOffsets() {
      return String.format(
         Locale.ROOT, "%.1f/%.1f hold=%d home=%d engaged=%s", this.yawOffset, this.pitchOffset, this.holdTicks, this.homeTicks, this.engaged
      );
   }

   public double offset() {
      return Math.sqrt(this.yawOffset * this.yawOffset + this.pitchOffset * this.pitchOffset);
   }

   public void mode(boolean bl, LocalPlayer arg) {
      if (this.silent != bl) {
         this.end(arg);
         this.forget();
         this.silent = bl;
      }
   }

   public void forget() {
      this.yawOffset = 0.0;
      this.pitchOffset = 0.0;
      this.yawAccum = 0.0;
      this.pitchAccum = 0.0;
      this.engaged = false;
      this.turnTarget = null;
      this.holdTicks = 0;
      this.homeTicks = 0;
   }

   public void reset() {
      this.forget();
      this.aimSolver.reset();
      this.lastPlayer = null;
   }

   public float serverYaw(LocalPlayer arg) {
      return this.silent && !this.cameraFrozen ? (float)(arg.getYRot() + this.yawOffset) : arg.getYRot();
   }

   public float serverPitch(LocalPlayer arg) {
      return this.silent && !this.cameraFrozen ? Mth.clamp((float)(arg.getXRot() + this.pitchOffset), -90.0F, 90.0F) : arg.getXRot();
   }

   public void begin(LocalPlayer arg) {
      if (arg != null) {
         if (!this.cameraFrozen && this.lastPlayer == arg) {
            double d = arg.getYRot() - this.lastYaw - this.yawTurned;
            double d2 = arg.getXRot() - this.lastPitch - this.pitchTurned;
            if (this.silent) {
               if ((this.engaged || this.holdTicks > 0) && !this.idle()) {
                  this.yawOffset -= d;
                  this.pitchOffset -= d2;
               }
            } else if (!this.engaged && this.holdTicks == 0 && !this.idle() && Math.abs(d) + Math.abs(d2) > 1.0) {
               this.release();
            }
         }

         this.yawTurned = this.pitchTurned = 0.0;
         if (!this.cameraFrozen) {
            this.clampPitchOffset(arg);
         }

         if (this.silent && !this.cameraFrozen && !this.idle()) {
            this.freezeCamera(arg);
            arg.setYRot((float)(this.frozenYaw + this.yawOffset));
            arg.setXRot(Mth.clamp((float)(this.frozenPitch + this.pitchOffset), -90.0F, 90.0F));
         }
      }
   }

   public void end(LocalPlayer arg) {
      if (this.cameraFrozen) {
         this.cameraFrozen = false;
         if (arg != null) {
            arg.setYRot(this.frozenYaw);
            arg.setXRot(this.frozenPitch);
            arg.yRotO = this.frozenYaw;
            arg.xRotO = this.frozenPitch;
            arg.yBobO = this.frozenYBob;
            arg.xBobO = this.frozenXBob;
            arg.yBob = this.frozenYBob + (this.frozenYaw - this.frozenYBob) * 0.5F;
            arg.xBob = this.frozenXBob + (this.frozenPitch - this.frozenXBob) * 0.5F;
         }
      }
   }

   public void newTick(LocalPlayer arg) {
      this.turnUsed = 0.0;
      this.yawTurned = this.pitchTurned = 0.0;
      this.lastPlayer = arg;
      if (arg != null) {
         this.lastYaw = arg.getYRot();
         this.lastPitch = arg.getXRot();
      }
   }

   public boolean approach(Minecraft arg, LocalPlayer arg2, MaceSwingPlan arg3, AABB arg4) {
      float f = this.serverYaw(arg2);
      float f2 = this.serverPitch(arg2);
      if (!this.engaged) {
         double d = Mth.wrapDegrees(arg3.yaw() - f);
         double d2 = arg3.pitch() - f2;
         if (arg3.tick() > 10 && Math.sqrt(d * d + d2 * d2) < 8.0 * this.speed * arg3.tick()) {
            return false;
         }
      }

      this.engaged = true;
      this.holdTicks = 0;
      this.homeTicks = 0;
      AABB box2 = arg3.box();
      Vec3 vec = arg3.eye();
      Vec3 vec2 = arg3.aim();
      double d3 = AimAngleMath.hitU(
         vec.x,
         vec.z,
         (box2.minX + box2.maxX) * 0.5,
         (box2.minZ + box2.maxZ) * 0.5,
         (box2.maxX - box2.minX) * 0.5,
         vec2.x,
         vec2.z
      );
      double d4 = AimAngleMath.hitV(box2.minY, box2.maxY - box2.minY, vec2.y);
      if (this.aimSolver.steerAt(arg2, arg3.target(), arg4, vec, d3, d4, 1, f, f2, this.turnDeltas)) {
         this.applySteer(arg, arg2);
      }

      return true;
   }

   public void track(Minecraft arg, LocalPlayer arg2, Entity arg3, int i) {
      float f = this.serverYaw(arg2);
      float f2 = this.serverPitch(arg2);
      this.engaged = true;
      this.turnTarget = null;
      this.holdTicks = 0;
      this.homeTicks = 0;
      if (this.aimSolver.steer(arg2, arg3, arg3.getBoundingBox(), arg2.getEyePosition(), i, f, f2, this.turnDeltas)) {
         this.applySteer(arg, arg2);
      }
   }

   public void turnBy(Minecraft arg, LocalPlayer arg2, Entity arg3, double d, double e) {
      this.engaged = true;
      this.turnTarget = arg3;
      this.holdTicks = 0;
      this.homeTicks = 0;
      this.applyTurn(arg, arg2, d, e, true);
   }

   private void applySteer(Minecraft arg, LocalPlayer arg2) {
      double d = Math.hypot(this.turnDeltas[0], this.turnDeltas[1]);
      double d2 = d > this.maxStep ? this.maxStep / d : 1.0;
      this.applyTurn(arg, arg2, this.turnDeltas[0] * d2, this.turnDeltas[1] * d2, true);
   }

   public void hit(int i) {
      this.holdTicks = Math.max(this.holdTicks, i);
      this.engaged = false;
   }

   public boolean home(Minecraft arg, LocalPlayer arg2) {
      this.engaged = false;
      float f = this.serverYaw(arg2);
      float f2 = this.serverPitch(arg2);
      if (this.holdTicks > 0) {
         this.holdTicks--;
         this.aimSolver.idle(f, f2);
         return false;
      } else if (this.idle()) {
         this.homeTicks = 0;
         this.aimSolver.idle(f, f2);
         return true;
      } else {
         this.homeTicks++;
         this.clampPitchOffset(arg2);
         double d = Mth.clamp(-this.yawOffset, -150.0, 150.0);
         double d2 = f2 - this.pitchOffset;
         boolean flag = this.aimSolver.steerTo(arg2, homeMarker, f + d, d2, 2, f, f2, this.turnDeltas);
         if (this.homeTicks > 12) {
            this.decayOffset(arg, arg2, 0.5 + this.random.nextDouble() * 0.3, this.maxTurn());
         } else if (flag && this.offset() < 4.0) {
            this.decayOffset(arg, arg2, 0.5 + this.random.nextDouble() * 0.3, 4.0);
         } else if (flag) {
            this.applySteer(arg, arg2);
         }

         if (this.offset() <= Math.max(0.3, degreesPerCount(arg, arg2) * 1.5)) {
            this.forget();
            return true;
         } else {
            return false;
         }
      }
   }

   public void release() {
      this.forget();
      this.aimSolver.drop();
   }

   private void clampPitchOffset(LocalPlayer arg) {
      float f = arg.getXRot();
      if (this.silent) {
         this.pitchOffset = Mth.clamp((float)(f + this.pitchOffset), -90.0F, 90.0F) - f;
      } else {
         this.pitchOffset = f - Mth.clamp(f - this.pitchOffset, -90.0, 90.0);
      }
   }

   public void snap(Minecraft arg, LocalPlayer arg2, float f, float g) {
      if (this.silent && !this.cameraFrozen) {
         this.freezeCamera(arg2);
      }

      double d = Mth.wrapDegrees(f - arg2.getYRot());
      double d2 = g - arg2.getXRot();
      double d3 = Math.sqrt(d * d + d2 * d2);
      double d4 = Math.max(0.0, this.maxTurn() - this.turnUsed);
      if (!(d3 < 1.0E-4) && !(d4 <= 0.0)) {
         double d5 = Math.min(1.0, d4 / d3);
         this.applyTurn(arg, arg2, d * d5, d2 * d5, false);
      }
   }

   private void decayOffset(Minecraft arg, LocalPlayer arg2, double d, double e) {
      double d2 = this.offset();
      if (!(d2 <= 0.0)) {
         double d3 = Math.min(d, e / d2);
         this.applyTurn(arg, arg2, -this.yawOffset * d3, -this.pitchOffset * d3, true);
      }
   }

   private void freezeCamera(LocalPlayer arg) {
      this.frozenYaw = arg.getYRot();
      this.frozenPitch = arg.getXRot();
      this.frozenYBob = arg.yBob;
      this.frozenXBob = arg.xBob;
      this.cameraFrozen = true;
   }

   private void applyTurn(Minecraft arg, LocalPlayer arg2, double d, double e, boolean bl) {
      double d2 = deltaMultiplier(arg, arg2);
      double d3 = d2 * 0.15;
      if (!(d3 <= 0.0)) {
         this.yawAccum += d / d3;
         this.pitchAccum += e / d3;
         long l = (long)this.yawAccum;
         long l2 = (long)this.pitchAccum;
         this.yawAccum -= l;
         this.pitchAccum -= l2;
         if (l != 0L || l2 != 0L) {
            double d4;
            double d5;
            if (this.silent && !this.cameraFrozen) {
               double d6;
               for (d6 = this.serverPitch(arg2) + l2 * d3; d6 > 90.0 && l2 > 0L; d6 -= d3) {
                  l2--;
               }

               while (d6 < -90.0 && l2 < 0L) {
                  l2++;
                  d6 += d3;
               }

               d4 = (float)(l * d2) * 0.15F;
               d5 = (float)(l2 * d2) * 0.15F;
            } else {
               float f = arg2.getYRot();
               float f2 = arg2.getXRot();
               float f3 = arg2.yRotO;
               float f4 = arg2.xRotO;
               arg2.turn(l * d2, l2 * d2);
               d4 = arg2.getYRot() - f;
               d5 = arg2.getXRot() - f2;
               if (!this.silent) {
                  this.yawTurned += d4;
                  this.pitchTurned += d5;
               }

               if (bl) {
                  arg2.yRotO = f3;
                  arg2.xRotO = f4;
               }
            }

            this.yawOffset += d4;
            this.pitchOffset += d5;
            this.turnUsed = this.turnUsed + Math.sqrt(d4 * d4 + d5 * d5);
            this.aimSolver.turned(d4, d5);
         }
      }
   }

   private static double degreesPerCount(Minecraft arg, LocalPlayer arg2) {
      return deltaMultiplier(arg, arg2) * 0.15;
   }

   private static double deltaMultiplier(Minecraft arg, LocalPlayer arg2) {
      double d = (Double)arg.options.sensitivity().get() * 0.6F + 0.2F;
      double d2 = d * d * d;
      boolean flag = arg.options.getCameraType().isFirstPerson() && arg2.isScoping();
      return flag ? d2 : d2 * 8.0;
   }
}
