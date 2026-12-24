package jldlc.internal;

import java.util.ArrayDeque;
import java.util.Locale;

public final class AuctionRateLimiter {
   public static final int SEARCH = 0;
   public static final int SELL = 1;
   private static final long pdj = 60000L;
   private static final long pdk = 600000L;
   private static final ArrayDeque<Long>[] usageTimes = new ArrayDeque[]{new ArrayDeque(), new ArrayDeque()};
   private static int warnCount;
   private static long lastWarnAt;

   private AuctionRateLimiter() {
   }

   public static void observe(String string) {
      if (string != null) {
         String text = string.trim().toLowerCase(Locale.ROOT);
         if (text.startsWith("ah sell") || text.startsWith("auction sell")) {
            note(1);
         } else if (text.equals("ah")
            || text.startsWith("ah ")
            || text.equals("auction")
            || text.startsWith("auction ")) {
            note(0);
         }
      }
   }

   public static synchronized void note(int i) {
      long l = System.currentTimeMillis();
      usageTimes[i].addLast(l);
      pruneOld(i, l);
   }

   public static synchronized int limit(int i) {
      return warnCount > 0 && System.currentTimeMillis() - lastWarnAt < 600000L ? Math.max(3, i / 2) : Math.max(1, i);
   }

   public static synchronized long nextFree(int i, int j, long l) {
      pruneOld(i, l);
      int i2 = limit(j);
      ArrayDeque<Long> arrayDeque = usageTimes[i];
      if (arrayDeque.size() < i2) {
         return l;
      } else {
         int i3 = arrayDeque.size() - i2;
         long l2 = l;

         for (long l3 : (Iterable<Long>)(arrayDeque)) {
            if (i3-- <= 0) {
               l2 = l3 + 60000L;
               break;
            }
         }

         return Math.max(l, l2);
      }
   }

   public static synchronized int warn() {
      long l = System.currentTimeMillis();
      if (l - lastWarnAt > 600000L) {
         warnCount = 0;
      }

      warnCount++;
      lastWarnAt = l;
      return warnCount;
   }

   private static void pruneOld(int i, long l) {
      ArrayDeque<Long> arrayDeque = usageTimes[i];

      while (!arrayDeque.isEmpty() && l - arrayDeque.peekFirst() > 60000L) {
         arrayDeque.pollFirst();
      }
   }
}
