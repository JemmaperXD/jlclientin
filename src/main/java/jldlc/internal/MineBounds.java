package jldlc.internal;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos.MutableBlockPos;

public final class MineBounds {
   private static final int pzd = 40;
   private static final int pze = 26;
   private static final int pzf = 8;
   private static final Map<Block, Boolean> ORE_CACHE = new IdentityHashMap<>();
   public final int minX;
   public final int minY;
   public final int minZ;
   public final int maxX;
   public final int maxY;
   public final int maxZ;
   public final int ores;

   public MineBounds(int i, int j, int k, int l, int m, int n, int o) {
      this.minX = i;
      this.minY = j;
      this.minZ = k;
      this.maxX = l;
      this.maxY = m;
      this.maxZ = n;
      this.ores = o;
   }

   public static MineBounds empty(BlockPos arg) {
      return new MineBounds(arg.getX(), arg.getY(), arg.getZ(), arg.getX() - 1, arg.getY() - 1, arg.getZ() - 1, 0);
   }

   public boolean contains(int i, int j, int k) {
      return i >= this.minX && i <= this.maxX && j >= this.minY && j <= this.maxY && k >= this.minZ && k <= this.maxZ;
   }

   public boolean contains(BlockPos arg) {
      return this.contains(arg.getX(), arg.getY(), arg.getZ());
   }

   public int volume() {
      return (this.maxX - this.minX + 1) * (this.maxY - this.minY + 1) * (this.maxZ - this.minZ + 1);
   }

   public boolean covers(MineBounds arg) {
      return arg.minX >= this.minX && arg.maxX <= this.maxX && arg.minY >= this.minY && arg.maxY <= this.maxY && arg.minZ >= this.minZ && arg.maxZ <= this.maxZ;
   }

   public Vec3 center() {
      return new Vec3((this.minX + this.maxX + 1) * 0.5, this.maxY + 1.0, (this.minZ + this.maxZ + 1) * 0.5);
   }

   public double distanceTo(Vec3 arg) {
      double d = Math.max(0.0, Math.max(this.minX - arg.x, arg.x - (this.maxX + 1)));
      double d2 = Math.max(0.0, Math.max(this.minY - arg.y, arg.y - (this.maxY + 1)));
      double d3 = Math.max(0.0, Math.max(this.minZ - arg.z, arg.z - (this.maxZ + 1)));
      return Math.sqrt(d * d + d2 * d2 + d3 * d3);
   }

   @Override
   public String toString() {
      return "["
         + this.minX
         + " "
         + this.minY
         + " "
         + this.minZ
         + " .. "
         + this.maxX
         + " "
         + this.maxY
         + " "
         + this.maxZ
         + "] "
         + this.ores
         + " ores";
   }

   public static boolean isOre(BlockState arg) {
      Block block = arg.getBlock();
      Boolean bool = ORE_CACHE.get(block);
      if (bool == null) {
         String text = BuiltInRegistries.BLOCK.getKey(block).getPath();
         bool = text.endsWith("_ore") || text.equals("ancient_debris");
         ORE_CACHE.put(block, bool);
      }

      return bool;
   }

   public static boolean loaded(Level arg, Vec3 arg2) {
      int i = (int)Math.floor(arg2.x);
      int i2 = (int)Math.floor(arg2.z);

      for (int i3 = i - 40 >> 4; i3 <= i + 40 >> 4; i3++) {
         for (int i4 = i2 - 40 >> 4; i4 <= i2 + 40 >> 4; i4++) {
            if (!arg.hasChunk(i3, i4)) {
               return false;
            }
         }
      }

      return true;
   }

   public static MineBounds detect(Level arg, Vec3 arg2) {
      int i = (int)Math.floor(arg2.x);
      int i2 = (int)Math.floor(arg2.y);
      int i3 = (int)Math.floor(arg2.z);
      byte b = 81;
      byte b2 = 35;
      int[] is = new int[b];
      int[] is2 = new int[b];
      int[] is3 = new int[b2];
      int i4 = 0;
      MutableBlockPos obj = new MutableBlockPos();

      for (int i5 = 0; i5 < b; i5++) {
         for (int i6 = 0; i6 < b; i6++) {
            int i7 = i - 40 + i5;
            int i8 = i3 - 40 + i6;
            if (arg.hasChunk(i7 >> 4, i8 >> 4)) {
               for (int i9 = 0; i9 < b2; i9++) {
                  obj.set(i7, i2 - 26 + i9, i8);
                  if (isOre(arg.getBlockState(obj))) {
                     is[i5]++;
                     is2[i6]++;
                     is3[i9]++;
                     i4++;
                  }
               }
            }
         }
      }

      if (i4 < 12) {
         return null;
      } else {
         int[] is4 = findSpan(is);
         int[] is5 = findSpan(is2);
         int[] is6 = findSpan(is3);
         if (is4 != null && is5 != null && is6 != null) {
            int i15 = is4[1] - is4[0] + 1;
            int i16 = is5[1] - is5[0] + 1;
            int i10 = is6[1] - is6[0] + 1;
            if (i15 >= 4 && i16 >= 4 && i15 <= 90 && i16 <= 90 && i10 >= 1 && i10 <= 32) {
               MineBounds pzc2 = new MineBounds(
                  i - 40 + is4[0], i2 - 26 + is6[0], i3 - 40 + is5[0], i - 40 + is4[1], i2 - 26 + is6[1], i3 - 40 + is5[1], 0
               );
               int i11 = 0;

               for (int i12 = pzc2.minX; i12 <= pzc2.maxX; i12++) {
                  for (int i13 = pzc2.minZ; i13 <= pzc2.maxZ; i13++) {
                     for (int i14 = pzc2.minY; i14 <= pzc2.maxY; i14++) {
                        if (isOre(arg.getBlockState(obj.set(i12, i14, i13)))) {
                           i11++;
                        }
                     }
                  }
               }

               return !(i11 < i4 * 0.6) && i11 >= 10 ? new MineBounds(pzc2.minX, pzc2.minY, pzc2.minZ, pzc2.maxX, pzc2.maxY, pzc2.maxZ, i11) : null;
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static int[] findSpan(int[] is) {
      int i = 0;

      for (int i2 : is) {
         i = Math.max(i, i2);
      }

      int i5 = Math.max(2, (int)Math.ceil(i * 0.12));
      int i6 = -1;
      int i7 = -1;
      long l2 = 0L;
      int i3 = -1;
      long l = 0L;

      for (int i4 = 0; i4 <= is.length; i4++) {
         boolean flag = i4 < is.length && is[i4] >= i5;
         if (flag) {
            if (i3 < 0) {
               i3 = i4;
               l = 0L;
            }

            l += is[i4];
         } else if (i3 >= 0) {
            if (l > l2) {
               l2 = l;
               i6 = i3;
               i7 = i4 - 1;
            }

            i3 = -1;
         }
      }

      return i6 < 0 ? null : new int[]{i6, i7};
   }
}
