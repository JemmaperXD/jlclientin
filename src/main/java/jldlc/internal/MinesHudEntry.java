package jldlc.internal;

public final class MinesHudEntry {
   public final String key;
   public final String status;
   public final int mineId;
   public final MineTier tier;
   public final long refreshAt;
   public final boolean focus;

   MinesHudEntry(String key, String status, int id, MineTier tier, long refreshAt, boolean focus) {
      this.key = key;
      this.status = status;
      this.mineId = id;
      this.tier = tier;
      this.refreshAt = refreshAt;
      this.focus = focus;
   }

   public String key() {
      return this.key;
   }

   public String status() {
      return this.status;
   }

   public int id() {
      return this.mineId;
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
