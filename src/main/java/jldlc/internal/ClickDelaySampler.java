package jldlc.internal;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public final class ClickDelaySampler {
   public static final int SETTLE = 0;
   public static final int ACT = 1;
   public static final int PAGE = 2;
   public static final int CONFIRM = 3;
   public static final int SEARCH = 4;
   public static final int IDLE = 5;
   public static final int BUY = 6;
   private static final int KIND_COUNT = 7;
   private static final long[] baseDelays = new long[]{380L, 500L, 460L, 580L, 1500L, 2300L, 1280L};
   private static final long[] minDelays = new long[]{270L, 330L, 300L, 390L, 950L, 1200L, 900L};
   private static final long[] maxDelays = new long[]{1800L, 2300L, 1900L, 2500L, 6000L, 8500L, 9000L};
   private static final double[] logSigmas = new double[]{0.3, 0.3, 0.3, 0.3, 0.4, 0.45, 0.55};
   private static final double[] spikeChances = new double[]{0.09, 0.09, 0.09, 0.09, 0.1, 0.12, 0.18};
   private static final double SPIKE_EXPONENT = 0.5;
   private static final double SPIKE_MULTIPLIER = 1.5;
   private static final double STICKY_FRACTION = 0.12;
   private static final int MAX_RETRIES = 12;
   private static final double SPEED_MIN = 0.82;
   private static final double SPEED_MAX = 1.35;
   private static final double DRIFT_RATE = 0.08;
   private static final double DRIFT_NOISE = 0.012;
   private static final int DRIFT_MIN_TICKS = 25;
   private static final int DRIFT_MAX_TICKS = 90;
   private final long[] lastDrawn = new long[7];
   private double speedFactor;
   private double factorTarget;
   private int driftTicksLeft;

   public ClickDelaySampler() {
      this.reset();
   }

   public void reset() {
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      this.speedFactor = threadLocalRandom.nextDouble(0.82, 1.35);
      this.factorTarget = threadLocalRandom.nextDouble(0.82, 1.35);
      this.driftTicksLeft = threadLocalRandom.nextInt(25, 90);
      Arrays.fill(this.lastDrawn, 0L);
   }

   public long draw(int i) {
      return this.draw(i, 1.0);
   }

   public long draw(int i, double d) {
      long l = this.sample(i);
      return d <= 1.0 ? l : Math.round(l * d);
   }

   private long sample(int i) {
      this.updateDrift();
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      double d = baseDelays[i];
      long l = minDelays[i];
      long l2 = maxDelays[i];
      long l3 = Math.round(d * this.speedFactor * nextMultiplier(i, threadLocalRandom));

      for (int i2 = 0; i2 < 12 && (l3 < l || l3 > l2); i2++) {
         l3 = Math.round(d * this.speedFactor * nextMultiplier(i, threadLocalRandom));
      }

      l3 = this.applyStickiness(i, Math.max(l, Math.min(l2, l3)), l, l2);
      this.lastDrawn[i] = l3;
      return l3;
   }

   private static double nextMultiplier(int i, ThreadLocalRandom threadLocalRandom) {
      return threadLocalRandom.nextDouble() < spikeChances[i]
         ? 1.5 * Math.exp(0.5 * Math.abs(threadLocalRandom.nextGaussian()))
         : Math.exp(logSigmas[i] * threadLocalRandom.nextGaussian());
   }

   private long applyStickiness(int i, long l, long m, long n) {
      long l2 = this.lastDrawn[i];
      if (l2 <= 0L) {
         return l;
      } else {
         long l3 = Math.max(1L, Math.round(l2 * 0.12));
         if (Math.abs(l - l2) >= l3) {
            return l;
         } else {
            long l4 = l2 + l3;
            long l5 = l2 - l3;
            boolean flag = l4 <= n;
            boolean flag2 = l5 >= m;
            if (l >= l2) {
               return flag ? l4 : (flag2 ? l5 : l);
            } else {
               return flag2 ? l5 : (flag ? l4 : l);
            }
         }
      }
   }

   private void updateDrift() {
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      if (--this.driftTicksLeft <= 0) {
         this.factorTarget = threadLocalRandom.nextDouble(0.82, 1.35);
         this.driftTicksLeft = threadLocalRandom.nextInt(25, 90);
      }

      this.speedFactor = this.speedFactor + ((this.factorTarget - this.speedFactor) * 0.08 + threadLocalRandom.nextGaussian() * 0.012);
      this.speedFactor = Math.max(0.82, Math.min(1.35, this.speedFactor));
   }
}
