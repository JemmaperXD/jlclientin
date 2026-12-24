package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class MineDataset {
   public static final int COVER = 40;
   public static final int MAX_TARGETS = 24;
   public static final int HORIZON = 40;
   public static final double REACT_FROM = 15.0;
   private static final int REACT_WINDOW_TICKS = 20;
   private static final double TICKS_PER_SECOND = 20.0;
   private static final double WEIGHT_MIN = 0.25;
   private static final double WEIGHT_MAX = 4.0;

   private MineDataset() {
   }

   public static List<TapeTrainingData> prepare(List<MineRecording> list, double d, TrainingProgress arg) {
      ArrayList list2 = new ArrayList();
      int[] is = new int[2];
      double d2 = 0.0;
      double d3 = 0.0;
      long l = 0L;

      for (MineRecording tvc2 : list) {
         TapeTrainingData tso2 = new TapeTrainingData(tvc2);
         int i = tvc2.ticks.size();

         for (int i2 = 0; i2 < i; i2++) {
            if (arg != null && arg.cancel) {
               throw new TrainingAbortException("cancel");
            }

            PlaystyleTick tuz2 = tvc2.ticks.get(i2);
            if ((tuz2.flags & 1) != 0 && tuz2.snap != null) {
               NearbyBlockCounter.reach(tvc2.snap(i2), tuz2.x, tuz2.y, tuz2.z, is);
               tso2.reach[i2] = is[0];
               tso2.reachDia[i2] = is[1];
            }
         }

         int i7 = i - 1;
         double d6 = 0.0;
         int i4 = 0;

         for (int i5 = i - 1; i5 >= 0; i5--) {
            PlaystyleTick tuz3 = tvc2.ticks.get(i5);
            if ((tuz3.flags & 1) == 0) {
               i7 = i5 - 1;
               d6 = 0.0;
               i4 = 0;
            } else {
               d6 += NearbyBlockCounter.value(tuz3.farm, tuz3.dia);
               i4++;
               int i6 = i5 + 40;
               if (i6 <= i7 && i4 > 40) {
                  PlaystyleTick tuz4 = tvc2.ticks.get(i6);
                  d6 -= NearbyBlockCounter.value(tuz4.farm, tuz4.dia);
                  i4--;
               }

               tso2.rate[i5] = d6 / i4;
               d2 += tso2.rate[i5];
               d3 += tso2.rate[i5] * tso2.rate[i5];
               l++;
               if ((tuz3.flags & 4) != 0) {
                  i7 = i5 - 1;
                  d6 = 0.0;
                  i4 = 0;
               }
            }
         }

         list2.add(tso2);
      }

      double d4 = l == 0L ? 0.0 : d2 / l;
      double d5 = l == 0L ? 1.0 : Math.sqrt(Math.max(1.0E-9, d3 / l - d4 * d4));

      for (TapeTrainingData tso3 : (Iterable<TapeTrainingData>)(list2)) {
         for (int i3 = 0; i3 < tso3.rate.length; i3++) {
            double d7 = (tso3.rate[i3] - d4) / d5;
            tso3.weight[i3] = d <= 0.0 ? 1.0 : Math.max(0.25, Math.min(4.0, Math.exp(d * d7)));
         }
      }

      return list2;
   }

   public static ChoiceTrainingStats events(List<TapeTrainingData> list, TrainingProgress arg) {
      ChoiceTrainingStats tsl2 = new ChoiceTrainingStats();

      for (TapeTrainingData tso2 : list) {
         MineRecording tvc2 = tso2.tape;

         for (TapeDecision tut2 : tvc2.decisions) {
            if (arg != null && arg.cancel) {
               throw new TrainingAbortException("cancel");
            }

            tsl2.decisions++;
            RecordedHit tuw2 = tvc2.hits.get(tut2.hit);
            if (tuw2.y < tut2.ctx.feetY) {
               tsl2.below++;
            } else {
               BlockGridSnapshot tvn2 = tut2.tick >= 0 && tut2.tick < tvc2.ticks.size() ? tvc2.snap(tut2.tick) : null;
               if (tvn2 == null) {
                  tsl2.unmatched++;
               } else {
                  MineCandidateGrid tpn2 = MineCandidateGrid.of(tvn2, tut2.ctx);
                  int i = tpn2.indexOf(tuw2.x, tuw2.y, tuw2.z);
                  if (i < 0) {
                     tsl2.unmatched++;
                  } else if (tpn2.n < 2) {
                     tsl2.single++;
                  } else {
                     ChoiceSample tqg2 = new ChoiceSample(tpn2.n, Arrays.copyOf(tpn2.f, tpn2.n * 32), i, tpn2.nearest(), tvc2, tut2.tick);
                     tqg2.weight = tso2.weight[tut2.tick];
                     tsl2.list.add(tqg2);
                  }
               }
            }
         }
      }

      return tsl2;
   }

   public static LegsTrainingBuffer legs(List<TapeTrainingData> list, TrainingProgress arg) {
      LegsTrainingBuffer trp2 = new LegsTrainingBuffer();
      double[] ds = new double[71];
      MinePlayerContext trg2 = new MinePlayerContext();
      int i = 0;

      for (TapeTrainingData tso2 : list) {
         MineRecording tvc2 = tso2.tape;
         List list2 = tvc2.hits;
         int i2 = 0;

         for (int i3 = 0; i3 < tvc2.ticks.size(); i3++) {
            if (arg != null && arg.cancel) {
               throw new TrainingAbortException("cancel");
            }

            PlaystyleTick tuz2 = tvc2.ticks.get(i3);

            while (i2 < list2.size() && ((RecordedHit)list2.get(i2)).tick <= i3) {
               i2++;
            }

            if ((tuz2.flags & 1) != 0 && tuz2.snap != null) {
               boolean flag = i2 < list2.size() && ((RecordedHit)list2.get(i2)).tick - i3 <= 40;
               if (tso2.reach[i3] != 0 || flag) {
                  trg2.px = tuz2.x;
                  trg2.pz = tuz2.z;
                  trg2.eyeY = tuz2.y;
                  trg2.py = tuz2.y - 1.62;
                  trg2.yaw = tuz2.yaw;
                  trg2.pitch = tuz2.pitch;
                  trg2.vx = tuz2.vx;
                  trg2.vy = tuz2.vy;
                  trg2.vz = tuz2.vz;
                  trg2.ground = (tuz2.flags & 2) != 0;
                  trg2.feetY = tuz2.feetY;
                  trg2.hasTarget = flag;
                  if (flag) {
                     RecordedHit tuw2 = (RecordedHit)list2.get(i2);
                     trg2.tx = tuw2.x;
                     trg2.ty = tuw2.y;
                     trg2.tz = tuw2.z;
                  }

                  MineWalkPolicyNet.features(tvc2.snap(i3), trg2, ds, 0);
                  trp2.add(ds, MineWalkPolicyNet.move(tuz2.keys), (tuz2.keys & 16) != 0, (tuz2.keys & 32) != 0, tso2.weight[i3], i * 100000 + i3 / 200);
               }
            }
         }

         i++;
      }

      return trp2;
   }

   public static List<ReplayTape> rotation(List<MineRecording> list) {
      ArrayList list2 = new ArrayList();

      for (MineRecording tvc2 : list) {
         int i = tvc2.ticks.size();
         if (i >= 20) {
            ReplayTape tmh2 = new ReplayTape();
            tmh2.created = tvc2.created;
            tmh2.unit = tvc2.unit;
            tmh2.source = 2;
            List list3 = tvc2.hits;
            int[] is = new int[i];
            Arrays.fill(is, -1);

            for (int i2 = 0; i2 < list3.size(); i2++) {
               int i3 = ((RecordedHit)list3.get(i2)).tick;
               if (i3 >= 0 && i3 < i && is[i3] < 0) {
                  is[i3] = i2;
               }
            }

            int i6 = 0;

            for (int i7 = 0; i7 < i; i7++) {
               PlaystyleTick tuz2 = tvc2.ticks.get(i7);
               TapeTick tme2 = new TapeTick();
               boolean flag = (tuz2.flags & 1) != 0;
               tme2.flags = (flag ? 1 : 0) | ((tuz2.flags & 2) != 0 ? 2 : 0) | ((tuz2.flags & 4) != 0 ? 4 : 0);
               tme2.yaw = tuz2.yaw;
               tme2.pitch = tuz2.pitch;
               tme2.eyeX = tuz2.x;
               tme2.eyeY = tuz2.y;
               tme2.eyeZ = tuz2.z;
               tme2.cooldown = 1.0F;

               while (i6 < list3.size() && ((RecordedHit)list3.get(i6)).tick < i7 - 1) {
                  i6++;
               }

               int i4 = 0;

               for (int i5 = i6; i5 < list3.size() && i4 < 24 && ((RecordedHit)list3.get(i5)).tick <= i7 + 40; i5++) {
                  i4++;
               }

               tme2.ids = new int[i4];
               tme2.boxes = new float[i4 * 5];

               for (int i8 = 0; i8 < i4; i8++) {
                  RecordedHit tuw2 = (RecordedHit)list3.get(i6 + i8);
                  tme2.ids[i8] = i6 + i8 + 1;
                  tme2.boxes[i8 * 5] = tuw2.x + 0.5F;
                  tme2.boxes[i8 * 5 + 1] = tuw2.y;
                  tme2.boxes[i8 * 5 + 2] = tuw2.z + 0.5F;
                  tme2.boxes[i8 * 5 + 3] = 0.5F;
                  tme2.boxes[i8 * 5 + 4] = 1.0F;
               }

               int i9 = is[i7];
               if (i9 >= 0 && flag) {
                  RecordedHit tuw3 = (RecordedHit)list3.get(i9);
                  tme2.hitId = i9 + 1;
                  tme2.hitU = (float)AimAngleMath.hitU(tuz2.x, tuz2.z, tuw3.x + 0.5, tuw3.z + 0.5, 0.5, tuw3.px, tuw3.pz);
                  tme2.hitV = (float)AimAngleMath.hitV(tuw3.y, 1.0, tuw3.py);
                  tme2.presses = 1;
               }

               tmh2.ticks.add(tme2);
            }

            list2.add(tmh2);
         }
      }

      return list2;
   }

   private static boolean isSmoothStep(MineRecording arg, int i) {
      if (i > 0 && i < arg.ticks.size()) {
         PlaystyleTick tuz2 = arg.ticks.get(i);
         PlaystyleTick tuz3 = arg.ticks.get(i - 1);
         if ((tuz2.flags & 1) != 0 && (tuz3.flags & 1) != 0 && (tuz2.flags & 4) == 0) {
            double d = tuz2.x - tuz3.x;
            double d2 = tuz2.y - tuz3.y;
            double d3 = tuz2.z - tuz3.z;
            return Math.abs(tuz2.yaw - tuz3.yaw) <= 180.0 && d * d + d2 * d2 + d3 * d3 < 16.0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static List<Integer> reactions(List<MineRecording> list) {
      ArrayList list2 = new ArrayList();

      for (MineRecording tvc2 : list) {
         for (int i = 1; i < tvc2.hits.size(); i++) {
            RecordedHit tuw2 = tvc2.hits.get(i - 1);
            RecordedHit tuw3 = tvc2.hits.get(i);
            if (tuw3.tick - tuw2.tick <= 40 && tuw3.tick > tuw2.tick) {
               int i2 = reactionTicks(tvc2, tuw2.tick, tuw3);
               if (i2 >= 0) {
                  list2.add(i2);
               }
            }
         }
      }

      return list2;
   }

   private static double angleToHit(PlaystyleTick arg, RecordedHit arg2) {
      double d = arg2.px - arg.x;
      double d2 = arg2.py - arg.y;
      double d3 = arg2.pz - arg.z;
      return Math.hypot(AimAngleMath.wrap(AimAngleMath.yawTo(d, d3) - arg.yaw), AimAngleMath.pitchTo(d2, Math.sqrt(d * d + d3 * d3)) - arg.pitch);
   }

   private static int reactionTicks(MineRecording arg, int i, RecordedHit arg2) {
      for (int i2 = 0; i2 < 20; i2++) {
         int i3 = i + i2;
         int i4 = i3 + 1;
         if (i4 > arg2.tick || !isSmoothStep(arg, i4)) {
            return -1;
         }

         PlaystyleTick tuz2 = arg.ticks.get(i3);
         double d = arg2.px - tuz2.x;
         double d2 = arg2.py - tuz2.y;
         double d3 = arg2.pz - tuz2.z;
         double d4 = AimAngleMath.wrap(AimAngleMath.yawTo(d, d3) - tuz2.yaw);
         double d5 = AimAngleMath.pitchTo(d2, Math.sqrt(d * d + d3 * d3)) - tuz2.pitch;
         double d6 = Math.hypot(d4, d5);
         if (i2 == 0 && d6 < 15.0) {
            return -1;
         }

         PlaystyleTick tuz3 = arg.ticks.get(i4);
         double d7 = ((tuz3.yaw - tuz2.yaw) * d4 + (tuz3.pitch - tuz2.pitch) * d5) / Math.max(1.0E-6, d6);
         if (d7 > Math.max(1.0, 0.08 * d6)) {
            return i2;
         }
      }

      return -1;
   }

   public static PlaystyleStats style(List<TapeTrainingData> list, List<Integer> list2) {
      PlaystyleStats tvq2 = new PlaystyleStats();
      int i = 0;
      int i2 = 0;
      int i3 = 0;
      int i4 = 0;
      int i5 = 0;
      int i6 = 0;
      long l = 0L;
      int i7 = 0;
      double d = 0.0;
      long l2 = 0L;
      ArrayList list3 = new ArrayList();
      ArrayList list4 = new ArrayList();
      ArrayList list5 = new ArrayList();

      for (TapeTrainingData tso2 : list) {
         MineRecording tvc2 = tso2.tape;

         for (int i8 = 0; i8 < tvc2.ticks.size(); i8++) {
            PlaystyleTick tuz2 = tvc2.ticks.get(i8);
            if ((tuz2.flags & 1) != 0) {
               i++;
               l += tuz2.farm;
               if (tso2.reach[i8] >= 8) {
                  i7++;
                  d += NearbyBlockCounter.value(tuz2.farm, tuz2.dia);
                  l2 += tuz2.dia;
               }

               if (Math.hypot(tuz2.vx, tuz2.vz) > 0.08) {
                  i2++;
                  if ((tuz2.flags & 8) != 0) {
                     i3++;
                  }
               }

               if (isSmoothStep(tvc2, i8)) {
                  PlaystyleTick tuz3 = tvc2.ticks.get(i8 - 1);
                  double d2 = Math.hypot(AimAngleMath.wrap(tuz2.yaw - tuz3.yaw), tuz2.pitch - tuz3.pitch);
                  list3.add(d2);
                  if (d2 > 3.0) {
                     list4.add(d2);
                  }
               }
            }
         }

         for (int i10 = 0; i10 < tvc2.hits.size(); i10++) {
            RecordedHit tuw2 = tvc2.hits.get(i10);
            if (tuw2.tick >= 0 && tuw2.tick < tvc2.ticks.size()) {
               i4++;
               PlaystyleTick tuz6 = tvc2.ticks.get(tuw2.tick);
               if (Math.hypot(tuz6.vx, tuz6.vz) > 0.06) {
                  i5++;
               }

               if (MineBlockCodes.target(tuw2.cell)) {
                  i6++;
               }

               int i12 = i10 > 0 ? Math.max(tvc2.hits.get(i10 - 1).tick, tuw2.tick - 40) : tuw2.tick - 40;

               for (int i9 = Math.max(1, i12); i9 < tuw2.tick; i9++) {
                  if (isSmoothStep(tvc2, i9 + 1) && !(angleToHit(tvc2.ticks.get(i9), tuw2) < 20.0)) {
                     PlaystyleTick tuz4 = tvc2.ticks.get(i9);
                     PlaystyleTick tuz5 = tvc2.ticks.get(i9 + 1);
                     list5.add(Math.hypot(AimAngleMath.wrap(tuz5.yaw - tuz4.yaw), tuz5.pitch - tuz4.pitch));
                  }
               }
            }
         }
      }

      double d3 = i / 1200.0;
      tvq2.sprintShare = i2 == 0 ? 0.0F : (float)i3 / i2;
      tvq2.walkBreakShare = i4 == 0 ? 0.0F : (float)i5 / i4;
      tvq2.turnCap = list3.size() < 200 ? 0.0F : (float)Math.max(20.0, quantile(list3, 0.999));
      tvq2.turnRate = list5.size() >= 50
         ? (float)Math.max(6.0, quantile(list5, 0.5))
         : (list4.size() >= 50 ? (float)Math.max(6.0, quantile(list4, 0.75)) : 18.0F);
      tvq2.blocksPerMin = d3 <= 0.0 ? 0.0F : (float)(i4 / d3);
      tvq2.oresPerMin = d3 <= 0.0 ? 0.0F : (float)(i6 / d3);
      tvq2.farmPerMin = d3 <= 0.0 ? 0.0F : (float)(l / d3);
      tvq2.activeRate = i7 == 0 ? 0.0F : (float)(d / i7 * 1200.0);
      tvq2.activeDia = i7 == 0 ? 0.0F : (float)((double)l2 / i7 * 1200.0);
      tvq2.workShare = i == 0 ? 0.0F : (float)i7 / i;
      tvq2.seconds = i / 20.0F;
      tvq2.hits = i4;
      ArrayList list6 = new ArrayList();

      for (int i11 : list2) {
         if (i11 > 0) {
            list6.add((double)i11);
         }
      }

      tvq2.reactionMs = list6.isEmpty() ? 0 : (int)Math.round(quantile(list6, 0.5) * 50.0);
      return tvq2;
   }

   static double quantile(List<Double> list, double d) {
      if (list.isEmpty()) {
         return 0.0;
      } else {
         ArrayList list2 = new ArrayList(list);
         Collections.sort(list2);
         int i = (int)Math.min((long)(list2.size() - 1), Math.max(0L, Math.round(d * (list2.size() - 1))));
         return (Double)list2.get(i);
      }
   }
}
