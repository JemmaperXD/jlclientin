package jldlc.internal;

public final class EntitySnapshot {
   public final int rrk;
   public final double rrl;
   public final double rrm;
   public final double rrn;
   public final float rro;
   public final float rrp;
   public final boolean rrq;
   public final boolean rrr;

   public EntitySnapshot(int id, double x, double y, double z, float yaw, float height, boolean player, boolean totem) {
      this.rrk = id;
      this.rrl = x;
      this.rrm = y;
      this.rrn = z;
      this.rro = yaw;
      this.rrp = height;
      this.rrq = player;
      this.rrr = totem;
   }

   public int id() {
      return this.rrk;
   }

   public double x() {
      return this.rrl;
   }

   public double y() {
      return this.rrm;
   }

   public double z() {
      return this.rrn;
   }

   public float yaw() {
      return this.rro;
   }

   public float height() {
      return this.rrp;
   }

   public boolean player() {
      return this.rrq;
   }

   public boolean totem() {
      return this.rrr;
   }
}
