package jldlc.internal;

import net.minecraft.world.level.block.Block;

public final class BrokenBlock {
   private final long blockPos;
   private final Block blockType;
   private final int tickCount;

   public BrokenBlock(long pos, Block block, int tick) {
      this.blockPos = pos;
      this.blockType = block;
      this.tickCount = tick;
   }

   public long pos() {
      return this.blockPos;
   }

   public Block block() {
      return this.blockType;
   }

   public int tick() {
      return this.tickCount;
   }
}
