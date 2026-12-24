package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.HudManager;
import jldlc.internal.PricedSlot;
import jldlc.internal.AuctionRateLimiter;
import jldlc.internal.ItemPriceParser;
import jldlc.internal.ItemTextNormalizer;
import jldlc.internal.Icons;
import jldlc.internal.ContainerSlots;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;
import org.lwjgl.glfw.GLFW;

public class AuctionHelper extends Module {
   private static final String[] STORAGE_TITLES = normalizeAll(
      "сундук",
      "chest",
      "инвентарь",
      "inventory",
      "бочка",
      "barrel",
      "shulker",
      "шалкер"
   );
   private static final String[] AUCTION_TITLES = normalizeAll(
      "аукцион",
      "auction",
      "рынок",
      "market",
      "барахолка"
   );
   private static final String[] NAVIGATION_TITLES = normalizeAll(
      "хранилище",
      "назад",
      "вперед",
      "вперёд",
      "поиск",
      "страниц",
      "обновить",
      "категории",
      "информация",
      "вопрос"
   );
   private static final String[] SELLER_KEYWORDS = normalizeAll(
      "продав",
      "истек",
      "истёк",
      "владел",
      "осталось",
      "seller",
      "expire"
   );
   private static final String[] TIME_KEYWORDS = normalizeAll(
      "через",
      "сек",
      "мин",
      "час",
      "дн"
   );
   private static final String[] SOLD_KEYWORDS = normalizeAll(
      "не актуал", "продано", "завершен", "завершён"
   );
   private static final String[] EXPIRED_KEYWORDS = normalizeAll("истек", "истёк");
   private static final String EXPIRING_TITLE = ItemTextNormalizer.title("истекает");
   private static final int GREEN = -16711936;
   private static final int ORANGE = -29696;
   private static final int RED = -52429;
   private static final int BLUE = -16711681;
   private static final int mgy = 75;
   private static final int mgz = 153;
   private static AuctionHelper instance;
   private final KeybindSetting searchBind = this.add(new KeybindSetting("Поиск по биндy", -1));
   private final BoolSetting noThorns = this.add(new BoolSetting("Без шипов", true));
   private final BoolSetting onlyUnbreaking5 = this.add(new BoolSetting("Только Прочность 5", false));
   private final BoolSetting onlyProtection5 = this.add(new BoolSetting("Только Защита 5", false));
   private final BoolSetting onlyDepthStrider3 = this.add(new BoolSetting("Только Подводная ходьба 3", false));
   private final BoolSetting onlyFullDurability = this.add(new BoolSetting("Только полная прочность", false));
   private final BoolSetting pricePerItem = this.add(new BoolSetting("Цена за штуку", false));
   private final BoolSetting highlightMinimum = this.add(new BoolSetting("Подсветка общего минимума", true));
   private final NumberSetting searchesPerMinute = this.add(new NumberSetting("Поисков в минуту", 20.0, 4.0, 40.0, 1.0));
   private String boundQuery = "";
   private long lastSearchTime;
   private Slot cheapestSlot;
   private Slot secondCheapestSlot;
   private Slot thirdCheapestSlot;
   private Slot minimumSlot;
   private int containerId = -1;
   private int lastContentHash;
   private long lastScanTime;
   private boolean lastPricePerItem;
   private boolean lastHighlightMinimum;
   private boolean middleButton;

   public AuctionHelper() {
      super("AuctionHelper", "Highlights the cheapest /ah lots", Category.PLAYER);
      instance = this;
   }

   @Override
   protected void onEnable() {
      this.clearHighlights();
      this.containerId = -1;
      this.lastContentHash = 0;
      this.lastScanTime = 0L;
   }

   @Override
   protected void onDisable() {
      this.clearHighlights();
   }

   public static void onMessage(Component arg) {
   }

   public static void attach(Screen arg) {
      if (arg instanceof ContainerScreen genericContainerScreen) {
         ScreenEvents.afterRender(arg).register((AfterRender)(arg2, arg3, i, j, f) -> {
            AuctionHelper auctionHelper = instance;
            if (auctionHelper != null && auctionHelper.isEnabled() && auctionHelper.highlightSlots(genericContainerScreen, arg3)) {
               auctionHelper.renderTooltip(genericContainerScreen, arg3, i, j);
            }
         });
      }
   }

   private void renderTooltip(ContainerScreen arg, GuiGraphics arg2, int i, int j) {
      if (!((ChestMenu)arg.getMenu()).getCarried().isEmpty()) {
         arg.renderCarriedItem(arg2, i, j);
      } else {
         Slot slot = ContainerSlots.hovered(arg);
         if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            arg2.setTooltipForNextFrame(
               this.mc.font, Screen.getTooltipFromItem(this.mc, stack), stack.getTooltipImage(), i, j, (Identifier)stack.get(DataComponents.TOOLTIP_STYLE)
            );
            arg2.renderDeferredElements();
         }
      }
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (i == this.searchBind.get()) {
         this.search(arg);
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (arg.player != null) {
         this.handleMiddleClick(arg);
      }
   }

   private void handleMiddleClick(Minecraft arg) {
      if (arg.getWindow() == null) {
         this.middleButton = false;
      } else {
         boolean flag = GLFW.glfwGetMouseButton(arg.getWindow().handle(), 2) == 1;
         boolean flag2 = flag && !this.middleButton && arg.screen instanceof ContainerScreen;
         this.middleButton = flag;
         if (flag2) {
            ContainerScreen genericContainerScreen = (ContainerScreen)arg.screen;
            String text = ItemTextNormalizer.title(genericContainerScreen.getTitle().getString());
            if (!isStorageTitle(text)) {
               Slot slot = ContainerSlots.hovered(genericContainerScreen);
               if (slot != null && slot.hasItem()) {
                  String text2 = cleanQuery(slot.getItem().getHoverName().getString());
                  if (!text2.isEmpty()) {
                     this.boundQuery = text2;
                     HudManager.alert(this.getName(), Localization.s("Bound: ", "Забинжен: ") + this.boundQuery, Icons.PIN, true);
                  }
               }
            }
         }
      }
   }

   private void search(Minecraft arg) {
      if (arg.player != null && arg.getConnection() != null) {
         long l = System.currentTimeMillis();
         if (l - this.lastSearchTime >= 500L) {
            if (!this.canSearch(l)) {
               HudManager.alert(
                  this.getName(),
                  Localization.s("Rate limit", "Слишком часто"),
                  Icons.CLOCK,
                  false
               );
            } else {
               String text = this.currentQuery(arg.player);
               if (text.isEmpty()) {
                  HudManager.alert(
                     this.getName(),
                     Localization.s("Nothing to search", "Не выбран предмет"),
                     Icons.INFO,
                     false
                  );
               } else {
                  this.lastSearchTime = l;
                  arg.getConnection().sendCommand("ah search " + text);
               }
            }
         }
      }
   }

   private boolean canSearch(long l) {
      return AuctionRateLimiter.nextFree(0, this.searchesPerMinute.getInt(), l) <= l;
   }

   private String currentQuery(LocalPlayer arg) {
      if (this.mc.screen instanceof AbstractContainerScreen handledScreen) {
         Slot slot = ContainerSlots.hovered(handledScreen);
         if (slot != null && slot.hasItem()) {
            String text = cleanQuery(slot.getItem().getHoverName().getString());
            if (!text.isEmpty()) {
               return text;
            }
         }
      }

      ItemStack stack = arg.getMainHandItem();
      if (stack != null && !stack.isEmpty()) {
         String text2 = cleanQuery(stack.getHoverName().getString());
         if (!text2.isEmpty()) {
            return text2;
         }
      }

      return this.boundQuery;
   }

   public static String cleanQuery(String string) {
      if (string != null && !string.isEmpty()) {
         String text = string.replaceAll("§.", "");
         StringBuilder stringBuilder = new StringBuilder(text.length());
         boolean flag = true;

         for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean flag2 = ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z' || ch >= 1024 && ch <= 1279 || ch >= '0' && ch <= '9';
            if (flag2) {
               stringBuilder.append(Character.toLowerCase(ch));
               flag = false;
            } else if (!flag) {
               stringBuilder.append(' ');
               flag = true;
            }
         }

         return stringBuilder.toString().trim();
      } else {
         return "";
      }
   }

   public String getBound() {
      return this.boundQuery;
   }

   private boolean highlightSlots(ContainerScreen arg, GuiGraphics arg2) {
      int i = ((ChestMenu)arg.getMenu()).containerId;
      if (i != this.containerId) {
         this.clearHighlights();
         this.containerId = i;
         this.lastContentHash = 0;
         this.lastScanTime = 0L;
      }

      String text = ItemTextNormalizer.title(arg.getTitle().getString());
      if (isStorageTitle(text)) {
         this.clearHighlights();
         return false;
      } else {
         boolean flag = this.pricePerItem.get() != this.lastPricePerItem || this.highlightMinimum.get() != this.lastHighlightMinimum;
         int i2 = this.computeContentHash(arg);
         long l = System.currentTimeMillis();
         if (flag || i2 != this.lastContentHash || l - this.lastScanTime > 500L) {
            this.scanSlots(arg, text);
            this.lastContentHash = i2;
            this.lastScanTime = l;
            this.lastPricePerItem = this.pricePerItem.get();
            this.lastHighlightMinimum = this.highlightMinimum.get();
         }

         int[] is = this.containerOffset(arg);
         boolean flag2 = this.highlightMinimum.get() && this.drawHighlight(arg2, this.minimumSlot, is, -16711681);
         flag2 |= this.drawHighlight(arg2, this.cheapestSlot, is, -16711936);
         flag2 |= this.drawHighlight(arg2, this.secondCheapestSlot, is, -29696);
         return flag2 | this.drawHighlight(arg2, this.thirdCheapestSlot, is, -52429);
      }
   }

   private void scanSlots(ContainerScreen arg, String string) {
      ArrayList list = new ArrayList();
      Slot slot = null;
      int i = Integer.MAX_VALUE;
      int i2 = ((ChestMenu)arg.getMenu()).getRowCount();
      int i3 = i2 * 9;
      boolean flag = isAuctionTitle(string);

      for (Slot slot2 : ((ChestMenu)arg.getMenu()).slots) {
         if (slot2.index < i3) {
            ItemStack stack = slot2.getItem();
            if (!stack.isEmpty()) {
               List list2 = ItemPriceParser.lines(stack);
               if (!list2.isEmpty() && !containsAny((String)list2.get(0), NAVIGATION_TITLES)) {
                  int i4 = ItemPriceParser.total(stack);
                  if (i4 > 0
                     && (flag || linesContainAny(list2, SELLER_KEYWORDS))
                     && (!this.noThorns.get() || !hasThorns(stack, list2, "шипы", "thorns"))
                     && (!this.onlyUnbreaking5.get() || !isArmor(stack) || hasEnchantLevel(list2, "прочность", "unbreaking", 5))
                     && (!this.onlyProtection5.get() || !isArmor(stack) || hasEnchantLevel(list2, "защита", "protection", 5))
                     && (
                        !this.onlyDepthStrider3.get()
                           || !isBoots(stack)
                           || hasEnchantLevel(list2, "подводная ходьба", "depth strider", 3)
                     )
                     && (!this.onlyFullDurability.get() || !stack.isDamageableItem() || !stack.isDamaged())
                     && !isSold(list2)) {
                     if (i4 < i) {
                        i = i4;
                        slot = slot2;
                     }

                     int i5 = this.pricePerItem.get() && stack.getCount() > 1 ? i4 / stack.getCount() : i4;
                     list.add(new PricedSlot(slot2, i5));
                  }
               }
            }
         }
      }

      Collections.sort(list);
      this.cheapestSlot = list.isEmpty() ? null : ((PricedSlot)list.get(0)).targetSlot;
      this.secondCheapestSlot = list.size() > 1 ? ((PricedSlot)list.get(1)).targetSlot : null;
      this.thirdCheapestSlot = list.size() > 2 ? ((PricedSlot)list.get(2)).targetSlot : null;
      this.minimumSlot = slot;
   }

   private int computeContentHash(ContainerScreen arg) {
      int i = 1;
      int i2 = ((ChestMenu)arg.getMenu()).getRowCount();
      int i3 = i2 * 9;

      for (Slot slot : ((ChestMenu)arg.getMenu()).slots) {
         if (slot.index < i3) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) {
               i = 31 * i + BuiltInRegistries.ITEM.getId(stack.getItem());
               i = 31 * i + stack.getCount();
               if (stack.has(DataComponents.CUSTOM_NAME)) {
                  i = 31 * i + stack.getHoverName().hashCode();
               }

               if (stack.has(DataComponents.LORE)) {
                  i = 31 * i + ((ItemLore)stack.get(DataComponents.LORE)).hashCode();
               }
            }
         }
      }

      return i;
   }

   private boolean drawHighlight(GuiGraphics arg, Slot arg2, int[] is, int i) {
      if (arg2 != null && !arg2.getItem().isEmpty()) {
         int i2 = 1258291200 | i & 16777215;
         int i3 = -1728053248 | i & 16777215;
         int i4 = is[0] + arg2.x;
         int i5 = is[1] + arg2.y;
         int i6 = i4 + 16;
         int i7 = i5 + 16;
         arg.fill(i4, i5, i6, i7, i2);
         arg.fill(i4 - 1, i5 - 1, i6 + 1, i5, i3);
         arg.fill(i4 - 1, i7, i6 + 1, i7 + 1, i3);
         arg.fill(i4 - 1, i5, i4, i7, i3);
         arg.fill(i6, i5, i6 + 1, i7, i3);
         return true;
      } else {
         return false;
      }
   }

   private void clearHighlights() {
      this.cheapestSlot = null;
      this.secondCheapestSlot = null;
      this.thirdCheapestSlot = null;
      this.minimumSlot = null;
   }

   private int[] containerOffset(ContainerScreen arg) {
      int i = ((ChestMenu)arg.getMenu()).getRowCount();
      short s = 176;
      int i2 = 114 + i * 18;
      int i3 = (arg.width - s) / 2;
      int i4 = (arg.height - i2) / 2;
      return new int[]{i3, i4};
   }

   private static boolean isStorageTitle(String string) {
      return containsAny(string, STORAGE_TITLES);
   }

   private static boolean isAuctionTitle(String string) {
      return containsAny(string, AUCTION_TITLES);
   }

   private static String[] normalizeAll(String... strings) {
      String[] texts = new String[strings.length];

      for (int i = 0; i < strings.length; i++) {
         texts[i] = ItemTextNormalizer.title(strings[i]);
      }

      return texts;
   }

   private static boolean containsAny(String string, String[] strings) {
      for (String text : strings) {
         if (string.contains(text)) {
            return true;
         }
      }

      return false;
   }

   private static boolean linesContainAny(List<String> list, String[] strings) {
      for (String text : list) {
         if (containsAny(text, strings)) {
            return true;
         }
      }

      return false;
   }

   private static boolean isSold(List<String> list) {
      for (String text : list) {
         if (!containsAny(text, TIME_KEYWORDS) && (containsAny(text, SOLD_KEYWORDS) || containsAny(text, EXPIRED_KEYWORDS) && !text.contains(EXPIRING_TITLE))) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasThorns(ItemStack arg, List<String> list, String string, String string2) {
      if (linesContainAny(list, normalizeAll(string, string2))) {
         return true;
      } else {
         try {
            ItemEnchantments itemEnchantmentsComponent = (ItemEnchantments)arg.get(DataComponents.ENCHANTMENTS);
            if (itemEnchantmentsComponent != null && itemEnchantmentsComponent.toString().toLowerCase(Locale.ROOT).contains(string2)) {
               return true;
            }

            ItemEnchantments itemEnchantmentsComponent2 = (ItemEnchantments)arg.get(DataComponents.STORED_ENCHANTMENTS);
            if (itemEnchantmentsComponent2 != null && itemEnchantmentsComponent2.toString().toLowerCase(Locale.ROOT).contains(string2)) {
               return true;
            }
         } catch (Throwable throwable) {
         }

         return false;
      }
   }

   private static boolean hasEnchantLevel(List<String> list, String string, String string2, int i) {
      String text = roman(i);
      return linesContainAny(
         list,
         normalizeAll(
            string + " " + i,
            string2 + " " + i,
            string + " " + text,
            string2 + " " + text
         )
      );
   }

   private static String roman(int i) {
      return switch (i) {
         case 1 -> "i";
         case 2 -> "ii";
         case 3 -> "iii";
         case 4 -> "iv";
         case 5 -> "v";
         default -> String.valueOf(i);
      };
   }

   private static boolean isArmor(ItemStack arg) {
      return isHelmet(arg) || isChestplate(arg) || isLeggings(arg) || isBoots(arg);
   }

   private static boolean isHelmet(ItemStack arg) {
      return arg.is(Items.NETHERITE_HELMET)
         || arg.is(Items.DIAMOND_HELMET)
         || arg.is(Items.IRON_HELMET)
         || arg.is(Items.GOLDEN_HELMET)
         || arg.is(Items.CHAINMAIL_HELMET)
         || arg.is(Items.LEATHER_HELMET)
         || arg.is(Items.TURTLE_HELMET);
   }

   private static boolean isChestplate(ItemStack arg) {
      return arg.is(Items.NETHERITE_CHESTPLATE)
         || arg.is(Items.DIAMOND_CHESTPLATE)
         || arg.is(Items.IRON_CHESTPLATE)
         || arg.is(Items.GOLDEN_CHESTPLATE)
         || arg.is(Items.CHAINMAIL_CHESTPLATE)
         || arg.is(Items.LEATHER_CHESTPLATE);
   }

   private static boolean isLeggings(ItemStack arg) {
      return arg.is(Items.NETHERITE_LEGGINGS)
         || arg.is(Items.DIAMOND_LEGGINGS)
         || arg.is(Items.IRON_LEGGINGS)
         || arg.is(Items.GOLDEN_LEGGINGS)
         || arg.is(Items.CHAINMAIL_LEGGINGS)
         || arg.is(Items.LEATHER_LEGGINGS);
   }

   private static boolean isBoots(ItemStack arg) {
      return arg.is(Items.NETHERITE_BOOTS)
         || arg.is(Items.DIAMOND_BOOTS)
         || arg.is(Items.IRON_BOOTS)
         || arg.is(Items.GOLDEN_BOOTS)
         || arg.is(Items.CHAINMAIL_BOOTS)
         || arg.is(Items.LEATHER_BOOTS);
   }
}
