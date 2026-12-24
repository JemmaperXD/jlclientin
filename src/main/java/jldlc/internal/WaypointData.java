package jldlc.internal;

public final class WaypointData {
   public String name;
   public double x;
   public double y;
   public double z;
   public int color;
   public boolean ownColor;
   public String world;
   public String dimension;
   public boolean visible = true;
   public long created;

   public WaypointData() {
   }

   public WaypointData(String string, double d, double e, double f, int i, String string2, String string3) {
      this.name = string;
      this.x = d;
      this.y = e;
      this.z = f;
      this.color = i;
      this.world = string2;
      this.dimension = string3;
      this.created = System.currentTimeMillis();
   }

   public double cx() {
      return Math.floor(this.x) + 0.5;
   }

   public double cy() {
      return Math.floor(this.y) + 0.5;
   }

   public double cz() {
      return Math.floor(this.z) + 0.5;
   }
}
