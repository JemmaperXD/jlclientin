package jldlc.internal;

public final class AlSound {
   private final int bufferId;
   private final float basePitch;

   public AlSound(int buffer, float pitch) {
      this.bufferId = buffer;
      this.basePitch = pitch;
   }

   public int buffer() {
      return this.bufferId;
   }

   public float pitch() {
      return this.basePitch;
   }
}
