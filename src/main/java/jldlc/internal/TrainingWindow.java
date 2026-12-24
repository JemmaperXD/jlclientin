package jldlc.internal;

public final class TrainingWindow {
   public final AimSegment tnd;
   public final int tne;
   public final int tnf;

   public TrainingWindow(AimSegment seg, int k0, int limit) {
      this.tnd = seg;
      this.tne = k0;
      this.tnf = limit;
   }

   public AimSegment seg() {
      return this.tnd;
   }

   public int k0() {
      return this.tne;
   }

   public int limit() {
      return this.tnf;
   }
}
