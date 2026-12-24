package jldlc.internal;

import java.util.ArrayList;
import java.util.List;

public final class OvershootStats {
   int events;
   int ticks;
   final List<Double> depth = new ArrayList<>();

   OvershootStats() {
   }

   double rate() {
      return this.ticks == 0 ? 0.0 : 100.0 * this.events / this.ticks;
   }
}
