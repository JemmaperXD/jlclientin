package jldlc.internal;

public final class CritSample {
   final long at = System.nanoTime();
   volatile boolean crit;

   public CritSample() {
   }
}
