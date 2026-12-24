package jldlc.internal;

public final class CooldownTimer {
   private long armedAt = System.currentTimeMillis();
   private long durationMs;

   public void arm(long l) {
      this.armedAt = System.currentTimeMillis();
      this.durationMs = Math.max(0L, l);
   }

   public void restart() {
      this.armedAt = System.currentTimeMillis();
   }

   public boolean ready() {
      return System.currentTimeMillis() - this.armedAt >= this.durationMs;
   }

   public boolean elapsed(long l) {
      return System.currentTimeMillis() - this.armedAt >= l;
   }
}
