package jldlc.internal;

import jldlc.modules.combat.NeuroRotation;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class HumanAimController {
   private static final double NEW_SEGMENT_ANGLE = 10.0;
   private static final double PRECISE_TOLERANCE = 0.45;
   private static final double TOLERANCE_RATIO = 0.55;
   private static final double SETTLED_ZONE_FRACTION = 0.5;
   private static final double IDLE_YAW_ZONE = 1.6;
   private static final double IDLE_PITCH_ZONE = 2.4;
   private static final double BOOST_RAMP_START = 8.0;
   private static final double BOOST_RAMP_END = 40.0;
   private static final double BOOST_SCALE = 1.2;
   private static final double MAX_TURN_PER_TICK = 45.0;
   private static final int NEW_TARGET_TICKS = 2;
   private final Random random = new Random();
   private final AimEngine steering = new AimEngine();
   private final double[] steerOut = new double[2];
   private BotScenario profile;
   private double speedScale = 1.0;
   private double textureScale = 1.0;
   private double relaxedZone = 2.0;
   private double pitchZone = 6.5;
   private double tightZone = 0.65;
   private double yaw;
   private double pitch;
   private boolean primed;
   private double mouseStep = 0.15;
   private boolean moving;
   private double yawRemainder;
   private double pitchRemainder;
   private Object targetToken = new Object();
   private Object seenToken;
   private double targetYaw;
   private double targetPitch;
   private double segmentYaw;
   private double segmentPitch;
   private boolean hasSegment;
   private double wanderYaw;
   private double wanderPitch;
   private double wanderOffset;
   private int wanderTicks;
   private int wanderPause = 120;
   private boolean idleActive;
   private double idleBaseYaw;
   private double idleBasePitch;
   private double idleYawOffset;
   private double idlePitchOffset;
   private int idleMoveTicks;
   private int idleWaitTicks = 40;

   public HumanAimController neuro(BotScenario arg) {
      this.profile = arg;
      return this;
   }

   public void personalize(long l) {
      Random random = new Random(l ^ 25214903917L ^ 2685821657736338717L);
      this.speedScale = 0.85 + random.nextDouble() * 0.3;
      this.textureScale = 0.8 + random.nextDouble() * 0.4;
      this.relaxedZone = 1.5 + random.nextDouble() * 1.3;
      this.pitchZone = 4.5 + random.nextDouble() * 4.0;
      this.tightZone = 0.5 + random.nextDouble() * 0.35;
   }

   public void setMouseStep(double d) {
      if (d > 0.0 && Double.isFinite(d)) {
         this.mouseStep = d;
      }
   }

   public void reset(float f, float g) {
      this.yaw = f;
      this.pitch = g;
      this.primed = true;
      this.moving = false;
      this.yawRemainder = 0.0;
      this.pitchRemainder = 0.0;
      this.targetToken = new Object();
      this.seenToken = null;
      this.steering.reset();
      this.hasSegment = false;
      this.targetYaw = f;
      this.targetPitch = g;
      this.idleActive = false;
      this.wanderYaw = 0.0;
      this.wanderPitch = 0.0;
      this.wanderTicks = 0;
      this.idleMoveTicks = 0;
   }

   public boolean isPrimed() {
      return this.primed;
   }

   public void aimTight(float f, float g) {
      this.aimInternal(f, g, AimPhase.TIGHT, 0.0);
   }

   public void aim(float f, float g) {
      this.aimInternal(f, g, AimPhase.PRECISE, 0.45);
   }

   public void aim(float f, float g, double d) {
      this.aimInternal(f, g, AimPhase.PRECISE, d > 0.0 ? d : 0.45);
   }

   public void aimRelaxed(float f, float g) {
      this.aimInternal(f, g, AimPhase.RELAXED, 0.0);
   }

   private void aimInternal(float f, float g, AimPhase arg, double d) {
      g = Mth.clamp(g, -89.0F, 89.0F);
      this.idleActive = false;
      if (!this.primed) {
         this.reset(f, g);
      } else {
         double d2 = f;
         double d3 = g;
         if (arg == AimPhase.PRECISE) {
            this.wanderYaw *= 0.7;
            this.wanderPitch *= 0.7;
            this.wanderTicks = 0;
         } else {
            this.updateWander();
            if (arg == AimPhase.TIGHT) {
               this.wanderYaw *= 0.6;
            } else {
               d2 += this.wanderYaw;
            }

            d3 = Mth.clamp(g + this.wanderPitch + this.activeWanderOffset(), -78.0, 78.0);
         }

         this.steer(d2, d3, arg, d);
      }
   }

   public void freeze() {
      if (this.primed) {
         this.steering.idle((float)this.yaw, (float)this.pitch);
         this.moving = false;
      }
   }

   public void turn(double d, double e) {
      if (this.primed) {
         this.idleActive = false;
         this.yawRemainder = this.yawRemainder + d / this.mouseStep;
         this.pitchRemainder = this.pitchRemainder + e / this.mouseStep;
         long l = Math.round(this.yawRemainder);
         long l2 = Math.round(this.pitchRemainder);
         this.yawRemainder -= l;
         this.pitchRemainder -= l2;
         double d2 = l * this.mouseStep;
         double d3 = Mth.clamp(this.pitch + l2 * this.mouseStep, -90.0, 90.0);
         this.yaw += d2;
         this.pitch = d3;
         this.targetYaw = this.yaw;
         this.targetPitch = this.pitch;
         this.segmentYaw = this.yaw;
         this.segmentPitch = this.pitch;
         this.hasSegment = false;
         this.targetToken = new Object();
         this.steering.idle((float)this.yaw, (float)this.pitch);
         this.moving = l != 0L || l2 != 0L;
      }
   }

   public void hold() {
      if (this.primed) {
         this.idleActive = false;
         this.steer(this.yaw, this.pitch, AimPhase.HOLD, 0.0);
      }
   }

   public void idle() {
      if (this.primed) {
         if (!this.idleActive) {
            this.idleActive = true;
            this.idleBaseYaw = this.yaw;
            this.idleBasePitch = this.pitch;
            this.idleYawOffset = 0.0;
            this.idlePitchOffset = 0.0;
            this.idleMoveTicks = 0;
            this.idleWaitTicks = 20 + this.random.nextInt(80);
         }

         if (this.idleMoveTicks > 0) {
            if (--this.idleMoveTicks == 0) {
               this.idleYawOffset = this.random.nextGaussian() * 3.0;
               this.idlePitchOffset = this.random.nextGaussian() * 2.0;
            }
         } else if (this.idleWaitTicks > 0) {
            this.idleWaitTicks--;
         } else {
            this.idleMoveTicks = 8 + this.random.nextInt(34);
            this.idleWaitTicks = 25 + this.random.nextInt(110);
            this.idleYawOffset = this.random.nextGaussian() * 26.0;
            this.idlePitchOffset = this.random.nextGaussian() * 11.0;
         }

         double d = this.idleBaseYaw + this.idleYawOffset;
         double d2 = Mth.clamp(this.idleBasePitch + this.idlePitchOffset, -70.0, 70.0);
         this.steer(d, d2, AimPhase.IDLE, 0.0);
      }
   }

   private void updateWander() {
      this.wanderYaw = Mth.clamp(this.wanderYaw * 0.992 + this.random.nextGaussian() * 0.12, -3.0, 3.0);
      this.wanderPitch = Mth.clamp(this.wanderPitch * 0.99 + this.random.nextGaussian() * 0.35, -9.0, 8.0);
      if (this.wanderTicks > 0) {
         this.wanderTicks--;
      } else if (this.wanderPause > 0) {
         this.wanderPause--;
      } else {
         this.wanderTicks = 10 + this.random.nextInt(26);
         this.wanderPause = 160 + this.random.nextInt(420);
         this.wanderOffset = this.random.nextGaussian() * 15.0;
      }
   }

   private double activeWanderOffset() {
      return this.wanderTicks > 0 ? this.wanderOffset : 0.0;
   }

   private void steer(double d, double e, AimPhase arg, double f) {
      this.targetYaw = d;
      this.targetPitch = e;
      if (this.hasSegment && Math.hypot(Mth.wrapDegrees(d - this.segmentYaw), e - this.segmentPitch) > 10.0) {
         this.targetToken = new Object();
      }

      this.hasSegment = true;
      this.segmentYaw = d;
      this.segmentPitch = e;
      if (arg == AimPhase.HOLD) {
         this.steering.idle((float)this.yaw, (float)this.pitch);
         this.moving = false;
      } else {
         double d2 = Mth.wrapDegrees(d - this.yaw);
         double d3 = e - this.pitch;
         double d4;
         double d5;
         boolean flag;
         switch (arg) {
            case TIGHT:
               d4 = this.tightZone;
               d5 = this.pitchZone * 2.0;
               flag = Math.abs(d2) <= this.tightZone * 0.5 && Math.abs(d3) <= this.pitchZone * 0.5;
               break;
            case PRECISE:
               double d6 = Math.max(0.5, f / 0.55);
               d4 = d6;
               d5 = d6 * 2.0;
               flag = Math.hypot(d2, d3) <= f;
               break;
            case IDLE:
               d4 = 1.6;
               d5 = 4.8;
               flag = Math.abs(d2) <= 0.8 && Math.abs(d3) <= 1.2;
               break;
            default:
               d4 = this.relaxedZone;
               d5 = this.pitchZone * 2.0;
               flag = Math.abs(d2) <= this.relaxedZone * 0.5 && Math.abs(d3) <= this.pitchZone * 0.5;
         }

         if (flag) {
            this.steering.idle((float)this.yaw, (float)this.pitch);
            this.moving = false;
         } else {
            double d13 = arg == AimPhase.IDLE ? 0.0 : smoothstep((Math.hypot(d2, d3) - 8.0) / 32.0);
            AimModel tck2 = this.profile == null ? null : NeuroRotation.model(this.profile);
            this.steering.use(tck2 != null ? tck2 : AimModel.profile1());
            this.steering.tune((tck2 != null ? 1.0 : this.speedScale) * (1.0 + 1.2 * d13), tck2 != null ? 1.0 : this.textureScale, 1.0);
            Minecraft client = Minecraft.getInstance();
            int i = this.targetToken == this.seenToken ? 0 : 2;
            this.seenToken = this.targetToken;
            if (!this.steering.steerTo(client.player, this.targetToken, this.yaw + d2, e, d4, d5, i, (float)this.yaw, (float)this.pitch, this.steerOut)) {
               this.moving = false;
            } else {
               double d7 = this.steerOut[0];
               double d8 = this.steerOut[1];
               double d9 = Math.hypot(d7, d8);
               if (d9 > 45.0) {
                  d7 *= 45.0 / d9;
                  d8 *= 45.0 / d9;
               }

               this.yawRemainder = this.yawRemainder + d7 / this.mouseStep;
               this.pitchRemainder = this.pitchRemainder + d8 / this.mouseStep;
               long l = Math.round(this.yawRemainder);
               long l2 = Math.round(this.pitchRemainder);
               this.yawRemainder -= l;
               this.pitchRemainder -= l2;
               double d10 = l * this.mouseStep;
               double d11 = Mth.clamp(this.pitch + l2 * this.mouseStep, -90.0, 90.0);
               double d12 = d11 - this.pitch;
               this.yaw += d10;
               this.pitch = d11;
               this.steering.turned(d10, d12);
               this.moving = l != 0L || l2 != 0L;
            }
         }
      }
   }

   private static double smoothstep(double d) {
      d = Mth.clamp(d, 0.0, 1.0);
      return d * d * (3.0 - 2.0 * d);
   }

   public float intentYaw() {
      return (float)this.yaw;
   }

   public float intentPitch() {
      return (float)this.pitch;
   }

   public float getYaw() {
      return (float)this.yaw;
   }

   public float getPitch() {
      return (float)Mth.clamp(this.pitch, -90.0, 90.0);
   }

   public boolean isMoving() {
      return this.moving;
   }

   public double error() {
      return this.primed ? Math.hypot(Mth.wrapDegrees(this.targetYaw - this.yaw), this.targetPitch - this.pitch) : 0.0;
   }

   public boolean isOn(double d) {
      return this.error() <= d;
   }
}
