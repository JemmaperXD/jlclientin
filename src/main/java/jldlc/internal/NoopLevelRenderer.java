package jldlc.internal;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.jspecify.annotations.Nullable;

public final class NoopLevelRenderer extends LevelRenderer {
   private NoopLevelRenderer() {
      super(null, null, null, null, null, null);
   }

   public void tick(Camera arg) {
   }

   public void setLevel(@Nullable ClientLevel arg) {
   }

   public void blockChanged(BlockGetter arg, BlockPos arg2, BlockState arg3, BlockState arg4, int i) {
   }

   public void setBlocksDirty(int i, int j, int k, int l, int m, int n) {
   }

   public void setBlockDirty(BlockPos arg, BlockState arg2, BlockState arg3) {
   }

   public void setSectionDirtyWithNeighbors(int i, int j, int k) {
   }

   public void setSectionRangeDirty(int i, int j, int k, int l, int m, int n) {
   }

   public void setSectionDirty(int i, int j, int k) {
   }

   public void onSectionBecomingNonEmpty(long l) {
   }

   public void destroyBlockProgress(int i, BlockPos arg, int j) {
   }

   public void onChunkReadyToRender(ChunkPos arg) {
   }

   public void needsUpdate() {
   }

   public boolean isSectionCompiledAndVisible(BlockPos arg) {
      return true;
   }
}
