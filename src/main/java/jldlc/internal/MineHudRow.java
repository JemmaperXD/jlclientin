package jldlc.internal;

public final class MineHudRow {
   private final int id;
   private final MineTier tier;
   private final long refreshAt;
   private final boolean focus;

   public MineHudRow(int id, MineTier tier, long refreshAt, boolean focus) {
      this.id = id;
      this.tier = tier;
      this.refreshAt = refreshAt;
      this.focus = focus;
   }

   public int id() {
      return this.id;
   }

   public MineTier tier() {
      return this.tier;
   }

   public long refreshAt() {
      return this.refreshAt;
   }

   public boolean focus() {
      return this.focus;
   }
}
