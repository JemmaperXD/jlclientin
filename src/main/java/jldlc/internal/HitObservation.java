package jldlc.internal;

import net.minecraft.world.entity.Entity;

public final class HitObservation {
   final int tick;
   final Entity target;
   final double[] x;
   final double[] p;
   int labels;
   int mask;
   int censorFrom = Integer.MAX_VALUE;

   HitObservation(int i, Entity arg, double[] ds, double[] es) {
      this.tick = i;
      this.target = arg;
      this.x = ds;
      this.p = es;
   }
}
