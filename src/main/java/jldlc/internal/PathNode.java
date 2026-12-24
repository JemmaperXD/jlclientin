package jldlc.internal;

import net.minecraft.core.BlockPos;

public final class PathNode {
   public final BlockPos pos;
   public PathNode parent;
   public double gCost;
   public double hCost;

   PathNode(BlockPos arg) {
      this.pos = arg;
   }

   double fCost() {
      return this.gCost + this.hCost;
   }
}
