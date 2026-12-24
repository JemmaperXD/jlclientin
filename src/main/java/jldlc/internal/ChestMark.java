package jldlc.internal;

public final class ChestMark {
   private final int oqr;
   private final long oqs;

   public ChestMark(int state, long at) {
      this.oqr = state;
      this.oqs = at;
   }

   public int state() {
      return this.oqr;
   }

   public long at() {
      return this.oqs;
   }
}
