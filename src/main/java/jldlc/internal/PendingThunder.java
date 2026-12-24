package jldlc.internal;

public final class PendingThunder {
   double left;
   final ThunderStrike thunder;

   PendingThunder(double d, ThunderStrike arg) {
      this.left = d;
      this.thunder = arg;
   }
}
