package jldlc.internal;

public final class DuelAttackSample {
   int phase;
   int tick;
   boolean clientCrit;
   float charge;
   int fallTick;
   int sinceKnock;
   boolean midAirKnock;
   boolean sprintSent;
   int land = -1;
   Boolean serverCrit;
   boolean seenCrit;
   float damage;
   float serverDamage;
   long nanos;

   public DuelAttackSample() {
   }
}
