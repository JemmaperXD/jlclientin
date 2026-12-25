package jldlc.modules.player;

import jldlc.internal.JLog;
import jldlc.Jldlc;
import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.BotDriver;
import jldlc.internal.NeuroStudioOverlay;
import jldlc.internal.HudManager;
import jldlc.internal.BotScenario;
import jldlc.internal.MineDiscovery;
import jldlc.internal.MineHudRow;
import jldlc.internal.AutoMineState;
import jldlc.internal.AutoMineOverrides;
import jldlc.internal.ItemTextNormalizer;
import jldlc.internal.AnarchySlotRegistry;
import jldlc.internal.LobbyHopController;
import jldlc.internal.MineBounds;
import jldlc.internal.MineBoardInfo;
import jldlc.internal.MineBoardReader;
import jldlc.internal.BuyerMenuAutomation;
import jldlc.internal.WalkerStatus;
import jldlc.internal.MinerWalker;
import jldlc.internal.AutoEater;
import jldlc.internal.SilentAimController;
import jldlc.internal.InventoryJob;
import jldlc.internal.InventoryJobRunner;
import jldlc.internal.InventoryLayoutPlanner;
import jldlc.internal.AutoMinePolicy;
import jldlc.internal.AutoMineDecision;
import jldlc.internal.MineTargetEntry;
import jldlc.internal.MineTargetAction;
import jldlc.internal.MineScheduler;
import jldlc.internal.RoutineStatus;
import jldlc.internal.SupplyBaseRoutine;
import jldlc.internal.MineTier;
import jldlc.internal.DiamondOreRenderer;
import jldlc.internal.AimModel;
import jldlc.internal.AimEngine;
import jldlc.internal.NeuralMinerController;
import jldlc.internal.MineModel;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.internal.PacketChannelHook;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.combat.NeuroRotation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;

public class AutoMine extends Module {
   private static final int nfm = 0;
   private static final double BOARD_SCAN_DISTANCE = 72.0;
   private static final double BOARD_MATCH_DISTANCE = 36.0;
   private static final double nfp = 30.0;
   private static final double nfq = 6.0;
   private static final int nfr = 3;
   private static final long REASON_COOLDOWN_MS = 600000L;
   private static final Pattern SECONDS_PATTERN = Pattern.compile("(\\d+)\\s*сек");
   private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+)");
   private static final String DEFAULT_ANARCHIES = "103-112, 203-234, 302-323, 501-514, 901-904";
   private static final String ANARCHY_COMMAND_PREFIX = "an";
   private static final String WARP_COMMAND = "warp mine";
   private static final long DEFAULT_WAIT_MS = 30000L;
   private static final long DEFAULT_LEAD_MS = 7000L;
   private static final long DEFAULT_MIN_MINE_MS = 25000L;
   private static final long DEFAULT_MAX_MINE_MS = 150000L;
   private static final String STAIRS_COORDS = "-61 69 35";
   private static final String BUYER_NAME = "buyer";
   private static final String SIT_COMMAND = "sit";
   private static final String HOME_COMMAND = "home";
   private static final int MIN_PICKAXE_DURABILITY = 190;
   private static final int ngh = 576;
   private static final float ngi = 3.0F;
   private static final int ngj = 576;
   private static final int MIN_ORES_TO_MINE = 20;
   private static final long RECENT_REFRESH_MS = 60000L;
   private static final long ngm = 20000L;
   private static final Set<String> JUNK_BLOCKS = Set.of(
      "minecraft:cobblestone",
      "minecraft:cobbled_deepslate",
      "minecraft:stone",
      "minecraft:granite",
      "minecraft:diorite",
      "minecraft:andesite",
      "minecraft:tuff",
      "minecraft:calcite",
      "minecraft:deepslate",
      "minecraft:gravel",
      "minecraft:dirt",
      "minecraft:netherrack",
      "minecraft:blackstone",
      "minecraft:basalt",
      "minecraft:smooth_basalt",
      "minecraft:flint"
   );
   private final StringSetting storageAnarchySetting = this.add(new StringSetting("Анка склада", "", 16));
   private final BoolSetting commonMinesSetting = this.add(new BoolSetting("Обычные шахты", true));
   private final BoolSetting mythicMinesSetting = this.add(new BoolSetting("Мифические шахты", true));
   private final BoolSetting legendaryMinesSetting = this.add(new BoolSetting("Легендарные шахты", true));
   private final BoolSetting breakPredictSetting = this.add(new BoolSetting("Предикт ломания", true));
   private final ActionButtonsSetting neuroMiningSetting = this.add(
      new ActionButtonsSetting(
         "Нейро-копание", new ActionButton("Записать и обучить", Icons.LAYERS, NeuroStudioOverlay::openMine)
      )
   );
   private static AutoMine instance;
   private static boolean packetHookInstalled;
   private BotDriver botDriver;
   private final MineScheduler scheduler = new MineScheduler();
   private final AutoMinePolicy policy = new AutoMinePolicy();
   private final MinerWalker walker = new MinerWalker();
   private final InventoryJobRunner inventoryRunner = new InventoryJobRunner();
   private final AimEngine aimEngine = new AimEngine();
   private final SilentAimController silentAimController = new SilentAimController();
   private final SupplyBaseRoutine supplyRoutine = new SupplyBaseRoutine();
   private final BuyerMenuAutomation buyerAutomation = new BuyerMenuAutomation();
   private final AutoEater autoEater = new AutoEater();
   private final Map<Integer, MineBounds> mineBounds = new HashMap<>();
   private final Map<Integer, Vec3> boardPositions = new HashMap<>();
   private final Set<Integer> buyerVisited = new HashSet<>();
   private final Map<String, Long> supplyCooldowns = new HashMap<>();
   private final LobbyHopController lobbyHop = new LobbyHopController();
   private final Map<Integer, Long> checkedRefreshes = new HashMap<>();
   private final Map<Integer, Long> discoveredRefreshes = new HashMap<>();
   private boolean lobbyHopping;
   private boolean hopWasActive;
   private AutoMineState state = AutoMineState.START;
   private long stateSince;
   private int currentAnarchy = -1;
   private int targetAnarchy = -1;
   private boolean atMine;
   private LocalPlayer minePlayer;
   private int hopAnarchy = -1;
   private long hopStart;
   private boolean hopTimeArmed;
   private ClientLevel hopLevel;
   private LocalPlayer nhz;
   private Vec3 hopStartPos;
   private boolean alreadyConnected;
   private boolean hopFailed;
   private int hopAttempts;
   private long hopRetryAt;
   private long nif;
   private int warpAttempts;
   private Vec3 warpStartPos;
   private ClientLevel warpLevel;
   private LocalPlayer warpPlayer;
   private long warpEta;
   private boolean warpCancelled;
   private long warpArrivedAt;
   private int basePhase;
   private long nio;
   private boolean homeSent;
   private String supplyReasonText = "";
   private long supplyRetryAt;
   private int buyerAnarchy = -1;
   private boolean inventoryLaidOut;
   private boolean layoutPending;
   private long lastThrowTime;
   private int boardSeconds = -1;
   private long boardSeenAt;
   private MineTier waitTier;
   private MineTier mineTier;
   private long mineStart;
   private int settleTicks;
   private boolean settled;
   private int settleStartTick;
   private boolean inventoryFullNotified;
   private boolean parkedAtStairs;
   private boolean unsticking;
   private boolean pickaxeLowNotified;
   private long stuckSince;
   private long stairsRetryAt;
   private String stairsFailReason;
   private long lastJunkDropTime;
   private long lastPreSupplyJunkDrop;
   private Vec3 junkThrowPos;
   private Object junkAimToken;
   private long noPickaxeSince;
   private String lastNoteText = "";
   private int tickCount;

   public AutoMine() {
      super(
         "AutoMine", "Clears the anarchy auto-mines by itself", Category.PLAYER
      );
      if (instance == null) {
         instance = this;
      }

      this.walker.target(AutoMine::isDiamondOre);
      this.walker.junk(arg -> InventoryJobRunner.isJunkStack(arg, JUNK_BLOCKS));
      this.walker.onSit(this::sendSitCommand);
      this.supplyRoutine.walker().junk(arg -> InventoryJobRunner.isJunkStack(arg, JUNK_BLOCKS));
      this.supplyRoutine.notes(string -> this.note(string, Icons.INFO));
      this.lobbyHop.notes(string -> this.note(string, Icons.NAV));
      if (!packetHookInstalled) {
         packetHookInstalled = true;
         PacketChannelHook.listen(AutoMine::echoPacket);
      }
   }

   @Override
   public boolean isMaintenance() {
      return false;
   }

   private static void echoPacket(Packet<?> arg) {
      AutoMine autoMine = instance;
      if (autoMine != null && autoMine.botDriver == null && autoMine.isEnabled()) {
         autoMine.walker.echo(arg);
      }
   }

   public void onPacket(Packet<?> arg) {
      if (this.isEnabled()) {
         this.walker.echo(arg);
      }
   }

   public static boolean busy() {
      AutoMine autoMine = instance;
      return autoMine != null && autoMine.isEnabled() && autoMine.state != AutoMineState.START;
   }

   public void attachBot(BotDriver arg) {
      this.botDriver = arg;
      this.aimEngine.tickOnly();
   }

   public boolean isBotInstance() {
      return this.botDriver != null;
   }

   public void copySettingsFrom(AutoMine autoMine) {
      if (autoMine != null && autoMine != this) {
         List list = autoMine.getSettings();
         List list2 = this.getSettings();

         for (int i = 0; i < Math.min(list.size(), list2.size()); i++) {
            Setting setting = (Setting)list.get(i);
            Setting setting2 = (Setting)list2.get(i);
            if (setting instanceof BoolSetting boolSetting && setting2 instanceof BoolSetting boolSetting2) {
               boolSetting2.set(boolSetting.get());
            } else if (setting instanceof StringSetting stringSetting && setting2 instanceof StringSetting stringSetting2) {
               stringSetting2.set(stringSetting.get());
            }
         }
      }
   }

   private void syncFromMainModule() {
      Jldlc client = Jldlc.getInstance();
      if (client != null && client.getModuleManager() != null) {
         AutoMine autoMine = client.getModuleManager().get(AutoMine.class);
         if (autoMine != null && autoMine != this && !autoMine.isBotInstance()) {
            Set set2 = Collections.newSetFromMap(new IdentityHashMap());
            set2.addAll(List.of(this.botSettings()));
            List list = autoMine.getSettings();
            List list2 = this.getSettings();

            for (int i = 0; i < Math.min(list.size(), list2.size()); i++) {
               Setting setting = (Setting)list.get(i);
               Setting setting2 = (Setting)list2.get(i);
               if (!set2.contains(setting2)) {
                  if (setting instanceof BoolSetting boolSetting && setting2 instanceof BoolSetting boolSetting2 && boolSetting.get() != boolSetting2.get()) {
                     boolSetting2.set(boolSetting.get());
                  } else if (setting instanceof StringSetting stringSetting && setting2 instanceof StringSetting stringSetting2 && !stringSetting.get().equals(stringSetting2.get())) {
                     stringSetting2.set(stringSetting.get());
                  }
               }
            }
         }
      }
   }

   public Setting[] botSettings() {
      return new Setting[]{this.storageAnarchySetting, this.commonMinesSetting, this.mythicMinesSetting, this.legendaryMinesSetting, this.breakPredictSetting};
   }

   public int mined() {
      return this.walker.mined();
   }

   public String lastNote() {
      return this.lastNoteText;
   }

   public static String hudStatus() {
      AutoMine autoMine = instance;
      return autoMine == null ? null : autoMine.status();
   }

   public static List<MineHudRow> hudRows() {
      AutoMine autoMine = instance;
      ArrayList<MineHudRow> list = new ArrayList<>();
      if (autoMine != null && autoMine.isEnabled()) {
         long l = System.currentTimeMillis();

         for (MineTargetEntry qqm2 : autoMine.scheduler.entries()) {
            if (qqm2.tier != null && qqm2.refreshAt > l - 2000L) {
               boolean flag = qqm2.id == autoMine.targetAnarchy || qqm2.id == autoMine.currentAnarchy && (autoMine.state == AutoMineState.WAIT || autoMine.state == AutoMineState.MINE);
               list.add(new MineHudRow(qqm2.id, qqm2.tier, qqm2.refreshAt, flag));
            }
         }

         list.sort((arg, arg2) -> Long.compare(arg.refreshAt(), arg2.refreshAt()));
         return list.size() > 8 ? new ArrayList<>(list.subList(0, 8)) : list;
      } else {
         return list;
      }
   }

   public String status() {
      if (!this.isEnabled()) {
         return null;
      } else {
         long l = System.currentTimeMillis();
         if (this.lobbyHop.active()) {
            return this.lobbyHop.status();
         } else if (this.buyerAutomation.active()) {
            return "Включаю авто-скупку";
         } else if (this.autoEater.active()) {
            return "Ем";
         } else {
            return switch (this.state) {
               case START, DECIDE -> "Выбираю шахту";
               case HOP -> "Захожу на "
                  + this.hopAnarchy
                  + (this.hopAttempts > 0 ? " (повтор " + this.hopAttempts + ")" : "");
               case ARRIVE -> "Смотрю табличку на " + this.currentAnarchy;
               case WARP -> this.warpArrivedAt > 0L
                  ? "Смотрю табличку"
                  : (
                     this.warpEta > l
                        ? "Варп на шахту · " + (this.warpEta - l + 999L) / 1000L + " с"
                        : "Варп на шахту"
                  );
               case WAIT -> {
                  MineTargetEntry qqm2 = this.scheduler.entry(this.currentAnarchy);
                  String text = !this.parkedAtStairs
                     ? "Жду "
                     : (
                        this.walker.parked()
                           ? (
                              this.mc.player != null && this.mc.player.isPassenger()
                                 ? "Сижу на ступеньках, жду "
                                 : "У ступенек, жду "
                           )
                           : "Иду к ступенькам, жду "
                     );
                  yield text
                     + (this.waitTier == null ? "шахту" : this.waitTier.title())
                     + (qqm2 == null ? "" : " · " + clock(qqm2.refreshAt - l));
               }
               case SETTLE -> "Шахта обновилась";
               case MINE -> "Копаю "
                  + (this.mineTier == null ? "шахту" : this.mineTier.title())
                  + " · "
                  + this.walker.mined()
                  + " алм."
                  + (this.walker.hasBrain() ? " · нейро" + this.njw() : "");
               case IDLE -> "Жду";
               case BASE -> {
                  switch (this.basePhase) {
                     case -1:
                        yield "На склад ("
                           + this.supplyReasonText
                           + ") · на "
                           + this.storageAnarchyNumber()
                           + " уже "
                           + 3
                           + " наших, жду очереди ("
                           + Math.max(1, AnarchySlotRegistry.position(this.slotRegistryKey()))
                           + "-й)";
                     case 0:
                        yield "На склад (" + this.supplyReasonText + ") · захожу на " + this.storageAnarchyNumber();
                     case 1:
                        yield this.warpEta > l
                           ? "Телепорт на склад · " + (this.warpEta - l + 999L) / 1000L + " с"
                           : "Телепорт на склад";
                     default:
                        yield this.supplyRoutine.status();
                  }
               }
            };
         }
      }
   }

   private String njw() {
      NeuralMinerController toq2 = this.walker.brain();
      double d = toq2 == null ? Double.NaN : toq2.ratio();
      if (Double.isNaN(d)) {
         return "";
      } else {
         long l = Math.round((d - 1.0) * 100.0);
         return " " + (l >= 0L ? "+" : "") + l + "% к тебе";
      }
   }

   public static NeuralMinerController neuroBrain() {
      AutoMine autoMine = instance;
      return autoMine != null && autoMine.isEnabled() ? autoMine.walker.brain() : null;
   }

   public String debug() {
      return this.state
         + " here="
         + this.currentAnarchy
         + " mined="
         + this.walker.mined()
         + " thrown="
         + this.inventoryRunner.thrown()
         + " reverts="
         + this.walker.reverts()
         + " predict=["
         + this.walker.predicted()
         + "] hop="
         + this.scheduler.hopMs()
         + " warp="
         + this.scheduler.warpMs()
         + (this.walker.area() == null ? "" : " area=" + this.walker.area())
         + " "
         + this.walker.dozer()
         + " ["
         + this.walker.sweepStats()
         + "]";
   }

   public String action() {
      return this.walker.action() + String.format(Locale.ROOT, " plan=%.1f", this.aimEngine.lastPlan());
   }

   public static void onMessage(Component arg) {
      AutoMine autoMine = instance;
      if (autoMine != null) {
         autoMine.onChat(arg);
      }
   }

   public void onChat(Component arg) {
      if (this.isEnabled() && arg != null) {
         this.lobbyHop.onChat(arg);
         String text = ItemTextNormalizer.title(arg.getString());
         boolean flag = this.state == AutoMineState.HOP || this.state == AutoMineState.BASE && this.basePhase == 0;
         boolean flag2 = this.state == AutoMineState.WARP || this.state == AutoMineState.BASE && this.basePhase == 1;
         if (flag) {
            if ((
                  !text.contains("уже")
                     || !text.contains("сервер")
                        && !text.contains("подключ")
                        && !text.contains("находит")
               )
               && !text.contains("already connected")) {
               if (text.contains("недоступ")
                  || text.contains("не удалось подключ")
                  || text.contains("not available")
                  || text.contains("переполнен")) {
                  this.hopFailed = true;
               }
            } else {
               this.alreadyConnected = true;
            }
         }

         if (flag2) {
            if (text.contains("отменен") || text.contains("отменён")) {
               this.warpCancelled = true;
            } else if (text.contains("через")
               && (text.contains("перемещ") || text.contains("телепорт"))) {
               Matcher matcher2 = SECONDS_PATTERN.matcher(text);
               if (matcher2.find()) {
                  this.warpEta = System.currentTimeMillis() + Integer.parseInt(matcher2.group(1)) * 1000L + 300L;
               }
            }
         }
      }
   }

   private boolean allowHopping() {
      Boolean bool = AutoMineOverrides.solo;
      return bool == null || !bool;
   }

   private static String anarchyList() {
      String text = AutoMineOverrides.anarchies;
      return text != null ? text : "103-112, 203-234, 302-323, 501-514, 901-904";
   }

   private static long minMineMs() {
      Long num = AutoMineOverrides.minMineMs;
      return num != null ? num : 25000L;
   }

   private static long maxMineMs() {
      Long num = AutoMineOverrides.maxMineMs;
      return num != null ? num : 150000L;
   }

   private Set<MineTier> enabledTiers() {
      EnumSet enumSet = EnumSet.noneOf(MineTier.class);
      if (this.commonMinesSetting.get()) {
         enumSet.add(MineTier.COMMON);
      }

      if (this.mythicMinesSetting.get()) {
         enumSet.add(MineTier.MYTHIC);
      }

      if (this.legendaryMinesSetting.get()) {
         enumSet.add(MineTier.LEGENDARY);
      }

      return enumSet.isEmpty() ? EnumSet.allOf(MineTier.class) : enumSet;
   }

   private static boolean isDiamondOre(BlockState arg) {
      return arg.is(Blocks.DIAMOND_ORE) || arg.is(Blocks.DEEPSLATE_DIAMOND_ORE);
   }

   private void sendSitCommand() {
      if (this.mc.getConnection() != null) {
         this.mc.getConnection().sendCommand("sit");
      }
   }

   @Override
   protected void onEnable() {
      this.scheduler.clear();
      this.currentAnarchy = -1;
      this.targetAnarchy = -1;
      this.atMine = false;
      this.boardSeconds = -1;
      this.inventoryFullNotified = false;
      this.noPickaxeSince = 0L;
      this.lastNoteText = "";
      this.buyerVisited.clear();
      this.supplyCooldowns.clear();
      this.checkedRefreshes.clear();
      this.discoveredRefreshes.clear();
      this.lobbyHop.reset(this.slotRegistryKey());
      this.lobbyHopping = false;
      this.supplyRetryAt = 0L;
      this.layoutPending = false;
      this.supplyRoutine.forget();
      this.walker.resetCounters();
      this.silentAimController.reset();
      this.aimEngine.reset();
      this.aimEngine.forgetFrame();
      LocalPlayer player = this.mc.player;
      this.inventoryLaidOut = player != null
         && InventoryLayoutPlanner.ready(player.getInventory())
         && InventoryLayoutPlanner.misplaced(player.getInventory(), InventoryLayoutPlanner.targets(player.getInventory(), player.getOffhandItem())) == 0;
      this.enterState(AutoMineState.START);
   }

   @Override
   protected void onDisable() {
      this.walker.stop(this.mc);
      this.supplyRoutine.stop(this.mc);
      this.buyerAutomation.cancel(this.mc);
      this.autoEater.stop(this.mc, this.mc.player);
      this.inventoryRunner.cancel(this.mc);
      this.aimEngine.reset();
      this.aimEngine.forgetFrame();
      if (this.botDriver == null) {
         DiamondOreRenderer.clear();
      }

      this.lobbyHop.reset(this.slotRegistryKey());
      AnarchySlotRegistry.cancel(this.slotRegistryKey());
      this.state = AutoMineState.START;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.aimEngine.newTick();
      LocalPlayer player = arg.player;
      if (player != null) {
         if (this.lobbyHopping) {
            this.walker.releaseKeys(arg);
            this.supplyRoutine.walker().releaseKeys(arg);
         } else if (this.inventoryRunner.busy()) {
            this.walker.releaseKeys(arg);
            this.supplyRoutine.walker().releaseKeys(arg);
            this.inventoryRunner.startTick(arg);
         } else if (this.autoEater.active()) {
            this.walker.releaseKeys(arg);
            this.supplyRoutine.walker().releaseKeys(arg);
            this.autoEater.startTick(arg);
         } else if (this.unsticking) {
            this.supplyRoutine.walker().releaseKeys(arg);
            this.walker.startTick(arg, player);
         } else if (this.state == AutoMineState.BASE) {
            this.walker.releaseKeys(arg);
            if (this.basePhase == 2) {
               this.supplyRoutine.startTick(arg, player);
            } else {
               this.supplyRoutine.walker().releaseKeys(arg);
            }
         } else if (!this.buyerAutomation.active() && this.walkerActive()) {
            this.walker.startTick(arg, player);
         } else {
            this.walker.releaseKeys(arg);
         }
      }
   }

   private void updateStuck(Minecraft arg, LocalPlayer arg2, long l) {
      boolean flag = arg2.isAlive() && (this.state != AutoMineState.BASE || this.basePhase != 2) && !this.walkerActive() && MinerWalker.trapped(arg.level, arg2) != null;
      if (!flag) {
         if (this.unsticking) {
            this.unsticking = false;
            if (!this.walkerActive()) {
               this.walker.stop(arg);
            }
         }
      } else {
         if (this.autoEater.active()) {
            this.autoEater.stop(arg, arg2);
         }

         if (!this.unsticking) {
            this.unsticking = true;
            this.stuckSince = l;
            this.note("Застрял в блоках — выкапываюсь", Icons.ALERT);
         }

         if (this.walker.status() != WalkerStatus.WORKING || !this.walker.guarding()) {
            this.walker.guard(MineBounds.empty(arg2.blockPosition()));
         }
      }
   }

   private boolean tickLobbyHop(Minecraft arg, LocalPlayer arg2, long l) {
      if (this.lobbyHop.tick(arg, arg2, this.slotRegistryKey(), this.storageAnarchySetting.get(), l)) {
         if (!this.lobbyHopping) {
            this.lobbyHopping = true;
            this.hopWasActive = false;
            this.walker.stop(arg);
            this.supplyRoutine.stop(arg);
            this.buyerAutomation.cancel(arg);
            this.autoEater.stop(arg, arg2);
            this.inventoryRunner.cancel(arg);
            this.unsticking = false;
            this.parkedAtStairs = false;
            this.targetAnarchy = -1;
            this.enterState(AutoMineState.IDLE);
         }

         this.hopWasActive = this.hopWasActive | this.lobbyHop.active();
         this.aimEngine.assistAt(arg, arg2, null, null, 1);
         return true;
      } else {
         boolean flag = this.lobbyHop.takeReturned();
         if (flag || this.lobbyHopping) {
            this.lobbyHopping = false;
            if (!flag && !this.hopWasActive) {
               this.enterState(AutoMineState.DECIDE);
            } else {
               this.currentAnarchy = !this.allowHopping() ? 0 : (flag ? this.storageAnarchyNumber() : -1);
               this.atMine = false;
               this.noPickaxeSince = 0L;
               this.enterState(AutoMineState.START);
            }
         }

         return false;
      }
   }

   private boolean walkerActive() {
      return this.state == AutoMineState.MINE || (this.state == AutoMineState.WAIT || this.state == AutoMineState.SETTLE) && this.walker.status() == WalkerStatus.WORKING;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.tickCount++;
      if (this.botDriver != null && this.tickCount % 20 == 1) {
         this.syncFromMainModule();
      }

      LocalPlayer player = arg.player;
      if (player != null && arg.level != null) {
         AnarchySlotRegistry.keep(this.slotRegistryKey());
         if (this.botDriver == null) {
            PacketChannelHook.ensure(arg);
         }

         MineModel ttb2 = NeuroRotation.mineModel();
         AimModel tck2 = ttb2 != null ? ttb2.hand : NeuroRotation.model(BotScenario.MINE);
         double d = ttb2 != null ? NeuroRotation.mineBoost() : 0.0;
         this.aimEngine.use(tck2 != null ? tck2 : AimModel.profile1());
         this.aimEngine.tune(1.0 + d, 1.0, 1.0);
         this.aimEngine.reactionScale(1.0 / (1.0 + 2.0 * d));
         this.aimEngine.verticalAware(ttb2 == null);
         this.aimEngine.cap(ttb2 != null && ttb2.style.turnCap > 0.0F ? ttb2.style.turnCap * (1.0 + d) : 0.0);
         this.aimEngine.pointSize(ttb2 != null ? 0.5 : 0.3);
         this.silentAimController.cap(110.0);
         this.walker.boost(d);
         this.walker.brain(ttb2);
         this.walker.configure(tck2 != null ? null : this.silentAimController, ttb2 == null || ttb2.style.sprints(), true);
         this.walker.predict(this.breakPredictSetting.get(), arg);
         this.supplyRoutine.walker().configure(this.silentAimController, true, false);
         this.inventoryRunner.noThrow = this.state == AutoMineState.BASE;
         this.applyPolicy();
         if (arg.screen instanceof DeathScreen && player.isDeadOrDying() && this.tickCount % 20 == 0) {
            player.respawn();
            arg.setScreen(null);
         }

         if (player.isDeadOrDying() && this.state == AutoMineState.BASE) {
            this.supplyRoutine.stop(arg);
            this.enterState(AutoMineState.DECIDE);
         }

         if (this.atMine && this.minePlayer != player) {
            this.atMine = false;
         }

         long l = System.currentTimeMillis();
         if (!this.tickLobbyHop(arg, player, l)) {
            this.updateStuck(arg, player, l);
            boolean flag = !this.unsticking && (this.state != AutoMineState.BASE || this.basePhase == 2 && this.supplyRoutine.canPause());
            if (this.tickCount % 10 == 0
               && !this.autoEater.active()
               && !this.inventoryRunner.busy()
               && !this.buyerAutomation.active()
               && arg.screen == null
               && flag
               && player.isAlive()
               && AutoEater.hungry(player)) {
               if (AutoEater.canEat(player)) {
                  this.autoEater.start(player);
               } else {
                  int i = AutoEater.stored(player);
                  if (i >= 0) {
                     this.inventoryRunner.swaps(i, player.getOffhandItem().isEmpty() ? 40 : 8);
                  }
               }
            }

            try {
               if (!this.autoEater.active() && !this.inventoryRunner.busy() && (!this.unsticking || l - this.stuckSince >= 12000L)) {
                  this.tickState(arg, player, l);
               }
            } catch (RuntimeException runtimeException) {
               JLog.out.println("AutoMine: " + runtimeException);
               runtimeException.printStackTrace();
               this.walker.stop(arg);
               this.supplyRoutine.stop(arg);
               this.enterState(AutoMineState.DECIDE);
            }

            if (this.inventoryRunner.busy()) {
               this.inventoryRunner.endTick(arg, player, JUNK_BLOCKS);
            }

            if (this.botDriver == null) {
               this.updateOreRenderer(arg, player);
            }

            if (this.inventoryRunner.busy()) {
               if (this.inventoryRunner.job() == InventoryJob.JUNK && this.junkThrowPos != null) {
                  this.aimAt(arg, player, this.junkAimToken, this.junkThrowPos);
               } else {
                  this.aimEngine.assistAt(arg, player, null, null, 1);
               }
            } else if (this.autoEater.active()) {
               this.autoEater.endTick(arg, player);
               this.aimEngine.assistAt(arg, player, null, null, 1);
            } else if (this.unsticking) {
               this.walker.endTick(arg, player, this.aimEngine);
            } else if (this.state == AutoMineState.BASE) {
               if (this.basePhase != 2) {
                  this.aimEngine.assistAt(arg, player, null, null, 1);
               }
            } else if (this.walkerActive() && !this.buyerAutomation.active()) {
               this.walker.endTick(arg, player, this.aimEngine);
            } else {
               this.aimEngine.assistAt(arg, player, null, null, 1);
            }
         }
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null && arg.screen == null && arg.mouseHandler.isMouseGrabbed()) {
         this.aimEngine.frame(arg, player);
      } else {
         this.aimEngine.forgetFrame();
      }
   }

   private void aimAt(Minecraft arg, LocalPlayer arg2, Object object, Vec3 arg3) {
      this.aimEngine.assistAt(arg, arg2, null, null, 1);
      this.silentAimController.aim(arg, arg2, object, arg3);
   }

   private void tickState(Minecraft arg, LocalPlayer arg2, long l) {
      if (this.buyerAutomation.active()) {
         if (this.buyerAutomation.tick(arg, arg2, l)) {
            this.buyerVisited.add(this.buyerAnarchy);
            this.note(
               "Авто-скупка"
                  + (this.buyerAnarchy > 0 ? " на " + this.buyerAnarchy : "")
                  + ": "
                  + this.buyerAutomation.result(),
               this.buyerAutomation.ok() ? Icons.CHECK : Icons.ALERT
            );
         }
      } else {
         switch (this.state) {
            case START:
               this.stateStart(arg, arg2, l);
               break;
            case DECIDE:
               this.stateDecide(arg, arg2, l);
               break;
            case HOP:
               this.stateHop(arg, arg2, l);
               break;
            case ARRIVE:
               this.stateArrive(arg, arg2, l);
               break;
            case WARP:
               this.stateWarp(arg, arg2, l);
               break;
            case WAIT:
               this.stateWait(arg, arg2, l);
               break;
            case SETTLE:
               this.stateSettle(arg, arg2, l);
               break;
            case MINE:
               this.stateMine(arg, arg2, l);
               break;
            case IDLE:
               if (this.tickCount % 20 == 0 && this.maybeGoToBase(arg, arg2, l)) {
                  return;
               }

               if (l - this.stateSince > 2500L) {
                  this.enterState(AutoMineState.DECIDE);
               }
               break;
            case BASE:
               this.stateBase(arg, arg2, l);
         }
      }
   }

   private void stateStart(Minecraft arg, LocalPlayer arg2, long l) {
      ArrayList list2 = new ArrayList<>(this.allowHopping() ? MineScheduler.parseList(anarchyList()) : List.of(0));
      list2.remove(Integer.valueOf(this.storageAnarchyNumber()));
      this.scheduler.list(list2);
      if (!this.allowHopping()) {
         this.currentAnarchy = 0;
      }

      MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
      if (pzp2 != null && pzp2.pos().distanceTo(arg2.position()) <= 30.0) {
         MineBounds pzc2 = MineBounds.detect(arg.level, pzp2.pos());
         if (pzc2 != null && pzc2.ores >= 20 && pzc2.distanceTo(arg2.position()) < 24.0) {
            this.markAtMine(arg2);
            if (this.currentAnarchy >= 0) {
               this.recordBoard(this.currentAnarchy, pzp2, l, false);
               this.mineBounds.put(this.currentAnarchy, pzc2);
               this.boardPositions.put(this.currentAnarchy, pzp2.pos());
            }

            this.mineTier = null;
            this.targetAnarchy = this.currentAnarchy;
            this.startMining(arg, arg2, pzc2, l);
            this.note("Копаю шахту рядом", Icons.PLAYER);
            return;
         }
      }

      this.enterState(AutoMineState.DECIDE);
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private void stateDecide(Minecraft arg, LocalPlayer arg2, long l) {
      if (!InventoryJobRunner.holdsPickaxe(arg2) && InventoryJobRunner.bestPickaxe(arg2.getInventory()) < 0 && !LobbyHopController.inLobby(arg2)) {
         if (this.noPickaxeSince == 0L) {
            this.noPickaxeSince = l;
         }

         if (l - this.noPickaxeSince > 5000L) {
            this.note("Нет кирки в инвентаре", Icons.ALERT);
            this.disableModule();
         }
      } else {
         this.noPickaxeSince = 0L;
         if (!this.maybeGoToBase(arg, arg2, l) && !this.checkPickaxe(arg, arg2, l)) {
            if (this.atMine) {
               Vec3 vec = this.boardPositions.get(this.currentAnarchy);
               if (vec != null && vec.distanceTo(arg2.position()) > 36.0) {
                  this.atMine = false;
               }
            }

            if (!this.allowHopping()) {
               this.currentAnarchy = 0;
               MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
               if (pzp2 == null) {
                  if (this.atMine) {
                     this.enterState(AutoMineState.IDLE);
                  } else {
                     this.startWarp(arg, arg2, l);
                  }

                  return;
               }

               this.boardPositions.put(0, pzp2.pos());
               this.recordBoard(0, pzp2, l, false);
            }

            MineTier qwj2 = this.currentAnarchy >= 0 ? this.scheduler.fresh(this.currentAnarchy, l, this.policy) : null;
            if (qwj2 != null && this.boardPositions.containsKey(this.currentAnarchy)) {
               this.targetAnarchy = this.currentAnarchy;
               this.mineTier = qwj2;
               if (this.atMine) {
                  this.beginSettle(true);
               } else {
                  this.startWarp(arg, arg2, l);
               }
            } else {
               MineDiscovery nes2 = this.currentAnarchy >= 0 ? this.discoverMine(arg, arg2, l) : null;
               if (nes2 == null) {
                  AutoMineDecision qqg2 = this.scheduler.decide(l, this.currentAnarchy, this.atMine ? 0L : this.scheduler.warpMs(), this.policy);
                  switch (qqg2.kind()) {
                     case SCAN:
                        this.targetAnarchy = -1;
                        this.startHop(arg, arg2, qqg2.id(), l);
                        break;
                     case GO:
                        this.targetAnarchy = qqg2.id();
                        if (qqg2.id() == this.currentAnarchy) {
                           if (this.atMine) {
                              this.startWaiting(arg, qqg2.entry(), l);
                           } else {
                              this.startWarp(arg, arg2, l);
                           }
                        } else {
                           MineTargetEntry qqm3 = qqg2.entry();
                           this.note(
                              "Иду на "
                                 + qqg2.id()
                                 + ": "
                                 + qqm3.tier.title()
                                 + " через "
                                 + clock(qqm3.refreshAt - l),
                              Icons.NAV
                           );
                           this.startHop(arg, arg2, qqg2.id(), l);
                        }
                        break;
                     case IDLE:
                        this.enterState(AutoMineState.IDLE);
                  }
               } else {
                  this.targetAnarchy = this.currentAnarchy;
                  MineTargetEntry qqm2 = this.scheduler.entry(this.currentAnarchy);
                  this.mineTier = qqm2 != null && qqm2.lastTier != null ? qqm2.lastTier : MineTier.COMMON;
                  String text = this.currentAnarchy > 0 ? " на " + this.currentAnarchy : "";
                  if (nes2.look() || !this.atMine && !(nes2.area().distanceTo(arg2.position()) < 24.0)) {
                     this.note(
                        nes2.look()
                           ? "Шахта"
                              + text
                              + " видна не вся, алмазов в ней много — иду посмотреть"
                           : "Шахта"
                              + text
                              + " только что обновилась: "
                              + nes2.diamonds()
                              + " алмазов — иду копать",
                        Icons.NAV
                     );
                     this.startWarp(arg, arg2, l);
                  } else {
                     this.note(
                        "Шахта"
                           + text
                           + " только что обновилась: "
                           + nes2.diamonds()
                           + " алмазов — копаю",
                        Icons.PLAYER
                     );
                     this.startMining(arg, arg2, nes2.area(), l);
                  }
               }
            }
         }
      }
   }

   private MineDiscovery discoverMine(Minecraft arg, LocalPlayer arg2, long l) {
      Vec3 vec = this.boardPositions.get(this.currentAnarchy);
      MineTargetEntry qqm2 = this.scheduler.entry(this.currentAnarchy);
      if (vec == null || qqm2 == null || this.currentAnarchy == this.storageAnarchyNumber() || arg.level == null) {
         return null;
      } else if (qqm2.refreshAt - l < this.policy.minMineMs + 20000L) {
         return null;
      } else if (isRecent(this.checkedRefreshes.get(this.currentAnarchy), qqm2.refreshAt)) {
         return null;
      } else {
         boolean flag = isRecent(this.discoveredRefreshes.get(this.currentAnarchy), qqm2.refreshAt);
         if (flag && !this.atMine) {
            this.checkedRefreshes.put(this.currentAnarchy, qqm2.refreshAt);
            return null;
         } else {
            MineBounds pzc2 = this.mineBounds.get(this.currentAnarchy);
            if (pzc2 == null || pzc2.distanceTo(vec) > 30.0) {
               pzc2 = MineBounds.detect(arg.level, vec);
               if (pzc2 == null) {
                  return null;
               }

               this.mineBounds.put(this.currentAnarchy, pzc2);
            }

            int i = countOres(arg.level, pzc2);
            if (i >= 20) {
               if (!this.atMine) {
                  this.discoveredRefreshes.put(this.currentAnarchy, qqm2.refreshAt);
               }

               return new MineDiscovery(pzc2, i, false);
            } else if (this.atMine || MineBounds.loaded(arg.level, vec)) {
               this.checkedRefreshes.put(this.currentAnarchy, qqm2.refreshAt);
               return null;
            } else if (!flag && i * 2 >= 20) {
               this.discoveredRefreshes.put(this.currentAnarchy, qqm2.refreshAt);
               return new MineDiscovery(pzc2, i, true);
            } else {
               return null;
            }
         }
      }
   }

   private static int countOres(Level arg, MineBounds arg2) {
      int i = 0;
      MutableBlockPos obj = new MutableBlockPos();

      for (int i2 = arg2.minX; i2 <= arg2.maxX; i2++) {
         for (int i3 = arg2.minZ; i3 <= arg2.maxZ; i3++) {
            if (arg.hasChunk(i2 >> 4, i3 >> 4)) {
               for (int i4 = arg2.minY; i4 <= arg2.maxY; i4++) {
                  if (isDiamondOre(arg.getBlockState(obj.set(i2, i4, i3)))) {
                     i++;
                  }
               }
            }
         }
      }

      return i;
   }

   private static boolean isRecent(Long long_, long l) {
      return long_ != null && Math.abs(long_ - l) < 60000L;
   }

   private void markChecked() {
      MineTargetEntry qqm2 = this.currentAnarchy >= 0 ? this.scheduler.entry(this.currentAnarchy) : null;
      if (qqm2 != null) {
         this.checkedRefreshes.put(this.currentAnarchy, qqm2.refreshAt);
      }
   }

   private void startHop(Minecraft arg, LocalPlayer arg2, int i, long l) {
      if (!AnarchySlotRegistry.enter(this.slotRegistryKey(), String.valueOf(i))) {
         AnarchySlotRegistry.cancel(this.slotRegistryKey());
         this.scheduler.block(i, l + 30000L);
         this.note("На " + i + " уже " + 3 + " наших — пропускаю", Icons.INFO);
         this.enterState(AutoMineState.DECIDE);
      } else {
         this.scheduler.scanned(i);
         this.hopAnarchy = i;
         this.hopStart = l;
         this.hopTimeArmed = true;
         this.hopAttempts = 0;
         this.hopRetryAt = 0L;
         this.sendHopCommand(arg, arg2);
         this.enterState(AutoMineState.HOP);
      }
   }

   private void sendHopCommand(Minecraft arg, LocalPlayer arg2) {
      this.hopLevel = arg.level;
      this.nhz = arg2;
      this.hopStartPos = arg2.position();
      this.alreadyConnected = false;
      this.hopFailed = false;
      arg.getConnection().sendCommand("an" + this.hopAnarchy);
   }

   private boolean hopCompleted(Minecraft arg, LocalPlayer arg2) {
      return arg.level != this.hopLevel || arg2 != this.nhz || this.hopStartPos != null && arg2.position().distanceTo(this.hopStartPos) > 48.0;
   }

   private void stateHop(Minecraft arg, LocalPlayer arg2, long l) {
      if (this.hopCompleted(arg, arg2) || this.alreadyConnected) {
         this.currentAnarchy = this.hopAnarchy;
         this.atMine = false;
         this.enterState(AutoMineState.ARRIVE);
      } else if (!this.hopFailed) {
         if (l - this.stateSince > 15000L) {
            this.scheduler.block(this.hopAnarchy, l + 90000L);
            this.note("Не пустило на " + this.hopAnarchy, Icons.ALERT);
            this.enterState(AutoMineState.DECIDE);
         }
      } else if (this.hopAttempts >= 3) {
         this.scheduler.block(this.hopAnarchy, l + 120000L);
         this.note("Анархия " + this.hopAnarchy + " недоступна, пропускаю", Icons.ALERT);
         this.enterState(AutoMineState.DECIDE);
      } else {
         if (this.hopRetryAt == 0L) {
            this.hopRetryAt = l + 2500L;
         } else if (l >= this.hopRetryAt) {
            this.hopAttempts++;
            this.hopRetryAt = 0L;
            this.hopTimeArmed = false;
            this.sendHopCommand(arg, arg2);
         }
      }
   }

   private void stateArrive(Minecraft arg, LocalPlayer arg2, long l) {
      if (arg.screen != null && !(arg.screen instanceof DeathScreen)) {
         if (l - this.stateSince > 20000L) {
            this.enterState(AutoMineState.DECIDE);
         }
      } else if (l - this.stateSince >= 1500L) {
         MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
         if (pzp2 != null) {
            this.boardPositions.put(this.currentAnarchy, pzp2.pos());
            this.recordBoard(this.currentAnarchy, pzp2, l, this.hopTimeArmed);
            this.hopTimeArmed = false;
            if (pzp2.pos().distanceTo(arg2.position()) <= 12.0) {
               this.markAtMine(arg2);
            }

            this.enterState(AutoMineState.DECIDE);
         } else {
            if (l - this.stateSince > 4000L) {
               this.startWarp(arg, arg2, l);
            }
         }
      }
   }

   private void startWarp(Minecraft arg, LocalPlayer arg2, long l) {
      this.warpAttempts = 0;
      this.enterState(AutoMineState.WARP);
      this.sendWarpCommand(arg, arg2, l, "warp mine");
   }

   private void sendWarpCommand(Minecraft arg, LocalPlayer arg2, long l, String string) {
      String text = string.trim();
      if (text.startsWith("/")) {
         text = text.substring(1);
      }

      if (!text.isEmpty()) {
         arg.getConnection().sendCommand(text);
      }

      this.warpAttempts++;
      this.nif = l;
      this.warpStartPos = arg2.position();
      this.warpLevel = arg.level;
      this.warpPlayer = arg2;
      this.warpEta = 0L;
      this.warpCancelled = false;
      this.warpArrivedAt = 0L;
   }

   private void stateWarp(Minecraft arg, LocalPlayer arg2, long l) {
      if (this.warpArrivedAt != 0L) {
         if (l - this.warpArrivedAt >= 700L) {
            MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
            if (pzp2 != null) {
               this.boardPositions.put(this.currentAnarchy, pzp2.pos());
               this.recordBoard(this.currentAnarchy, pzp2, l, this.hopTimeArmed);
               this.hopTimeArmed = false;
               this.enterState(AutoMineState.DECIDE);
            } else {
               if (l - this.warpArrivedAt > 6000L) {
                  this.note("Не вижу табличку шахты" + (this.currentAnarchy > 0 ? " на " + this.currentAnarchy : ""), Icons.ALERT);
                  if (this.allowHopping() && this.currentAnarchy >= 0 && this.scheduler.entry(this.currentAnarchy) == null) {
                     this.scheduler.block(this.currentAnarchy, l + 120000L);
                  }

                  this.enterState(AutoMineState.DECIDE);
               }
            }
         }
      } else {
         boolean flag = arg.level != this.warpLevel || arg2 != this.warpPlayer || arg2.position().distanceTo(this.warpStartPos) > 2.5;
         Vec3 vec = this.boardPositions.get(this.currentAnarchy);
         boolean flag2 = this.warpEta > 0L && l > this.warpEta + 1500L && vec != null && vec.distanceTo(arg2.position()) <= 14.0;
         if (!flag && !flag2) {
            long l2 = this.warpEta > 0L ? this.warpEta + 5000L : this.nif + 12000L;
            if (this.warpCancelled || l > l2) {
               if (this.warpAttempts < 2) {
                  this.sendWarpCommand(arg, arg2, l, "warp mine");
                  return;
               }

               if (this.allowHopping() && this.currentAnarchy >= 0) {
                  this.scheduler.block(this.currentAnarchy, l + 120000L);
               }

               this.note(
                  "Не получилось телепортироваться на шахту"
                     + (this.currentAnarchy > 0 ? " на " + this.currentAnarchy : ""),
                  Icons.ALERT
               );
               this.enterState(this.allowHopping() ? AutoMineState.DECIDE : AutoMineState.IDLE);
            }
         } else {
            this.warpArrivedAt = l;
            this.markAtMine(arg2);
            this.scheduler.warpTook(l - this.nif);
         }
      }
   }

   private void markAtMine(LocalPlayer arg) {
      this.atMine = true;
      this.minePlayer = arg;
   }

   private void startWaiting(Minecraft arg, MineTargetEntry arg2, long l) {
      this.waitTier = arg2 == null ? null : arg2.tier;
      this.boardSeconds = -1;
      this.parkedAtStairs = false;
      this.stairsRetryAt = 0L;
      this.stairsFailReason = null;
      this.note(
         "Жду "
            + (this.waitTier == null ? "шахту" : this.waitTier.title())
            + " на "
            + this.currentAnarchy
            + (arg2 == null ? "" : " (" + clock(arg2.refreshAt - l) + ")"),
         Icons.CLOCK
      );
      this.enterState(AutoMineState.WAIT);
      this.startBuyer(arg, l);
   }

   private void stateWait(Minecraft arg, LocalPlayer arg2, long l) {
      if (this.parkedAtStairs && (this.walker.parkLost() || this.walker.status() != WalkerStatus.WORKING)) {
         this.parkedAtStairs = false;
         this.walker.stop(arg);
         this.stairsFailed("не вижу дороги к ступенькам", l);
      }

      if (!this.parkedAtStairs && this.atMine && l >= this.stairsRetryAt) {
         this.walkToStairs(arg, arg2, l);
      }

      if (!this.parkedAtStairs && this.atMine) {
         this.guardArea(arg2);
      }

      boolean flag = this.parkedAtStairs || arg2.isPassenger();
      if (flag || this.tickCount % 20 != 0 || !this.maybeGoToBase(arg, arg2, l)) {
         if (this.tickCount % 5 == 0) {
            MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
            MineTargetEntry qqm2 = this.scheduler.entry(this.currentAnarchy);
            boolean flag2 = qqm2 != null && l > qqm2.refreshAt + 2500L;
            if (pzp2 != null && !(pzp2.pos().distanceTo(arg2.position()) > 36.0)) {
               boolean flag4 = this.boardSeconds >= 0 && pzp2.seconds() > this.boardSeconds + 20;
               if (!flag4 && !flag2) {
                  if (pzp2.tier() != null && (qqm2 == null || qqm2.tier == pzp2.tier())) {
                     this.recordBoard(this.currentAnarchy, pzp2, l, false);
                  }

                  this.boardSeconds = pzp2.seconds();
                  if (!flag) {
                     AutoMineDecision qqg2 = this.scheduler.decide(l, this.currentAnarchy, 0L, this.policy);
                     if (qqg2.kind() == MineTargetAction.GO
                        && qqg2.id() != this.currentAnarchy
                        && qqm2 != null
                        && qqg2.entry() != null
                        && qqg2.entry().tier.rank() > qqm2.tier.rank()) {
                        this.enterState(AutoMineState.DECIDE);
                     }
                  }
               } else {
                  MineTier qwj2 = this.waitTier != null ? this.waitTier : (qqm2 != null ? qqm2.tier : null);
                  if (flag4) {
                     this.recordBoard(this.currentAnarchy, pzp2, l, false);
                  }

                  this.mineTier = qwj2;
                  this.boardPositions.put(this.currentAnarchy, pzp2.pos());
                  this.beginSettle(flag4);
               }
            } else {
               Vec3 vec = this.boardPositions.get(this.currentAnarchy);
               boolean flag3 = flag || vec != null && vec.distanceTo(arg2.position()) <= 36.0;
               if (flag3 && flag2) {
                  this.mineTier = this.waitTier != null ? this.waitTier : qqm2.tier;
                  this.beginSettle(false);
               } else if (!flag3 && l - this.boardSeenAt > 6000L) {
                  this.atMine = false;
                  this.enterState(AutoMineState.DECIDE);
               }
            }
         }
      }
   }

   private void guardArea(LocalPlayer arg) {
      if (this.walker.status() != WalkerStatus.WORKING) {
         MineBounds pzc2 = this.mineBounds.get(this.currentAnarchy);
         this.walker.guard(pzc2 != null && pzc2.distanceTo(arg.position()) < 30.0 ? pzc2 : MineBounds.empty(arg.blockPosition()));
      }
   }

   private void walkToStairs(Minecraft arg, LocalPlayer arg2, long l) {
      if (arg2.onGround() || arg2.isPassenger()) {
         BlockPos pos = parseBlockPos("-61 69 35");
         if (pos == null) {
            this.stairsFailed("не понял координаты «-61 69 35»", l);
         } else {
            Vec3 vec = Vec3.atCenterOf(pos);
            Vec3 vec2 = this.boardPositions.get(this.currentAnarchy);
            if ((vec2 == null || !(vec2.distanceTo(vec) > 48.0)) && !(vec.distanceTo(arg2.position()) > 48.0)) {
               MineBounds pzc2 = this.resolveMineBounds(arg, vec2, pos);
               this.inventoryRunner.equip(arg, arg2);
               this.walker.park(pzc2, pos, true);
               this.parkedAtStairs = true;
               if (this.stairsFailReason == null) {
                  this.note("Иду к ступенькам " + pos.toShortString(), Icons.NAV);
               }
            } else {
               this.stairsFailed("ступеньки " + pos.toShortString() + " далеко", l);
            }
         }
      }
   }

   private void stairsFailed(String string, long l) {
      this.stairsRetryAt = l + 3000L;
      if (!string.equals(this.stairsFailReason)) {
         this.stairsFailReason = string;
         this.note("Не иду на ступеньки: " + string, Icons.ALERT);
      }
   }

   private MineBounds resolveMineBounds(Minecraft arg, Vec3 arg2, BlockPos arg3) {
      MineBounds pzc2 = this.mineBounds.get(this.currentAnarchy);
      if (pzc2 == null || arg2 != null && !(pzc2.distanceTo(arg2) <= 30.0)) {
         if (arg2 != null) {
            MineBounds pzc3 = MineBounds.detect(arg.level, arg2);
            if (pzc3 != null) {
               this.mineBounds.put(this.currentAnarchy, pzc3);
               return pzc3;
            }

            for (Entry entry : this.mineBounds.entrySet()) {
               Vec3 vec = this.boardPositions.get(entry.getKey());
               if ((Integer)entry.getKey() != this.currentAnarchy && vec != null && !(vec.distanceTo(arg2) > 3.0)) {
                  MineBounds pzc4 = (MineBounds)entry.getValue();
                  int i = (int)Math.round(arg2.x - vec.x);
                  int i2 = (int)Math.round(arg2.y - vec.y);
                  int i3 = (int)Math.round(arg2.z - vec.z);
                  return new MineBounds(pzc4.minX + i, pzc4.minY + i2, pzc4.minZ + i3, pzc4.maxX + i, pzc4.maxY + i2, pzc4.maxZ + i3, pzc4.ores);
               }
            }
         }

         return MineBounds.empty(arg3);
      } else {
         return pzc2;
      }
   }

   private static BlockPos parseBlockPos(String string) {
      String[] texts = string.trim().replace(',', ' ').split("\\s+");
      if (texts.length < 3) {
         return null;
      } else {
         try {
            return BlockPos.containing(Double.parseDouble(texts[0]), Double.parseDouble(texts[1]), Double.parseDouble(texts[2]));
         } catch (NumberFormatException numberFormatException) {
            return null;
         }
      }
   }

   private void stateSettle(Minecraft arg, LocalPlayer arg2, long l) {
      this.settleTicks++;
      if (this.atMine && this.walker.status() != WalkerStatus.WORKING) {
         this.guardArea(arg2);
      }

      if (this.settleTicks % 20 != 0 || arg2.isPassenger() || !this.maybeGoToBase(arg, arg2, l)) {
         if (this.settleTicks % 3 == 0) {
            Vec3 vec = this.boardPositions.get(this.currentAnarchy);
            MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
            if (pzp2 != null) {
               vec = pzp2.pos();
               if (!this.settled && this.boardSeconds >= 0 && pzp2.seconds() > this.boardSeconds + 20) {
                  this.settled = true;
                  this.settleStartTick = this.settleTicks;
                  this.recordBoard(this.currentAnarchy, pzp2, l, false);
               } else if (!this.settled && pzp2.seconds() >= 0) {
                  this.boardSeconds = this.boardSeconds < 0 ? pzp2.seconds() : Math.min(this.boardSeconds, pzp2.seconds());
               }
            }

            if (!this.settled && this.settleTicks > 200) {
               this.settled = true;
               this.settleStartTick = this.settleTicks;
            }

            if (this.settled && this.settleTicks - this.settleStartTick >= 12 && this.settleTicks % 6 == 0) {
               if (vec == null) {
                  vec = arg2.position();
               }

               MineBounds pzc2 = MineBounds.detect(arg.level, vec);
               MineBounds pzc3 = this.mineBounds.get(this.currentAnarchy);
               if (pzc3 != null && pzc3.distanceTo(vec) > 30.0) {
                  pzc3 = null;
               }

               if (pzc2 != null && (pzc3 == null || pzc2.volume() >= pzc3.volume() || !pzc3.covers(pzc2))) {
                  this.mineBounds.put(this.currentAnarchy, pzc2);
                  pzc3 = pzc2;
               }

               if (pzc3 == null || pzc2 == null && this.settleTicks - this.settleStartTick <= 60) {
                  if (this.settleTicks - this.settleStartTick > 80) {
                     this.note("Не нашёл границы шахты", Icons.ALERT);
                     this.scheduler.mined(this.currentAnarchy);
                     this.enterState(AutoMineState.DECIDE);
                  }
               } else {
                  this.startMining(arg, arg2, pzc3, l);
                  this.note(
                     "Копаю "
                        + (this.mineTier == null ? "шахту" : this.mineTier.title())
                        + (this.currentAnarchy > 0 ? " на " + this.currentAnarchy : ""),
                     Icons.PLAYER
                  );
               }
            }
         }
      }
   }

   private void beginSettle(boolean bl) {
      this.settleTicks = 0;
      this.settled = bl;
      this.settleStartTick = 0;
      this.enterState(AutoMineState.SETTLE);
   }

   private void startMining(Minecraft arg, LocalPlayer arg2, MineBounds arg3, long l) {
      this.mineStart = l;
      this.scheduler.mined(this.currentAnarchy);
      this.markChecked();
      this.inventoryRunner.equip(arg, arg2);
      this.inventoryRunner.unstow(arg2);
      this.walker.start(arg3);
      this.boardSeconds = -1;
      this.enterState(AutoMineState.MINE);
      this.startBuyer(arg, l);
   }

   private void stateMine(Minecraft arg, LocalPlayer arg2, long l) {
      Inventory playerInventory = arg2.getInventory();
      if (!this.checkPickaxe(arg, arg2, l)) {
         this.inventoryRunner.unstow(arg2);
         if (this.layoutPending && !this.inventoryRunner.busy()) {
            this.layoutPending = false;
            this.inventoryLaidOut = this.inventoryRunner.laidOut();
            this.note(
               this.inventoryLaidOut
                  ? "Инвентарь разложен"
                  : "Раскладка не удалась, повторю позже",
               this.inventoryLaidOut ? Icons.CHECK : Icons.ALERT
            );
         }

         if (this.tickCount % 20 == 0) {
            if (this.maybeGoToBase(arg, arg2, l)) {
               return;
            }

            MineBoardInfo pzp2 = MineBoardReader.read(arg, 72.0);
            if (pzp2 != null) {
               if (this.boardSeconds >= 0 && pzp2.seconds() > this.boardSeconds + 20) {
                  MineTargetEntry qqm3 = this.scheduler.entry(this.currentAnarchy);
                  this.mineTier = qqm3 != null ? qqm3.tier : this.mineTier;
                  this.recordBoard(this.currentAnarchy, pzp2, l, false);
                  this.boardSeconds = pzp2.seconds();
                  this.walker.stop(arg);
                  this.beginSettle(true);
                  return;
               }

               if (this.currentAnarchy >= 0) {
                  this.recordBoard(this.currentAnarchy, pzp2, l, false);
                  this.scheduler.mined(this.currentAnarchy);
               }

               this.boardSeconds = pzp2.seconds();
            }

            if (!InventoryJobRunner.holdsPickaxe(arg2) && !this.inventoryRunner.busy() && !this.inventoryRunner.equip(arg, arg2)) {
               this.note("Нет кирки", Icons.ALERT);
               this.disableModule();
               return;
            }

            if (this.inventoryLaidOut && this.tickCount % 400 == 0 && InventoryLayoutPlanner.misplaced(playerInventory, InventoryLayoutPlanner.targets(playerInventory, arg2.getOffhandItem())) > 3) {
               this.inventoryLaidOut = false;
            }
         }

         if (!this.inventoryLaidOut && !this.layoutPending && this.tickCount % 20 == 10 && !this.inventoryRunner.busy() && !this.walker.breaking() && InventoryLayoutPlanner.ready(playerInventory)) {
            this.note("Нужное набрано, раскладываю инвентарь", Icons.INFO);
            this.inventoryRunner.layout();
            this.layoutPending = true;
         } else {
            if (this.inventoryLaidOut && this.tickCount % 10 == 5 && l - this.lastThrowTime > 3000L && !this.inventoryRunner.busy()) {
               this.freeSlotForDebris(arg, arg2, l);
            }

            boolean flag3 = arg.gameMode != null && arg.gameMode.isDestroying();
            if (!this.inventoryRunner.busy() && !flag3 && this.tickCount % 5 == 0 && l - this.lastJunkDropTime > 5000L) {
               int i = InventoryJobRunner.empty(playerInventory);
               if (i <= 2) {
                  if (InventoryJobRunner.hasJunk(playerInventory, JUNK_BLOCKS)) {
                     this.startJunkThrow(arg2);
                     this.walker.avoid(arg2.position(), 1200);
                     this.lastJunkDropTime = l;
                     this.inventoryFullNotified = false;
                  } else if (!this.inventoryFullNotified && i == 0 && !this.inventoryLaidOut) {
                     this.inventoryFullNotified = true;
                     this.note("Инвентарь полон", Icons.ALERT);
                  }
               }
            }

            long l2 = this.allowHopping() ? this.scheduler.leaveAt(l, this.currentAnarchy, this.mineTier, l - this.mineStart, this.policy) : Long.MAX_VALUE;
            boolean flag = l - this.mineStart > maxMineMs();
            MineTargetEntry qqm2 = this.currentAnarchy >= 0 ? this.scheduler.entry(this.currentAnarchy) : null;
            boolean flag2 = qqm2 != null && qqm2.refreshAt > this.mineStart + 20000L && qqm2.refreshAt - l < 20000L;
            WalkerStatus qdw2 = this.walker.status();
            if (l >= l2 || flag || flag2 || qdw2 == WalkerStatus.DONE || qdw2 == WalkerStatus.FAR) {
               if (this.inventoryRunner.busy()) {
                  return;
               }

               int i2 = this.walker.diamondsLeft();
               this.note(
                  "Накопал "
                     + this.walker.mined()
                     + " алмазов"
                     + (
                        flag2
                           ? " — шахта сейчас обновится, жду её"
                           : (
                              qdw2 != WalkerStatus.DONE
                                 ? ""
                                 : (
                                    i2 > 0
                                       ? ", осталось " + i2 + " — дальше не копаю"
                                       : ", шахта пуста"
                                 )
                           )
                     ),
                  Icons.CHECK
               );
               this.walker.stop(arg);
               this.markChecked();
               this.targetAnarchy = -1;
               if (qdw2 == WalkerStatus.FAR) {
                  this.atMine = false;
               } else if (InventoryJobRunner.hasJunk(playerInventory, JUNK_BLOCKS)) {
                  this.startJunkThrow(arg2);
                  this.lastJunkDropTime = l;
                  this.inventoryFullNotified = false;
               }

               this.enterState(AutoMineState.DECIDE);
            }
         }
      }
   }

   private void startJunkThrow(LocalPlayer arg) {
      this.inventoryRunner.dropJunk(64);
      this.junkAimToken = new Object();
      Vec3 vec = arg.getEyePosition();
      Vec3 vec2 = null;
      MineBounds pzc2 = this.currentAnarchy >= 0 ? this.mineBounds.get(this.currentAnarchy) : null;
      if (pzc2 == null) {
         pzc2 = this.walker.area();
      }

      if (pzc2 != null && pzc2.maxX >= pzc2.minX) {
         Vec3 vec3 = pzc2.center();
         double d = vec.x - vec3.x;
         double d2 = vec.z - vec3.z;
         double d3 = Math.sqrt(d * d + d2 * d2);
         if (d3 > 1.5) {
            vec2 = new Vec3(d / d3, 0.0, d2 / d3);
         }
      }

      if (vec2 == null) {
         Vec3 vec4 = arg.getViewVector(1.0F);
         double d4 = Math.sqrt(vec4.x * vec4.x + vec4.z * vec4.z);
         vec2 = d4 < 0.1 ? new Vec3(0.0, 0.0, 1.0) : new Vec3(vec4.x / d4, 0.0, vec4.z / d4);
      }

      this.junkThrowPos = vec.add(vec2.x * 4.0, 2.2, vec2.z * 4.0);
   }

   private void updateOreRenderer(Minecraft arg, LocalPlayer arg2) {
      MineBounds pzc2 = this.currentAnarchy >= 0 ? this.mineBounds.get(this.currentAnarchy) : null;
      if (pzc2 == null && this.walkerActive()) {
         pzc2 = this.walker.area();
      }

      if (pzc2 != null && pzc2.maxX >= pzc2.minX && !(pzc2.distanceTo(arg2.position()) > 64.0)) {
         if (this.tickCount % 10 == 0) {
            DiamondOreRenderer.scan(arg.level, pzc2, arg2.getEyePosition());
         }

         DiamondOreRenderer.focus(this.walker.focus());
      } else {
         DiamondOreRenderer.clear();
      }
   }

   private void freeSlotForDebris(Minecraft arg, LocalPlayer arg2, long l) {
      Inventory playerInventory = arg2.getInventory();
      if (InventoryLayoutPlanner.count(playerInventory, Items.ANCIENT_DEBRIS) <= 0 && InventoryJobRunner.empty(playerInventory) <= 0) {
         boolean flag = !arg.level
            .getEntitiesOfClass(ItemEntity.class, arg2.getBoundingBox().inflate(6.0, 3.0, 6.0), argx -> argx.getItem().is(Items.ANCIENT_DEBRIS))
            .isEmpty();
         if (flag) {
            int i = -1;
            if (playerInventory.getItem(32).is(Items.GOLD_INGOT) && playerInventory.getItem(32).getCount() == 1) {
               i = 32;
            } else {
               for (int i2 = 9; i2 < 36 && i < 0; i2++) {
                  if (playerInventory.getItem(i2).is(Items.GOLD_INGOT) && playerInventory.getItem(i2).getCount() == 1) {
                     i = i2;
                  }
               }
            }

            if (i >= 0) {
               this.lastThrowTime = l;
               this.inventoryRunner.throwOne(i);
               this.note("Древний обломок на земле — освобождаю под него слот", Icons.INFO);
            }
         }
      }
   }

   private void startBuyer(Minecraft arg, long l) {
      int i = this.allowHopping() ? this.currentAnarchy : 0;
      if (!this.buyerAutomation.active() && i >= 0 && i != this.storageAnarchyNumber() && !this.buyerVisited.contains(i)) {
         this.buyerAnarchy = i;
         this.buyerAutomation.begin(arg, "buyer", l);
      }
   }

   private int storageAnarchyNumber() {
      Matcher matcher2 = NUMBER_PATTERN.matcher(this.storageAnarchySetting.get());
      if (!matcher2.find()) {
         return -1;
      } else {
         try {
            return Integer.parseInt(matcher2.group(1));
         } catch (NumberFormatException numberFormatException) {
            return -1;
         }
      }
   }

   private String findSupplyReason(LocalPlayer arg, long l) {
      if (this.storageAnarchyNumber() > 0 && l >= this.supplyRetryAt) {
         if (MinerWalker.trapped(arg.level(), arg) != null) {
            return null;
         } else if (arg.getHealth() < 3.0F && this.reasonCooldownPassed("hp", l)) {
            return "hp";
         } else {
            int i = InventoryLayoutPlanner.pickaxeDurability(arg);
            if (i >= 0 && i < 190 && !this.supplyRoutine.repairFailed() && this.reasonCooldownPassed("pick", l)) {
               return "pick";
            } else if (InventoryLayoutPlanner.count(arg.getInventory(), Items.DIAMOND) > 576 && this.reasonCooldownPassed("diamonds", l)) {
               return "diamonds";
            } else {
               return InventoryLayoutPlanner.food(arg) < 3 && this.reasonCooldownPassed("food", l) ? "food" : null;
            }
         }
      } else {
         return null;
      }
   }

   private boolean checkPickaxe(Minecraft arg, LocalPlayer arg2, long l) {
      int i = InventoryLayoutPlanner.pickaxeDurability(arg2);
      if (i < 0 || i >= 190) {
         this.pickaxeLowNotified = false;
         return false;
      } else if (this.maybeGoToBase(arg, arg2, l)) {
         return true;
      } else if (MinerWalker.trapped(arg2.level(), arg2) != null) {
         return false;
      } else {
         this.walker.stop(arg);
         if (!this.pickaxeLowNotified) {
            this.pickaxeLowNotified = true;
            this.note(
               "Кирка: "
                  + i
                  + " прочности — не копаю, чтобы не сломать ("
                  + (this.storageAnarchyNumber() <= 0 ? "склад не задан" : "склад позже")
                  + ")",
               Icons.ALERT
            );
         }

         this.enterState(AutoMineState.IDLE);
         return true;
      }
   }

   private boolean reasonCooldownPassed(String string, long l) {
      Long num = this.supplyCooldowns.get(string);
      return num == null || num <= l;
   }

   private static String reasonLabel(String string) {
      return switch (string) {
         case "hp" -> "мало HP";
         case "pick" -> "кирка ломается";
         case "diamonds" -> "много алмазов";
         default -> "кончается еда";
      };
   }

   private boolean maybeGoToBase(Minecraft arg, LocalPlayer arg2, long l) {
      String text = this.findSupplyReason(arg2, l);
      if (text != null && !this.inventoryRunner.busy()) {
         if (this.allowHopping() && this.currentAnarchy != this.storageAnarchyNumber() && InventoryJobRunner.hasJunk(arg2.getInventory(), JUNK_BLOCKS) && l - this.lastPreSupplyJunkDrop > 15000L) {
            this.lastPreSupplyJunkDrop = l;
            this.walker.stop(arg);
            this.startJunkThrow(arg2);
            this.lastJunkDropTime = l;
            return true;
         } else {
            this.walker.stop(arg);
            this.parkedAtStairs = false;
            this.supplyReasonText = reasonLabel(text);
            this.note("На склад: " + this.supplyReasonText, Icons.NAV);
            this.atMine = false;
            this.targetAnarchy = -1;
            int i = this.storageAnarchyNumber();
            if (this.supplyRoutine.atHome(arg.level, arg2, 6.0)) {
               if (this.allowHopping()) {
                  this.currentAnarchy = i;
               }

               this.basePhase = 2;
               this.supplyRoutine.begin(l);
               this.note("Уже у склада — без /home", Icons.CHECK);
            } else if (this.allowHopping() && this.currentAnarchy != i) {
               this.hopAnarchy = i;
               this.hopStart = l;
               this.hopAttempts = 0;
               this.hopRetryAt = 0L;
               if (AnarchySlotRegistry.enter(this.slotRegistryKey(), String.valueOf(i))) {
                  this.sendHopCommand(arg, arg2);
                  this.basePhase = 0;
               } else {
                  this.basePhase = -1;
                  this.note("На складе уже 3 наших — жду очереди", Icons.INFO);
               }
            } else {
               this.basePhase = 1;
               this.homeSent = false;
            }

            this.nio = l;
            this.enterState(AutoMineState.BASE);
            return true;
         }
      } else {
         return false;
      }
   }

   private void stateBase(Minecraft arg, LocalPlayer arg2, long l) {
      switch (this.basePhase) {
         case -1:
            if (this.tickCount % 20 == 0 && AnarchySlotRegistry.enter(this.slotRegistryKey(), String.valueOf(this.hopAnarchy))) {
               this.hopStart = l;
               this.hopAttempts = 0;
               this.hopRetryAt = 0L;
               this.sendHopCommand(arg, arg2);
               this.basePhase = 0;
               this.nio = l;
               this.stateSince = l;
            }
            break;
         case 0:
            if (this.hopCompleted(arg, arg2) || this.alreadyConnected) {
               this.currentAnarchy = this.hopAnarchy;
               this.basePhase = 1;
               this.nio = l;
               this.homeSent = false;
               return;
            }

            if (this.hopFailed) {
               if (this.hopAttempts >= 3) {
                  this.finishBaseVisit(
                     arg,
                     arg2,
                     false,
                     "склад " + this.hopAnarchy + " недоступен",
                     l
                  );
               } else if (this.hopRetryAt == 0L) {
                  this.hopRetryAt = l + 2500L;
               } else if (l >= this.hopRetryAt) {
                  this.hopAttempts++;
                  this.hopRetryAt = 0L;
                  this.sendHopCommand(arg, arg2);
               }

               return;
            }

            if (l - this.stateSince > 20000L) {
               this.finishBaseVisit(arg, arg2, false, "не пустило на склад " + this.hopAnarchy, l);
            }
            break;
         case 1:
            if (!this.homeSent) {
               if (l - this.nio >= 1500L && (arg.screen == null || arg.screen instanceof DeathScreen)) {
                  if (this.supplyRoutine.atHome(arg.level, arg2, 6.0)) {
                     this.basePhase = 2;
                     this.supplyRoutine.begin(l);
                     this.note("Уже у склада — без /home", Icons.CHECK);
                     return;
                  }

                  this.homeSent = true;
                  this.warpAttempts = 0;
                  this.sendWarpCommand(arg, arg2, l, "home");
                  return;
               }

               return;
            }

            boolean flag = arg.level != this.warpLevel || arg2 != this.warpPlayer || arg2.position().distanceTo(this.warpStartPos) > 2.5;
            long l2 = this.warpEta > 0L ? this.warpEta + 5000L : this.nif + 12000L;
            if (flag || this.warpAttempts >= 2 && (this.warpCancelled || l > l2)) {
               this.basePhase = 2;
               this.supplyRoutine.begin(l);
               return;
            }

            if (this.warpCancelled || l > l2) {
               this.sendWarpCommand(arg, arg2, l, "home");
            }
            break;
         default:
            this.supplyRoutine.repairTo = repairTargetDurability(arg2);
            this.supplyRoutine.xpStock = 576;
            this.supplyRoutine.junk = JUNK_BLOCKS;
            RoutineStatus qsq2 = this.supplyRoutine.tick(arg, arg2, this.inventoryRunner, this.aimEngine, this::aimAt, l);
            if (qsq2 != RoutineStatus.RUNNING) {
               this.finishBaseVisit(arg, arg2, qsq2 == RoutineStatus.DONE, null, l);
            }
      }
   }

   private static int repairTargetDurability(LocalPlayer arg) {
      ItemStack stack = arg.getMainHandItem();
      if (!stack.is(ItemTags.PICKAXES)) {
         int i = InventoryJobRunner.bestPickaxe(arg.getInventory());
         stack = i >= 0 ? arg.getInventory().getItem(i) : arg.getOffhandItem();
      }

      return stack.is(ItemTags.PICKAXES) && stack.getMaxDamage() > 0 ? Math.max(200, stack.getMaxDamage() - 2) : 1500;
   }

   private void finishBaseVisit(Minecraft arg, LocalPlayer arg2, boolean bl, String string, long l) {
      this.supplyRoutine.stop(arg);
      if (string != null) {
         this.note(string, Icons.ALERT);
      }

      if (bl) {
         this.inventoryLaidOut = this.inventoryRunner.laidOut();
         this.note("Склад готов, возвращаюсь копать", Icons.CHECK);
      } else {
         this.supplyRetryAt = l + 120000L;
      }

      for (String text = this.findSupplyReason(arg2, l); text != null; text = this.findSupplyReason(arg2, l)) {
         this.supplyCooldowns.put(text, l + 600000L);
         this.note("Склад не помог: " + reasonLabel(text) + " — подожду 10 мин", Icons.ALERT);
      }

      this.atMine = false;
      this.targetAnarchy = -1;
      this.enterState(AutoMineState.DECIDE);
   }

   private void recordBoard(int i, MineBoardInfo arg, long l, boolean bl) {
      if (i >= 0 && arg != null) {
         MineTier qwj2 = arg.tier();
         if (qwj2 == null) {
            qwj2 = MineTier.COMMON;
            if (!arg.tierWord().isEmpty() && !this.lastNoteText.contains(arg.tierWord())) {
               this.note("Неизвестный уровень: " + arg.tierWord(), Icons.INFO);
            }
         }

         MineTargetEntry qqm2 = this.scheduler.entry(i);
         boolean flag = qqm2 == null || qqm2.tier != qwj2 || qqm2.refreshAt < l;
         this.scheduler.seen(i, qwj2, arg.seconds(), l);
         this.boardSeenAt = l;
         if (bl) {
            this.scheduler.hopTook(l - this.hopStart);
         }

         if (flag && this.state != AutoMineState.MINE && this.state != AutoMineState.SETTLE) {
            this.note(
               (i > 0 ? i + ": " : "") + qwj2.title() + " через " + clock(arg.seconds() * 1000L), Icons.INFO
            );
         }
      }
   }

   private void applyPolicy() {
      this.policy.tiers = this.enabledTiers();
      this.policy.waitMs = 30000L;
      this.policy.leadMs = 7000L;
      this.policy.minMineMs = minMineMs();
   }

   private void enterState(AutoMineState arg) {
      if (this.parkedAtStairs && arg != AutoMineState.WAIT) {
         this.parkedAtStairs = false;
         if (arg != AutoMineState.SETTLE) {
            this.walker.stop(this.mc);
         }
      }

      if ((this.state == AutoMineState.WAIT || this.state == AutoMineState.SETTLE) && arg != AutoMineState.WAIT && arg != AutoMineState.SETTLE && arg != AutoMineState.MINE && this.walker.guarding()) {
         this.walker.stop(this.mc);
      }

      this.state = arg;
      this.stateSince = System.currentTimeMillis();
   }

   private void disableModule() {
      if (this.botDriver != null) {
         this.setEnabledSilently(false);
      } else {
         this.setEnabled(false);
      }
   }

   private void note(String string, Icons arg) {
      this.lastNoteText = string;
      if (this.botDriver != null) {
         this.botDriver.report("AutoMine: " + string, true);
      } else {
         JLog.out.println("AutoMine: " + string);
         HudManager.alert(this.getName(), string, arg, true);
      }
   }

   private Object slotRegistryKey() {
      return this.botDriver != null ? this.botDriver : AnarchySlotRegistry.MAIN;
   }

   public static String clock(long l) {
      long l2 = Math.max(0L, (l + 999L) / 1000L);
      return String.format(Locale.ROOT, "%d:%02d", l2 / 60L, l2 % 60L);
   }
}
