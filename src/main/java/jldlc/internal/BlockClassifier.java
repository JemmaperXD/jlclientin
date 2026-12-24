package jldlc.internal;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongPredicate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;

public final class BlockClassifier {
   private static final Map<BlockState, Byte> kindCache = new ConcurrentHashMap<>();

   private BlockClassifier() {
   }

   public static boolean diamond(BlockState arg) {
      return arg.is(Blocks.DIAMOND_ORE) || arg.is(Blocks.DEEPSLATE_DIAMOND_ORE);
   }

   public static BlockPos standing(Level arg, LocalPlayer arg2) {
      BlockPos pos = arg2.blockPosition();
      return arg2.getY() - pos.getY() >= 0.49 && !arg.getBlockState(pos).getCollisionShape(arg, pos).isEmpty() ? pos.above() : pos;
   }

   public static byte kind(Level arg, BlockPos arg2, BlockState arg3) {
      if (arg3.isAir()) {
         return 0;
      } else {
         Byte byte2 = kindCache.get(arg3);
         if (byte2 != null) {
            return byte2;
         } else {
            boolean flag = !arg3.getFluidState().isEmpty();
            int i;
            if (arg3.getShape(arg, arg2).isEmpty()) {
               i = flag ? 5 : 0;
            } else if (flag || arg3.getDestroySpeed(arg, arg2) < 0.0F || arg3.getCollisionShape(arg, arg2).isEmpty()) {
               i = 4;
            } else if (diamond(arg3)) {
               i = 2;
            } else if (MineGrid.value(arg3) > 0.0F) {
               i = 3;
            } else {
               i = arg3.isCollisionShapeFullBlock(arg, arg2) ? 1 : 6;
            }

            kindCache.put(arg3, Byte.valueOf((byte)i));
            return (byte)i;
         }
      }
   }

   public static byte code(Level arg, LocalPlayer arg2, BlockPos arg3, BlockState arg4, MineBounds arg5, Map<BlockState, Boolean> map) {
      byte b = kind(arg, arg3, arg4);
      if (!MineBlockCodes.minable(b)) {
         return b;
      } else if (arg5 != null && !arg5.contains(arg3)) {
         return 4;
      } else {
         Boolean bool = (Boolean)map.get(arg4);
         if (bool == null) {
            bool = arg4.getDestroyProgress(arg2, arg, arg3) < 1.0F;
            map.put(arg4, bool);
         }

         return bool ? (byte)(b | 8) : b;
      }
   }

   public static BlockGridSnapshot snap(Level arg, LocalPlayer arg2, BlockPos arg3, MineBounds arg4, LongPredicate longPredicate, LongPredicate longPredicate2) {
      byte[] bs = new byte[2475];
      int i = arg3.getX() - 7;
      int i2 = arg3.getY() - 3;
      int i3 = arg3.getZ() - 7;
      MutableBlockPos obj = new MutableBlockPos();
      IdentityHashMap identityHashMap = new IdentityHashMap();

      for (int i4 = 0; i4 < 15; i4++) {
         for (int i5 = 0; i5 < 11; i5++) {
            for (int i6 = 0; i6 < 15; i6++) {
               obj.set(i + i4, i2 + i5, i3 + i6);
               long l = obj.asLong();
               byte b;
               if (longPredicate2 != null && longPredicate2.test(l)) {
                  b = 0;
               } else {
                  b = code(arg, arg2, obj, arg.getBlockState(obj), arg4, identityHashMap);
                  if (longPredicate != null && MineBlockCodes.minable(b) && longPredicate.test(l)) {
                     b = 4;
                  }
               }

               bs[BlockGridSnapshot.index(i4, i5, i6)] = b;
            }
         }
      }

      return new BlockGridSnapshot(i, i2, i3, bs);
   }
}
