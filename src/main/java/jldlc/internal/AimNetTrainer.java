package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class AimNetTrainer {
   private static final int batchSize = 32;
   private static final double maxLearningRate = 0.003;
   private static final double baseLearningRate = 3.0E-4;
   private static final double weightDecay = 1.0E-4;
   private static final double maxGradNorm = 5.0;

   private AimNetTrainer() {
   }

   public static AimTrainResult train(List<ChoiceSample> list, int i, int j, long l, TrainingProgress arg) {
      Random random = new Random(l);
      ArrayList list2 = new ArrayList(list);
      Collections.shuffle(list2, random);
      int i2 = list2.size() >= 60 ? Math.max(12, list2.size() * 15 / 100) : 0;
      ArrayList list3 = new ArrayList(list2.subList(0, i2));
      ArrayList list4 = new ArrayList(list2.subList(i2, list2.size()));
      if (list3.isEmpty()) {
         list3 = list4;
      }

      MineChoiceNet tqa2 = new MineChoiceNet(32, i);
      boolean[] flags = computeFeatureStats(list4, tqa2);
      tqa2.init(random);

      for (int i3 = 0; i3 < flags.length; i3++) {
         if (flags[i3]) {
            tqa2.silence(i3);
         }
      }

      List list7 = normalizeSamples(list4, tqa2);
      List list5 = normalizeSamples(list3, tqa2);
      double[] ds = new double[tqa2.p.length];
      double[] ds2 = new double[tqa2.p.length];
      double[] ds3 = new double[tqa2.p.length];
      MineChoiceNet tqa3 = tqa2.copy();
      double d = Double.POSITIVE_INFINITY;
      int i4 = 0;
      int i5 = 0;
      int i6 = Math.max(1, (list4.size() + 32 - 1) / 32);
      int i7 = j * i6;
      ArrayList list6 = new ArrayList();
      int[] is = new int[list4.size()];
      int i8 = 0;

      while (i8 < is.length) {
         is[i8] = i8++;
      }

      i8 = 0;
      arg.epochs = j;

      for (int i9 = 0; i9 < j; i9++) {
         if (arg.cancel) {
            throw new TrainingAbortException("cancel");
         }

         arg.phase = "brain";
         arg.epoch = i9;
         shuffle(is, random);

         for (byte b = 0; b < is.length; b += 32) {
            Arrays.fill(ds, 0.0);
            int i10 = Math.min(is.length, b + 32);
            double d2 = 0.0;

            for (int i11 = b; i11 < i10; i11++) {
               ChoiceSample tqg2 = (ChoiceSample)list4.get(is[i11]);
               accumulateGradients(tqa2, tqg2, (double[])list7.get(is[i11]), ds);
               d2 += tqg2.weight;
            }

            if (!(d2 <= 0.0)) {
               double d5 = 0.0;

               for (int i12 = 0; i12 < ds.length; i12++) {
                  ds[i12] /= d2;
                  d5 += ds[i12] * ds[i12];
               }

               d5 = Math.sqrt(d5);
               if (d5 > 5.0) {
                  for (int i13 = 0; i13 < ds.length; i13++) {
                     ds[i13] *= 5.0 / d5;
                  }
               }

               i5++;
               double d6 = Math.min(1.0, i5 / 50.0);
               double d3 = 0.5 * (1.0 + Math.cos(Math.PI * Math.min(1.0, (double)i5 / i7)));
               adamStep(tqa2.p, ds, ds2, ds3, i5, (3.0E-4 + 0.0027 * d3) * d6);
            }
         }

         double d4 = evaluate(tqa2, list3, list5, null);
         list6.add((float)d4);
         arg.curve = toFloatArray(list6);
         i8 = i9 + 1;
         if (d4 < d - 1.0E-4) {
            d = d4;
            tqa3 = tqa2.copy();
            i4 = 0;
         } else if (i9 >= 10) {
            if (++i4 >= 8) {
               break;
            }
         }
      }

      AimTrainResult tqj2 = new AimTrainResult();
      tqj2.net = tqa3;
      double[] ds4 = new double[4];
      tqj2.nll = evaluate(tqa3, list3, list5, ds4);
      tqj2.top1 = ds4[0];
      tqj2.top3 = ds4[1];
      tqj2.base1 = ds4[2];
      tqj2.trainEvents = list4.size();
      tqj2.valEvents = i2;
      tqj2.epochs = i8;
      return tqj2;
   }

   private static boolean[] computeFeatureStats(List<ChoiceSample> list, MineChoiceNet arg) {
      byte b = 32;
      double[] ds = new double[b];
      double[] ds2 = new double[b];
      long l = 0L;

      for (ChoiceSample tqg2 : list) {
         for (int i = 0; i < tqg2.n; i++) {
            for (int i2 = 0; i2 < b; i2++) {
               double d = tqg2.f[i * b + i2];
               ds[i2] += d;
               ds2[i2] += d * d;
            }

            l++;
         }
      }

      boolean[] flags = new boolean[b];

      for (int i3 = 0; i3 < b; i3++) {
         double d2 = l == 0L ? 0.0 : ds[i3] / l;
         double d3 = l == 0L ? 0.0 : ds2[i3] / l - d2 * d2;
         arg.mu[i3] = d2;
         flags[i3] = d3 < 1.0E-6;
         arg.sd[i3] = flags[i3] ? 1.0 : Math.sqrt(Math.max(d3, 1.0E-4));
      }

      return flags;
   }

   private static List<double[]> normalizeSamples(List<ChoiceSample> list, MineChoiceNet arg) {
      ArrayList list2 = new ArrayList(list.size());

      for (ChoiceSample tqg2 : list) {
         double[] ds = new double[tqg2.n * 32];

         for (int i = 0; i < tqg2.n; i++) {
            arg.normalize(tqg2.f, i * 32, ds, i * 32);
         }

         list2.add(ds);
      }

      return list2;
   }

   private static void accumulateGradients(MineChoiceNet arg, ChoiceSample arg2, double[] ds, double[] es) {
      int i = arg2.n;
      double[][] ds2 = new double[i][arg.hidden];
      double[] ds3 = new double[i];
      double d = Double.NEGATIVE_INFINITY;

      for (int i2 = 0; i2 < i; i2++) {
         ds3[i2] = arg.forward(ds, i2 * 32, ds2[i2]);
         d = Math.max(d, ds3[i2]);
      }

      double d3 = 0.0;

      for (int i3 = 0; i3 < i; i3++) {
         ds3[i3] = Math.exp(ds3[i3] - d);
         d3 += ds3[i3];
      }

      for (int i4 = 0; i4 < i; i4++) {
         double d2 = arg2.weight * (ds3[i4] / d3 - (i4 == arg2.chosen ? 1.0 : 0.0));
         if (Math.abs(d2) > 1.0E-7) {
            arg.backward(ds, i4 * 32, ds2[i4], d2, es);
         }
      }
   }

   static double evaluate(MineChoiceNet arg, List<ChoiceSample> list, List<double[]> list2, double[] ds) {
      double d = 0.0;
      int i = 0;
      int i2 = 0;
      int i3 = 0;
      double[] ds2 = new double[arg.hidden];

      for (int i4 = 0; i4 < list.size(); i4++) {
         ChoiceSample tqg2 = (ChoiceSample)list.get(i4);
         double[] ds3 = (double[])list2.get(i4);
         double[] ds4 = new double[tqg2.n];
         double d2 = Double.NEGATIVE_INFINITY;

         for (int i5 = 0; i5 < tqg2.n; i5++) {
            ds4[i5] = arg.forward(ds3, i5 * 32, ds2);
            d2 = Math.max(d2, ds4[i5]);
         }

         double d3 = 0.0;

         for (int i6 = 0; i6 < tqg2.n; i6++) {
            d3 += Math.exp(ds4[i6] - d2);
         }

         d += -(ds4[tqg2.chosen] - d2 - Math.log(d3));
         int i9 = 0;

         for (int i7 = 0; i7 < tqg2.n; i7++) {
            if (i7 != tqg2.chosen && ds4[i7] > ds4[tqg2.chosen]) {
               i9++;
            }
         }

         if (i9 == 0) {
            i++;
         }

         if (i9 < 3) {
            i2++;
         }

         if (tqg2.nearest == tqg2.chosen) {
            i3++;
         }
      }

      int i8 = Math.max(1, list.size());
      if (ds != null) {
         ds[0] = 100.0 * i / i8;
         ds[1] = 100.0 * i2 / i8;
         ds[2] = 100.0 * i3 / i8;
      }

      return d / i8;
   }

   private static void adamStep(double[] ds, double[] es, double[] fs, double[] gs, int i, double d) {
      double d2 = 0.9;
      double d3 = 0.999;
      double d4 = 1.0 - Math.pow(d2, i);
      double d5 = 1.0 - Math.pow(d3, i);

      for (int i2 = 0; i2 < ds.length; i2++) {
         fs[i2] = d2 * fs[i2] + (1.0 - d2) * es[i2];
         gs[i2] = d3 * gs[i2] + (1.0 - d3) * es[i2] * es[i2];
         ds[i2] -= d * (fs[i2] / d4 / (Math.sqrt(gs[i2] / d5) + 1.0E-8) + 1.0E-4 * ds[i2]);
      }
   }

   private static void shuffle(int[] is, Random random) {
      for (int i = is.length - 1; i > 0; i--) {
         int i2 = random.nextInt(i + 1);
         int i3 = is[i];
         is[i] = is[i2];
         is[i2] = i3;
      }
   }

   private static float[] toFloatArray(List<Float> list) {
      float[] fs = new float[list.size()];

      for (int i = 0; i < fs.length; i++) {
         fs[i] = (Float)list.get(i);
      }

      return fs;
   }
}
