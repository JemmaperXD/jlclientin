package jldlc.internal;

public final class OrbitPattern {
   public final String gmy;
   public final int gmz;
   public final int gna;
   public final boolean gnb;
   public final double gnc;
   public final boolean gnd;

   public OrbitPattern(String name, int ticks, int orbit, boolean jump, double fight, boolean move) {
      this.gmy = name;
      this.gmz = ticks;
      this.gna = orbit;
      this.gnb = jump;
      this.gnc = fight;
      this.gnd = move;
   }

   public String name() {
      return this.gmy;
   }

   public int ticks() {
      return this.gmz;
   }

   public int orbit() {
      return this.gna;
   }

   public boolean jump() {
      return this.gnb;
   }

   public double fight() {
      return this.gnc;
   }

   public boolean move() {
      return this.gnd;
   }
}
