package jldlc.internal;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;

public final class BlockSnapshotCodec {
   private BlockSnapshotCodec() {
   }

   public static boolean hazard(BlockState arg) {
      return arg.is(Blocks.LAVA)
         || arg.is(Blocks.FIRE)
         || arg.is(Blocks.SOUL_FIRE)
         || arg.is(Blocks.MAGMA_BLOCK)
         || arg.is(Blocks.CAMPFIRE)
         || arg.is(Blocks.SOUL_CAMPFIRE)
         || arg.is(Blocks.CACTUS)
         || arg.is(Blocks.SWEET_BERRY_BUSH)
         || arg.is(Blocks.WITHER_ROSE)
         || arg.is(Blocks.POWDER_SNOW)
         || arg.is(Blocks.POINTED_DRIPSTONE)
         || arg.getFluidState().is(FluidTags.LAVA);
   }

   public static int code(BlockGetter arg, BlockPos arg2, BlockState arg3, Map<BlockState, Integer> map) {
      if (arg3.isAir()) {
         return 0;
      } else {
         boolean flag = !arg3.hasBlockEntity();
         if (flag) {
            Integer num = (Integer)map.get(arg3);
            if (num != null) {
               return num;
            }
         }

         int i = 0;
         VoxelShape voxelShape = arg3.getCollisionShape(arg, arg2);
         if (!voxelShape.isEmpty()) {
            double d = voxelShape.max(Axis.Y);
            i = d > 1.0001 ? 9 : Math.max(1, Math.min(8, (int)Math.round(d * 8.0)));
            AABB box = voxelShape.bounds();
            if (box.getXsize() < 0.7 || box.getZsize() < 0.7) {
               i |= 128;
            }
         }

         if (arg3.getFluidState().is(FluidTags.WATER)) {
            i |= 16;
         }

         if (hazard(arg3)) {
            i |= 32;
         }

         if (arg3.is(BlockTags.CLIMBABLE)) {
            i |= 64;
         }

         if (flag) {
            map.put(arg3, i);
         }

         return i;
      }
   }

   public static WalkBlockGrid snap(BlockGetter arg, int i, int j, int k) {
      byte[] bs = new byte[1183];
      int i2 = i - 6;
      int i3 = j - 3;
      int i4 = k - 6;
      MutableBlockPos obj = new MutableBlockPos();
      IdentityHashMap identityHashMap = new IdentityHashMap();

      for (int i5 = 0; i5 < 13; i5++) {
         for (int i6 = 0; i6 < 7; i6++) {
            for (int i7 = 0; i7 < 13; i7++) {
               obj.set(i2 + i5, i3 + i6, i4 + i7);
               bs[WalkBlockGrid.index(i5, i6, i7)] = (byte)code(arg, obj, arg.getBlockState(obj), identityHashMap);
            }
         }
      }

      return new WalkBlockGrid(i2, i3, i4, bs);
   }
}
