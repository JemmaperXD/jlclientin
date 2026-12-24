package jldlc.internal;

public final class NearbyBlockCounter {
   public static final double RADIUS = 6.0;
   public static final double REACH = 4.8;
   public static final int WORKING = 8;
   public static final int DIA_WEIGHT = 6;

   private NearbyBlockCounter() {
   }

   public static void diff(BlockGridSnapshot arg, BlockGridSnapshot arg2, double d, double e, double f, int[] is) {
      is[0] = 0;
      is[1] = 0;
      if (arg != null && arg2 != null) {
         int i = (int)Math.ceil(6.0);
         int i2 = (int)Math.floor(d);
         int i3 = (int)Math.floor(e);
         int i4 = (int)Math.floor(f);
         double d2 = 36.0;

         for (int i5 = i2 - i; i5 <= i2 + i; i5++) {
            for (int i6 = i3 - i; i6 <= i3 + i; i6++) {
               for (int i7 = i4 - i; i7 <= i4 + i; i7++) {
                  double d3 = i5 + 0.5 - d;
                  double d4 = i6 + 0.5 - e;
                  double d5 = i7 + 0.5 - f;
                  if (!(d3 * d3 + d4 * d4 + d5 * d5 > d2) && arg.inside(i5, i6, i7) && arg2.inside(i5, i6, i7)) {
                     byte b = arg.at(i5, i6, i7);
                     if (MineBlockCodes.minable(b) && MineBlockCodes.open(arg2.at(i5, i6, i7))) {
                        is[0]++;
                        if (MineBlockCodes.target(b)) {
                           is[1]++;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void reach(BlockGridSnapshot arg, double d, double e, double f, int[] is) {
      is[0] = 0;
      is[1] = 0;
      int i = (int)Math.ceil(4.8);
      int i2 = (int)Math.floor(d);
      int i3 = (int)Math.floor(e);
      int i4 = (int)Math.floor(f);
      double d2 = 23.04;

      for (int i5 = i2 - i; i5 <= i2 + i; i5++) {
         for (int i6 = i3 - i; i6 <= i3 + i; i6++) {
            for (int i7 = i4 - i; i7 <= i4 + i; i7++) {
               double d3 = i5 + 0.5 - d;
               double d4 = i6 + 0.5 - e;
               double d5 = i7 + 0.5 - f;
               if (!(d3 * d3 + d4 * d4 + d5 * d5 > d2)) {
                  byte b = arg.at(i5, i6, i7);
                  if (MineBlockCodes.minable(b)) {
                     is[0]++;
                     if (MineBlockCodes.target(b)) {
                        is[1]++;
                     }
                  }
               }
            }
         }
      }
   }

   public static double value(int i, int j) {
      return i + 5 * j;
   }
}
