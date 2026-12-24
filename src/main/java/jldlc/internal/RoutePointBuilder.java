package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;

public final class RoutePointBuilder {
   final Level world;
   final Entity viewer;
   final WalkConstraints lim;
   final List<Double> xs = new ArrayList<>();
   final List<Double> ys = new ArrayList<>();
   final List<Double> zs = new ArrayList<>();
   final List<Byte> flags = new ArrayList<>();

   RoutePointBuilder(Level arg, Entity arg2, WalkConstraints arg3) {
      this.world = arg;
      this.viewer = arg2;
      this.lim = arg3;
   }

   void add(double d, double e, double f, byte b) {
      int i = this.xs.size();
      if (i > 0 && Math.hypot(this.xs.get(i - 1) - d, this.zs.get(i - 1) - f) < 0.05 && Math.abs(this.ys.get(i - 1) - e) < 0.3) {
         this.flags.set(i - 1, (byte)(this.flags.get(i - 1) | b));
      } else {
         this.xs.add(d);
         this.ys.add(e);
         this.zs.add(f);
         this.flags.add(b);
      }
   }

   boolean clear(double[] ds, double[] es, double d) {
      double d2 = es[0] - ds[0];
      double d3 = es[2] - ds[2];
      double d4 = Math.hypot(d2, d3);
      int i = Math.max(1, (int)Math.ceil(d4 / 0.3));
      double d5 = ds[1];
      int i2 = 1;

      while (i2 <= i) {
         double d6 = (double)i2 / i;
         double d7 = ds[0] + d2 * d6;
         double d8 = ds[2] + d3 * d6;
         double d9 = WalkProbe.standAt(this.world, d7, d5, d8, 0.6);
         if (!Double.isNaN(d9) && !(Math.abs(d9 - d5) > 0.601)) {
            if (WalkProbe.bodyFits(this.world, this.viewer, d7, d8, d9, d) && !WalkProbe.hazard(this.world, d7, d9, d8)) {
               if (WalkProbe.blocked(BlockPos.containing(d7, d9 + 0.01, d8), this.lim.danger, this.lim.radius, this.lim.avoid)) {
                  return false;
               }

               d5 = d9;
               i2++;
               continue;
            }

            return false;
         }

         return false;
      }

      return Math.abs(d5 - es[1]) <= 0.601;
   }

   boolean fits(double d, double e, double f) {
      return WalkProbe.bodyFits(this.world, this.viewer, d, f, e, 0.32)
         && !WalkProbe.hazard(this.world, d, e, f)
         && !WalkProbe.blocked(BlockPos.containing(d, e + 0.01, f), this.lim.danger, this.lim.radius, this.lim.avoid);
   }
}
