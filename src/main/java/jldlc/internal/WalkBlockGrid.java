package jldlc.internal;


public final class WalkBlockGrid {
   public static final int RX = 6;
   public static final int DOWN = 3;
   public static final int UP = 3;
   public static final int W = 13;
   public static final int H = 7;
   public static final int SIZE = 1183;
   public static final int HEIGHT = 15;
   public static final int FULL = 8;
   public static final int TALL = 9;
   public static final int FLUID = 16;
   public static final int HAZARD = 32;
   public static final int CLIMB = 64;
   public static final int THIN = 128;
   public final int x0;
   public final int y0;
   public final int z0;
   public final byte[] cells;

   public WalkBlockGrid(int i, int j, int k, byte[] bs) {
      if (bs.length != 1183) {
         throw new IllegalArgumentException("walk snap size");
      } else {
         this.x0 = i;
         this.y0 = j;
         this.z0 = k;
         this.cells = bs;
      }
   }

   public static int index(int i, int j, int k) {
      return (i * 7 + j) * 13 + k;
   }

   public boolean inside(int i, int j, int k) {
      int i2 = i - this.x0;
      int i3 = j - this.y0;
      int i4 = k - this.z0;
      return i2 >= 0 && i3 >= 0 && i4 >= 0 && i2 < 13 && i3 < 7 && i4 < 13;
   }

   public int at(int i, int j, int k) {
      int i2 = i - this.x0;
      int i3 = j - this.y0;
      int i4 = k - this.z0;
      return i2 >= 0 && i3 >= 0 && i4 >= 0 && i2 < 13 && i3 < 7 && i4 < 13 ? this.cells[index(i2, i3, i4)] & 0xFF : 8;
   }

   public static int height(int i) {
      return i & 15;
   }

   public static boolean solid(int i) {
      return (i & 15) != 0;
   }

   public static float top(int i) {
      int i2 = i & 15;
      return i2 >= 9 ? 1.5F : i2 / 8.0F;
   }
}
