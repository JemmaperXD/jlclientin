package jldlc.internal;

public final class ServerDamageEvent {
   public final long fop;
   public final float foq;

   public ServerDamageEvent(long nanos, float amount) {
      this.fop = nanos;
      this.foq = amount;
   }

   public long nanos() {
      return this.fop;
   }

   public float amount() {
      return this.foq;
   }
}
