package jldlc.internal;

public final class AimEpisode {
   public final AimSegment tmo;
   public final int tmp;
   public final int tmq;

   AimEpisode(AimSegment seg, int from, int to) {
      this.tmo = seg;
      this.tmp = from;
      this.tmq = to;
   }

   public AimSegment seg() {
      return this.tmo;
   }

   public int from() {
      return this.tmp;
   }

   public int to() {
      return this.tmq;
   }
}
