package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class AimTrajectoryScorer {
   private AimTrajectoryScorer() {
   }

   static void score(AimModel arg, List<AimEpisode> list, Random random) {
      score(arg, list, random, new AimTuning());
   }

   static void score(AimModel arg, List<AimEpisode> list, Random random, AimTuning arg2) {
      AimStyleEmulator tai2 = new AimStyleEmulator(arg, random);
      byte b = 32;
      double[] ds = new double[b];
      double[] ds2 = new double[2];
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();
      ArrayList list4 = new ArrayList();
      ArrayList list5 = new ArrayList();
      ArrayList list6 = new ArrayList();
      double d = 0.0;
      double d2 = 0.0;
      double d3 = 0.0;
      int i = 0;
      int i2 = 0;
      int i3 = 0;

      for (AimEpisode tmn2 : list) {
         double[] ds3 = tmn2.seg().states;
         int i4 = tmn2.from();
         int i5 = tmn2.to();
         int i6 = i5 - i4;
         double[] ds4 = new double[(i6 + 1) * b];
         System.arraycopy(ds3, i4 * b, ds4, 0, ds4.length);
         tai2.reset();

         for (int i7 = 3; i7 >= 0; i7--) {
            tai2.history(ds3[i4 * b + 14 + i7 * 2], ds3[i4 * b + 15 + i7 * 2]);
         }

         tai2.prime(ds3[i4 * b + 14], ds3[i4 * b + 15]);
         AimStateWindow tmz2 = new AimStateWindow(i6);
         tmz2.errorX[0] = ds3[i4 * b + 0];
         tmz2.errorY[0] = ds3[i4 * b + 1];
         double d4 = 0.0;
         double d5 = 0.0;
         int i8 = i6 + 1;
         int i9 = i6 + 1;

         for (int i10 = 0; i10 < i6; i10++) {
            int i11 = i4 + i10;
            tmz2.state(tmn2.seg(), i4, i10, ds);
            tai2.step(ds, arg2, ds2);
            tai2.history(ds2[0], ds2[1]);
            int i12 = (i11 + 1) * b;
            double d6 = tmz2.errorX[i10] + ds3[i12 + 6] - ds2[0];
            double d7 = tmz2.errorY[i10] + ds3[i12 + 7] - ds2[1];
            tmz2.errorX[i10 + 1] = d6;
            tmz2.errorY[i10 + 1] = d7;
            int i13 = (i10 + 1) * b;
            ds4[i13 + 0] = d6;
            ds4[i13 + 1] = d7;
            ds4[i13 + 14] = ds2[0];
            ds4[i13 + 15] = ds2[1];
            double d8 = Math.hypot(ds2[0], ds2[1]);
            double d9 = Math.hypot(ds3[i12 + 14], ds3[i12 + 15]);
            d4 = Math.max(d4, d8);
            d5 = Math.max(d5, d9);
            list6.add(d8);
            list5.add(d9);
            if (i8 > i6 && onTarget(ds4, i13, d6, d7)) {
               i8 = i10 + 1;
            }

            if (i9 > i6 && onTarget(ds3, i12, ds3[i12 + 0], ds3[i12 + 1])) {
               i9 = i10 + 1;
            }
         }

         if (AimDatasetBuilder.overshootCount(ds4, i6) > 0) {
            i++;
         }

         double[] ds5 = new double[(i6 + 1) * b];
         System.arraycopy(ds3, i4 * b, ds5, 0, ds5.length);
         if (AimDatasetBuilder.overshootCount(ds5, i6) > 0) {
            i2++;
         }

         if (d5 > 0.5) {
            list2.add(Math.max(0.001, d4) / d5);
         }

         list3.add(d5);
         list4.add(d4);
         d += Math.abs(i8 - i9);
         d2 += i9;
         d3 += i8;
         i3++;
      }

      if (i3 != 0) {
         double d10 = list2.isEmpty() ? 1.0 : AimModelTrainer.quantile(list2, 0.5);
         arg.speedMatch = Math.exp(-2.5 * Math.abs(Math.log(d10)));
         arg.timeMatch = Math.exp(-(d / i3) / 4.0);
         arg.shapeMatch = 1.0 - ksDistance(list5, list6);
         arg.similarity = 100.0 * (0.35 * arg.speedMatch + 0.35 * arg.timeMatch + 0.3 * arg.shapeMatch);
         arg.overshootModel = (double)i / i3;
         arg.overshootUser = (double)i2 / i3;
         arg.userPeak = AimModelTrainer.quantile(list3, 0.5);
         arg.modelPeak = AimModelTrainer.quantile(list4, 0.5);
         arg.userEntry = d2 / i3;
         arg.modelEntry = d3 / i3;
      }
   }

   private static boolean onTarget(double[] ds, int i, double d, double e) {
      double d2 = -d;
      double d3 = -e;
      return d2 >= ds[i + 28] && d2 <= ds[i + 29] && d3 >= ds[i + 30] && d3 <= ds[i + 31];
   }

   private static double ksDistance(List<Double> list, List<Double> list2) {
      if (!list.isEmpty() && !list2.isEmpty()) {
         double[] ds = new double[list.size()];
         double[] ds2 = new double[list2.size()];

         for (int i = 0; i < ds.length; i++) {
            ds[i] = (Double)list.get(i);
         }

         for (int i3 = 0; i3 < ds2.length; i3++) {
            ds2[i3] = (Double)list2.get(i3);
         }

         Arrays.sort(ds);
         Arrays.sort(ds2);
         int i4 = 0;
         int i2 = 0;

         double d;
         for (d = 0.0; i4 < ds.length && i2 < ds2.length; d = Math.max(d, Math.abs((double)i4 / ds.length - (double)i2 / ds2.length))) {
            double d2 = Math.min(ds[i4], ds2[i2]);

            while (i4 < ds.length && ds[i4] <= d2) {
               i4++;
            }

            while (i2 < ds2.length && ds2[i2] <= d2) {
               i2++;
            }
         }

         return d;
      } else {
         return 1.0;
      }
   }
}
