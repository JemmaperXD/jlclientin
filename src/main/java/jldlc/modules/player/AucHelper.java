package jldlc.modules.player;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.HudManager;
import jldlc.internal.AucHelperState;
import jldlc.internal.AuctionRateLimiter;
import jldlc.internal.ItemTextNormalizer;
import jldlc.internal.ClickDelaySampler;
import jldlc.internal.HumanAimController;
import jldlc.internal.MouseSensitivityGrid;
import jldlc.internal.RotationMath;
import jldlc.internal.SilentView;
import jldlc.internal.Icons;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.InputHold;
import jldlc.internal.KeyCodes;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class AucHelper extends Module {
   private static final String SEARCH_COMMAND = "ah search ";
   private static final String SELL_COMMAND = "ah sell ";
   private static final String AH_COMMAND = "ah";
   private static final String STORAGE_KEYWORD = "хранилищ";
   private static final String RELIST_KEYWORD = "перевыстав";
   private static final String AUCTION_KEYWORD = "аукцион";
   private static final String PRICE_KEYWORD = "цен";
   private static final String PRICE_KEYWORD_EN = "price";
   private static final String TAKEN_KEYWORD = "чтобы забрать";
   private static final String STALE_KEYWORD = "не актуал";
   private static final String SELLER_KEYWORD = "продав";
   private static final String OWNER_KEYWORD = "владел";
   private static final String[] RATE_LIMIT_PHRASES = new String[]{
      "не так быстро",
      "слишком быстро",
      "слишком часто",
      "подожди",
      "cooldown"
   };
   private static final String[] ERROR_PHRASES = new String[]{
      "не найд",
      "не существ",
      "нет предмет",
      "лимит",
      "нельзя",
      "запрещ",
      "недостаточно",
      "не хватает",
      "слишком",
      "ошибк",
      "не удал"
   };
   private static final String[] STORAGE_FULL_PHRASES = new String[]{"освобод", "аренд"};
   private static final int INVENTORY_SIZE = 36;
   private static final double PRICE_FLOOR_RATIO = 0.75;
   private static final long PRICE_CACHE_TTL_MS = 180000L;
   private static final long lyr = 120000L;
   private static final long BASE_CLICK_DELAY_MS = 110L;
   private static final long BASE_SCAN_DELAY_MS = 360L;
   private static final long NEXT_SCAN_BASE_MS = 260L;
   private static final long lyv = 4000L;
   private static final long lyw = 4000L;
   private static final long LIMIT_ALERT_THROTTLE_MS = 20000L;
   private static final long BASE_PAUSE_MS = 850L;
   private static final long BASE_SEND_DELAY_MS = 900L;
   private static final long SEND_DELAY_MAX_MS = 3500L;
   private static final double CONFIRM_DELAY_SCALE = 1.4;
   private static final double SEARCH_DELAY_NORM_MS = 1500.0;
   private static final double SEARCH_DELAY_FRACTION = 0.75;
   private static final long SLOW_DOWN_PAUSE_MS = 25000L;
   private static final int lzf = 3;
   private static final long AH_REOPEN_DELAY_MS = 60000L;
   private static final long STORAGE_CLICK_DELAY_MS = 380L;
   private static final double INTERACTION_RANGE = 4.3;
   private static final long CHEST_RETRY_COOLDOWN_MS = 60000L;
   private static final long lzk = 1500L;
   private static final long lzl = 3000L;
   private static final int MAX_LOOT_CLICKS = 64;
   private static final int RESPONSE_NONE = 0;
   private static final int RESPONSE_RATE_LIMIT = 1;
   private static final int RESPONSE_ERROR = 2;
   private static final int RESPONSE_STORAGE_FREED = 3;
   private static final Field YAW_FIELD = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3941",
      "F"
   );
   private static final Field PITCH_FIELD = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3925",
      "F"
   );
   private static AucHelper INSTANCE;
   private final NumberSetting belowMarket = this.add(
      new NumberSetting("Ниже рынка", 5.0, 1.0, 50.0, 1.0).suffix("%")
   );
   private final NumberSetting enchantSimilarityPercent = this.add(
      new NumberSetting("Схожесть чар", 60.0, 0.0, 100.0, 5.0).suffix("%")
   );
   private final BoolSetting includeHotbar = this.add(new BoolSetting("Хотбар тоже", false));
   private final NumberSetting searchesPerMinute = this.add(new NumberSetting("Поисков в минуту", 20.0, 4.0, 40.0, 1.0));
   private final BoolSetting useChests = this.add(new BoolSetting("Из сундуков", true));
   private AucHelperState state = AucHelperState.IDLE;
   private long stateStartTime;
   private long nextActionTime;
   private long rateLimitUntil;
   private long lastCommandTime;
   private long postCommandDelay = -1L;
   private int lastCommandMode = 0;
   private long pendingCommandTime;
   private long nextScanTime;
   private long resultsReadDelay = 360L;
   private long lastNotifyTime;
   private long lastLimitWarnTime;
   private int consecutiveRejects;
   private long sellAtTime;
   private int listingsSincePause;
   private int listingsBeforePause = 8;
   private boolean relistAttempted;
   private ItemStack sellStack = ItemStack.EMPTY;
   private String currentItemKey = "";
   private String searchQuery = "";
   private final Set<String> skippedItems = new HashSet<>();
   private final Map<String, long[]> priceCache = new HashMap<>();
   private int countBeforeSell = -1;
   private int listedCount;
   private int itemMissCount;
   private long sellPrice;
   private boolean finished;
   private int swapSlot = -1;
   private int restoreHotbarSlot = -1;
   private int restoreInvSlot = -1;
   private int savedSelectedSlot = -1;
   private boolean inputHeld;
   private final InputHold inputHold = new InputHold();
   private long nextRelistAt;
   private long storageGuardAt;
   private boolean awaitingResults;
   private int playerContainerId = -1;
   private int resultsContainerId = -1;
   private long resultsOpenTime;
   private int responseCode = 0;
   private String responseText = "";
   private final Map<BlockPos, Long> chestCooldowns = new HashMap<>();
   private BlockPos targetChestPos;
   private BlockPos chestCooldownKey;
   private Vec3 aimPoint;
   private double aimOffsetX;
   private double aimOffsetY;
   private double aimOffsetZ;
   private int lookAroundTicks;
   private long lastUsePressTime;
   private boolean useKeyHeld;
   private int lootClickCount;
   private int lootedCount;
   private int lootStartCount;
   private int lastLootSlot = -1;
   private int lootContainerId = -1;
   private ItemStack[] hotbarSnapshot;
   private final boolean[] hotbarLooted = new boolean[9];
   private boolean looterListWarned;
   private final ClickDelaySampler clickSampler = new ClickDelaySampler();
   private final HumanAimController aimController = new HumanAimController();
   private LocalPlayer aimPlayer;
   private boolean silentAiming;
   private long aimReleaseTime;

   public AucHelper() {
      super(
         "AucHelper",
         "Sells the inventory on the auction under the market by itself",
         Category.PLAYER
      );
      INSTANCE = this;
   }

   public static void onMessage(Component arg) {
      AucHelper aucHelper = INSTANCE;
      if (aucHelper != null && aucHelper.isEnabled()) {
         aucHelper.handleChat(arg);
      }
   }

   @Override
   protected void onEnable() {
      this.reset();
      this.skippedItems.clear();
      this.chestCooldowns.clear();
      this.looterListWarned = false;
      this.clickSampler.reset();
      this.listingsSincePause = 0;
      this.listingsBeforePause = randomPauseInterval();
      this.savedSelectedSlot = this.mc.player == null ? -1 : this.mc.player.getInventory().getSelectedSlot();
      long l = System.currentTimeMillis();
      this.priceCache.values().removeIf(ls -> l - ls[1] > 180000L);
      this.nextScanTime = l + 260L + ThreadLocalRandom.current().nextLong(0L, 340L);
      this.rateLimitUntil = Math.max(this.rateLimitUntil, l + reopenPause());
   }

   @Override
   protected void onDisable() {
      this.reset();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.releaseUseKey();
      LocalPlayer player = arg.player;
      if (player != null && arg.getConnection() != null) {
         if (this.inputHeld) {
            this.inputHold.hold(arg);
         }

         if (this.silentAiming && this.state == AucHelperState.CHEST_OPEN) {
            this.clearPendingClicks();
         }

         if (this.state == AucHelperState.IDLE) {
            Screen screen = arg.screen;
            if (screen == null || screen instanceof AbstractContainerScreen) {
               if (System.currentTimeMillis() >= this.nextScanTime) {
                  if (!this.pickSellItem() && !this.tryLootChest()) {
                     this.finishSelling();
                  }
               }
            }
         } else if (this.state.TIMEOUT_MS > 0L && System.currentTimeMillis() - this.stateStartTime > this.state.TIMEOUT_MS) {
            if (this.state == AucHelperState.RESTORE) {
               this.finishRestore();
            } else if (this.state == AucHelperState.CHEST_OPEN) {
               this.finishChest(System.currentTimeMillis() + 60000L, "Сундук не открылся", false, 0);
            } else if (this.state == AucHelperState.CHEST_LOOT) {
               this.closeOpenContainer();
               this.finishChest(0L, null, true, 2);
            } else if (this.isRelisting()) {
               this.notifyUser("Хранилище не открылось", false);
               this.resumeAfterRelist();
            } else {
               this.abortSale("Аукцион молчит: " + this.searchQuery, false, true);
            }
         } else {
            switch (this.state) {
               case TAKE:
                  this.handleTake();
                  break;
               case SEARCH:
                  this.handleSearch();
                  break;
               case SCAN:
                  this.handleScan();
                  break;
               case SEND:
                  this.handleSend();
                  break;
               case CONFIRM:
                  this.handleConfirm();
                  break;
               case RESTORE:
                  this.handleRestore();
                  break;
               case FULL_WAIT:
                  this.handleFullWait();
                  break;
               case AH_OPEN:
                  this.handleAhOpen();
                  break;
               case AH_STORAGE:
                  this.handleAhStorage();
                  break;
               case AH_RELIST:
                  this.handleAhRelist();
                  break;
               case CHEST_OPEN:
                  this.handleChestOpen();
                  break;
               case CHEST_LOOT:
                  this.handleChestLoot();
            }
         }
      } else {
         if (this.state != AucHelperState.IDLE) {
            this.reset();
         }
      }
   }

   private void handleChat(Component arg) {
      if (this.state != AucHelperState.IDLE && !this.isRelisting() && System.currentTimeMillis() - this.pendingCommandTime <= 4000L) {
         String text = normalizeText(arg.getString());
         if (!text.isEmpty()) {
            if (isStorageFullReply(text)) {
               this.responseCode = 3;
            } else if (containsAny(text, RATE_LIMIT_PHRASES)) {
               this.responseCode = 1;
            } else if (containsAny(text, ERROR_PHRASES)) {
               this.responseText = text.length() > 48 ? text.substring(0, 48) : text;
               this.responseCode = 2;
            }
         }
      }
   }

   private boolean pickSellItem() {
      Inventory playerInventory = this.mc.player.getInventory();

      for (int i = 0; i < 2; i++) {
         int i2 = i == 0 ? 9 : 0;
         int i3 = i == 0 ? 36 : 9;

         for (int i4 = i2; i4 < i3; i4++) {
            if (this.canSellSlot(i4)) {
               ItemStack stack = playerInventory.getItem(i4);
               if (!stack.isEmpty()) {
                  String text = itemKey(stack);
                  if (!this.skippedItems.contains(text)) {
                     String text2 = cleanQuery(stack.getHoverName().getString());
                     if (!text2.isEmpty()) {
                        this.sellStack = stack.copy();
                        this.currentItemKey = text;
                        this.searchQuery = text2;
                        this.countBeforeSell = -1;
                        this.itemMissCount = 0;
                        this.responseCode = 0;
                        this.responseText = "";
                        this.awaitingResults = false;
                        this.resultsReadDelay = 360L + ThreadLocalRandom.current().nextLong(0L, 260L);
                        this.notifyUser("Продаю: " + this.searchQuery, true);
                        this.setState(AucHelperState.TAKE);
                        return true;
                     }

                     this.skippedItems.add(text);
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean canSellSlot(int i) {
      if (i == this.restoreInvSlot) {
         return false;
      } else {
         return i >= 9 ? true : this.includeHotbar.get() || i == this.swapSlot || this.slotHasLoot(i);
      }
   }

   private boolean slotHasLoot(int i) {
      if (!this.hotbarLooted[i]) {
         return false;
      } else if (this.mc.player.getInventory().getItem(i).isEmpty()) {
         this.hotbarLooted[i] = false;
         return false;
      } else {
         return true;
      }
   }

   private void abortSale(String string, boolean bl, boolean bl2) {
      if (bl2 && !this.currentItemKey.isEmpty()) {
         this.skippedItems.add(this.currentItemKey);
      }

      if (string != null) {
         long l = System.currentTimeMillis();
         if (bl || l - this.lastNotifyTime > 4000L) {
            if (!bl) {
               this.lastNotifyTime = l;
            }

            this.notifyUser(string, bl);
         }
      }

      this.awaitingResults = false;
      this.countBeforeSell = -1;
      this.itemMissCount = 0;
      this.responseCode = 0;
      this.responseText = "";
      this.sellStack = ItemStack.EMPTY;
      this.currentItemKey = "";
      this.searchQuery = "";
      this.releaseInput();
      this.nextScanTime = System.currentTimeMillis() + 260L + ThreadLocalRandom.current().nextLong(0L, 300L);
      this.setState(AucHelperState.IDLE);
   }

   private void finishSelling() {
      this.notifyUser(
         this.listedCount > 0 ? "Готово, лотов: " + this.listedCount : "Продавать нечего", this.listedCount > 0
      );
      this.finished = true;
      this.setState(AucHelperState.RESTORE);
   }

   private void handleTake() {
      if (!this.clearScreen()) {
         Inventory playerInventory = this.mc.player.getInventory();
         if (this.canSellSlot(playerInventory.getSelectedSlot()) && isSameItem(this.mc.player.getMainHandItem(), this.sellStack)) {
            this.releaseInput();
            this.setState(AucHelperState.SEARCH);
         } else {
            int i = this.findItemSlot();
            if (i < 0) {
               this.abortSale(null, true, false);
            } else if (i < 9) {
               this.releaseInput();
               if (this.pacingElapsed()) {
                  playerInventory.setSelectedSlot(i);
                  this.setState(AucHelperState.SEARCH);
               }
            } else if (this.readyToClick()) {
               int i2 = this.pickSwapSlot();
               boolean flag = !playerInventory.getItem(i2).isEmpty();
               this.clickSlot(menuSlotOf(i), ClickType.SWAP, i2);
               this.swapSlot = i2;
               if (flag && this.restoreHotbarSlot < 0) {
                  this.restoreHotbarSlot = i2;
                  this.restoreInvSlot = i;
               }
            }
         }
      }
   }

   private void handleSearch() {
      this.releaseInput();
      if (!this.clearScreen()) {
         String text = cleanQuery(this.mc.player.getMainHandItem().getHoverName().getString());
         if (!text.isEmpty()) {
            this.searchQuery = text;
         }

         long l = System.currentTimeMillis();
         long[] ls = this.cachedPrice(this.currentItemKey, l, 180000L);
         if (ls != null) {
            if (ls[0] > 0L) {
               this.setState(AucHelperState.SEND);
            } else {
               this.abortSale("Нет цены: " + this.searchQuery, false, true);
            }
         } else if (this.maySend(l, 0)) {
            this.awaitingResults = true;
            this.resultsContainerId = -1;
            this.resultsOpenTime = 0L;
            this.playerContainerId = this.mc.player.containerMenu == null ? -1 : this.mc.player.containerMenu.containerId;
            this.responseCode = 0;
            this.sendCommand("ah search " + this.searchQuery);
            this.setState(AucHelperState.SCAN);
         }
      }
   }

   private void handleScan() {
      this.releaseInput();
      if (this.responseCode == 3) {
         this.handleStorageFull();
      } else if (this.responseCode == 2) {
         this.handleRefusal();
      } else if (this.responseCode == 1) {
         if (this.handleRateLimit()) {
            this.setState(AucHelperState.SEARCH);
         }
      } else {
         List list = this.collectResults();
         if (list != null) {
            long l = System.currentTimeMillis();
            if (l - this.resultsOpenTime >= this.resultsReadDelay) {
               this.awaitingResults = false;
               this.cachePrices(list, l);
               long[] ls = this.cachedPrice(this.currentItemKey, l, 180000L);
               if (ls != null && ls[0] > 0L) {
                  this.sellAtTime = l + randomDelay(900L, 0.45, 350L, 3500L);
                  this.setState(AucHelperState.SEND);
               } else {
                  this.abortSale("Нет цены: " + this.searchQuery, false, true);
               }
            }
         }
      }
   }

   private List<ItemStack> collectResults() {
      if (this.awaitingResults && this.mc.screen instanceof AbstractContainerScreen) {
         AbstractContainerMenu handler = this.mc.player.containerMenu;
         if (handler instanceof ChestMenu && handler.containerId != this.playerContainerId) {
            int i = handler.slots.size() - 36;
            boolean flag = false;

            for (int i2 = 0; i2 < i && !flag; i2++) {
               flag = !((Slot)handler.slots.get(i2)).getItem().isEmpty();
            }

            if (!flag) {
               return null;
            } else {
               if (handler.containerId != this.resultsContainerId) {
                  this.resultsContainerId = handler.containerId;
                  this.resultsOpenTime = System.currentTimeMillis();
               }

               ArrayList list = new ArrayList(handler.slots.size());

               for (int i3 = 0; i3 < handler.slots.size(); i3++) {
                  list.add(((Slot)handler.slots.get(i3)).getItem().copy());
               }

               return list;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private void cachePrices(List<ItemStack> list, long l) {
      this.cachePrice(this.currentItemKey, this.estimatePrice(list, this.sellStack), l);
      String text = this.searchQuery;
      Inventory playerInventory = this.mc.player.getInventory();

      for (int i = 0; i < 36; i++) {
         if (this.canSellSlot(i)) {
            ItemStack stack = playerInventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == this.sellStack.getItem()) {
               String text2 = itemKey(stack);
               if (!text2.equals(this.currentItemKey) && !this.skippedItems.contains(text2) && text.equals(cleanQuery(stack.getHoverName().getString()))) {
                  this.cachePrice(text2, this.estimatePrice(list, stack), l);
               }
            }
         }
      }
   }

   private void cachePrice(String string, int i, long l) {
      this.priceCache.put(string, new long[]{i > 0 ? i : -1L, l});
   }

   private long[] cachedPrice(String string, long l, long m) {
      long[] ls = this.priceCache.get(string);
      return ls != null && l - ls[1] < m ? ls : null;
   }

   private void handleSend() {
      this.releaseInput();
      long l = System.currentTimeMillis();
      if (l < this.sellAtTime && this.mc.screen instanceof AbstractContainerScreen) {
         this.stateStartTime = l;
      } else if (!this.clearScreen()) {
         if (this.responseCode == 3) {
            this.handleStorageFull();
         } else if (this.responseCode == 2) {
            this.handleRefusal();
         } else {
            long[] ls = this.cachedPrice(this.currentItemKey, l, 300000L);
            if (ls != null && ls[0] > 0L) {
               int i = (int)ls[0];
               ItemStack stack = this.mc.player.getMainHandItem();
               if (!isSameItem(stack, this.sellStack)) {
                  if (++this.itemMissCount > 2) {
                     this.abortSale("Товар пропал из руки", false, true);
                  } else {
                     this.setState(AucHelperState.TAKE);
                  }
               } else if (this.maySend(l, 1)) {
                  int i2 = Math.max(1, stack.getCount());
                  long l2 = (long)Math.floor(i * (1.0 - this.belowMarket.get() / 100.0));
                  if (l2 >= i) {
                     l2 = i - 1L;
                  }

                  this.sellPrice = roundToNines(Math.max(1L, l2) * i2);
                  this.countBeforeSell = this.countSellItem();
                  this.sendCommand("ah sell " + this.sellPrice);
                  this.setState(AucHelperState.CONFIRM);
               }
            } else {
               this.setState(AucHelperState.SEARCH);
            }
         }
      }
   }

   private void handleConfirm() {
      this.releaseInput();
      if (!this.clearScreen()) {
         if (this.responseCode == 3) {
            this.handleStorageFull();
         } else if (this.responseCode == 1) {
            if (this.handleRateLimit()) {
               this.setState(AucHelperState.SEND);
            }
         } else if (this.responseCode == 2) {
            this.handleRefusal();
         } else {
            int i = this.countSellItem();
            if (this.countBeforeSell >= 0 && i < this.countBeforeSell) {
               this.listedCount++;
               this.consecutiveRejects = 0;
               this.itemMissCount = 0;
               this.countBeforeSell = -1;
               this.notifyUser("Выставлено за " + this.sellPrice, true);
               if (++this.listingsSincePause >= this.listingsBeforePause) {
                  this.listingsSincePause = 0;
                  this.listingsBeforePause = randomPauseInterval();
                  this.rateLimitUntil = Math.max(this.rateLimitUntil, System.currentTimeMillis() + randomDelay(3500L, 0.45, 1500L, 12000L));
               }

               if (i > 0) {
                  this.setState(AucHelperState.TAKE);
               } else {
                  this.abortSale(null, true, false);
               }
            }
         }
      }
   }

   private void handleRestore() {
      if (!this.clearScreen()) {
         Inventory playerInventory = this.mc.player.getInventory();
         if (this.restoreHotbarSlot >= 0 && this.restoreInvSlot >= 0) {
            boolean flag = !playerInventory.getItem(this.restoreInvSlot).isEmpty() || !playerInventory.getItem(this.restoreHotbarSlot).isEmpty();
            if (flag) {
               if (!this.readyToClick()) {
                  return;
               }

               this.clickSlot(menuSlotOf(this.restoreInvSlot), ClickType.SWAP, this.restoreHotbarSlot);
            }

            this.restoreHotbarSlot = -1;
            this.restoreInvSlot = -1;
         } else {
            this.releaseInput();
            if (this.savedSelectedSlot >= 0 && this.savedSelectedSlot < 9 && playerInventory.getSelectedSlot() != this.savedSelectedSlot) {
               if (!this.pacingElapsed()) {
                  return;
               }

               playerInventory.setSelectedSlot(this.savedSelectedSlot);
            }

            this.finishRestore();
         }
      }
   }

   private void finishRestore() {
      boolean flag = this.finished;
      this.reset();
      if (flag) {
         this.setEnabled(false);
      }
   }

   private void handleStorageFull() {
      this.responseCode = 0;
      this.responseText = "";
      this.countBeforeSell = -1;
      this.awaitingResults = false;
      this.releaseInput();
      if (this.relistAttempted) {
         this.notifyUser("Слоты лотов заняты, продавать некуда", false);
         this.finishSelling();
      } else {
         long l = System.currentTimeMillis();
         if (l >= this.nextRelistAt) {
            this.setState(AucHelperState.AH_OPEN);
         } else {
            this.notifyUser(
               "Хранилище полно, перевыставлю через "
                  + (this.nextRelistAt - l + 999L) / 1000L
                  + " с",
               false
            );
            this.setState(AucHelperState.FULL_WAIT);
         }
      }
   }

   private void handleFullWait() {
      if (System.currentTimeMillis() >= this.nextRelistAt) {
         this.setState(AucHelperState.AH_OPEN);
      }
   }

   private void handleAhOpen() {
      if (!this.clearScreen()) {
         long l = System.currentTimeMillis();
         if (this.maySend(l, 0)) {
            this.nextRelistAt = l + 60000L + ThreadLocalRandom.current().nextLong(400L, 4000L);
            this.relistAttempted = true;
            this.sendCommand("ah");
            this.setState(AucHelperState.AH_STORAGE);
         }
      }
   }

   private void handleAhStorage() {
      int i = this.findAhButton("хранилищ");
      if (i >= 0 && this.ahClickReady() && this.waitForIdleInput()) {
         this.clickSlot(i, ClickType.PICKUP, 0);
         AuctionRateLimiter.note(0);
         this.setState(AucHelperState.AH_RELIST);
      }
   }

   private void handleAhRelist() {
      int i = this.findAhButton("перевыстав");
      if (i >= 0 && this.ahClickReady() && this.waitForIdleInput()) {
         int i2 = this.countStorageItems();
         if (i2 > 0) {
            this.clickSlot(i, ClickType.PICKUP, 0);
            AuctionRateLimiter.note(0);
            this.notifyUser("Перевыставляю: " + i2, true);
         } else {
            this.notifyUser("Хранилище пустое, слоты заняты лотами", false);
         }

         this.resumeAfterRelist();
      }
   }

   private void resumeAfterRelist() {
      this.releaseInput();
      this.responseCode = 0;
      this.responseText = "";
      long l = System.currentTimeMillis();
      this.pendingCommandTime = 0L;
      this.rateLimitUntil = Math.max(this.rateLimitUntil, l + randomDelay(1600L, 0.35, 900L, 4000L));
      this.nextActionTime = l + 250L + ThreadLocalRandom.current().nextLong(0L, 350L);
      this.setState(this.sellStack.isEmpty() ? AucHelperState.IDLE : AucHelperState.TAKE);
   }

   private boolean isRelisting() {
      return this.state == AucHelperState.FULL_WAIT || this.state == AucHelperState.AH_OPEN || this.state == AucHelperState.AH_STORAGE || this.state == AucHelperState.AH_RELIST;
   }

   private int findAhButton(String string) {
      LocalPlayer player = this.mc.player;
      AbstractContainerMenu handler = player.containerMenu;
      if (this.mc.screen instanceof AbstractContainerScreen && handler != null && handler != player.inventoryMenu) {
         int i = handler.slots.size() - 36;
         if (i < 9) {
            return -1;
         } else {
            for (int i2 = i - 9; i2 < i; i2++) {
               ItemStack stack = ((Slot)handler.slots.get(i2)).getItem();
               if (!stack.isEmpty() && ItemTextNormalizer.title(stack.getHoverName().getString()).contains(string)) {
                  return i2;
               }
            }

            return -1;
         }
      } else {
         return -1;
      }
   }

   private int countStorageItems() {
      AbstractContainerMenu handler = this.mc.player.containerMenu;
      int i = handler.slots.size() - 36;
      int i2 = 0;

      for (int i3 = 0; i3 < i - 9; i3++) {
         if (!((Slot)handler.slots.get(i3)).getItem().isEmpty()) {
            i2++;
         }
      }

      return i2;
   }

   private boolean ahClickReady() {
      if (this.storageGuardAt != 0L) {
         return true;
      } else {
         long l = System.currentTimeMillis();
         this.storageGuardAt = l;
         double d = clamp(1.0 + ThreadLocalRandom.current().nextGaussian() * 0.25, 0.7, 1.9);
         long l2 = (long)(380.0 * d) + ThreadLocalRandom.current().nextLong(10L, 90L);
         this.nextActionTime = Math.max(this.nextActionTime, l + l2);
         return false;
      }
   }

   private boolean tryLootChest() {
      if (!this.useChests.get()) {
         return false;
      } else {
         LocalPlayer player = this.mc.player;
         if (!player.isPassenger() && hasEmptySlot(player.getInventory()) && !this.otherAimEngaged()) {
            long l = System.currentTimeMillis();
            if (ChestLooter.listEmpty()) {
               if (!this.looterListWarned && this.findLootChest(l) != null) {
                  this.looterListWarned = true;
                  this.notifyUser("Список ChestLooter пуст", false);
               }

               return false;
            } else {
               ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
               this.aimOffsetX = (threadLocalRandom.nextDouble() - 0.5) * 0.3;
               this.aimOffsetY = (threadLocalRandom.nextDouble() - 0.5) * 0.25;
               this.aimOffsetZ = (threadLocalRandom.nextDouble() - 0.5) * 0.3;
               BlockPos pos = this.findLootChest(l);
               if (pos == null) {
                  return false;
               } else {
                  this.targetChestPos = pos;
                  this.chestCooldownKey = canonicalChestPos(this.mc.level, pos);
                  this.aimPoint = this.findAimPoint(pos);
                  this.lookAroundTicks = 1 + threadLocalRandom.nextInt(4);
                  this.lastUsePressTime = 0L;
                  this.initAim(player);
                  this.setState(AucHelperState.CHEST_OPEN);
                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   private BlockPos findLootChest(long l) {
      ClientLevel world = this.mc.level;
      LocalPlayer player = this.mc.player;
      Vec3 vec = player.getEyePosition();
      double d = 28.09;
      BlockPos pos = null;
      double d2 = Double.MAX_VALUE;
      int i = player.getBlockX() >> 4;
      int i2 = player.getBlockZ() >> 4;

      for (int i3 = -1; i3 <= 1; i3++) {
         for (int i4 = -1; i4 <= 1; i4++) {
            LevelChunk worldChunk = world.getChunkSource().getChunk(i + i3, i2 + i4, false);
            if (worldChunk != null) {
               for (BlockEntity block : worldChunk.getBlockEntities().values()) {
                  if (block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity) {
                     BlockPos pos2 = block.getBlockPos();
                     if (!(vec.distanceToSqr(Vec3.atCenterOf(pos2)) > d)) {
                        BlockPos pos3 = canonicalChestPos(world, pos2);
                        Long num = this.chestCooldowns.get(pos3);
                        if (num == null || num <= l) {
                           int i5 = ChestLooter.markState(world, pos2);
                           if (i5 != 1 && (i5 != 2 || num != null)) {
                              if (isChestBlocked(world, pos2)) {
                                 this.chestCooldowns.put(pos3, Long.MAX_VALUE);
                              } else {
                                 Vec3 vec2 = this.findAimPoint(pos2);
                                 double d3 = vec2 == null ? Double.MAX_VALUE : vec.distanceToSqr(vec2);
                                 if (d3 <= 18.49 && d3 < d2) {
                                    d2 = d3;
                                    pos = pos2.immutable();
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return pos;
   }

   private void handleChestOpen() {
      LocalPlayer player = this.mc.player;
      long l = System.currentTimeMillis();
      ClientLevel world = this.mc.level;
      if (this.lastUsePressTime > 0L && this.mc.screen instanceof AbstractContainerScreen && this.isTargetChestOpen(world, player.containerMenu, l)) {
         this.beginChestLoot(l);
      } else if (!this.clearScreen()) {
         if (this.targetChestPos != null && isChestBlock(world, this.targetChestPos)) {
            Vec3 vec = player.getEyePosition();
            if (this.aimPoint == null || vec.distanceTo(this.aimPoint) > 4.3) {
               this.aimPoint = this.findAimPoint(this.targetChestPos);
               if (this.aimPoint == null || vec.distanceTo(this.aimPoint) > 4.3) {
                  this.finishChest(l + 60000L, null, false, 0);
                  return;
               }
            }

            this.holdInput();
            float f = MappedFieldAccess.getFloat(YAW_FIELD, player, player.getYRot());
            float f2 = MappedFieldAccess.getFloat(PITCH_FIELD, player, player.getXRot());
            BlockHitResult hit = this.raycast(player, f, f2);
            if (hit != null && this.isTargetChest(world, hit.getBlockPos())) {
               if (this.lookAroundTicks > 0) {
                  this.lookAroundTicks--;
               } else if (l - this.lastUsePressTime > 1500L && !player.isShiftKeyDown() && !player.isUsingItem() && InputHold.serverIdle(player)) {
                  this.pressUseKey();
                  this.lastUsePressTime = l;
               }
            }

            this.aimAt(this.aimPoint, this.aimTolerance(world, this.targetChestPos, this.aimPoint));
         } else {
            this.finishChest(Long.MAX_VALUE, null, false, 0);
         }
      }
   }

   private boolean isTargetChestOpen(Level arg, AbstractContainerMenu arg2, long l) {
      if (arg2 instanceof ChestMenu genericContainerScreen && l - this.lastUsePressTime <= 3000L && this.targetChestPos != null) {
         int i = connectedChestPos(arg, this.targetChestPos) != null ? 6 : 3;
         if (genericContainerScreen.getRowCount() != i) {
            return false;
         } else {
            String text = ItemTextNormalizer.title(this.mc.screen.getTitle().getString());
            return !text.contains("аукцион") && !text.contains("хранилищ");
         }
      } else {
         return false;
      }
   }

   private void beginChestLoot(long l) {
      Inventory playerInventory = this.mc.player.getInventory();
      this.lootContainerId = this.mc.player.containerMenu.containerId;
      this.hotbarSnapshot = new ItemStack[9];

      for (int i = 0; i < 9; i++) {
         this.hotbarSnapshot[i] = playerInventory.getItem(i).copy();
      }

      this.lootClickCount = 0;
      this.lootedCount = 0;
      this.lastLootSlot = -1;
      this.lootStartCount = countWantedItems(playerInventory);
      this.nextActionTime = l + this.clickSampler.draw(0);
      this.setState(AucHelperState.CHEST_LOOT);
   }

   private void handleChestLoot() {
      LocalPlayer player = this.mc.player;
      long l = System.currentTimeMillis();
      AbstractContainerMenu handler = player.containerMenu;
      if (!(this.mc.screen instanceof AbstractContainerScreen) || !(handler instanceof ChestMenu) || handler.containerId != this.lootContainerId) {
         this.finishChest(l + 15000L, null, true, this.lootedCount > 0 ? 2 : 0);
      } else if (l >= this.nextActionTime && InputHold.serverIdle(player)) {
         Inventory playerInventory = player.getInventory();
         if (this.lootClickCount >= 4 && this.lootClickCount % 4 == 0 && countWantedItems(playerInventory) <= this.lootStartCount) {
            this.closeOpenContainer();
            this.finishChest(Long.MAX_VALUE, "Сундук не отдаёт вещи", false, 2);
         } else {
            int i = handler.slots.size() - 36;
            int i2 = -1;
            double d = Double.MAX_VALUE;
            boolean flag = false;

            for (int i3 = 0; i3 < i; i3++) {
               ItemStack stack = ((Slot)handler.slots.get(i3)).getItem();
               if (!stack.isEmpty() && !this.skippedItems.contains(itemKey(stack)) && ChestLooter.wantsItem(stack.getItem())) {
                  if (!hasRoomFor(playerInventory, stack)) {
                     flag = true;
                  } else {
                     double d2 = this.lastLootSlot < 0 ? i3 * 0.01 : slotDistance(this.lastLootSlot, i3);
                     if (d2 < d) {
                        d = d2;
                        i2 = i3;
                     }
                  }
               }
            }

            if (i2 >= 0 && this.lootClickCount < 64) {
               this.mc.gameMode.handleInventoryMouseClick(handler.containerId, i2, 0, ClickType.QUICK_MOVE, player);
               this.lootedCount++;
               this.lastLootSlot = i2;
               this.nextActionTime = l + this.clickSampler.draw(this.lootClickCount++ == 0 ? 1 : 2);
            } else {
               boolean flag2 = flag || i2 >= 0;
               this.closeOpenContainer();
               this.finishChest(flag2 ? 0L : Long.MAX_VALUE, this.lootedCount > 0 ? "Из сундука: " + this.lootedCount : null, true, flag2 ? 2 : 1);
            }
         }
      }
   }

   private void finishChest(long l, String string, boolean bl, int i) {
      if (this.chestCooldownKey != null) {
         this.chestCooldowns.put(this.chestCooldownKey, l);
      }

      if (i != 0 && this.targetChestPos != null) {
         ChestLooter.markFromOutside(this.mc.level, this.targetChestPos, i == 2);
      }

      if (bl && this.hotbarSnapshot != null) {
         Inventory playerInventory = this.mc.player.getInventory();

         for (int i2 = 0; i2 < 9; i2++) {
            if (this.hotbarSnapshot[i2].isEmpty() && !playerInventory.getItem(i2).isEmpty()) {
               this.hotbarLooted[i2] = true;
            }
         }
      }

      if (string != null) {
         this.notifyUser(string, bl);
      }

      this.releaseAim();
      this.releaseInput();
      this.targetChestPos = null;
      this.chestCooldownKey = null;
      this.aimPoint = null;
      this.lastUsePressTime = 0L;
      this.hotbarSnapshot = null;
      this.nextScanTime = System.currentTimeMillis() + this.clickSampler.draw(0);
      this.setState(AucHelperState.IDLE);
   }

   private void closeOpenContainer() {
      LocalPlayer player = this.mc.player;
      if (player.containerMenu != player.inventoryMenu) {
         player.closeContainer();
      }
   }

   private BlockHitResult raycast(LocalPlayer arg, float f, float g) {
      Vec3 vec = arg.getEyePosition();
      Vec3 vec2 = Vec3.directionFromRotation(g, f);
      Vec3 vec3 = vec.add(vec2.scale(arg.blockInteractionRange()));
      BlockHitResult hit = this.mc.level.clip(new ClipContext(vec, vec3, Block.OUTLINE, Fluid.NONE, arg));
      return hit.getType() == Type.BLOCK ? hit : null;
   }

   private void pressUseKey() {
      Options options = this.mc.options;
      if (options != null) {
         options.keyUse.setDown(true);
         this.useKeyHeld = true;
      }
   }

   private void releaseUseKey() {
      if (this.useKeyHeld) {
         this.useKeyHeld = false;
         if (this.mc.options != null && this.mc.getWindow() != null) {
            this.mc.options.keyUse.setDown(KeyCodes.isPhysicallyDown(this.mc, this.mc.options.keyUse));
         }
      }
   }

   private void clearPendingClicks() {
      Options options = this.mc.options;
      if (options != null) {
         while (options.keyAttack.consumeClick()) {
         }

         while (options.keyUse.consumeClick()) {
         }
      }
   }

   private void holdInput() {
      if (!this.inputHeld) {
         this.inputHeld = true;
         this.inputHold.hold(this.mc);
      }
   }

   private void initAim(LocalPlayer arg) {
      if (this.aimPlayer != arg) {
         this.aimPlayer = arg;
         this.aimController.personalize(hashString(arg.getGameProfile().name()));
      }

      if (!this.silentAiming) {
         boolean flag = SilentView.INSTANCE.engaged();
         float f = flag ? MappedFieldAccess.getFloat(YAW_FIELD, arg, arg.getYRot()) : arg.getYRot();
         float f2 = flag ? MappedFieldAccess.getFloat(PITCH_FIELD, arg, arg.getXRot()) : arg.getXRot();
         this.aimController.reset(f, f2);
      }
   }

   private void aimAt(Vec3 arg, double d) {
      float[] fs = RotationMath.calculateAngle(arg);
      this.aimController.setMouseStep(MouseSensitivityGrid.step());
      this.aimController.aim(fs[0], fs[1], d);
      SilentView.INSTANCE.set(this, this.aimController.getYaw(), Mth.clamp(this.aimController.getPitch(), -90.0F, 90.0F));
      this.silentAiming = true;
   }

   private void releaseAim() {
      if (this.silentAiming) {
         this.silentAiming = false;
         this.aimReleaseTime = System.currentTimeMillis();
         SilentView.INSTANCE.release(this.mc.player);
      }
   }

   private boolean otherAimEngaged() {
      return !this.silentAiming && SilentView.INSTANCE.engaged() && System.currentTimeMillis() - this.aimReleaseTime > 1000L;
   }

   private static long hashString(String string) {
      long l = 1125899906842597L;
      if (string != null) {
         for (int i = 0; i < string.length(); i++) {
            l = l * 31L + Character.toLowerCase(string.charAt(i));
         }
      }

      return l;
   }

   private Vec3 findAimPoint(BlockPos arg) {
      LocalPlayer player = this.mc.player;
      ClientLevel world = this.mc.level;
      Vec3 vec = player.getEyePosition();
      Vec3 vec2 = Vec3.atCenterOf(arg);
      BlockPos pos = connectedChestPos(world, arg);
      Vec3[] vecs = new Vec3[]{
         vec2.add(this.aimOffsetX, this.aimOffsetY, this.aimOffsetZ),
         vec2.add(0.0, 0.3, 0.0),
         vec2.add(0.0, -0.2, 0.0),
         vec2.add(0.3, 0.0, 0.0),
         vec2.add(-0.3, 0.0, 0.0),
         vec2.add(0.0, 0.0, 0.3),
         vec2.add(0.0, 0.0, -0.3)
      };

      for (Vec3 vec3 : vecs) {
         BlockHitResult hit = world.clip(new ClipContext(vec, vec3, Block.OUTLINE, Fluid.NONE, player));
         if (hit.getType() == Type.BLOCK && (hit.getBlockPos().equals(arg) || hit.getBlockPos().equals(pos))) {
            return vec3;
         }
      }

      return null;
   }

   private double aimTolerance(Level arg, BlockPos arg2, Vec3 arg3) {
      VoxelShape voxelShape = arg.getBlockState(arg2).getShape(arg, arg2);
      AABB box = voxelShape.isEmpty() ? new AABB(arg2) : voxelShape.bounds().move(arg2);
      double d = Math.min(
         Math.min(
            Math.min(arg3.x - box.minX, box.maxX - arg3.x),
            Math.min(arg3.y - box.minY, box.maxY - arg3.y)
         ),
         Math.min(arg3.z - box.minZ, box.maxZ - arg3.z)
      );
      if (d <= 0.02) {
         return 0.25;
      } else {
         double d2 = Math.max(0.5, this.mc.player.getEyePosition().distanceTo(arg3));
         return Mth.clamp(Math.toDegrees(Math.atan2(d, d2)) * 0.55, 0.25, 4.0);
      }
   }

   private boolean isTargetChest(Level arg, BlockPos arg2) {
      return arg2 != null && this.targetChestPos != null ? arg2.equals(this.targetChestPos) || arg2.equals(connectedChestPos(arg, this.targetChestPos)) : false;
   }

   private static boolean isChestBlock(Level arg, BlockPos arg2) {
      BlockEntity block = arg.getBlockEntity(arg2);
      return block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity;
   }

   private static BlockPos connectedChestPos(Level arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      return state.getBlock() instanceof ChestBlock
            && state.hasProperty(ChestBlock.TYPE)
            && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
         ? arg2.relative(ChestBlock.getConnectedDirection(state))
         : null;
   }

   private static BlockPos canonicalChestPos(Level arg, BlockPos arg2) {
      BlockPos pos = connectedChestPos(arg, arg2);
      return (pos != null && pos.asLong() < arg2.asLong() ? pos : arg2).immutable();
   }

   private static boolean isChestBlocked(Level arg, BlockPos arg2) {
      if (!(arg.getBlockState(arg2).getBlock() instanceof ChestBlock)) {
         return false;
      } else {
         BlockPos pos = connectedChestPos(arg, arg2);
         return ChestBlock.isChestBlockedAt(arg, arg2) || pos != null && ChestBlock.isChestBlockedAt(arg, pos);
      }
   }

   private static int countWantedItems(Inventory arg) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = arg.getItem(i2);
         if (!stack.isEmpty() && ChestLooter.wantsItem(stack.getItem())) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private static double slotDistance(int i, int j) {
      int i2 = i % 9 - j % 9;
      int i3 = i / 9 - j / 9;
      return Math.sqrt(i2 * i2 + i3 * i3);
   }

   private static boolean hasRoomFor(Inventory arg, ItemStack arg2) {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = arg.getItem(i);
         if (stack.isEmpty()) {
            return true;
         }

         if (stack.getCount() < stack.getMaxStackSize() && ItemStack.isSameItemSameComponents(stack, arg2)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasEmptySlot(Inventory arg) {
      for (int i = 0; i < 36; i++) {
         if (arg.getItem(i).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private int estimatePrice(List<ItemStack> list, ItemStack arg) {
      int i = this.typicalUnitPrice(list, arg, 0);
      if (i <= 0) {
         i = this.typicalUnitPrice(list, arg, 1);
      }

      if (i <= 0 && enchantmentsOf(arg).isEmpty()) {
         i = this.typicalUnitPrice(list, arg, 2);
      }

      return i;
   }

   private int typicalUnitPrice(List<ItemStack> list, ItemStack arg, int i) {
      int i2 = Math.max(0, list.size() - 36);
      String text = normalizeText(this.mc.player.getGameProfile().name());
      Map relistAttempted = enchantmentsOf(arg);
      ArrayList list2 = new ArrayList();

      for (int i3 = 0; i3 < i2; i3++) {
         ItemStack stack = (ItemStack)list.get(i3);
         if (stack != null && !stack.isEmpty() && this.matchesListing(stack, arg, relistAttempted, i)) {
            int i4 = parseListingPrice(titleAndLore(stack), text);
            if (i4 > 0) {
               list2.add(Math.max(1, i4 / Math.max(1, stack.getCount())));
            }
         }
      }

      if (list2.isEmpty()) {
         return -1;
      } else {
         Collections.sort(list2);
         int i5 = (Integer)list2.get(Math.min(2, list2.size() - 1));

         for (int i6 : (Iterable<Integer>)(list2)) {
            if (i6 >= i5 * 0.75) {
               return i6;
            }
         }

         return i5;
      }
   }

   private boolean matchesListing(ItemStack arg, ItemStack arg2, Map<String, Integer> relistAttempted, int i) {
      if (arg.getItem() != arg2.getItem()) {
         return false;
      } else {
         String text = cleanQuery(arg.getHoverName().getString());
         String text2 = cleanQuery(arg2.getHoverName().getString());
         if (text.isEmpty() || text2.isEmpty()) {
            return false;
         } else if (!text.equals(text2) && !text.contains(text2) && !text2.contains(text)) {
            return false;
         } else if (i == 2) {
            return true;
         } else {
            Map map2 = enchantmentsOf(arg);
            return i != 0 ? enchantSimilarity(relistAttempted, map2) >= this.enchantSimilarityPercent.get() / 100.0 : relistAttempted.equals(map2) && coversLore(arg, arg2);
         }
      }
   }

   private static boolean coversLore(ItemStack arg, ItemStack arg2) {
      List list = titleAndLore(arg2);
      if (list.size() <= 1) {
         return true;
      } else {
         List list2 = titleAndLore(arg);

         for (int i = 1; i < list.size(); i++) {
            String text = (String)list.get(i);
            if (!text.isEmpty() && !list2.contains(text)) {
               return false;
            }
         }

         return true;
      }
   }

   private static double enchantSimilarity(Map<String, Integer> relistAttempted, Map<String, Integer> map2) {
      if (relistAttempted.isEmpty() && map2.isEmpty()) {
         return 1.0;
      } else if (!relistAttempted.isEmpty() && !map2.isEmpty()) {
         double d = 0.0;

         for (Entry entry : relistAttempted.entrySet()) {
            Integer num = (Integer)map2.get(entry.getKey());
            if (num != null) {
               d += num.equals(entry.getValue()) ? 1.0 : 0.6;
            }
         }

         return d / Math.max(relistAttempted.size(), map2.size());
      } else {
         return 0.0;
      }
   }

   private static int parseListingPrice(List<String> list, String string) {
      int i = -1;
      int i2 = 0;

      while (i2 < list.size()) {
         String text = (String)list.get(i2);
         if (!text.contains("чтобы забрать") && !text.contains("не актуал")) {
            if (string.isEmpty() || !text.contains(string) || !text.contains("продав") && !text.contains("владел")) {
               if (i <= 0 && i2 != 0) {
                  int i3 = text.indexOf("цен");
                  if (i3 < 0) {
                     i3 = text.indexOf("price");
                  }

                  if (i3 < 0) {
                     i3 = text.indexOf(36);
                  }

                  if (i3 >= 0) {
                     int i4 = text.indexOf(58, i3);
                     i = parseNumber(text, i4 >= 0 ? i4 + 1 : i3);
                  }
               }

               i2++;
               continue;
            }

            return -1;
         }

         return -1;
      }

      return i;
   }

   private static int parseNumber(String string, int i) {
      long l = 0L;
      boolean flag = false;

      for (int i2 = i; i2 < string.length(); i2++) {
         char ch = string.charAt(i2);
         if (ch >= '0' && ch <= '9') {
            l = l * 10L + (ch - '0');
            if (l > 2147483647L) {
               return -1;
            }

            flag = true;
         } else if (flag && !isDigitSeparator(ch)) {
            break;
         }
      }

      return flag && l > 0L ? (int)l : -1;
   }

   private static boolean isDigitSeparator(char c) {
      return c == ' ' || c == ',' || c == '.' || c == 160 || c == 8239;
   }

   private static long roundToNines(long l) {
      long l2 = l;

      for (long l3 = 10L; l3 <= 10000L && l / l3 >= 10L; l3 *= 10L) {
         long l4 = (l + 1L) / l3 * l3 - 1L;
         if (l4 <= 0L || l - l4 > Math.max(1L, l / 20L)) {
            break;
         }

         l2 = l4;
      }

      return l2;
   }

   private static String itemKey(ItemStack arg) {
      return String.valueOf(arg.getItem()) + '|' + normalizeText(arg.getHoverName().getString()) + '|' + enchantSignature(arg);
   }

   private static boolean isSameItem(ItemStack arg, ItemStack arg2) {
      return arg != null && arg2 != null && !arg.isEmpty() && !arg2.isEmpty()
         ? arg.getItem() == arg2.getItem() && itemKey(arg).equals(itemKey(arg2))
         : false;
   }

   private static Map<String, Integer> enchantmentsOf(ItemStack arg) {
      TreeMap treeMap = new TreeMap();
      if (arg != null && !arg.isEmpty()) {
         try {
            copyEnchants((ItemEnchantments)arg.get(DataComponents.ENCHANTMENTS), treeMap);
            copyEnchants((ItemEnchantments)arg.get(DataComponents.STORED_ENCHANTMENTS), treeMap);
         } catch (Throwable throwable) {
         }

         return treeMap;
      } else {
         return treeMap;
      }
   }

   private static void copyEnchants(ItemEnchantments arg, Map<String, Integer> relistAttempted) {
      if (arg != null && !arg.isEmpty()) {
         for (Holder<?> registryEntry : arg.keySet()) {
            String text = registryEntry.unwrapKey().map(argx -> argx.identifier().getPath()).orElse("");
            if (!text.isEmpty()) {
               relistAttempted.put(text, arg.getLevel((Holder<Enchantment>)registryEntry));
            }
         }
      }
   }

   private static String enchantSignature(ItemStack arg) {
      StringBuilder stringBuilder = new StringBuilder();

      for (Entry entry : enchantmentsOf(arg).entrySet()) {
         stringBuilder.append((String)entry.getKey()).append(entry.getValue()).append(',');
      }

      return stringBuilder.toString();
   }

   private static List<String> titleAndLore(ItemStack arg) {
      ArrayList list = new ArrayList();

      try {
         list.add(normalizeText(arg.getHoverName().getString()));
         ItemLore loreComponent = (ItemLore)arg.get(DataComponents.LORE);
         if (loreComponent != null) {
            for (Component message : loreComponent.lines()) {
               if (message != null) {
                  list.add(normalizeText(message.getString()));
               }
            }
         }
      } catch (Throwable throwable) {
      }

      return list;
   }

   private static String normalizeText(String string) {
      if (string != null && !string.isEmpty()) {
         StringBuilder stringBuilder = new StringBuilder(string.length());

         for (int i = 0; i < string.length(); i++) {
            char ch = string.charAt(i);
            if (ch == 167) {
               i++;
            } else {
               stringBuilder.append(Character.toLowerCase(ch));
            }
         }

         return stringBuilder.toString().trim();
      } else {
         return "";
      }
   }

   static String cleanQuery(String string) {
      if (string == null) {
         return "";
      } else {
         StringBuilder stringBuilder = new StringBuilder(string.length());
         boolean flag = false;

         for (int i = 0; i < string.length(); i++) {
            char ch = string.charAt(i);
            if (ch == 167) {
               i++;
            } else if (Character.isLetterOrDigit(ch)) {
               if (flag && stringBuilder.length() > 0) {
                  stringBuilder.append(' ');
               }

               flag = false;
               stringBuilder.append(Character.toLowerCase(ch));
            } else {
               flag = true;
            }
         }

         return stringBuilder.toString().trim();
      }
   }

   private static boolean isStorageFullReply(String string) {
      String text = ItemTextNormalizer.title(string);
      return text.contains("хранилищ") && containsAny(text, STORAGE_FULL_PHRASES);
   }

   private static boolean containsAny(String string, String[] strings) {
      for (String text : strings) {
         if (string.contains(text)) {
            return true;
         }
      }

      return false;
   }

   private int findItemSlot() {
      Inventory playerInventory = this.mc.player.getInventory();
      int i = -1;
      int i2 = 0;

      for (int i3 = 0; i3 < 36; i3++) {
         if (this.canSellSlot(i3)) {
            ItemStack stack = playerInventory.getItem(i3);
            if (isSameItem(stack, this.sellStack) && stack.getCount() > i2) {
               i2 = stack.getCount();
               i = i3;
            }
         }
      }

      return i;
   }

   private int countSellItem() {
      Inventory playerInventory = this.mc.player.getInventory();
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         if (this.canSellSlot(i2)) {
            ItemStack stack = playerInventory.getItem(i2);
            if (isSameItem(stack, this.sellStack)) {
               i += stack.getCount();
            }
         }
      }

      return i;
   }

   private int pickSwapSlot() {
      if (this.swapSlot >= 0) {
         return this.swapSlot;
      } else {
         Inventory playerInventory = this.mc.player.getInventory();
         ArrayList list = new ArrayList();

         for (int i = 0; i < 9; i++) {
            if (playerInventory.getItem(i).isEmpty()) {
               list.add(i);
            }
         }

         return list.isEmpty() ? playerInventory.getSelectedSlot() : (Integer)list.get(ThreadLocalRandom.current().nextInt(list.size()));
      }
   }

   private static int menuSlotOf(int i) {
      return i < 9 ? 36 + i : i;
   }

   private boolean clearScreen() {
      Screen screen = this.mc.screen;
      if (screen == null) {
         return false;
      } else if (!(screen instanceof AbstractContainerScreen)) {
         this.stateStartTime = System.currentTimeMillis();
         return true;
      } else {
         if (this.pacingElapsed()) {
            this.mc.player.closeContainer();
            this.rateLimitUntil = Math.max(this.rateLimitUntil, System.currentTimeMillis() + reopenPause());
         }

         return true;
      }
   }

   private boolean readyToClick() {
      LocalPlayer player = this.mc.player;
      return player.containerMenu != player.inventoryMenu ? false : this.waitForIdleInput();
   }

   private boolean waitForIdleInput() {
      if (!this.silentAiming && (!SilentView.INSTANCE.engaged() || System.currentTimeMillis() - this.aimReleaseTime >= 1000L)) {
         if (!this.pacingElapsed()) {
            return false;
         } else if (!this.inputHeld) {
            this.inputHeld = true;
            return false;
         } else {
            return InputHold.serverIdle(this.mc.player);
         }
      } else {
         return false;
      }
   }

   private void releaseInput() {
      if (this.inputHeld) {
         this.inputHold.release(this.mc);
         this.inputHeld = false;
      }
   }

   private void clickSlot(int i, ClickType arg, int j) {
      LocalPlayer player = this.mc.player;
      if (player != null && this.mc.gameMode != null) {
         AbstractContainerMenu handler = player.containerMenu;
         if (handler != null && i >= 0 && i < handler.slots.size()) {
            this.mc.gameMode.handleInventoryMouseClick(handler.containerId, i, j, arg, player);
            this.nextActionTime = System.currentTimeMillis() + this.humanClickDelay();
         }
      }
   }

   private void sendCommand(String string) {
      if (this.mc.getConnection() != null) {
         this.mc.getConnection().sendCommand(string);
         long l = System.currentTimeMillis();
         this.pendingCommandTime = l;
         this.lastCommandTime = l;
         this.postCommandDelay = -1L;
      }
   }

   private boolean pacingElapsed() {
      long l = System.currentTimeMillis();
      if (l < this.nextActionTime) {
         return false;
      } else {
         this.nextActionTime = l + this.humanClickDelay();
         return true;
      }
   }

   private long humanClickDelay() {
      double d = clamp(1.0 + ThreadLocalRandom.current().nextGaussian() * 0.22, 0.72, 1.8);
      long l = (long)(110.0 * d);
      if (ThreadLocalRandom.current().nextInt(100) < 6) {
         l += ThreadLocalRandom.current().nextLong(140L, 520L);
      }

      return l + ThreadLocalRandom.current().nextLong(10L, 60L);
   }

   private boolean maySend(long l, int i) {
      if (this.postCommandDelay < 0L || this.lastCommandMode != i) {
         this.postCommandDelay = this.sampleCommandDelay(i);
         this.lastCommandMode = i;
      }

      if (l < Math.max(this.rateLimitUntil, this.lastCommandTime + this.postCommandDelay)) {
         this.stateStartTime = l;
         return false;
      } else {
         long l2 = i == 1 ? l : AuctionRateLimiter.nextFree(i, this.searchesPerMinute.getInt(), l);
         if (l2 <= l) {
            return true;
         } else {
            this.rateLimitUntil = l2 + randomDelay(900L, 0.6, 150L, 5000L);
            this.stateStartTime = l;
            if (this.rateLimitUntil - l > 5000L && l - this.lastLimitWarnTime > 20000L) {
               this.lastLimitWarnTime = l;
               this.notifyUser("Лимит аукциона, жду " + (this.rateLimitUntil - l + 999L) / 1000L + " с", false);
            }

            return false;
         }
      }
   }

   private long sampleCommandDelay(int i) {
      if (i == 1) {
         return this.clickSampler.draw(3, 1.4);
      } else {
         double d = 60000.0 / AuctionRateLimiter.limit(this.searchesPerMinute.getInt());
         return this.clickSampler.draw(4, d * 0.75 / 1500.0);
      }
   }

   private static long reopenPause() {
      return randomDelay(850L, 0.35, 450L, 3000L);
   }

   private static int randomPauseInterval() {
      return 14 + ThreadLocalRandom.current().nextInt(11);
   }

   private static long randomDelay(long l, double d, long m, long n) {
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      long l2 = l;

      for (int i = 0; i < 12; i++) {
         l2 = Math.round(l * Math.exp(d * threadLocalRandom.nextGaussian()));
         if (l2 >= m && l2 <= n) {
            return l2;
         }
      }

      return Math.max(m, Math.min(n, l2));
   }

   private static double clamp(double d, double e, double f) {
      return d < e ? e : (d > f ? f : d);
   }

   private boolean handleRateLimit() {
      this.responseCode = 0;
      this.awaitingResults = false;
      if (AuctionRateLimiter.warn() >= 2) {
         this.notifyUser("Сервер режет команды", false);
         this.finishSelling();
         return false;
      } else {
         long l = System.currentTimeMillis();
         long l2 = randomDelay(25000L, 0.25, 15000L, 45000L);
         this.rateLimitUntil = Math.max(this.rateLimitUntil, l + l2);
         this.notifyUser("Сервер просит медленнее, пауза " + (l2 + 999L) / 1000L + " с", false);
         this.stateStartTime = l;
         return true;
      }
   }

   private void handleRefusal() {
      String text = this.responseText;
      String text2 = text.isEmpty() ? "Аукцион отказал" : "Аукцион отказал: " + text;
      if (++this.consecutiveRejects >= 3) {
         this.notifyUser(text2, false);
         this.finishSelling();
      } else {
         this.abortSale(text2, false, true);
      }
   }

   private void setState(AucHelperState arg) {
      if (this.state != arg) {
         this.state = arg;
         this.stateStartTime = System.currentTimeMillis();
         this.storageGuardAt = 0L;
      }
   }

   private void reset() {
      this.releaseInput();
      this.releaseUseKey();
      this.releaseAim();
      this.targetChestPos = null;
      this.chestCooldownKey = null;
      this.aimPoint = null;
      this.lastUsePressTime = 0L;
      this.hotbarSnapshot = null;
      Arrays.fill(this.hotbarLooted, false);
      this.state = AucHelperState.IDLE;
      this.stateStartTime = 0L;
      this.storageGuardAt = 0L;
      this.finished = false;
      this.awaitingResults = false;
      this.responseCode = 0;
      this.responseText = "";
      this.sellStack = ItemStack.EMPTY;
      this.currentItemKey = "";
      this.searchQuery = "";
      this.countBeforeSell = -1;
      this.itemMissCount = 0;
      this.consecutiveRejects = 0;
      this.sellAtTime = 0L;
      this.relistAttempted = false;
      this.listedCount = 0;
      this.swapSlot = -1;
      this.restoreHotbarSlot = -1;
      this.restoreInvSlot = -1;
      this.savedSelectedSlot = -1;
   }

   private void notifyUser(String string, boolean bl) {
      JLog.out.println("AucHelper: " + string);
      HudManager.alert(this.getName(), string, bl ? Icons.CHECK : Icons.INFO, bl);
   }
}
