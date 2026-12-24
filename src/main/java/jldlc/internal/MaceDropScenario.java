package jldlc.internal;

public final class MaceDropScenario {
   private final String phase;
   private final double height;
   private final double offset;
   private final int sweep;

   public MaceDropScenario(String phase, double height, double offset, int sweep) {
      this.phase = phase;
      this.height = height;
      this.offset = offset;
      this.sweep = sweep;
   }

   public String phase() {
      return this.phase;
   }

   public double height() {
      return this.height;
   }

   public double offset() {
      return this.offset;
   }

   public int sweep() {
      return this.sweep;
   }
}
