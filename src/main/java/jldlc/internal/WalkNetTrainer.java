package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

public final class WalkNetTrainer {
   private static final int BATCH_SIZE = 128;
   private static final double tru = 0.002;
   private static final double BASE_LR = 2.0E-4;
   private static final double WEIGHT_DECAY = 1.0E-4;
   private static final double GRAD_CLIP = 5.0;

   private WalkNetTrainer() {
   }

   public static WalkTrainResult train(LegsTrainingBuffer arg, int i, long l, TrainingProgress arg2) {
      Random random = new Random(l);
      int i2 = arg.n;
      boolean[] flags = new boolean[i2];
      HashMap<Integer, Boolean> map = new HashMap<>();

      for (int i3 = 0; i3 < i2; i3++) {
         flags[i3] = map.computeIfAbsent(arg.block[i3], integer -> random.nextDouble() < 0.15);
      }

      ArrayList<Integer> list3 = new ArrayList<>();
      ArrayList list = new ArrayList();

      for (int i4 = 0; i4 < i2; i4++) {
         (flags[i4] ? list : list3).add(i4);
      }

      if (list.size() < 50 || list3.size() < 200) {
         list = list3;
      }

      NeuralNet tbx2 = new NeuralNet(71, 48, 48, 11);
      MineWalkPolicyNet trj2 = new MineWalkPolicyNet(tbx2);
      boolean[] flags2 = fitNormalization(arg, list3, trj2);
      tbx2.init(random, new double[11]);

      for (int i5 = 0; i5 < 71; i5++) {
         if (flags2[i5]) {
            for (int i6 = 0; i6 < tbx2.h1; i6++) {
               tbx2.p[i6 * 71 + i5] = 0.0;
            }
         }
      }

      double[] ds12 = new double[tbx2.size()];
      double[] ds13 = new double[tbx2.size()];
      double[] ds = new double[tbx2.size()];
      double[] ds2 = (double[])tbx2.p.clone();
      double d = Double.POSITIVE_INFINITY;
      int i7 = 0;
      int i8 = 0;
      int[] is = list3.stream().mapToInt(Integer::intValue).toArray();
      int i9 = i * Math.max(1, (is.length + 128 - 1) / 128);
      double[] ds3 = new double[71];
      double[] ds4 = new double[71];
      double[] ds5 = new double[71];
      double[] ds6 = new double[tbx2.h1];
      double[] ds7 = new double[tbx2.h2];
      double[] ds8 = new double[11];
      double[] ds9 = new double[11];
      double[] ds10 = new double[tbx2.h1];
      double[] ds11 = new double[tbx2.h2];
      ArrayList list2 = new ArrayList();
      arg2.epochs = i;

      for (int i10 = 0; i10 < i; i10++) {
         if (arg2.cancel) {
            throw new TrainingAbortException("cancel");
         }

         arg2.phase = "legs";
         arg2.epoch = i10;
         shuffle(is, random);

         for (short s = 0; s < is.length; s += 128) {
            Arrays.fill(ds12, 0.0);
            int i11 = Math.min(is.length, s + 128);
            double d2 = 0.0;

            for (int i12 = s; i12 < i11; i12++) {
               int i13 = is[i12];
               boolean flag = random.nextBoolean();
               copyFeatures(arg, i13, ds3);
               int i14 = arg.move[i13];
               if (flag) {
                  MineWalkPolicyNet.mirror(ds3, 0, ds4, 0);
                  System.arraycopy(ds4, 0, ds3, 0, 71);
                  i14 = MineWalkPolicyNet.MIRROR[i14];
               }

               trj2.normalize(ds3, 0, ds5);
               tbx2.forward(ds5, ds6, ds7, ds8);
               double d3 = arg.weight[i13];
               d2 += d3;
               outputGradients(ds8, i14, arg.jump[i13], arg.sprint[i13], d3, ds9);
               tbx2.backward(ds5, ds6, ds7, ds9, ds12, null, ds10, ds11);
            }

            if (!(d2 <= 0.0)) {
               double d5 = 0.0;

               for (int i15 = 0; i15 < ds12.length; i15++) {
                  ds12[i15] /= d2;
                  d5 += ds12[i15] * ds12[i15];
               }

               d5 = Math.sqrt(d5);
               if (d5 > 5.0) {
                  for (int i16 = 0; i16 < ds12.length; i16++) {
                     ds12[i16] *= 5.0 / d5;
                  }
               }

               i8++;
               double d6 = Math.min(1.0, i8 / 100.0);
               double d7 = 0.5 * (1.0 + Math.cos(Math.PI * Math.min(1.0, (double)i8 / i9)));
               adamStep(tbx2.p, ds12, ds13, ds, i8, (2.0E-4 + 0.0018 * d7) * d6);
            }
         }

         double d4 = evaluate(arg, list, trj2, null);
         list2.add((float)d4);
         arg2.curve = toFloatArray(list2);
         if (d4 < d - 1.0E-4) {
            d = d4;
            System.arraycopy(tbx2.p, 0, ds2, 0, ds2.length);
            i7 = 0;
         } else if (i10 >= 6) {
            if (++i7 >= 5) {
               break;
            }
         }
      }

      System.arraycopy(ds2, 0, tbx2.p, 0, ds2.length);
      WalkTrainResult trm2 = new WalkTrainResult();
      trm2.legs = trj2;
      double[] ds14 = new double[4];
      evaluate(arg, list, trj2, ds14);
      trm2.accuracy = ds14[0];
      trm2.baseline = ds14[1];
      trm2.jumpAcc = ds14[2];
      trm2.sprintAcc = ds14[3];
      trm2.samples = i2;
      return trm2;
   }

   private static void copyFeatures(LegsTrainingBuffer arg, int i, double[] ds) {
      for (int i2 = 0; i2 < 71; i2++) {
         ds[i2] = arg.x[i * 71 + i2];
      }
   }

   private static void outputGradients(double[] ds, int i, boolean bl, boolean bl2, double d, double[] es) {
      double d2 = Double.NEGATIVE_INFINITY;

      for (int i2 = 0; i2 < 9; i2++) {
         d2 = Math.max(d2, ds[i2]);
      }

      double d4 = 0.0;

      for (int i3 = 0; i3 < 9; i3++) {
         d4 += Math.exp(ds[i3] - d2);
      }

      for (int i4 = 0; i4 < 9; i4++) {
         es[i4] = d * (Math.exp(ds[i4] - d2) / d4 - (i4 == i ? 1.0 : 0.0));
      }

      double d5 = 1.0 / (1.0 + Math.exp(-ds[9]));
      double d3 = 1.0 / (1.0 + Math.exp(-ds[10]));
      es[9] = 0.5 * d * (d5 - (bl ? 1.0 : 0.0));
      es[10] = 0.5 * d * (d3 - (bl2 ? 1.0 : 0.0));
   }

   private static double evaluate(LegsTrainingBuffer arg, List<Integer> list, MineWalkPolicyNet arg2, double[] ds) {
      NeuralNet tbx2 = arg2.net;
      double[] ds2 = new double[71];
      double[] ds3 = new double[71];
      double[] ds4 = new double[tbx2.h1];
      double[] ds5 = new double[tbx2.h2];
      double[] ds6 = new double[11];
      double d = 0.0;
      double d2 = 0.0;
      int i = 0;
      int i2 = 0;
      int i3 = 0;
      int[] is = new int[9];

      for (int i4 : list) {
         copyFeatures(arg, i4, ds2);
         arg2.normalize(ds2, 0, ds3);
         tbx2.forward(ds3, ds4, ds5, ds6);
         double d3 = Double.NEGATIVE_INFINITY;
         int i5 = 0;

         for (int i6 = 0; i6 < 9; i6++) {
            if (ds6[i6] > d3) {
               d3 = ds6[i6];
               i5 = i6;
            }
         }

         double d5 = 0.0;

         for (int i7 = 0; i7 < 9; i7++) {
            d5 += Math.exp(ds6[i7] - d3);
         }

         int i11 = arg.move[i4];
         double d4 = arg.weight[i4];
         d += d4 * -(ds6[i11] - d3 - Math.log(d5));
         d2 += d4;
         if (i5 == i11) {
            i++;
         }

         is[i11]++;
         if (ds6[9] > 0.0 == arg.jump[i4]) {
            i2++;
         }

         if (ds6[10] > 0.0 == arg.sprint[i4]) {
            i3++;
         }
      }

      if (ds != null) {
         int i8 = Math.max(1, list.size());
         int i9 = 0;

         for (int i10 : is) {
            i9 = Math.max(i9, i10);
         }

         ds[0] = 100.0 * i / i8;
         ds[1] = 100.0 * i9 / i8;
         ds[2] = 100.0 * i2 / i8;
         ds[3] = 100.0 * i3 / i8;
      }

      return d2 <= 0.0 ? Double.NaN : d / d2;
   }

   private static boolean[] fitNormalization(LegsTrainingBuffer arg, List<Integer> list, MineWalkPolicyNet arg2) {
      byte b = 71;
      double[] ds = new double[b];
      double[] ds2 = new double[b];

      for (int i : list) {
         for (int i2 = 0; i2 < b; i2++) {
            double d = arg.x[i * b + i2];
            ds[i2] += d;
            ds2[i2] += d * d;
         }
      }

      int i3 = Math.max(1, list.size());
      boolean[] flags = new boolean[b];

      for (int i4 = 0; i4 < b; i4++) {
         double d3 = ds[i4] / i3;
         double d2 = ds2[i4] / i3 - d3 * d3;
         flags[i4] = d2 < 1.0E-6;
         arg2.mu[i4] = d3;
         arg2.sd[i4] = flags[i4] ? 1.0 : Math.sqrt(Math.max(d2, 1.0E-4));
      }

      return flags;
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
