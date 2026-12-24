package jldlc.internal;

public final class ScheduledTask {
   private final long atMillis;
   private final Runnable action;

   public ScheduledTask(long at, Runnable action) {
      this.atMillis = at;
      this.action = action;
   }

   public long at() {
      return this.atMillis;
   }

   public Runnable action() {
      return this.action;
   }
}
