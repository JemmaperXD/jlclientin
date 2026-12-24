package jldlc.internal;


public final class BlockGridSnapshot {
   public static final int RX = 7;
   public static final int DOWN = 3;
   public static final int UP = 7;
   public static final int W = 15;
   public static final int H = 11;
   public static final int SIZE = 2475;
   public final int x0;
   public final int y0;
   public final int z0;
   public final byte[] cells;

   public BlockGridSnapshot(int i, int j, int k, byte[] bs) {
      if (bs.length != 2475) {
         throw new IllegalArgumentException("snap size");
      } else {
         this.x0 = i;
         this.y0 = j;
         this.z0 = k;
         this.cells = bs;
      }
   }

   public static BlockGridSnapshot around(int i, int j, int k, byte[] bs) {
      return new BlockGridSnapshot(i - 7, j - 3, k - 7, bs);
   }

   public static int index(int i, int j, int k) {
      return (i * 11 + j) * 15 + k;
   }

   public boolean inside(int i, int j, int k) {
      int i2 = i - this.x0;
      int i3 = j - this.y0;
      int i4 = k - this.z0;
      return i2 >= 0 && i3 >= 0 && i4 >= 0 && i2 < 15 && i3 < 11 && i4 < 15;
   }

   public byte at(int i, int j, int k) {
      int i2 = i - this.x0;
      int i3 = j - this.y0;
      int i4 = k - this.z0;
      return i2 >= 0 && i3 >= 0 && i4 >= 0 && i2 < 15 && i3 < 11 && i4 < 15 ? this.cells[index(i2, i3, i4)] : 4;
   }
}
