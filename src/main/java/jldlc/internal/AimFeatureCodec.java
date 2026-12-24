package jldlc.internal;

public final class AimFeatureCodec {
   public static final int EX = 0;
   public static final int EY = 1;
   public static final int E2X = 2;
   public static final int E2Y = 3;
   public static final int E4X = 4;
   public static final int E4Y = 5;
   public static final int W0X = 6;
   public static final int W0Y = 7;
   public static final int W1X = 8;
   public static final int W1Y = 9;
   public static final int W2X = 10;
   public static final int W2Y = 11;
   public static final int W3X = 12;
   public static final int W3Y = 13;
   public static final int H0X = 14;
   public static final int H0Y = 15;
   public static final int H1X = 16;
   public static final int H1Y = 17;
   public static final int H2X = 18;
   public static final int H2Y = 19;
   public static final int H3X = 20;
   public static final int H3Y = 21;
   public static final int BW = 22;
   public static final int BH = 23;
   public static final int U = 24;
   public static final int V = 25;
   public static final int DIST = 26;
   public static final int CD = 27;
   public static final int LA = 28;
   public static final int RA = 29;
   public static final int TA = 30;
   public static final int BA = 31;
   public static final int S = 32;
   public static final int WX = 6;
   public static final int WY = 7;
   public static final int HIST = 4;
   public static final int N = 32;
   public static final int OUT = 4;
   public static final double C_SCALE = 2.0;
   private static final double TANH_SCALE = 1.5;
   private static final int[] MIRROR_NEGATE_IDX = new int[]{0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 24};
   private static final int[][] AXIS_SWAPS = new int[][]{
      {0, 1}, {2, 3}, {4, 5}, {6, 7}, {8, 9}, {10, 11}, {12, 13}, {14, 15}, {16, 17}, {18, 19}, {20, 21}, {22, 23}, {28, 30}, {29, 31}
   };

   private AimFeatureCodec() {
   }

   public static void raw(double[] ds, double[] es) {
      double d = ds[0];
      double d2 = ds[1];
      es[0] = d / 10.0;
      es[1] = slog(d);
      es[2] = d2 / 10.0;
      es[3] = slog(d2);
      es[4] = ds[2] / 10.0;
      es[5] = ds[3] / 10.0;
      es[6] = ds[4] / 10.0;
      es[7] = ds[5] / 10.0;

      for (int i = 0; i < 8; i++) {
         es[8 + i] = ds[6 + i] / 3.0;
      }

      for (int i2 = 0; i2 < 8; i2++) {
         es[16 + i2] = ds[14 + i2] / 5.0;
      }

      es[24] = ds[22] / 4.0;
      es[25] = ds[23] / 8.0;
      es[26] = ds[24];
      es[27] = ds[25] - 0.5;
      es[28] = ds[26] / 4.0 - 1.0;
      es[29] = ds[27] * 2.0 - 1.0;
      es[30] = Math.tanh(outX(ds) / 1.5);
      es[31] = Math.tanh(outY(ds) / 1.5);
   }

   public static void features(double[] ds, double[] es, double[] fs, double[] gs) {
      raw(ds, gs);

      for (int i = 0; i < 32; i++) {
         gs[i] = (gs[i] - es[i]) / fs[i];
      }
   }

   public static double outX(double[] ds) {
      return Math.max(ds[28] + ds[0], -ds[0] - ds[29]);
   }

   public static double outY(double[] ds) {
      return Math.max(ds[30] + ds[1], -ds[1] - ds[31]);
   }

   public static void backward(double[] ds, double[] es, double[] fs, double[] gs) {
      double d = ds[0];
      double d2 = ds[1];
      double d3 = Math.tanh(outX(ds) / 1.5);
      double d4 = Math.tanh(outY(ds) / 1.5);
      double d5 = ds[28] + d >= -d - ds[29] ? 1.0 : -1.0;
      double d6 = ds[30] + d2 >= -d2 - ds[31] ? 1.0 : -1.0;
      gs[0] = fs[0] / es[0] / 10.0 + fs[1] / es[1] * tbl(d) + fs[30] / es[30] * (1.0 - d3 * d3) / 1.5 * d5;
      gs[1] = fs[2] / es[2] / 10.0 + fs[3] / es[3] * tbl(d2) + fs[31] / es[31] * (1.0 - d4 * d4) / 1.5 * d6;
      gs[2] = fs[4] / es[4] / 10.0;
      gs[3] = fs[5] / es[5] / 10.0;
      gs[4] = fs[6] / es[6] / 10.0;
      gs[5] = fs[7] / es[7] / 10.0;

      for (int i = 0; i < 8; i++) {
         gs[14 + i] = fs[16 + i] / es[16 + i] / 5.0;
      }
   }

   public static void swapAxes(double[] ds) {
      for (int[] is : AXIS_SWAPS) {
         double d = ds[is[0]];
         ds[is[0]] = ds[is[1]];
         ds[is[1]] = d;
      }
   }

   public static void mirror(double[] ds, double[] es) {
      System.arraycopy(ds, 0, es, 0, 32);

      for (int i : MIRROR_NEGATE_IDX) {
         es[i] = -ds[i];
      }

      es[28] = -ds[29];
      es[29] = -ds[28];
   }

   public static double slog(double d) {
      return Math.signum(d) * Math.log1p(Math.abs(d) / 0.5) / 3.0;
   }

   private static double tbl(double d) {
      return 1.0 / (3.0 * (0.5 + Math.abs(d)));
   }
}
