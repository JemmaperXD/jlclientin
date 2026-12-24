package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.registries.BuiltInRegistries;

public class ShopBuyMenu extends ChestMenu {
   private final FakeAuctionMenu this$0;
   private final ShopOffer val$offer;
   private final ServerPlayer val$p;

   ShopBuyMenu(FakeAuctionMenu arg, MenuType arg2, int i, Inventory arg3, Container arg4, int j, ShopOffer arg5, ServerPlayer arg6) {
      super(arg2, i, arg3, arg4, j);
      this.this$0 = arg;
      this.val$offer = arg5;
      this.val$p = arg6;
   }

   public void clicked(int i, int j, ClickType arg, Player arg2) {
      CollectorSelfTest.clickCount++;
      if (i == 11) {
         for (List list : this.this$0.pages) {
            if (list.contains(this.val$offer)) {
               int i2 = this.this$0.pages.indexOf(list);
               ArrayList list2 = new ArrayList(list);
               list2.remove(this.val$offer);
               this.this$0.pages.set(i2, list2);
            }
         }

         CollectorSelfTest.purchases
            .add(
               BuiltInRegistries.ITEM.getKey(this.val$offer.item()).getPath()
                  + " x"
                  + this.val$offer.count()
                  + " @"
                  + this.val$offer.price()
            );
         this.val$p.getInventory().add(new ItemStack(this.val$offer.item(), this.val$offer.count()));
         this.val$p.sendSystemMessage(Component.literal("§aВы успешно купили предмет"));
         CollectorSelfTest.openAuction(this.val$p, this.this$0.shopName, this.this$0.pages);
      } else if (i == 15) {
         this.val$p.closeContainer();
      } else {
         this.broadcastChanges();
         this.sendAllDataToRemote();
      }
   }

   public ItemStack quickMoveStack(Player arg, int i) {
      return ItemStack.EMPTY;
   }
}
