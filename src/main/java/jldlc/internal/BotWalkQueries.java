package jldlc.internal;

import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;

public final class BotWalkQueries {
   public static final double MAX_JUMP = 1.25;

   private BotWalkQueries() {
   }

   private static Minecraft pqi() {
      return Minecraft.getInstance();
   }

   public static double getStandY(BlockPos arg) {
      Minecraft client = pqi();
      return client.level == null ? arg.getY() : WalkPathfinder.getStandY(client.level, arg);
   }

   public static boolean isBlockedHorizontally() {
      Minecraft client = pqi();
      return client.player == null ? false : client.player.horizontalCollision && client.player.getDeltaMovement().horizontalDistanceSqr() < 0.0025;
   }

   public static double getFrontStepUp(float f) {
      Minecraft client = pqi();
      if (client.player != null && client.level != null) {
         Vec3 vec = Vec3.directionFromRotation(0.0F, f).normalize();
         BlockPos pos = BlockPos.containing(
            client.player.getX() + vec.x * 0.65,
            client.player.getY() + 0.1,
            client.player.getZ() + vec.z * 0.65
         );
         double d = Double.NEGATIVE_INFINITY;

         for (int i = 0; i <= 2; i++) {
            BlockPos pos2 = pos.above(i);
            VoxelShape voxelShape = client.level.getBlockState(pos2).getCollisionShape(client.level, pos2);
            if (voxelShape.isEmpty()) {
               break;
            }

            d = pos2.getY() + voxelShape.max(Axis.Y);
         }

         return d == Double.NEGATIVE_INFINITY ? 0.0 : Math.max(0.0, d - client.player.getY());
      } else {
         return 0.0;
      }
   }

   public static boolean isJumpUseful(float f) {
      double d = getFrontStepUp(f);
      return d > 0.6 && d <= 1.25;
   }

   public static boolean onClimbable(Player arg) {
      return arg != null && arg.onClimbable() && !arg.isInWater() && !arg.getAbilities().flying;
   }

   public static Vec3 awayFromClimbable(Player arg) {
      Minecraft client = pqi();
      if (client.level != null && arg != null) {
         BlockPos pos = arg.blockPosition();
         double d = 0.0;
         double d2 = 0.0;

         for (BlockPos pos2 : new BlockPos[]{pos, pos.above()}) {
            BlockState state = client.level.getBlockState(pos2);
            if (state.getBlock() instanceof VineBlock) {
               for (Direction direction2 : Plane.HORIZONTAL) {
                  BooleanProperty booleanProperty = VineBlock.getPropertyForFace(direction2);
                  if (booleanProperty != null && (Boolean)state.getValue(booleanProperty)) {
                     d -= direction2.getStepX();
                     d2 -= direction2.getStepZ();
                  }
               }
            } else if (state.getBlock() instanceof LadderBlock) {
               Direction direction = (Direction)state.getValue(LadderBlock.FACING);
               d += direction.getStepX();
               d2 += direction.getStepZ();
            }
         }

         if (d == 0.0 && d2 == 0.0) {
            for (Direction direction3 : Plane.HORIZONTAL) {
               BlockPos pos3 = pos.relative(direction3);
               boolean flag = client.level.getBlockState(pos3).getCollisionShape(client.level, pos3).isEmpty()
                  && client.level.getBlockState(pos3.above()).getCollisionShape(client.level, pos3.above()).isEmpty()
                  && !client.level.getBlockState(pos3).is(BlockTags.CLIMBABLE);
               if (flag) {
                  return new Vec3(direction3.getStepX(), 0.0, direction3.getStepZ());
               }
            }

            return null;
         } else {
            double d3 = Math.hypot(d, d2);
            return new Vec3(d / d3, 0.0, d2 / d3);
         }
      } else {
         return null;
      }
   }

   public static void resetKeys() {
      Minecraft client = pqi();
      if (client.options != null) {
         client.options.keyUp.setDown(false);
         client.options.keyDown.setDown(false);
         client.options.keyLeft.setDown(false);
         client.options.keyRight.setDown(false);
         client.options.keyJump.setDown(false);
         client.options.keySprint.setDown(false);
      }
   }

   public static boolean hasReachedNode(BlockPos arg) {
      Minecraft client = pqi();
      if (client.player == null) {
         return false;
      } else {
         double d = client.player.getX() - (arg.getX() + 0.5);
         double d2 = client.player.getZ() - (arg.getZ() + 0.5);
         double d3 = d * d + d2 * d2;
         boolean flag = d3 < 0.36;
         double d4 = client.player.getY() - getStandY(arg);
         boolean flag2 = d4 > -0.6 && d4 < 1.6;
         return flag && flag2;
      }
   }
}
