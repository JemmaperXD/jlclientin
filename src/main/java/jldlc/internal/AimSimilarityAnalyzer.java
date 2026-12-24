package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class AimSimilarityAnalyzer {
   public static final int SPEED = 0;
   public static final int ACCEL = 1;
   public static final int JERK = 2;
   public static final int ERROR = 3;
   public static final int SMOOTH = 4;
   public static final int OVERSHOOT = 5;
   public static final int PARTS = 6;
   public static final double STEP_CAP = 30.0;
   public static final int SIM_X = 0;
   public static final int SIM_Y = 1;
   public static final int CEIL_X = 2;
   public static final int CEIL_Y = 3;
   public static final int PARTS_X = 4;
   public static final int PARTS_Y = 10;
   public static final int OVER_USER_X = 16;
   public static final int OVER_MODEL_X = 17;
   public static final int OVER_USER_Y = 18;
   public static final int OVER_MODEL_Y = 19;
   public static final int REACTION = 20;
   public static final int PACKED = 21;

   static float[] pack(AimSimilarityMetrics arg, AimSimilarityMetrics arg2, double d) {
      float[] fs = new float[21];
      fs[16] = (float)arg.overshootUser[0];
      fs[17] = (float)arg.overshootModel[0];
      fs[18] = (float)arg.overshootUser[1];
      fs[19] = (float)arg.overshootModel[1];
      fs[20] = (float)d;
      fs[0] = (float)arg.simX;
      fs[1] = (float)arg.simY;
      fs[2] = arg2 == null ? Float.NaN : (float)arg2.simX;
      fs[3] = arg2 == null ? Float.NaN : (float)arg2.simY;

      for (int i = 0; i < 6; i++) {
         fs[4 + i] = (float)(arg.x[i] * 100.0);
         fs[10 + i] = (float)(arg.y[i] * 100.0);
      }

      return fs;
   }

   private AimSimilarityAnalyzer() {
   }

   static AimSeries user(List<AimEpisode> list) {
      AimSeries syn2 = new AimSeries();
      syn2.episodes = list;
      byte b = 32;

      for (AimEpisode tmn2 : list) {
         double[] ds = tmn2.seg().states;
         int i = tmn2.to() - tmn2.from();
         double[] ds2 = new double[i];
         double[] ds3 = new double[i];
         double[] ds4 = new double[i];
         double[] ds5 = new double[i];

         for (int i2 = 0; i2 < i; i2++) {
            int i3 = (tmn2.from() + i2 + 1) * b;
            ds2[i2] = ds[i3 + 14];
            ds3[i2] = ds[i3 + 15];
            ds4[i2] = ds[i3 + 0];
            ds5[i2] = ds[i3 + 1];
         }

         syn2.dx.add(ds2);
         syn2.dy.add(ds3);
         syn2.ex.add(ds4);
         syn2.ey.add(ds5);
      }

      return syn2;
   }

   static AimSeries model(AimModel arg, List<AimEpisode> list, Random random, AimTuning arg2) {
      AimSeries syn2 = new AimSeries();
      syn2.episodes = list;
      double d = arg.turnCap > 0.0F ? arg.turnCap : 30.0;
      AimStyleEmulator tai2 = new AimStyleEmulator(arg, random);
      byte b = 32;
      double[] ds = new double[b];
      double[] ds2 = new double[2];

      for (AimEpisode tmn2 : list) {
         double[] ds3 = tmn2.seg().states;
         int i = tmn2.from();
         int i2 = tmn2.to() - i;
         double d2 = tmn2.seg().unit > 0.0 ? tmn2.seg().unit : (arg.unit > 0.0F ? arg.unit : 0.0);
         tai2.reset();

         for (int i3 = 3; i3 >= 0; i3--) {
            tai2.history(ds3[i * b + 14 + i3 * 2], ds3[i * b + 15 + i3 * 2]);
         }

         tai2.prime(ds3[i * b + 14], ds3[i * b + 15]);
         AimStateWindow tmz2 = new AimStateWindow(i2);
         tmz2.errorX[0] = ds3[i * b + 0];
         tmz2.errorY[0] = ds3[i * b + 1];
         double d3 = 0.0;
         double d4 = 0.0;
         double[] ds4 = new double[i2];
         double[] ds5 = new double[i2];
         double[] ds6 = new double[i2];
         double[] ds7 = new double[i2];

         for (int i4 = 0; i4 < i2; i4++) {
            int i5 = i + i4;
            tmz2.state(tmn2.seg(), i, i4, ds);
            tai2.step(ds, arg2, ds2);
            double d5 = ds2[0];
            double d6 = ds2[1];
            double d7 = Math.hypot(d5, d6);
            if (d7 > d) {
               d5 *= d / d7;
               d6 *= d / d7;
            }

            if (d2 > 0.0) {
               d3 += d5 / d2;
               d4 += d6 / d2;
               long l = (long)d3;
               long l2 = (long)d4;
               d3 -= l;
               d4 -= l2;
               d5 = l * d2;
               d6 = l2 * d2;
            }

            tai2.history(d5, d6);
            int i6 = (i5 + 1) * b;
            tmz2.errorX[i4 + 1] = tmz2.errorX[i4] + ds3[i6 + 6] - d5;
            tmz2.errorY[i4 + 1] = tmz2.errorY[i4] + ds3[i6 + 7] - d6;
            ds4[i4] = d5;
            ds5[i4] = d6;
            ds6[i4] = tmz2.errorX[i4 + 1];
            ds7[i4] = tmz2.errorY[i4 + 1];
         }

         syn2.dx.add(ds4);
         syn2.dy.add(ds5);
         syn2.ex.add(ds6);
         syn2.ey.add(ds7);
      }

      return syn2;
   }

   static AimSimilarityMetrics compare(AimSeries arg, AimSeries arg2) {
      AimSimilarityMetrics syk2 = new AimSimilarityMetrics();
      axisSimilarity(arg.dx, arg.ex, arg2.dx, arg2.ex, syk2.x);
      axisSimilarity(arg.dy, arg.ey, arg2.dy, arg2.ey, syk2.y);

      for (int i = 0; i < 2; i++) {
         OvershootStats syh2 = overshoots(arg, arg.episodes, i == 1);
         OvershootStats syh3 = overshoots(arg2, arg2.episodes, i == 1);
         (i == 0 ? syk2.x : syk2.y)[5] = overshootMatch(syh2, syh3);
         syk2.overshootUser[i] = syh2.rate();
         syk2.overshootModel[i] = syh3.rate();
      }

      syk2.simX = average(syk2.x) * 100.0;
      syk2.simY = average(syk2.y) * 100.0;
      return syk2;
   }

   private static void axisSimilarity(List<double[]> list, List<double[]> list2, List<double[]> list3, List<double[]> list4, double[] ds) {
      ds[0] = 1.0 - ks(diff(list, 0), diff(list3, 0));
      ds[1] = 1.0 - ks(diff(list, 1), diff(list3, 1));
      ds[2] = 1.0 - ks(diff(list, 2), diff(list3, 2));
      ds[3] = 1.0 - ks(diff(list2, 0), diff(list4, 0));
      ds[4] = 1.0 - Math.min(1.0, Math.abs(autocorr(list) - autocorr(list3)));
   }

   private static double average(double[] ds) {
      double d = 0.0;

      for (double d2 : ds) {
         d += d2;
      }

      return d / ds.length;
   }

   static OvershootStats overshoots(AimSeries arg, List<AimEpisode> list, boolean bl) {
      OvershootStats syh2 = new OvershootStats();
      byte b = 32;
      int i = bl ? 30 : 28;
      int i2 = bl ? 31 : 29;
      int i3 = bl ? 23 : 22;
      int i4 = bl ? 7 : 6;
      double d = bl ? 0.15 : 0.25;

      for (int i5 = 0; i5 < list.size(); i5++) {
         AimEpisode tmn2 = (AimEpisode)list.get(i5);
         double[] ds = tmn2.seg().states;
         double[] ds2 = bl ? arg.dy.get(i5) : arg.dx.get(i5);
         double[] ds3 = bl ? arg.ey.get(i5) : arg.ex.get(i5);
         int i6 = 0;
         double d2 = 0.0;
         double d3 = 0.0;
         int i7 = 0;
         double d4 = 0.0;

         for (int i8 = 0; i8 < ds2.length; i8++) {
            int i9 = (tmn2.from() + i8 + 1) * b;
            double d5 = -ds3[i8];
            double d6 = d * ds[i9 + i3];
            double d7 = d5 - ds[i9 + i2];
            double d8 = ds[i9 + i] - d5;
            int i10 = d7 > d6 ? 1 : (d8 > d6 ? -1 : 0);
            d2 += ds2[i8];
            d3 += ds[i9 + i4];
            if (i7 != 0) {
               if (i10 == i7) {
                  d4 = Math.max(d4, i7 > 0 ? d7 : d8);
               } else {
                  syh2.depth.add(d4);
                  i7 = 0;
               }
            }

            if (i10 != 0) {
               if (i6 != 0 && i10 != i6 && d2 * i10 > 0.0 && d2 * i10 > -d3 * i10) {
                  syh2.events++;
                  i7 = i10;
                  d4 = i10 > 0 ? d7 : d8;
               }

               i6 = i10;
               d2 = 0.0;
               d3 = 0.0;
            }

            syh2.ticks++;
         }

         if (i7 != 0) {
            syh2.depth.add(d4);
         }
      }

      return syh2;
   }

   static double overshootMatch(OvershootStats arg, OvershootStats arg2) {
      double d = arg.rate();
      double d2 = arg2.rate();
      if (d + d2 < 1.0E-9) {
         return 1.0;
      } else {
         double d3 = 1.0 - Math.abs(d - d2) / Math.max(1.0, Math.max(d, d2));
         return arg.depth.size() >= 20 && arg2.depth.size() >= 20 ? 0.5 * d3 + 0.5 * (1.0 - ks(toDoubleArray(arg.depth), toDoubleArray(arg2.depth))) : d3;
      }
   }

   private static double[] toDoubleArray(List<Double> list) {
      double[] ds = new double[list.size()];

      for (int i = 0; i < ds.length; i++) {
         ds[i] = (Double)list.get(i);
      }

      return ds;
   }

   public static double[] overshootRates(List<ReplayTape> list) {
      if (list.isEmpty()) {
         return new double[]{Double.NaN, Double.NaN};
      } else {
         List list2 = AimModelTrainer.windows(AimDatasetBuilder.track(list, false).segments);
         AimSeries syn2 = user(list2);
         return new double[]{overshoots(syn2, list2, false).rate(), overshoots(syn2, list2, true).rate()};
      }
   }

   public static double instantShare(List<ReplayTape> list) {
      List<Integer> list2 = AimDatasetBuilder.track(list, false).reactions;
      return list2.isEmpty() ? Double.NaN : (double)list2.stream().filter(integer -> integer == 0).count() / list2.size();
   }

   public static double medianReaction(List<ReplayTape> list) {
      ArrayList<Integer> list2 = new ArrayList<>(AimDatasetBuilder.track(list, false).reactions);
      list2.removeIf(integer -> integer == 0);
      if (list2.isEmpty()) {
         return Double.NaN;
      } else {
         list2.sort(Integer::compare);
         return ((Integer)list2.get(list2.size() / 2)).intValue();
      }
   }

   public static List<String> report(List<double[]> list, List<double[]> list2, List<ReplayTape> list3) {
      ArrayList list4 = new ArrayList();
      int i = 0;

      for (double[] ds : list) {
         i += ds.length;
      }

      list4.add(
         String.format(
            Locale.ROOT,
            "aura: %d runs, %d ticks | %s | %s",
            list.size(),
            i,
            formatAxisStats("X", list),
            formatAxisStats("Y", list2)
         )
      );
      if (!list3.isEmpty() && i != 0) {
         AimSeries syn2 = user(AimModelTrainer.windows(AimDatasetBuilder.track(list3, false).segments));
         list4.add(
            String.format(
               Locale.ROOT,
               "you:  %d ticks | %s | %s",
               syn2.ticks(),
               formatAxisStats("X", syn2.dx),
               formatAxisStats("Y", syn2.dy)
            )
         );
         String[] texts = new String[]{"delta", "accel", "jerk"};

         for (int i2 = 0; i2 < 2; i2++) {
            List list5 = i2 == 0 ? list : list2;
            List list6 = i2 == 0 ? syn2.dx : syn2.dy;
            StringBuilder stringBuilder = new StringBuilder(i2 == 0 ? "similarity X:" : "similarity Y:");
            double d2 = 0.0;

            for (int i3 = 0; i3 < 3; i3++) {
               double d3 = 100.0 * (1.0 - ks(diff(list5, i3), diff(list6, i3)));
               d2 += d3;
               stringBuilder.append(String.format(Locale.ROOT, " %s %.0f", texts[i3], d3));
            }

            double d4 = 100.0 * (1.0 - Math.min(1.0, Math.abs(autocorr(list5) - autocorr(list6))));
            d2 += d4;
            stringBuilder.append(String.format(Locale.ROOT, " smooth %.0f -> %.1f", d4, d2 / 4.0));
            list4.add(stringBuilder.toString());
         }

         return list4;
      } else {
         return list4;
      }
   }

   public static double[] onTarget(List<ReplayTape> list) {
      if (list.isEmpty()) {
         return new double[]{0.0, 0.0};
      } else {
         byte b = 32;
         int i = 0;
         int i2 = 0;

         for (AimSegment sze2 : AimDatasetBuilder.track(list, false).segments) {
            for (int i3 = 1; i3 <= sze2.m; i3++) {
               int i4 = i3 * b;
               double d = -sze2.states[i4 + 0];
               double d2 = -sze2.states[i4 + 1];
               i++;
               if (d >= sze2.states[i4 + 28] && d <= sze2.states[i4 + 29] && d2 >= sze2.states[i4 + 30] && d2 <= sze2.states[i4 + 31]) {
                  i2++;
               }
            }
         }

         return new double[]{i == 0 ? 0.0 : (double)i2 / i, i};
      }
   }

   private static String formatAxisStats(String string, List<double[]> list) {
      double[] ds = diff(list, 0);
      double[] ds2 = diff(list, 1);
      if (ds.length == 0) {
         return string + " -";
      } else {
         Arrays.sort(ds);
         Arrays.sort(ds2);
         int i = 0;

         for (double d2 : ds) {
            if (d2 < 0.001) {
               i++;
            }
         }

         return String.format(
            Locale.ROOT,
            "%s |d| med %.2f p90 %.2f p99 %.2f, zero %.0f%%, |acc| med %.2f p90 %.2f",
            string,
            ds[ds.length / 2],
            ds[(int)(ds.length * 0.9)],
            ds[(int)(ds.length * 0.99)],
            100.0 * i / ds.length,
            ds2.length == 0 ? 0.0 : ds2[ds2.length / 2],
            ds2.length == 0 ? 0.0 : ds2[(int)(ds2.length * 0.9)]
         );
      }
   }

   static double[] diff(List<double[]> list, int i) {
      int i2 = 0;

      for (double[] ds : list) {
         i2 += Math.max(0, ds.length - i);
      }

      double[] ds3 = new double[i2];
      int i4 = 0;

      for (double[] ds2 : list) {
         for (int i3 = i; i3 < ds2.length; i3++) {
            double d = switch (i) {
               case 0 -> ds2[i3];
               case 1 -> ds2[i3] - ds2[i3 - 1];
               default -> ds2[i3] - 2.0 * ds2[i3 - 1] + ds2[i3 - 2];
            };
            ds3[i4++] = Math.abs(d);
         }
      }

      return ds3;
   }

   static double autocorr(List<double[]> list) {
      double d = 0.0;
      double d2 = 0.0;

      for (double[] ds : list) {
         double d3 = 0.0;

         for (double d4 : ds) {
            d3 += d4;
         }

         d3 /= Math.max(1, ds.length);

         for (int i = 0; i < ds.length; i++) {
            double d5 = ds[i] - d3;
            d2 += d5 * d5;
            if (i > 0) {
               d += d5 * (ds[i - 1] - d3);
            }
         }
      }

      return d2 > 0.0 ? d / d2 : 0.0;
   }

   static double ks(double[] ds, double[] es) {
      if (ds.length != 0 && es.length != 0) {
         ds = (double[])ds.clone();
         es = (double[])es.clone();
         Arrays.sort(ds);
         Arrays.sort(es);
         int i = 0;
         int i2 = 0;

         double d;
         for (d = 0.0; i < ds.length && i2 < es.length; d = Math.max(d, Math.abs((double)i / ds.length - (double)i2 / es.length))) {
            double d2 = Math.min(ds[i], es[i2]);

            while (i < ds.length && ds[i] <= d2 + 0.001) {
               i++;
            }

            while (i2 < es.length && es[i2] <= d2 + 0.001) {
               i2++;
            }
         }

         return d;
      } else {
         return 1.0;
      }
   }
}
