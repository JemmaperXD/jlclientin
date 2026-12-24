package jldlc.internal;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;

public final class OreVeinRoute {
   private static final double qsd = 4.0;
   private static final double qse = 1.5;
   private final List<OreVein> veins = new ArrayList<>();
   private final LongOpenHashSet claimedBlocks = new LongOpenHashSet();
   private LongOpenHashSet headCache;

   public void clear() {
      this.veins.clear();
      this.claimedBlocks.clear();
      this.headCache = null;
   }

   public boolean isEmpty() {
      return this.veins.isEmpty();
   }

   public int size() {
      return this.veins.size();
   }

   public BlockPos headCenter() {
      if (this.veins.isEmpty()) {
         return null;
      } else {
         OreVein qrz2 = this.veins.get(0);
         return BlockPos.containing(qrz2.x, qrz2.y, qrz2.z);
      }
   }

   public LongOpenHashSet head() {
      if (this.veins.isEmpty()) {
         return null;
      } else {
         if (this.headCache == null) {
            this.headCache = new LongOpenHashSet(this.veins.get(0).ores);
         }

         return this.headCache;
      }
   }

   public void dropHead() {
      if (!this.veins.isEmpty()) {
         this.veins.remove(0);
         this.headCache = null;
      }
   }

   public void update(LongArrayList longArrayList, double d, double e, double f) {
      LongOpenHashSet longOpenHashSet = new LongOpenHashSet(longArrayList);
      this.claimedBlocks.clear();

      for (int i = this.veins.size() - 1; i >= 0; i--) {
         OreVein qrz2 = this.veins.get(i);
         int i2 = qrz2.ores.size();
         qrz2.ores.removeIf(l -> !longOpenHashSet.contains(l));
         if (qrz2.ores.isEmpty()) {
            this.veins.remove(i);
            if (i == 0) {
               this.headCache = null;
            }
         } else {
            if (qrz2.ores.size() != i2) {
               qrz2.center();
               if (i == 0) {
                  this.headCache = null;
               }
            }

            this.claimedBlocks.addAll(qrz2.ores);
         }
      }

      LongArrayList longArrayList2 = new LongArrayList();

      for (int i3 = 0; i3 < longArrayList.size(); i3++) {
         long l2 = longArrayList.getLong(i3);
         if (!this.claimedBlocks.contains(l2)) {
            longArrayList2.add(l2);
         }
      }

      if (!longArrayList2.isEmpty()) {
         List list = clusterVeins(longArrayList2);

         for (OreVein qrz3 : (Iterable<OreVein>)(list)) {
            this.claimedBlocks.addAll(qrz3.ores);
         }

         if (this.veins.isEmpty()) {
            this.veins.addAll(nearestNeighborOrder(list, d, e, f));
            twoOpt(this.veins, 0, d, e, f, 40);
            this.headCache = null;
         } else {
            for (OreVein qrz5 : (Iterable<OreVein>)(list)) {
               this.insertVein(qrz5, d, e, f);
            }

            OreVein qrz4 = this.veins.get(0);
            twoOpt(this.veins, 1, qrz4.x, qrz4.y, qrz4.z, 8);
         }
      }
   }

   private void insertVein(OreVein arg, double d, double e, double f) {
      int i = this.veins.size();
      int i2 = i;
      double d2 = Double.MAX_VALUE;
      boolean flag = weightedDist(d, e, f, arg.x, arg.y, arg.z) <= 4.0;

      for (int i3 = flag ? 0 : 1; i3 <= i; i3++) {
         double d3 = i3 == 0 ? d : this.veins.get(i3 - 1).x;
         double d4 = i3 == 0 ? e : this.veins.get(i3 - 1).y;
         double d5 = i3 == 0 ? f : this.veins.get(i3 - 1).z;
         double d6 = weightedDist(d3, d4, d5, arg.x, arg.y, arg.z);
         if (i3 < i) {
            OreVein qrz2 = this.veins.get(i3);
            d6 += weightedDist(arg.x, arg.y, arg.z, qrz2.x, qrz2.y, qrz2.z) - weightedDist(d3, d4, d5, qrz2.x, qrz2.y, qrz2.z);
         }

         if (d6 < d2) {
            d2 = d6;
            i2 = i3;
         }
      }

      this.veins.add(i2, arg);
      if (i2 == 0) {
         this.headCache = null;
      }
   }

   private static List<OreVein> clusterVeins(LongArrayList longArrayList) {
      ArrayList list = new ArrayList();
      LongArrayList longArrayList2 = new LongArrayList(longArrayList);

      while (!longArrayList2.isEmpty()) {
         long l = longArrayList2.removeLong(longArrayList2.size() - 1);
         OreVein qrz2 = new OreVein();
         qrz2.ores.add(l);
         int i = BlockPos.getX(l);
         int i2 = BlockPos.getY(l);
         int i3 = BlockPos.getZ(l);

         for (int i4 = 0; i4 < qrz2.ores.size(); i4++) {
            long l2 = qrz2.ores.getLong(i4);
            int i5 = BlockPos.getX(l2);
            int i6 = BlockPos.getY(l2);
            int i7 = BlockPos.getZ(l2);

            for (int i8 = longArrayList2.size() - 1; i8 >= 0; i8--) {
               long l3 = longArrayList2.getLong(i8);
               int i9 = BlockPos.getX(l3);
               int i10 = BlockPos.getY(l3);
               int i11 = BlockPos.getZ(l3);
               if (Math.abs(i9 - i5) <= 2
                  && Math.abs(i10 - i6) <= 2
                  && Math.abs(i11 - i7) <= 2
                  && Math.abs(i9 - i) <= 3
                  && Math.abs(i10 - i2) <= 3
                  && Math.abs(i11 - i3) <= 3) {
                  qrz2.ores.add(l3);
                  longArrayList2.removeLong(i8);
               }
            }
         }

         qrz2.center();
         list.add(qrz2);
      }

      return list;
   }

   private static List<OreVein> nearestNeighborOrder(List<OreVein> list, double d, double e, double f) {
      ArrayList list2 = new ArrayList(list);
      ArrayList list3 = new ArrayList(list.size());
      double d2 = d;
      double d3 = e;
      double d4 = f;

      while (!list2.isEmpty()) {
         int i = 0;
         double d5 = Double.MAX_VALUE;

         for (int i2 = 0; i2 < list2.size(); i2++) {
            OreVein qrz2 = (OreVein)list2.get(i2);
            double d6 = weightedDist(d2, d3, d4, qrz2.x, qrz2.y, qrz2.z);
            if (d6 < d5) {
               d5 = d6;
               i = i2;
            }
         }

         OreVein qrz3 = (OreVein)list2.remove(i);
         list3.add(qrz3);
         d2 = qrz3.x;
         d3 = qrz3.y;
         d4 = qrz3.z;
      }

      return list3;
   }

   private static void twoOpt(List<OreVein> list, int i, double d, double e, double f, int j) {
      int i2 = list.size();
      boolean flag = true;

      for (int i3 = 0; flag && i3 < j; i3++) {
         flag = false;

         for (int i4 = i; i4 < i2 - 1; i4++) {
            double d2 = i4 == i ? d : ((OreVein)list.get(i4 - 1)).x;
            double d3 = i4 == i ? e : ((OreVein)list.get(i4 - 1)).y;
            double d4 = i4 == i ? f : ((OreVein)list.get(i4 - 1)).z;

            for (int i5 = i4 + 1; i5 < i2; i5++) {
               OreVein qrz2 = (OreVein)list.get(i4);
               OreVein qrz3 = (OreVein)list.get(i5);
               OreVein qrz4 = i5 + 1 < i2 ? (OreVein)list.get(i5 + 1) : null;
               double d5 = weightedDist(d2, d3, d4, qrz2.x, qrz2.y, qrz2.z)
                  + (qrz4 == null ? 0.0 : weightedDist(qrz3.x, qrz3.y, qrz3.z, qrz4.x, qrz4.y, qrz4.z));
               double d6 = weightedDist(d2, d3, d4, qrz3.x, qrz3.y, qrz3.z)
                  + (qrz4 == null ? 0.0 : weightedDist(qrz2.x, qrz2.y, qrz2.z, qrz4.x, qrz4.y, qrz4.z));
               if (d6 < d5 - 1.0E-6) {
                  Collections.reverse(list.subList(i4, i5 + 1));
                  flag = true;
               }
            }
         }
      }
   }

   private static double weightedDist(double d, double e, double f, double g, double h, double i) {
      double d2 = d - g;
      double d3 = (e - h) * 1.5;
      double d4 = f - i;
      return Math.sqrt(d2 * d2 + d3 * d3 + d4 * d4);
   }
}
