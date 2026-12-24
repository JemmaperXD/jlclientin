package jldlc.internal;

public final class WalkLane {
   public float[] x;
   public float[] y;
   public float[] z;
   public byte[] flag;
   public byte goal;

   public WalkTrack track() {
      return new WalkTrack(this.x, this.y, this.z, this.flag);
   }
}
