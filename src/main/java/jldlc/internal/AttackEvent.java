package jldlc.internal;

public final class AttackEvent {
   public final long nanos;
   public final boolean crit;
   public final float charge;
   public final double fall;
   public final boolean ground;
   public final boolean sprint;

   public AttackEvent(long nanos, boolean crit, float charge, double fall, boolean ground, boolean sprint) {
      this.nanos = nanos;
      this.crit = crit;
      this.charge = charge;
      this.fall = fall;
      this.ground = ground;
      this.sprint = sprint;
   }

   public long nanos() {
      return this.nanos;
   }

   public boolean crit() {
      return this.crit;
   }

   public float charge() {
      return this.charge;
   }

   public double fall() {
      return this.fall;
   }

   public boolean ground() {
      return this.ground;
   }

   public boolean sprint() {
      return this.sprint;
   }
}
