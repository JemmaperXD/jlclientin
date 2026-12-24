package jldlc.internal;

public final class AttackTickState {
   int tick;
   int phase;
   boolean charged;
   boolean reach;
   boolean aimed;
   boolean ground;
   boolean crit;
   String why;
   double yawErr;
   double pitchErr;

   public AttackTickState() {
   }
}
