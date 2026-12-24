package jldlc.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MineScheduler {
   private static final long qqt = 30000L;
   private final Map<Integer, MineTargetEntry> mines = new HashMap<>();
   private final Map<Integer, Long> blockedUntil = new HashMap<>();
   private List<Integer> scanOrder = List.of();
   private int scanCursor;
   private double hopMsEstimate = 6000.0;
   private double warpMsEstimate = 10000.0;

   public void list(List<Integer> list) {
      if (!list.equals(this.scanOrder)) {
         this.scanOrder = List.copyOf(list);
         this.scanCursor = 0;
      }
   }

   public void clear() {
      this.mines.clear();
      this.blockedUntil.clear();
      this.scanCursor = 0;
   }

   public long hopMs() {
      return (long)this.hopMsEstimate;
   }

   public long warpMs() {
      return (long)this.warpMsEstimate;
   }

   public long goMs() {
      return (long)(this.hopMsEstimate + this.warpMsEstimate);
   }

   public void hopTook(long l) {
      this.hopMsEstimate = this.hopMsEstimate * 0.6 + Math.max(1500.0, Math.min(40000.0, (double)l)) * 0.4;
   }

   public void warpTook(long l) {
      this.warpMsEstimate = this.warpMsEstimate * 0.6 + Math.max(1000.0, Math.min(30000.0, (double)l)) * 0.4;
   }

   public void block(int i, long l) {
      this.blockedUntil.put(i, l);
   }

   public MineTargetEntry entry(int i) {
      return this.mines.get(i);
   }

   public List<MineTargetEntry> entries() {
      return new ArrayList<>(this.mines.values());
   }

   public MineTargetEntry seen(int i, MineTier arg, int j, long l) {
      MineTargetEntry qqm2 = this.mines.computeIfAbsent(i, MineTargetEntry::new);
      long l2 = l + j * 1000L + 500L;
      if (qqm2.tier != null && qqm2.refreshAt <= l + 3000L && l2 > qqm2.refreshAt + 10000L) {
         qqm2.lastTier = qqm2.tier;
         qqm2.lastRefreshAt = Math.min(qqm2.refreshAt, l);
      }

      boolean flag = qqm2.tier != null && qqm2.refreshAt > l && Math.abs(qqm2.refreshAt - l2) < 4000L;
      qqm2.refreshAt = flag ? (qqm2.refreshAt * 3L + l2) / 4L : l2;
      qqm2.tier = arg;
      qqm2.seenAt = l;
      return qqm2;
   }

   public void forget(int i) {
      this.mines.remove(i);
   }

   public void mined(int i) {
      MineTargetEntry qqm2 = this.mines.get(i);
      if (qqm2 != null) {
         qqm2.minedAt = qqm2.lastRefreshAt;
      }
   }

   public MineTier fresh(int i, long l, AutoMinePolicy arg) {
      MineTargetEntry qqm2 = this.mines.get(i);
      if (qqm2 != null && qqm2.lastTier != null && arg.tiers.contains(qqm2.lastTier)) {
         return qqm2.minedAt != qqm2.lastRefreshAt && l - qqm2.lastRefreshAt <= 30000L && qqm2.lastRefreshAt <= l + 3000L ? qqm2.lastTier : null;
      } else {
         return null;
      }
   }

   public void scanned(int i) {
      int i2 = this.scanOrder.indexOf(i);
      if (i2 >= 0) {
         this.scanCursor = (i2 + 1) % Math.max(1, this.scanOrder.size());
      }
   }

   public AutoMineDecision decide(long l, int i, long m, AutoMinePolicy arg) {
      MineTargetEntry qqm2 = null;

      for (MineTargetEntry qqm3 : this.mines.values()) {
         if (this.isCandidate(qqm3, l, i, m, arg) && isBetter(qqm3, qqm2)) {
            qqm2 = qqm3;
         }
      }

      int i2 = this.nextScanId(l, i);
      if (qqm2 == null) {
         return i2 >= 0 ? new AutoMineDecision(MineTargetAction.SCAN, i2, null) : new AutoMineDecision(MineTargetAction.IDLE, -1, null);
      } else {
         long l2 = qqm2.refreshAt - l;
         if (l2 <= arg.waitMs + this.travelMs(qqm2, i, m)) {
            return new AutoMineDecision(MineTargetAction.GO, qqm2.id, qqm2);
         } else {
            MineTargetEntry qqm4 = null;

            for (MineTargetEntry qqm5 : this.mines.values()) {
               if (qqm5 != qqm2
                  && this.isCandidate(qqm5, l, i, m, arg)
                  && (i2 < 0 || qqm5.refreshAt - l <= arg.waitMs + this.travelMs(qqm5, i, m))
                  && qqm5.refreshAt + arg.minMineMs + this.goMs() + arg.leadMs <= qqm2.refreshAt
                  && isBetter(qqm5, qqm4)) {
                  qqm4 = qqm5;
               }
            }

            if (qqm4 != null) {
               return new AutoMineDecision(MineTargetAction.GO, qqm4.id, qqm4);
            } else {
               return i2 >= 0 && l + this.hopMs() + this.goMs() + arg.leadMs <= qqm2.refreshAt
                  ? new AutoMineDecision(MineTargetAction.SCAN, i2, null)
                  : new AutoMineDecision(MineTargetAction.GO, qqm2.id, qqm2);
            }
         }
      }
   }

   public long leaveAt(long l, int i, MineTier arg, long m, AutoMinePolicy arg2) {
      long l2 = Long.MAX_VALUE;

      for (MineTargetEntry qqm2 : this.mines.values()) {
         if (qqm2.id != i && qqm2.tier != null && arg2.tiers.contains(qqm2.tier) && !this.isBlocked(qqm2.id, l) && qqm2.refreshAt - this.goMs() > l) {
            boolean flag = arg == null || qqm2.tier.rank() > arg.rank() || qqm2.tier.rank() >= arg.rank() && m >= arg2.minMineMs;
            if (flag) {
               l2 = Math.min(l2, qqm2.refreshAt - arg2.leadMs - this.goMs());
            }
         }
      }

      return l2;
   }

   private int nextScanId(long l, int i) {
      int i2 = this.scanOrder.size();

      for (int i3 = 0; i3 < i2; i3++) {
         int i4 = this.scanOrder.get((this.scanCursor + i3) % i2);
         if (i4 != i && !this.isBlocked(i4, l)) {
            MineTargetEntry qqm2 = this.mines.get(i4);
            if (qqm2 == null || qqm2.tier == null || qqm2.refreshAt <= l) {
               return i4;
            }
         }
      }

      return -1;
   }

   private boolean isCandidate(MineTargetEntry arg, long l, int i, long m, AutoMinePolicy arg2) {
      if (arg.tier == null || !arg2.tiers.contains(arg.tier)) {
         return false;
      } else {
         return arg.id != i && this.isBlocked(arg.id, l) ? false : arg.refreshAt - this.travelMs(arg, i, m) > l;
      }
   }

   private long travelMs(MineTargetEntry arg, int i, long l) {
      return arg.id == i ? l : this.goMs();
   }

   private boolean isBlocked(int i, long l) {
      Long num = this.blockedUntil.get(i);
      return num != null && num > l;
   }

   private static boolean isBetter(MineTargetEntry arg, MineTargetEntry arg2) {
      if (arg2 == null) {
         return true;
      } else {
         return arg.tier.rank() != arg2.tier.rank() ? arg.tier.rank() > arg2.tier.rank() : arg.refreshAt < arg2.refreshAt;
      }
   }

   public static List<Integer> parseList(String string) {
      ArrayList list = new ArrayList();
      if (string == null) {
         return list;
      } else {
         for (String text : string.replaceAll("\\s*[-–—]\\s*", "-").split("[,;\\s]+")) {
            String text2 = text.trim();
            if (!text2.isEmpty()) {
               try {
                  int i = text2.indexOf(45, 1);
                  if (i > 0) {
                     int i5 = Integer.parseInt(text2.substring(0, i).trim());
                     int i3 = Integer.parseInt(text2.substring(i + 1).trim());

                     for (int i4 = Math.min(i5, i3); i4 <= Math.max(i5, i3) && list.size() < 400; i4++) {
                        if (!list.contains(i4)) {
                           list.add(i4);
                        }
                     }
                  } else {
                     int i2 = Integer.parseInt(text2);
                     if (!list.contains(i2)) {
                        list.add(i2);
                     }
                  }
               } catch (NumberFormatException numberFormatException) {
               }
            }
         }

         return list;
      }
   }
}
