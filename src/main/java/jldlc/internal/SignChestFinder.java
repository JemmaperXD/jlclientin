package jldlc.internal;

import java.util.Locale;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;

public final class SignChestFinder {
   private SignChestFinder() {
   }

   public static BlockPos find(Minecraft arg, BlockPos arg2, String... strings) {
      return find(arg, arg2, 10, 5, strings);
   }

   public static BlockPos find(Minecraft arg, BlockPos arg2, int i, int j, String... strings) {
      if (arg.level != null && arg2 != null) {
         BlockPos pos = null;
         double d = Double.MAX_VALUE;
         int i2 = arg2.getX() >> 4;
         int i3 = arg2.getZ() >> 4;
         int i4 = (i >> 4) + 1;

         for (int i5 = -i4; i5 <= i4; i5++) {
            for (int i6 = -i4; i6 <= i4; i6++) {
               LevelChunk worldChunk = arg.level.getChunkSource().getChunk(i2 + i5, i3 + i6, false);
               if (worldChunk != null) {
                  for (BlockEntity block : worldChunk.getBlockEntities().values()) {
                     if (block instanceof SignBlockEntity signBlock) {
                        BlockPos pos2 = signBlock.getBlockPos();
                        if (Math.abs(pos2.getX() - arg2.getX()) <= i
                           && Math.abs(pos2.getY() - arg2.getY()) <= j
                           && Math.abs(pos2.getZ() - arg2.getZ()) <= i
                           && matches(signBlock, strings)) {
                           BlockPos pos3 = chestFor(arg.level, pos2);
                           if (pos3 != null) {
                              double d2 = pos3.distSqr(arg2);
                              if (d2 < d) {
                                 d = d2;
                                 pos = pos3;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return pos;
      } else {
         return null;
      }
   }

   public static boolean matches(SignBlockEntity arg, String... strings) {
      for (boolean flag : new boolean[]{true, false}) {
         Component[] messages = arg.getText(flag).getMessages(false);

         for (Component message : messages) {
            if (message != null) {
               String text = message.getString().replace(" ", "").toLowerCase(Locale.ROOT).replace('ё', 'е');

               for (String text2 : strings) {
                  if (text.contains(text2)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   public static BlockPos chestFor(Level arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      if (state.getBlock() instanceof WallSignBlock) {
         BlockPos pos = arg2.relative(((Direction)state.getValue(WallSignBlock.FACING)).getOpposite());
         if (isChest(arg, pos)) {
            return pos;
         } else {
            return isChest(arg, arg2.below()) ? arg2.below() : null;
         }
      } else if (state.getBlock() instanceof WallHangingSignBlock) {
         Direction direction = (Direction)state.getValue(WallHangingSignBlock.FACING);

         for (Direction direction2 : new Direction[]{direction.getClockWise(), direction.getCounterClockWise(), direction.getOpposite()}) {
            if (isChest(arg, arg2.relative(direction2))) {
               return arg2.relative(direction2);
            }
         }

         return isChest(arg, arg2.below()) ? arg2.below() : null;
      } else if (state.getBlock() instanceof CeilingHangingSignBlock) {
         return isChest(arg, arg2.above()) ? arg2.above() : null;
      } else {
         return isChest(arg, arg2.below()) ? arg2.below() : null;
      }
   }

   public static boolean isChest(Level arg, BlockPos arg2) {
      return arg.getBlockState(arg2).getBlock() instanceof ChestBlock;
   }
}
