package jldlc.internal;

import net.minecraft.core.BlockPos;

public final class ChestCandidate {
   private final WardenTimerMark timer;
   private final BlockPos chest;
   private final int tier;
   private final double score;

   public ChestCandidate(WardenTimerMark timer, BlockPos chest, int tier, double score) {
      this.timer = timer;
      this.chest = chest;
      this.tier = tier;
      this.score = score;
   }

   public WardenTimerMark timer() {
      return this.timer;
   }

   public BlockPos chest() {
      return this.chest;
   }

   public int tier() {
      return this.tier;
   }

   public double score() {
      return this.score;
   }
}
