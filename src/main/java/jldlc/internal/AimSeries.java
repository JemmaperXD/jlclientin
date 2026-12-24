package jldlc.internal;

import java.util.ArrayList;
import java.util.List;

public final class AimSeries {
   final List<double[]> dx = new ArrayList<>();
   final List<double[]> dy = new ArrayList<>();
   final List<double[]> ex = new ArrayList<>();
   final List<double[]> ey = new ArrayList<>();
   List<AimEpisode> episodes = List.of();

   public int ticks() {
      int i = 0;

      for (double[] ds : this.dx) {
         i += ds.length;
      }

      return i;
   }
}
