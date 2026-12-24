package jldlc.internal;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;

public final class BuyerMenuAutomation {
   private static final Item[] AUTO_ITEMS = new Item[]{Items.REDSTONE, Items.LAPIS_LAZULI, Items.COAL, Items.IRON_INGOT};
   private static final long qal = 6000L;
   private static final long qam = 4000L;
   private static final long qan = 12000L;
   private static final long qao = 1300L;
   private final Map<Item, Long> lastClickAt = new HashMap<>();
   private final Map<Item, String> lastLoreSeen = new HashMap<>();
   private BuyerPhase state = BuyerPhase.IDLE;
   private long startedAt;
   private long stateSince;
   private int menuClicks;
   private boolean ok;
   private String result = "";

   public boolean active() {
      return this.state != BuyerPhase.IDLE && this.state != BuyerPhase.DONE;
   }

   public boolean ok() {
      return this.ok;
   }

   public String result() {
      return this.result;
   }

   public void begin(Minecraft arg, String string, long l) {
      this.lastClickAt.clear();
      this.lastLoreSeen.clear();
      this.menuClicks = 0;
      this.ok = false;
      this.result = "";
      this.startedAt = l;
      String text = string.trim();
      if (text.startsWith("/")) {
         text = text.substring(1);
      }

      if (arg.player != null && arg.screen instanceof AbstractContainerScreen) {
         arg.player.closeContainer();
      }

      if (!text.isEmpty() && arg.getConnection() != null) {
         arg.getConnection().sendCommand(text);
         this.setState(BuyerPhase.MENU, l);
      } else {
         this.finish(arg, false, "нет команды скупщика");
      }
   }

   public void cancel(Minecraft arg) {
      if (this.active() && arg.player != null && arg.screen instanceof AbstractContainerScreen) {
         arg.player.closeContainer();
      }

      this.state = BuyerPhase.IDLE;
   }

   public boolean tick(Minecraft arg, LocalPlayer arg2, long l) {
      if (!this.active()) {
         return true;
      } else if (l - this.startedAt > 12000L) {
         this.finish(arg, false, "скупщик не ответил вовремя");
         return true;
      } else {
         AbstractContainerScreen handledScreen = arg.screen instanceof AbstractContainerScreen handledScreen2 && ContainerSlots.isStorage(handledScreen2) ? handledScreen2 : null;
         switch (this.state) {
            case MENU:
               if (handledScreen == null) {
                  if (l - this.stateSince > 6000L) {
                     this.finish(arg, false, "/buyer не открылся");
                  }

                  return !this.active();
               }

               AbstractContainerMenu handler = handledScreen.getMenu();
               if (countToggleSlots(handler, arg2) > 0) {
                  this.setState(BuyerPhase.TOGGLE, l);
                  return false;
               }

               Slot slot = findSectionSlot(handler, arg2);
               if (slot == null) {
                  if (l - this.stateSince > 6000L) {
                     this.finish(arg, false, "нет раздела «Шахтёр» в /buyer");
                  }

                  return !this.active();
               }

               ContainerSlots.click(arg, handler, slot.index, 0, ClickType.PICKUP);
               this.menuClicks++;
               this.setState(BuyerPhase.SECTION, l);
               break;
            case SECTION:
               if (handledScreen != null && countToggleSlots(handledScreen.getMenu(), arg2) > 0) {
                  this.setState(BuyerPhase.TOGGLE, l);
                  return this.handleToggleScreen(arg, arg2, handledScreen, l);
               }

               if (l - this.stateSince > 4000L) {
                  if (handledScreen != null && this.menuClicks < 2) {
                     this.setState(BuyerPhase.MENU, l);
                  } else {
                     this.finish(arg, false, "раздел «Шахтёр» не открылся");
                  }
               }
               break;
            case TOGGLE:
               if (handledScreen == null) {
                  this.finish(arg, false, "меню скупщика закрылось");
                  return true;
               }

               return this.handleToggleScreen(arg, arg2, handledScreen, l);
         }

         return !this.active();
      }
   }

   private boolean handleToggleScreen(Minecraft arg, LocalPlayer arg2, AbstractContainerScreen<?> arg3, long l) {
      AbstractContainerMenu handler = arg3.getMenu();
      int i = 0;
      int i2 = 0;

      for (Item item : AUTO_ITEMS) {
         Slot slot = findToggleSlot(handler, arg2, item);
         if (slot != null) {
            i2++;
            String text = loreLine(slot.getItem());
            if (enabled(text)) {
               i++;
            } else {
               Long num = this.lastClickAt.get(item);
               boolean flag = num != null && !text.equals(this.lastLoreSeen.get(item));
               if (num == null || flag || l - num > 1300L) {
                  ContainerSlots.click(arg, handler, slot.index, 0, ClickType.THROW);
                  this.lastClickAt.put(item, l);
                  this.lastLoreSeen.put(item, text);
               }
            }
         }
      }

      if (i2 <= 0 || i != i2 || i2 != AUTO_ITEMS.length && l - this.stateSince <= 1500L) {
         return false;
      } else {
         this.finish(arg, true, i + " из " + AUTO_ITEMS.length + " на авто-скупке");
         return true;
      }
   }

   private void setState(BuyerPhase arg, long l) {
      this.state = arg;
      this.stateSince = l;
   }

   private void finish(Minecraft arg, boolean bl, String string) {
      this.ok = bl;
      this.result = string;
      this.state = BuyerPhase.DONE;
      if (arg.player != null && arg.screen instanceof AbstractContainerScreen) {
         arg.player.closeContainer();
      }
   }

   private static int countToggleSlots(AbstractContainerMenu arg, LocalPlayer arg2) {
      int i = 0;

      for (Item item : AUTO_ITEMS) {
         if (findToggleSlot(arg, arg2, item) != null) {
            i++;
         }
      }

      return i;
   }

   private static Slot findToggleSlot(AbstractContainerMenu arg, LocalPlayer arg2, Item arg3) {
      for (Slot slot : ContainerSlots.own(arg, arg2.getInventory())) {
         ItemStack stack = slot.getItem();
         if (stack.is(arg3) && loreLine(stack).contains("скупк")) {
            return slot;
         }
      }

      return null;
   }

   private static Slot findSectionSlot(AbstractContainerMenu arg, LocalPlayer arg2) {
      Slot slot = null;

      for (Slot slot2 : ContainerSlots.own(arg, arg2.getInventory())) {
         ItemStack stack = slot2.getItem();
         if (!stack.isEmpty()) {
            String text = ItemTextNormalizer.title(stack.getHoverName().getString());
            if (text.contains("шахт")) {
               return slot2;
            }

            if (slot == null && stack.is(Items.LAPIS_LAZULI)) {
               slot = slot2;
            }
         }
      }

      return slot;
   }

   static String loreLine(ItemStack arg) {
      ItemLore loreComponent = (ItemLore)arg.get(DataComponents.LORE);
      if (loreComponent == null) {
         return "";
      } else {
         for (Component message : loreComponent.lines()) {
            String text = ItemTextNormalizer.title(message.getString());
            if (text.contains("скупк")) {
               return text;
            }
         }

         return "";
      }
   }

   static boolean enabled(String string) {
      return string.contains("включен") && !string.contains("выключ");
   }
}
