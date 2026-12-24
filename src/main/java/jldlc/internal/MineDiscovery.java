package jldlc.internal;

public final class MineDiscovery {
   private final MineBounds area;
   private final int diamonds;
   private final boolean look;

   public MineDiscovery(MineBounds area, int diamonds, boolean look) {
      this.area = area;
      this.diamonds = diamonds;
      this.look = look;
   }

   public MineBounds area() {
      return this.area;
   }

   public int diamonds() {
      return this.diamonds;
   }

   public boolean look() {
      return this.look;
   }
}
