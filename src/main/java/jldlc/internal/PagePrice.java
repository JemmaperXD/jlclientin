package jldlc.internal;

public final class PagePrice {
   private final int page;
   private final int price;

   public PagePrice(int page, int price) {
      this.page = page;
      this.price = price;
   }

   public int page() {
      return this.page;
   }

   public int price() {
      return this.price;
   }
}
