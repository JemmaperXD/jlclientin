package jldlc.internal;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public final class MineProbe {
   final long pos;
   final int tick;
   final int faceAxis;
   final double[] look;
   final Long2IntOpenHashMap blocks = new Long2IntOpenHashMap();

   MineProbe(long l, int i, int j, double[] ds) {
      this.pos = l;
      this.tick = i;
      this.faceAxis = j;
      this.look = ds;
   }
}
