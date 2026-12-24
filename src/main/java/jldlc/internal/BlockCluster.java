package jldlc.internal;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

public final class BlockCluster {
   private final int tickAt;
   private final LongOpenHashSet blockSet;

   public BlockCluster(int tick, LongOpenHashSet blocks) {
      this.tickAt = tick;
      this.blockSet = blocks;
   }

   public int tick() {
      return this.tickAt;
   }

   public LongOpenHashSet blocks() {
      return this.blockSet;
   }
}
