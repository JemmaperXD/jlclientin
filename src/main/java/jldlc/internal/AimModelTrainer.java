package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class AimModelTrainer {
   static final int MAX_K = 24;
   private static final int tnm = 64;
   private static final int tnn = 24000;
   private static final double tno = 10.0;
   private static final double tnp = 0.8;
   private static final double tnq = 1.5;
   private static final double tnr = 0.003;
   private static final double tns = 1.0E-4;
   private static final double tnt = 1.0E-5;
   private static final double tnu = 2.0;
   private static final int tnv = 30;
   static final int TRACK_EPISODE = 40;
   public static final int[] LAG_OFFSETS = new int[]{2, 4};
   public static final int[] LAG_SLOTS = new int[]{2, 4};
   static volatile List<AimEpisode> lastEpisodes = List.of();
   private static final int tny = 8000;
   private static final int tnz = 600;
   private static final float[] TEX_CAP_CANDIDATES = new float[]{0.35F, 0.7F, 1.0F, 1.5F, 2.2F};
   private static final float[] TEX_SCALE_CANDIDATES = new float[]{0.6F, 0.8F, 1.0F, 1.25F, 1.5F, 1.8F, 2.2F, 2.7F, 3.2F};

   private AimModelTrainer() {
   }

   public static AimModel run(List<ReplayTape> list, AimTrainConfig arg, TrainingProgress arg2) {
      arg2.phase = "data";
      AimDatasetBuilder szk2 = arg.track ? AimDatasetBuilder.track(list, arg.dropOvershoot) : AimDatasetBuilder.build(list, arg.dropOvershoot, arg.minWindow);
      if (arg.track ? szk2.stats.steps >= 1500 : szk2.stats.usedHits >= 25 && szk2.stats.steps >= 250) {
         Random random = new Random(arg.seed);
         ArrayList list2 = new ArrayList<>(szk2.segments);
         List list3 = arg.track ? windows(list2) : hitEpisodes(list2);
         Collections.shuffle(list3, random);
         ArrayList list4 = new ArrayList();
         IdentityHashMap<AimSegment, boolean[]> identityHashMap = new IdentityHashMap<>();
         int i = list3.size() >= 40 ? Math.max(6, list3.size() * 15 / 100) : 0;

         for (int i2 = 0; i2 < i; i2++) {
            AimEpisode tmn2 = (AimEpisode)list3.get(i2);
            list4.add(tmn2);
            boolean[] flags = identityHashMap.computeIfAbsent(tmn2.tmo, argx -> new boolean[argx.m + 1]);

            for (int i3 = tmn2.tmp; i3 < tmn2.tmq; i3++) {
               flags[i3] = true;
            }
         }

         Object obj = list4.isEmpty() ? list3 : list4;
         lastEpisodes = (List<AimEpisode>)obj;
         ArrayList list7 = new ArrayList(list2);
         if (arg.mirror) {
            for (AimSegment sze3 : (Iterable<AimSegment>)(list2)) {
               AimSegment sze2 = sze3.mirror();
               list7.add(sze2);
               boolean[] flags2 = (boolean[])identityHashMap.get(sze3);
               if (flags2 != null) {
                  identityHashMap.put(sze2, flags2);
               }
            }
         }

         AimModel tck2 = new AimModel();
         tck2.mirror = arg.mirror;
         computeFeatureStats(list7, tck2);
         computeSpeedCaps(list2, tck2);
         tck2.lag = lag(list2);
         int i7 = Math.max(1, arg.threads);
         ExecutorService executorService = Executors.newFixedThreadPool(i7, runnable -> {
            Thread thread = new Thread(runnable, "jldlc neuro worker");
            thread.setDaemon(true);
            thread.setPriority(1);
            return thread;
         });
         int i8 = Math.max(1, arg.members);
         arg2.members = i8;
         int i4 = Math.max(4, arg.epochs);
         arg2.epochs = i4;
         ArrayList list5 = new ArrayList();
         ArrayList<Float> list6 = new ArrayList<>();
         int i5 = 0;

         try {
            for (int i6 = 0; i6 < i8; i6++) {
               arg2.member = i6;
               NeuralNet tbx2 = new NeuralNet(32, arg.hidden, arg.hidden, 4);
               tbx2.init(new Random(arg.seed * 31L + i6 * 7919L), new double[]{0.35, 0.35, 0.0, 0.0});
               tck2.nets = new NeuralNet[]{tbx2};
               i5 = Math.max(
                  i5,
                  trainMember(
                     tbx2,
                     tck2,
                     list7,
                     identityHashMap,
                     (List<AimEpisode>)obj,
                     i4,
                     i7,
                     executorService,
                     new Random(arg.seed + i6 * 104729L),
                     arg2,
                     list6,
                     i6 == 0,
                     arg.overshootWeight
                  )
               );
               list5.add(tbx2);
            }
         } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new TrainingAbortException("cancel");
         } catch (ExecutionException executionException) {
            throw new RuntimeException(executionException.getCause());
         } finally {
            executorService.shutdownNow();
         }

         tck2.nets = (NeuralNet[])list5.toArray(new NeuralNet[0]);
         arg2.phase = "finish";
         tck2.epochs = i5;
         tck2.hits = szk2.stats.usedHits;
         tck2.steps = szk2.stats.steps;
         tck2.flicks = szk2.stats.flicks;
         tck2.tracking = szk2.stats.tracking;
         tck2.created = System.currentTimeMillis();
         double d = 0.0;

         for (ReplayTape tmh2 : list) {
            d += tmh2.unit;
         }

         tck2.unit = list.isEmpty() ? 0.0F : (float)(d / list.size());
         sampleAimPoints(szk2, tck2, random);
         calibrate(list2, tck2);
         sampleResiduals(list2, tck2, random);
         ArrayList list8 = new ArrayList(list3.subList(Math.min(i, list3.size()), list3.size()));
         if (arg.track) {
            tck2.kind = 1;
            ownHand(szk2, list2, tck2, random);
            arg2.phase = "tune";
            tuneTexture(tck2, (List<AimEpisode>)(list8.size() > 400 ? list8.subList(0, 400) : list8), arg.seed, arg2);
         } else {
            tune(tck2, (List<AimEpisode>)(list8.size() > 240 ? list8.subList(0, 240) : list8), arg.seed);
         }

         AimTrajectoryScorer.score(tck2, (List<AimEpisode>)obj, new Random(arg.seed ^ 25214903917L));
         if (arg.dropOvershoot) {
            tck2.overshootUser = (double)szk2.stats.overshoots / Math.max(1, szk2.stats.overshoots + szk2.stats.usedHits);
         }

         scoreAxes(tck2, (List<AimEpisode>)obj, list8, arg.seed);
         if (arg.track) {
            tck2.similarity = tck2.axisScore(0) * 0.5 + tck2.axisScore(1) * 0.5;
         }

         return tck2;
      } else {
         throw new TrainingAbortException("few");
      }
   }

   static void scoreAxes(AimModel arg, List<AimEpisode> list, List<AimEpisode> list2, long l) {
      if (!list.isEmpty()) {
         AimSeries syn2 = AimSimilarityAnalyzer.user(list);
         AimSimilarityMetrics syk2 = new AimSimilarityMetrics();
         byte b = 3;

         for (int i2 = 0; i2 < b; i2++) {
            AimSimilarityMetrics syk3 = AimSimilarityAnalyzer.compare(syn2, AimSimilarityAnalyzer.model(arg, list, new Random(l + 31L * i2), auraTuning()));
            syk2.addScaled(syk3, 1.0 / b);
         }

         AimSimilarityMetrics syk4 = list2.isEmpty() ? null : AimSimilarityAnalyzer.compare(syn2, AimSimilarityAnalyzer.user(list2.subList(0, Math.min(list2.size(), list.size()))));
         double d = Double.NaN;
         int[] is = Arrays.stream(arg.reactions).filter(i -> i > 0).sorted().toArray();
         if (is.length > 0) {
            d = is[is.length / 2];
         }

         arg.axes = AimSimilarityAnalyzer.pack(syk2, syk4, d);
      }
   }

   static void ownHand(AimDatasetBuilder arg, List<AimSegment> list, AimModel arg2, Random random) {
      ArrayList list2 = new ArrayList();

      for (float[] fs : arg.chain) {
         if (fs[2] == 0.0F || list2.isEmpty()) {
            list2.add(new ArrayList());
         }

         ((List)list2.get(list2.size() - 1)).add(fs);
      }

      Collections.shuffle(list2, random);
      ArrayList list4 = new ArrayList();

      for (List list3 : (Iterable<List>)(list2)) {
         if (list4.size() + list3.size() > 8000) {
            break;
         }

         list4.addAll(list3);
      }

      arg2.chainU = new float[list4.size()];
      arg2.chainV = new float[list4.size()];
      arg2.chainGap = new int[list4.size()];

      for (int i3 = 0; i3 < list4.size(); i3++) {
         arg2.chainU[i3] = ((float[])list4.get(i3))[0];
         arg2.chainV[i3] = ((float[])list4.get(i3))[1];
         arg2.chainGap[i3] = (int)((float[])list4.get(i3))[2];
      }

      ArrayList list5 = new ArrayList<>(arg.reactions);
      Collections.shuffle(list5, random);
      int i4 = Math.min(600, list5.size());
      arg2.reactions = new int[i4];

      for (int i = 0; i < i4; i++) {
         arg2.reactions[i] = Math.min(255, (Integer)list5.get(i));
      }

      ArrayList<Double> list6 = new ArrayList<>();

      for (AimSegment sze2 : list) {
         for (int i2 = 1; i2 <= sze2.m; i2++) {
            list6.add(Math.hypot(sze2.get(i2, 14), sze2.get(i2, 15)));
         }
      }

      arg2.turnCap = list6.size() < 200 ? 0.0F : (float)Math.max(20.0, quantile(list6, 0.999));
   }

   static List<AimEpisode> windows(List<AimSegment> list) {
      ArrayList list2 = new ArrayList();

      for (AimSegment sze2 : list) {
         for (byte b = 0; b + 40 <= sze2.m; b += 40) {
            list2.add(new AimEpisode(sze2, b, b + 40));
         }
      }

      return list2;
   }

   private static List<AimEpisode> hitEpisodes(List<AimSegment> list) {
      ArrayList list2 = new ArrayList();

      for (AimSegment sze2 : list) {
         int i = 0;

         for (int i2 : sze2.hits) {
            int i3 = Math.max(i, i2 - 30);
            if (i2 - i3 >= 3) {
               list2.add(new AimEpisode(sze2, i3, i2));
            }

            i = i2;
         }
      }

      return list2;
   }

   private static int trainMember(
      NeuralNet arg,
      AimModel arg2,
      List<AimSegment> list,
      Map<AimSegment, boolean[]> map,
      List<AimEpisode> list2,
      int i,
      int j,
      ExecutorService executorService,
      Random random,
      TrainingProgress arg3,
      List<Float> list3,
      boolean bl,
      double d
   ) throws InterruptedException, ExecutionException {
      RolloutGradientBuffers[] tnis = new RolloutGradientBuffers[j];

      for (int i3 = 0; i3 < j; i3++) {
         tnis[i3] = new RolloutGradientBuffers(arg);
         tnis[i3].lambda = d;
      }

      double[] ds4 = new double[arg.size()];
      double[] ds = new double[arg.size()];
      double[] ds2 = (double[])arg.p.clone();
      double d2 = Double.POSITIVE_INFINITY;
      int i4 = 0;
      int i5 = 0;
      int i6 = Math.max(1, Math.min(24000, totalSteps(list)) / 64);
      int i7 = i * i6;
      int i8 = 0;

      for (int i9 = 0; i9 < i; i9++) {
         if (arg3.cancel) {
            throw new TrainingAbortException("cancel");
         }

         int i10 = horizon(i9, i);
         arg3.phase = "train";
         arg3.epoch = i9;
         arg3.horizon = i10;
         List list4 = buildSamples(list, map, i10);
         Collections.shuffle(list4, random);
         int i11 = Math.min(list4.size(), i6 * 64);
         double d3 = 0.0;
         int i12 = 0;

         for (byte b = 0; b < i11; b += 64) {
            if (arg3.cancel) {
               throw new TrainingAbortException("cancel");
            }

            int i13 = Math.min(i11, b + 64);
            List list5 = list4.subList(b, i13);
            ArrayList<java.util.concurrent.Callable<Object>> list6 = new ArrayList<>();

            for (int i14 = 0; i14 < j; i14++) {
               RolloutGradientBuffers tni2 = tnis[i14];
               int i15 = i14 * list5.size() / j;
               int i16 = (i14 + 1) * list5.size() / j;
               long l = random.nextLong();
               list6.add(() -> {
                  Arrays.fill(tni2.grad, 0.0);
                  tni2.loss = 0.0;
                  tni2.steps = 0;
                  Random random2 = new Random(l);

                  for (int i2 = i15; i2 < i16; i2++) {
                     TrainingWindow tnc2 = (TrainingWindow)list5.get(i2);
                     rollout(arg, arg2, tnc2.tnd, tnc2.tne, Math.min(i10, tnc2.tnf), tni2, random2);
                  }

                  return null;
               });
            }

            for (Future<Object> future : executorService.invokeAll(list6)) {
               future.get();
            }

            int i19 = 0;
            double d6 = 0.0;
            double[] ds5 = tnis[0].grad;

            for (int i20 = 0; i20 < j; i20++) {
               i19 += tnis[i20].steps;
               d6 += tnis[i20].loss;
               if (i20 > 0) {
                  double[] ds3 = tnis[i20].grad;

                  for (int i17 = 0; i17 < ds5.length; i17++) {
                     ds5[i17] += ds3[i17];
                  }
               }
            }

            if (i19 == 0) {
               break;
            }

            double d7 = 0.0;

            for (int i21 = 0; i21 < ds5.length; i21++) {
               ds5[i21] /= i19;
               d7 += ds5[i21] * ds5[i21];
            }

            d7 = Math.sqrt(d7);
            if (d7 > 2.0) {
               double d8 = 2.0 / d7;

               for (int i18 = 0; i18 < ds5.length; i18++) {
                  ds5[i18] *= d8;
               }
            }

            i5++;
            double d9 = Math.min(1.0, i5 / 200.0);
            double d10 = 0.5 * (1.0 + Math.cos(Math.PI * Math.min(1.0, (double)i5 / i7)));
            double d4 = (1.0E-4 + 0.0029000000000000002 * d10) * d9;
            adamStep(arg.p, ds5, ds4, ds, i5, d4);
            d3 += d6;
            i12 += i19;
         }

         arg3.trainLoss = i12 > 0 ? d3 / i12 : Double.NaN;
         arg3.phase = "check";
         double d5 = validate(arg2, list2, d);
         arg3.valLoss = d5;
         if (bl) {
            list3.add((float)d5);
            arg3.curve = toFloatArray(list3);
         }

         i8 = i9 + 1;
         boolean flag = i10 >= 24;
         if (!(d5 < d2 - 1.0E-4) && (flag || !(d5 < d2))) {
            if (flag) {
               if (++i4 >= Math.max(8, i / 3)) {
                  break;
               }
            }
         } else {
            d2 = d5;
            System.arraycopy(arg.p, 0, ds2, 0, ds2.length);
            i4 = 0;
         }
      }

      System.arraycopy(ds2, 0, arg.p, 0, ds2.length);
      return i8;
   }

   private static float[] toFloatArray(List<Float> list) {
      float[] fs = new float[list.size()];

      for (int i = 0; i < fs.length; i++) {
         fs[i] = (Float)list.get(i);
      }

      return fs;
   }

   static int horizon(int i, int j) {
      double d = (double)i / j;
      if (d < 0.1) {
         return 1;
      } else if (d < 0.22) {
         return 4;
      } else if (d < 0.36) {
         return 8;
      } else {
         return d < 0.55 ? 16 : 24;
      }
   }

   private static int totalSteps(List<AimSegment> list) {
      int i = 0;

      for (AimSegment sze2 : list) {
         i += sze2.m;
      }

      return i;
   }

   private static List<TrainingWindow> buildSamples(List<AimSegment> list, Map<AimSegment, boolean[]> map, int i) {
      ArrayList list2 = new ArrayList();
      byte b = 32;

      for (AimSegment sze2 : list) {
         boolean[] flags = (boolean[])map.get(sze2);
         int i2 = 0;

         for (int i3 = sze2.m - 1; i3 >= 0; i3--) {
            if (flags != null && flags[i3]) {
               i2 = 0;
            } else {
               TrainingWindow tnc2 = new TrainingWindow(sze2, i3, Math.min(i, ++i2));
               double d = Math.hypot(sze2.states[i3 * b + 0], sze2.states[i3 * b + 1]);
               double d2 = Math.hypot(sze2.states[(i3 + 1) * b + 14], sze2.states[(i3 + 1) * b + 15]);
               int i4 = 1 + Math.min(3, (int)(d / 10.0 + d2 / 6.0));

               for (int i5 = 0; i5 < i4; i5++) {
                  list2.add(tnc2);
               }
            }
         }
      }

      return list2;
   }

   private static void adamStep(double[] ds, double[] es, double[] fs, double[] stateGrad, int i, double d) {
      double d2 = 0.9;
      double d3 = 0.999;
      double d4 = 1.0 - Math.pow(d2, i);
      double d5 = 1.0 - Math.pow(d3, i);

      for (int i2 = 0; i2 < ds.length; i2++) {
         fs[i2] = d2 * fs[i2] + (1.0 - d2) * es[i2];
         stateGrad[i2] = d3 * stateGrad[i2] + (1.0 - d3) * es[i2] * es[i2];
         double d6 = fs[i2] / d4;
         double d7 = stateGrad[i2] / d5;
         ds[i2] -= d * (d6 / (Math.sqrt(d7) + 1.0E-8) + 1.0E-5 * ds[i2]);
      }
   }

   static double huber(double d) {
      double d2 = Math.abs(d);
      return d2 < 1.0 ? 0.5 * d * d : d2 - 0.5;
   }

   static double clip(double d) {
      return d > 1.0 ? 1.0 : (d < -1.0 ? -1.0 : d);
   }

   static double sigmaD(double d, double e, double f, double g) {
      return 0.2 + 0.15 * Math.hypot(d, e) + 0.03 * Math.hypot(f, g);
   }

   static double sigmaE(double d, double e) {
      return 0.25 + 0.1 * Math.hypot(d, e);
   }

   static double tolerance(double[] ds, double d, double e) {
      return 0.35 * (ds[22] * Math.abs(d) + 0.5 * ds[23] * Math.abs(e)) + 0.05;
   }

   static double rollout(NeuralNet arg, AimModel arg2, AimSegment arg3, int i, int j, RolloutGradientBuffers arg4, Random random) {
      double[] ds = arg3.states;
      byte b = 32;
      double d = 2.0;
      double d2 = random == null ? 0.0 : 0.04 + 0.03 * Math.hypot(ds[i * b + 0], ds[i * b + 1]);
      arg4.errorX[0] = ds[i * b + 0] + (random == null ? 0.0 : random.nextGaussian() * d2);
      arg4.errorY[0] = ds[i * b + 1] + (random == null ? 0.0 : random.nextGaussian() * d2 * 0.5);
      double d3 = 0.0;

      for (int i2 = 0; i2 < j; i2++) {
         int i3 = i + i2;
         int i4 = i3 * b;
         int i5 = (i3 + 1) * b;
         double[] ds2 = arg4.s[i2];
         System.arraycopy(ds, i4, ds2, 0, b);
         ds2[0] = arg4.errorX[i2];
         ds2[1] = arg4.errorY[i2];

         for (int i6 = 0; i6 < LAG_OFFSETS.length; i6++) {
            int i7 = i2 - LAG_OFFSETS[i6];
            if (i7 >= 1) {
               ds2[LAG_SLOTS[i6]] = arg4.errorX[i7];
               ds2[LAG_SLOTS[i6] + 1] = arg4.errorY[i7];
            }
         }

         for (int i12 = 0; i12 < 4; i12++) {
            int i14 = i2 - i12;
            if (i14 >= 1) {
               ds2[14 + i12 * 2] = arg4.deltaX[i14];
               ds2[15 + i12 * 2] = arg4.deltaY[i14];
            }
         }

         AimFeatureCodec.features(ds2, arg2.mu, arg2.sd, arg4.x[i2]);
         arg.forward(arg4.x[i2], arg4.acts1[i2], arg4.acts2[i2], arg4.y[i2]);
         double[] ds3 = arg4.y[i2];
         double d32 = arg4.errorX[i2] * ds3[0] + d * ds3[2];
         double d5 = arg4.errorY[i2] * ds3[1] + d * ds3[3];
         arg4.deltaX[i2 + 1] = d32;
         arg4.deltaY[i2 + 1] = d5;
         double d7 = ds[i5 + 6];
         double d8 = ds[i5 + 7];
         arg4.errorX[i2 + 1] = arg4.errorX[i2] + d7 - d32;
         arg4.errorY[i2 + 1] = arg4.errorY[i2] + d8 - d5;
         double d9 = ds[i5 + 14];
         double d10 = ds[i5 + 15];
         double d11 = ds[i5 + 0];
         double d12 = ds[i5 + 1];
         double d13 = sigmaD(d9, d10, ds[i4 + 0], ds[i4 + 1]);
         double d14 = (d32 - d9) / d13;
         double d15 = (d5 - d10) / d13;
         d3 += huber(d14) + huber(d15);
         arg4.localDeltaGradX[i2 + 1] = clip(d14) / d13;
         arg4.localDeltaGradY[i2 + 1] = clip(d15) / d13;
         double d16 = sigmaE(d11, d12);
         double d17 = (arg4.errorX[i2 + 1] - d11) / d16;
         double d18 = (arg4.errorY[i2 + 1] - d12) / d16;
         d3 += 0.8 * (huber(d17) + huber(d18));
         arg4.localErrorGradX[i2 + 1] = 0.8 * clip(d17) / d16;
         arg4.localErrorGradY[i2 + 1] = 0.8 * clip(d18) / d16;
         double d19 = arg4.errorX[i2] + d7;
         double d20 = arg4.errorY[i2] + d8;
         double d21 = Math.hypot(d19, d20);
         if (d21 > 1.0E-6) {
            double d22 = d19 / d21;
            double d23 = d20 / d21;
            double d24 = -(arg4.errorX[i2 + 1] * d22 + arg4.errorY[i2 + 1] * d23) - tolerance(ds2, d22, d23);
            if (d24 > 0.0) {
               d3 += arg4.lambda * (d24 / d16) * (d24 / d16);
               double d25 = arg4.lambda * 2.0 * d24 / (d16 * d16);
               arg4.localErrorGradX[i2 + 1] = arg4.localErrorGradX[i2 + 1] - d25 * d22;
               arg4.localErrorGradY[i2 + 1] = arg4.localErrorGradY[i2 + 1] - d25 * d23;
            }
         }
      }

      if (j >= 4) {
         int i9 = 0;
         double d26 = 0.0;
         double d28 = 0.0;

         for (int i13 = 1; i13 <= j; i13++) {
            double d33 = Math.hypot(arg4.deltaX[i13], arg4.deltaY[i13]);
            if (d33 > d26) {
               d26 = d33;
               i9 = i13;
            }

            int i15 = (i + i13) * b;
            d28 = Math.max(d28, Math.hypot(ds[i15 + 14], ds[i15 + 15]));
         }

         if (d28 > 2.0 && i9 > 0 && d26 > 1.0E-6) {
            double d30 = 0.3 + 0.12 * d28;
            double d4 = (d26 - d28) / d30;
            d3 += 1.5 * huber(d4) * j / 8.0;
            double d6 = 1.5 * clip(d4) / d30 * j / 8.0 / d26;
            arg4.localDeltaGradX[i9] = arg4.localDeltaGradX[i9] + d6 * arg4.deltaX[i9];
            arg4.localDeltaGradY[i9] = arg4.localDeltaGradY[i9] + d6 * arg4.deltaY[i9];
         }
      }

      for (int i10 = 0; i10 <= j; i10++) {
         arg4.errorGradX[i10] = 0.0;
         arg4.errorGradY[i10] = 0.0;
         arg4.deltaGradX[i10] = 0.0;
         arg4.deltaGradY[i10] = 0.0;
      }

      for (int i11 = j - 1; i11 >= 0; i11--) {
         double d27 = arg4.errorGradX[i11 + 1] + arg4.localErrorGradX[i11 + 1];
         double d29 = arg4.errorGradY[i11 + 1] + arg4.localErrorGradY[i11 + 1];
         double d31 = arg4.deltaGradX[i11 + 1] + arg4.localDeltaGradX[i11 + 1] - d27;
         double d34 = arg4.deltaGradY[i11 + 1] + arg4.localDeltaGradY[i11 + 1] - d29;
         double[] ds4 = arg4.y[i11];
         arg4.outGrad[0] = d31 * arg4.errorX[i11];
         arg4.outGrad[1] = d34 * arg4.errorY[i11];
         arg4.outGrad[2] = d31 * d;
         arg4.outGrad[3] = d34 * d;
         arg4.errorGradX[i11] = arg4.errorGradX[i11] + (d27 + d31 * ds4[0]);
         arg4.errorGradY[i11] = arg4.errorGradY[i11] + (d29 + d34 * ds4[1]);
         arg.backward(arg4.x[i11], arg4.acts1[i11], arg4.acts2[i11], arg4.outGrad, arg4.grad, arg4.inGrad, arg4.scratch1, arg4.scratch2);
         AimFeatureCodec.backward(arg4.s[i11], arg2.sd, arg4.inGrad, arg4.stateGrad);
         arg4.errorGradX[i11] = arg4.errorGradX[i11] + arg4.stateGrad[0];
         arg4.errorGradY[i11] = arg4.errorGradY[i11] + arg4.stateGrad[1];

         for (int i16 = 0; i16 < LAG_OFFSETS.length; i16++) {
            int i8 = i11 - LAG_OFFSETS[i16];
            if (i8 >= 1) {
               arg4.errorGradX[i8] = arg4.errorGradX[i8] + arg4.stateGrad[LAG_SLOTS[i16]];
               arg4.errorGradY[i8] = arg4.errorGradY[i8] + arg4.stateGrad[LAG_SLOTS[i16] + 1];
            }
         }

         for (int i17 = 0; i17 < 4; i17++) {
            int i18 = i11 - i17;
            if (i18 >= 1) {
               arg4.deltaGradX[i18] = arg4.deltaGradX[i18] + arg4.stateGrad[14 + i17 * 2];
               arg4.deltaGradY[i18] = arg4.deltaGradY[i18] + arg4.stateGrad[15 + i17 * 2];
            }
         }
      }

      arg4.loss += d3;
      arg4.steps += j;
      return d3;
   }

   static double validate(AimModel arg, List<AimEpisode> list, double d) {
      NetScratchBuffers tch2 = new NetScratchBuffers();
      double[] ds = new double[32];
      double[] ds2 = new double[2];
      double d2 = 0.0;
      int i = 0;
      byte b = 32;

      for (AimEpisode tmn2 : list) {
         double[] ds3 = tmn2.tmo.states;
         int i2 = tmn2.tmq - tmn2.tmp;
         AimStateWindow tmz2 = new AimStateWindow(i2);
         tmz2.errorX[0] = ds3[tmn2.tmp * b + 0];
         tmz2.errorY[0] = ds3[tmn2.tmp * b + 1];

         for (int i3 = 0; i3 < i2; i3++) {
            int i4 = tmn2.tmp + i3;
            int i5 = i4 * b;
            int i6 = (i4 + 1) * b;
            tmz2.state(tmn2.tmo, tmn2.tmp, i3, ds);

            for (int i7 = 0; i7 < 4; i7++) {
               int i8 = i3 - i7;
               if (i8 >= 1) {
                  ds[14 + i7 * 2] = tmz2.deltaX[i8];
                  ds[15 + i7 * 2] = tmz2.deltaY[i8];
               }
            }

            arg.predict(ds, ds2, tch2);
            double d18 = ds3[i6 + 6];
            double d3 = ds3[i6 + 7];
            double d4 = tmz2.errorX[i3] + d18 - ds2[0];
            double d5 = tmz2.errorY[i3] + d3 - ds2[1];
            tmz2.deltaX[i3 + 1] = ds2[0];
            tmz2.deltaY[i3 + 1] = ds2[1];
            tmz2.errorX[i3 + 1] = d4;
            tmz2.errorY[i3 + 1] = d5;
            double d6 = ds3[i6 + 14];
            double d7 = ds3[i6 + 15];
            double d8 = ds3[i6 + 0];
            double d9 = ds3[i6 + 1];
            double d10 = sigmaD(d6, d7, ds3[i5 + 0], ds3[i5 + 1]);
            double d11 = sigmaE(d8, d9);
            d2 += huber((ds2[0] - d6) / d10) + huber((ds2[1] - d7) / d10);
            d2 += 0.8 * (huber((d4 - d8) / d11) + huber((d5 - d9) / d11));
            double d12 = tmz2.errorX[i3] + d18;
            double d13 = tmz2.errorY[i3] + d3;
            double d14 = Math.hypot(d12, d13);
            if (d14 > 1.0E-6) {
               double d15 = d12 / d14;
               double d16 = d13 / d14;
               double d17 = -(d4 * d15 + d5 * d16) - tolerance(ds, d15, d16);
               if (d17 > 0.0) {
                  d2 += d * (d17 / d11) * (d17 / d11);
               }
            }

            i++;
         }
      }

      return i > 0 ? d2 / i : Double.NaN;
   }

   private static void computeFeatureStats(List<AimSegment> list, AimModel arg) {
      byte b = 32;
      double[] ds = new double[b];
      double[] ds2 = new double[b];
      double[] ds3 = new double[32];
      double[] ds4 = new double[b];
      long l = 0L;

      for (AimSegment sze2 : list) {
         for (int i = 0; i < sze2.m; i++) {
            System.arraycopy(sze2.states, i * 32, ds3, 0, 32);
            AimFeatureCodec.raw(ds3, ds4);

            for (int i2 = 0; i2 < b; i2++) {
               ds[i2] += ds4[i2];
               ds2[i2] += ds4[i2] * ds4[i2];
            }

            l++;
         }
      }

      for (int i3 = 0; i3 < b; i3++) {
         double d = l > 0L ? ds[i3] / l : 0.0;
         double d2 = l > 0L ? ds2[i3] / l - d * d : 1.0;
         arg.mu[i3] = d;
         arg.sd[i3] = Math.max(0.05, Math.sqrt(Math.max(0.0, d2)));
      }
   }

   private static void computeSpeedCaps(List<AimSegment> list, AimModel arg) {
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();

      for (int i = 0; i < AimModel.BINS; i++) {
         list2.add(new ArrayList());
         list3.add(new ArrayList());
      }

      for (AimSegment sze2 : list) {
         for (int i2 = 0; i2 < sze2.m; i2++) {
            double d = Math.hypot(sze2.get(i2, 0), sze2.get(i2, 1));
            int i3 = AimModel.bin(d);
            double d3 = sze2.get(i2 + 1, 14);
            double d5 = sze2.get(i2 + 1, 15);
            double d7 = Math.hypot(sze2.get(i2 + 1, 6), sze2.get(i2 + 1, 7));
            ((List)list2.get(i3)).add(Math.max(0.0, Math.hypot(d3, d5) - d7));
            ((List)list3.get(i3)).add(Math.hypot(d3 - sze2.get(i2, 14), d5 - sze2.get(i2, 15)));
         }
      }

      double[] ds = new double[AimModel.BINS];
      double[] ds2 = new double[AimModel.BINS];

      for (int i4 = 0; i4 < AimModel.BINS; i4++) {
         boolean flag = ((List)list2.get(i4)).size() >= 20;
         ds[i4] = flag ? quantile((List<Double>)list2.get(i4), 0.995) : Double.NaN;
         ds2[i4] = flag ? quantile((List<Double>)list3.get(i4), 0.995) : Double.NaN;
      }

      for (int i5 = AimModel.BINS - 2; i5 >= 0; i5--) {
         if (Double.isNaN(ds[i5])) {
            ds[i5] = ds[i5 + 1];
            ds2[i5] = ds2[i5 + 1];
         }
      }

      double d9 = 0.4;
      double d2 = 0.6;

      for (int i6 = 0; i6 < AimModel.BINS; i6++) {
         double d4 = AimModel.EDGES[Math.min(i6, AimModel.EDGES.length - 1)];
         double d6 = Double.isNaN(ds[i6]) ? Math.max(d9, d4 * 0.6) : ds[i6];
         double d8 = Double.isNaN(ds2[i6]) ? Math.max(d2, d6 * 0.8) : ds2[i6];
         d9 = Math.max(d9, d6);
         d2 = Math.max(d2, d8);
         arg.speedCap[i6] = d9;
         arg.accelCap[i6] = d2;
      }
   }

   static void calibrate(List<AimSegment> list, AimModel arg) {
      NetScratchBuffers tch2 = new NetScratchBuffers();
      double[] ds = new double[32];
      double[] ds2 = new double[2];
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();

      for (AimSegment sze2 : list) {
         for (int i = 0; i < sze2.m; i++) {
            System.arraycopy(sze2.states, i * 32, ds, 0, 32);
            arg.base(ds, ds2, tch2);
            list2.add(Math.hypot(ds2[0], ds2[1]));
            list3.add(Math.hypot(sze2.get(i + 1, 14), sze2.get(i + 1, 15)));
         }
      }

      if (list2.size() >= 200) {
         double[] ds3 = new double[]{0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.85, 0.9, 0.93, 0.95, 0.97, 0.98, 0.99, 0.995};
         float[] fs = new float[ds3.length];
         float[] fs2 = new float[ds3.length];
         double d = 0.0;
         double d2 = 0.0;

         for (int i2 = 0; i2 < ds3.length; i2++) {
            d = Math.max(d + 0.001, quantile(list2, ds3[i2]));
            d2 = Math.max(d2, quantile(list3, ds3[i2]));
            fs[i2] = (float)d;
            fs2[i2] = (float)Math.max(d2, d * 0.6);
         }

         fs2[0] = fs[0];
         arg.qIn = fs;
         arg.qOut = fs2;
      }
   }

   public static AimTuning auraTuning() {
      return new AimTuning();
   }

   static void tuneTexture(AimModel arg, List<AimEpisode> list, long l, TrainingProgress arg2) {
      if (list.size() >= 20 && arg.resX.length != 0) {
         AimSeries syn2 = AimSimilarityAnalyzer.user(list);
         AimTuning taf2 = auraTuning();
         arg.texCap = 1.0F;
         arg.texX = 1.25F;
         arg.texY = 1.25F;
         double d = textureScore(arg, list, syn2, taf2, l);

         for (int i = 0; i < 2; i++) {
            for (int i2 = 0; i2 < 3; i2++) {
               float[] fs = i2 == 0 ? TEX_CAP_CANDIDATES : TEX_SCALE_CANDIDATES;
               float f = i2 == 0 ? arg.texCap : (i2 == 1 ? arg.texX : arg.texY);
               float f2 = f;

               for (float f3 : fs) {
                  if (arg2.cancel) {
                     throw new TrainingAbortException("cancel");
                  }

                  if (f3 != f) {
                     setTextureParam(arg, i2, f3);
                     double d2 = textureScore(arg, list, syn2, taf2, l);
                     if (d2 > d + 0.05) {
                        d = d2;
                        f2 = f3;
                     }
                  }
               }

               setTextureParam(arg, i2, f2);
            }
         }
      }
   }

   private static void setTextureParam(AimModel arg, int i, float f) {
      switch (i) {
         case 0:
            arg.texCap = f;
            break;
         case 1:
            arg.texX = f;
            break;
         default:
            arg.texY = f;
      }
   }

   private static double textureScore(AimModel arg, List<AimEpisode> list, AimSeries arg2, AimTuning arg3, long l) {
      AimSimilarityMetrics syk2 = AimSimilarityAnalyzer.compare(arg2, AimSimilarityAnalyzer.model(arg, list, new Random(l), arg3));
      return 0.6 * Math.min(syk2.simX, syk2.simY) + 0.4 * syk2.total();
   }

   static void tune(AimModel arg, List<AimEpisode> list, long l) {
      if (arg.qIn.length >= 8 && list.size() >= 20) {
         arg.boostFrom = arg.qIn[4];
         arg.boostTo = arg.qIn[9];
         float f = 1.0F;
         double d = Double.NEGATIVE_INFINITY;
         double d2 = -1.0;

         for (float f2 = 1.0F; f2 <= 1.401F; f2 += 0.08F) {
            arg.boost = f2;
            double d3 = 0.0;
            double d4 = 0.0;

            for (int i = 0; i < 3; i++) {
               AimTrajectoryScorer.score(arg, list, new Random(l + i * 977L));
               d3 += arg.similarity;
               d4 += arg.overshootModel;
            }

            if (d2 < 0.0) {
               d2 = d4;
            }

            if (!(d4 > d2 + 1.0E-9) && d3 > d + 0.3) {
               d = d3;
               f = f2;
            }
         }

         arg.boost = f;
      }
   }

   static int lag(List<AimSegment> list) {
      byte b = 8;
      double[] ds = new double[b + 1];
      double[] ds2 = new double[b + 1];
      double[] ds3 = new double[b + 1];
      byte b2 = 32;

      for (AimSegment sze2 : list) {
         for (int i = b; i <= sze2.m; i++) {
            int i2 = i * b2;
            double d = Math.hypot(sze2.states[i2 + 0], sze2.states[i2 + 1]);
            if (!(d > 3.0 * sze2.states[i2 + 22] + 2.0)) {
               double d2 = sze2.states[i2 + 14];

               for (int i3 = 0; i3 <= b; i3++) {
                  double d3 = sze2.states[(i - i3) * b2 + 6];
                  ds[i3] += d3 * d2;
                  ds2[i3] += d3 * d3;
                  ds3[i3] += d2 * d2;
               }
            }
         }
      }

      int i4 = 3;
      double d4 = 0.05;

      for (int i5 = 0; i5 <= b; i5++) {
         if (!(ds2[i5] <= 0.0) && !(ds3[i5] <= 0.0)) {
            double d5 = ds[i5] / Math.sqrt(ds2[i5] * ds3[i5]);
            if (d5 > d4) {
               d4 = d5;
               i4 = i5;
            }
         }
      }

      return i4;
   }

   static double quantile(List<Double> list, double d) {
      if (list.isEmpty()) {
         return Double.NaN;
      } else {
         double[] ds = new double[list.size()];

         for (int i = 0; i < ds.length; i++) {
            ds[i] = (Double)list.get(i);
         }

         Arrays.sort(ds);
         return ds[Math.min(ds.length - 1, (int)Math.floor(d * (ds.length - 1)))];
      }
   }

   private static void sampleAimPoints(AimDatasetBuilder arg, AimModel arg2, Random random) {
      ArrayList list = new ArrayList<>(arg.aimPoints);
      Collections.shuffle(list, random);
      int i = Math.min(list.size(), 4000);
      arg2.aimU = new float[i];
      arg2.aimV = new float[i];

      for (int i2 = 0; i2 < i; i2++) {
         arg2.aimU[i2] = (float)((double[])list.get(i2))[0];
         arg2.aimV[i2] = (float)((double[])list.get(i2))[1];
      }
   }

   private static void sampleResiduals(List<AimSegment> list, AimModel arg, Random random) {
      ArrayList list2 = new ArrayList(list);
      Collections.shuffle(list2, random);
      NetScratchBuffers tch2 = new NetScratchBuffers();
      double[] ds = new double[32];
      double[] ds2 = new double[2];
      ArrayList list3 = new ArrayList();
      char ch = '鱀';

      for (AimSegment sze2 : (Iterable<AimSegment>)(list2)) {
         if (list3.size() >= ch) {
            break;
         }

         for (int i = 0; i < sze2.m && list3.size() < ch; i++) {
            System.arraycopy(sze2.states, i * 32, ds, 0, 32);
            arg.predict(ds, ds2, tch2);
            double d = sze2.get(i + 1, 14) - ds2[0];
            double d2 = sze2.get(i + 1, 15) - ds2[1];
            int i2 = AimModel.bin(Math.hypot(ds[0], ds[1]));
            list3.add(new float[]{(float)d, (float)d2, i2, i < sze2.m - 1 ? 1.0F : 0.0F});
         }

         if (!list3.isEmpty()) {
            ((float[])list3.get(list3.size() - 1))[3] = 0.0F;
         }
      }

      int i3 = list3.size();
      arg.resX = new float[i3];
      arg.resY = new float[i3];
      arg.resBin = new byte[i3];
      arg.resLink = new boolean[i3];

      for (int i4 = 0; i4 < i3; i4++) {
         float[] fs = (float[])list3.get(i4);
         arg.resX[i4] = fs[0];
         arg.resY[i4] = fs[1];
         arg.resBin[i4] = (byte)fs[2];
         arg.resLink[i4] = fs[3] > 0.5F;
      }
   }
}
