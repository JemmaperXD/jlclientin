package jldlc.internal;

import java.util.Arrays;

public final class WalkFeatureEncoder {
   public static final double[] AHEAD = new double[]{0.5, 1.0, 1.6, 2.4, 3.3, 4.4, 5.8, 7.5};
   public static final int POINTS = AHEAD.length * 3;
   public static final int I_SIN = POINTS;
   public static final int I_COS = POINTS + 1;
   public static final int I_LAT = POINTS + 2;
   public static final int I_REM = POINTS + 3;
   public static final int I_END = POINTS + 4;
   public static final int I_JUMP = POINTS + 5;
   public static final int I_DROP = POINTS + 8;
   public static final int ROUTE = POINTS + 11;
   public static final int SECTORS = 8;
   public static final int PER = 7;
   public static final int I_TERRAIN = ROUTE;
   public static final int I_OWN = I_TERRAIN + 56;
   public static final int TERRAIN = 59;
   public static final int I_KIN = ROUTE + 59;
   public static final int I_VF = I_KIN;
   public static final int I_VL = I_KIN + 1;
   public static final int I_VY = I_KIN + 2;
   public static final int I_HS = I_KIN + 3;
   public static final int I_GROUND = I_KIN + 4;
   public static final int I_WATER = I_KIN + 5;
   public static final int I_CLIMB = I_KIN + 6;
   public static final int I_COLLIDE = I_KIN + 7;
   public static final int I_SPRINT = I_KIN + 8;
   public static final int I_SPEED = I_KIN + 9;
   public static final int I_PITCH = I_KIN + 10;
   public static final int I_DYAW1 = I_KIN + 11;
   public static final int I_DYAW2 = I_KIN + 12;
   public static final int I_DPITCH1 = I_KIN + 13;
   public static final int I_DPITCH2 = I_KIN + 14;
   public static final int I_SINCE = I_KIN + 15;
   public static final int KIN = 16;
   public static final int N = ROUTE + 59 + 16;
   public static final double FAR_LATERAL = 3.0;

   private WalkFeatureEncoder() {
   }

   public static void features(WalkFeatureState arg, WalkTrack arg2, int i, WalkBlockGrid arg3, double[] ds, int j) {
      Arrays.fill(ds, j, j + N, 0.0);
      double d = Math.toRadians(arg.yaw);
      double d2 = -Math.sin(d);
      double d3 = Math.cos(d);
      double d4 = Math.cos(d);
      double d5 = Math.sin(d);
      double[] ds2 = new double[3];
      double[] ds3 = new double[1];
      if (arg2 != null && arg2.n > 0) {
         double d6 = arg2.project(arg.x, arg.z, i);

         for (int i3 = 0; i3 < AHEAD.length; i3++) {
            arg2.at(d6 + AHEAD[i3], ds2);
            double d7 = ds2[0] - arg.x;
            double d9 = ds2[2] - arg.z;
            int i4 = j + i3 * 3;
            ds[i4] = clamp((d7 * d2 + d9 * d3) / 4.0, 3.0);
            ds[i4 + 1] = clamp((d7 * d4 + d9 * d5) / 4.0, 3.0);
            ds[i4 + 2] = clamp((ds2[1] - arg.y) / 2.0, 3.0);
         }

         double d12 = Math.toRadians(WalkTrack.wrap(arg2.heading(d6) - arg.yaw));
         ds[j + I_SIN] = Math.sin(d12);
         ds[j + I_COS] = Math.cos(d12);
         ds[j + I_LAT] = clamp(arg2.lateral(arg.x, arg.z, d6) / 1.5, 4.0);
         double d8 = arg2.length() - d6;
         ds[j + I_REM] = Math.min(12.0, Math.max(0.0, d8)) / 12.0;
         ds[j + I_END] = d8 < 8.0 ? 1.0 : 0.0;
         double d10 = arg2.next(d6, 6.0, (byte)1, arg.y, ds3);
         if (d10 >= 0.0) {
            ds[j + I_JUMP] = 1.0;
            ds[j + I_JUMP + 1] = d10 / 6.0;
            ds[j + I_JUMP + 2] = Math.min(2.0, ds3[0] / 1.25);
         }

         double d11 = arg2.next(d6, 6.0, (byte)2, arg.y, ds3);
         if (d11 >= 0.0) {
            ds[j + I_DROP] = 1.0;
            ds[j + I_DROP + 1] = d11 / 6.0;
            ds[j + I_DROP + 2] = Math.min(3.0, ds3[0] / 4.0);
         }
      }

      int i9 = (int)Math.floor(arg.y + 0.001);
      if (arg3 != null) {
         for (int i2 = 0; i2 < 8; i2++) {
            double d13 = Math.toRadians(45.0 * i2);
            double d14 = Math.cos(d13) * d2 + Math.sin(d13) * d4;
            double d15 = Math.cos(d13) * d3 + Math.sin(d13) * d5;
            int i12 = (int)Math.floor(arg.x + d14 * 0.8);
            int i5 = (int)Math.floor(arg.z + d15 * 0.8);
            int i6 = j + I_TERRAIN + i2 * 7;
            boolean flag = false;
            boolean flag2 = false;

            for (int i7 = -2; i7 <= 2; i7++) {
               int i8 = arg3.at(i12, i9 + i7, i5);
               ds[i6 + i7 + 2] = WalkBlockGrid.top(i8);
               if (i7 >= -1 && i7 <= 1 && (i8 & 32) != 0) {
                  flag = true;
               }

               if (i7 >= -1 && i7 <= 0 && (i8 & 16) != 0) {
                  flag2 = true;
               }
            }

            ds[i6 + 5] = flag ? 1.0 : 0.0;
            ds[i6 + 6] = flag2 ? 1.0 : 0.0;
         }

         int i10 = (int)Math.floor(arg.x);
         int i11 = (int)Math.floor(arg.z);
         ds[j + I_OWN] = WalkBlockGrid.top(arg3.at(i10, i9 - 1, i11));
         ds[j + I_OWN + 1] = WalkBlockGrid.top(arg3.at(i10, i9 + 2, i11));
      }

      ds[j + I_OWN + 2] = arg.y - i9;
      ds[j + I_VF] = clamp((arg.vx * d2 + arg.vz * d3) * 4.0, 4.0);
      ds[j + I_VL] = clamp((arg.vx * d4 + arg.vz * d5) * 4.0, 4.0);
      ds[j + I_VY] = clamp(arg.vy * 2.0, 3.0);
      ds[j + I_HS] = Math.min(4.0, Math.hypot(arg.vx, arg.vz) * 4.0);
      ds[j + I_GROUND] = arg.ground ? 1.0 : 0.0;
      ds[j + I_WATER] = arg.water ? 1.0 : 0.0;
      ds[j + I_CLIMB] = arg.climb ? 1.0 : 0.0;
      ds[j + I_COLLIDE] = arg.collide ? 1.0 : 0.0;
      ds[j + I_SPRINT] = arg.sprinting ? 1.0 : 0.0;
      ds[j + I_SPEED] = clamp(arg.speed / 0.1 - 1.0, 3.0);
      ds[j + I_PITCH] = arg.pitch / 90.0;
      ds[j + I_DYAW1] = clamp(arg.dyaw1 / 10.0, 4.0);
      ds[j + I_DYAW2] = clamp(arg.dyaw2 / 10.0, 4.0);
      ds[j + I_DPITCH1] = clamp(arg.dpitch1 / 5.0, 4.0);
      ds[j + I_DPITCH2] = clamp(arg.dpitch2 / 5.0, 4.0);
      ds[j + I_SINCE] = Math.min(20, Math.max(0, arg.sinceJump)) / 20.0;
   }

   public static void mirror(double[] ds, int i, double[] es, int j) {
      System.arraycopy(ds, i, es, j, N);

      for (int i2 = 0; i2 < AHEAD.length; i2++) {
         es[j + i2 * 3 + 1] = -ds[i + i2 * 3 + 1];
      }

      es[j + I_SIN] = -ds[i + I_SIN];
      es[j + I_LAT] = -ds[i + I_LAT];

      for (int i4 = 0; i4 < 8; i4++) {
         int i3 = (8 - i4) % 8;
         System.arraycopy(ds, i + I_TERRAIN + i4 * 7, es, j + I_TERRAIN + i3 * 7, 7);
      }

      es[j + I_VL] = -ds[i + I_VL];
      es[j + I_DYAW1] = -ds[i + I_DYAW1];
      es[j + I_DYAW2] = -ds[i + I_DYAW2];
   }

   private static double clamp(double d, double e) {
      return d > e ? e : (d < -e ? -e : d);
   }
}
