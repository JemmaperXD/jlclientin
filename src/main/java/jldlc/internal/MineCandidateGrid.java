package jldlc.internal;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;

public final class MineCandidateGrid {
   public static final int F = 32;
   public static final double REACH = 4.5;
   public static final int UP = 2;
   public static final int DOWN = 3;
   private static final int[][] AXIS_DIRS = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
   private static final double[][] FACE_OFFSETS = new double[][]{{0.0, 0.0}, {0.3, 0.3}, {-0.3, 0.3}, {0.3, -0.3}, {-0.3, -0.3}};
   public int n;
   public int[] x = new int[64];
   public int[] y = new int[64];
   public int[] z = new int[64];
   public byte[] face = new byte[64];
   public double[] qx = new double[64];
   public double[] qy = new double[64];
   public double[] qz = new double[64];
   public double[] ang = new double[64];
   public double[] f = new double[2048];

   private MineCandidateGrid() {
   }

   public int indexOf(int i, int j, int k) {
      for (int i2 = 0; i2 < this.n; i2++) {
         if (this.x[i2] == i && this.y[i2] == j && this.z[i2] == k) {
            return i2;
         }
      }

      return -1;
   }

   public int nearest() {
      int i = -1;

      for (int i2 = 0; i2 < this.n; i2++) {
         if (i < 0 || this.ang[i2] < this.ang[i]) {
            i = i2;
         }
      }

      return i;
   }

   private void grow() {
      int i = this.x.length * 2;
      this.x = Arrays.copyOf(this.x, i);
      this.y = Arrays.copyOf(this.y, i);
      this.z = Arrays.copyOf(this.z, i);
      this.face = Arrays.copyOf(this.face, i);
      this.qx = Arrays.copyOf(this.qx, i);
      this.qy = Arrays.copyOf(this.qy, i);
      this.qz = Arrays.copyOf(this.qz, i);
      this.ang = Arrays.copyOf(this.ang, i);
      this.f = Arrays.copyOf(this.f, i * 32);
   }

   public static MineCandidateGrid of(BlockGridSnapshot arg, PlayerTickState arg2) {
      MineCandidateGrid tpn2 = new MineCandidateGrid();
      double d = Math.toRadians(arg2.yaw);
      double d2 = Math.toRadians(arg2.pitch);
      double d3 = -Math.sin(d) * Math.cos(d2);
      double d4 = -Math.sin(d2);
      double d5 = Math.cos(d) * Math.cos(d2);
      int i = (int)Math.floor(arg2.ex);
      int i2 = (int)Math.floor(arg2.ez);
      int i3 = (int)Math.floor(arg2.ey + 4.5);

      for (int i4 = i - 5; i4 <= i + 5; i4++) {
         for (int i5 = i2 - 5; i5 <= i2 + 5; i5++) {
            for (int i6 = arg2.feetY; i6 <= i3; i6++) {
               if (MineBlockCodes.minable(arg.at(i4, i6, i5)) && !(blockDistance(arg2, i4, i6, i5) > 4.5)) {
                  double d6 = Double.MAX_VALUE;
                  double d7 = 0.0;
                  double d8 = 0.0;
                  double d9 = 0.0;
                  int i7 = -1;

                  for (int i8 = 0; i8 < 6; i8++) {
                     int[] is = AXIS_DIRS[i8];
                     if (MineBlockCodes.open(arg.at(i4 + is[0], i6 + is[1], i5 + is[2]))) {
                        double d10 = i4 + 0.5 + is[0] * 0.5;
                        double d11 = i6 + 0.5 + is[1] * 0.5;
                        double d12 = i5 + 0.5 + is[2] * 0.5;
                        if (!((arg2.ex - d10) * is[0] + (arg2.ey - d11) * is[1] + (arg2.ez - d12) * is[2] <= 0.02)) {
                           int i9 = i8 / 2;

                           for (double[] ds : FACE_OFFSETS) {
                              double d13 = i9 == 0 ? d10 : d10 + ds[0];
                              double d14 = i9 == 1 ? d11 : d11 + ds[1];
                              double d15 = i9 == 2 ? d12 : (i9 == 0 ? d12 + ds[0] : d12 + ds[1]);
                              double d16 = d13 - arg2.ex;
                              double d17 = d14 - arg2.ey;
                              double d18 = d15 - arg2.ez;
                              double d19 = Math.sqrt(d16 * d16 + d17 * d17 + d18 * d18);
                              if (!(d19 > 4.5) && !(d19 < 0.3) && !(Math.sqrt(d16 * d16 + d18 * d18) < 0.25)) {
                                 double d20 = (d16 * d3 + d17 * d4 + d18 * d5) / d19;
                                 double d21 = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, d20))));
                                 if (!(d21 >= d6)) {
                                    double d22 = 0.02 / d19;
                                    if (clear(
                                       arg,
                                       arg2.ex,
                                       arg2.ey,
                                       arg2.ez,
                                       d13 + d16 * d22,
                                       d14 + d17 * d22,
                                       d15 + d18 * d22,
                                       i4,
                                       i6,
                                       i5,
                                       null
                                    )) {
                                       d6 = d21;
                                       d7 = d13;
                                       d8 = d14;
                                       d9 = d15;
                                       i7 = i8;
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (i7 >= 0) {
                     if (tpn2.n == tpn2.x.length) {
                        tpn2.grow();
                     }

                     int i10 = tpn2.n++;
                     tpn2.x[i10] = i4;
                     tpn2.y[i10] = i6;
                     tpn2.z[i10] = i5;
                     tpn2.face[i10] = (byte)i7;
                     tpn2.ang[i10] = d6;
                     tpn2.qx[i10] = d7;
                     tpn2.qy[i10] = d8;
                     tpn2.qz[i10] = d9;
                  }
               }
            }
         }
      }

      if (tpn2.n > 0) {
         tpn2.computeFeatures(arg, arg2, d3, d5, findBlockers(arg, arg2, tpn2));
      }

      return tpn2;
   }

   private static double blockDistance(PlayerTickState arg, int i, int j, int k) {
      double d = Math.max(0.0, Math.max(i - arg.ex, arg.ex - (i + 1)));
      double d2 = Math.max(0.0, Math.max(j - arg.ey, arg.ey - (j + 1)));
      double d3 = Math.max(0.0, Math.max(k - arg.ez, arg.ez - (k + 1)));
      return Math.sqrt(d * d + d2 * d2 + d3 * d3);
   }

   private static long blockKey(int i, int j, int k) {
      return (long)(i & 67108863) << 38 | (long)(k & 67108863) << 12 | j & 4095;
   }

   private static LongOpenHashSet findBlockers(BlockGridSnapshot arg, PlayerTickState arg2, MineCandidateGrid arg3) {
      LongOpenHashSet longOpenHashSet = new LongOpenHashSet();

      for (int i = 0; i < arg3.n; i++) {
         longOpenHashSet.add(blockKey(arg3.x[i], arg3.y[i], arg3.z[i]));
      }

      LongOpenHashSet longOpenHashSet2 = new LongOpenHashSet();
      int i2 = (int)Math.floor(arg2.ex);
      int i3 = (int)Math.floor(arg2.ey);
      int i4 = (int)Math.floor(arg2.ez);
      int[] is = new int[3];

      for (int i5 = i2 - 5; i5 <= i2 + 5; i5++) {
         for (int i6 = i4 - 5; i6 <= i4 + 5; i6++) {
            for (int i7 = i3 - 5; i7 <= i3 + 5; i7++) {
               if (MineBlockCodes.target(arg.at(i5, i7, i6)) && !longOpenHashSet.contains(blockKey(i5, i7, i6))) {
                  double d = i5 + 0.5 - arg2.ex;
                  double d2 = i7 + 0.5 - arg2.ey;
                  double d3 = i6 + 0.5 - arg2.ez;
                  if (!(Math.sqrt(d * d + d2 * d2 + d3 * d3) > 5.5)
                     && !clear(arg, arg2.ex, arg2.ey, arg2.ez, i5 + 0.5, i7 + 0.5, i6 + 0.5, i5, i7, i6, is)
                     && MineBlockCodes.minable(arg.at(is[0], is[1], is[2]))) {
                     longOpenHashSet2.add(blockKey(is[0], is[1], is[2]));
                  }
               }
            }
         }
      }

      return longOpenHashSet2;
   }

   static boolean clear(BlockGridSnapshot arg, double d, double e, double f, double g, double h, double i, int j, int k, int l, int[] is) {
      double d2 = g - d;
      double d3 = h - e;
      double d4 = i - f;
      int i2 = (int)Math.floor(d);
      int i3 = (int)Math.floor(e);
      int i4 = (int)Math.floor(f);
      int i5 = d2 > 0.0 ? 1 : (d2 < 0.0 ? -1 : 0);
      int i6 = d3 > 0.0 ? 1 : (d3 < 0.0 ? -1 : 0);
      int i7 = d4 > 0.0 ? 1 : (d4 < 0.0 ? -1 : 0);
      double d5 = i5 == 0 ? Double.MAX_VALUE : 1.0 / Math.abs(d2);
      double d6 = i6 == 0 ? Double.MAX_VALUE : 1.0 / Math.abs(d3);
      double d7 = i7 == 0 ? Double.MAX_VALUE : 1.0 / Math.abs(d4);
      double d8 = i5 > 0 ? (i2 + 1 - d) * d5 : (i5 < 0 ? (d - i2) * d5 : Double.MAX_VALUE);
      double d9 = i6 > 0 ? (i3 + 1 - e) * d6 : (i6 < 0 ? (e - i3) * d6 : Double.MAX_VALUE);
      double d10 = i7 > 0 ? (i4 + 1 - f) * d7 : (i7 < 0 ? (f - i4) * d7 : Double.MAX_VALUE);

      for (int i8 = 0; i8 < 64; i8++) {
         if (i2 == j && i3 == k && i4 == l) {
            return true;
         }

         if (i8 > 0 && !MineBlockCodes.open(arg.at(i2, i3, i4))) {
            if (is != null) {
               is[0] = i2;
               is[1] = i3;
               is[2] = i4;
            }

            return false;
         }

         double d11;
         if (d8 <= d9 && d8 <= d10) {
            d11 = d8;
            d8 += d5;
            i2 += i5;
         } else if (d9 <= d10) {
            d11 = d9;
            d9 += d6;
            i3 += i6;
         } else {
            d11 = d10;
            d10 += d7;
            i4 += i7;
         }

         if (d11 > 1.0) {
            return false;
         }
      }

      return false;
   }

   private void computeFeatures(BlockGridSnapshot arg, PlayerTickState arg2, double d, double e, LongOpenHashSet longOpenHashSet) {
      double d2 = Math.hypot(arg2.vyaw, arg2.vpitch);
      double d3 = Math.hypot(arg2.vx, arg2.vz);
      boolean flag = d3 > 0.04;
      double d4 = Math.hypot(d, e);
      int i = arg.y0 + 11 - 1;

      for (int i2 = 0; i2 < this.n; i2++) {
         int i3 = this.x[i2];
         int i4 = this.y[i2];
         int i5 = this.z[i2];
         byte b = arg.at(i3, i4, i5);
         double d5 = this.qx[i2] - arg2.ex;
         double d6 = this.qy[i2] - arg2.ey;
         double d7 = this.qz[i2] - arg2.ez;
         double d8 = AimAngleMath.wrap(AimAngleMath.yawTo(d5, d7) - arg2.yaw);
         double d9 = AimAngleMath.pitchTo(d6, Math.sqrt(d5 * d5 + d7 * d7)) - arg2.pitch;
         double d10 = 0.0;
         double d11 = 0.0;
         if (d2 > 0.5) {
            d10 = (d8 * arg2.vyaw + d9 * arg2.vpitch) / d2;
            d11 = Math.abs(d8 * arg2.vpitch - d9 * arg2.vyaw) / d2;
         }

         double d12 = i3 + 0.5 - arg2.ex;
         double d13 = i4 + 0.5 - arg2.ey;
         double d14 = i5 + 0.5 - arg2.ez;
         double d15 = Math.sqrt(d12 * d12 + d13 * d13 + d14 * d14);
         int i6 = i4 - arg2.feetY;
         int i7 = 0;
         int i8 = 0;
         int i9 = 0;

         for (int i10 = -1; i10 <= 1; i10++) {
            for (int i11 = -1; i11 <= 1; i11++) {
               for (int i12 = -1; i12 <= 1; i12++) {
                  if (i10 != 0 || i11 != 0 || i12 != 0) {
                     byte b2 = arg.at(i3 + i10, i4 + i11, i5 + i12);
                     if (MineBlockCodes.minable(b2)) {
                        i9++;
                        if (MineBlockCodes.target(b2)) {
                           i7++;
                        } else if (MineBlockCodes.ore(b2)) {
                           i8++;
                        }
                     }
                  }
               }
            }
         }

         int i19 = this.face[i2] / 2;
         int i20 = 0;
         int i21 = 0;

         for (int i22 = -1; i22 <= 1; i22++) {
            for (int i13 = -1; i13 <= 1; i13++) {
               if (i22 != 0 || i13 != 0) {
                  int i14 = i19 == 0 ? 0 : i22;
                  int i15 = i19 == 1 ? 0 : (i19 == 0 ? i22 : i13);
                  int i16 = i19 == 2 ? 0 : i13;
                  byte b3 = arg.at(i3 + i14, i4 + i15, i5 + i16);
                  if (MineBlockCodes.minable(b3)) {
                     i20++;
                     if (MineBlockCodes.target(b3)) {
                        i21++;
                     }
                  }
               }
            }
         }

         int i23 = 0;

         for (int[] is : AXIS_DIRS) {
            if (MineBlockCodes.open(arg.at(i3 + is[0], i4 + is[1], i5 + is[2]))) {
               i23++;
            }
         }

         boolean flag3 = true;

         for (int i24 = i4 + 1; i24 <= i && flag3; i24++) {
            flag3 = !MineBlockCodes.minable(arg.at(i3, i24, i5));
         }

         double d17 = Math.hypot(d12, d14);
         double d18 = flag && d17 > 0.001 ? (arg2.vx * d12 + arg2.vz * d14) / (d3 * d17) : 0.0;
         boolean flag2 = (i6 == 0 || i6 == 1) && d17 < 1.8 && d4 > 0.001 && d17 > 0.001 && (d * d12 + e * d14) / (d4 * d17) > 0.7;
         int i17 = i2 * 32;
         this.f[i17] = this.ang[i2] / 30.0;
         this.f[i17 + 1] = Math.log1p(this.ang[i2] / 3.0);
         this.f[i17 + 2] = Math.abs(d8) / 30.0;
         this.f[i17 + 3] = d9 / 30.0;
         this.f[i17 + 4] = d10 / 30.0;
         this.f[i17 + 5] = d11 / 30.0;
         this.f[i17 + 6] = d15 / 4.0;
         this.f[i17 + 7] = i6 / 3.0;
         this.f[i17 + 8] = i6 == 0 ? 1.0 : 0.0;
         this.f[i17 + 9] = i6 == 1 ? 1.0 : 0.0;
         this.f[i17 + 10] = i6 >= 2 ? 1.0 : 0.0;
         this.f[i17 + 11] = MineBlockCodes.target(b) ? 1.0 : 0.0;
         this.f[i17 + 12] = MineBlockCodes.ore(b) ? 1.0 : 0.0;
         this.f[i17 + 13] = i7 / 3.0;
         this.f[i17 + 14] = i8 / 3.0;
         this.f[i17 + 15] = i9 / 26.0;
         this.f[i17 + 16] = i20 / 8.0;
         this.f[i17 + 17] = i21 / 3.0;
         this.f[i17 + 18] = i23 / 6.0;
         if (arg2.hasPrev) {
            int i18 = Math.max(Math.abs(i3 - arg2.px), Math.max(Math.abs(i4 - arg2.py), Math.abs(i5 - arg2.pz)));
            double d16 = Math.sqrt(
               (double)(i3 - arg2.px) * (i3 - arg2.px) + (double)(i4 - arg2.py) * (i4 - arg2.py) + (double)(i5 - arg2.pz) * (i5 - arg2.pz)
            );
            this.f[i17 + 19] = i18 == 1 ? 1.0 : 0.0;
            this.f[i17 + 20] = Math.min(d16, 8.0) / 4.0;
            this.f[i17 + 21] = 1.0;
         } else {
            this.f[i17 + 19] = 0.0;
            this.f[i17 + 20] = 0.0;
            this.f[i17 + 21] = 0.0;
         }

         this.f[i17 + 22] = d18;
         this.f[i17 + 23] = flag2 ? 1.0 : 0.0;
         this.f[i17 + 24] = flag3 ? 1.0 : 0.0;
         this.f[i17 + 25] = this.face[i2] == 2 ? 1.0 : 0.0;
         this.f[i17 + 26] = this.face[i2] == 3 ? 1.0 : 0.0;
         this.f[i17 + 27] = MineBlockCodes.slow(b) ? 1.0 : 0.0;
         this.f[i17 + 28] = longOpenHashSet.contains(blockKey(i3, i4, i5)) ? 1.0 : 0.0;
         this.f[i17 + 29] = Math.min(1.0, d2 / 15.0);
         this.f[i17 + 30] = flag ? 1.0 : 0.0;
         this.f[i17 + 31] = arg2.ground ? 1.0 : 0.0;
      }
   }
}
