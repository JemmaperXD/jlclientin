package jldlc.internal;

import java.util.List;
import java.util.Random;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public final class RouteWalker {
   private static final int STALL_TICKS = 14;
   private static final int NO_PROGRESS_TICKS = 5;
   private static final int WRONG_WAY_TICKS = 4;
   public final RouteFollower stride = new RouteFollower();
   private final Random random = new Random();
   private WalkBrain brain;
   private WalkTrackBuilder directRoute;
   private Vec3 directTarget;
   private int directAge;
   private WalkTrackBuilder shownRoute;
   private int shownAtIndex;
   private boolean turnPending;
   private double pendingYawDelta;
   private double pendingPitchDelta;
   private double moveYawValue = Double.NaN;
   private boolean drove;
   private int neuralCooldown;
   private double bestProgress;
   private int stallTicks;
   private int stationaryTicks;
   private int wrongWayTicks;
   private long routeId = -1L;
   private boolean usedNeural;

   public void personalize(long l) {
      this.stride.personalize(l);
   }

   public RouteStyle style() {
      return this.stride.routeStyle();
   }

   public void reset() {
      this.stride.reset();
      this.directRoute = null;
      this.directTarget = null;
      this.turnPending = false;
      this.drove = false;
      this.neuralCooldown = 0;
      this.stallTicks = 0;
      this.routeId = -1L;
      if (this.brain != null) {
         this.brain.reset();
      }
   }

   public void beginTick() {
      this.shownRoute = null;
      this.drove = false;
      this.turnPending = false;
      this.moveYawValue = Double.NaN;
   }

   public boolean drove() {
      return this.drove;
   }

   public boolean neural() {
      return this.drove && this.usedNeural;
   }

   public WalkTrackBuilder shown() {
      return this.shownRoute;
   }

   public int shownAt() {
      return this.shownAtIndex;
   }

   public double moveYaw(double d) {
      return Double.isNaN(this.moveYawValue) ? d : this.moveYawValue;
   }

   public boolean takeTurn(double[] ds) {
      if (!this.turnPending) {
         return false;
      } else {
         this.turnPending = false;
         ds[0] = this.pendingYawDelta;
         ds[1] = this.pendingPitchDelta;
         return true;
      }
   }

   public WalkBrain brain() {
      return this.brain;
   }

   public double remaining(WalkTrackBuilder arg) {
      if (arg == null) {
         return 0.0;
      } else {
         return this.stride.route() == arg ? arg.track.length() - this.stride.progress() : arg.track.length();
      }
   }

   public WalkTrackBuilder plan(Level arg, Player arg2, List<BlockPos> list, BlockPos arg3, WalkConstraints arg4) {
      if (list != null && !list.isEmpty()) {
         try {
            return WalkTrackBuilder.of(arg, arg2, arg2.position(), list, arg3, this.style(), arg4, this.random);
         } catch (RuntimeException runtimeException) {
            return null;
         }
      } else {
         return null;
      }
   }

   public int walkTo(Minecraft arg, Player arg2, Level arg3, Vec3 arg4, float f, float g, Vec3 arg5, boolean bl, boolean bl2, WalkModel arg6) {
      this.directAge++;
      if (this.directRoute == null || this.directTarget == null || this.directTarget.distanceToSqr(arg4) > 0.36 || this.directAge > 60) {
         this.directRoute = WalkTrackBuilder.direct(arg3, arg2, arg2.position(), arg4);
         this.directTarget = arg4;
         this.directAge = 0;
      }

      if (this.directRoute == null) {
         return 1;
      } else {
         int i = this.follow(arg, arg2, arg3, this.directRoute, f, g, arg5, bl, bl2, arg6);
         if (i == 2) {
            this.directRoute = null;
         }

         return i;
      }
   }

   public int follow(Minecraft arg, Player arg2, Level arg3, WalkTrackBuilder arg4, float f, float g, Vec3 arg5, boolean bl, boolean bl2, WalkModel arg6) {
      int i = this.stride.track(arg2, arg4);
      this.shownRoute = arg4;
      this.shownAtIndex = this.stride.at();
      if (arg4.id != this.routeId) {
         this.routeId = arg4.id;
         this.bestProgress = this.stride.progress();
         this.stallTicks = 0;
         this.stationaryTicks = 0;
         this.wrongWayTicks = 0;
      }

      if (i == 0 && !bl2) {
         this.drove = true;
         boolean flag = arg2.getFoodData().getFoodLevel() > 6 && !arg2.isUsingItem();
         if (arg6 != null && this.neuralCooldown <= 0) {
            if (this.brain == null || this.brain.model != arg6) {
               this.brain = new WalkBrain(arg6);
            }

            WalkDecision tvw2 = this.brain.decide(arg3, arg2, arg4.track, this.stride.at(), f, g, flag);
            double d = this.stride.progress();
            double d2 = Math.hypot(arg2.getX() - arg2.xo, arg2.getZ() - arg2.zo);
            if (d > this.bestProgress + 0.3) {
               this.bestProgress = d;
               this.stallTicks = 0;
            } else if (++this.stallTicks > 14) {
               this.stallTicks = 0;
               this.neuralCooldown = 40;
            }

            this.stationaryTicks = d2 < 0.02 ? this.stationaryTicks + 1 : 0;
            if (this.stationaryTicks >= 5 && arg4.track.length() - d > 1.0) {
               this.stationaryTicks = 0;
               this.neuralCooldown = 30;
            }

            boolean flag2 = Math.abs(WalkTrack.wrap(this.stride.aheadYaw(arg2, 1.6) - (f + tvw2.dyaw))) > 110.0;
            this.wrongWayTicks = flag2 && !tvw2.forward ? this.wrongWayTicks + 1 : 0;
            if (this.wrongWayTicks >= 4) {
               this.wrongWayTicks = 0;
               this.neuralCooldown = 25;
            }

            if (this.neuralCooldown <= 0 && this.stride.safe(arg2, arg3, tvw2.forward, tvw2.back, tvw2.left, tvw2.right, tvw2.sprint, tvw2.jump, f + tvw2.dyaw)) {
               float f2 = tvw2.forward ? 1.0F : (tvw2.back ? -1.0F : 0.0F);
               float f3 = tvw2.left ? 1.0F : (tvw2.right ? -1.0F : 0.0F);
               this.moveYawValue = f2 == 0.0F && f3 == 0.0F ? f : Math.toDegrees(SilentView.inputDirection((float)(f + tvw2.dyaw), f2, f3));
               boolean flag3 = tvw2.jump || (f2 != 0.0F || f3 != 0.0F) && this.stride.mustJump(arg2, this.moveYawValue);
               apply(arg, tvw2.forward, tvw2.back, tvw2.left, tvw2.right, flag3, tvw2.sprint);
               this.brain.jumped(flag3);
               this.pendingYawDelta = tvw2.dyaw;
               this.pendingPitchDelta = tvw2.dpitch;
               this.turnPending = true;
               this.usedNeural = true;
               return 0;
            }

            if (this.neuralCooldown <= 0) {
               this.neuralCooldown = 12;
            }
         }

         if (this.neuralCooldown > 0) {
            this.neuralCooldown--;
         }

         DriveControls pvb2 = this.stride.drive(arg2, arg3, f, g, arg5, bl, flag);
         if (!this.stride.safe(arg2, arg3, pvb2.forward, pvb2.back, pvb2.left, pvb2.right, pvb2.sprint, pvb2.jump, f + pvb2.dyaw)) {
            pvb2 = this.stride.cautious(arg2, arg3, f);
         }

         apply(arg, pvb2.forward, pvb2.back, pvb2.left, pvb2.right, pvb2.jump, pvb2.sprint);
         if (this.brain != null) {
            this.brain.jumped(pvb2.jump);
         }

         this.pendingYawDelta = pvb2.dyaw;
         this.pendingPitchDelta = pvb2.dpitch;
         this.turnPending = true;
         this.usedNeural = false;
         this.moveYawValue = pvb2.moveYaw;
         return 0;
      } else {
         return i;
      }
   }

   public static void apply(Minecraft arg, boolean bl, boolean bl2, boolean bl3, boolean bl4, boolean bl5, boolean bl6) {
      Options options = arg.options;
      if (options != null) {
         options.keyUp.setDown(bl);
         options.keyDown.setDown(bl2);
         options.keyLeft.setDown(bl3);
         options.keyRight.setDown(bl4);
         options.keyJump.setDown(bl5);
         setSprint(options, bl6);
      }
   }

   public static void setSprint(Options arg, boolean bl) {
      KeyMapping keyBinding = arg.keySprint;
      if ((Boolean)arg.toggleSprint().get()) {
         if (bl != keyBinding.isDown()) {
            keyBinding.setDown(true);
         }
      } else {
         keyBinding.setDown(bl);
      }
   }
}
