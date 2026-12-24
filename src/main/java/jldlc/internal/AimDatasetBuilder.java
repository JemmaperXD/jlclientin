package jldlc.internal;

import java.util.ArrayList;
import java.util.List;

public final class AimDatasetBuilder {
   public static final int MAXW = 60;
   public static final int GRACE = 8;
   public static final double FLICK = 20.0;
   private static final int szl = 6;
   private static final int szm = 6;
   private static final int szn = 2;
   public final List<AimSegment> segments = new ArrayList<>();
   public final List<double[]> aimPoints = new ArrayList<>();
   public final AimDatasetStats stats = new AimDatasetStats();
   public final List<float[]> chain = new ArrayList<>();
   public final List<Integer> reactions = new ArrayList<>();
   private double tickUnitMs;
   private int minSegmentTicks = 3;
   public static final double TRACK_RANGE = 6.0;
   public static final double TRACK_FOV = 75.0;
   private static final double szq = 20.0;
   public static final double REACT_FROM = 15.0;
   private static final int szr = 20;

   public static AimDatasetBuilder build(List<ReplayTape> list, boolean bl) {
      return build(list, bl, 3);
   }

   public static AimDatasetBuilder build(List<ReplayTape> list, boolean bl, int i) {
      AimDatasetBuilder szk2 = new AimDatasetBuilder();
      szk2.minSegmentTicks = Math.max(1, i);

      for (ReplayTape tmh2 : list) {
         szk2.extractTape(tmh2, bl);
      }

      return szk2;
   }

   public static AimDatasetBuilder track(List<ReplayTape> list, boolean bl) {
      AimDatasetBuilder szk2 = new AimDatasetBuilder();

      for (ReplayTape tmh2 : list) {
         szk2.extractTrack(tmh2, bl);
      }

      return szk2;
   }

   private void extractTrack(ReplayTape arg, boolean bl) {
      this.tickUnitMs = arg.unit;
      List list = arg.ticks;
      int i = list.size();
      if (i >= 10) {
         double[] ds = medianAimPoint(list);
         AimTargetWindow tbm2 = new AimTargetWindow();
         int[] is = new int[i];
         int i2 = 0;

         for (int i3 = 0; i3 < i; i3++) {
            TapeTick tme2 = (TapeTick)list.get(i3);
            if ((tme2.flags & 1) == 0) {
               is[i3] = 0;
               i2 = 0;
            } else {
               if (!isContinuous(list, i3)) {
                  i2 = 0;
               }

               int i4 = 0;
               double d = Double.MAX_VALUE;
               double d2 = Double.MAX_VALUE;

               for (int i6 = 0; i6 < tme2.count(); i6++) {
                  float[] fs = tme2.boxes;
                  if (AimAngleMath.aim(
                        tme2.eyeX,
                        tme2.eyeY,
                        tme2.eyeZ,
                        fs[i6 * 5],
                        fs[i6 * 5 + 1],
                        fs[i6 * 5 + 2],
                        fs[i6 * 5 + 3],
                        fs[i6 * 5 + 4],
                        0.0,
                        0.5,
                        tbm2
                     )
                     && !(tbm2.dist > 6.0)) {
                     double d3 = Math.hypot(AimAngleMath.wrap(tbm2.yaw - tme2.yaw), tbm2.pitch - tme2.pitch);
                     if (!(d3 > 75.0)) {
                        if (tme2.ids[i6] == i2) {
                           d2 = d3;
                        }

                        if (d3 < d) {
                           d = d3;
                           i4 = tme2.ids[i6];
                        }
                     }
                  }
               }

               if (i2 != 0 && d2 <= 75.0 && d2 <= d + 20.0) {
                  i4 = i2;
               }

               is[i3] = i4;
               i2 = i4;
            }
         }

         for (int i7 = 0; i7 < i; i7++) {
            if (is[i7] != 0 && (i7 == 0 || is[i7 - 1] != is[i7] || !isContinuous(list, i7))) {
               int i9 = reactionDelay(list, i7, is[i7]);
               if (i9 >= 0) {
                  this.reactions.add(i9);
               }
            }
         }

         int i8 = 0;

         while (i8 < i) {
            if (is[i8] == 0) {
               i8++;
            } else {
               int i10 = is[i8];
               int i11 = i8;

               while (i11 + 1 < i && is[i11 + 1] == i10 && isContinuous(list, i11 + 1)) {
                  i11++;
               }

               int i12 = i8;
               int i5 = 0;

               while (i5 < 6 && i12 - i5 - 1 >= 0 && isContinuous(list, i12 - i5) && ((TapeTick)list.get(i12 - i5 - 1)).indexOf(i10) >= 0) {
                  i5++;
               }

               if (i5 < 6) {
                  i12 += 6 - i5;
               }

               if (i11 - i12 >= 8) {
                  this.buildTrackedSegment(arg, i10, i12, i11, ds, bl);
               }

               i8 = i11 + 1;
            }
         }
      }
   }

   private static int reactionDelay(List<TapeTick> list, int i, int j) {
      AimTargetWindow tbm2 = new AimTargetWindow();
      int i2 = 0;

      while (i2 < 20) {
         int i3 = i + i2;
         int i4 = i3 + 1;
         if (i4 < list.size() && isContinuous(list, i4)) {
            TapeTick tme2 = (TapeTick)list.get(i3);
            int i5 = tme2.indexOf(j);
            float[] fs = tme2.boxes;
            if (i5 >= 0
               && AimAngleMath.aim(
                  tme2.eyeX,
                  tme2.eyeY,
                  tme2.eyeZ,
                  fs[i5 * 5],
                  fs[i5 * 5 + 1],
                  fs[i5 * 5 + 2],
                  fs[i5 * 5 + 3],
                  fs[i5 * 5 + 4],
                  0.0,
                  0.5,
                  tbm2
               )) {
               double d = AimAngleMath.wrap(tbm2.yaw - tme2.yaw);
               double d2 = tbm2.pitch - tme2.pitch;
               double d3 = Math.hypot(d, d2);
               if (i2 == 0 && d3 < 15.0) {
                  return -1;
               }

               TapeTick tme3 = (TapeTick)list.get(i4);
               double d4 = ((tme3.yaw - tme2.yaw) * d + (tme3.pitch - tme2.pitch) * d2) / Math.max(1.0E-6, d3);
               if (d4 > Math.max(1.0, 0.08 * d3)) {
                  return i2;
               }

               i2++;
               continue;
            }

            return -1;
         }

         return -1;
      }

      return -1;
   }

   private static double[] medianAimPoint(List<TapeTick> list) {
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();

      for (TapeTick tme2 : list) {
         if ((tme2.flags & 1) != 0 && tme2.hitId != 0) {
            list2.add(Math.abs((double)tme2.hitU));
            list3.add((double)tme2.hitV);
         }
      }

      return list2.size() < 5 ? new double[]{0.0, 0.62} : new double[]{0.0, AimModelTrainer.quantile(list3, 0.5)};
   }

   private void buildTrackedSegment(ReplayTape arg, int i, int j, int k, double[] ds, boolean bl) {
      List list = arg.ticks;
      ArrayList list2 = new ArrayList();

      for (int i2 = j; i2 <= k; i2++) {
         TapeTick tme2 = (TapeTick)list.get(i2);
         if (tme2.hitId == i) {
            list2.add(new HitSample(i2, i, (double)tme2.hitU, (double)tme2.hitV));
            this.stats.hits++;
         }
      }

      int i9 = j - 6;
      int i10 = k - i9 + 1;
      double[] ds2 = new double[i10];
      double[] ds3 = new double[i10];
      int i3 = 0;

      for (int i4 = 0; i4 < i10; i4++) {
         int i5 = i9 + i4;
         if (list2.isEmpty()) {
            ds2[i4] = ds[0];
            ds3[i4] = ds[1];
         } else {
            while (i3 < list2.size() - 1 && ((HitSample)list2.get(i3)).syy < i5) {
               i3++;
            }

            HitSample syx2 = (HitSample)list2.get(i3);
            HitSample syx3 = i3 > 0 ? (HitSample)list2.get(i3 - 1) : null;
            if (syx3 != null && i5 < syx2.syy) {
               double d = (double)(i5 - syx3.syy) / (syx2.syy - syx3.syy);
               ds2[i4] = syx3.sza + (syx2.sza - syx3.sza) * d;
               ds3[i4] = syx3.szb + (syx2.szb - syx3.szb) * d;
            } else {
               ds2[i4] = syx2.sza;
               ds3[i4] = syx2.szb;
            }
         }
      }

      int i11 = k - j;
      AimTargetWindow tbm2 = new AimTargetWindow();
      double[] ds6 = new double[i10];
      double[] ds7 = new double[i10];
      double[] ds8 = new double[i10];
      double[] ds4 = new double[i10];
      double[][] ds5 = new double[i10][];

      for (int i6 = 0; i6 < i10; i6++) {
         TapeTick tme3 = (TapeTick)list.get(i9 + i6);
         int i7 = tme3.indexOf(i);
         float[] fs = tme3.boxes;
         if (i7 < 0
            || !AimAngleMath.aim(
               tme3.eyeX,
               tme3.eyeY,
               tme3.eyeZ,
               fs[i7 * 5],
               fs[i7 * 5 + 1],
               fs[i7 * 5 + 2],
               fs[i7 * 5 + 3],
               fs[i7 * 5 + 4],
               ds2[i6],
               ds3[i6],
               tbm2
            )) {
            return;
         }

         ds6[i6] = tbm2.yaw;
         ds7[i6] = tbm2.pitch;
         ds8[i6] = AimAngleMath.wrap(tbm2.yaw - tme3.yaw);
         ds4[i6] = tbm2.pitch - tme3.pitch;
         ds5[i6] = new double[]{tbm2.halfYawWidth, tbm2.pitchHeight, tbm2.leftYawBound, tbm2.rightYawBound, tbm2.topPitchBound, tbm2.bottomPitchBound, tbm2.dist};
      }

      double[] ds9 = featureMatrix(list, i9, i11, ds2, ds3, ds6, ds7, ds8, ds4, ds5);

      for (int i12 = 0; i12 < list2.size(); i12++) {
         int i13 = i12 == 0 ? 0 : Math.min(65535, ((HitSample)list2.get(i12)).syy - ((HitSample)list2.get(i12 - 1)).syy);
         this.chain.add(new float[]{(float)((HitSample)list2.get(i12)).sza, (float)((HitSample)list2.get(i12)).szb, i13});
      }

      boolean[] flags = new boolean[i11 + 1];
      if (bl) {
         this.stats.overshoots = this.stats.overshoots + overshoots(ds9, i11, flags);
      }

      int[] is = new int[list2.size()];

      for (int i14 = 0; i14 < list2.size(); i14++) {
         is[i14] = ((HitSample)list2.get(i14)).syy - j;
      }

      this.tallyStats(ds9, i11, is, flags);
      int i15 = -1;

      for (int i8 = 0; i8 <= i11 + 1; i8++) {
         boolean flag = i8 <= i11 && !flags[i8];
         if (flag && i15 < 0) {
            i15 = i8;
         } else if (!flag && i15 >= 0) {
            this.addSegment(ds9, i15, i8 - 1, list2, is, 8);
            i15 = -1;
         }
      }
   }

   private static double[] featureMatrix(List<TapeTick> list, int i, int j, double[] ds, double[] es, double[] fs, double[] gs, double[] hs, double[] is, double[][] js) {
      byte b = 32;
      double[] ds2 = new double[(j + 1) * b];

      for (int i2 = 0; i2 <= j; i2++) {
         int i3 = i2 + 6;
         TapeTick tme2 = (TapeTick)list.get(i + i3);
         int i4 = i2 * b;
         ds2[i4 + 0] = hs[i3];
         ds2[i4 + 1] = is[i3];
         ds2[i4 + 2] = hs[i3 - 2];
         ds2[i4 + 3] = is[i3 - 2];
         ds2[i4 + 4] = hs[i3 - 4];
         ds2[i4 + 5] = is[i3 - 4];

         for (int i5 = 0; i5 < 4; i5++) {
            ds2[i4 + 6 + i5 * 2] = AimAngleMath.wrap(fs[i3 - i5] - fs[i3 - i5 - 1]);
            ds2[i4 + 7 + i5 * 2] = gs[i3 - i5] - gs[i3 - i5 - 1];
            TapeTick tme3 = (TapeTick)list.get(i + i3 - i5);
            TapeTick tme4 = (TapeTick)list.get(i + i3 - i5 - 1);
            ds2[i4 + 14 + i5 * 2] = tme3.yaw - tme4.yaw;
            ds2[i4 + 15 + i5 * 2] = tme3.pitch - tme4.pitch;
         }

         double[] ds3 = js[i3];
         ds2[i4 + 22] = ds3[0];
         ds2[i4 + 23] = ds3[1];
         ds2[i4 + 24] = ds[i3];
         ds2[i4 + 25] = es[i3];
         ds2[i4 + 26] = ds3[6];
         ds2[i4 + 27] = tme2.cooldown;
         ds2[i4 + 28] = ds3[2];
         ds2[i4 + 29] = ds3[3];
         ds2[i4 + 30] = ds3[4];
         ds2[i4 + 31] = ds3[5];
      }

      return ds2;
   }

   private static boolean isContinuous(List<TapeTick> list, int i) {
      if (i <= 0) {
         return false;
      } else {
         TapeTick tme2 = (TapeTick)list.get(i);
         TapeTick tme3 = (TapeTick)list.get(i - 1);
         if ((tme2.flags & 1) != 0 && (tme3.flags & 1) != 0 && (tme2.flags & 4) == 0) {
            double d = tme2.eyeX - tme3.eyeX;
            double d2 = tme2.eyeY - tme3.eyeY;
            double d3 = tme2.eyeZ - tme3.eyeZ;
            return Math.abs(tme2.yaw - tme3.yaw) <= 180.0 && d * d + d2 * d2 + d3 * d3 < 16.0;
         } else {
            return false;
         }
      }
   }

   private void extractTape(ReplayTape arg, boolean bl) {
      this.tickUnitMs = arg.unit;
      List list = arg.ticks;
      int i = list.size();
      if (i >= 10) {
         int[] is = new int[i];

         for (int i2 = 0; i2 < i; i2++) {
            is[i2] = isContinuous(list, i2) ? is[i2 - 1] : i2;
         }

         boolean[] flags2 = new boolean[i];
         int i3 = Integer.MAX_VALUE;

         for (int i4 = i - 1; i4 >= 0; i4--) {
            TapeTick tme2 = (TapeTick)list.get(i4);
            boolean flag = (tme2.flags & 1) != 0;
            if (flag && tme2.hitId != 0) {
               i3 = i4;
               this.stats.hits++;
            }

            int i5 = tme2.presses - (tme2.hitId != 0 ? 1 : 0);
            if (flag && i5 > 0 && tme2.hitId == 0) {
               boolean flag2 = i3 != Integer.MAX_VALUE && i3 - i4 <= 8 && is[i3] <= i4;
               if (!flag2) {
                  flags2[i4] = true;
                  this.stats.failures++;
               }
            }
         }

         ArrayList list2 = new ArrayList();
         int i8 = -1;
         int i9 = -1;
         HitSample syx3 = null;

         for (int i10 = 0; i10 < i; i10++) {
            if (flags2[i10]) {
               i9 = i10;
            }

            TapeTick tme3 = (TapeTick)list.get(i10);
            if ((tme3.flags & 1) != 0 && tme3.hitId != 0) {
               HitSample syx2 = new HitSample(i10, tme3.hitId, (double)tme3.hitU, (double)tme3.hitV);
               int i6 = Math.max(i10 - 60, is[i10] + 6);
               i6 = Math.max(i6, i9);
               if (syx3 != null && syx3.syz != syx2.syz) {
                  i6 = Math.max(i6, syx3.syy);
               }

               for (int i7 = i10; i7 >= Math.max(0, i6 - 6); i7--) {
                  if (((TapeTick)list.get(i7)).indexOf(syx2.syz) < 0) {
                     i6 = Math.max(i6, i7 + 1 + 6);
                     break;
                  }
               }

               boolean flag3 = !list2.isEmpty() && ((HitSample)list2.get(0)).syz == syx2.syz && i6 <= ((HitSample)list2.get(list2.size() - 1)).syy;
               if (!flag3) {
                  this.buildSegment(arg, list2, i8, bl);
                  list2 = new ArrayList();
                  i8 = i6;
               }

               if (i10 - i8 >= 1) {
                  list2.add(syx2);
               }

               syx3 = syx2;
            }
         }

         this.buildSegment(arg, list2, i8, bl);
      }
   }

   private void buildSegment(ReplayTape arg, List<HitSample> list, int i, boolean bl) {
      if (!list.isEmpty() && i >= 0) {
         int i2 = ((HitSample)list.get(list.size() - 1)).syy;
         int i3 = i2 - i;
         if (i3 >= this.minSegmentTicks) {
            List list2 = arg.ticks;
            int i4 = ((HitSample)list.get(0)).syz;
            int i5 = i - 6;
            int i6 = i2 - i5 + 1;
            double[] ds = new double[i6];
            double[] ds2 = new double[i6];
            int i7 = 0;

            for (int i8 = 0; i8 < i6; i8++) {
               int i9 = i5 + i8;

               while (i7 < list.size() - 1 && ((HitSample)list.get(i7)).syy < i9) {
                  i7++;
               }

               HitSample syx2 = (HitSample)list.get(i7);
               HitSample syx3 = i7 > 0 ? (HitSample)list.get(i7 - 1) : null;
               if (syx3 != null && i9 < syx2.syy) {
                  double d = (double)(i9 - syx3.syy) / (syx2.syy - syx3.syy);
                  ds[i8] = syx3.sza + (syx2.sza - syx3.sza) * d;
                  ds2[i8] = syx3.szb + (syx2.szb - syx3.szb) * d;
               } else {
                  ds[i8] = syx2.sza;
                  ds2[i8] = syx2.szb;
               }
            }

            AimTargetWindow tbm2 = new AimTargetWindow();
            double[] ds4 = new double[i6];
            double[] ds5 = new double[i6];
            double[] ds6 = new double[i6];
            double[] ds7 = new double[i6];
            double[][] ds3 = new double[i6][];

            for (int i10 = 0; i10 < i6; i10++) {
               TapeTick tme2 = (TapeTick)list2.get(i5 + i10);
               int i11 = tme2.indexOf(i4);
               if (i11 < 0) {
                  return;
               }

               float[] fs = tme2.boxes;
               if (!AimAngleMath.aim(
                  tme2.eyeX,
                  tme2.eyeY,
                  tme2.eyeZ,
                  fs[i11 * 5],
                  fs[i11 * 5 + 1],
                  fs[i11 * 5 + 2],
                  fs[i11 * 5 + 3],
                  fs[i11 * 5 + 4],
                  ds[i10],
                  ds2[i10],
                  tbm2
               )) {
                  return;
               }

               ds4[i10] = tbm2.yaw;
               ds5[i10] = tbm2.pitch;
               ds6[i10] = AimAngleMath.wrap(tbm2.yaw - tme2.yaw);
               ds7[i10] = tbm2.pitch - tme2.pitch;
               ds3[i10] = new double[]{tbm2.halfYawWidth, tbm2.pitchHeight, tbm2.leftYawBound, tbm2.rightYawBound, tbm2.topPitchBound, tbm2.bottomPitchBound, tbm2.dist};
            }

            double[] ds8 = featureMatrix(list2, i5, i3, ds, ds2, ds4, ds5, ds6, ds7, ds3);
            boolean[] flags = new boolean[i3 + 1];
            if (bl) {
               this.stats.overshoots = this.stats.overshoots + overshoots(ds8, i3, flags);
            }

            int[] is = new int[list.size()];

            for (int i13 = 0; i13 < list.size(); i13++) {
               is[i13] = ((HitSample)list.get(i13)).syy - i;
            }

            this.tallyStats(ds8, i3, is, flags);
            int i14 = -1;

            for (int i12 = 0; i12 <= i3 + 1; i12++) {
               boolean flag = i12 <= i3 && !flags[i12];
               if (flag && i14 < 0) {
                  i14 = i12;
               } else if (!flag && i14 >= 0) {
                  this.addSegment(ds8, i14, i12 - 1, list, is, this.minSegmentTicks);
                  i14 = -1;
               }
            }
         }
      }
   }

   private void addSegment(double[] ds, int i, int j, List<HitSample> list, int[] is, int k) {
      int i2 = j - i;
      if (i2 >= k) {
         byte b = 32;
         double[] ds2 = new double[(i2 + 1) * b];
         System.arraycopy(ds, i * b, ds2, 0, ds2.length);
         ArrayList list2 = new ArrayList();

         for (int i3 = 0; i3 < is.length; i3++) {
            int i4 = is[i3] - i;
            if (i4 >= 1 && i4 <= i2) {
               list2.add(i4);
               this.aimPoints.add(new double[]{((HitSample)list.get(i3)).sza, ((HitSample)list.get(i3)).szb});
            }
         }

         int[] is2 = new int[list2.size()];

         for (int i5 = 0; i5 < is2.length; i5++) {
            is2[i5] = (Integer)list2.get(i5);
         }

         this.segments.add(new AimSegment(i2, ds2, is2, false, this.tickUnitMs));
         this.stats.usedHits += is2.length;
         this.stats.steps += i2;
         this.stats.segments++;
      }
   }

   private void tallyStats(double[] ds, int i, int[] is, boolean[] bls) {
      byte b = 32;
      int i2 = 0;

      for (int i3 : is) {
         double d = 0.0;
         boolean flag = true;

         for (int i4 = i2; i4 < i3 && i4 <= i; i4++) {
            d = Math.max(d, Math.hypot(ds[i4 * b + 0], ds[i4 * b + 1]));
            flag &= !bls[i4];
         }

         if (flag && d >= 20.0) {
            this.stats.flicks++;
         }

         i2 = i3;
      }

      for (int i5 = 0; i5 < i; i5++) {
         if (!bls[i5]) {
            int i6 = i5 * b;
            double d2 = Math.hypot(ds[i6 + 0], ds[i6 + 1]);
            double d3 = Math.hypot(ds[i6 + b + 6], ds[i6 + b + 7]);
            if (d2 < 2.5 * ds[i6 + 22] + 1.0 && d3 > 0.4) {
               this.stats.tracking++;
            }

            if (Math.abs(ds[i6 + b + 15]) > 1.5) {
               this.stats.vertical++;
            }
         }
      }
   }

   static int overshoots(double[] ds, int i, boolean[] bls) {
      int i2 = 0;
      int i3 = 0;
      int i4 = 0;
      int i5 = 0;
      int i6 = 0;
      double d = 0.0;
      double d2 = 0.0;
      double d3 = 0.0;
      double d4 = 0.0;

      for (int i7 = 0; i7 <= i; i7++) {
         int i8 = i7 * 32;
         double d5 = ds[i8 + 22];
         double d6 = ds[i8 + 23];
         double d7 = -ds[i8 + 0];
         int i9 = d7 > ds[i8 + 29] + 0.25 * d5 ? 1 : (d7 < ds[i8 + 28] - 0.25 * d5 ? -1 : 0);
         double d8 = -ds[i8 + 1];
         int i10 = d8 > ds[i8 + 31] + 0.15 * d6 ? 1 : (d8 < ds[i8 + 30] - 0.15 * d6 ? -1 : 0);
         if (i7 > 0) {
            d += ds[i8 + 14];
            d2 += ds[i8 + 15];
            d3 += ds[i8 + 6];
            d4 += ds[i8 + 7];
         }

         boolean flag = false;
         if (i9 != 0) {
            if (i3 != 0 && i9 != i3 && d * i9 > 0.0 && d * i9 > -d3 * i9) {
               markRange(bls, i5 - 6, i7 + 2, i);
               flag = true;
            }

            i3 = i9;
            i5 = i7;
            d = 0.0;
            d3 = 0.0;
         }

         if (i10 != 0) {
            if (i4 != 0 && i10 != i4 && d2 * i10 > 0.0 && d2 * i10 > -d4 * i10) {
               markRange(bls, i6 - 6, i7 + 2, i);
               flag = true;
            }

            i4 = i10;
            i6 = i7;
            d2 = 0.0;
            d4 = 0.0;
         }

         if (flag) {
            i2++;
         }
      }

      return i2;
   }

   private static void markRange(boolean[] bls, int i, int j, int k) {
      for (int i2 = Math.max(0, i); i2 <= Math.min(k, j); i2++) {
         bls[i2] = true;
      }
   }

   static int overshootCount(double[] ds, int i) {
      return overshoots(ds, i, new boolean[i + 1]);
   }

   public void addMirrors() {
      int i = this.segments.size();

      for (int i2 = 0; i2 < i; i2++) {
         this.segments.add(this.segments.get(i2).mirror());
      }
   }
}
