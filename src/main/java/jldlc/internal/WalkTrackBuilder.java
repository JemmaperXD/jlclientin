package jldlc.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class WalkTrackBuilder {
   private static final AtomicLong idCounter = new AtomicLong();
   private static final double STEP_LEN = 0.25;
   private static final double CLEARANCE = 0.32;
   private static final byte psj = 0;
   public final long id = idCounter.incrementAndGet();
   public final List<BlockPos> nodes;
   public final WalkTrack track;
   public final int[] nodeAt;
   public final BlockPos goal;
   public final boolean direct;

   private WalkTrackBuilder(List<BlockPos> list, WalkTrack arg, int[] is, BlockPos arg2, boolean bl) {
      this.nodes = list;
      this.track = arg;
      this.nodeAt = is;
      this.goal = arg2;
      this.direct = bl;
   }

   public Vec3 end() {
      int i = this.track.n - 1;
      return new Vec3(this.track.x[i], this.track.y[i], this.track.z[i]);
   }

   public int nodeIndex(int i) {
      return this.nodes.isEmpty() ? 0 : this.nodeAt[Math.max(0, Math.min(this.nodeAt.length - 1, i))];
   }

   public static WalkTrackBuilder of(Level arg, Entity arg2, Vec3 arg3, List<BlockPos> list, BlockPos arg4, RouteStyle arg5, WalkConstraints arg6, Random random) {
      if (list != null && !list.isEmpty() && arg != null) {
         RoutePointBuilder prw2 = new RoutePointBuilder(arg, arg2, arg6);
         ArrayList list2 = new ArrayList();
         list2.add(new double[]{arg3.x, groundY(arg, arg3), arg3.z});

         for (BlockPos pos : list) {
            list2.add(new double[]{pos.getX() + 0.5, WalkPathfinder.getStandY(arg, pos), pos.getZ() + 0.5});
         }

         ArrayList list4 = new ArrayList();
         ArrayList list5 = new ArrayList();
         ArrayList list3 = new ArrayList();
         list3.add((double[])list2.get(0));

         for (int i = 0; i + 1 < list2.size(); i++) {
            double[] ds = (double[])list2.get(i);
            double[] ds2 = (double[])list2.get(i + 1);
            double d = ds2[1] - ds[1];
            boolean flag = WalkProbe.water(arg, ds[0], ds[1], ds[2]) || WalkProbe.water(arg, ds2[0], ds2[1], ds2[2]);
            int i2 = flag ? 0 : (d > 0.601 ? 1 : (d < -0.601 ? 2 : 0));
            if (i2 == 0) {
               list3.add(ds2);
            } else {
               list4.add(list3);
               list5.add(Byte.valueOf((byte)i2));
               list3 = new ArrayList();
               list3.add(ds2);
            }
         }

         list4.add(list3);

         for (int i3 = 0; i3 < list4.size(); i3++) {
            List list6 = (List)list4.get(i3);
            List list7 = simplify(prw2, list6, arg5.wide);
            List list8 = roundCorners(prw2, list7, arg5.radius, random);
            resampleWobble(prw2, list8, arg5.wobble, random);
            if (i3 < list5.size()) {
               double[] ds3 = (double[])list6.get(list6.size() - 1);
               double[] ds4 = (double[])((List)list4.get(i3 + 1)).get(0);
               if (list7.size() > 0) {
                  ds3 = new double[]{prw2.xs.get(prw2.xs.size() - 1), prw2.ys.get(prw2.ys.size() - 1), prw2.zs.get(prw2.zs.size() - 1)};
               }

               addTransition(prw2, ds3, ds4, (Byte)list5.get(i3));
            }
         }

         return buildTrack(prw2, list, arg4, false);
      } else {
         return null;
      }
   }

   public static WalkTrackBuilder direct(Level arg, Entity arg2, Vec3 arg3, Vec3 arg4) {
      if (arg == null) {
         return null;
      } else {
         RoutePointBuilder prw2 = new RoutePointBuilder(arg, arg2, new WalkConstraints());
         double d = arg4.x - arg3.x;
         double d2 = arg4.z - arg3.z;
         double d3 = Math.hypot(d, d2);
         double d4 = groundY(arg, arg3);
         prw2.add(arg3.x, d4, arg3.z, (byte)0);
         int i = Math.max(1, (int)Math.ceil(d3 / 0.25));
         double d5 = d4;

         for (int i2 = 1; i2 <= i; i2++) {
            double d6 = (double)i2 / i;
            double d7 = arg3.x + d * d6;
            double d8 = arg3.z + d2 * d6;
            double d9 = WalkProbe.standAt(arg, d7, d5 + 0.6 + 0.65, d8, 2.5);
            byte b = 0;
            if (Double.isNaN(d9)) {
               d9 = d5;
            } else if (d9 - d5 > 0.601) {
               b = 1;
            } else if (d5 - d9 > 0.601) {
               b = 2;
            }

            if (WalkProbe.water(arg, d7, d9, d8)) {
               b = (byte)(b | 4);
            }

            prw2.add(d7, d9, d8, b);
            d5 = d9;
         }

         return buildTrack(prw2, List.of(), BlockPos.containing(arg4), true);
      }
   }

   private static double groundY(Level arg, Vec3 arg2) {
      double d = WalkProbe.standAt(arg, arg2.x, arg2.y + 0.01, arg2.z, 3.0);
      return Double.isNaN(d) ? arg2.y : d;
   }

   private static List<double[]> simplify(RoutePointBuilder arg, List<double[]> list, double d) {
      ArrayList list2 = new ArrayList();
      if (list.isEmpty()) {
         return list2;
      } else {
         list2.add((double[])list.get(0));
         int i = 0;
         int i2 = list.size() - 1;

         while (i < i2) {
            int i3 = i + 1;
            boolean flag = false;

            for (double d2 : new double[]{d, 0.32}) {
               for (int i4 = Math.min(i2, i + 22); i4 > i + 1; i4--) {
                  if (arg.clear((double[])list.get(i), (double[])list.get(i4), d2)) {
                     i3 = i4;
                     flag = true;
                     break;
                  }
               }

               if (flag) {
                  break;
               }
            }

            list2.add((double[])list.get(i3));
            i = i3;
         }

         return list2;
      }
   }

   private static List<double[]> roundCorners(RoutePointBuilder arg, List<double[]> list, double d, Random random) {
      if (list.size() < 3) {
         return list;
      } else {
         ArrayList list2 = new ArrayList();
         list2.add((double[])list.get(0));
         double[] ds = (double[])list.get(0);

         for (int i = 1; i + 1 < list.size(); i++) {
            double[] ds2 = (double[])list.get(i);
            double[] ds3 = (double[])list.get(i + 1);
            double d2 = ds2[0] - ds[0];
            double d3 = ds2[2] - ds[2];
            double d4 = ds3[0] - ds2[0];
            double d5 = ds3[2] - ds2[2];
            double d6 = Math.hypot(d2, d3);
            double d7 = Math.hypot(d4, d5);
            if (!(d6 < 0.001) && !(d7 < 0.001)) {
               d2 /= d6;
               d3 /= d6;
               d4 /= d7;
               d5 /= d7;
               double d8 = Math.max(-1.0, Math.min(1.0, d2 * d4 + d3 * d5));
               double d9 = Math.acos(d8);
               if (d9 < 0.14) {
                  list2.add(ds2);
                  ds = ds2;
               } else {
                  double d10 = d * (0.75 + random.nextDouble() * 0.5);
                  double d11 = Math.min(Math.min(d6 * 0.48, d7 * 0.48), Math.min(3.2, d10 * Math.tan(d9 * 0.5)));
                  boolean flag = false;

                  for (int i2 = 0; i2 < 4 && d11 > 0.2; i2++) {
                     double[] ds4 = new double[]{ds2[0] - d2 * d11, ds2[1], ds2[2] - d3 * d11};
                     double[] ds5 = new double[]{ds2[0] + d4 * d11, ds2[1], ds2[2] + d5 * d11};
                     int i3 = Math.max(3, (int)Math.ceil(d11 * 2.0 * d9 / 0.5));
                     ArrayList list3 = new ArrayList();
                     list3.add(ds4);
                     double d12 = ds2[1];
                     boolean flag2 = true;

                     for (int i4 = 1; i4 <= i3; i4++) {
                        double d13 = (double)i4 / i3;
                        double d14 = (1.0 - d13) * (1.0 - d13);
                        double d15 = 2.0 * d13 * (1.0 - d13);
                        double d16 = d13 * d13;
                        double d17 = d14 * ds4[0] + d15 * ds2[0] + d16 * ds5[0];
                        double d18 = d14 * ds4[2] + d15 * ds2[2] + d16 * ds5[2];
                        double[] ds6 = new double[]{d17, d12, d18};
                        if (!arg.clear((double[])list3.get(list3.size() - 1), ds6, 0.32)) {
                           flag2 = false;
                           break;
                        }

                        double d19 = WalkProbe.standAt(arg.world, d17, d12, d18, 0.6);
                        ds6[1] = Double.isNaN(d19) ? d12 : d19;
                        d12 = ds6[1];
                        list3.add(ds6);
                     }

                     if (flag2) {
                        list2.addAll(list3);
                        ds = (double[])list3.get(list3.size() - 1);
                        flag = true;
                        break;
                     }

                     d11 *= 0.55;
                  }

                  if (!flag) {
                     list2.add(ds2);
                     ds = ds2;
                  }
               }
            } else {
               list2.add(ds2);
               ds = ds2;
            }
         }

         list2.add((double[])list.get(list.size() - 1));
         return list2;
      }
   }

   private static void resampleWobble(RoutePointBuilder arg, List<double[]> list, double d, Random random) {
      ArrayList list2 = new ArrayList();
      list2.add((double[])list.get(0));

      for (int i = 0; i + 1 < list.size(); i++) {
         double[] ds = (double[])list.get(i);
         double[] ds2 = (double[])list.get(i + 1);
         double d2 = Math.hypot(ds2[0] - ds[0], ds2[2] - ds[2]);
         int i2 = Math.max(1, (int)Math.ceil(d2 / 0.25));
         double d4 = ds[1];

         for (int i4 = 1; i4 <= i2; i4++) {
            double d5 = (double)i4 / i2;
            double d7 = ds[0] + (ds2[0] - ds[0]) * d5;
            double d9 = ds[2] + (ds2[2] - ds[2]) * d5;
            double d10 = WalkProbe.standAt(arg.world, d7, d4, d9, 0.6);
            if (Double.isNaN(d10)) {
               d10 = ds[1] + (ds2[1] - ds[1]) * d5;
            }

            list2.add(new double[]{d7, d10, d9});
            d4 = d10;
         }
      }

      int i8 = list2.size();
      double[] ds4 = new double[i8];
      if (d > 0.01 && i8 > 12) {
         double d13 = (i8 - 1) * 0.25;
         double d3 = d * (0.6 + random.nextDouble() * 0.8);
         double d14 = 7.0 + random.nextDouble() * 6.0;
         double d15 = 3.5 + random.nextDouble() * 2.5;
         double d6 = random.nextDouble() * Math.PI * 2.0;
         double d8 = random.nextDouble() * Math.PI * 2.0;
         double[] ds3 = new double[i8];
         Arrays.fill(ds3, 1.0);

         for (int i11 = 0; i11 < i8; i11++) {
            double d11 = i11 * 0.25;
            double d12 = Math.min(1.0, Math.min(d11 / 2.0, (d13 - d11) / 2.0));
            ds4[i11] = d3
               * Math.max(0.0, d12)
               * (0.65 * Math.sin((Math.PI * 2) * d11 / d14 + d6) + 0.35 * Math.sin((Math.PI * 2) * d11 / d15 + d8));
         }

         for (int i12 = 1; i12 + 1 < i8; i12++) {
            double[] ds8 = lateralPoint(list2, i12, ds4[i12]);
            if (ds8 == null || !arg.fits(ds8[0], ds8[1], ds8[2])) {
               for (int i5 = Math.max(0, i12 - 5); i5 <= Math.min(i8 - 1, i12 + 5); i5++) {
                  ds3[i5] = 0.0;
               }
            }
         }

         double[] ds7 = new double[i8];

         for (int i13 = 0; i13 < i8; i13++) {
            double d16 = 0.0;
            int i6 = 0;

            for (int i7 = Math.max(0, i13 - 3); i7 <= Math.min(i8 - 1, i13 + 3); i7++) {
               d16 += ds3[i7];
               i6++;
            }

            ds7[i13] = ds3[i13] == 0.0 ? 0.0 : d16 / i6;
         }

         for (int i14 = 0; i14 < i8; i14++) {
            ds4[i14] *= ds7[i14];
         }
      }

      ArrayList list3 = new ArrayList(i8);

      for (int i9 = 0; i9 < i8; i9++) {
         double[] ds5 = i9 != 0 && i9 != i8 - 1 ? lateralPoint(list2, i9, ds4[i9]) : (double[])list2.get(i9);
         list3.add(ds5 == null ? (double[])list2.get(i9) : ds5);
      }

      boolean flag = true;

      for (int i10 = 1; i10 < i8 && flag; i10++) {
         if (ds4[i10] != 0.0 || ds4[i10 - 1] != 0.0) {
            flag = arg.clear((double[])list3.get(i10 - 1), (double[])list3.get(i10), 0.32);
         }
      }

      for (double[] ds6 : (Iterable<double[]>)(flag ? list3 : list2)) {
         int i3 = WalkProbe.water(arg.world, ds6[0], ds6[1], ds6[2]) ? 4 : 0;
         arg.add(ds6[0], ds6[1], ds6[2], (byte)i3);
      }
   }

   private static double[] lateralPoint(List<double[]> list, int i, double d) {
      if (d == 0.0) {
         return (double[])list.get(i);
      } else {
         double[] ds = (double[])list.get(Math.max(0, i - 1));
         double[] ds2 = (double[])list.get(Math.min(list.size() - 1, i + 1));
         double d2 = ds2[0] - ds[0];
         double d3 = ds2[2] - ds[2];
         double d4 = Math.hypot(d2, d3);
         if (d4 < 1.0E-4) {
            return null;
         } else {
            double d5 = -d3 / d4;
            double d6 = d2 / d4;
            double[] ds3 = (double[])list.get(i);
            return new double[]{ds3[0] + d5 * d, ds3[1], ds3[2] + d6 * d};
         }
      }
   }

   private static void addTransition(RoutePointBuilder arg, double[] ds, double[] es, byte b) {
      double d = es[0] - ds[0];
      double d2 = es[2] - ds[2];
      double d3 = Math.hypot(d, d2);
      int i = Math.max(2, (int)Math.ceil(d3 / 0.25));
      boolean flag = false;

      for (int i2 = 1; i2 <= i; i2++) {
         double d4 = (double)i2 / i;
         double d5 = ds[0] + d * d4;
         double d6 = ds[2] + d2 * d4;
         double d7;
         if (b == 1) {
            double d8 = WalkProbe.standAt(arg.world, d5, es[1], d6, 0.4);
            d7 = !Double.isNaN(d8) && d8 > ds[1] + 0.6 ? d8 : ds[1];
         } else {
            double d9 = WalkProbe.standAt(arg.world, d5, ds[1], d6, 0.4);
            d7 = !Double.isNaN(d9) ? d9 : es[1];
         }

         if (i2 == i) {
            d7 = es[1];
         }

         byte b2 = 0;
         boolean flag2 = b == 1 ? d7 > ds[1] + 0.6 : d7 < ds[1] - 0.6;
         if (flag2) {
            b2 = b;
            flag = true;
         } else if (!flag && i2 == i) {
            b2 = b;
         }

         arg.add(d5, d7, d6, b2);
      }
   }

   private static WalkTrackBuilder buildTrack(RoutePointBuilder arg, List<BlockPos> list, BlockPos arg2, boolean bl) {
      int i = arg.xs.size();
      if (i < 2) {
         return null;
      } else {
         float[] fs2 = new float[i];
         float[] fs3 = new float[i];
         float[] fs4 = new float[i];
         byte[] bs = new byte[i];

         for (int i2 = 0; i2 < i; i2++) {
            fs2[i2] = (float)arg.xs.get(i2).doubleValue();
            fs3[i2] = (float)arg.ys.get(i2).doubleValue();
            fs4[i2] = (float)arg.zs.get(i2).doubleValue();
            bs[i2] = arg.flags.get(i2);
         }

         WalkTrack tvt2 = new WalkTrack(fs2, fs3, fs4, bs);
         int[] is = new int[i];
         if (!list.isEmpty()) {
            int i3 = 0;

            for (int i4 = 0; i4 < i; i4++) {
               while (
                  i3 + 1 < list.size()
                     && distSqXZ((BlockPos)list.get(i3 + 1), fs2[i4], fs4[i4]) <= distSqXZ((BlockPos)list.get(i3), fs2[i4], fs4[i4])
               ) {
                  i3++;
               }

               is[i4] = i3;
            }
         }

         return new WalkTrackBuilder(list, tvt2, is, arg2, bl);
      }
   }

   private static double distSqXZ(BlockPos arg, double d, double e) {
      double d2 = arg.getX() + 0.5 - d;
      double d3 = arg.getZ() + 0.5 - e;
      return d2 * d2 + d3 * d3;
   }
}
