package jldlc.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public final class WalkPathfinder {
   private static final int maxExpansions = 6000;
   private static final int maxDropScan = 100;
   public static final double STEP_HEIGHT = 0.6;
   public static final double JUMP_HEIGHT = 1.2;
   private static final double climbPenalty = 8.0;
   private static final int[][] neighborOffsets = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
   private static final int[][] diagonalOffsets = new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
   private static final Direction[] horizontalDirections = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

   private WalkPathfinder() {
   }

   public static List<BlockPos> findPath(BlockPos arg, BlockPos arg2, List<BlockPos> list, double d, boolean bl) {
      return findPath(arg, arg2, list, d, bl, Collections.emptySet());
   }

   public static List<BlockPos> findPath(BlockPos arg, BlockPos arg2, List<BlockPos> list, double d, boolean bl, Set<BlockPos> set) {
      Minecraft client = Minecraft.getInstance();
      return client.level == null ? null : findPath(client.level, client.player, arg, arg2, list, d, bl, set);
   }

   public static List<BlockPos> findPath(
      BlockGetter arg, Entity arg2, BlockPos arg3, BlockPos arg4, List<BlockPos> list, double d, boolean bl, Set<BlockPos> set
   ) {
      return findPath(arg, arg2, arg3, arg4, list, d, bl, set, null);
   }

   public static List<BlockPos> findPath(
      BlockGetter arg, Entity arg2, BlockPos arg3, BlockPos arg4, List<BlockPos> list, double d, boolean bl, Set<BlockPos> set, ValueNoise2D arg5
   ) {
      HashMap map = bl ? new HashMap() : null;
      PriorityQueue priorityQueue = new PriorityQueue<>(Comparator.comparingDouble(PathNode::fCost));
      HashMap map2 = new HashMap();
      HashSet set2 = new HashSet();
      PathNode pqj2 = new PathNode(arg3);
      pqj2.gCost = 0.0;
      pqj2.hCost = distance(arg3, arg4);
      priorityQueue.add(pqj2);
      map2.put(arg3, 0.0);
      PathNode pqj3 = pqj2;
      double d2 = pqj2.hCost;
      ArrayList list2 = new ArrayList(8);
      int i = 0;

      while (!priorityQueue.isEmpty() && i++ < 6000) {
         PathNode pqj4 = (PathNode)priorityQueue.poll();
         if (set2.add(pqj4.pos)) {
            if (pqj4.hCost < d2) {
               d2 = pqj4.hCost;
               pqj3 = pqj4;
            }

            if (distance(pqj4.pos, arg4) <= 2.0 && canReachTarget(arg, arg2, pqj4.pos, arg4)) {
               return reconstructPath(pqj4);
            }

            double d3 = getStandY(arg, pqj4.pos);
            List list3 = neighbors(arg, pqj4.pos, list, d, set, list2);

            for (int i2 = 0; i2 < list3.size(); i2++) {
               BlockPos pos = (BlockPos)list3.get(i2);
               if (!set2.contains(pos)) {
                  double d4 = distance(pqj4.pos, pos);
                  if (arg5 != null) {
                     d4 *= arg5.at(pos.getX(), pos.getZ());
                  }

                  double d5 = getStandY(arg, pos) - d3;
                  if ((Boolean)list2.get(i2)) {
                     d4 += 0.5;
                  }

                  if (d5 < -1.5) {
                     d4 += 0.2;
                  }

                  if (map != null && d5 < -3.2) {
                     d4 += (-d5 - 3.2) * 1.5;
                  }

                  if (map != null) {
                     d4 += wallPenalty(arg, pos, map) * (arg5 == null ? 1.0 : arg5.wall);
                  }

                  if (isClimbable(arg, pos) || isClimbable(arg, pos.above())) {
                     d4 += 8.0;
                  }

                  double d6 = pqj4.gCost + d4;
                  Double num = (Double)map2.get(pos);
                  if (num == null || !(d6 >= num - 1.0E-6)) {
                     map2.put(pos, d6);
                     PathNode pqj5 = new PathNode(pos);
                     pqj5.gCost = d6;
                     pqj5.hCost = distance(pos, arg4);
                     pqj5.parent = pqj4;
                     priorityQueue.add(pqj5);
                  }
               }
            }
         }
      }

      return pqj3.parent != null ? reconstructPath(pqj3) : null;
   }

   public static double getStandY(BlockGetter arg, BlockPos arg2) {
      BlockPos pos = arg2.below();
      VoxelShape voxelShape = arg.getBlockState(pos).getCollisionShape(arg, pos);
      return voxelShape.isEmpty() ? arg2.getY() : pos.getY() + voxelShape.max(Axis.Y);
   }

   static List<BlockPos> neighbors(BlockGetter arg, BlockPos arg2, List<BlockPos> list, double d, Set<BlockPos> set, List<Boolean> list2) {
      ArrayList list3 = new ArrayList(8);
      list2.clear();
      double d2 = getStandY(arg, arg2);

      for (int[] is : neighborOffsets) {
         int i = is[0];
         int i2 = is[1];
         boolean flag = i != 0 && i2 != 0;
         if (!flag
            || isPassable(arg, arg2.offset(i, 0, 0))
               && isPassable(arg, arg2.offset(0, 0, i2))
               && isPassable(arg, arg2.offset(i, 1, 0))
               && isPassable(arg, arg2.offset(0, 1, i2))) {
            BlockPos pos = arg2.offset(i, 0, i2);
            if (isSafeStand(arg, pos, list, d)) {
               if (!set.contains(pos)) {
                  list3.add(pos);
                  list2.add(false);
               }
            } else {
               BlockPos pos2 = pos.above();
               if (isSafeStand(arg, pos2, list, d)) {
                  if (!set.contains(pos2)) {
                     double d4 = getStandY(arg, pos2);
                     double d3 = d4 - d2;
                     boolean flag2 = d3 <= 0.6 || !flag && isStepUpBlock(arg, pos, i, i2, d2);
                     boolean flag3 = !flag2 && d3 <= 1.2 && !isTallBlock(arg, pos);
                     if (flag2 || flag3) {
                        boolean flag4 = flag3 || d4 + 1.8 > arg2.getY() + 2.0 + 1.0E-4;
                        if (!flag4
                           || isPassable(arg, arg2.above(2))
                              && (!flag || isPassable(arg, arg2.offset(i, 2, 0)) && isPassable(arg, arg2.offset(0, 2, i2)))) {
                           list3.add(pos2);
                           list2.add(flag3);
                        }
                     }
                  }
               } else if (isPassable(arg, pos.above())) {
                  for (int i3 = 1; i3 <= 100; i3++) {
                     BlockPos pos3 = pos.below(i3);
                     if (!isPassable(arg, pos3.above()) || isClimbable(arg, pos3.above())) {
                        break;
                     }

                     if (isSafeStand(arg, pos3, list, d)) {
                        if (!set.contains(pos3)) {
                           list3.add(pos3);
                           list2.add(false);
                        }
                        break;
                     }
                  }
               }
            }
         }
      }

      return list3;
   }

   private static boolean isStepUpBlock(BlockGetter arg, BlockPos arg2, int i, int j, double d) {
      VoxelShape voxelShape = arg.getBlockState(arg2).getCollisionShape(arg, arg2);
      if (voxelShape.isEmpty()) {
         return false;
      } else {
         double d2 = voxelShape.max(Axis.Y);
         double d3 = i < 0 ? 0.5 : 0.0;
         double d4 = i > 0 ? 0.5 : 1.0;
         double d5 = j < 0 ? 0.5 : 0.0;
         double d6 = j > 0 ? 0.5 : 1.0;
         double d7 = 0.0;

         for (AABB box : voxelShape.toAabbs()) {
            if (box.maxX > d3 + 1.0E-4 && box.minX < d4 - 1.0E-4 && box.maxZ > d5 + 1.0E-4 && box.minZ < d6 - 1.0E-4
               )
             {
               d7 = Math.max(d7, box.maxY);
            }
         }

         return d7 >= d2 - 1.0E-4 ? false : arg2.getY() + d7 - d <= 0.6001 && d2 - d7 <= 0.6001;
      }
   }

   private static double wallPenalty(BlockGetter arg, BlockPos arg2, Map<BlockPos, Double> map) {
      Double num = (Double)map.get(arg2);
      if (num != null) {
         return num;
      } else {
         double d = 0.0;

         for (Direction direction : horizontalDirections) {
            BlockPos pos = arg2.relative(direction);
            if (!isPassable(arg, pos) || !isPassable(arg, pos.above())) {
               d += 0.32;
            }
         }

         for (int[] is : diagonalOffsets) {
            if (!isPassable(arg, arg2.offset(is[0], 0, is[1])) || !isPassable(arg, arg2.offset(is[0], 1, is[1]))) {
               d += 0.14;
            }
         }

         map.put(arg2.immutable(), d);
         return d;
      }
   }

   private static boolean isTallBlock(BlockGetter arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      VoxelShape voxelShape = state.getCollisionShape(arg, arg2);
      return voxelShape.isEmpty() ? false : voxelShape.max(Axis.Y) > 1.0;
   }

   private static boolean isSafeStand(BlockGetter arg, BlockPos arg2, List<BlockPos> list, double d) {
      if (!list.isEmpty() && d > 0.0) {
         double d2 = d * d;

         for (BlockPos pos : list) {
            if (arg2.distSqr(pos) <= d2) {
               return false;
            }
         }
      }

      if (isPassable(arg, arg2) && isPassable(arg, arg2.above())) {
         BlockPos pos3 = arg2.below();
         BlockState state = arg.getBlockState(pos3);
         if (isPassable(arg, pos3) && !state.is(Blocks.WATER)) {
            return false;
         } else if (isTallBlock(arg, pos3)) {
            return false;
         } else if (isHotBlock(state)) {
            return false;
         } else {
            BlockState state2 = arg.getBlockState(arg2);
            if (!state2.is(Blocks.LAVA) && !state2.is(Blocks.FIRE)) {
               for (Direction direction : horizontalDirections) {
                  BlockPos pos2 = arg2.relative(direction);
                  if (isHotBlock(arg.getBlockState(pos2)) || isHotBlock(arg.getBlockState(pos2.below()))) {
                     return false;
                  }
               }

               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean isHotBlock(BlockState arg) {
      return arg.is(Blocks.LAVA)
         || arg.is(Blocks.FIRE)
         || arg.is(Blocks.CAMPFIRE)
         || arg.is(Blocks.MAGMA_BLOCK);
   }

   private static boolean isPassable(BlockGetter arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      return state.getCollisionShape(arg, arg2).isEmpty() && !state.is(Blocks.LAVA);
   }

   public static boolean isClimbable(BlockGetter arg, BlockPos arg2) {
      return arg.getBlockState(arg2).is(BlockTags.CLIMBABLE);
   }

   private static boolean canReachTarget(BlockGetter arg, Entity arg2, BlockPos arg3, BlockPos arg4) {
      if (distance(arg3, arg4) > 4.0) {
         return false;
      } else {
         Vec3 vec = new Vec3(arg3.getX() + 0.5, getStandY(arg, arg3) + 1.62, arg3.getZ() + 0.5);
         Vec3 vec2 = Vec3.atCenterOf(arg4);
         BlockHitResult hit = arg.clip(
            new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, arg2 == null ? CollisionContext.empty() : CollisionContext.of(arg2))
         );
         return hit.getType() == Type.MISS || hit.getBlockPos().equals(arg4);
      }
   }

   private static double distance(BlockPos arg, BlockPos arg2) {
      double d = arg.getX() - arg2.getX();
      double d2 = arg.getY() - arg2.getY();
      double d3 = arg.getZ() - arg2.getZ();
      return Math.sqrt(d * d + d2 * d2 + d3 * d3);
   }

   private static List<BlockPos> reconstructPath(PathNode arg) {
      ArrayList list = new ArrayList();

      for (PathNode pqj2 = arg; pqj2 != null && pqj2.parent != null; pqj2 = pqj2.parent) {
         list.add(pqj2.pos);
      }

      Collections.reverse(list);
      return list;
   }
}
