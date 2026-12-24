package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.core.registries.BuiltInRegistries;

public final class FakeAuctionMenu extends ChestMenu {
   public final String shopName;
   public final List<List<ShopOffer>> pages;
   private final SimpleContainer container;
   private int page;

   FakeAuctionMenu(int i, Inventory arg, String string, List<List<ShopOffer>> list) {
      this(i, arg, string, list, new SimpleContainer(54));
   }

   private FakeAuctionMenu(int i, Inventory arg, String string, List<List<ShopOffer>> list, SimpleContainer arg2) {
      super(MenuType.GENERIC_9x6, i, arg, arg2, 6);
      this.shopName = string;
      this.pages = list;
      this.container = arg2;
      this.refill();
   }

   private void refill() {
      this.container.clearContent();
      if (!this.pages.isEmpty()) {
         List list = this.pages.get(this.page);

         for (int i = 0; i < list.size(); i++) {
            this.container.setItem(i * 3 + this.page, CollectorSelfTest.auctionStack((ShopOffer)list.get(i)));
         }

         this.container.setItem(45, CollectorSelfTest.namedStack(Items.ARROW, "§7« Предыдущая страница"));
         this.container
            .setItem(
               49,
               CollectorSelfTest.namedStack(
                  Items.PAPER,
                  "§fСтраница " + (this.page + 1) + " / " + this.pages.size()
               )
            );
         this.container.setItem(53, CollectorSelfTest.namedStack(Items.ARROW, "§7Следующая страница »"));
      }
   }

   public void clicked(int i, int j, ClickType arg, Player arg2) {
      CollectorSelfTest.clickCount++;
      if (i == 53 && this.page + 1 < this.pages.size()) {
         this.page++;
         this.refill();
      } else if (i == 45 && this.page > 0) {
         this.page--;
         this.refill();
      } else if (i >= 0 && i < 45 && !this.pages.isEmpty()) {
         int i2 = (i - this.page) / 3;
         List list = this.pages.get(this.page);
         if ((i - this.page) % 3 == 0 && i2 >= 0 && i2 < list.size()) {
            this.openConfirm((ServerPlayer)arg2, (ShopOffer)list.get(i2));
            return;
         }
      }

      this.broadcastChanges();
      this.sendAllDataToRemote();
   }

   private void openConfirm(ServerPlayer arg, ShopOffer arg2) {
      SimpleContainer simpleInventory = new SimpleContainer(27);
      simpleInventory.setItem(13, CollectorSelfTest.auctionStack(arg2));
      simpleInventory.setItem(11, CollectorSelfTest.namedStack(Items.LIME_STAINED_GLASS_PANE, "§a[Кyпить]"));
      simpleInventory.setItem(15, CollectorSelfTest.namedStack(Items.RED_STAINED_GLASS_PANE, "§c[Отмена]"));
      arg.openMenu(
         new SimpleMenuProvider(
            (i, arg4, arg5) -> new ChestMenu(MenuType.GENERIC_9x3, i, arg4, simpleInventory, 3) {
               public void clicked(int i, int j, ClickType argx, Player player) {
                  CollectorSelfTest.clickCount++;
                  if (i == 11) {
                     for (List<ShopOffer> list : FakeAuctionMenu.this.pages) {
                        if (list.contains(arg2)) {
                           int i2 = FakeAuctionMenu.this.pages.indexOf(list);
                           ArrayList list2 = new ArrayList(list);
                           list2.remove(arg2);
                           FakeAuctionMenu.this.pages.set(i2, list2);
                        }
                     }

                     CollectorSelfTest.purchases
                        .add(
                           BuiltInRegistries.ITEM.getKey(arg2.item()).getPath()
                              + " x"
                              + arg2.count()
                              + " @"
                              + arg2.price()
                        );
                     arg.getInventory().add(new ItemStack(arg2.item(), arg2.count()));
                     arg.sendSystemMessage(Component.literal("§aВы успешно купили предмет"));
                     CollectorSelfTest.openAuction(arg, FakeAuctionMenu.this.shopName, FakeAuctionMenu.this.pages);
                  } else if (i == 15) {
                     arg.closeContainer();
                  } else {
                     this.broadcastChanges();
                     this.sendAllDataToRemote();
                  }
               }

               public ItemStack quickMoveStack(Player arg, int ix) {
                  return ItemStack.EMPTY;
               }
            },
            Component.literal("Подтверждение покупки")
         )
      );
   }

   public ItemStack quickMoveStack(Player arg, int i) {
      return ItemStack.EMPTY;
   }
}
