package jldlc.internal;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public final class BreakCandidate {
   final BlockAimOption hit;
   final long key;
   final double own;
   final double ticks;
   double value;
   double time;
   final LongArrayList caught = new LongArrayList();
   final DoubleArrayList chance = new DoubleArrayList();

   BreakCandidate(BlockAimOption arg, double d, double e) {
      this.hit = arg;
      this.key = arg.pos().asLong();
      this.own = d;
      this.ticks = e;
   }

   double rate() {
      return this.value / this.time;
   }

   double chanceOf(long l) {
      for (int i = 0; i < this.caught.size(); i++) {
         if (this.caught.getLong(i) == l) {
            return this.chance.getDouble(i);
         }
      }

      return 0.0;
   }
}
