package jldlc.internal;

import net.minecraft.world.level.block.state.BlockState;

public final class GhostBlockEntry {
   private final BlockState qri;
   private final int qrj;

   public GhostBlockEntry(BlockState was, int until) {
      this.qri = was;
      this.qrj = until;
   }

   public BlockState was() {
      return this.qri;
   }

   public int until() {
      return this.qrj;
   }
}
