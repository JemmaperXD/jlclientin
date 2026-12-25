package jldlc.modules.player;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.HudManager;
import jldlc.internal.AutoSellStage;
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
import jldlc.internal.Localization;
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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.Holder;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class AutoSell extends Module {
   private static final String AH_SEARCH_COMMAND = "ah search ";
   private static final String AH_SELL_COMMAND = "ah sell ";
   private static final String AH_COMMAND = "ah";
   private static final String STORAGE_KEYWORD = "хранилищ";
   private static final String RELIST_KEYWORD = "перевыстав";
   private static final String AUCTION_KEYWORD = "аукцион";
   private static final String PRICE_KEYWORD_RU = "цен";
   private static final String PRICE_KEYWORD_EN = "price";
   private static final String PICKUP_KEYWORD = "чтобы забрать";
   private static final String EXPIRED_KEYWORD = "не актуал";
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
   private static final String[] STORAGE_FREED_PHRASES = new String[]{"освобод", "аренд"};
   private static final int INVENTORY_SIZE = 36;
   private static final double PRICE_FLOOR_RATIO = 0.75;
   private static final long PRICE_CACHE_TTL_MS = 180000L;
   private static final long nmz = 120000L;
   private static final long BASE_CLICK_DELAY_MS = 110L;
   private static final long BASE_SCAN_DELAY_MS = 360L;
   private static final long NEXT_SCAN_BASE_MS = 260L;
   private static final long nnd = 4000L;
   private static final long nne = 4000L;
   private static final long LIMIT_ALERT_THROTTLE_MS = 20000L;
   private static final long BASE_PAUSE_MS = 850L;
   private static final long BASE_SEND_DELAY_MS = 900L;
   private static final long SEND_DELAY_MAX_MS = 3500L;
   private static final double CONFIRM_DELAY_SCALE = 1.4;
   private static final double SEARCH_DELAY_NORM_MS = 1500.0;
   private static final double SEARCH_DELAY_FRACTION = 0.75;
   private static final long SLOW_DOWN_PAUSE_MS = 25000L;
   private static final int nnn = 3;
   private static final long AH_REOPEN_DELAY_MS = 60000L;
   private static final long STORAGE_CLICK_DELAY_MS = 380L;
   private static final double INTERACTION_RANGE = 4.3;
   private static final long CHEST_RETRY_COOLDOWN_MS = 60000L;
   private static final long nns = 1500L;
   private static final long nnt = 3000L;
   private static final int MAX_LOOT_CLICKS = 64;
   private static final int RESPONSE_NONE = 0;
   private static final int RESPONSE_RATE_LIMIT = 1;
   private static final int RESPONSE_ERROR = 2;
   private static final int RESPONSE_STORAGE_FREED = 3;
   private static final Field YAW_FIELD = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3941", "F"
   );
   private static final Field PITCH_FIELD = MappedFieldAccess.find(
      LocalPlayer.class, "net.minecraft.class_746", "field_3925", "F"
   );
   private static AutoSell INSTANCE;
   private final NumberSetting belowMarketSetting = this.add(new NumberSetting("Ниже рынка", 5.0, 1.0, 50.0, 1.0).suffix("%"));
   private final NumberSetting enchantSimilaritySetting = this.add(
      new NumberSetting("Схожесть чар", 60.0, 0.0, 100.0, 5.0).suffix("%")
   );
   private final BoolSetting includeHotbarSetting = this.add(new BoolSetting("Хотбар тоже", false));
   private final NumberSetting searchesPerMinuteSetting = this.add(new NumberSetting("Поисков в минуту", 20.0, 4.0, 40.0, 1.0));
   private final BoolSetting fromChestsSetting = this.add(new BoolSetting("Из сундуков", true));
   private AutoSellStage stage = AutoSellStage.IDLE;
   private long stageStartMs;
   private long nextClickMs;
   private long rateLimitUntil;
   private long lastCommandMs;
   private long commandDelayMs = -1L;
   private int commandKind = 0;
   private long commandSentAt;
   private long nextScanMs;
   private long scanDelayMs = 360L;
   private long lastThrottledAlertMs;
   private long lastLimitAlertMs;
   private int refusalCount;
   private long sendAtMs;
   private int batchLots;
   private int batchLimit = 8;
   private boolean ahOpenAttempted;
   private ItemStack targetStack = ItemStack.EMPTY;
   private String targetKey = "";
   private String targetQuery = "";
   private final Set<String> blacklist = new HashSet<>();
   private final Map<String, long[]> priceCache = new HashMap<>();
   private int countBeforeList = -1;
   private int listedCount;
   private int handMissCount;
   private long sellPrice;
   private boolean finishAfterRestore;
   private int swapHotbarSlot = -1;
   private int restoreHotbarSlot = -1;
   private int restoreInvSlot = -1;
   private int savedSelectedSlot = -1;
   private boolean inputHeld;
   private final InputHold inputHold = new InputHold();
   private long nextAhOpenMs;
   private long storageGuardAt;
   private boolean awaitingScan;
   private int prevContainerId = -1;
   private int scannedContainerId = -1;
   private long resultsOpenedAt;
   private int responseCode = 0;
   private String responseText = "";
   private final Map<BlockPos, Long> chestCooldowns = new HashMap<>();
   private BlockPos chestPos;
   private BlockPos chestKeyPos;
   private Vec3 chestAimPoint;
   private double aimOffsetX;
   private double aimOffsetY;
   private double aimOffsetZ;
   private int extraClicks;
   private long lastChestClickMs;
   private boolean useKeyPressed;
   private int lootClicks;
   private int takenCount;
   private int wantedCountBefore;
   private int lastLootSlot = -1;
   private int chestContainerId = -1;
   private ItemStack[] hotbarSnapshot;
   private final boolean[] hotbarFilledSlots = new boolean[9];
   private boolean reportedEmptyLooter;
   private final ClickDelaySampler clickSampler = new ClickDelaySampler();
   private final HumanAimController aimController = new HumanAimController();
   private LocalPlayer aimPlayer;
   private boolean rotating;
   private long aimReleasedAt;

   public AutoSell() {
      super(
         "AutoSell",
         "Sells your inventory on /ah under market",
         Category.PLAYER
      );
      INSTANCE = this;
   }

   public static void onMessage(Component arg) {
      AutoSell autoSell = INSTANCE;
      if (autoSell != null && autoSell.isEnabled()) {
         autoSell.handleChat(arg);
      }
   }

   @Override
   protected void onEnable() {
      this.resetState();
      this.blacklist.clear();
      this.chestCooldowns.clear();
      this.reportedEmptyLooter = false;
      this.clickSampler.reset();
      this.batchLots = 0;
      this.batchLimit = randomBatchLimit();
      this.savedSelectedSlot = this.mc.player == null ? -1 : this.mc.player.getInventory().getSelectedSlot();
      long l = System.currentTimeMillis();
      this.priceCache.values().removeIf(ls -> l - ls[1] > 180000L);
      this.nextScanMs = l + 260L + ThreadLocalRandom.current().nextLong(0L, 340L);
      this.rateLimitUntil = Math.max(this.rateLimitUntil, l + randomPause());
   }

   @Override
   protected void onDisable() {
      this.resetState();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.releaseUseKey();
      LocalPlayer player = arg.player;
      if (player != null && arg.getConnection() != null) {
         if (this.inputHeld) {
            this.inputHold.hold(arg);
         }

         if (this.rotating && this.stage == AutoSellStage.CHEST_OPEN) {
            this.consumeClicks();
         }

         if (this.stage == AutoSellStage.IDLE) {
            Screen screen = arg.screen;
            if (screen == null || screen instanceof AbstractContainerScreen) {
               if (System.currentTimeMillis() >= this.nextScanMs) {
                  if (!this.pickNextItem() && !this.tryStartChestLoot()) {
                     this.finishSelling();
                  }
               }
            }
         } else if (this.stage.timeoutMs > 0L && System.currentTimeMillis() - this.stageStartMs > this.stage.timeoutMs) {
            if (this.stage == AutoSellStage.RESTORE) {
               this.finishRestore();
            } else if (this.stage == AutoSellStage.CHEST_OPEN) {
               this.endChestLoot(
                  System.currentTimeMillis() + 60000L,
                  Localization.s("The chest didn't open", "Сундук не открылся"),
                  false,
                  0
               );
            } else if (this.stage == AutoSellStage.CHEST_LOOT) {
               this.closeContainer();
               this.endChestLoot(0L, null, true, 2);
            } else if (this.inAhFlow()) {
               this.alert(
                  Localization.s("The storage didn't open", "Хранилище не открылось"), false
               );
               this.exitAhFlow();
            } else {
               this.abortItem(
                  Localization.s("The auction is silent: ", "Аукцион молчит: ") + this.targetQuery,
                  false,
                  true
               );
            }
         } else {
            switch (this.stage) {
               case TAKE:
                  this.takeStage();
                  break;
               case SEARCH:
                  this.searchStage();
                  break;
               case SCAN:
                  this.scanStage();
                  break;
               case SEND:
                  this.sendStage();
                  break;
               case CONFIRM:
                  this.confirmStage();
                  break;
               case RESTORE:
                  this.restoreStage();
                  break;
               case FULL_WAIT:
                  this.fullWaitStage();
                  break;
               case AH_OPEN:
                  this.ahOpenStage();
                  break;
               case AH_STORAGE:
                  this.ahStorageStage();
                  break;
               case AH_RELIST:
                  this.ahRelistStage();
                  break;
               case CHEST_OPEN:
                  this.chestOpenStage();
                  break;
               case CHEST_LOOT:
                  this.chestLootStage();
            }
         }
      } else {
         if (this.stage != AutoSellStage.IDLE) {
            this.resetState();
         }
      }
   }

   private void handleChat(Component arg) {
      if (this.stage != AutoSellStage.IDLE && !this.inAhFlow() && System.currentTimeMillis() - this.commandSentAt <= 4000L) {
         String text = normalize(arg.getString());
         if (!text.isEmpty()) {
            if (isStorageFreedMessage(text)) {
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

   private boolean pickNextItem() {
      Inventory playerInventory = this.mc.player.getInventory();

      for (int i = 0; i < 2; i++) {
         int i2 = i == 0 ? 9 : 0;
         int i3 = i == 0 ? 36 : 9;

         for (int i4 = i2; i4 < i3; i4++) {
            if (this.slotEligible(i4)) {
               ItemStack stack = playerInventory.getItem(i4);
               if (!stack.isEmpty()) {
                  String text = itemKey(stack);
                  if (!this.blacklist.contains(text)) {
                     String text2 = cleanQuery(stack.getHoverName().getString());
                     if (!text2.isEmpty()) {
                        this.targetStack = stack.copy();
                        this.targetKey = text;
                        this.targetQuery = text2;
                        this.countBeforeList = -1;
                        this.handMissCount = 0;
                        this.responseCode = 0;
                        this.responseText = "";
                        this.awaitingScan = false;
                        this.scanDelayMs = 360L + ThreadLocalRandom.current().nextLong(0L, 260L);
                        this.alert(Localization.s("Selling: ", "Продаю: ") + this.targetQuery, true);
                        this.setStage(AutoSellStage.TAKE);
                        return true;
                     }

                     this.blacklist.add(text);
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean slotEligible(int i) {
      if (i == this.restoreInvSlot) {
         return false;
      } else {
         return i >= 9 ? true : this.includeHotbarSetting.get() || i == this.swapHotbarSlot || this.isNewHotbarItem(i);
      }
   }

   private boolean isNewHotbarItem(int i) {
      if (!this.hotbarFilledSlots[i]) {
         return false;
      } else if (this.mc.player.getInventory().getItem(i).isEmpty()) {
         this.hotbarFilledSlots[i] = false;
         return false;
      } else {
         return true;
      }
   }

   private void abortItem(String string, boolean bl, boolean bl2) {
      if (bl2 && !this.targetKey.isEmpty()) {
         this.blacklist.add(this.targetKey);
      }

      if (string != null) {
         long l = System.currentTimeMillis();
         if (bl || l - this.lastThrottledAlertMs > 4000L) {
            if (!bl) {
               this.lastThrottledAlertMs = l;
            }

            this.alert(string, bl);
         }
      }

      this.awaitingScan = false;
      this.countBeforeList = -1;
      this.handMissCount = 0;
      this.responseCode = 0;
      this.responseText = "";
      this.targetStack = ItemStack.EMPTY;
      this.targetKey = "";
      this.targetQuery = "";
      this.releaseInputHold();
      this.nextScanMs = System.currentTimeMillis() + 260L + ThreadLocalRandom.current().nextLong(0L, 300L);
      this.setStage(AutoSellStage.IDLE);
   }

   private void finishSelling() {
      this.alert(
         this.listedCount > 0
            ? Localization.s("Done, lots: ", "Готово, лотов: ")
               + this.listedCount
            : Localization.s("Nothing to sell", "Продавать нечего"),
         this.listedCount > 0
      );
      this.finishAfterRestore = true;
      this.setStage(AutoSellStage.RESTORE);
   }

   private void takeStage() {
      if (!this.screenBlocked()) {
         Inventory playerInventory = this.mc.player.getInventory();
         if (this.slotEligible(playerInventory.getSelectedSlot()) && isSameItem(this.mc.player.getMainHandItem(), this.targetStack)) {
            this.releaseInputHold();
            this.setStage(AutoSellStage.SEARCH);
         } else {
            int i = this.findBestSlot();
            if (i < 0) {
               this.abortItem(null, true, false);
            } else if (i < 9) {
               this.releaseInputHold();
               if (this.clickAllowed()) {
                  playerInventory.setSelectedSlot(i);
                  this.setStage(AutoSellStage.SEARCH);
               }
            } else if (this.inventoryMenuReady()) {
               int i2 = this.pickHotbarSlot();
               boolean flag = !playerInventory.getItem(i2).isEmpty();
               this.clickSlot(containerSlot(i), ClickType.SWAP, i2);
               this.swapHotbarSlot = i2;
               if (flag && this.restoreHotbarSlot < 0) {
                  this.restoreHotbarSlot = i2;
                  this.restoreInvSlot = i;
               }
            }
         }
      }
   }

   private void searchStage() {
      this.releaseInputHold();
      if (!this.screenBlocked()) {
         String text = cleanQuery(this.mc.player.getMainHandItem().getHoverName().getString());
         if (!text.isEmpty()) {
            this.targetQuery = text;
         }

         long l = System.currentTimeMillis();
         long[] ls = this.cachedPrice(this.targetKey, l, 180000L);
         if (ls != null) {
            if (ls[0] > 0L) {
               this.setStage(AutoSellStage.SEND);
            } else {
               this.abortItem(Localization.s("No price: ", "Нет цены: ") + this.targetQuery, false, true);
            }
         } else if (this.rateLimitAllowed(l, 0)) {
            this.awaitingScan = true;
            this.scannedContainerId = -1;
            this.resultsOpenedAt = 0L;
            this.prevContainerId = this.mc.player.containerMenu == null ? -1 : this.mc.player.containerMenu.containerId;
            this.responseCode = 0;
            this.sendCommand("ah search " + this.targetQuery);
            this.setStage(AutoSellStage.SCAN);
         }
      }
   }

   private void scanStage() {
      this.releaseInputHold();
      if (this.responseCode == 3) {
         this.handleStorageFull();
      } else if (this.responseCode == 2) {
         this.handleRefusal();
      } else if (this.responseCode == 1) {
         if (this.handleSlowDown()) {
            this.setStage(AutoSellStage.SEARCH);
         }
      } else {
         List list = this.collectResults();
         if (list != null) {
            long l = System.currentTimeMillis();
            if (l - this.resultsOpenedAt >= this.scanDelayMs) {
               this.awaitingScan = false;
               this.recordPrices(list, l);
               long[] ls = this.cachedPrice(this.targetKey, l, 180000L);
               if (ls != null && ls[0] > 0L) {
                  this.sendAtMs = l + jitter(900L, 0.45, 350L, 3500L);
                  this.setStage(AutoSellStage.SEND);
               } else {
                  this.abortItem(Localization.s("No price: ", "Нет цены: ") + this.targetQuery, false, true);
               }
            }
         }
      }
   }

   private List<ItemStack> collectResults() {
      if (this.awaitingScan && this.mc.screen instanceof AbstractContainerScreen) {
         AbstractContainerMenu handler = this.mc.player.containerMenu;
         if (handler instanceof ChestMenu && handler.containerId != this.prevContainerId) {
            int i = handler.slots.size() - 36;
            boolean flag = false;

            for (int i2 = 0; i2 < i && !flag; i2++) {
               flag = !((Slot)handler.slots.get(i2)).getItem().isEmpty();
            }

            if (!flag) {
               return null;
            } else {
               if (handler.containerId != this.scannedContainerId) {
                  this.scannedContainerId = handler.containerId;
                  this.resultsOpenedAt = System.currentTimeMillis();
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

   private void recordPrices(List<ItemStack> list, long l) {
      this.cachePrice(this.targetKey, this.marketPrice(list, this.targetStack), l);
      String text = this.targetQuery;
      Inventory playerInventory = this.mc.player.getInventory();

      for (int i = 0; i < 36; i++) {
         if (this.slotEligible(i)) {
            ItemStack stack = playerInventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == this.targetStack.getItem()) {
               String text2 = itemKey(stack);
               if (!text2.equals(this.targetKey) && !this.blacklist.contains(text2) && text.equals(cleanQuery(stack.getHoverName().getString()))) {
                  this.cachePrice(text2, this.marketPrice(list, stack), l);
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

   private void sendStage() {
      this.releaseInputHold();
      long l = System.currentTimeMillis();
      if (l < this.sendAtMs && this.mc.screen instanceof AbstractContainerScreen) {
         this.stageStartMs = l;
      } else if (!this.screenBlocked()) {
         if (this.responseCode == 3) {
            this.handleStorageFull();
         } else if (this.responseCode == 2) {
            this.handleRefusal();
         } else {
            long[] ls = this.cachedPrice(this.targetKey, l, 300000L);
            if (ls != null && ls[0] > 0L) {
               int i = (int)ls[0];
               ItemStack stack = this.mc.player.getMainHandItem();
               if (!isSameItem(stack, this.targetStack)) {
                  if (++this.handMissCount > 2) {
                     this.abortItem(
                        Localization.s("The item left the hand", "Товар пропал из руки"),
                        false,
                        true
                     );
                  } else {
                     this.setStage(AutoSellStage.TAKE);
                  }
               } else if (this.rateLimitAllowed(l, 1)) {
                  int i2 = Math.max(1, stack.getCount());
                  long l2 = (long)Math.floor(i * (1.0 - this.belowMarketSetting.get() / 100.0));
                  if (l2 >= i) {
                     l2 = i - 1L;
                  }

                  this.sellPrice = roundPrice(Math.max(1L, l2) * i2);
                  this.countBeforeList = this.countTargetItems();
                  this.sendCommand("ah sell " + this.sellPrice);
                  this.setStage(AutoSellStage.CONFIRM);
               }
            } else {
               this.setStage(AutoSellStage.SEARCH);
            }
         }
      }
   }

   private void confirmStage() {
      this.releaseInputHold();
      if (!this.screenBlocked()) {
         if (this.responseCode == 3) {
            this.handleStorageFull();
         } else if (this.responseCode == 1) {
            if (this.handleSlowDown()) {
               this.setStage(AutoSellStage.SEND);
            }
         } else if (this.responseCode == 2) {
            this.handleRefusal();
         } else {
            int i = this.countTargetItems();
            if (this.countBeforeList >= 0 && i < this.countBeforeList) {
               this.listedCount++;
               this.refusalCount = 0;
               this.handMissCount = 0;
               this.countBeforeList = -1;
               this.alert(
                  Localization.s("Listed for ", "Выставлено за ") + this.sellPrice,
                  true
               );
               if (++this.batchLots >= this.batchLimit) {
                  this.batchLots = 0;
                  this.batchLimit = randomBatchLimit();
                  this.rateLimitUntil = Math.max(this.rateLimitUntil, System.currentTimeMillis() + jitter(3500L, 0.45, 1500L, 12000L));
               }

               if (i > 0) {
                  this.setStage(AutoSellStage.TAKE);
               } else {
                  this.abortItem(null, true, false);
               }
            }
         }
      }
   }

   private void restoreStage() {
      if (!this.screenBlocked()) {
         Inventory playerInventory = this.mc.player.getInventory();
         if (this.restoreHotbarSlot >= 0 && this.restoreInvSlot >= 0) {
            boolean flag = !playerInventory.getItem(this.restoreInvSlot).isEmpty() || !playerInventory.getItem(this.restoreHotbarSlot).isEmpty();
            if (flag) {
               if (!this.inventoryMenuReady()) {
                  return;
               }

               this.clickSlot(containerSlot(this.restoreInvSlot), ClickType.SWAP, this.restoreHotbarSlot);
            }

            this.restoreHotbarSlot = -1;
            this.restoreInvSlot = -1;
         } else {
            this.releaseInputHold();
            if (this.savedSelectedSlot >= 0 && this.savedSelectedSlot < 9 && playerInventory.getSelectedSlot() != this.savedSelectedSlot) {
               if (!this.clickAllowed()) {
                  return;
               }

               playerInventory.setSelectedSlot(this.savedSelectedSlot);
            }

            this.finishRestore();
         }
      }
   }

   private void finishRestore() {
      boolean flag = this.finishAfterRestore;
      this.resetState();
      if (flag) {
         this.setEnabled(false);
      }
   }

   private void handleStorageFull() {
      this.responseCode = 0;
      this.responseText = "";
      this.countBeforeList = -1;
      this.awaitingScan = false;
      this.releaseInputHold();
      if (this.ahOpenAttempted) {
         this.alert(
            Localization.s(
               "All lot slots are taken, nowhere to sell",
               "Слоты лотов заняты, продавать некуда"
            ),
            false
         );
         this.finishSelling();
      } else {
         long l = System.currentTimeMillis();
         if (l >= this.nextAhOpenMs) {
            this.setStage(AutoSellStage.AH_OPEN);
         } else {
            this.alert(
               Localization.s(
                     "The storage is full, relisting in ",
                     "Хранилище полно, перевыставлю через "
                  )
                  + (this.nextAhOpenMs - l + 999L) / 1000L
                  + Localization.s(" s", " с"),
               false
            );
            this.setStage(AutoSellStage.FULL_WAIT);
         }
      }
   }

   private void fullWaitStage() {
      if (System.currentTimeMillis() >= this.nextAhOpenMs) {
         this.setStage(AutoSellStage.AH_OPEN);
      }
   }

   private void ahOpenStage() {
      if (!this.screenBlocked()) {
         long l = System.currentTimeMillis();
         if (this.rateLimitAllowed(l, 0)) {
            this.nextAhOpenMs = l + 60000L + ThreadLocalRandom.current().nextLong(400L, 4000L);
            this.ahOpenAttempted = true;
            this.sendCommand("ah");
            this.setStage(AutoSellStage.AH_STORAGE);
         }
      }
   }

   private void ahStorageStage() {
      int i = this.findButtonSlot("хранилищ");
      if (i >= 0 && this.storageClickGuard() && this.clicksReady()) {
         this.clickSlot(i, ClickType.PICKUP, 0);
         AuctionRateLimiter.note(0);
         this.setStage(AutoSellStage.AH_RELIST);
      }
   }

   private void ahRelistStage() {
      int i = this.findButtonSlot("перевыстав");
      if (i >= 0 && this.storageClickGuard() && this.clicksReady()) {
         int i2 = this.countStorageItems();
         if (i2 > 0) {
            this.clickSlot(i, ClickType.PICKUP, 0);
            AuctionRateLimiter.note(0);
            this.alert(Localization.s("Relisting: ", "Перевыставляю: ") + i2, true);
         } else {
            this.alert(
               Localization.s(
                  "The storage is empty, the slots hold live lots",
                  "Хранилище пустое, слоты заняты лотами"
               ),
               false
            );
         }

         this.exitAhFlow();
      }
   }

   private void exitAhFlow() {
      this.releaseInputHold();
      this.responseCode = 0;
      this.responseText = "";
      long l = System.currentTimeMillis();
      this.commandSentAt = 0L;
      this.rateLimitUntil = Math.max(this.rateLimitUntil, l + jitter(1600L, 0.35, 900L, 4000L));
      this.nextClickMs = l + 250L + ThreadLocalRandom.current().nextLong(0L, 350L);
      this.setStage(this.targetStack.isEmpty() ? AutoSellStage.IDLE : AutoSellStage.TAKE);
   }

   private boolean inAhFlow() {
      return this.stage == AutoSellStage.FULL_WAIT || this.stage == AutoSellStage.AH_OPEN || this.stage == AutoSellStage.AH_STORAGE || this.stage == AutoSellStage.AH_RELIST;
   }

   private int findButtonSlot(String string) {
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

   private boolean storageClickGuard() {
      if (this.storageGuardAt != 0L) {
         return true;
      } else {
         long l = System.currentTimeMillis();
         this.storageGuardAt = l;
         double d = clamp(1.0 + ThreadLocalRandom.current().nextGaussian() * 0.25, 0.7, 1.9);
         long l2 = (long)(380.0 * d) + ThreadLocalRandom.current().nextLong(10L, 90L);
         this.nextClickMs = Math.max(this.nextClickMs, l + l2);
         return false;
      }
   }

   private boolean tryStartChestLoot() {
      if (!this.fromChestsSetting.get()) {
         return false;
      } else {
         LocalPlayer player = this.mc.player;
         if (!player.isPassenger() && hasEmptySlot(player.getInventory()) && !this.silentViewStuck()) {
            long l = System.currentTimeMillis();
            if (ChestLooter.listEmpty()) {
               if (!this.reportedEmptyLooter && this.findLootableChest(l) != null) {
                  this.reportedEmptyLooter = true;
                  this.alert(
                     Localization.s(
                        "ChestLooter's list is empty",
                        "Список ChestLooter пуст"
                     ),
                     false
                  );
               }

               return false;
            } else {
               ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
               this.aimOffsetX = (threadLocalRandom.nextDouble() - 0.5) * 0.3;
               this.aimOffsetY = (threadLocalRandom.nextDouble() - 0.5) * 0.25;
               this.aimOffsetZ = (threadLocalRandom.nextDouble() - 0.5) * 0.3;
               BlockPos pos = this.findLootableChest(l);
               if (pos == null) {
                  return false;
               } else {
                  this.chestPos = pos;
                  this.chestKeyPos = canonicalChestPos(this.mc.level, pos);
                  this.chestAimPoint = this.findChestAimPoint(pos);
                  this.extraClicks = 1 + threadLocalRandom.nextInt(4);
                  this.lastChestClickMs = 0L;
                  this.resetAim(player);
                  this.setStage(AutoSellStage.CHEST_OPEN);
                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   private BlockPos findLootableChest(long l) {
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
                        Long resetState = this.chestCooldowns.get(pos3);
                        if (resetState == null || resetState <= l) {
                           int i5 = ChestLooter.markState(world, pos2);
                           if (i5 != 1 && (i5 != 2 || resetState != null)) {
                              if (isChestBlocked(world, pos2)) {
                                 this.chestCooldowns.put(pos3, Long.MAX_VALUE);
                              } else {
                                 Vec3 vec2 = this.findChestAimPoint(pos2);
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

   private void chestOpenStage() {
      LocalPlayer player = this.mc.player;
      long l = System.currentTimeMillis();
      ClientLevel world = this.mc.level;
      if (this.lastChestClickMs > 0L && this.mc.screen instanceof AbstractContainerScreen && this.isTargetChestMenu(world, player.containerMenu, l)) {
         this.beginChestLoot(l);
      } else if (!this.screenBlocked()) {
         if (this.chestPos != null && isChestEntity(world, this.chestPos)) {
            Vec3 vec = player.getEyePosition();
            if (this.chestAimPoint == null || vec.distanceTo(this.chestAimPoint) > 4.3) {
               this.chestAimPoint = this.findChestAimPoint(this.chestPos);
               if (this.chestAimPoint == null || vec.distanceTo(this.chestAimPoint) > 4.3) {
                  this.endChestLoot(l + 60000L, null, false, 0);
                  return;
               }
            }

            this.holdInput();
            float f = MappedFieldAccess.getFloat(YAW_FIELD, player, player.getYRot());
            float f2 = MappedFieldAccess.getFloat(PITCH_FIELD, player, player.getXRot());
            BlockHitResult hit = this.raycast(player, f, f2);
            if (hit != null && this.isTargetChest(world, hit.getBlockPos())) {
               if (this.extraClicks > 0) {
                  this.extraClicks--;
               } else if (l - this.lastChestClickMs > 1500L && !player.isShiftKeyDown() && !player.isUsingItem() && InputHold.serverIdle(player)) {
                  this.pressUseKey();
                  this.lastChestClickMs = l;
               }
            }

            this.aimAt(this.chestAimPoint, this.aimTolerance(world, this.chestPos, this.chestAimPoint));
         } else {
            this.endChestLoot(Long.MAX_VALUE, null, false, 0);
         }
      }
   }

   private boolean isTargetChestMenu(Level arg, AbstractContainerMenu arg2, long l) {
      if (arg2 instanceof ChestMenu genericContainerScreen && l - this.lastChestClickMs <= 3000L && this.chestPos != null) {
         int i = connectedChestHalf(arg, this.chestPos) != null ? 6 : 3;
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
      this.chestContainerId = this.mc.player.containerMenu.containerId;
      this.hotbarSnapshot = new ItemStack[9];

      for (int i = 0; i < 9; i++) {
         this.hotbarSnapshot[i] = playerInventory.getItem(i).copy();
      }

      this.lootClicks = 0;
      this.takenCount = 0;
      this.lastLootSlot = -1;
      this.wantedCountBefore = countWantedItems(playerInventory);
      this.nextClickMs = l + this.clickSampler.draw(0);
      this.setStage(AutoSellStage.CHEST_LOOT);
   }

   private void chestLootStage() {
      LocalPlayer player = this.mc.player;
      long l = System.currentTimeMillis();
      AbstractContainerMenu handler = player.containerMenu;
      if (!(this.mc.screen instanceof AbstractContainerScreen) || !(handler instanceof ChestMenu) || handler.containerId != this.chestContainerId) {
         this.endChestLoot(l + 15000L, null, true, this.takenCount > 0 ? 2 : 0);
      } else if (l >= this.nextClickMs && InputHold.serverIdle(player)) {
         Inventory playerInventory = player.getInventory();
         if (this.lootClicks >= 4 && this.lootClicks % 4 == 0 && countWantedItems(playerInventory) <= this.wantedCountBefore) {
            this.closeContainer();
            this.endChestLoot(
               Long.MAX_VALUE,
               Localization.s("The chest won't give its items", "Сундук не отдаёт вещи"),
               false,
               2
            );
         } else {
            int i = handler.slots.size() - 36;
            int i2 = -1;
            double d = Double.MAX_VALUE;
            boolean flag = false;

            for (int i3 = 0; i3 < i; i3++) {
               ItemStack stack = ((Slot)handler.slots.get(i3)).getItem();
               if (!stack.isEmpty() && !this.blacklist.contains(itemKey(stack)) && ChestLooter.wantsItem(stack.getItem())) {
                  if (!canAcceptItem(playerInventory, stack)) {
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

            if (i2 >= 0 && this.lootClicks < 64) {
               this.mc.gameMode.handleInventoryMouseClick(handler.containerId, i2, 0, ClickType.QUICK_MOVE, player);
               this.takenCount++;
               this.lastLootSlot = i2;
               this.nextClickMs = l + this.clickSampler.draw(this.lootClicks++ == 0 ? 1 : 2);
            } else {
               boolean flag2 = flag || i2 >= 0;
               this.closeContainer();
               this.endChestLoot(
                  flag2 ? 0L : Long.MAX_VALUE,
                  this.takenCount > 0 ? Localization.s("From the chest: ", "Из сундука: ") + this.takenCount : null,
                  true,
                  flag2 ? 2 : 1
               );
            }
         }
      }
   }

   private void endChestLoot(long l, String string, boolean bl, int i) {
      if (this.chestKeyPos != null) {
         this.chestCooldowns.put(this.chestKeyPos, l);
      }

      if (i != 0 && this.chestPos != null) {
         ChestLooter.markFromOutside(this.mc.level, this.chestPos, i == 2);
      }

      if (bl && this.hotbarSnapshot != null) {
         Inventory playerInventory = this.mc.player.getInventory();

         for (int i2 = 0; i2 < 9; i2++) {
            if (this.hotbarSnapshot[i2].isEmpty() && !playerInventory.getItem(i2).isEmpty()) {
               this.hotbarFilledSlots[i2] = true;
            }
         }
      }

      if (string != null) {
         this.alert(string, bl);
      }

      this.releaseAim();
      this.releaseInputHold();
      this.chestPos = null;
      this.chestKeyPos = null;
      this.chestAimPoint = null;
      this.lastChestClickMs = 0L;
      this.hotbarSnapshot = null;
      this.nextScanMs = System.currentTimeMillis() + this.clickSampler.draw(0);
      this.setStage(AutoSellStage.IDLE);
   }

   private void closeContainer() {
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
         this.useKeyPressed = true;
      }
   }

   private void releaseUseKey() {
      if (this.useKeyPressed) {
         this.useKeyPressed = false;
         if (this.mc.options != null && this.mc.getWindow() != null) {
            this.mc.options.keyUse.setDown(KeyCodes.isPhysicallyDown(this.mc, this.mc.options.keyUse));
         }
      }
   }

   private void consumeClicks() {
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

   private void resetAim(LocalPlayer arg) {
      if (this.aimPlayer != arg) {
         this.aimPlayer = arg;
         this.aimController.personalize(hashName(arg.getGameProfile().name()));
      }

      if (!this.rotating) {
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
      this.rotating = true;
   }

   private void releaseAim() {
      if (this.rotating) {
         this.rotating = false;
         this.aimReleasedAt = System.currentTimeMillis();
         SilentView.INSTANCE.release(this.mc.player);
      }
   }

   private boolean silentViewStuck() {
      return !this.rotating && SilentView.INSTANCE.engaged() && System.currentTimeMillis() - this.aimReleasedAt > 1000L;
   }

   private static long hashName(String string) {
      long l = 1125899906842597L;
      if (string != null) {
         for (int i = 0; i < string.length(); i++) {
            l = l * 31L + Character.toLowerCase(string.charAt(i));
         }
      }

      return l;
   }

   private Vec3 findChestAimPoint(BlockPos arg) {
      LocalPlayer player = this.mc.player;
      ClientLevel world = this.mc.level;
      Vec3 vec = player.getEyePosition();
      Vec3 vec2 = Vec3.atCenterOf(arg);
      BlockPos pos = connectedChestHalf(world, arg);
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
      return arg2 != null && this.chestPos != null ? arg2.equals(this.chestPos) || arg2.equals(connectedChestHalf(arg, this.chestPos)) : false;
   }

   private static boolean isChestEntity(Level arg, BlockPos arg2) {
      BlockEntity block = arg.getBlockEntity(arg2);
      return block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity;
   }

   private static BlockPos connectedChestHalf(Level arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      return state.getBlock() instanceof ChestBlock
            && state.hasProperty(ChestBlock.TYPE)
            && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
         ? arg2.relative(ChestBlock.getConnectedDirection(state))
         : null;
   }

   private static BlockPos canonicalChestPos(Level arg, BlockPos arg2) {
      BlockPos pos = connectedChestHalf(arg, arg2);
      return (pos != null && pos.asLong() < arg2.asLong() ? pos : arg2).immutable();
   }

   private static boolean isChestBlocked(Level arg, BlockPos arg2) {
      if (!(arg.getBlockState(arg2).getBlock() instanceof ChestBlock)) {
         return false;
      } else {
         BlockPos pos = connectedChestHalf(arg, arg2);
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

   private static boolean canAcceptItem(Inventory arg, ItemStack arg2) {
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

   private int marketPrice(List<ItemStack> list, ItemStack arg) {
      int i = this.priceTier(list, arg, 0);
      if (i <= 0) {
         i = this.priceTier(list, arg, 1);
      }

      if (i <= 0 && enchantMap(arg).isEmpty()) {
         i = this.priceTier(list, arg, 2);
      }

      return i;
   }

   private int priceTier(List<ItemStack> list, ItemStack arg, int i) {
      int i2 = Math.max(0, list.size() - 36);
      String text = normalize(this.mc.player.getGameProfile().name());
      Map map = enchantMap(arg);
      ArrayList list2 = new ArrayList();

      for (int i3 = 0; i3 < i2; i3++) {
         ItemStack stack = (ItemStack)list.get(i3);
         if (stack != null && !stack.isEmpty() && this.matchesTarget(stack, arg, map, i)) {
            int i4 = parsePrice(loreLines(stack), text);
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

   private boolean matchesTarget(ItemStack arg, ItemStack arg2, Map<String, Integer> map, int i) {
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
            Map map2 = enchantMap(arg);
            return i != 0 ? enchantSimilarity(map, map2) >= this.enchantSimilaritySetting.get() / 100.0 : map.equals(map2) && loreMatches(arg, arg2);
         }
      }
   }

   private static boolean loreMatches(ItemStack arg, ItemStack arg2) {
      List list = loreLines(arg2);
      if (list.size() <= 1) {
         return true;
      } else {
         List list2 = loreLines(arg);

         for (int i = 1; i < list.size(); i++) {
            String text = (String)list.get(i);
            if (!text.isEmpty() && !list2.contains(text)) {
               return false;
            }
         }

         return true;
      }
   }

   private static double enchantSimilarity(Map<String, Integer> map, Map<String, Integer> map2) {
      if (map.isEmpty() && map2.isEmpty()) {
         return 1.0;
      } else if (!map.isEmpty() && !map2.isEmpty()) {
         double d = 0.0;

         for (Entry entry : map.entrySet()) {
            Integer resetState = (Integer)map2.get(entry.getKey());
            if (resetState != null) {
               d += resetState.equals(entry.getValue()) ? 1.0 : 0.6;
            }
         }

         return d / Math.max(map.size(), map2.size());
      } else {
         return 0.0;
      }
   }

   private static int parsePrice(List<String> list, String string) {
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
         } else if (flag && !isNumberSeparator(ch)) {
            break;
         }
      }

      return flag && l > 0L ? (int)l : -1;
   }

   private static boolean isNumberSeparator(char c) {
      return c == ' ' || c == ',' || c == '.' || c == 160 || c == 8239;
   }

   private static long roundPrice(long l) {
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
      return String.valueOf(arg.getItem()) + '|' + normalize(arg.getHoverName().getString()) + '|' + enchantKey(arg);
   }

   private static boolean isSameItem(ItemStack arg, ItemStack arg2) {
      return arg != null && arg2 != null && !arg.isEmpty() && !arg2.isEmpty()
         ? arg.getItem() == arg2.getItem() && itemKey(arg).equals(itemKey(arg2))
         : false;
   }

   private static Map<String, Integer> enchantMap(ItemStack arg) {
      TreeMap treeMap = new TreeMap();
      if (arg != null && !arg.isEmpty()) {
         try {
            collectEnchants((ItemEnchantments)arg.get(DataComponents.ENCHANTMENTS), treeMap);
            collectEnchants((ItemEnchantments)arg.get(DataComponents.STORED_ENCHANTMENTS), treeMap);
         } catch (Throwable throwable) {
         }

         return treeMap;
      } else {
         return treeMap;
      }
   }

   private static void collectEnchants(ItemEnchantments arg, Map<String, Integer> map) {
      if (arg != null && !arg.isEmpty()) {
         for (Holder<?> registryEntry : arg.keySet()) {
            String text = registryEntry.unwrapKey().map(argx -> argx.identifier().getPath()).orElse("");
            if (!text.isEmpty()) {
               map.put(text, arg.getLevel((Holder<Enchantment>)registryEntry));
            }
         }
      }
   }

   private static String enchantKey(ItemStack arg) {
      StringBuilder stringBuilder = new StringBuilder();

      for (Entry entry : enchantMap(arg).entrySet()) {
         stringBuilder.append((String)entry.getKey()).append(entry.getValue()).append(',');
      }

      return stringBuilder.toString();
   }

   private static List<String> loreLines(ItemStack arg) {
      ArrayList list = new ArrayList();

      try {
         list.add(normalize(arg.getHoverName().getString()));
         ItemLore loreComponent = (ItemLore)arg.get(DataComponents.LORE);
         if (loreComponent != null) {
            for (Component message : loreComponent.lines()) {
               if (message != null) {
                  list.add(normalize(message.getString()));
               }
            }
         }
      } catch (Throwable throwable) {
      }

      return list;
   }

   private static String normalize(String string) {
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

   private static boolean isStorageFreedMessage(String string) {
      String text = ItemTextNormalizer.title(string);
      return text.contains("хранилищ") && containsAny(text, STORAGE_FREED_PHRASES);
   }

   private static boolean containsAny(String string, String[] strings) {
      for (String text : strings) {
         if (string.contains(text)) {
            return true;
         }
      }

      return false;
   }

   private int findBestSlot() {
      Inventory playerInventory = this.mc.player.getInventory();
      int i = -1;
      int i2 = 0;

      for (int i3 = 0; i3 < 36; i3++) {
         if (this.slotEligible(i3)) {
            ItemStack stack = playerInventory.getItem(i3);
            if (isSameItem(stack, this.targetStack) && stack.getCount() > i2) {
               i2 = stack.getCount();
               i = i3;
            }
         }
      }

      return i;
   }

   private int countTargetItems() {
      Inventory playerInventory = this.mc.player.getInventory();
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         if (this.slotEligible(i2)) {
            ItemStack stack = playerInventory.getItem(i2);
            if (isSameItem(stack, this.targetStack)) {
               i += stack.getCount();
            }
         }
      }

      return i;
   }

   private int pickHotbarSlot() {
      if (this.swapHotbarSlot >= 0) {
         return this.swapHotbarSlot;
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

   private static int containerSlot(int i) {
      return i < 9 ? 36 + i : i;
   }

   private boolean screenBlocked() {
      Screen screen = this.mc.screen;
      if (screen == null) {
         return false;
      } else if (!(screen instanceof AbstractContainerScreen)) {
         this.stageStartMs = System.currentTimeMillis();
         return true;
      } else {
         if (this.clickAllowed()) {
            this.mc.player.closeContainer();
            this.rateLimitUntil = Math.max(this.rateLimitUntil, System.currentTimeMillis() + randomPause());
         }

         return true;
      }
   }

   private boolean inventoryMenuReady() {
      LocalPlayer player = this.mc.player;
      return player.containerMenu != player.inventoryMenu ? false : this.clicksReady();
   }

   private boolean clicksReady() {
      if (!this.rotating && (!SilentView.INSTANCE.engaged() || System.currentTimeMillis() - this.aimReleasedAt >= 1000L)) {
         if (!this.clickAllowed()) {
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

   private void releaseInputHold() {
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
            this.nextClickMs = System.currentTimeMillis() + this.randomClickDelay();
         }
      }
   }

   private void sendCommand(String string) {
      if (this.mc.getConnection() != null) {
         this.mc.getConnection().sendCommand(string);
         long l = System.currentTimeMillis();
         this.commandSentAt = l;
         this.lastCommandMs = l;
         this.commandDelayMs = -1L;
      }
   }

   private boolean clickAllowed() {
      long l = System.currentTimeMillis();
      if (l < this.nextClickMs) {
         return false;
      } else {
         this.nextClickMs = l + this.randomClickDelay();
         return true;
      }
   }

   private long randomClickDelay() {
      double d = clamp(1.0 + ThreadLocalRandom.current().nextGaussian() * 0.22, 0.72, 1.8);
      long l = (long)(110.0 * d);
      if (ThreadLocalRandom.current().nextInt(100) < 6) {
         l += ThreadLocalRandom.current().nextLong(140L, 520L);
      }

      return l + ThreadLocalRandom.current().nextLong(10L, 60L);
   }

   private boolean rateLimitAllowed(long l, int i) {
      if (this.commandDelayMs < 0L || this.commandKind != i) {
         this.commandDelayMs = this.commandDelay(i);
         this.commandKind = i;
      }

      if (l < Math.max(this.rateLimitUntil, this.lastCommandMs + this.commandDelayMs)) {
         this.stageStartMs = l;
         return false;
      } else {
         long l2 = i == 1 ? l : AuctionRateLimiter.nextFree(i, this.searchesPerMinuteSetting.getInt(), l);
         if (l2 <= l) {
            return true;
         } else {
            this.rateLimitUntil = l2 + jitter(900L, 0.6, 150L, 5000L);
            this.stageStartMs = l;
            if (this.rateLimitUntil - l > 5000L && l - this.lastLimitAlertMs > 20000L) {
               this.lastLimitAlertMs = l;
               this.alert(
                  Localization.s("Auction limit, waiting ", "Лимит аукциона, жду ")
                     + (this.rateLimitUntil - l + 999L) / 1000L
                     + Localization.s(" s", " с"),
                  false
               );
            }

            return false;
         }
      }
   }

   private long commandDelay(int i) {
      if (i == 1) {
         return this.clickSampler.draw(3, 1.4);
      } else {
         double d = 60000.0 / AuctionRateLimiter.limit(this.searchesPerMinuteSetting.getInt());
         return this.clickSampler.draw(4, d * 0.75 / 1500.0);
      }
   }

   private static long randomPause() {
      return jitter(850L, 0.35, 450L, 3000L);
   }

   private static int randomBatchLimit() {
      return 14 + ThreadLocalRandom.current().nextInt(11);
   }

   private static long jitter(long l, double d, long m, long n) {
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

   private boolean handleSlowDown() {
      this.responseCode = 0;
      this.awaitingScan = false;
      if (AuctionRateLimiter.warn() >= 2) {
         this.alert(
            Localization.s("The server is cutting the commands", "Сервер режет команды"),
            false
         );
         this.finishSelling();
         return false;
      } else {
         long l = System.currentTimeMillis();
         long l2 = jitter(25000L, 0.25, 15000L, 45000L);
         this.rateLimitUntil = Math.max(this.rateLimitUntil, l + l2);
         this.alert(
            Localization.s(
                  "The server asks to slow down, pause ",
                  "Сервер просит медленнее, пауза "
               )
               + (l2 + 999L) / 1000L
               + Localization.s(" s", " с"),
            false
         );
         this.stageStartMs = l;
         return true;
      }
   }

   private void handleRefusal() {
      String text = this.responseText;
      String text2 = text.isEmpty()
         ? Localization.s("The auction refused", "Аукцион отказал")
         : Localization.s("The auction refused: ", "Аукцион отказал: ") + text;
      if (++this.refusalCount >= 3) {
         this.alert(text2, false);
         this.finishSelling();
      } else {
         this.abortItem(text2, false, true);
      }
   }

   private void setStage(AutoSellStage arg) {
      if (this.stage != arg) {
         this.stage = arg;
         this.stageStartMs = System.currentTimeMillis();
         this.storageGuardAt = 0L;
      }
   }

   private void resetState() {
      this.releaseInputHold();
      this.releaseUseKey();
      this.releaseAim();
      this.chestPos = null;
      this.chestKeyPos = null;
      this.chestAimPoint = null;
      this.lastChestClickMs = 0L;
      this.hotbarSnapshot = null;
      Arrays.fill(this.hotbarFilledSlots, false);
      this.stage = AutoSellStage.IDLE;
      this.stageStartMs = 0L;
      this.storageGuardAt = 0L;
      this.finishAfterRestore = false;
      this.awaitingScan = false;
      this.responseCode = 0;
      this.responseText = "";
      this.targetStack = ItemStack.EMPTY;
      this.targetKey = "";
      this.targetQuery = "";
      this.countBeforeList = -1;
      this.handMissCount = 0;
      this.refusalCount = 0;
      this.sendAtMs = 0L;
      this.ahOpenAttempted = false;
      this.listedCount = 0;
      this.swapHotbarSlot = -1;
      this.restoreHotbarSlot = -1;
      this.restoreInvSlot = -1;
      this.savedSelectedSlot = -1;
   }

   private void alert(String string, boolean bl) {
      JLog.out.println("AutoSell: " + string);
      HudManager.alert(this.getName(), string, bl ? Icons.CHECK : Icons.INFO, bl);
   }
}
