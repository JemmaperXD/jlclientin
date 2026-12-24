package jldlc.internal;

import net.minecraft.world.phys.Vec3;

public class WardenTimerMark {
   public Vec3 pos;
   public long expirationTime;
   public String dimension;
   public boolean notifiedTen;
   public boolean notifiedReady;
   public boolean isReady;
   public long lastSeen;
   public long lastNumericUpdate;
   public long zeroSince;
   public boolean untimed;

   public WardenTimerMark(Vec3 arg, long l, String string, long m) {
      this.pos = arg;
      this.expirationTime = l;
      this.dimension = string;
      this.lastSeen = m;
      this.lastNumericUpdate = 0L;
   }

   public boolean countdownShown(long l) {
      return this.lastNumericUpdate > 0L && l - this.lastNumericUpdate < 150L;
   }

   public long zeroShownMs(long l) {
      return this.zeroSince != 0L && this.countdownShown(l) ? l - this.zeroSince : 0L;
   }
}
