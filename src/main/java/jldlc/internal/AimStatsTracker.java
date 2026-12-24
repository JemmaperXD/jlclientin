package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AimStatsTracker {
   final String name;
   int episodes;
   int acquired;
   double entrySum;
   int overshoots;
   int trackTicks;
   int onTicks;
   final List<Double> speeds = new ArrayList<>();
   double jerk;
   int jerkN;
   double lastDx;
   double lastDy;
   double lastAx;
   double lastAy;
   int since;
   boolean entered;
   int side;
   int offGrid;
   int gridTicks;
   double maxStep;

   AimStatsTracker(String string) {
      this.name = string;
   }

   void episode() {
      this.episodes++;
      this.since = 0;
      this.entered = false;
      this.side = 0;
   }

   void sample(double d, double e, boolean bl, double f, double g, double h, double i, double j) {
      this.since++;
      if (!this.entered && bl) {
         this.entered = true;
         this.acquired++;
         this.entrySum = this.entrySum + this.since;
      }

      int i2 = f > h + 0.5 * i ? 1 : (f < g - 0.5 * i ? -1 : 0);
      if (i2 != 0) {
         if (this.side != 0 && i2 != this.side && d * i2 > 0.0 && Math.abs(d) > Math.abs(j)) {
            this.overshoots++;
         }

         this.side = i2;
      }

      if (this.entered) {
         this.trackTicks++;
         if (bl) {
            this.onTicks++;
         }
      }

      double d2 = Math.hypot(d, e);
      this.speeds.add(d2);
      this.maxStep = Math.max(this.maxStep, d2);
      double d3 = d - this.lastDx;
      double d4 = e - this.lastDy;
      this.jerk = this.jerk + Math.hypot(d3 - this.lastAx, d4 - this.lastAy);
      this.jerkN++;
      this.lastAx = d3;
      this.lastAy = d4;
      this.lastDx = d;
      this.lastDy = e;
   }

   String report() {
      double[] ds = this.speeds.stream().mapToDouble(Double::doubleValue).sorted().toArray();
      return ds.length == 0
         ? this.name + ": no samples"
         : String.format(
            Locale.ROOT,
            "%s: acquired %d/%d entry %.2f t, overshoots %d, on-target %.1f%%, speed p50 %.2f p90 %.2f p99 %.2f max %.2f, jerk %.3f, off-grid %d/%d",
            this.name,
            this.acquired,
            this.episodes,
            this.entrySum / Math.max(1, this.acquired),
            this.overshoots,
            100.0 * this.onTicks / Math.max(1, this.trackTicks),
            ds[ds.length / 2],
            ds[(int)(ds.length * 0.9)],
            ds[Math.min(ds.length - 1, (int)(ds.length * 0.99))],
            this.maxStep,
            this.jerk / Math.max(1, this.jerkN),
            this.offGrid,
            this.gridTicks
         );
   }
}
