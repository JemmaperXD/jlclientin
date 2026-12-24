package jldlc.internal;

import net.minecraft.world.item.Item;

public final class ShopOffer {
   private final Item fjp;
   private final int fjq;
   private final int fjr;
   private final boolean fjs;

   public ShopOffer(Item item, int count, int price, boolean glint) {
      this.fjp = item;
      this.fjq = count;
      this.fjr = price;
      this.fjs = glint;
   }

   public Item item() {
      return this.fjp;
   }

   public int count() {
      return this.fjq;
   }

   public int price() {
      return this.fjr;
   }

   public boolean glint() {
      return this.fjs;
   }
}
