package jldlc.internal;

public final class ServerHitRecord {
   private final int tick;
   public final boolean crit;

   public ServerHitRecord(int tick, boolean crit) {
      this.tick = tick;
      this.crit = crit;
   }

   public int tick() {
      return this.tick;
   }

   public boolean crit() {
      return this.crit;
   }
}
