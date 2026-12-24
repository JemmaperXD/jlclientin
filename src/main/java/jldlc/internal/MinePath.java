package jldlc.internal;

import net.minecraft.core.BlockPos;

public final class MinePath {
   private final BlockPos targetBlock;
   private final int[] waypoints;
   private final float totalCost;

   public MinePath(BlockPos target, int[] path, float cost) {
      this.targetBlock = target;
      this.waypoints = path;
      this.totalCost = cost;
   }

   public BlockPos target() {
      return this.targetBlock;
   }

   public int[] path() {
      return this.waypoints;
   }

   public float cost() {
      return this.totalCost;
   }
}
