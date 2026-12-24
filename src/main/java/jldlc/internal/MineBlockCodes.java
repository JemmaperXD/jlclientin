package jldlc.internal;

public final class MineBlockCodes {
   public static final byte AIR = 0;
   public static final byte STONE = 1;
   public static final byte TARGET = 2;
   public static final byte ORE = 3;
   public static final byte HARD = 4;
   public static final byte FLUID = 5;
   public static final byte PART = 6;
   public static final int TYPE = 7;
   public static final int SLOW = 8;

   private MineBlockCodes() {
   }

   public static int type(byte b) {
      return b & 7;
   }

   public static boolean open(byte b) {
      int i = b & 7;
      return i == 0 || i == 5;
   }

   public static boolean minable(byte b) {
      int i = b & 7;
      return i == 1 || i == 2 || i == 3 || i == 6;
   }

   public static boolean target(byte b) {
      return (b & 7) == 2;
   }

   public static boolean ore(byte b) {
      return (b & 7) == 3;
   }

   public static boolean slow(byte b) {
      return (b & 8) != 0;
   }
}
