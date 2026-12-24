package jldlc.internal;

import java.util.Arrays;
import java.util.Random;
import java.util.function.LongPredicate;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.player.LocalPlayer;

public final class NeuralMinerController {
   private static final double BASE_DIVISOR = 0.6;
   private static final double MOVE_HYSTERESIS = 0.12;
   private static final double RATE_EMA_ALPHA = 0.0016666666666666668;
   public final MineModel model;
   private final Random random = new Random();
   private final float[] yawHistory = new float[3];
   private final float[] pitchHistory = new float[3];
   private final int[] minedDelta = new int[2];
   private final int[] reachStats = new int[2];
   private final double[] legFeatures = new double[71];
   private final double[] legDecision = new double[11];
   private int tickCount;
   private BlockGridSnapshot currentSnap;
   private BlockGridSnapshot prevSnap;
   private double boostAmount;
   private int moveDir = 0;
   private boolean tpg;
   private boolean tph;
   public long farmed;
   public long farmedDia;
   private long rateSamples;
   private double rateSum;
   private double rateEma = -1.0;

   public NeuralMinerController(MineModel arg) {
      this.model = arg;
   }

   public void boost(double d) {
      this.boostAmount = Math.max(0.0, Math.min(0.3, d));
   }

   public double turnRate() {
      return Math.max(8.0, this.model.style.turnRate * (1.0 + this.boostAmount));
   }

   public void reset() {
      this.tickCount = 0;
      this.prevSnap = null;
      this.currentSnap = null;
      this.moveDir = 0;
   }

   public void tick(Level arg, LocalPlayer arg2, MineBounds arg3) {
      this.yawHistory[2] = this.yawHistory[1];
      this.yawHistory[1] = this.yawHistory[0];
      this.yawHistory[0] = arg2.getYRot();
      this.pitchHistory[2] = this.pitchHistory[1];
      this.pitchHistory[1] = this.pitchHistory[0];
      this.pitchHistory[0] = arg2.getXRot();
      this.tickCount++;
      this.currentSnap = BlockClassifier.snap(arg, arg2, arg2.blockPosition(), arg3, null, null);
      Vec3 vec = arg2.getEyePosition();
      NearbyBlockCounter.diff(this.prevSnap, this.currentSnap, vec.x, vec.y, vec.z, this.minedDelta);
      this.farmed = this.farmed + this.minedDelta[0];
      this.farmedDia = this.farmedDia + this.minedDelta[1];
      NearbyBlockCounter.reach(this.currentSnap, vec.x, vec.y, vec.z, this.reachStats);
      if (this.reachStats[0] >= 8) {
         double d = NearbyBlockCounter.value(this.minedDelta[0], this.minedDelta[1]);
         this.rateSamples++;
         this.rateSum += d;
         if (this.rateSamples < 400L) {
            this.rateEma = this.rateSum / this.rateSamples * 1200.0;
         } else {
            this.rateEma = this.rateEma + (d * 1200.0 - this.rateEma) * 0.0016666666666666668;
         }
      }

      this.prevSnap = this.currentSnap;
   }

   public double rate() {
      return this.rateSamples < 100L ? -1.0 : this.rateEma;
   }

   public double ratio() {
      double d = this.rate();
      double d2 = this.model.style.activeRate;
      return !(d < 0.0) && !(d2 <= 0.0) ? d / d2 : Double.NaN;
   }

   public boolean hasLegs() {
      return this.model.legs != null;
   }

   public void planLegs(Level arg, LocalPlayer arg2, BlockPos arg3) {
      if (this.model.legs != null && this.currentSnap != null) {
         MinePlayerContext trg2 = new MinePlayerContext();
         trg2.px = arg2.getX();
         trg2.py = arg2.getY();
         trg2.pz = arg2.getZ();
         trg2.eyeY = arg2.getEyeY();
         trg2.yaw = arg2.getYRot();
         trg2.pitch = arg2.getXRot();
         trg2.vx = arg2.getX() - arg2.xo;
         trg2.vy = arg2.getY() - arg2.yo;
         trg2.vz = arg2.getZ() - arg2.zo;
         trg2.ground = arg2.onGround();
         trg2.feetY = BlockClassifier.standing(arg, arg2).getY();
         if (arg3 != null) {
            trg2.hasTarget = true;
            trg2.tx = arg3.getX();
            trg2.ty = arg3.getY();
            trg2.tz = arg3.getZ();
         }

         MineWalkPolicyNet.features(this.currentSnap, trg2, this.legFeatures, 0);
         this.model.legs.decide(this.legFeatures, this.legDecision);
         int i = 0;

         for (int i2 = 1; i2 < 9; i2++) {
            if (this.legDecision[i2] > this.legDecision[i]) {
               i = i2;
            }
         }

         if (i != this.moveDir && this.legDecision[i] < this.legDecision[this.moveDir] + 0.12) {
            i = this.moveDir;
         }

         this.moveDir = i;
         this.tpg = this.legDecision[9] > 0.5;
         this.tph = this.legDecision[10] > 0.5;
      } else {
         this.moveDir = 0;
         this.tpg = false;
         this.tph = false;
      }
   }

   public void stopLegs() {
      this.moveDir = 0;
      this.tpg = false;
      this.tph = false;
   }

   public int move() {
      return this.moveDir;
   }

   public boolean jump() {
      return this.tpg;
   }

   public boolean sprint() {
      return this.tph;
   }

   public long[] rank(Level arg, LocalPlayer arg2, MineBounds arg3, LongPredicate longPredicate, LongPredicate longPredicate2, BlockPos arg4, int i) {
      BlockGridSnapshot tvn2 = BlockClassifier.snap(arg, arg2, arg2.blockPosition(), arg3, longPredicate, longPredicate2);
      PlayerTickState tra2 = new PlayerTickState();
      Vec3 vec = arg2.getEyePosition();
      tra2.ex = vec.x;
      tra2.ey = vec.y;
      tra2.ez = vec.z;
      tra2.yaw = arg2.getYRot();
      tra2.pitch = arg2.getXRot();
      if (this.tickCount >= 3) {
         tra2.vyaw = (float)(AimAngleMath.wrap(this.yawHistory[0] - this.yawHistory[2]) * 0.5);
         tra2.vpitch = (this.pitchHistory[0] - this.pitchHistory[2]) * 0.5F;
      } else if (this.tickCount == 2) {
         tra2.vyaw = (float)AimAngleMath.wrap(this.yawHistory[0] - this.yawHistory[1]);
         tra2.vpitch = this.pitchHistory[0] - this.pitchHistory[1];
      }

      tra2.vx = arg2.getX() - arg2.xo;
      tra2.vz = arg2.getZ() - arg2.zo;
      tra2.ground = arg2.onGround();
      tra2.feetY = BlockClassifier.standing(arg, arg2).getY();
      if (arg4 != null) {
         tra2.hasPrev = true;
         tra2.px = arg4.getX();
         tra2.py = arg4.getY();
         tra2.pz = arg4.getZ();
      }

      MineCandidateGrid tpn2 = MineCandidateGrid.of(tvn2, tra2);
      int i2 = tpn2.n;
      if (i2 == 0) {
         return new long[0];
      } else {
         double[] ds = this.model.brain.scores(tpn2);
         double d = 0.6 - this.boostAmount;
         double d2 = this.boostAmount * 3.0;

         for (int i3 = 0; i3 < i2; i3++) {
            int i4 = i3 * 32;
            double d3 = (tpn2.f[i4 + 16] * 8.0 + 4.0 * tpn2.f[i4 + 17] * 3.0 + 6.0 * tpn2.f[i4 + 11]) / 10.0;
            ds[i3] = ds[i3] / d + d2 * d3;
         }

         double d5 = Double.NEGATIVE_INFINITY;

         for (double d4 : ds) {
            d5 = Math.max(d5, d4);
         }

         double[] ds2 = new double[i2];
         double d6 = 0.0;

         for (int i11 = 0; i11 < i2; i11++) {
            ds2[i11] = Math.exp(ds[i11] - d5);
            d6 += ds2[i11];
         }

         double d7 = this.random.nextDouble() * d6;
         int i5 = i2 - 1;

         for (int i6 = 0; i6 < i2; i6++) {
            d7 -= ds2[i6];
            if (d7 <= 0.0) {
               i5 = i6;
               break;
            }
         }

         Integer[] nums = new Integer[i2];

         for (int i7 = 0; i7 < i2; i7++) {
            nums[i7] = i7;
         }

         Arrays.sort(nums, (integer, integer2) -> Double.compare(ds[integer2], ds[integer]));
         int i12 = Math.min(i, i2);
         long[] ls = new long[i12];
         ls[0] = BlockPos.asLong(tpn2.x[i5], tpn2.y[i5], tpn2.z[i5]);
         int i8 = 1;

         for (int i9 = 0; i9 < i2 && i8 < i12; i9++) {
            int i10 = nums[i9];
            if (i10 != i5) {
               ls[i8++] = BlockPos.asLong(tpn2.x[i10], tpn2.y[i10], tpn2.z[i10]);
            }
         }

         return ls;
      }
   }
}
