package jldlc.internal;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LotShortlist {
   public static final int PAGES = 16;
   public static final int SLOTS = 4;
   private static final double PRICE_TOLERANCE = 0.03;
   private final List<PagePrice> offers = new ArrayList<>(4);
   private final Set<Integer> seenPages = new HashSet<>();
   private boolean chosen;

   public boolean markPage(int i) {
      return this.seenPages.add(i);
   }

   public boolean enough() {
      return this.offers.size() >= 4;
   }

   public void offer(int i, int j) {
      if (!this.chosen && j > 0) {
         int i2 = 0;

         while (i2 < this.offers.size() && this.offers.get(i2).price() <= j) {
            i2++;
         }

         if (i2 < 4) {
            this.offers.add(i2, new PagePrice(i, j));

            while (this.offers.size() > 4) {
               this.offers.remove(this.offers.size() - 1);
            }
         }
      }
   }

   public boolean choose(int i) {
      if (this.offers.isEmpty()) {
         return false;
      } else {
         long l = this.offers.get(0).price() + Math.max(1L, Math.round(this.offers.get(0).price() * 0.03));
         PagePrice pfw2 = this.offers.get(0);

         for (PagePrice pfw3 : this.offers) {
            if (pfw3.price() > l) {
               break;
            }

            if (Math.abs(pfw3.page() - i) < Math.abs(pfw2.page() - i)) {
               pfw2 = pfw3;
            }
         }

         this.offers.remove(pfw2);
         this.offers.add(0, pfw2);
         this.chosen = true;
         return true;
      }
   }

   public PagePrice target() {
      return this.chosen && !this.offers.isEmpty() ? this.offers.get(0) : null;
   }

   public PagePrice dropTarget() {
      if (!this.offers.isEmpty()) {
         this.offers.remove(0);
      }

      return this.target();
   }

   public void release() {
      this.offers.clear();
      this.seenPages.clear();
      this.chosen = false;
   }
}
