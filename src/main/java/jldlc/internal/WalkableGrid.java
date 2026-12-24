package jldlc.internal;

import java.util.Arrays;
import java.util.function.IntPredicate;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;

public final class WalkableGrid {
   final int x0;
   final int z0;
   final int w;
   final int d;
   final int y;
   final boolean[] open;
   final int start;

   WalkableGrid(MinerWalker arg, Level arg2, LocalPlayer arg3, int i) {
      this.y = i;
      this.x0 = arg.area.minX - 4;
      this.z0 = arg.area.minZ - 4;
      this.w = arg.area.maxX - arg.area.minX + 9;
      this.d = arg.area.maxZ - arg.area.minZ + 9;
      this.open = new boolean[this.w * this.d];
      MutableBlockPos obj = new MutableBlockPos();

      for (int i2 = 0; i2 < this.w; i2++) {
         for (int i3 = 0; i3 < this.d; i3++) {
            int i4 = this.x0 + i2;
            int i5 = this.z0 + i3;
            this.open[i2 * this.d + i3] = MinerWalker.qjs(arg2, obj.set(i4, i, i5))
               && MinerWalker.qjs(arg2, obj.set(i4, i + 1, i5))
               && !MinerWalker.qjs(arg2, obj.set(i4, i - 1, i5));
         }
      }

      BlockPos pos = MinerWalker.standing(arg2, arg3);
      int i6 = pos.getX() - this.x0;
      int i7 = pos.getZ() - this.z0;
      this.start = i6 >= 0 && i7 >= 0 && i6 < this.w && i7 < this.d ? i6 * this.d + i7 : -1;
      if (this.start >= 0) {
         this.open[this.start] = true;
      }
   }

   int index(int i, int j) {
      int i2 = i - this.x0;
      int i3 = j - this.z0;
      return i2 >= 0 && i3 >= 0 && i2 < this.w && i3 < this.d ? i2 * this.d + i3 : -1;
   }

   int cellX(int i) {
      return this.x0 + i / this.d;
   }

   int cellZ(int i) {
      return this.z0 + i % this.d;
   }

   int[] path(IntPredicate intPredicate) {
      if (this.start < 0) {
         return null;
      } else {
         int[] is = new int[this.w * this.d];
         Arrays.fill(is, -2);
         int[] is2 = new int[this.w * this.d];
         int i = 0;
         int i2 = 0;
         is2[i2++] = this.start;
         is[this.start] = -1;
         int i3 = -1;

         while (i < i2) {
            int i4 = is2[i++];
            if (intPredicate.test(i4)) {
               i3 = i4;
               break;
            }

            int i5 = i4 / this.d;
            int i6 = i4 % this.d;

            for (int[] is3 : MinerWalker.GRID_DIRS) {
               int i7 = i5 + is3[0];
               int i8 = i6 + is3[1];
               if (i7 >= 0 && i8 >= 0 && i7 < this.w && i8 < this.d) {
                  int i9 = i7 * this.d + i8;
                  if (is[i9] == -2
                     && this.open[i9]
                     && (is3[0] == 0 || is3[1] == 0 || this.open[i7 * this.d + i6] && this.open[i5 * this.d + i8])) {
                     is[i9] = i4;
                     is2[i2++] = i9;
                  }
               }
            }
         }

         if (i3 < 0) {
            return null;
         } else {
            int i10 = 0;

            for (int i11 = i3; i11 != -1; i11 = is[i11]) {
               i10++;
            }

            int[] is4 = new int[i10];
            int i12 = i3;

            for (int i13 = i10 - 1; i12 != -1; i13--) {
               is4[i13] = i12;
               i12 = is[i12];
            }

            return is4;
         }
      }
   }

   Vec3 waypoint(LocalPlayer arg, int[] is) {
      int i = Math.min(1, is.length - 1);

      for (int i2 = Math.min(4, is.length - 1); i2 > i; i2--) {
         if (this.isWalkClear(arg.getX(), arg.getZ(), this.cellX(is[i2]) + 0.5, this.cellZ(is[i2]) + 0.5)) {
            i = i2;
            break;
         }
      }

      return new Vec3(this.cellX(is[i]) + 0.5, this.y, this.cellZ(is[i]) + 0.5);
   }

   private boolean isWalkClear(double d, double e, double f, double g) {
      double d2 = Math.hypot(f - d, g - e);
      int i = Math.max(1, (int)Math.ceil(d2 / 0.25));

      for (int i2 = 1; i2 <= i; i2++) {
         double d3 = (double)i2 / i;
         double d4 = d + (f - d) * d3;
         double d5 = e + (g - e) * d3;

         for (double d6 = -0.3; d6 <= 0.3; d6 += 0.6) {
            for (double d7 = -0.3; d7 <= 0.3; d7 += 0.6) {
               int i3 = this.index(Mth.floor(d4 + d6), Mth.floor(d5 + d7));
               if (i3 < 0 || !this.open[i3]) {
                  return false;
               }
            }
         }
      }

      return true;
   }
}
