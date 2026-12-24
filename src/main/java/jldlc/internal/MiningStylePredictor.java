package jldlc.internal;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongPredicate;
import it.unimi.dsi.fastutil.longs.Long2IntMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Locale;
import net.minecraft.core.BlockPos;

public final class MiningStylePredictor {
   public static final int FACE = 0;
   public static final int LOOK = 1;
   public static final int NONE = 2;
   private static final double qlo = 6.0;
   private static final int qlp = 20;
   private final double[] styleLogits = new double[3];
   private boolean qlr = true;
   private double qls = 4.0;
   private int qlt;
   private MineProbe probe;

   public void wide(boolean bl) {
      this.qlr = bl;
      if (!bl) {
         this.probe = null;
      }
   }

   public boolean wide() {
      return this.qlr;
   }

   public double p(int i) {
      if (!this.qlr) {
         return i == 2 ? 1.0 : 0.0;
      } else {
         double d = Math.pow(3.0, this.styleLogits[0]);
         double d2 = Math.pow(3.0, this.styleLogits[1]);
         double d3 = Math.pow(3.0, this.styleLogits[2]);
         double d4 = i == 0 ? d : (i == 1 ? d2 : d3);
         return d4 / (d + d2 + d3);
      }
   }

   public int lag() {
      return (int)Math.ceil(this.qls);
   }

   public int votes() {
      return this.qlt;
   }

   public static double[] lookAxes(float f, float g) {
      double[] ds = new double[3];
      double d = Math.abs(g);
      double d2 = d >= 55.0 ? 1.0 : (d <= 40.0 ? 0.0 : (d - 40.0) / 15.0);
      double d3 = Math.toRadians(f);
      double d4 = Math.abs(-Math.sin(d3));
      double d5 = Math.abs(Math.cos(d3));
      double d6 = Math.toDegrees(Math.atan2(d5, d4));
      double d7 = d6 <= 40.0 ? 1.0 : (d6 >= 50.0 ? 0.0 : (50.0 - d6) / 10.0);
      ds[0] = (1.0 - d2) * d7;
      ds[1] = d2;
      ds[2] = (1.0 - d2) * (1.0 - d7);
      return ds;
   }

   public double expect(long l, long m, int i, double[] ds) {
      if (l == m) {
         return 1.0;
      } else {
         int i2 = BlockPos.getX(l) - BlockPos.getX(m);
         int i3 = BlockPos.getY(l) - BlockPos.getY(m);
         int i4 = BlockPos.getZ(l) - BlockPos.getZ(m);
         if (Math.abs(i2) <= 1 && Math.abs(i3) <= 1 && Math.abs(i4) <= 1) {
            if (!this.qlr) {
               return 0.0;
            } else {
               double d = 0.0;
               if (axisComponent(i2, i3, i4, i) == 0) {
                  d += this.p(0);
               }

               double d2 = this.p(1);

               for (int i5 = 0; i5 < 3; i5++) {
                  if (ds[i5] > 0.0 && axisComponent(i2, i3, i4, i5) == 0) {
                     d += d2 * ds[i5];
                  }
               }

               return d;
            }
         } else {
            return 0.0;
         }
      }
   }

   private static int axisComponent(int i, int j, int k, int l) {
      return l == 0 ? i : (l == 1 ? j : k);
   }

   public boolean probing() {
      return this.probe != null;
   }

   public void open(long l, int i, int j, double[] ds, LongPredicate longPredicate, LongOpenHashSet longOpenHashSet) {
      if (this.qlr) {
         MineProbe qlk2 = new MineProbe(l, i, j, ds);
         int i2 = BlockPos.getX(l);
         int i3 = BlockPos.getY(l);
         int i4 = BlockPos.getZ(l);

         for (int i5 = -1; i5 <= 1; i5++) {
            for (int i6 = -1; i6 <= 1; i6++) {
               for (int i7 = -1; i7 <= 1; i7++) {
                  if (i5 != 0 || i6 != 0 || i7 != 0) {
                     int i8 = 0;
                     if (axisComponent(i5, i6, i7, j) == 0) {
                        i8 |= 1;
                     }

                     for (int i9 = 0; i9 < 3; i9++) {
                        if (ds[i9] > 0.0 && axisComponent(i5, i6, i7, i9) == 0) {
                           i8 |= 2 << i9;
                        }
                     }

                     if (i8 != 0) {
                        long l2 = BlockPos.asLong(i2 + i5, i3 + i6, i4 + i7);
                        if (!longOpenHashSet.contains(l2) && longPredicate.test(l2)) {
                           qlk2.blocks.put(l2, i8);
                        }
                     }
                  }
               }
            }
         }

         if (!qlk2.blocks.isEmpty()) {
            this.probe = qlk2;
         }
      }
   }

   public void exclude(LongOpenHashSet longOpenHashSet) {
      if (this.probe != null) {
         ObjectIterator objectIterator = this.probe.blocks.long2IntEntrySet().fastIterator();

         while (objectIterator.hasNext()) {
            if (longOpenHashSet.contains(((Entry)objectIterator.next()).getLongKey())) {
               objectIterator.remove();
            }
         }

         if (this.probe.blocks.isEmpty()) {
            this.probe = null;
         }
      }
   }

   public void tick(int i, LongPredicate longPredicate) {
      MineProbe qlk2 = this.probe;
      if (qlk2 != null) {
         int i2 = 0;
         LongOpenHashSet longOpenHashSet = new LongOpenHashSet();
         ObjectIterator objectIterator = qlk2.blocks.long2IntEntrySet().iterator();

         while (objectIterator.hasNext()) {
            Entry entry = (Entry)objectIterator.next();
            if (longPredicate.test(entry.getLongKey())) {
               longOpenHashSet.add(entry.getLongKey());
               i2++;
            }
         }

         int i4 = i - qlk2.tick;
         if (i2 != 0 || i4 > 20) {
            this.probe = null;
            if (i2 > 0) {
               this.qls = this.qls * 0.7 + Math.max(1, i4) * 0.3;
            }

            boolean flag2 = maskMatches(qlk2, 1, longOpenHashSet);
            boolean flag = false;

            for (int i3 = 0; i3 < 3; i3++) {
               if (qlk2.look[i3] > 0.0 && maskMatches(qlk2, 2 << i3, longOpenHashSet)) {
                  flag = true;
               }
            }

            boolean flag3 = longOpenHashSet.isEmpty();
            if (flag2 != flag || flag != flag3) {
               this.adjustLogit(0, flag2);
               this.adjustLogit(1, flag);
               this.adjustLogit(2, flag3);
               this.qlt++;
            }
         }
      }
   }

   private static boolean maskMatches(MineProbe arg, int i, LongOpenHashSet longOpenHashSet) {
      ObjectIterator objectIterator = arg.blocks.long2IntEntrySet().iterator();

      while (objectIterator.hasNext()) {
         Entry entry = (Entry)objectIterator.next();
         boolean flag = (entry.getIntValue() & i) != 0;
         if (flag != longOpenHashSet.contains(entry.getLongKey())) {
            return false;
         }
      }

      return true;
   }

   private void adjustLogit(int i, boolean bl) {
      this.styleLogits[i] = Math.max(-6.0, Math.min(6.0, this.styleLogits[i] + (bl ? 1.0 : -1.0)));
   }

   public String describe() {
      return String.format(
         Locale.ROOT,
         "3x3 face %.2f look %.2f none %.2f (%d votes, lag %.1f)",
         this.p(0),
         this.p(1),
         this.p(2),
         this.qlt,
         this.qls
      );
   }
}
