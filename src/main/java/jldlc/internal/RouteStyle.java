package jldlc.internal;

import java.util.Random;

public final class RouteStyle {
   public double wide = 0.55;
   public double radius = 1.3;
   public double wobble = 0.15;

   public static RouteStyle of(long l) {
      Random random = new Random(l ^ 7640891576956012809L);
      RouteStyle psc2 = new RouteStyle();
      psc2.wide = 0.42 + random.nextDouble() * 0.3;
      psc2.radius = 0.9 + random.nextDouble() * 1.0;
      psc2.wobble = 0.05 + random.nextDouble() * 0.2;
      return psc2;
   }
}
