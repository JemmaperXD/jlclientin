package jldlc.internal;

public final class MineTargetEntry {
   public final int id;
   public MineTier tier;
   public long refreshAt;
   public long seenAt;
   public MineTier lastTier;
   public long lastRefreshAt;
   public long minedAt = Long.MIN_VALUE;

   MineTargetEntry(int i) {
      this.id = i;
   }
}
