package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

public final class WalkModelTrainer {
   public static final int MIN_SAMPLES = 2400;
   private static final int batchSize = 128;
   private static final double maxLearningRate = 0.002;
   private static final double baseLearningRate = 2.0E-4;
   private static final double weightDecay = 1.0E-4;
   private static final double maxGradNorm = 5.0;
   private static final double jumpLossWeight = 0.6;
   private static final double sprintLossWeight = 0.4;
   private static final double yawLossWeight = 0.8;
   private static final double pitchLossWeight = 0.5;
   private static final double uai = 2.0;
   private static final int uaj = 30;
   private static final int uak = 3;
   private static final double ual = 0.2;
   public static final int featureCount = WalkFeatureEncoder.N;
   private static final int uan = 15;
   private static final double[] defaultSampleParams = new double[]{0.8, 0.6, 0.8, 0.6, 0.3};
   private static final double[] temperatures = new double[]{0.5, 0.65, 0.8, 1.0};
   private static final double[] jitters = new double[]{0.0, 0.25, 0.5, 0.75, 1.0};

   private WalkModelTrainer() {
   }

   private static boolean isSameSegment(WalkTick arg, WalkTick arg2) {
      if ((arg.flags & 1) != 0 && (arg2.flags & 1) != 0 && (arg2.flags & 4) == 0) {
         if (Math.abs(WalkTrack.wrap(arg2.yaw - arg.yaw)) > 90.0) {
            return false;
         } else {
            double d = arg2.x - arg.x;
            double d2 = arg2.y - arg.y;
            double d3 = arg2.z - arg.z;
            return d * d + d2 * d2 + d3 * d3 < 6.25;
         }
      } else {
         return false;
      }
   }

   public static WalkTrainingSet build(List<WalkTape> list, TrainingProgress arg, WalkStyleStats arg2) {
      WalkTrainingSet tzv2 = new WalkTrainingSet();
      double[] ds = new double[featureCount];
      WalkFeatureState txi2 = new WalkFeatureState();
      int i = 0;
      double d = 0.0;
      int i2 = 0;
      int i3 = 0;
      int i4 = 0;
      int i5 = 0;
      int i6 = 0;
      ArrayList list2 = new ArrayList();
      double d2 = 0.0;
      double d3 = 0.0;
      double d4 = 0.0;
      HashSet set = new HashSet();

      for (WalkTape tzs2 : list) {
         int i7 = tzs2.ticks.size();
         HashMap<Integer, WalkTrack> map = new HashMap<>();
         boolean[] flags2 = new boolean[i7];

         for (int i8 = 1; i8 < i7; i8++) {
            flags2[i8] = isSameSegment(tzs2.ticks.get(i8 - 1), tzs2.ticks.get(i8));
         }

         int i16 = -2;
         WalkBlockGrid tzg2 = null;
         int i9 = 0;
         int i10 = -1;
         int i11 = 0;
         int i12 = 0;
         int i13 = 20;
         boolean flag = false;

         for (int i14 = 0; i14 + 1 < i7; i14++) {
            if (arg != null && arg.cancel) {
               throw new TrainingAbortException("cancel");
            }

            WalkTick tzp2 = tzs2.ticks.get(i14);
            WalkTick tzp3 = tzs2.ticks.get(i14 + 1);
            if (!flags2[i14]) {
               i13 = 20;
               i11 = 0;
               i12 = 0;
               flag = false;
            }

            boolean flag2 = (tzp2.keys & 16) != 0;
            if (flag2 && !flag) {
               i13 = 0;
            } else if (i13 < 20) {
               i13++;
            }

            flag = flag2;
            if (flags2[i14 + 1] && tzp2.route >= 0 && (tzp2.flags & 256) == 0 && (tzp3.flags & 256) == 0) {
               WalkTrack tvt2 = map.computeIfAbsent(tzp2.route, integer -> tzs2.lanes.get(integer).track());
               if (tvt2.n >= 2) {
                  if (tzp2.route != i10) {
                     i9 = tvt2.closest(tzp2.x, tzp2.y, tzp2.z, 0, 0, tvt2.n);
                     i10 = tzp2.route;
                  } else {
                     i9 = tvt2.closest(tzp2.x, tzp2.y, tzp2.z, i9, 8, 60);
                  }

                  double d5 = tvt2.project(tzp2.x, tzp2.z, i9);
                  double d6 = tvt2.offset(tzp2.x, tzp2.z, d5);
                  if (!(d6 > 3.0)) {
                     double d7 = WalkTrack.wrap(tzp3.yaw - tzp2.yaw);
                     double d8 = tzp3.pitch - tzp2.pitch;
                     double d9 = Math.hypot(tzp2.vx, tzp2.vz);
                     boolean flag3 = tzp2.keys == 0 && tzp3.keys == 0 && Math.abs(d7) < 0.05 && Math.abs(d8) < 0.05 && d9 < 0.01;
                     i11 = flag3 ? i11 + 1 : 0;
                     if (i11 <= 30) {
                        boolean flag4 = (tzp2.keys & 15) == 0 && d9 < 0.02;
                        i12 = flag4 ? i12 + 1 : 0;
                        if (!flag4 || (tzp3.keys & 15) != 0 || i12 <= 3 || !(Math.abs(d7) < 1.5) || !(tvt2.length() - d5 > 1.2)) {
                           if (tzp2.snap != i16) {
                              i16 = tzp2.snap;
                              tzg2 = tzs2.snap(tzp2.snap);
                           }

                           txi2.x = tzp2.x;
                           txi2.y = tzp2.y;
                           txi2.z = tzp2.z;
                           txi2.yaw = tzp2.yaw;
                           txi2.pitch = tzp2.pitch;
                           txi2.vx = tzp2.vx;
                           txi2.vy = tzp2.vy;
                           txi2.vz = tzp2.vz;
                           txi2.ground = (tzp2.flags & 2) != 0;
                           txi2.water = (tzp2.flags & 32) != 0;
                           txi2.climb = (tzp2.flags & 64) != 0;
                           txi2.collide = (tzp2.flags & 128) != 0;
                           txi2.sprinting = (tzp2.flags & 8) != 0;
                           txi2.speed = tzp2.speed > 0.0F ? tzp2.speed : 0.1;
                           WalkTick tzp4 = i14 >= 1 ? tzs2.ticks.get(i14 - 1) : null;
                           WalkTick tzp5 = i14 >= 2 ? tzs2.ticks.get(i14 - 2) : null;
                           txi2.dyaw1 = flags2[i14] && tzp4 != null ? WalkTrack.wrap(tzp2.yaw - tzp4.yaw) : 0.0;
                           txi2.dpitch1 = flags2[i14] && tzp4 != null ? tzp2.pitch - tzp4.pitch : 0.0;
                           txi2.dyaw2 = flags2[i14] && i14 >= 2 && flags2[i14 - 1] ? WalkTrack.wrap(tzp4.yaw - tzp5.yaw) : 0.0;
                           txi2.dpitch2 = flags2[i14] && i14 >= 2 && flags2[i14 - 1] ? tzp4.pitch - tzp5.pitch : 0.0;
                           txi2.sinceJump = i13;
                           WalkFeatureEncoder.features(txi2, tvt2, i9, tzg2, ds, 0);
                           int i15 = WalkTape.move(tzp3.keys);
                           boolean flag5 = (tzp3.keys & 16) != 0;
                           boolean flag6 = (tzp3.flags & 8) != 0;
                           tzv2.add(ds, i15, flag5, flag6, d7, d8, i * 100000 + i14 / 200);
                           set.add((long)i << 32 | tzp2.route);
                           d4 += Math.hypot(tzp3.x - tzp2.x, tzp3.z - tzp2.z);
                           d3 += d6;
                           d2 += tzp2.pitch;
                           if (flag5 && (tzp2.keys & 16) == 0) {
                              i6++;
                           }

                           if (i15 != 0) {
                              i3++;
                              if (flag6) {
                                 i4++;
                              }

                              if (WalkNetModel.LEFT[i15] != 0) {
                                 i5++;
                              }

                              if (txi2.ground && d9 > 0.05) {
                                 d += d9;
                                 i2++;
                              }
                           }

                           if (Math.abs(d7) > 0.5) {
                              list2.add(Math.abs(d7));
                           }
                        }
                     }
                  }
               }
            }
         }

         i++;
      }

      if (arg2 != null) {
         arg2.seconds = tzv2.n / 20.0F;
         arg2.meters = (float)d4;
         arg2.routes = set.size();
         arg2.speed = i2 == 0 ? 0.0F : (float)(d / i2 * 20.0);
         arg2.sprintShare = i3 == 0 ? 0.0F : (float)i4 / i3;
         arg2.strafeShare = i3 == 0 ? 0.0F : (float)i5 / i3;
         arg2.jumpsPerMin = tzv2.n == 0 ? 0.0F : (float)(i6 / (tzv2.n / 1200.0));
         arg2.turnMedian = (float)quantile(list2, 0.5);
         arg2.turnP99 = (float)quantile(list2, 0.99);
         arg2.pitchMean = tzv2.n == 0 ? 0.0F : (float)(d2 / tzv2.n);
         arg2.lateralMean = tzv2.n == 0 ? 0.0F : (float)(d3 / tzv2.n);
      }

      return tzv2;
   }

   public static WalkModel run(List<WalkTape> list, int i, int j, long l, boolean bl, TrainingProgress arg) {
      arg.phase = "data";
      WalkModel txs2 = new WalkModel();
      WalkTrainingSet tzv2 = build(list, arg, txs2.style);
      if (tzv2.n < 2400) {
         throw new TrainingAbortException("few");
      } else {
         Random random = new Random(l);
         boolean[] flags = new boolean[tzv2.n];
         HashMap<Integer, Boolean> map = new HashMap<>();

         for (int i2 = 0; i2 < tzv2.n; i2++) {
            flags[i2] = map.computeIfAbsent(tzv2.block[i2], integer -> random.nextDouble() < 0.15);
         }

         ArrayList<Integer> list4 = new ArrayList<>();
         ArrayList list2 = new ArrayList();

         for (int i3 = 0; i3 < tzv2.n; i3++) {
            (flags[i3] ? list2 : list4).add(i3);
         }

         if (list2.size() < 200 || list4.size() < 1000) {
            list2 = new ArrayList(list4);
         }

         NeuralNet tbx2 = new NeuralNet(featureCount, i, i, WalkNetModel.OUT);
         WalkNetModel txv2 = new WalkNetModel(tbx2);
         boolean[] flags2 = computeFeatureStats(tzv2, list4, txv2);
         tbx2.init(random, logPriors(tzv2, list4));

         for (int i4 = 0; i4 < featureCount; i4++) {
            if (flags2[i4]) {
               for (int i5 = 0; i5 < tbx2.h1; i5++) {
                  tbx2.p[i5 * featureCount + i4] = 0.0;
               }
            }
         }

         double[] ds13 = new double[tbx2.size()];
         double[] ds14 = new double[tbx2.size()];
         double[] ds = new double[tbx2.size()];
         double[] ds2 = (double[])tbx2.p.clone();
         double d = Double.POSITIVE_INFINITY;
         int i6 = 0;
         int i7 = 0;
         int[] is = list4.stream().mapToInt(Integer::intValue).toArray();
         int i8 = j * Math.max(1, (is.length + 128 - 1) / 128);
         double[] ds3 = new double[featureCount];
         double[] ds4 = new double[featureCount];
         double[] ds5 = new double[featureCount];
         double[] ds6 = new double[tbx2.h1];
         double[] ds7 = new double[tbx2.h2];
         double[] ds8 = new double[WalkNetModel.OUT];
         double[] ds9 = new double[WalkNetModel.OUT];
         double[] ds10 = new double[tbx2.h1];
         double[] ds11 = new double[tbx2.h2];
         double[] ds12 = new double[WalkNetModel.YAW.length];
         ArrayList list3 = new ArrayList();
         arg.epochs = j;

         for (int i9 = 0; i9 < j; i9++) {
            if (arg.cancel) {
               throw new TrainingAbortException("cancel");
            }

            arg.phase = "walk";
            arg.epoch = i9;
            shuffle(is, random);

            for (short s = 0; s < is.length; s += 128) {
               Arrays.fill(ds13, 0.0);
               int i10 = Math.min(is.length, s + 128);
               double d2 = 0.0;

               for (int i11 = s; i11 < i10; i11++) {
                  int i12 = is[i11];
                  copyFeatures(tzv2, i12, ds3);
                  int i13 = tzv2.move[i12];
                  int i14 = tzv2.yaw[i12];
                  if (bl && random.nextBoolean()) {
                     WalkFeatureEncoder.mirror(ds3, 0, ds4, 0);
                     System.arraycopy(ds4, 0, ds3, 0, featureCount);
                     i13 = WalkNetModel.MIRROR[i13];
                     i14 = WalkNetModel.YAW.length - 1 - i14;
                  }

                  if (random.nextDouble() < 0.2) {
                     ds3[WalkFeatureEncoder.I_VF] = 0.0;
                     ds3[WalkFeatureEncoder.I_VL] = 0.0;
                     ds3[WalkFeatureEncoder.I_HS] = 0.0;
                     ds3[WalkFeatureEncoder.I_SPRINT] = 0.0;
                  }

                  ds3[WalkFeatureEncoder.I_DYAW1] = ds3[WalkFeatureEncoder.I_DYAW1] + random.nextGaussian() * 0.04;
                  ds3[WalkFeatureEncoder.I_DYAW2] = ds3[WalkFeatureEncoder.I_DYAW2] + random.nextGaussian() * 0.04;
                  ds3[WalkFeatureEncoder.I_DPITCH1] = ds3[WalkFeatureEncoder.I_DPITCH1] + random.nextGaussian() * 0.04;
                  ds3[WalkFeatureEncoder.I_DPITCH2] = ds3[WalkFeatureEncoder.I_DPITCH2] + random.nextGaussian() * 0.04;
                  txv2.normalize(ds3, 0, ds5);
                  tbx2.forward(ds5, ds6, ds7, ds8);
                  d2++;
                  outputGradients(ds8, i13, tzv2.jump[i12], tzv2.sprint[i12], i14, tzv2.pitch[i12], ds9, ds12);
                  tbx2.backward(ds5, ds6, ds7, ds9, ds13, null, ds10, ds11);
               }

               if (!(d2 <= 0.0)) {
                  double d5 = 0.0;

                  for (int i15 = 0; i15 < ds13.length; i15++) {
                     ds13[i15] /= d2;
                     d5 += ds13[i15] * ds13[i15];
                  }

                  d5 = Math.sqrt(d5);
                  if (d5 > 5.0) {
                     for (int i16 = 0; i16 < ds13.length; i16++) {
                        ds13[i16] *= 5.0 / d5;
                     }
                  }

                  i7++;
                  double d6 = Math.min(1.0, i7 / 100.0);
                  double d3 = 0.5 * (1.0 + Math.cos(Math.PI * Math.min(1.0, (double)i7 / i8)));
                  adamStep(tbx2.p, ds13, ds14, ds, i7, (2.0E-4 + 0.0018 * d3) * d6);
               }
            }

            double d4 = evaluate(tzv2, list2, txv2, null, random, defaultSampleParams);
            list3.add((float)d4);
            arg.curve = toFloatArray(list3);
            if (d4 < d - 1.0E-4) {
               d = d4;
               System.arraycopy(tbx2.p, 0, ds2, 0, ds2.length);
               i6 = 0;
            } else if (i9 >= 6) {
               if (++i6 >= 5) {
                  break;
               }
            }
         }

         System.arraycopy(ds2, 0, tbx2.p, 0, ds2.length);
         arg.phase = "check";
         double[] ds15 = calibrateSampling(tzv2, list2, txv2, l);
         txs2.yawTemp = ds15[0];
         txs2.yawJitter = ds15[1];
         txs2.pitchTemp = ds15[2];
         txs2.pitchJitter = ds15[3];
         txs2.jumpThreshold = ds15[4];
         double[] ds16 = new double[8];
         evaluate(tzv2, list2, txv2, ds16, new Random(l ^ 25214903917L), ds15);
         txs2.net = txv2;
         txs2.samples = tzv2.n;
         txs2.valSamples = list2.size();
         txs2.keysAcc = ds16[0];
         txs2.keysBase = ds16[1];
         txs2.jumpAcc = ds16[2];
         txs2.sprintAcc = ds16[3];
         txs2.yawSim = ds16[4];
         txs2.pitchSim = ds16[5];
         txs2.yawCeil = ds16[6];
         txs2.modelJumps = ds16[7];
         txs2.created = System.currentTimeMillis();
         arg.phase = "finish";
         return txs2;
      }
   }

   private static double[] logPriors(WalkTrainingSet arg, List<Integer> list) {
      double[] ds = new double[WalkNetModel.OUT];
      double[] ds2 = new double[9];
      double[] ds3 = new double[WalkNetModel.YAW.length];
      double[] ds4 = new double[WalkNetModel.PITCH.length];
      double d = 0.0;
      double d2 = 0.0;

      for (int i : list) {
         ds2[arg.move[i]]++;
         ds3[arg.yaw[i]]++;
         ds4[arg.pitch[i]]++;
         if (arg.jump[i]) {
            d++;
         }

         if (arg.sprint[i]) {
            d2++;
         }
      }

      double d4 = Math.max(1, list.size());

      for (int i2 = 0; i2 < 9; i2++) {
         ds[i2] = Math.log((ds2[i2] + 1.0) / (d4 + 9.0));
      }

      for (int i3 = 0; i3 < ds3.length; i3++) {
         ds[11 + i3] = Math.log((ds3[i3] + 1.0) / (d4 + ds3.length));
      }

      for (int i4 = 0; i4 < ds4.length; i4++) {
         ds[WalkNetModel.PITCH0 + i4] = Math.log((ds4[i4] + 1.0) / (d4 + ds4.length));
      }

      double d5 = (d + 1.0) / (d4 + 2.0);
      double d3 = (d2 + 1.0) / (d4 + 2.0);
      ds[9] = Math.log(d5 / (1.0 - d5));
      ds[10] = Math.log(d3 / (1.0 - d3));
      return ds;
   }

   private static void outputGradients(double[] ds, int i, boolean bl, boolean bl2, int j, int k, double[] es, double[] fs) {
      Arrays.fill(es, 0.0);
      WalkNetModel.softmax(ds, 0, 9, 1.0, fs);

      for (int i2 = 0; i2 < 9; i2++) {
         es[i2] = fs[i2] - (i2 == i ? 1.0 : 0.0);
      }

      double d2 = WalkNetModel.sigmoid(ds[9]);
      es[9] = 0.6 * (bl ? 2.0 * (d2 - 1.0) : d2);
      double d = WalkNetModel.sigmoid(ds[10]);
      es[10] = 0.4 * (d - (bl2 ? 1.0 : 0.0));
      int i3 = WalkNetModel.YAW.length;
      WalkNetModel.softmax(ds, 11, i3, 1.0, fs);

      for (int i4 = 0; i4 < i3; i4++) {
         es[11 + i4] = 0.8 * (fs[i4] - (i4 == j ? 1.0 : 0.0));
      }

      int i6 = WalkNetModel.PITCH.length;
      WalkNetModel.softmax(ds, WalkNetModel.PITCH0, i6, 1.0, fs);

      for (int i5 = 0; i5 < i6; i5++) {
         es[WalkNetModel.PITCH0 + i5] = 0.5 * (fs[i5] - (i5 == k ? 1.0 : 0.0));
      }
   }

   private static double[] calibrateSampling(WalkTrainingSet arg, List<Integer> list, WalkNetModel arg2, long l) {
      NeuralNet tbx2 = arg2.net;
      int i = Math.min(list.size(), 6000);
      double[][] ds = new double[i][];
      double[] ds2 = new double[i];
      boolean[] flags = new boolean[i];
      double[] ds3 = new double[featureCount];
      double[] ds4 = new double[featureCount];
      double[] ds5 = new double[tbx2.h1];
      double[] ds6 = new double[tbx2.h2];
      double[] ds7 = new double[WalkNetModel.OUT];
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();
      int i2 = 0;

      for (int i3 = 0; i3 < i; i3++) {
         int i4 = (Integer)list.get(i3);
         copyFeatures(arg, i4, ds3);
         arg2.normalize(ds3, 0, ds4);
         tbx2.forward(ds4, ds5, ds6, ds7);
         ds[i3] = (double[])ds7.clone();
         ds2[i3] = WalkNetModel.sigmoid(ds7[9]);
         flags[i3] = arg.jump[i4];
         if (flags[i3]) {
            i2++;
         }

         list2.add((double)Math.abs(arg.dyaw[i4]));
         list3.add((double)Math.abs(arg.dpitch[i4]));
      }

      double[] ds8 = (double[])defaultSampleParams.clone();
      double[] ds9 = new double[WalkNetModel.YAW.length];

      for (int i5 = 0; i5 < 2; i5++) {
         float[] fs = i5 == 0 ? WalkNetModel.YAW : WalkNetModel.PITCH;
         int i6 = i5 == 0 ? 11 : WalkNetModel.PITCH0;
         double d = -1.0;

         for (double d2 : temperatures) {
            for (double d3 : jitters) {
               Random random = new Random(l ^ i5 * 131L + Math.round(d2 * 100.0) * 7L + Math.round(d3 * 100.0));
               ArrayList list4 = new ArrayList(i);

               for (int i8 = 0; i8 < i; i8++) {
                  list4.add(Math.abs(WalkNetModel.pick(fs, ds[i8], i6, d2, d3, ds9, random)));
               }

               double d7 = 1.0 - ks(i5 == 0 ? list2 : list3, list4);
               if (d7 > d + 1.0E-4) {
                  d = d7;
                  ds8[i5 * 2] = d2;
                  ds8[i5 * 2 + 1] = d3;
               }
            }
         }
      }

      if (i2 == 0) {
         ds8[4] = 0.5;
         return ds8;
      } else {
         double d4 = -1.0;

         for (double d5 = 0.05; d5 <= 0.8001; d5 += 0.025) {
            int i7 = 0;
            int i9 = 0;
            int i10 = 0;

            for (int i11 = 0; i11 < i; i11++) {
               boolean flag = ds2[i11] > d5;
               if (flag && flags[i11]) {
                  i7++;
               } else if (flag) {
                  i9++;
               } else if (flags[i11]) {
                  i10++;
               }
            }

            double d6 = 2.0 * i7 / Math.max(1, 2 * i7 + i9 + i10);
            if (d6 > d4 + 1.0E-6) {
               d4 = d6;
               ds8[4] = d5;
            }
         }

         return ds8;
      }
   }

   private static double evaluate(WalkTrainingSet arg, List<Integer> list, WalkNetModel arg2, double[] ds, Random random, double[] es) {
      NeuralNet tbx2 = arg2.net;
      double[] ds2 = new double[featureCount];
      double[] ds3 = new double[featureCount];
      double[] ds4 = new double[tbx2.h1];
      double[] ds5 = new double[tbx2.h2];
      double[] ds6 = new double[WalkNetModel.OUT];
      double[] ds7 = new double[9];
      double[] ds8 = new double[WalkNetModel.YAW.length];
      double[] ds9 = new double[WalkNetModel.PITCH.length];
      double d = 0.0;
      int i = 0;
      int[] is = new int[9];
      int i2 = 0;
      int i3 = 0;
      int i4 = 0;
      int i5 = 0;
      int i6 = 0;
      double d2 = es[4];
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();
      ArrayList list4 = new ArrayList();
      ArrayList list5 = new ArrayList();

      for (int i7 : list) {
         copyFeatures(arg, i7, ds2);
         arg2.normalize(ds2, 0, ds3);
         tbx2.forward(ds3, ds4, ds5, ds6);
         WalkNetModel.softmax(ds6, 0, 9, 1.0, ds7);
         int i8 = arg.move[i7];
         d -= Math.log(Math.max(1.0E-9, ds7[i8]));
         int i9 = 0;

         for (int i10 = 1; i10 < 9; i10++) {
            if (ds7[i10] > ds7[i9]) {
               i9 = i10;
            }
         }

         if (i9 == i8) {
            i++;
         }

         is[i8]++;
         double d4 = WalkNetModel.sigmoid(ds6[9]);
         d -= 0.6 * (arg.jump[i7] ? Math.log(Math.max(1.0E-9, d4)) : Math.log(Math.max(1.0E-9, 1.0 - d4)));
         boolean flag = d4 > d2;
         if (flag) {
            i6++;
         }

         if (flag && arg.jump[i7]) {
            i2++;
         } else if (flag) {
            i3++;
         } else if (arg.jump[i7]) {
            i4++;
         }

         double d3 = WalkNetModel.sigmoid(ds6[10]);
         d -= 0.4 * (arg.sprint[i7] ? Math.log(Math.max(1.0E-9, d3)) : Math.log(Math.max(1.0E-9, 1.0 - d3)));
         if (d3 > 0.5 == arg.sprint[i7]) {
            i5++;
         }

         WalkNetModel.softmax(ds6, 11, WalkNetModel.YAW.length, 1.0, ds8);
         d -= 0.8 * Math.log(Math.max(1.0E-9, ds8[arg.yaw[i7]]));
         WalkNetModel.softmax(ds6, WalkNetModel.PITCH0, WalkNetModel.PITCH.length, 1.0, ds9);
         d -= 0.5 * Math.log(Math.max(1.0E-9, ds9[arg.pitch[i7]]));
         if (ds != null) {
            list2.add((double)Math.abs(arg.dyaw[i7]));
            list3.add(Math.abs(WalkNetModel.pick(WalkNetModel.YAW, ds6, 11, es[0], es[1], ds8, random)));
            list4.add((double)Math.abs(arg.dpitch[i7]));
            list5.add(Math.abs(WalkNetModel.pick(WalkNetModel.PITCH, ds6, WalkNetModel.PITCH0, es[2], es[3], ds9, random)));
         }
      }

      int i12 = Math.max(1, list.size());
      if (ds != null) {
         int i13 = 0;

         for (int i11 : is) {
            i13 = Math.max(i13, i11);
         }

         ds[0] = 100.0 * i / i12;
         ds[1] = 100.0 * i13 / i12;
         ds[2] = i2 + i4 == 0 ? 100.0 : 200.0 * i2 / Math.max(1, 2 * i2 + i3 + i4);
         ds[3] = 100.0 * i5 / i12;
         ds[4] = 100.0 * (1.0 - ks(list2, list3));
         ds[5] = 100.0 * (1.0 - ks(list4, list5));
         ArrayList list6 = new ArrayList();
         ArrayList list7 = new ArrayList();

         for (int i14 = 0; i14 < list2.size(); i14++) {
            (i14 % 2 == 0 ? list6 : list7).add((Double)list2.get(i14));
         }

         ds[6] = 100.0 * (1.0 - ks(list6, list7));
         ds[7] = 100.0 * i6 / i12;
      }

      return d / i12;
   }

   static double ks(List<Double> list, List<Double> list2) {
      if (!list.isEmpty() && !list2.isEmpty()) {
         double[] ds = list.stream().mapToDouble(Double::doubleValue).sorted().toArray();
         double[] ds2 = list2.stream().mapToDouble(Double::doubleValue).sorted().toArray();
         int i = 0;
         int i2 = 0;

         double d;
         for (d = 0.0; i < ds.length && i2 < ds2.length; d = Math.max(d, Math.abs((double)i / ds.length - (double)i2 / ds2.length))) {
            double d2 = Math.min(ds[i], ds2[i2]);

            while (i < ds.length && ds[i] <= d2) {
               i++;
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

   private static boolean[] computeFeatureStats(WalkTrainingSet arg, List<Integer> list, WalkNetModel arg2) {
      double[] ds = new double[featureCount];
      double[] ds2 = new double[featureCount];

      for (int i : list) {
         for (int i2 = 0; i2 < featureCount; i2++) {
            double d = arg.x[i * featureCount + i2];
            ds[i2] += d;
            ds2[i2] += d * d;
         }
      }

      int i3 = Math.max(1, list.size());
      boolean[] flags = new boolean[featureCount];

      for (int i4 = 0; i4 < featureCount; i4++) {
         double d3 = ds[i4] / i3;
         double d2 = ds2[i4] / i3 - d3 * d3;
         flags[i4] = d2 < 1.0E-6;
         arg2.mu[i4] = d3;
         arg2.sd[i4] = flags[i4] ? 1.0 : Math.sqrt(Math.max(d2, 1.0E-4));
      }

      return flags;
   }

   private static void copyFeatures(WalkTrainingSet arg, int i, double[] ds) {
      for (int i2 = 0; i2 < featureCount; i2++) {
         ds[i2] = arg.x[i * featureCount + i2];
      }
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

   static double quantile(List<Double> list, double d) {
      if (list.isEmpty()) {
         return 0.0;
      } else {
         double[] ds = list.stream().mapToDouble(Double::doubleValue).sorted().toArray();
         int i = (int)Math.min((long)(ds.length - 1), Math.max(0L, Math.round(d * (ds.length - 1))));
         return ds[i];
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
