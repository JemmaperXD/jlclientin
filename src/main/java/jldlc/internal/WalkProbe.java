package jldlc.internal;

import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;

public final class WalkProbe {
   public static final double STEP = 0.6;

   private WalkProbe() {
   }

   public static boolean bodyFits(Level arg, Entity arg2, double d, double e, double f, double g) {
      AABB box = new AABB(d - g, f + 0.6, e - g, d + g, f + 1.8, e + g);

      for (VoxelShape voxelShape : arg.getBlockCollisions(arg2, box)) {
         if (!voxelShape.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public static boolean water(Level arg, double d, double e, double f) {
      MutableBlockPos obj = new MutableBlockPos((int)Math.floor(d), (int)Math.floor(e + 0.1), (int)Math.floor(f));
      if (arg.getFluidState(obj).is(FluidTags.WATER)) {
         return true;
      } else {
         obj.move(Direction.DOWN);
         return arg.getFluidState(obj).is(FluidTags.WATER) && e - obj.getY() < 1.05;
      }
   }

   public static double standAt(Level arg, double d, double e, double f, double g) {
      int i = (int)Math.floor(d);
      int i2 = (int)Math.floor(f);
      if (water(arg, d, e, f)) {
         return e;
      } else {
         MutableBlockPos obj = new MutableBlockPos();
         int i3 = (int)Math.floor(e + 0.6);
         int i4 = (int)Math.floor(e - g) - 1;

         for (int i5 = i3; i5 >= i4; i5--) {
            obj.set(i, i5, i2);
            BlockState state = arg.getBlockState(obj);
            VoxelShape voxelShape = state.getCollisionShape(arg, obj);
            if (!voxelShape.isEmpty()) {
               double d2 = i5 + voxelShape.max(Axis.Y);
               if (d2 > e + 0.6 + 1.0E-4) {
                  return Double.NaN;
               }

               if (d2 < e - g - 1.0E-4) {
                  return Double.NaN;
               }

               return d2;
            }

            if (state.getFluidState().is(FluidTags.WATER)) {
               return Math.max(i5 + 1.0, e - g);
            }
         }

         return Double.NaN;
      }
   }

   public static boolean hazard(Level arg, double d, double e, double f) {
      int i = (int)Math.floor(d);
      int i2 = (int)Math.floor(f);
      int i3 = (int)Math.floor(e + 0.01);
      MutableBlockPos obj = new MutableBlockPos();

      for (int i4 = -1; i4 <= 1; i4++) {
         obj.set(i, i3 + i4, i2);
         if (BlockSnapshotCodec.hazard(arg.getBlockState(obj))) {
            return true;
         }
      }

      return false;
   }

   public static boolean blocked(BlockPos arg, List<BlockPos> list, double d, Set<BlockPos> set) {
      if (set.isEmpty() || !set.contains(arg) && !set.contains(arg.below())) {
         if (!list.isEmpty() && d > 0.0) {
            double d2 = d * d;

            for (BlockPos pos : list) {
               double d3 = pos.getX() - arg.getX();
               double d4 = pos.getZ() - arg.getZ();
               double d5 = pos.getY() - arg.getY();
               if (d3 * d3 + d4 * d4 + d5 * d5 <= d2) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return true;
      }
   }
}
