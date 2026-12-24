package jldlc.modules.player;

import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.AutoCollectorPanel;
import jldlc.internal.HudManager;
import jldlc.internal.CollectorItemRule;
import jldlc.internal.CollectorCatalog;
import jldlc.internal.ItemLoreView;
import jldlc.internal.ItemPriceParser;
import jldlc.internal.ItemTextNormalizer;
import jldlc.internal.PagePrice;
import jldlc.internal.LotShortlist;
import jldlc.internal.ClickDelaySampler;
import jldlc.internal.EnchantState;
import jldlc.internal.EnchantRule;
import jldlc.internal.CooldownTimer;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.internal.InputHold;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.network.chat.Component;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;

public class AutoCollector extends Module {
   private static AutoCollector mkm;
   private static final String[] NEXT_PAGE_KEYWORDS = new String[]{
      "следующ", "впер", "»", "→"
   };
   private static final String[] PREV_PAGE_KEYWORDS = new String[]{
      "предыдущ", "назад", "«", "←"
   };
   private static final String BUY_KEYWORD = "купить";
   private static final String[] CONFIRM_TITLES = new String[]{
      "подтверждение покупки", "подозрительная цена"
   };
   private static final Pattern PAGE_PATTERN = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
   private static final int WARMUP_TICKS = 200;
   private static final long PAGE_FLIP_MS = 1500L;
   private static final long CONFIRM_TIMEOUT_MS = 1400L;
   private static final int MAX_BUY_ATTEMPTS = 4;
   private static final int MAX_SAME_PAGE_CLICKS = 2;
   private static final int MAX_PAGER_RETRIES = 6;
   private static final long STUCK_TIMEOUT_MS = 3000L;
   private static final int MIN_SCAN_PAGES = 3;
   private static final int MAX_SEARCH_RETRIES = 3;
   private static final int MAX_PAGER_CLICKS = 40;
   private static final int MAX_PAGE_MISMATCHES = 3;
   private static final long DEFER_MIN_MS = 90000L;
   private static final long DEFER_MAX_MS = 210000L;
   private static final long REVISIT_DELAY_MS = 2500L;
   private static final double MAX_SEARCH_TOKENS = 6.0;
   private static final long TOKEN_REFILL_MS = 4000L;
   private static final int OWNED_REFRESH_TICKS = 4;
   private static final int AFK_MIN_TICKS = 24;
   private static final int AFK_MAX_TICKS = 54;
   private static final int AFK_KEY_MIN_TICKS = 4;
   private static final int AFK_KEY_MAX_TICKS = 12;
   private static final int REJECT_NONE = 0;
   private static final int REJECT_CONDITIONS = 1;
   private static final int REJECT_POTION = 2;
   private static final int REJECT_BOUGHT = 3;
   private static final int REJECT_NO_PRICE = 4;
   private static final int REJECT_GLINT = 5;
   private static final int REJECT_DURABILITY = 6;
   private static final int REJECT_LOT_SIZE = 7;
   private final ActionButtonsSetting workButtons = this.add(
      new ActionButtonsSetting(
         "Work",
         new ActionButton("Start", Icons.PLAY, this::start),
         new ActionButton("Stop", Icons.PAUSE, this::stop)
      )
   );
   private final ActionButtonsSetting listButtons = this.add(
      new ActionButtonsSetting(
         "Item list", new ActionButton("Edit list", Icons.PENCIL, AutoCollectorPanel::open)
      )
   );
   private final BoolSetting notify = this.add(new BoolSetting("Notify", true));
   private final LotShortlist shortlist = new LotShortlist();
   private final ClickDelaySampler delays = new ClickDelaySampler();
   private final CooldownTimer actionTimer = new CooldownTimer();
   private final CooldownTimer openTimer = new CooldownTimer();
   private final CooldownTimer flipTimer = new CooldownTimer();
   private final CooldownTimer stuckTimer = new CooldownTimer();
   private final CooldownTimer searchTimer = new CooldownTimer();
   private final CooldownTimer revisitTimer = new CooldownTimer();
   private final InputHold inputHold = new InputHold();
   private CollectorItemRule currentRule;
   private boolean running;
   private String query = "";
   private boolean nameFallbackUsed;
   private int seenMatches;
   private int searchRetries;
   private final Map<CollectorItemRule, Long> deferredUntil = new HashMap<>();
   private boolean deferredNoticeShown;
   private double searchTokens = 6.0;
   private long lastRefillTime = System.currentTimeMillis();
   private int clickedPage = -1;
   private ClickType pageClickType = ClickType.PICKUP;
   private boolean pagerWorks;
   private int samePageClicks;
   private int pageMismatches;
   private int pagerClicks;
   private int pagerRetries;
   private int containerId = -1;
   private int ownedCount;
   private int ownedRefreshIn;
   private int maxLotSize;
   private ItemStack potionSample = ItemStack.EMPTY;
   private boolean inConfirmWindow;
   private int buyAttempts;
   private boolean justBought;
   private int purchaseContainerId = -1;
   private final int[] rejectCounts = new int[8];
   private boolean escWasDown;
   private int afkTicks;
   private int afkKeyTicks;
   private int afkKeyIndex = -1;
   private float afkYaw;
   private float afkPitch;
   private volatile boolean chatBought;
   private volatile boolean chatNoCoins;
   private volatile boolean chatAfkMode;

   public AutoCollector() {
      super("AutoCollector", "Buys your listed items on /ah", Category.PLAYER);
      mkm = this;
   }

   public static AutoCollector get() {
      return mkm;
   }

   public static CollectorItemRule collecting() {
      AutoCollector autoCollector = mkm;
      return autoCollector != null && autoCollector.isEnabled() ? autoCollector.currentRule : null;
   }

   public static boolean busy() {
      AutoCollector autoCollector = mkm;
      return autoCollector != null && autoCollector.isEnabled() && autoCollector.currentRule != null;
   }

   public static void onMessage(Component arg) {
      AutoCollector autoCollector = mkm;
      if (autoCollector != null && autoCollector.isEnabled() && autoCollector.currentRule != null && arg != null) {
         String text = arg.getString().toLowerCase();
         if (text.contains("этот товар уже купили")) {
            autoCollector.chatBought = true;
         } else if (text.contains("не хватает монет")) {
            autoCollector.chatNoCoins = true;
         } else if (text.contains("недоступна в режиме afk")) {
            autoCollector.chatAfkMode = true;
         }
      }
   }

   @Override
   protected void onEnable() {
      this.reset();
      this.mpl(
         Localization.s(
            "Press Start. It buys the cheapest fitting lots — watch your balance",
            "Нажмите «Запустить». Берёт самые дешёвые подходящие лоты — следите за балансом"
         ),
         true
      );
   }

   @Override
   protected void onDisable() {
      this.reset();
      this.inputHold.release(this.mc);
      this.releaseAfkKeys();
   }

   private void start() {
      if (this.mc.player != null) {
         if (!this.isEnabled()) {
            this.setEnabled(true);
         }

         if (CollectorCatalog.activeCount() == 0) {
            this.mpl(
               Localization.s(
                  "The list has no items switched on",
                  "В списке не включено ни одного предмета"
               ),
               false
            );
         } else {
            this.running = true;
            this.deferredUntil.clear();
            this.delays.reset();
            this.currentRule = null;
            this.nextRule();
            this.searchTimer.arm(this.delays.draw(0));
         }
      }
   }

   private void stop() {
      if (this.currentRule != null || this.running) {
         this.stopWork();
         this.mpl(Localization.s("Stopped", "Работа остановлена"), false);
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.inputHold.release(arg);
      if (arg.player != null) {
         if (this.currentRule != null && arg.screen instanceof AbstractContainerScreen) {
            this.inputHold.hold(arg);
         }

         this.afkWiggle(arg);
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (arg.player != null && arg.level != null) {
         if (!(arg.screen instanceof ContainerScreen)) {
            this.containerId = -1;
            this.clickedPage = -1;
         }

         this.handleChatFlags();
         if (this.currentRule == null) {
            this.revisitDeferred();
         } else if (!this.stoppedByEsc(arg)) {
            if (arg.player.getInventory().getFreeSlot() == -1) {
               this.mpl(
                  Localization.s(
                     "No free inventory slots",
                     "Нет свободных слотов в инвентаре"
                  ),
                  false
               );
               this.closeAndReset();
               this.stopWork();
            } else {
               this.refreshOwned(false);
               this.drive();
            }
         }
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      if (this.currentRule != null && arg.player != null) {
         if (arg.getFramerateLimitTracker() != null) {
            arg.getFramerateLimitTracker().onInputReceived();
         }

         this.drive();
      }
   }

   private void drive() {
      if (this.currentRule != null && !this.query.isEmpty() && this.mc.player != null && this.mc.getConnection() != null) {
         if (this.mc.screen instanceof ContainerScreen genericContainerScreen) {
            this.handleAuctionWindow(genericContainerScreen);
         } else if (this.mc.screen == null && this.afkTicks <= 0) {
            if (this.mc.player.tickCount >= 200 && this.searchTimer.ready()) {
               if (this.searchRetries >= 3) {
                  this.deferRule();
               } else if (this.tryAcquireSearch()) {
                  this.mc.getConnection().sendCommand("ah search " + this.query);
                  this.searchTimer.arm(this.delays.draw(4, this.searchBackoff()));
                  this.seenMatches = 0;
                  this.searchRetries++;
               }
            }
         }
      }
   }

   private void handleChatFlags() {
      if (this.chatAfkMode) {
         this.chatAfkMode = false;
         this.afkTicks = ThreadLocalRandom.current().nextInt(24, 54);
         this.afkKeyTicks = 0;
      }

      if (this.chatBought) {
         this.chatBought = false;
         this.searchRetries = Math.max(0, this.searchRetries - 1);
         this.resetPager();
      }

      if (this.chatNoCoins) {
         this.chatNoCoins = false;
         if (this.currentRule != null) {
            this.mpl(Localization.s("Out of coins", "Не хватает монет на аккаунте"), false);
            this.closeAndReset();
            this.stopWork();
         }
      }
   }

   private void afkWiggle(Minecraft arg) {
      if (this.afkTicks > 0) {
         if (arg.screen != null) {
            this.afkTicks = 0;
            this.releaseAfkKeys();
         } else {
            this.afkTicks--;
            ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
            if (--this.afkKeyTicks <= 0) {
               this.afkKeyTicks = threadLocalRandom.nextInt(4, 12);
               this.afkKeyIndex = threadLocalRandom.nextInt(5);
            }

            KeyMapping[] keyBindings = moveKeys(arg.options);

            for (int i = 0; i < keyBindings.length; i++) {
               keyBindings[i].setDown(this.afkKeyIndex == i);
            }

            this.afkYaw = this.afkYaw * 0.85F + (float)threadLocalRandom.nextGaussian() * 0.9F;
            this.afkPitch = this.afkPitch * 0.85F + (float)threadLocalRandom.nextGaussian() * 0.45F;
            float f2 = arg.player.getXRot();
            float f = !(f2 + this.afkPitch > 80.0F) && !(f2 + this.afkPitch < -80.0F) ? this.afkPitch : -this.afkPitch;
            arg.player.turn(this.afkYaw / 0.15, f / 0.15);
            if (this.afkTicks == 0) {
               this.releaseAfkKeys();
            }
         }
      }
   }

   private void releaseAfkKeys() {
      if (this.afkKeyIndex >= 0 && this.mc.options != null && this.mc.getWindow() != null) {
         this.afkKeyIndex = -1;

         for (KeyMapping keyBinding : moveKeys(this.mc.options)) {
            keyBinding.setDown(KeyCodes.isPhysicallyDown(this.mc, keyBinding));
         }
      }
   }

   private static KeyMapping[] moveKeys(Options arg) {
      return new KeyMapping[]{arg.keyUp, arg.keyDown, arg.keyLeft, arg.keyRight};
   }

   private void handleAuctionWindow(ContainerScreen arg) {
      AbstractContainerMenu handler = arg.getMenu();
      String text = ItemTextNormalizer.title(arg.getTitle().getString());
      if (handler.containerId != this.containerId) {
         this.containerId = handler.containerId;
         this.openTimer.arm(this.delays.draw(0));
         this.stuckTimer.restart();
         if (this.clickedPage >= 0) {
            this.pagerWorks = true;
            this.samePageClicks = 0;
            this.pageMismatches = 0;
            this.clickedPage = -1;
         }
      } else if (InputHold.serverIdle(this.mc.player)) {
         if (isConfirmTitle(text)) {
            if (this.inConfirmWindow) {
               if (this.actionTimer.elapsed(1400L)) {
                  this.inConfirmWindow = false;
                  if (++this.buyAttempts >= 4) {
                     this.mpl(
                        Localization.s(
                           "No buy button in the confirm window",
                           "В окне подтверждения нет кнопки покупки"
                        ),
                        false
                     );
                     this.buyAttempts = 0;
                     this.closeAndReset();
                  }
               }
            } else {
               if (this.openTimer.ready() && this.actionTimer.ready()) {
                  Slot slot = findSlotByText(containerSlots(handler), "купить");
                  if (slot != null) {
                     this.clickSlot(handler, slot.index, ClickType.QUICK_MOVE);
                     this.inConfirmWindow = true;
                  } else if (++this.buyAttempts >= 4) {
                     this.mpl(
                        Localization.s(
                           "No buy button in the confirm window",
                           "В окне подтверждения нет кнопки покупки"
                        ),
                        false
                     );
                     this.buyAttempts = 0;
                     this.closeAndReset();
                  }

                  this.actionTimer.arm(this.delays.draw(3));
               }
            }
         } else if (!text.contains(ItemTextNormalizer.title(this.query))) {
            this.closeAndReset();
         } else {
            this.inConfirmWindow = false;
            this.buyAttempts = 0;
            if (this.justBought) {
               if (handler.containerId == this.purchaseContainerId && !this.actionTimer.elapsed(1400L)) {
                  return;
               }

               this.justBought = false;
               this.refreshOwned(true);
               if (this.ownedCount < this.currentRule.count()) {
                  this.closeAndReset();
                  this.searchTimer.arm(this.delays.draw(6));
                  return;
               }
            }

            if (this.ownedCount >= this.currentRule.count()) {
               if (this.actionTimer.ready()) {
                  this.mpl(
                     Localization.s("Collected: ", "Предмет собран: ") + this.currentRule.name(),
                     true
                  );
                  this.nextRule();
                  this.closeAndReset();
               }
            } else if (this.openTimer.ready() && this.actionTimer.ready()) {
               int[] is = parsePages(handler, text);
               int i = is[0];
               int i2 = is[1];
               boolean flag = !hasItems(containerSlots(handler)) || i2 > 1 && !hasItems(lotSlots(handler)) || is[2] == 0 && (this.shortlist.target() != null || this.clickedPage >= 0);
               if (flag) {
                  if (this.stuckTimer.elapsed(3000L)) {
                     this.rescan();
                  }
               } else {
                  this.stuckTimer.restart();
                  if (!this.awaitPageFlip(i)) {
                     Arrays.fill(this.rejectCounts, 0);
                     this.actionTimer.arm(this.delays.draw(1));
                     this.scanOrBuy(handler, i, i2);
                  }
               }
            }
         }
      }
   }

   private static boolean isConfirmTitle(String string) {
      for (String text : CONFIRM_TITLES) {
         if (string.contains(text)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasItems(List<Slot> list) {
      for (Slot slot : list) {
         if (!slot.getItem().isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private void scanOrBuy(AbstractContainerMenu arg, int i, int j) {
      int i2 = Math.min(16, j);
      PagePrice pfw2 = this.shortlist.target();
      if (pfw2 != null) {
         if (pfw2.page() > j) {
            this.mpl(
               Localization.s("The lot is gone, scanning again", "Оффер пропал, пересканирую"), false
            );
            this.resetPager();
         } else if (i == pfw2.page()) {
            Slot slot3 = null;
            int i4 = Integer.MAX_VALUE;

            for (Slot slot2 : lotSlots(arg)) {
               if (this.matches(slot2.getItem())) {
                  int i3 = ItemPriceParser.of(slot2.getItem());
                  if (i3 <= pfw2.price() && i3 < i4) {
                     slot3 = slot2;
                     i4 = i3;
                  }
               }
            }

            if (slot3 != null) {
               this.buySlot(arg, slot3.index);
            } else {
               this.mpl(
                  Localization.s(
                     "The lot is gone, scanning again",
                     "Оффер пропал, пересканирую"
                  ),
                  false
               );
               if (this.shortlist.dropTarget() == null) {
                  this.rescan();
               }
            }
         } else {
            this.flipPage(arg, i, i < pfw2.page() ? NEXT_PAGE_KEYWORDS : PREV_PAGE_KEYWORDS);
         }
      } else {
         if (this.shortlist.markPage(i)) {
            for (Slot slot : lotSlots(arg)) {
               if (this.matches(slot.getItem())) {
                  this.shortlist.offer(i, ItemPriceParser.of(slot.getItem()));
               }
            }
         }

         if (i >= i2 || i >= 3 && this.shortlist.enough()) {
            if (!this.shortlist.choose(i)) {
               this.rescan();
            }
         } else {
            this.flipPage(arg, i, NEXT_PAGE_KEYWORDS);
         }
      }
   }

   private static int[] parsePages(AbstractContainerMenu arg, String string) {
      int[] is = parsePageText(string);
      if (is == null) {
         for (Slot slot : hotbarSlots(arg)) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) {
               is = parsePageText(ItemTextNormalizer.title(stack.getHoverName().getString()));
               if (is != null) {
                  break;
               }
            }
         }
      }

      if (is == null) {
         return new int[]{1, 1, 0};
      } else {
         int i = Math.max(1, is[1]);
         return new int[]{Math.min(Math.max(1, is[0]), i), i, 1};
      }
   }

   private static int[] parsePageText(String string) {
      Matcher matcher2 = PAGE_PATTERN.matcher(string);

      while (matcher2.find()) {
         try {
            return new int[]{Integer.parseInt(matcher2.group(1)), Integer.parseInt(matcher2.group(2))};
         } catch (NumberFormatException numberFormatException) {
         }
      }

      return null;
   }

   private boolean awaitPageFlip(int i) {
      if (this.clickedPage < 0) {
         return false;
      } else if (i != this.clickedPage) {
         this.clickedPage = -1;
         this.pagerWorks = true;
         this.samePageClicks = 0;
         this.pageMismatches = 0;
         return false;
      } else if (this.flipTimer.elapsed(1500L)) {
         this.clickedPage = -1;
         this.pageMismatches++;
         if (!this.pagerWorks && ++this.samePageClicks >= 2) {
            this.pageClickType = this.pageClickType == ClickType.PICKUP ? ClickType.QUICK_MOVE : ClickType.PICKUP;
            this.samePageClicks = 0;
         }

         return false;
      } else {
         return true;
      }
   }

   private void flipPage(AbstractContainerMenu arg, int i, String[] strings) {
      if (this.pageMismatches < 3 && ++this.pagerClicks <= 40) {
         Slot slot = findPagerSlot(arg, strings);
         if (slot == null) {
            this.pagerMissing(arg);
         } else {
            this.pagerRetries = 0;
            this.clickSlot(arg, slot.index, this.pageClickType);
            this.clickedPage = i;
            this.flipTimer.restart();
            this.actionTimer.arm(this.delays.draw(2));
         }
      } else {
         this.mpl(
            Localization.s(
               "The pager doesn't respond, searching again",
               "Листалка не отвечает, ищу заново"
            ),
            false
         );
         this.rescan();
      }
   }

   private static Slot findPagerSlot(AbstractContainerMenu arg, String[] strings) {
      for (String text : strings) {
         Slot slot = findSlotByText(hotbarSlots(arg), text);
         if (slot != null) {
            return slot;
         }
      }

      return findSlotByText(lotSlots(arg), strings[0]);
   }

   private static Slot findSlotByText(List<Slot> list, String string) {
      for (Slot slot : list) {
         ItemStack stack = slot.getItem();
         if (!stack.isEmpty() && ItemTextNormalizer.title(stack.getHoverName().getString()).contains(string)) {
            return slot;
         }
      }

      return null;
   }

   private void pagerMissing(AbstractContainerMenu arg) {
      if (++this.pagerRetries < 6) {
         this.actionTimer.arm(this.delays.draw(2));
      } else {
         this.mpl(
            Localization.s(
               "No page buttons in the window",
               "В окне нет кнопки листания страниц"
            ),
            false
         );
         this.pagerRetries = 0;
         this.resetPager();
         Slot slot = this.fallbackLot(arg);
         if (slot != null) {
            this.buySlot(arg, slot.index);
         } else {
            this.rescan();
         }
      }
   }

   private Slot fallbackLot(AbstractContainerMenu arg) {
      int i = Integer.MAX_VALUE;

      for (Slot slot : lotSlots(arg)) {
         if (this.matches(slot.getItem())) {
            i = Math.min(i, ItemPriceParser.of(slot.getItem()));
         }
      }

      if (i == Integer.MAX_VALUE) {
         return null;
      } else {
         int i3 = this.currentRule.count() - this.ownedCount;
         Slot slot4 = null;
         Slot slot2 = null;

         for (Slot slot3 : lotSlots(arg)) {
            if (this.rejectCode(slot3.getItem()) == 0) {
               int i2 = ItemPriceParser.of(slot3.getItem());
               if (i2 <= i * 2) {
                  if (slot2 == null || i2 < ItemPriceParser.of(slot2.getItem())) {
                     slot2 = slot3;
                  }

                  if (slot3.getItem().getCount() >= i3 && (slot4 == null || i2 < ItemPriceParser.of(slot4.getItem()))) {
                     slot4 = slot3;
                  }
               }
            }
         }

         return slot4 != null ? slot4 : slot2;
      }
   }

   private void rescan() {
      this.resetPager();
      this.closeAndReset();
      String text = this.currentRule.item().getName().getString();
      if (this.seenMatches == 0 && !this.nameFallbackUsed && !this.currentRule.hasQuery() && !text.equalsIgnoreCase(this.query)) {
         this.nameFallbackUsed = true;
         this.query = text;
         this.searchRetries = 0;
         this.mpl(
            Localization.s(
                  "Searching by the item name: ",
                  "Ищу по названию предмета: "
               )
               + text,
            false
         );
      } else if (this.searchRetries >= 3) {
         this.deferRule();
         return;
      }

      this.searchTimer.arm(this.delays.draw(4, this.searchBackoff()));
   }

   private void deferRule() {
      this.deferredUntil.put(this.currentRule, System.currentTimeMillis() + ThreadLocalRandom.current().nextLong(90000L, 210000L));
      this.mpl(
         Localization.s("No fitting lot: ", "Нет подходящего лота: ") + this.currentRule.name() + this.rejectSummary(), false
      );
      this.nextRule();
   }

   private void buySlot(AbstractContainerMenu arg, int i) {
      this.clickSlot(arg, i, ClickType.QUICK_MOVE);
      this.purchaseContainerId = arg.containerId;
      this.actionTimer.arm(this.delays.draw(3));
      this.searchTimer.arm(this.delays.draw(6));
      this.resetPager();
      this.justBought = true;
      this.searchRetries = 0;
      this.ownedRefreshIn = 1;
   }

   private void clickSlot(AbstractContainerMenu arg, int i, ClickType arg2) {
      this.mc.gameMode.handleInventoryMouseClick(arg.containerId, i, 0, arg2, this.mc.player);
   }

   private void resetPager() {
      this.shortlist.release();
      this.clickedPage = -1;
      this.pageMismatches = 0;
      this.pagerClicks = 0;
      this.pagerRetries = 0;
   }

   private static List<Slot> containerSlots(AbstractContainerMenu arg) {
      int i = arg instanceof ChestMenu genericContainerScreen ? genericContainerScreen.getRowCount() * 9 : arg.slots.size();
      return arg.slots.subList(0, Math.min(Math.max(i, 0), arg.slots.size()));
   }

   private static List<Slot> lotSlots(AbstractContainerMenu arg) {
      List list = containerSlots(arg);
      return list.size() > 9 ? list.subList(0, list.size() - 9) : list;
   }

   private static List<Slot> hotbarSlots(AbstractContainerMenu arg) {
      List list = containerSlots(arg);
      return list.size() > 9 ? list.subList(list.size() - 9, list.size()) : list;
   }

   private boolean matches(ItemStack arg) {
      int i = this.rejectCode(arg);
      if (this.currentRule != null && arg.is(this.currentRule.item())) {
         this.rejectCounts[i]++;
         this.seenMatches++;
      }

      return i == 0;
   }

   private int rejectCode(ItemStack arg) {
      if (arg.isEmpty() || this.currentRule == null || !this.currentRule.matches(arg, new ItemLoreView(arg))) {
         return 1;
      } else if (!this.currentRule.hasEffects()
         && !this.potionSample.isEmpty()
         && !Objects.equals(arg.get(DataComponents.POTION_CONTENTS), this.potionSample.get(DataComponents.POTION_CONTENTS))) {
         return 2;
      } else if (ItemPriceParser.claimed(arg)) {
         return 3;
      } else if (ItemPriceParser.of(arg) <= 0) {
         return 4;
      } else if (arg.getCount() > this.maxLotSize) {
         return 7;
      } else if (this.currentRule.item() == Items.TOTEM_OF_UNDYING && !this.currentRule.hasAttrs() && arg.hasFoil()) {
         return 5;
      } else {
         Integer num = (Integer)arg.get(DataComponents.DAMAGE);
         int i = arg.getMaxDamage();
         if (num == null || i <= 0) {
            return 0;
         } else if (this.currentRule.item() == Items.ELYTRA) {
            return (float)(i - num) / i >= 0.5F ? 0 : 6;
         } else if (!isArmor(arg)) {
            return 0;
         } else {
            boolean flag = false;

            for (EnchantRule phm2 : this.currentRule.rules()) {
               if (phm2.state() == EnchantState.ON && Enchantments.MENDING.identifier().toString().equals(phm2.key())) {
                  flag = true;
               }
            }

            return !flag && !((float)(i - num) / i >= 0.7F) ? 6 : 0;
         }
      }
   }

   private static boolean isArmor(ItemStack arg) {
      Equippable equippableComponent = (Equippable)arg.get(DataComponents.EQUIPPABLE);
      return equippableComponent != null && equippableComponent.slot().isArmor();
   }

   private String rejectSummary() {
      StringBuilder stringBuilder = new StringBuilder();
      appendCount(stringBuilder, Localization.s(" · conditions ", " · условия "), this.rejectCounts[1]);
      appendCount(stringBuilder, Localization.s(" · other potion ", " · другое зелье "), this.rejectCounts[2]);
      appendCount(stringBuilder, Localization.s(" · already bought ", " · уже куплен "), this.rejectCounts[3]);
      appendCount(stringBuilder, Localization.s(" · no price ", " · нет цены "), this.rejectCounts[4]);
      appendCount(stringBuilder, Localization.s(" · glint ", " · блеск "), this.rejectCounts[5]);
      appendCount(stringBuilder, Localization.s(" · durability ", " · прочность "), this.rejectCounts[6]);
      appendCount(stringBuilder, Localization.s(" · lot size ", " · размер лота "), this.rejectCounts[7]);
      return stringBuilder.toString();
   }

   private static void appendCount(StringBuilder stringBuilder, String string, int i) {
      if (i > 0) {
         stringBuilder.append(string).append(i);
      }
   }

   private void nextRule() {
      List list = CollectorCatalog.items();
      int i = this.currentRule == null ? 0 : list.indexOf(this.currentRule) + 1;
      this.resetPager();
      this.buyAttempts = 0;
      this.inConfirmWindow = false;
      this.justBought = false;
      this.searchRetries = 0;
      this.nameFallbackUsed = false;
      this.seenMatches = 0;
      this.currentRule = this.pickRule(list, Math.max(0, i));
      this.searchTimer.arm(this.delays.draw(5));
      if (this.currentRule != null) {
         this.query = this.currentRule.query();
         this.deferredNoticeShown = false;
         this.refreshOwned(true);
         this.mpl(Localization.s("Collecting: ", "Собираем: ") + this.currentRule.name(), true);
      } else {
         this.query = "";
         if (this.deferredUntil.isEmpty()) {
            if (this.running) {
               this.mpl(
                  Localization.s(
                     "Everything is collected",
                     "Все предметы собраны, работа завершена"
                  ),
                  true
               );
            }

            this.running = false;
         } else if (!this.deferredNoticeShown) {
            this.deferredNoticeShown = true;
            this.mpl(
               Localization.s(
                  "All left items are put off, back to them later",
                  "Все строки отложены, вернусь к ним позже"
               ),
               true
            );
         }
      }
   }

   private CollectorItemRule pickRule(List<CollectorItemRule> list, int i) {
      long l = System.currentTimeMillis();
      this.deferredUntil.values().removeIf(long_ -> long_ <= l);

      for (int i2 = 0; i2 < list.size(); i2++) {
         CollectorItemRule pdr2 = (CollectorItemRule)list.get((i + i2) % list.size());
         if (pdr2.active() && !this.deferredUntil.containsKey(pdr2) && this.countOwned(pdr2) < pdr2.count()) {
            return pdr2;
         }
      }

      return null;
   }

   private void revisitDeferred() {
      if (this.running && !this.deferredUntil.isEmpty() && this.revisitTimer.elapsed(2500L)) {
         this.revisitTimer.restart();
         this.nextRule();
      }
   }

   private void stopWork() {
      this.currentRule = null;
      this.running = false;
      this.deferredNoticeShown = false;
      this.query = "";
      this.deferredUntil.clear();
      this.resetPager();
      this.inConfirmWindow = false;
      this.justBought = false;
      this.searchRetries = 0;
      this.nameFallbackUsed = false;
      this.seenMatches = 0;
   }

   private void reset() {
      this.stopWork();
      this.pageClickType = ClickType.PICKUP;
      this.pagerWorks = false;
      this.samePageClicks = 0;
      this.buyAttempts = 0;
      this.containerId = -1;
      this.afkTicks = 0;
      this.afkKeyTicks = 0;
      this.afkYaw = 0.0F;
      this.afkPitch = 0.0F;
      this.escWasDown = false;
      this.ownedCount = 0;
      this.ownedRefreshIn = 0;
      this.maxLotSize = 0;
      this.potionSample = ItemStack.EMPTY;
      this.chatBought = false;
      this.chatNoCoins = false;
      this.chatAfkMode = false;
   }

   private void refreshOwned(boolean bl) {
      if (this.currentRule != null && (bl || --this.ownedRefreshIn <= 0)) {
         this.ownedRefreshIn = 4;
         this.ownedCount = this.countOwned(this.currentRule);
         this.potionSample = this.currentRule.isPotion() && !this.currentRule.hasEffects() ? this.findSample(this.currentRule) : ItemStack.EMPTY;
         int i = this.currentRule.count() + Math.round(this.currentRule.count() * 0.2F);
         this.maxLotSize = Math.max(i - this.ownedCount, this.currentRule.count());
      }
   }

   private int countOwned(CollectorItemRule arg) {
      if (this.mc.player == null) {
         return 0;
      } else {
         Inventory playerInventory = this.mc.player.getInventory();
         int i = 0;

         for (int i2 = 0; i2 < 41; i2++) {
            ItemStack stack = playerInventory.getItem(i2);
            if (!stack.isEmpty() && arg.matches(stack)) {
               i += stack.getCount();
            }
         }

         return i;
      }
   }

   private ItemStack findSample(CollectorItemRule arg) {
      Inventory playerInventory = this.mc.player.getInventory();

      for (int i = 0; i < 41; i++) {
         ItemStack stack = playerInventory.getItem(i);
         if (!stack.isEmpty() && arg.matches(stack)) {
            return stack;
         }
      }

      return ItemStack.EMPTY;
   }

   private boolean tryAcquireSearch() {
      long l = System.currentTimeMillis();
      this.searchTokens = Math.min(6.0, this.searchTokens + (l - this.lastRefillTime) / 4000.0);
      this.lastRefillTime = l;
      if (this.searchTokens < 1.0) {
         return false;
      } else {
         this.searchTokens--;
         return true;
      }
   }

   private double searchBackoff() {
      return 1 << Math.min(this.searchRetries, 3);
   }

   private void closeAndReset() {
      this.clickedPage = -1;
      this.pagerRetries = 0;
      this.containerId = -1;
      LocalPlayer player = this.mc.player;
      if (player != null && this.mc.screen instanceof ContainerScreen) {
         player.closeContainer();
      }
   }

   private boolean stoppedByEsc(Minecraft arg) {
      boolean flag = KeyCodes.isDown(arg, 256);
      if (arg.screen instanceof ClickGuiScreen) {
         this.escWasDown = flag;
         return false;
      } else if (flag && !this.escWasDown) {
         this.escWasDown = true;
         this.stopWork();
         this.mpl(Localization.s("Stopped by Esc", "Работа остановлена (Esc)"), false);
         return true;
      } else {
         this.escWasDown = flag;
         return false;
      }
   }

   private void mpl(String string, boolean bl) {
      if (this.notify.get()) {
         HudManager.alert(this.getName(), string, bl ? Icons.CHECK : Icons.INFO, bl);
      }
   }
}
