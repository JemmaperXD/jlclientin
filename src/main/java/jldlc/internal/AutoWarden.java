package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.SetSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.StringSetting;
import jldlc.modules.Category;
import jldlc.modules.combat.NeuroRotation;
import jldlc.modules.player.BotModule;
import jldlc.modules.player.ChestLooter;
import jldlc.modules.render.WardenHelper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class AutoWarden extends BotModule {
   private static final String DEFAULT_SAVE_ANARCHY = "an238";
   private static final String DEFAULT_LOOT_ANARCHY = "an239";
   private static final String TELEPORT_HOME = "Home";
   private static final String TELEPORT_WARP = "Warp";
   private static final String DEFAULT_HOME_NAME = "warden";
   private static final String KEYWORD_RESET = "сброс";
   private static final String KEYWORD_FOOD = "еда";
   private static final String KEYWORD_INVIS = "инвиз";
   private static final String KEYWORD_INVISIBLE = "невидим";
   private static final String KEYWORD_SPEED = "скорост";
   private static final String BAR_PVP_ACTIVE = "PvP-режим активен";
   private static final String BAR_TELEPORT_COUNTDOWN = "Телепортация через:";
   private static final String MSG_INVENTORY_FULL = "Инвентарь полон - на сейв";
   private static final String MSG_CHESTS_DONE = "Сундуки собраны - на сейв";
   private static final String MSG_NO_INVIS = "Нет невидимости - на сейв";
   private static final String MSG_NO_INVIS_AT_BASE = "Нет невидимости на базе - ждём";
   private static final String MSG_NO_FOOD = "Нет еды - на сейв";
   private static final String MSG_DEATH = "Смерть - на сейв";
   private static final String MSG_WARDEN_NEAR = "Варден рядом - уходим";
   private static final String MSG_SAVE_QUEUE = "На сейве уже 3 наших - ждём очереди";
   private static final String MSG_LOOT_QUEUE = "Все анки лута заняты - ждём очереди";
   private static final String MSG_TELEPORT_FAILED = "Не телепортировало в город - пробуем другую анку";
   private static final double nxx = 120.0;
   private static final double nxy = 100.0;
   private static final int nxz = 200;
   private static final double WARDEN_DANGER_RADIUS = 7.0;
   private static final int nyb = 2400;
   private static final long LOBBY_WINDOW_MS = 6000L;
   private static final long BAR_ZERO_GRACE_MS = 10000L;
   private static final double nye = 14.0;
   private static final long CLOSE_SETTLE_MS = 240L;
   private static final int nyg = 3;
   private static final int[] escapeAngles = new int[]{0, 45, -45, 90, -90, 135, -135, 180};
   private static final float EAT_PITCH = -55.0F;
   private static final float DRINK_PITCH = 86.0F;
   private static final int nyk = 3;
   private static final int nyl = 3;
   private static final int nym = 100;
   private static AutoWarden mainInstance;
   private static boolean packetHookRegistered;
   private final LobbyDetector lobbyDetector = new LobbyDetector();
   private final NumberSetting maxChestsSetting = this.add(new NumberSetting("Max chests", 5.0, 1.0, 30.0, 1.0));
   private final SetSetting lootListSetting = this.add(new SetSetting("Loot list", ItemListKind.LOOT, LootItemCatalog.WARDEN_DEFAULTS));
   private final NumberSetting lootDelaySetting = this.add(
      new NumberSetting("Loot delay", 60.0, 35.0, 200.0, 5.0).suffix("ms")
   );
   private final BoolSetting takeSpeedSetting = this.add(new BoolSetting("Take speed", false));
   private final StringSetting saveAnarchySetting = this.add(new StringSetting("Save anarchy", "an238", 32));
   private final StringSetting lootAnarchySetting = this.add(new StringSetting("Loot anarchy", "an239", 120));
   private final EnumSetting teleportModeSetting = this.add(
      new EnumSetting(
         "Teleport by", "Home", "Home", "Warp"
      )
   );
   private final StringSetting homeNameSetting = this.add(
      new StringSetting("Home name", "warden", 32)
   );
   private final StringSetting warpNameSetting = this.add(new StringSetting("Warp name", "warden", 32));
   private final BoolSetting showRouteSetting = this.add(new BoolSetting("Show route", false));
   private final ActionButtonsSetting neuroWalkingSetting = this.add(
      new ActionButtonsSetting(
         "Neuro walking",
         new ActionButton("Record and train", Icons.LAYERS, () -> NeuroStudioOverlay.openWalk("AutoWarden"))
      )
   );
   private WardenPhase state = WardenPhase.BOOT;
   private int bootDelayTicks = 0;
   private int tickCount = 0;
   private int anarchyIndex = 0;
   private final Random random = new Random();
   private int tripChests = 0;
   private BlockPos townAnchorPos = null;
   private final Map<BlockPos, Long> lootedChests = new HashMap<>();
   private final Map<BlockPos, Long> deferredChests = new HashMap<>();
   private final Set<BlockPos> skippedChests = new HashSet<>();
   private final Map<BlockPos, Long> chestBlacklist = new HashMap<>();
   private final Map<BlockPos, Long> untimedFirstSeen = new HashMap<>();
   private long worldEnteredAt = 0L;
   private int chestSyncCooldown = 0;
   private final Map<BlockPos, Integer> wardenSpots = new HashMap<>();
   private List<BlockPos> wardenSpotList = List.of();
   private volatile long lastWardenSoundMillis = 0L;
   private final ConcurrentLinkedQueue<String> chatQueue = new ConcurrentLinkedQueue<>();
   private WardenTimerMark waitTimer = null;
   private BlockPos waitChestPos = null;
   private int waitChestTier = 99;
   private BlockPos waitStandPos = null;
   private int waitTicks = 0;
   private int openAttempts = 0;
   private long useRepeatDelay = 700L;
   private int chestScanCooldown = 0;
   private BlockPos targetChestPos = null;
   private int targetScanDelay = 0;
   private int glanceTicks = 0;
   private int watchTicks = 0;
   private Vec3 glanceTarget = null;
   private boolean dumped = false;
   private boolean fed = false;
   private boolean invisDone = false;
   private boolean speedDone = false;
   private final List<ContainerTask> restockOrder = new ArrayList<>(List.of(ContainerTask.FOOD, ContainerTask.INVIS, ContainerTask.SPEED));
   private int targetFoodStacks = 3;
   private BlockPos restockPos = null;
   private ContainerTask restockKind = ContainerTask.NONE;
   private int restockCooldown = 0;
   private int restockRetries = 0;
   private int useMissCount = 0;
   private long lastUseMillis = 0L;
   private int warpTicks = 0;
   private int warpExtraDelay = 0;
   private boolean commandSent = false;
   private boolean oav = false;
   private BlockPos commandSentPos = null;
   private int commandSentTicks = 0;
   private int arrivalWaitTicks = 0;
   private ContainerTask containerTask = ContainerTask.NONE;
   private int containerId = -1;
   private BlockPos containerPos = null;
   private long nextClickMillis = 0L;
   private long openedMillis = 0L;
   private volatile int lastSyncedContainerId = -1;
   private boolean closingContainer = false;
   private boolean containerFinished = false;
   private long lastClickMillis = 0L;
   private int nextSlot = -1;
   private double cursorX = 88.0;
   private double cursorY = 84.0;
   private int takenStacks = 0;
   private int foodMoves = 0;
   private boolean chestEmpty = false;
   private final Map<Integer, Integer> slotClickCounts = new HashMap<>();
   private final Set<Integer> skippedSlots = new HashSet<>();
   private ContainerLootTask movePlan = null;
   private int carriedRetries = 0;
   private BlockPos pendingContainerPos = null;
   private long pendingContainerMillis = 0L;
   private ContainerTask pendingContainerKind = ContainerTask.NONE;
   private long lastBotFrameMillis = 0L;
   private boolean inventoryJobActive = false;
   private boolean inventoryFinishing = false;
   private long nextInvClickMillis = 0L;
   private long invJobStartMillis = 0L;
   private int invJobStartTick = 0;
   private int invClickCount = 0;
   private int lastInvClickSlot = -1;
   private int invCooldown = 0;
   private boolean sortPending = false;
   private boolean inventoryScreenOpen = false;
   private int dropSlot = -1;
   private int dropPauseTicks = 0;
   private int dropCooldown = 0;
   private boolean dropPending = false;
   private int dropConfirmTicks = 0;
   private int dropResult = 0;
   private int dropAttempt = 0;
   private float junkDropHeat = 0.0F;
   private int junkCooldown = 0;
   private int lastJunkCount = 0;
   private int lastDropTick = -100000;
   private final Map<ItemStack, Boolean> lootCache = new IdentityHashMap<>();
   private int cacheTick = -1;
   private int cacheVersion = -1;
   private int climbTicks = 0;
   private float idlePitch = 10.0F;
   private int restockStartTick = 0;
   private int warpRetries = 0;
   private Level commandWorld = null;
   private Level preTeleportWorld = null;
   private Player preTeleportPlayer = null;
   private Vec3 preTeleportPos = null;
   private int teleportTick = -1;
   private boolean alreadyConnected = false;
   private int lastNoteTick = -100000;
   private String queueNote = "";
   private int eatPhase = 0;
   private float savedPitch = 0.0F;
   private int eatTicks = 0;
   private boolean drinking = false;
   private int drinkTicks = 0;
   private int drinkCooldown = 0;
   private int potionIndex = -1;
   private int potionUseTick = -100000;
   private final int[] potionStockCounts = new int[]{-1, -1};
   private final int[] potionWaitTicks = new int[2];
   private final int[] durationAtUse = new int[2];
   private final int[] achievedDuration = new int[2];
   private final int[] potionFailCount = new int[2];
   private final boolean[] potionDisabled = new boolean[2];
   private String saveReason = null;
   private int emptyTrips = 0;
   private String lastFailReason = "";
   private boolean halted = false;
   private boolean waitingForInvis = false;
   private final Map<String, BlockPos> townChests = new HashMap<>();
   private final Map<String, String> townDimensions = new HashMap<>();
   private boolean teleportDetected = false;
   private BlockPos firstCommandPos = null;
   private Level firstCommandWorld = null;
   private int deathTick = -100000;
   private Player lastPlayer = null;
   private int playerChangeTick = -100000;
   private float lastHealth = 0.0F;
   private boolean falling = false;
   private int fallGraceTicks = 0;
   private int lastPvpTick = -100000;
   private boolean diedWaiting = false;
   private int deathWaitTicks = 0;
   private int deathScreenTicks = 0;
   private int respawnAtTicks = 40;
   private boolean respawned = false;
   private Vec3 lastMovePos = null;
   private int stillTicks = 0;
   private int stuckCooldown = 0;
   private int repathCount = 0;
   private BlockPos pvpWanderPos = null;
   private int escapeTicks = 0;
   private int escapeDirIndex = 0;
   private boolean escapeFromWarden = false;
   private int blockedTicks = 0;
   private int strafeSign = 1;
   private boolean botSteering = false;
   private List<BlockPos> botPath = null;
   private int botPathIndex = 0;
   private int repathCooldown = 0;
   private final RouteWalker neuroWalk = new RouteWalker();
   private WalkTrackBuilder walkPlan = null;
   private ValueNoise2D pathProfile = null;
   private BlockPos pathProfileKey = null;
   private boolean humanSprint = false;
   private boolean humanSneak = false;
   private boolean aiming = false;
   private final double[] turnDelta = new double[2];
   private double wanderAngle = Double.NaN;
   private int wanderFails = 0;
   private int wanderOffsetIndex = 0;
   private final Set<Long> visitedChunks = new HashSet<>();
   private BlockPos pathTarget = null;
   private BlockPos pathStart = null;
   private final Map<BlockPos, Long> chestCooldowns = new HashMap<>();
   private BlockPos lastNode = null;
   private Vec3 lastStuckCheckPos = null;
   private int stuckCheckTicks = 0;
   private int bestNodeIndex = 0;
   private int noProgressTicks = 0;
   private int walkedNodes = 0;
   private boolean wasMoving = false;
   private int detourTicks = 0;
   private float detourYaw = 0.0F;
   private int hopCount = 0;
   private Vec3 jumpStartPos = null;
   private boolean wasOnGround = true;
   private double lastGroundY = Double.NaN;
   private WardenHelper wardenHelper;
   private int totalChests = 0;
   private int totalTrips = 0;
   private long farmMillis = 0L;
   private long lastFrameMillis = 0L;
   private final HumanAimController rotation = new HumanAimController().neuro(BotScenario.WARDEN);
   private final SilentView camera = SilentView.INSTANCE;
   private boolean cameraOwned = false;
   private boolean aimActive = false;
   private boolean holdAim = false;
   private boolean aimTight = false;
   private boolean tightDone = false;
   private float aimYaw = 0.0F;
   private float aimPitch = 0.0F;
   private double aimJitter = 0.0;
   private float currentYaw = 0.0F;
   private float currentPitch = 0.0F;
   private Player trackedPlayer = null;
   private Vec3 trackedPos = null;
   private BlockPos aimBlockPos = null;
   private Vec3 lookTarget = null;
   private boolean chestVisible = false;
   private boolean aimFallback = false;
   private int aimMissCount = 0;
   private int useGraceCount = 0;
   private double clickOffsetX = 0.0;
   private double clickOffsetY = 0.0;
   private double clickOffsetZ = 0.0;
   private int idleWalkTicks = 0;
   private int idlePauseTicks = 0;
   private boolean usingKey = false;
   private int lastUseTick = -1000;
   private float lastPlayerYaw = 0.0F;
   private boolean worldTicked = false;
   private boolean attackKeyDown = false;
   private boolean useKeyDown = false;
   private boolean movedKeys = false;

   public AutoWarden() {
      super(
         "AutoWarden",
         "Loots the Warden town chests by timers",
         Category.PLAYER
      );
      this.warpNameSetting.visibleWhen(() -> "Warp".equals(this.teleportModeSetting.get()));
   }

   @Override
   public boolean isMaintenance() {
      return false;
   }

   public static AutoWarden mainInstance() {
      return mainInstance;
   }

   public void registerAsMain() {
      mainInstance = this;
      if (!packetHookRegistered) {
         packetHookRegistered = true;
         PacketChannelHook.listen(arg -> {
            AutoWarden nxa2 = mainInstance;
            if (nxa2 != null && nxa2.isEnabled() && !nxa2.isBotInstance()) {
               nxa2.onPacket(arg);
            }
         });
      }
   }

   @Override
   public void attachBot(BotDriver arg) {
      super.attachBot(arg);
      this.wardenHelper = new WardenHelper(false);
   }

   public boolean ownsContainer() {
      return this.containerTask != ContainerTask.NONE;
   }

   public void copySettingsFrom(AutoWarden arg) {
      if (arg != null && arg != this) {
         this.maxChestsSetting.set(arg.maxChestsSetting.get());
         this.lootListSetting.set(arg.lootListSetting.ids());
         this.lootDelaySetting.set(arg.lootDelaySetting.get());
         this.takeSpeedSetting.set(arg.takeSpeedSetting.get());
         this.saveAnarchySetting.set(arg.saveAnarchySetting.get());
         this.lootAnarchySetting.set(arg.lootAnarchySetting.get());
         this.teleportModeSetting.set(arg.teleportModeSetting.get());
         this.homeNameSetting.set(arg.homeNameSetting.get());
         this.warpNameSetting.set(arg.warpNameSetting.get());
      }
   }

   public Setting[] botSettings() {
      return new Setting[]{this.saveAnarchySetting, this.lootAnarchySetting, this.teleportModeSetting, this.homeNameSetting, this.warpNameSetting, this.maxChestsSetting, this.lootDelaySetting, this.takeSpeedSetting};
   }

   public SetSetting lootList() {
      AutoWarden nxa2 = mainInstance;
      return this.driver != null && nxa2 != null && nxa2 != this ? nxa2.lootListSetting : this.lootListSetting;
   }

   private boolean isLootable(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else {
         SetSetting setSetting = this.lootList();
         if (this.cacheTick != this.tickCount || this.cacheVersion != setSetting.version() || this.lootCache.size() > 256) {
            this.lootCache.clear();
            this.cacheTick = this.tickCount;
            this.cacheVersion = setSetting.version();
         }

         Boolean bool = this.lootCache.get(arg);
         if (bool == null) {
            bool = LootItemCatalog.picked(arg, setSetting.ids());
            this.lootCache.put(arg, bool);
         }

         return bool;
      }
   }

   public String queueNote() {
      return this.queueNote;
   }

   private Object botOwner() {
      return this.driver != null ? this.driver : AnarchySlotRegistry.MAIN;
   }

   public void onBotSettingChanged() {
   }

   public void setLootStart(int i) {
      this.anarchyIndex = Math.max(0, i);
   }

   public String getCurrentLootAnarchy() {
      return this.currentLootAnarchy();
   }

   public int getStateIndex() {
      return this.state == null ? 0 : this.state.ordinal();
   }

   public WalkBrain walkBrain() {
      return this.neuroWalk.brain();
   }

   public List<BlockPos> getBotPath() {
      return this.botPath;
   }

   public int getBotPathIndex() {
      return this.botPathIndex;
   }

   public BlockPos getBotTarget() {
      if (this.waitChestPos != null) {
         return this.waitChestPos;
      } else {
         return this.restockPos != null ? this.restockPos : this.targetChestPos;
      }
   }

   public int getTripChests() {
      return this.tripChests;
   }

   public int getMaxChests() {
      return this.maxChestsSetting.getInt();
   }

   public int getTotalChests() {
      return this.totalChests;
   }

   public int getTotalTrips() {
      return this.totalTrips;
   }

   public long getFarmMillis() {
      return this.farmMillis;
   }

   public void resetFarmStats() {
      this.totalChests = 0;
      this.totalTrips = 0;
      this.farmMillis = 0L;
   }

   public boolean wantsBotFrame() {
      if (!this.isEnabled()) {
         return false;
      } else if (this.containerTask == ContainerTask.NONE && !this.inventoryJobActive) {
         this.lastBotFrameMillis = System.currentTimeMillis();
         return false;
      } else {
         return true;
      }
   }

   public void onBotFrame() {
      if (this.isEnabled() && !this.isNotInWorld()) {
         long l = System.currentTimeMillis();
         this.lastBotFrameMillis = l;
         this.containerTick(l);
         this.inventoryJobTick(l);
      }
   }

   public static void onFrame() {
      AutoWarden nxa2 = mainInstance;
      if (nxa2 != null && nxa2.isEnabled() && !nxa2.isBotInstance() && !nxa2.isNotInWorld()) {
         long l = System.currentTimeMillis();
         nxa2.lastBotFrameMillis = l;
         if (nxa2.containerTask != ContainerTask.NONE || nxa2.inventoryJobActive) {
            nxa2.containerTick(l);
            nxa2.inventoryJobTick(l);
         }
      }
   }

   @Override
   protected void onEnable() {
      if (this.getPlayer() != null) {
         this.lastHealth = this.getPlayer().getHealth();
      }

      if (this.driver == null) {
         try {
            AutoEndModule mpq2 = Jldlc.getInstance().getModuleManager().get(AutoEndModule.class);
            if (mpq2 != null && mpq2.isEnabled() && !mpq2.isBotInstance()) {
               mpq2.setEnabled(false);
            }
         } catch (Exception exception) {
         }
      }

      this.lastFrameMillis = 0L;
      this.onEnterWorld();
      this.visitedChunks.clear();
      this.wanderAngle = Double.NaN;
      this.wanderFails = 0;
      this.lobbyDetector.reset();
      this.emptyTrips = 0;
      this.halted = false;
      this.waitingForInvis = false;
      this.deathTick = -100000;
      this.lastPlayer = null;
      this.resetTrip();
      this.resetChestMemory();
      this.setState(WardenPhase.BOOT);
      this.bootDelayTicks = 10;
   }

   @Override
   protected void onDisable() {
      this.resetTrip();
      this.onExitWorld();
      if (this.driver == null) {
         RouteStatus.clear();
      }

      AnarchySlotRegistry.cancel(this.botOwner());
      this.queueNote = "";
   }

   private void resetTrip() {
      this.setState(WardenPhase.RESTOCK);
      this.resetWaitTarget();
      this.targetChestPos = null;
      this.botPath = null;
      this.botPathIndex = 0;
      this.walkPlan = null;
      this.neuroWalk.reset();
      this.repathCooldown = 0;
      this.restockCooldown = 0;
      this.chestScanCooldown = 0;
      this.targetScanDelay = 0;
      this.restockPos = null;
      this.restockKind = ContainerTask.NONE;
      this.restockRetries = 0;
      this.useMissCount = 0;
      this.warpTicks = 0;
      this.commandSent = false;
      this.oav = false;
      this.commandSentPos = null;
      this.arrivalWaitTicks = 0;
      this.pvpWanderPos = null;
      this.escapeTicks = 0;
      this.escapeDirIndex = 0;
      this.blockedTicks = 0;
      this.repathCount = 0;
      this.resetWalkState();
      this.stillTicks = 0;
      this.lastMovePos = null;
      this.diedWaiting = false;
      this.deathWaitTicks = 0;
      this.eatPhase = 0;
      this.eatTicks = 0;
      this.drinking = false;
      this.drinkTicks = 0;
      this.drinkCooldown = 0;
      this.potionIndex = -1;
      this.potionWaitTicks[0] = 0;
      this.potionWaitTicks[1] = 0;
      this.falling = false;
      this.fallGraceTicks = 0;
      this.glanceTicks = 0;
      this.watchTicks = 0;
      this.idleWalkTicks = 0;
      this.idlePauseTicks = 1200 + this.random.nextInt(3000);
      this.lookTarget = null;
      this.chestVisible = false;
      this.aimFallback = false;
      this.aimMissCount = 0;
      this.aimJitter = 0.0;
      this.aimBlockPos = null;
      this.pendingContainerPos = null;
      this.pendingContainerKind = ContainerTask.NONE;
      this.sortPending = false;
      this.invCooldown = 0;
      this.clearContainerState();
      this.finishInventoryJob();
      this.clearDropState();
      this.dropCooldown = 0;
      this.junkDropHeat = 0.0F;
      this.junkCooldown = 0;
      this.lastDropTick = -100000;
      this.climbTicks = 0;
      this.warpRetries = 0;
      this.chatQueue.clear();
      if (this.mc.gameMode != null) {
         this.mc.gameMode.stopDestroyBlock();
      }

      CrosshairOverride.clear();
      this.clearBotKeys();
   }

   private void resetChestMemory() {
      this.tripChests = 0;
      this.townAnchorPos = null;
      this.lootedChests.clear();
      this.deferredChests.clear();
      this.skippedChests.clear();
      this.chestBlacklist.clear();
      this.untimedFirstSeen.clear();
      this.chestCooldowns.clear();
      this.wardenSpots.clear();
      this.wardenSpotList = List.of();
      this.dumped = false;
      this.fed = false;
      this.invisDone = false;
      this.speedDone = false;
      this.saveReason = null;

      for (int i = 0; i < 2; i++) {
         this.potionDisabled[i] = false;
         this.potionFailCount[i] = 0;
      }

      this.shuffleRestockOrder();
   }

   private void resetWaitTarget() {
      this.waitTimer = null;
      this.waitChestPos = null;
      this.waitChestTier = 99;
      this.waitStandPos = null;
      this.waitTicks = 0;
      this.openAttempts = 0;
      this.chestVisible = false;
   }

   private void setState(WardenPhase arg) {
      if (this.state != arg) {
         this.queueNote = "";
      }

      this.state = arg;
   }

   private WardenHelper wardenHelper() {
      if (this.driver != null) {
         return this.wardenHelper;
      } else {
         try {
            return Jldlc.getInstance().getModuleManager().get(WardenHelper.class);
         } catch (Exception exception) {
            return null;
         }
      }
   }

   private void clearWardenTimers() {
      WardenHelper wardenHelper = this.wardenHelper();
      if (wardenHelper != null) {
         wardenHelper.clearTimers();
      }
   }

   public void onPacket(Packet<?> arg) {
      if (arg instanceof ClientboundContainerSetContentPacket inventoryS2CPacket && inventoryS2CPacket.containerId() != 0) {
         this.lastSyncedContainerId = inventoryS2CPacket.containerId();
      } else if (arg instanceof ClientboundSystemChatPacket gameMessageS2CPacket) {
         if (this.chatQueue.size() < 64) {
            this.chatQueue.add(gameMessageS2CPacket.content().getString());
         }
      } else {
         Holder registryEntry = null;
         if (arg instanceof ClientboundSoundPacket playSoundS2CPacket) {
            registryEntry = playSoundS2CPacket.getSound();
         } else if (arg instanceof ClientboundSoundEntityPacket playSoundFromEntityS2CPacket) {
            registryEntry = playSoundFromEntityS2CPacket.getSound();
         }

         if (registryEntry != null) {
            try {
               String text = ((SoundEvent)registryEntry.value()).location().getPath();
               if (text.contains("warden.roar")
                  || text.contains("warden.angry")
                  || text.contains("warden.sonic")) {
                  this.lastWardenSoundMillis = System.currentTimeMillis();
               }
            } catch (Exception exception) {
            }
         }
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (this.mc.options != null) {
         this.mc.options.keyAttack.setDown(this.attackKeyDown);
         this.mc.options.keyUse.setDown(this.useKeyDown);

         while (this.mc.options.keyAttack.consumeClick()) {
         }

         while (this.mc.options.keyUse.consumeClick()) {
         }

         if (this.inventoryJobActive || this.containerTask != ContainerTask.NONE) {
            this.silenceMovement();
         }

         WardenHelper wardenHelper = this.wardenHelper();
         if (wardenHelper != null && !wardenHelper.isEnabled() && !this.isNotInWorld()) {
            wardenHelper.tickTimers(false);
         }

         if (this.mc.player != null && this.mc.level != null) {
            if (this.driver == null) {
               PacketChannelHook.ensure(this.mc);
               if (!this.movedKeys && this.worldTicked && this.cameraOwned && !this.inventoryJobActive && this.containerTask == ContainerTask.NONE) {
                  this.camera.remapHumanKeys(this.mc, this.camera.cameraYaw(this.mc.player), this.currentYaw);
               }
            }

            CrosshairOverride.applyOwn(this.mc);
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.tickCount++;
      if (this.isNotInWorld()) {
         this.lastFrameMillis = 0L;
         this.onLeaveWorld();
      } else if (this.halted) {
         this.halted = false;
         BotWalkQueries.resetKeys();
         if (this.driver != null) {
            this.setBotRunning(false);
            this.driver.halted();
         } else {
            this.setEnabled(false);
         }
      } else {
         long l = System.currentTimeMillis();
         if (this.lastFrameMillis != 0L) {
            this.farmMillis = this.farmMillis + Math.min(2000L, Math.max(0L, l - this.lastFrameMillis));
         }

         this.lastFrameMillis = l;
         AnarchySlotRegistry.keep(this.botOwner());
         this.resyncIfMoved();
         this.lastPlayerYaw = this.getPlayer().getYRot();
         this.worldTicked = true;
         this.neuroWalk.beginTick();
         boolean flag = this.isWalkGuided();
         if (flag && this.mc.options != null) {
            this.humanSprint = this.mc.options.keySprint.isDown();
            this.humanSneak = this.mc.options.keyShift.isDown();
         }

         try {
            this.botTick();
         } finally {
            if (flag) {
               this.restoreHumanKeys();
            }

            this.applyLookTick();
            this.wasMoving = this.movedKeys;
            if ((this.inventoryJobActive || this.containerTask != ContainerTask.NONE) && this.mc.options != null) {
               this.mc.options.keyAttack.setDown(false);
               this.mc.options.keyUse.setDown(false);
            }

            this.applyHumanKeys();
            this.attackKeyDown = this.mc.options != null && this.mc.options.keyAttack.isDown();
            this.useKeyDown = this.mc.options != null && this.mc.options.keyUse.isDown();
            if (this.driver == null) {
               RouteStatus.publish(this.neuroWalk.shown(), this.neuroWalk.shownAt(), flag, flag && this.isHandsBusy(), this.showRouteSetting.get(), this.getName());
            }
         }

         long l2 = System.currentTimeMillis();
         if (l2 - this.lastBotFrameMillis > 80L) {
            this.containerTick(l2);
            this.inventoryJobTick(l2);
         }
      }
   }

   private boolean isWalkGuided() {
      return this.driver == null && mainInstance == this && this.isEnabled() && TrainingCoordinator.walkGuide();
   }

   private boolean isHandsBusy() {
      return this.aiming || this.getPlayer().isUsingItem() || this.inventoryJobActive || this.inventoryScreenOpen || this.containerTask != ContainerTask.NONE || this.mc.screen != null;
   }

   private int scaledTicks(int i) {
      return this.isWalkGuided() ? i * 3 : i;
   }

   private WalkModel walkModel() {
      return NeuroRotation.walkModel(BotScenario.WARDEN);
   }

   private void restoreHumanKeys() {
      Options options = this.mc.options;
      if (options != null && !this.inventoryJobActive && this.containerTask == ContainerTask.NONE && !this.inventoryScreenOpen) {
         KeyMapping[] keyBindings = new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump};

         for (KeyMapping keyBinding : keyBindings) {
            keyBinding.setDown(this.heldByHuman(keyBinding));
         }

         if ((Boolean)options.toggleSprint().get()) {
            if (options.keySprint.isDown() != this.humanSprint) {
               options.keySprint.setDown(true);
            }
         } else {
            options.keySprint.setDown(this.heldByHuman(options.keySprint));
         }

         if ((Boolean)options.toggleCrouch().get()) {
            if (options.keyShift.isDown() != this.humanSneak) {
               options.keyShift.setDown(true);
            }
         } else {
            options.keyShift.setDown(this.heldByHuman(options.keyShift));
         }
      }
   }

   private void onLeaveWorld() {
      if (this.cameraOwned) {
         this.cameraOwned = false;
         if (this.driver == null) {
            this.camera.reset();
         }
      }

      this.trackedPlayer = null;
      this.trackedPos = null;
      this.worldTicked = false;
      this.attackKeyDown = false;
      this.useKeyDown = false;
      CrosshairOverride.clear();
      this.clearContainerState();
      this.inventoryJobActive = false;
      this.inventoryFinishing = false;
      this.inventoryScreenOpen = false;
      this.clearDropState();
      this.pendingContainerPos = null;
      this.wardenSpots.clear();
      this.wardenSpotList = List.of();
      this.chestCooldowns.clear();
      this.resetWalkState();
   }

   private void botTick() {
      long l = System.currentTimeMillis();
      this.lookTarget = null;
      this.movedKeys = false;
      this.botSteering = false;
      this.usingKey = false;
      if (this.detourTicks <= 0 && this.mc.options.keyDown.isDown() && !this.heldByHuman(this.mc.options.keyDown)) {
         this.mc.options.keyDown.setDown(false);
      }

      if (this.repathCooldown > 0) {
         this.repathCooldown--;
      }

      if (this.dropCooldown > 0) {
         this.dropCooldown--;
      }

      if (this.restockCooldown > 0) {
         this.restockCooldown--;
      }

      if (this.targetScanDelay > 0) {
         this.targetScanDelay--;
      }

      if (this.chestSyncCooldown > 0) {
         this.chestSyncCooldown--;
      }

      if (this.chestScanCooldown > 0) {
         this.chestScanCooldown--;
      }

      if (this.invCooldown > 0) {
         this.invCooldown--;
      }

      if (this.drinkCooldown > 0) {
         this.drinkCooldown--;
      }

      if (this.junkCooldown > 0) {
         this.junkCooldown--;
      }

      this.junkDropHeat *= 0.99F;
      int i = this.junkCount();
      if (i > this.lastJunkCount && this.tickCount - this.lastDropTick < 200 && this.containerTask == ContainerTask.NONE) {
         this.junkCooldown = 600;
      }

      this.lastJunkCount = i;
      this.trackWardens();
      this.trackPlayerChange();
      this.drainChatMessages();
      this.handleDeathMessage();
      this.trackPotionEffects();
      if (this.handleDeathScreen()) {
         BotWalkQueries.resetKeys();
      } else if (this.diedWaiting) {
         BotWalkQueries.resetKeys();
         if (++this.deathWaitTicks >= 40 && !this.getPlayer().isDeadOrDying()) {
            this.resetTrip();
            this.setState(WardenPhase.TELEPORT_TO_SAVE);
         }
      } else if (this.state != WardenPhase.TELEPORT_TO_SAVE
         && this.state != WardenPhase.WARPING_TO_SAVE_BASE
         && this.lobbyDetector.check(this.getPlayer(), System.currentTimeMillis(), 6000L)) {
         BotWalkQueries.resetKeys();
         AnarchySlotRegistry.leave(this.botOwner());
         this.resetTrip();
         this.resetChestMemory();
         this.setState(WardenPhase.TELEPORT_TO_SAVE);
         this.notifyUser(
            "В лобби (компас в слотах) — иду на сейв " + orDefault(this.saveAnarchySetting.get(), "an238"), false
         );
      } else if (this.state == WardenPhase.BOOT) {
         BotWalkQueries.resetKeys();
         this.holdLook();
         if (--this.bootDelayTicks <= 0) {
            this.finishBoot();
         }
      } else if (!this.checkStuck()) {
         boolean flag = this.state != WardenPhase.WARPING_TO_LOOT_BASE && this.state != WardenPhase.WARPING_TO_SAVE_BASE && this.state != WardenPhase.LOOTING;
         if (!this.isWalkGuided()) {
            this.checkHopLanding(flag);
            this.checkMoveStuck(flag);
         }

         this.climbTicks = BotWalkQueries.onClimbable(this.getPlayer()) ? this.climbTicks + 1 : 0;
         if (this.mc.screen instanceof AbstractSignEditScreen) {
            this.mc.screen.onClose();
         } else if (this.containerTask == ContainerTask.NONE && this.isContainerScreen() && !this.confirmContainerOpen(l)) {
            this.releaseUseKey();
            this.mc.player.closeContainer();
         } else if (this.containerTask != ContainerTask.NONE) {
            BotWalkQueries.resetKeys();
            this.holdLook();
            this.releaseUseKey();
         } else {
            if (this.state == WardenPhase.LOOTING) {
               this.setState(WardenPhase.EXPLORING);
            }

            this.mc.options.keyShift.setDown(this.mc.options.keyUse.isDown() && this.isConsumable(this.getPlayer().getMainHandItem()) && !this.hasPath());
            if (!(this.getPlayer().getHealth() <= 0.0F) && !this.getPlayer().isDeadOrDying()) {
               if (this.fallGraceTicks > 0) {
                  this.fallGraceTicks--;
               }

               if (this.getPlayer().fallDistance > 3.0) {
                  this.falling = true;
               } else if (this.falling) {
                  this.falling = false;
                  this.fallGraceTicks = 6;
               }

               float f = this.getPlayer().getHealth();
               if (f < this.lastHealth && this.fallGraceTicks <= 0 && this.isLootPhase() && this.state != WardenPhase.ESCAPING) {
                  Warden warden = this.nearestWarden(20.0);
                  Player player = this.nearestPlayer();
                  this.startEscape(warden != null && (player == null || warden.distanceToSqr(this.getPlayer()) < player.distanceToSqr(this.getPlayer())));
               }

               this.lastHealth = f;
               if (this.pvpActive()) {
                  this.lastPvpTick = this.tickCount;
               }

               if (!this.drinking && !this.mc.options.keyUse.isDown()) {
                  this.maintainInventory(l);
                  if (this.dropSlot == -1 && !this.inventoryJobActive && !this.inventoryScreenOpen && this.state != WardenPhase.ESCAPING) {
                     ItemStack stack = this.getPlayer().getMainHandItem();
                     if (!stack.isEmpty() && !this.isKeepItem(stack)) {
                        this.selectFreeHotbarSlot();
                     }
                  }
               } else {
                  this.clearDropState();
               }

               if (this.inventoryJobActive) {
                  BotWalkQueries.resetKeys();
                  this.holdLook();
               } else {
                  this.closeInventoryScreen();
                  if (!this.drinkPotionsTick()) {
                     if (this.state != WardenPhase.ESCAPING && !this.shouldApproachChest(l)) {
                        if (this.eatTick()) {
                           this.holdWhileEating();
                           return;
                        }
                     } else if (this.eatPhase != 0) {
                        this.stopEating();
                     }

                     if (this.isLootPhase() && this.state != WardenPhase.ESCAPING && this.wardenThreat()) {
                        this.notifyUser("Варден рядом - уходим", false);
                     }

                     if (flag && !this.isWalkGuided()) {
                        this.avoidClimbTrap();
                     }

                     if (this.detourTicks > 0 && flag && !this.isWalkGuided()) {
                        this.detourTicks--;
                        this.pressDetourKeys();
                        this.holdLook();
                     } else {
                        if ((this.state == WardenPhase.EXPLORING || this.state == WardenPhase.WAITING_FOR_CHEST) && this.chestSyncCooldown <= 0) {
                           this.chestSyncCooldown = 5;
                           this.syncUntimedChests(l);
                        }

                        switch (this.state) {
                           case RESTOCK:
                              this.restockTick(l);
                              break;
                           case TELEPORT_TO_LOOT:
                              this.teleportToLoot();
                              break;
                           case WARPING_TO_LOOT_BASE:
                              this.warpingToLootTick();
                              break;
                           case EXPLORING:
                              this.exploringTick(l);
                              break;
                           case WAITING_FOR_CHEST:
                              this.waitForChestTick(l);
                           case LOOTING:
                           default:
                              break;
                           case ESCAPING:
                              this.escapeTick();
                              break;
                           case CHECK_PVP_COOLDOWN:
                              this.checkPvpCooldownTick();
                              break;
                           case TELEPORT_TO_SAVE:
                              this.teleportToSaveTick();
                              break;
                           case WARPING_TO_SAVE_BASE:
                              this.warpingToSaveTick();
                        }

                        if (!this.isWalkGuided()) {
                           this.wiggleBlocked(flag);
                        }
                     }
                  }
               }
            } else {
               this.onDied();
            }
         }
      }
   }

   private void finishBoot() {
      BlockPos pos2 = this.getPlayer().blockPosition();
      WardenHelper wardenHelper = this.wardenHelper();
      String text = this.dimensionId();
      if (wardenHelper != null) {
         for (WardenTimerMark rzv2 : wardenHelper.getCachedTimers()) {
            if (text.equals(rzv2.dimension) && rzv2.pos.distanceToSqr(this.getPlayer().position()) < 6400.0) {
               this.townAnchorPos = pos2;
               AnarchySlotRegistry.at(this.botOwner(), this.currentLootAnarchy());
               this.setState(WardenPhase.EXPLORING);
               return;
            }
         }
      }

      if (this.findSignPos("сброс") != null) {
         AnarchySlotRegistry.at(this.botOwner(), orDefault(this.saveAnarchySetting.get(), "an238"));
         this.setState(WardenPhase.RESTOCK);
      } else {
         this.setState(WardenPhase.TELEPORT_TO_SAVE);
      }
   }

   private String dimensionId() {
      return this.mc.level == null ? "" : this.mc.level.dimension().identifier().toString();
   }

   private boolean isLootPhase() {
      return this.state == WardenPhase.EXPLORING
         || this.state == WardenPhase.WAITING_FOR_CHEST
         || this.state == WardenPhase.CHECK_PVP_COOLDOWN
         || this.state == WardenPhase.ESCAPING
         || this.state == WardenPhase.LOOTING
         || this.state == WardenPhase.TELEPORT_TO_SAVE && this.townAnchorPos != null && !this.queueNote.isEmpty();
   }

   private boolean isContainerScreen() {
      return this.mc.screen instanceof AbstractContainerScreen handledScreen && !(handledScreen instanceof InventoryScreen) && !(handledScreen.getMenu() instanceof InventoryMenu);
   }

   private void drainChatMessages() {
      String text;
      while ((text = this.chatQueue.poll()) != null) {
         String text2 = text.toLowerCase();
         int i = 0;

         while (i < text2.length() && !Character.isLetter(text2.charAt(i))) {
            i++;
         }

         text2 = text2.substring(i);
         if (text2.startsWith("помяним")
            || text2.startsWith("помянем")
            || text2.startsWith("вы погибли")
            || text2.startsWith("смерть на координатах")) {
            this.deathTick = this.tickCount;
         }

         boolean flag = text2.contains("уже")
               && (text2.contains("сервер") || text2.contains("подключ") || text2.contains("находит"))
            || text2.contains("already connected");
         if (this.state == WardenPhase.WARPING_TO_LOOT_BASE && !this.commandSent && flag) {
            this.alreadyConnected = true;
         }

         if (flag && (this.state == WardenPhase.WARPING_TO_SAVE_BASE || this.state == WardenPhase.TELEPORT_TO_SAVE)) {
            this.lobbyDetector.dismiss(this.getWorld());
         }
      }
   }

   private void trackPlayerChange() {
      LocalPlayer player = this.getPlayer();
      if (player != this.lastPlayer) {
         this.playerChangeTick = this.tickCount;
      }

      this.lastPlayer = player;
   }

   private void handleDeathMessage() {
      if (this.tickCount - this.deathTick <= 100) {
         LocalPlayer player = this.getPlayer();
         boolean flag = player.isDeadOrDying() || player.getHealth() <= 0.0F;
         boolean flag2 = this.state == WardenPhase.TELEPORT_TO_LOOT
            || this.state == WardenPhase.TELEPORT_TO_SAVE
            || this.state == WardenPhase.WARPING_TO_SAVE_BASE
            || this.state == WardenPhase.WARPING_TO_LOOT_BASE && (this.teleportTick < 0 || this.warpTicks - this.teleportTick < 100);
         boolean flag3 = !flag2 && this.playerChangeTick >= this.deathTick - 100;
         if (flag || flag3) {
            this.deathTick = -100000;
            this.onDied();
         }
      }
   }

   private void onDied() {
      if (!this.diedWaiting) {
         this.diedWaiting = true;
         this.deathWaitTicks = 0;
         this.anarchyIndex++;
         this.clearContainerState();
         this.finishInventoryJob();
         this.releaseUseKey();
         this.notifyUser("Смерть - на сейв", false);
      }
   }

   private boolean handleDeathScreen() {
      if (!(this.mc.screen instanceof DeathScreen)) {
         this.deathScreenTicks = 0;
         this.respawned = false;
         this.respawnAtTicks = 26 + this.random.nextInt(34);
         return false;
      } else {
         this.onDied();
         if (++this.deathScreenTicks >= this.respawnAtTicks && !this.respawned && this.mc.player != null) {
            this.mc.player.respawn();
            this.respawned = true;
         }

         return true;
      }
   }

   private boolean checkStuck() {
      if (this.stuckCooldown > 0) {
         this.stuckCooldown--;
      }

      Vec3 vec = this.getPlayer().position();
      if (this.lastMovePos != null && !(vec.distanceToSqr(this.lastMovePos) > 2.25)) {
         this.stillTicks++;
         if (this.state == WardenPhase.RESTOCK && this.waitingForInvis) {
            this.stillTicks = 0;
            return false;
         } else if (this.stillTicks >= 2400 && this.stuckCooldown <= 0) {
            BotWalkQueries.resetKeys();
            this.releaseUseKey();
            if (this.mc.player != null && this.mc.screen != null) {
               this.mc.player.closeContainer();
            }

            if (this.tripChests == 0 && this.state != WardenPhase.TELEPORT_TO_SAVE && this.state != WardenPhase.TELEPORT_TO_LOOT) {
               this.recordFailedTrip(
                  Localization.s(
                     "stood still for 2 minutes",
                     "стоял на месте 2 минуты"
                  )
               );
               if (this.stopIfFailed()) {
                  return true;
               }
            }

            this.resetTrip();
            this.lastMovePos = vec;
            this.stuckCooldown = 600;
            this.setState(WardenPhase.TELEPORT_TO_SAVE);
            return true;
         } else {
            return false;
         }
      } else {
         this.lastMovePos = vec;
         this.stillTicks = 0;
         return false;
      }
   }

   private void checkMoveStuck(boolean bl) {
      boolean flag = bl && this.wasMoving && this.idleWalkTicks <= 0 && !this.inventoryJobActive && this.detourTicks <= 0;
      Vec3 vec = this.getPlayer().position();
      if (!flag) {
         this.lastStuckCheckPos = null;
         this.stuckCheckTicks = 0;
      } else if (this.lastStuckCheckPos != null && !(horizDist(vec, this.lastStuckCheckPos) > 0.9)) {
         if (++this.stuckCheckTicks >= 28) {
            this.lastStuckCheckPos = vec;
            this.stuckCheckTicks = 0;
            this.onPathAborted(false);
         }
      } else {
         this.lastStuckCheckPos = vec;
         this.stuckCheckTicks = 0;
      }
   }

   private static double horizDist(Vec3 arg, Vec3 arg2) {
      return Math.hypot(arg.x - arg2.x, arg.z - arg2.z);
   }

   private void checkHopLanding(boolean bl) {
      LocalPlayer player = this.getPlayer();
      boolean flag = player.onGround();
      if (flag || Double.isNaN(this.lastGroundY)) {
         this.lastGroundY = player.getY();
      }

      if (this.wasOnGround && !flag && player.getDeltaMovement().y > 0.2) {
         this.jumpStartPos = player.position();
      } else if (!this.wasOnGround && flag && this.jumpStartPos != null) {
         double d = horizDist(player.position(), this.jumpStartPos);
         double d2 = player.getY() - this.jumpStartPos.y;
         this.jumpStartPos = null;
         if (bl && this.wasMoving && d < 0.55 && d2 < 0.3) {
            if (++this.hopCount >= 2) {
               this.hopCount = 0;
               this.onPathAborted(true);
            }
         } else {
            this.hopCount = 0;
         }
      }

      this.wasOnGround = flag;
   }

   private void onPathAborted(boolean bl) {
      this.repathCount++;
      this.walkedNodes = 0;
      BlockPos pos = this.hasPath() ? this.botPath.get(this.botPathIndex) : null;
      if (pos != null && this.horizDistSqr(pos) < 6.25 && !pos.equals(this.pathTarget) && (bl || pos.equals(this.lastNode))) {
         this.markChestCooldown(pos, 30000L);
      }

      this.lastNode = pos;
      this.findDetour();
      this.botPath = null;
      this.botPathIndex = 0;
      this.repathCooldown = 0;
      this.blockedTicks = 0;
      if (this.repathCount >= 4) {
         this.repathCount = 0;
         this.dropCurrentTargets();
      }
   }

   private void markChestCooldown(BlockPos arg, long l) {
      if (this.chestCooldowns.size() > 256) {
         this.chestCooldowns.clear();
      }

      this.chestCooldowns.put(arg.immutable(), System.currentTimeMillis() + l);
   }

   private Set<BlockPos> avoidedChests() {
      if (this.chestCooldowns.isEmpty()) {
         return Set.of();
      } else {
         long l = System.currentTimeMillis();
         this.chestCooldowns.values().removeIf(long_ -> long_ <= l);
         return (Set<BlockPos>)(this.chestCooldowns.isEmpty() ? Set.of() : new HashSet<>(this.chestCooldowns.keySet()));
      }
   }

   private void findDetour() {
      this.detourTicks = 0;
      LocalPlayer player = this.getPlayer();
      if (player != null && player.onGround()) {
         float f = this.walkMoveYaw();
         float[] fs = new float[]{180.0F, 135.0F, -135.0F, 90.0F, -90.0F};
         int i = this.random.nextBoolean() ? 1 : 2;

         for (int i2 = 0; i2 < fs.length; i2++) {
            int i3 = i2 == 0 ? 0 : (i2 == 1 ? i : (i2 == 2 ? 3 - i : i2));
            float f2 = f + fs[i3];
            WalkSimResult pxa2 = PlayerPhysicsSimulator.run(player, f2, false, false, 8);
            if (pxa2.progress > 0.35 && pxa2.endY > player.getY() - 0.7 && !pxa2.blockedWithin(2)) {
               this.detourYaw = f2;
               this.detourTicks = 5 + this.random.nextInt(6);
               return;
            }
         }
      }
   }

   private void avoidClimbTrap() {
      if (this.climbTicks >= 6 && this.detourTicks <= 0) {
         LocalPlayer player = this.getPlayer();
         if (!this.hasPath() || !(BotWalkQueries.getStandY(this.botPath.get(this.botPathIndex)) > player.getY() + 0.6)) {
            if (this.climbTicks > 200) {
               this.climbTicks = 0;
               this.onPathAborted(false);
            }

            BlockPos pos = player.blockPosition();
            this.markChestCooldown(pos, 30000L);
            this.markChestCooldown(pos.below(), 30000L);
            this.botPath = null;
            this.botPathIndex = 0;
            this.repathCooldown = 0;
            Vec3 vec = BotWalkQueries.awayFromClimbable(player);
            this.detourYaw = vec != null ? (float)Math.toDegrees(Math.atan2(-vec.x, vec.z)) : this.walkMoveYaw() + 180.0F;
            this.detourTicks = 6 + this.random.nextInt(5);
         }
      }
   }

   private void pressDetourKeys() {
      float f = -1.0F;
      float f2 = 0.0F;
      float f3 = Float.MAX_VALUE;

      for (float f4 = -1.0F; f4 <= 1.0F; f4++) {
         for (float f5 = -1.0F; f5 <= 1.0F; f5++) {
            if (f4 != 0.0F || f5 != 0.0F) {
               double d = Math.toDegrees(SilentView.inputDirection(this.currentYaw, f4, f5));
               float f6 = Math.abs(Mth.wrapDegrees((float)d - this.detourYaw));
               if (f6 < f3) {
                  f3 = f6;
                  f = f4;
                  f2 = f5;
               }
            }
         }
      }

      this.movedKeys = true;
      this.botSteering = true;
      this.mc.options.keyUp.setDown(f > 0.0F);
      this.mc.options.keyDown.setDown(f < 0.0F);
      this.mc.options.keyLeft.setDown(f2 > 0.0F);
      this.mc.options.keyRight.setDown(f2 < 0.0F);
      this.mc.options.keySprint.setDown(false);
      this.mc.options.keyJump.setDown(false);
   }

   private void dropCurrentTargets() {
      long l = System.currentTimeMillis();
      if (this.state == WardenPhase.WAITING_FOR_CHEST && this.waitChestPos != null) {
         this.deferredChests.put(this.waitChestPos, l + 30000L);
         this.resetWaitTarget();
         this.setState(WardenPhase.EXPLORING);
      } else if (this.targetChestPos != null) {
         this.chestBlacklist.put(this.targetChestPos, l + 60000L);
         this.targetChestPos = null;
      } else if (this.state == WardenPhase.CHECK_PVP_COOLDOWN) {
         this.pvpWanderPos = null;
      }
   }

   private void wiggleBlocked(boolean bl) {
      boolean flag = this.mc.options.keyUp.isDown();
      if (bl && flag && BotWalkQueries.isBlockedHorizontally()) {
         this.blockedTicks++;
         if (this.blockedTicks >= 8) {
            this.movedKeys = true;
            if (this.blockedTicks % 20 == 0) {
               this.strafeSign = -this.strafeSign;
            }

            this.mc.options.keyRight.setDown(this.strafeSign > 0);
            this.mc.options.keyLeft.setDown(this.strafeSign < 0);
            if (this.blockedTicks > 30) {
               this.escapeDirIndex = (this.escapeDirIndex + 1) % escapeAngles.length;
               this.onPathAborted(false);
            }
         }
      } else {
         this.blockedTicks = 0;
         if (!this.botSteering) {
            this.mc.options.keyLeft.setDown(false);
            this.mc.options.keyRight.setDown(false);
         }
      }
   }

   private void applyHumanKeys() {
      if (this.mc.options != null && !this.inventoryJobActive && this.containerTask == ContainerTask.NONE) {
         KeyMapping[] keyBindings = new KeyMapping[]{
            this.mc.options.keyUp,
            this.mc.options.keyDown,
            this.mc.options.keyLeft,
            this.mc.options.keyRight,
            this.mc.options.keyJump,
            this.mc.options.keyShift,
            this.mc.options.keySprint
         };

         for (KeyMapping keyBinding : keyBindings) {
            if (this.heldByHuman(keyBinding)) {
               keyBinding.setDown(true);
            }
         }
      }
   }

   private void clearBotKeys() {
      if (this.mc.options != null) {
         KeyMapping[] keyBindings = new KeyMapping[]{
            this.mc.options.keyUp,
            this.mc.options.keyDown,
            this.mc.options.keyLeft,
            this.mc.options.keyRight,
            this.mc.options.keyJump,
            this.mc.options.keySprint,
            this.mc.options.keyShift,
            this.mc.options.keyAttack,
            this.mc.options.keyUse
         };

         for (KeyMapping keyBinding : keyBindings) {
            if (!this.heldByHuman(keyBinding)) {
               keyBinding.setDown(false);
            }
         }
      }
   }

   private void syncHumanKeys() {
      if (this.mc.options != null) {
         KeyMapping[] keyBindings = new KeyMapping[]{
            this.mc.options.keyUp,
            this.mc.options.keyDown,
            this.mc.options.keyLeft,
            this.mc.options.keyRight,
            this.mc.options.keyJump,
            this.mc.options.keySprint
         };

         for (KeyMapping keyBinding : keyBindings) {
            keyBinding.setDown(this.heldByHuman(keyBinding));
         }
      }
   }

   public boolean busy() {
      return this.containerTask != ContainerTask.NONE || this.inventoryJobActive || this.inventoryScreenOpen;
   }

   private void queueContainerOpen(BlockPos arg, ContainerTask arg2, long l) {
      this.pendingContainerPos = arg;
      this.pendingContainerMillis = l;
      this.pendingContainerKind = arg2;
   }

   private boolean confirmContainerOpen(long l) {
      if (this.mc.screen instanceof AbstractContainerScreen handledScreen) {
         AbstractContainerMenu handler = handledScreen.getMenu();
         if (handler instanceof ChestMenu genericContainerScreen && this.pendingContainerPos != null && this.pendingContainerKind != ContainerTask.NONE && l - this.pendingContainerMillis <= 2500L) {
            int i = this.chestSlotCount(this.pendingContainerPos);
            if (i > 0 && genericContainerScreen.getRowCount() * 9 == i) {
               this.containerTask = this.pendingContainerKind;
               this.containerId = handler.containerId;
               this.containerPos = this.pendingContainerPos;
               this.openedMillis = l;
               this.closingContainer = false;
               this.containerFinished = false;
               this.foodMoves = 0;
               this.takenStacks = 0;
               this.chestEmpty = false;
               this.lastClickMillis = 0L;
               this.nextSlot = -1;
               this.slotClickCounts.clear();
               this.skippedSlots.clear();
               this.movePlan = null;
               this.carriedRetries = 0;
               this.cursorX = 88.0;
               this.cursorY = (114.0 + genericContainerScreen.getRowCount() * 18.0) / 2.0;
               this.nextClickMillis = l + Math.round(Mth.clamp(230.0 * Math.exp(this.random.nextGaussian() * 0.25), 150.0, 480.0));
               this.pendingContainerPos = null;
               this.pendingContainerKind = ContainerTask.NONE;
               if (this.containerTask == ContainerTask.LOOT) {
                  this.setState(WardenPhase.LOOTING);
               }

               this.silenceMovement();
               return true;
            } else {
               this.deferredChests.put(this.pendingContainerPos, l + 30000L);
               this.pendingContainerPos = null;
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private int chestSlotCount(BlockPos arg) {
      if (this.getWorld() == null) {
         return 0;
      } else {
         BlockState state = this.getWorld().getBlockState(arg);
         if (!(state.getBlock() instanceof ChestBlock)) {
            return 0;
         } else {
            return state.getValue(ChestBlock.TYPE) == ChestType.SINGLE ? 27 : 54;
         }
      }
   }

   private AbstractContainerScreen<?> currentContainerScreen() {
      return this.mc.screen instanceof AbstractContainerScreen handledScreen && handledScreen.getMenu().containerId == this.containerId ? handledScreen : null;
   }

   private void containerTick(long l) {
      if (this.containerTask != ContainerTask.NONE && this.getPlayer() != null && this.getInteractionManager() != null) {
         AbstractContainerScreen handledScreen = this.currentContainerScreen();
         if (handledScreen == null) {
            this.finishContainer();
         } else {
            AbstractContainerMenu handler = handledScreen.getMenu();
            if (this.closingContainer) {
               if (l >= this.nextClickMillis) {
                  if (this.stashCarried(handler, l)) {
                     return;
                  }

                  this.mc.player.closeContainer();
                  this.finishContainer();
               }
            } else if (l >= this.nextClickMillis) {
               if (!this.isMovementSilent()) {
                  this.nextClickMillis = l + 25L;
               } else if (this.lastSyncedContainerId != this.containerId && l - this.openedMillis < 1500L) {
                  this.nextClickMillis = l + 40L;
               } else if (this.movePlan != null) {
                  MovePlanStatus pmc2 = this.movePlan.drive(handler, l, (i, j, arg2) -> this.containerClick(handler, i, j, arg2));
                  if (pmc2 == MovePlanStatus.DONE || pmc2 == MovePlanStatus.GAVE_UP) {
                     this.movePlan = null;
                     this.nextClickMillis = l + ContainerLootTask.settleDelay(this.random);
                  }
               } else if (!this.stashCarried(handler, l)) {
                  if (!handler.getCarried().isEmpty()) {
                     this.scheduleClose(l);
                  } else {
                     switch (this.containerTask) {
                        case LOOT:
                           this.lootStep(handler, l);
                           break;
                        case DUMP:
                           this.dumpStep(handler, l);
                           break;
                        case FOOD:
                           this.foodStep(handler, l);
                           break;
                        case INVIS:
                           this.potionStep(handler, l, true);
                           break;
                        case SPEED:
                           this.potionStep(handler, l, false);
                           break;
                        default:
                           this.scheduleClose(l);
                     }
                  }
               }
            }
         }
      }
   }

   private void containerClick(AbstractContainerMenu arg, int i, int j, ClickType arg2) {
      this.getInteractionManager().handleInventoryMouseClick(arg.containerId, i, j, arg2, this.getPlayer());
      this.lastClickMillis = System.currentTimeMillis();
      if (i >= 0 && i < arg.slots.size()) {
         Slot slot = (Slot)arg.slots.get(i);
         this.cursorX = slot.x + 8.0;
         this.cursorY = slot.y + 8.0;
      }
   }

   private void lootStep(AbstractContainerMenu arg, long l) {
      Slot slot = this.nextSlot >= 0 && this.canLootSlot(arg, this.nextSlot) ? (Slot)arg.slots.get(this.nextSlot) : this.nearestUsableSlot(arg, -1, true);
      if (slot == null) {
         if (this.lastClickMillis > 0L && l - this.lastClickMillis < 240L) {
            this.nextClickMillis = this.lastClickMillis + 240L;
         } else {
            this.chestEmpty = this.hasUnlootableItems(arg);
            this.containerFinished = true;
            this.scheduleClose(l);
         }
      } else {
         int i = this.slotClickCounts.merge(slot.index, 1, Integer::sum);
         if (i > 3) {
            this.skippedSlots.add(slot.index);
            this.nextSlot = -1;
         } else {
            this.containerClick(arg, slot.index, 0, ClickType.QUICK_MOVE);
            if (i == 1) {
               this.takenStacks++;
            }

            Slot slot2 = this.nearestUsableSlot(arg, slot.index, true);
            this.nextSlot = slot2 == null ? -1 : slot2.index;
            double d = slot2 == null ? 0.0 : Math.hypot(slot2.x - slot.x, slot2.y - slot.y) / 18.0;
            this.nextClickMillis = l + this.clickDelayMillis(d, 1.0);
         }
      }
   }

   private void dumpStep(AbstractContainerMenu arg, long l) {
      Slot slot = this.nextSlot >= 0 && this.canDumpSlot(arg, this.nextSlot) ? (Slot)arg.slots.get(this.nextSlot) : this.nearestUsableSlot(arg, -1, false);
      if (slot == null) {
         if (this.lastClickMillis > 0L && l - this.lastClickMillis < 240L) {
            this.nextClickMillis = this.lastClickMillis + 240L;
         } else {
            this.containerFinished = true;
            this.scheduleClose(l);
         }
      } else {
         int i = this.slotClickCounts.merge(slot.index, 1, Integer::sum);
         if (i > 3) {
            this.skippedSlots.add(slot.index);
            this.nextSlot = -1;
         } else {
            this.containerClick(arg, slot.index, 0, ClickType.QUICK_MOVE);
            Slot slot2 = this.nearestUsableSlot(arg, slot.index, false);
            this.nextSlot = slot2 == null ? -1 : slot2.index;
            double d = slot2 == null ? 0.0 : Math.hypot(slot2.x - slot.x, slot2.y - slot.y) / 18.0;
            this.nextClickMillis = l + this.clickDelayMillis(d, 1.15);
         }
      }
   }

   private void foodStep(AbstractContainerMenu arg, long l) {
      int i = this.itemCount(Items.GOLDEN_CARROT);
      if (i > this.targetFoodStacks && this.foodMoves < 6) {
         int i2 = this.largestHotbarSlot(arg, argx -> argx.is(Items.GOLDEN_CARROT));
         if (i2 != -1) {
            this.foodMoves++;
            this.containerClick(arg, i2, 0, ClickType.QUICK_MOVE);
            this.nextClickMillis = l + this.clickDelayMillis(1.0, 1.4);
            return;
         }
      }

      if (i < this.targetFoodStacks && this.foodMoves < 6) {
         this.foodMoves++;
         this.movePlan = ContainerLootTask.plan(arg, this.getPlayer().getInventory(), argx -> argx.is(Items.GOLDEN_CARROT), this.targetFoodStacks - i, this.random, l);
         if (this.movePlan == null) {
            this.containerFinished = true;
            this.scheduleClose(l);
         }
      } else {
         this.containerFinished = true;
         this.scheduleClose(l);
      }
   }

   private boolean stashCarried(AbstractContainerMenu arg, long l) {
      ItemStack stack = arg.getCarried();
      if (!stack.isEmpty() && this.carriedRetries < 8) {
         boolean flag = this.containerTask == ContainerTask.DUMP
            || this.containerTask == ContainerTask.FOOD && stack.is(Items.GOLDEN_CARROT)
            || this.containerTask == ContainerTask.INVIS && this.isPotionOf(stack, true)
            || this.containerTask == ContainerTask.SPEED && this.isPotionOf(stack, false);
         int i = flag ? ContainerLootTask.stashSlot(arg, this.getPlayer().getInventory(), stack, -1) : this.findStashSlot(arg, stack);
         if (i == -1) {
            i = flag ? this.findStashSlot(arg, stack) : ContainerLootTask.stashSlot(arg, this.getPlayer().getInventory(), stack, -1);
         }

         if (i == -1) {
            return false;
         } else {
            this.carriedRetries++;
            this.containerClick(arg, i, 0, ClickType.PICKUP);
            this.nextClickMillis = l + ContainerLootTask.settleDelay(this.random);
            return true;
         }
      } else {
         return false;
      }
   }

   private int findStashSlot(AbstractContainerMenu arg, ItemStack arg2) {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = -1;

      for (int i2 = 0; i2 < arg.slots.size(); i2++) {
         Slot slot = (Slot)arg.slots.get(i2);
         if (slot.container == playerInventory && slot.getContainerSlot() < 36) {
            if (!slot.hasItem()) {
               if (i == -1) {
                  i = i2;
               }
            } else if (ItemStack.isSameItemSameComponents(slot.getItem(), arg2) && slot.getItem().getCount() < slot.getItem().getMaxStackSize()) {
               return i2;
            }
         }
      }

      return i;
   }

   private int largestHotbarSlot(AbstractContainerMenu arg, Predicate<ItemStack> predicate) {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = -1;
      int i2 = 0;

      for (int i3 = 0; i3 < arg.slots.size(); i3++) {
         Slot slot = (Slot)arg.slots.get(i3);
         if (slot.container == playerInventory
            && slot.getContainerSlot() < 36
            && slot.hasItem()
            && predicate.test(slot.getItem())
            && slot.getItem().getCount() > i2) {
            i2 = slot.getItem().getCount();
            i = i3;
         }
      }

      return i;
   }

   private void potionStep(AbstractContainerMenu arg, long l, boolean bl) {
      int i = this.potionCount(bl);
      if (i != 1 && this.foodMoves <= 4) {
         if (i > 1) {
            for (int i2 = 0; i2 < arg.slots.size(); i2++) {
               Slot slot = (Slot)arg.slots.get(i2);
               if (slot.container == this.getPlayer().getInventory() && this.isPotionOf(slot.getItem(), bl)) {
                  this.containerClick(arg, i2, 0, ClickType.QUICK_MOVE);
                  this.nextClickMillis = l + this.clickDelayMillis(1.0, 1.4);
                  return;
               }
            }

            this.foodMoves++;
         } else {
            this.foodMoves++;
            this.movePlan = ContainerLootTask.plan(arg, this.getPlayer().getInventory(), argx -> this.isPotionOf(argx, bl), 1, this.random, l);
            if (this.movePlan == null) {
               this.containerFinished = true;
               this.scheduleClose(l);
            }
         }
      } else {
         this.containerFinished = true;
         this.scheduleClose(l);
      }
   }

   private Slot nearestUsableSlot(AbstractContainerMenu arg, int i, boolean bl) {
      Slot slot = null;
      double d = Double.MAX_VALUE;

      for (int i2 = 0; i2 < arg.slots.size(); i2++) {
         if (i2 != i && (bl ? this.canLootSlot(arg, i2) : this.canDumpSlot(arg, i2))) {
            Slot slot2 = (Slot)arg.slots.get(i2);
            double d2 = Math.hypot(slot2.x + 8.0 - this.cursorX, slot2.y + 8.0 - this.cursorY);
            if (d2 < d) {
               d = d2;
               slot = slot2;
            }
         }
      }

      return slot;
   }

   private boolean canLootSlot(AbstractContainerMenu arg, int i) {
      if (i >= 0 && i < arg.slots.size() && !this.skippedSlots.contains(i)) {
         Slot slot = (Slot)arg.slots.get(i);
         Inventory playerInventory = this.getPlayer().getInventory();
         if (slot.container != playerInventory && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            return !this.isTrashItem(stack) && slot.mayPickup(this.getPlayer()) && hasRoomFor(playerInventory, stack);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean canDumpSlot(AbstractContainerMenu arg, int i) {
      if (i >= 0 && i < arg.slots.size() && !this.skippedSlots.contains(i)) {
         Slot slot = (Slot)arg.slots.get(i);
         if (slot.container == this.getPlayer().getInventory() && slot.hasItem() && slot.getContainerSlot() < 36) {
            ItemStack stack = slot.getItem();
            return !this.isDumpable(stack) && !this.isJunkItem(stack);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean hasUnlootableItems(AbstractContainerMenu arg) {
      Inventory playerInventory = this.getPlayer().getInventory();

      for (Slot slot : arg.slots) {
         if (slot.container != playerInventory && slot.hasItem() && !this.isTrashItem(slot.getItem()) && !hasRoomFor(playerInventory, slot.getItem())) {
            return true;
         }
      }

      return false;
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

   private void scheduleClose(long l) {
      this.closingContainer = true;
      this.nextClickMillis = l + Math.round(Mth.clamp(160.0 * Math.exp(this.random.nextGaussian() * 0.25), 90.0, 400.0));
   }

   private void finishContainer() {
      ContainerTask nwg2 = this.containerTask;
      BlockPos pos = this.containerPos;
      boolean flag = this.containerFinished;
      this.clearContainerState();
      this.lastUseMillis = System.currentTimeMillis();
      this.useMissCount = 0;
      if (nwg2 == ContainerTask.LOOT) {
         this.afterChestLooted(pos);
      } else if (nwg2 != ContainerTask.NONE) {
         if (!flag && ++this.restockRetries < 3) {
            this.restockPos = null;
         } else {
            this.restockRetries = 0;
            switch (nwg2) {
               case DUMP:
                  this.dumped = true;
                  break;
               case FOOD:
                  this.fed = true;
                  break;
               case INVIS:
                  this.invisDone = true;
                  break;
               case SPEED:
                  this.speedDone = true;
            }

            this.restockPos = null;
         }
      }
   }

   private void clearContainerState() {
      this.containerTask = ContainerTask.NONE;
      this.containerId = -1;
      this.containerPos = null;
      this.closingContainer = false;
      this.containerFinished = false;
      this.nextSlot = -1;
      this.slotClickCounts.clear();
      this.skippedSlots.clear();
      this.movePlan = null;
      this.carriedRetries = 0;
   }

   private void afterChestLooted(BlockPos arg) {
      long l = System.currentTimeMillis();
      if (arg != null) {
         this.lootedChests.put(arg, l);
         if (this.getWorld() != null && this.driver == null) {
            ChestLooter.markFromOutside(this.getWorld(), arg, this.chestEmpty);
         }
      }

      if (this.takenStacks > 0) {
         this.tripChests++;
         this.totalChests++;
         this.emptyTrips = 0;
         if (this.townAnchorPos != null) {
            String text = AnarchySlotRegistry.key(this.currentLootAnarchy());
            this.townChests.put(text, this.townAnchorPos);
            this.townDimensions.put(text, this.dimensionId());
         }
      }

      this.sortPending = true;
      this.resetWaitTarget();
      this.botPath = null;
      this.botPathIndex = 0;
      if (this.chestEmpty || this.freeSlotCount() < 2) {
         this.startSaveTrip("Инвентарь полон - на сейв");
      } else if (this.tripChests >= this.maxChestsSetting.get()) {
         this.startSaveTrip("Сундуки собраны - на сейв");
      } else {
         this.setState(WardenPhase.EXPLORING);
         this.chestScanCooldown = 0;
      }
   }

   private long clickDelayMillis(double d, double e) {
      double d2 = this.lootDelaySetting.get() * e;
      double d3 = d2 * Math.exp(this.random.nextGaussian() * 0.22) + d2 * 0.32 * (Math.log(1.0 + d) / Math.log(2.0));
      if (this.random.nextDouble() < 0.04) {
         d3 += d2 * (1.0 + this.random.nextDouble() * 1.6);
      }

      return Math.round(Mth.clamp(d3, d2 * 0.6, d2 * 5.0));
   }

   private void maintainInventory(long l) {
      if (!this.dropTick()) {
         if (!this.inventoryJobActive && this.containerTask == ContainerTask.NONE && this.mc.screen == null) {
            if (this.state != WardenPhase.ESCAPING
               && this.state != WardenPhase.BOOT
               && this.state != WardenPhase.CHECK_PVP_COOLDOWN
               && this.state != WardenPhase.TELEPORT_TO_SAVE
               && this.state != WardenPhase.WARPING_TO_SAVE_BASE
               && this.state != WardenPhase.TELEPORT_TO_LOOT
               && this.state != WardenPhase.WARPING_TO_LOOT_BASE) {
               if (this.dropCooldown <= 0 && this.canDropJunk()) {
                  int i = this.nearestJunkHotbarSlot();
                  if (i != -1) {
                     if (this.junkDropHeat > 10.0F) {
                        this.dropCooldown = 200 + this.random.nextInt(200);
                        return;
                     }

                     this.selectDropSlot(i);
                     return;
                  }
               }

               if (this.invCooldown <= 0 && this.drinkCooldown <= 60) {
                  Inventory playerInventory = this.getPlayer().getInventory();
                  boolean flag = this.inDroppableState();
                  int i2 = 0;
                  int i3 = 0;
                  int i4 = 0;
                  int i5 = 0;

                  for (int i6 = 9; i6 < 36; i6++) {
                     ItemStack stack = playerInventory.getItem(i6);
                     if (stack.isEmpty()) {
                        i3++;
                     } else if (flag && this.isJunkItem(stack)) {
                        i2++;
                     }
                  }

                  for (int i7 = 0; i7 < 9; i7++) {
                     ItemStack stack2 = playerInventory.getItem(i7);
                     if (stack2.isEmpty()) {
                        i5++;
                     } else if (!this.isJunkItem(stack2) && !this.isKeepItem(stack2)) {
                        i4++;
                     }
                  }

                  boolean flag3 = this.needsPotionSwap();
                  boolean flag4 = flag3 || i2 > 0 && (i3 <= 3 || i2 >= 5 || this.sortPending) || i4 > 0 && i3 > 0 && (this.sortPending || i5 < 2);
                  if (!flag4) {
                     this.sortPending = false;
                  } else {
                     boolean flag2 = !this.hasPath() || this.sortPending;
                     if (flag3 || flag2 || i3 <= 1 || i5 < 1) {
                        this.startInventoryJob(l);
                        this.sortPending = false;
                     }
                  }
               }
            }
         }
      }
   }

   private boolean needsPotionSwap() {
      return this.state != WardenPhase.RESTOCK && this.state != WardenPhase.WARPING_TO_SAVE_BASE && this.state != WardenPhase.TELEPORT_TO_SAVE ? this.planPotionSwap() != null : false;
   }

   private void startInventoryJob(long l) {
      if (!this.inventoryJobActive) {
         this.clearDropState();
         this.inventoryJobActive = true;
         this.inventoryFinishing = false;
         this.invClickCount = 0;
         this.lastInvClickSlot = -1;
         this.invJobStartTick = this.tickCount;
         this.invJobStartMillis = l;
         this.nextInvClickMillis = l + Math.round(Mth.clamp(190.0 * Math.exp(this.random.nextGaussian() * 0.25), 120.0, 420.0));
         this.silenceMovement();
      }
   }

   private void inventoryJobTick(long l) {
      if (this.inventoryJobActive) {
         if (this.getPlayer() == null || this.mc.screen != null || this.state == WardenPhase.ESCAPING || l - this.invJobStartMillis > 9000L) {
            this.finishInventoryJob();
         } else if (l >= this.nextInvClickMillis && this.tickCount - this.invJobStartTick >= 1 && this.isMovementSilent()) {
            if (this.inventoryFinishing) {
               this.finishInventoryJob();
            } else {
               InventoryClickPlan nwj2 = this.nextInvClick();
               if (nwj2 == null) {
                  this.inventoryFinishing = true;
                  this.nextInvClickMillis = l + (this.invClickCount == 0 ? 40L + this.random.nextInt(60) : this.invFinishDelay());
               } else {
                  this.inventoryClick(nwj2.slot(), nwj2.button(), nwj2.type());
                  if (nwj2.type() == ClickType.THROW) {
                     this.lastDropTick = this.tickCount;
                  }

                  this.lastInvClickSlot = nwj2.cursor();
                  this.invClickCount++;
                  InventoryClickPlan nwj3 = this.nextInvClick();
                  if (nwj3 == null) {
                     this.inventoryFinishing = true;
                     this.nextInvClickMillis = l + this.invFinishDelay();
                  } else {
                     this.nextInvClickMillis = l + this.invClickDelay(slotDistance(nwj2.cursor(), nwj3.cursor()));
                  }
               }
            }
         }
      }
   }

   private void finishInventoryJob() {
      if (this.inventoryJobActive) {
         boolean flag = this.invClickCount == 0;
         this.inventoryJobActive = false;
         this.inventoryFinishing = false;
         this.closeInventoryScreen();
         this.syncHumanKeys();
         this.invCooldown = flag ? 40 : 10 + this.random.nextInt(20);
      }
   }

   private InventoryClickPlan nextInvClick() {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = this.lastInvClickSlot != -1 ? this.lastInvClickSlot : 13;
      int i2 = -1;
      double d = Double.MAX_VALUE;
      boolean flag = this.inDroppableState();

      for (int i3 = 0; i3 < 36; i3++) {
         if (flag && this.isJunkItem(playerInventory.getItem(i3))) {
            double d2 = slotDistance(i, i3);
            if (d2 < d) {
               d = d2;
               i2 = i3;
            }
         }
      }

      if (i2 != -1) {
         return new InventoryClickPlan(i2, 1, ClickType.THROW, i2);
      } else {
         InventoryClickPlan nwj2 = this.planPotionSwap();
         if (nwj2 != null) {
            return nwj2;
         } else {
            for (int i5 = 0; i5 < 9; i5++) {
               ItemStack stack = playerInventory.getItem(i5);
               if (!stack.isEmpty() && !this.isKeepItem(stack)) {
                  int i4 = this.nearestEmptyInvSlot(i);
                  if (i4 == -1) {
                     return null;
                  }

                  return new InventoryClickPlan(i4, i5, ClickType.SWAP, i4);
               }
            }

            return null;
         }
      }
   }

   private InventoryClickPlan planPotionSwap() {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = -1;
      if (this.hotbarIndexOf(arg -> this.isPotionOf(arg, true)) == -1) {
         i = this.inventoryIndexOf(arg -> this.isPotionOf(arg, true));
      }

      if (i == -1 && this.takeSpeedSetting.get() && this.hotbarIndexOf(arg -> this.isPotionOf(arg, false)) == -1) {
         i = this.inventoryIndexOf(arg -> this.isPotionOf(arg, false));
      }

      if (i == -1 && this.hotbarIndexOf(arg -> arg.is(Items.GOLDEN_CARROT)) == -1) {
         i = this.inventoryIndexOf(arg -> arg.is(Items.GOLDEN_CARROT));
      }

      if (i == -1) {
         return null;
      } else {
         int i2 = -1;

         for (int i3 = 0; i3 < 9 && i2 == -1; i3++) {
            if (playerInventory.getItem(i3).isEmpty()) {
               i2 = i3;
            }
         }

         for (int i4 = 0; i4 < 9 && i2 == -1; i4++) {
            if (!this.isKeepItem(playerInventory.getItem(i4))) {
               i2 = i4;
            }
         }

         return i2 == -1 ? null : new InventoryClickPlan(i, i2, ClickType.SWAP, i);
      }
   }

   private int nearestEmptyInvSlot(int i) {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i2 = -1;
      double d = Double.MAX_VALUE;

      for (int i3 = 9; i3 < 36; i3++) {
         if (playerInventory.getItem(i3).isEmpty()) {
            double d2 = slotDistance(i, i3);
            if (d2 < d) {
               d = d2;
               i2 = i3;
            }
         }
      }

      return i2;
   }

   private static double slotDistance(int i, int j) {
      double d = i < 9 ? 3.25 : (i - 9) / 9;
      double d2 = i < 9 ? i : (i - 9) % 9;
      double d3 = j < 9 ? 3.25 : (j - 9) / 9;
      double d4 = j < 9 ? j : (j - 9) % 9;
      return Math.hypot(d - d3, d2 - d4);
   }

   private long invClickDelay(double d) {
      double d2 = 95.0 * Math.exp(this.random.nextGaussian() * 0.25) + 28.0 * (Math.log(1.0 + d) / Math.log(2.0));
      if (this.random.nextDouble() < 0.04) {
         d2 += 120.0 + this.random.nextDouble() * 180.0;
      }

      return Math.round(Mth.clamp(d2, 55.0, 520.0));
   }

   private long invFinishDelay() {
      return Math.round(Mth.clamp(150.0 * Math.exp(this.random.nextGaussian() * 0.3), 80.0, 420.0));
   }

   private void inventoryClick(int i, int j, ClickType arg) {
      if (this.getInteractionManager() != null && this.getPlayer() != null) {
         int i2 = i < 9 ? i + 36 : i;
         this.getInteractionManager().handleInventoryMouseClick(this.getPlayer().inventoryMenu.containerId, i2, j, arg, this.getPlayer());
         if (this.mc.screen == null) {
            this.inventoryScreenOpen = true;
         }
      }
   }

   private void closeInventoryScreen() {
      if (this.inventoryScreenOpen) {
         this.inventoryScreenOpen = false;
         if (this.mc.screen == null && this.getPlayer() != null && this.getNetworkHandler() != null) {
            this.getNetworkHandler().send(new ServerboundContainerClosePacket(this.getPlayer().inventoryMenu.containerId));
         }
      }
   }

   private boolean canDropJunk() {
      return this.mc.screen == null
         && !this.inventoryScreenOpen
         && !this.inventoryJobActive
         && this.containerTask == ContainerTask.NONE
         && !this.mc.options.keyAttack.isDown()
         && !this.mc.options.keyUse.isDown()
         && !this.getPlayer().isUsingItem()
         && !this.getPlayer().isSpectator()
         && this.state != WardenPhase.ESCAPING
         && this.tickCount - this.lastUseTick > 10
         && !this.chestVisible
         && !this.shouldApproachChest(System.currentTimeMillis())
         && this.inDroppableState();
   }

   private boolean inDroppableState() {
      return this.junkCooldown <= 0 && this.tickCount - this.lastPvpTick >= 40 && this.hasPath()
         ? this.state == WardenPhase.EXPLORING || this.state == WardenPhase.RESTOCK || this.state == WardenPhase.WAITING_FOR_CHEST && !this.atStandPos()
         : false;
   }

   private int nearestJunkHotbarSlot() {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = playerInventory.getSelectedSlot();
      int i2 = -1;

      for (int i3 = 0; i3 < 9; i3++) {
         if (this.isJunkItem(playerInventory.getItem(i3)) && (i2 == -1 || Math.abs(i3 - i) < Math.abs(i2 - i))) {
            i2 = i3;
         }
      }

      return i2;
   }

   private void selectDropSlot(int i) {
      this.clearDropState();
      this.dropSlot = i;
      boolean flag = this.getPlayer().getInventory().getSelectedSlot() == i;
      float f = this.random.nextFloat();
      this.dropPauseTicks = flag ? 0 : (f < 0.2F ? 0 : (f < 0.6F ? 1 : (f < 0.9F ? 2 : 3)));
      this.getPlayer().getInventory().setSelectedSlot(i);
   }

   private void clearDropState() {
      this.dropSlot = -1;
      this.dropPauseTicks = 0;
      this.dropPending = false;
      this.dropConfirmTicks = 0;
      this.dropResult = 0;
   }

   private boolean dropTick() {
      if (this.dropSlot == -1) {
         return false;
      } else if (this.dropPending) {
         if (this.dropResult == 0 && ++this.dropConfirmTicks <= 3) {
            return true;
         } else {
            boolean flag = this.dropResult > 0;
            this.clearDropState();
            if (flag) {
               this.junkDropHeat++;
               this.dropCooldown = this.random.nextInt(3);
               this.lastDropTick = this.tickCount;
            } else {
               this.dropCooldown = 8 + this.random.nextInt(12);
            }

            return false;
         }
      } else {
         Inventory playerInventory = this.getPlayer().getInventory();
         if (this.canDropJunk() && this.isJunkItem(playerInventory.getItem(this.dropSlot)) && playerInventory.getSelectedSlot() == this.dropSlot) {
            if (this.dropPauseTicks-- > 0) {
               return true;
            } else {
               int i = this.dropSlot;
               int i2 = ++this.dropAttempt;
               this.dropPending = true;
               this.dropConfirmTicks = 0;
               this.dropResult = 0;
               CrosshairOverride.later(() -> {
                  boolean var3x = this.performDrop(i, i2);
                  if (i2 == this.dropAttempt) {
                     this.dropResult = var3x ? 1 : -1;
                  }
               });
               return true;
            }
         } else {
            this.clearDropState();
            this.dropCooldown = 6 + this.random.nextInt(10);
            return false;
         }
      }
   }

   private boolean performDrop(int i, int j) {
      LocalPlayer player = this.mc.player;
      if (j == this.dropAttempt && this.dropPending && player != null && this.mc.screen == null && !player.isSpectator() && player.getInventory().getSelectedSlot() == i) {
         ItemStack stack = player.getMainHandItem();
         if (!this.isJunkItem(stack)) {
            return false;
         } else if (!player.drop(stack.getCount() > 1)) {
            return false;
         } else {
            player.swing(InteractionHand.MAIN_HAND);
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean drinkPotionsTick() {
      boolean flag = this.state == WardenPhase.WARPING_TO_LOOT_BASE && this.commandSent && (this.teleportCountdown() > 0 || this.farFromFirstCommand());
      boolean flag2 = this.state == WardenPhase.EXPLORING || this.state == WardenPhase.WAITING_FOR_CHEST || this.state == WardenPhase.CHECK_PVP_COOLDOWN;
      if ((flag || flag2) && this.drinkCooldown <= 0 && !this.shouldApproachChest(System.currentTimeMillis())) {
         int i = flag ? 2400 : 600;
         boolean flag3 = this.needsPotion(true, i);
         boolean flag4 = this.takeSpeedSetting.get() && this.needsPotion(false, i);
         if (flag3 || flag4) {
            int i2 = this.hotbarIndexOf(arg -> this.isPotionOf(arg, flag3));
            if (i2 == -1) {
               if (this.invCooldown > 0) {
                  return false;
               }

               this.startInventoryJob(System.currentTimeMillis());
               BotWalkQueries.resetKeys();
               this.holdLook();
               return true;
            }

            if (this.eatPhase != 0) {
               this.stopEating();
            }

            BotWalkQueries.resetKeys();
            this.holdLook();
            if (this.getPlayer().getInventory().getSelectedSlot() != i2) {
               this.getPlayer().getInventory().setSelectedSlot(i2);
               this.releaseUseKey();
               this.drinkTicks = 0;
               this.drinking = true;
               return true;
            }

            this.drinking = true;
            this.drinkTicks++;
            if (this.getPlayer().getInventory().getItem(i2).is(Items.POTION) || this.aimToPitch(86.0F) && !(this.currentPitch < 78.0F)) {
               this.potionIndex = flag3 ? 0 : 1;
               this.potionUseTick = this.tickCount;
               this.startEating(true);
               if (!this.getPlayer().isUsingItem() && this.drinkTicks % 5 == 0) {
                  CrosshairOverride.later(() -> {
                     if (this.mc.player != null && this.mc.gameMode != null && !this.mc.player.isUsingItem()) {
                        this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
                     }
                  });
               }

               if (this.drinkTicks > 100) {
                  this.releaseUseKey();
                  this.drinkTicks = 0;
                  this.drinkCooldown = 100;
                  int i3 = flag3 ? 0 : 1;
                  if (++this.potionFailCount[i3] >= 3) {
                     this.disablePotion(i3);
                  }
               }

               return true;
            }

            this.releaseUseKey();
            if (this.drinkTicks > 100) {
               this.drinkTicks = 0;
               this.drinkCooldown = 100;
            }

            return true;
         }
      }

      if (this.drinking) {
         this.drinking = false;
         this.drinkTicks = 0;
         this.potionIndex = -1;
         this.releaseUseKey();
         if (!this.isJunkItem(this.getPlayer().getMainHandItem())) {
            this.selectFreeHotbarSlot();
         }
      }

      return false;
   }

   private boolean needsPotion(boolean bl, int i) {
      int i2 = bl ? 0 : 1;
      if (!this.potionDisabled[i2] && this.potionWaitTicks[i2] <= 0 && this.potionCount(bl) != 0) {
         int i3 = this.achievedDuration[i2] > 0 ? Math.min(i, this.achievedDuration[i2] * 3 / 4) : i;
         return this.potionDuration(bl) < i3;
      } else {
         return false;
      }
   }

   private void trackPotionEffects() {
      for (int i = 0; i < 2; i++) {
         boolean flag = i == 0;
         int i2 = this.potionCount(flag);
         int i3 = this.potionDuration(flag);
         if (this.potionStockCounts[i] >= 0 && i2 < this.potionStockCounts[i] && this.potionIndex == i && this.tickCount - this.potionUseTick <= 3) {
            this.potionWaitTicks[i] = 60;
            this.durationAtUse[i] = i3;
            this.potionFailCount[i] = 0;
         }

         this.potionStockCounts[i] = i2;
         if (this.potionWaitTicks[i] > 0) {
            if (i3 > this.durationAtUse[i]) {
               this.potionWaitTicks[i] = 0;
               this.achievedDuration[i] = i3;
            } else if (--this.potionWaitTicks[i] == 0) {
               this.disablePotion(i);
            }
         }
      }
   }

   private void disablePotion(int i) {
      if (!this.potionDisabled[i]) {
         this.potionDisabled[i] = true;
         this.notifyUser(
            i == 0
               ? Localization.s(
                  "The invisibility potion gave no effect - no more of them this trip",
                  "Зелье невидимости не дало эффекта - больше не пью в этом заходе"
               )
               : Localization.s(
                  "The speed potion gave no effect - no more of them this trip",
                  "Зелье скорости не дало эффекта - больше не пью в этом заходе"
               ),
            false
         );
      }
   }

   private int potionDuration(boolean bl) {
      MobEffectInstance statusEffectInstance = this.getPlayer().getEffect(bl ? MobEffects.INVISIBILITY : MobEffects.SPEED);
      return statusEffectInstance == null ? 0 : (statusEffectInstance.isInfiniteDuration() ? Integer.MAX_VALUE : statusEffectInstance.getDuration());
   }

   private boolean eatTick() {
      boolean flag = this.getPlayer().getFoodData().getFoodLevel() < 14;
      int i = this.hotbarIndexOf(arg -> arg.is(Items.GOLDEN_CARROT));
      boolean flag2 = this.hasPath();
      if (this.eatPhase == 0) {
         if (!flag || i == -1) {
            if (this.mc.options.keyUse.isDown() && !this.usingKey) {
               this.releaseUseKey();
               if (this.getPlayer().getMainHandItem().is(Items.GOLDEN_CARROT)) {
                  this.selectFreeHotbarSlot();
               }
            }

            return false;
         }

         this.savedPitch = this.rotation.intentPitch();
         this.eatPhase = flag2 ? 2 : 1;
         this.eatTicks = 0;
      }

      if (this.eatPhase != 3 && (!flag || i == -1)) {
         this.releaseUseKey();
         this.eatPhase = flag2 ? 0 : 3;
         if (this.eatPhase == 0) {
            this.selectFreeHotbarSlot();
            return false;
         }
      }

      switch (this.eatPhase) {
         case 1:
            this.releaseUseKey();
            if (flag2 || this.aimToPitch(-55.0F)) {
               this.eatPhase = 2;
               this.eatTicks = 0;
            }
            break;
         case 2:
            if (!flag2) {
               this.aimToPitch(-55.0F);
            }

            this.getPlayer().getInventory().setSelectedSlot(i);
            this.startEating(!flag2);
            if (++this.eatTicks > 200) {
               this.releaseUseKey();
               this.eatPhase = 3;
            }
            break;
         case 3:
            this.releaseUseKey();
            if (flag2 || this.aimToPitch(this.savedPitch)) {
               this.eatPhase = 0;
               this.selectFreeHotbarSlot();
               return false;
            }
      }

      return true;
   }

   private boolean aimToPitch(float f) {
      this.aimAt(this.aimActive ? this.aimYaw : this.rotation.intentYaw(), f);
      return Math.abs(this.rotation.intentPitch() - f) <= 0.75F;
   }

   private void holdWhileEating() {
      if (this.hasPath()) {
         this.followPathTick();
         RouteWalker.setSprint(this.mc.options, false);
         this.mc.options.keyJump.setDown(false);
      } else {
         BotWalkQueries.resetKeys();
         this.holdLook();
      }
   }

   private void stopEating() {
      this.releaseUseKey();
      this.eatPhase = 0;
      this.eatTicks = 0;
   }

   private void startEating(boolean bl) {
      this.mc.options.keyShift.setDown(bl);
      this.mc.options.keyUse.setDown(true);
      CrosshairOverride.miss();
   }

   private void releaseUseKey() {
      if (this.mc.options != null) {
         this.mc.options.keyUse.setDown(false);
         this.mc.options.keyShift.setDown(false);
      }
   }

   private boolean isConsumable(ItemStack arg) {
      return !arg.isEmpty() && (arg.is(Items.GOLDEN_CARROT) || this.isPotionOf(arg, true) || this.isPotionOf(arg, false));
   }

   private void selectFreeHotbarSlot() {
      Inventory playerInventory = this.getPlayer().getInventory();

      for (int i = 0; i < 9; i++) {
         if (playerInventory.getItem(i).isEmpty()) {
            playerInventory.setSelectedSlot(i);
            return;
         }
      }

      for (int i2 = 0; i2 < 9; i2++) {
         if (!this.isConsumable(playerInventory.getItem(i2))) {
            playerInventory.setSelectedSlot(i2);
            return;
         }
      }
   }

   private void restockTick(long l) {
      this.drinking = false;
      if (!this.invisDone && this.potionCount(true) == 1) {
         this.invisDone = true;
      }

      if (this.takeSpeedSetting.get()) {
         if (!this.speedDone && this.potionCount(false) == 1) {
            this.speedDone = true;
         }
      } else {
         this.speedDone = true;
      }

      if (!this.fed && this.itemCount(Items.GOLDEN_CARROT) == this.targetFoodStacks) {
         this.fed = true;
      }

      if (this.dumped && this.fed && this.invisDone && this.speedDone) {
         if (this.potionCount(true) != 0 || this.potionDuration(true) >= 2400 && this.findSignPos("инвиз", "невидим") == null) {
            this.waitingForInvis = false;
            if (this.stopIfFailed()) {
               BotWalkQueries.resetKeys();
               this.lookIdle();
            } else {
               this.setState(WardenPhase.TELEPORT_TO_LOOT);
            }
         } else {
            if (!this.waitingForInvis) {
               this.waitingForInvis = true;
               this.notifyUser("Нет невидимости на базе - ждём", false);
            }

            this.invisDone = false;
            this.restockCooldown = 600;
         }
      } else {
         if (this.restockPos != null && this.tickCount - this.restockStartTick > 400) {
            this.restockPos = null;
            this.botPath = null;
            this.restockCooldown = 40;
            this.markRestockFailed();
         }

         if (this.restockPos == null) {
            if (this.restockCooldown > 0) {
               BotWalkQueries.resetKeys();
               this.lookIdle();
            } else {
               ContainerTask nwg2 = !this.dumped ? ContainerTask.DUMP : this.nextRestockKind();

               BlockPos pos = switch (nwg2) {
                  case DUMP -> this.findSignPos("сброс");
                  case FOOD -> this.findSignPos("еда");
                  case INVIS -> this.findSignPos("инвиз", "невидим");
                  default -> this.findSignPos("скорост");
               };
               if (pos == null) {
                  this.restockCooldown = 10;
                  if (nwg2 != ContainerTask.DUMP && this.findSignPos("сброс") != null) {
                     switch (nwg2) {
                        case FOOD:
                           this.fed = true;
                           break;
                        case INVIS:
                           this.invisDone = true;
                           break;
                        default:
                           this.speedDone = true;
                     }
                  }

                  BotWalkQueries.resetKeys();
                  this.lookIdle();
               } else {
                  this.restockPos = pos;
                  this.restockKind = nwg2;
                  this.restockStartTick = this.tickCount;
                  this.useMissCount = 0;
                  this.openAttempts = 0;
                  this.rollClickOffsets();
                  this.ensurePath(pos, true);
               }
            }
         } else {
            if (!this.isAtRestockChest(this.restockPos)) {
               if (!this.hasPath()) {
                  this.ensurePath(this.restockPos, false);
               }

               if (this.hasPath()) {
                  this.followPathTick();
                  return;
               }
            }

            this.botPath = null;
            BotWalkQueries.resetKeys();
            Vec3 vec = this.visibleChestPoint(this.restockPos);
            if (vec == null) {
               if (this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(this.restockPos)) > 16.0) {
                  this.ensurePath(this.restockPos, false);
               }

               vec = Vec3.atCenterOf(this.restockPos);
            }

            this.aimAtChest(this.restockPos, vec);
            this.openChestTick(this.restockPos, this.restockKind, l);
            if (this.openAttempts > 6) {
               this.openAttempts = 0;
               this.restockPos = null;
               this.restockCooldown = 40;
               this.markRestockFailed();
            }
         }
      }
   }

   private ContainerTask nextRestockKind() {
      for (ContainerTask nwg2 : this.restockOrder) {
         if (nwg2 == ContainerTask.FOOD && !this.fed) {
            return nwg2;
         }

         if (nwg2 == ContainerTask.INVIS && !this.invisDone) {
            return nwg2;
         }

         if (nwg2 == ContainerTask.SPEED && !this.speedDone) {
            return nwg2;
         }
      }

      return ContainerTask.SPEED;
   }

   private void shuffleRestockOrder() {
      Collections.shuffle(this.restockOrder, this.random);
      this.targetFoodStacks = 3;
      this.idlePitch = 4.0F + this.random.nextFloat() * 14.0F;
   }

   private void markRestockFailed() {
      if (++this.restockRetries >= 3) {
         this.restockRetries = 0;
         switch (this.restockKind) {
            case DUMP:
               this.dumped = true;
               break;
            case FOOD:
               this.fed = true;
               break;
            case INVIS:
               this.invisDone = true;
               break;
            case SPEED:
               this.speedDone = true;
         }
      }
   }

   private boolean isAtRestockChest(BlockPos arg) {
      return this.getPlayer().onGround() && this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(arg)) <= 12.0 && this.visibleChestPoint(arg) != null;
   }

   private BlockPos findSignPos(String... strings) {
      return this.getWorld() != null && this.getPlayer() != null ? SignChestFinder.find(this.mc, this.getPlayer().blockPosition(), strings) : null;
   }

   private boolean isChest(BlockPos arg) {
      return this.getWorld() != null && this.getWorld().getBlockState(arg).getBlock() instanceof ChestBlock;
   }

   private String currentLootAnarchy() {
      String text = this.lootAnarchySetting.get();
      String[] texts = text == null ? new String[0] : text.trim().split("[,\\s]+");
      if (texts.length != 0 && !texts[0].isEmpty()) {
         if (this.anarchyIndex >= texts.length) {
            this.anarchyIndex = 0;
         }

         return texts[this.anarchyIndex];
      } else {
         return "an239";
      }
   }

   private static String orDefault(String string, String string2) {
      String text = string == null ? "" : string.trim();

      while (text.startsWith("/")) {
         text = text.substring(1).trim();
      }

      return text.isEmpty() ? string2 : text;
   }

   private String teleportCommand() {
      if ("Warp".equals(this.teleportModeSetting.get())) {
         String text = orDefault(this.warpNameSetting.get(), "warden");
         if (text.toLowerCase().startsWith("warp ")) {
            text = text.substring(5).trim();
         }

         return "warp " + (text.isEmpty() ? "warden" : text);
      } else {
         return this.homeCommand();
      }
   }

   private String homeCommand() {
      String text = orDefault(this.homeNameSetting.get(), "warden");
      if (text.toLowerCase().startsWith("home ")) {
         text = text.substring(5).trim();
      }

      return "home " + (text.isEmpty() ? "warden" : text);
   }

   private void resetWarpState() {
      this.warpTicks = 0;
      this.commandSent = false;
      this.oav = false;
      this.warpRetries = 0;
      this.commandSentPos = null;
      this.commandSentTicks = 0;
      this.arrivalWaitTicks = 0;
      this.warpExtraDelay = this.random.nextInt(25);
      this.botPath = null;
      this.botPathIndex = 0;
      this.resetWaitTarget();
      this.targetChestPos = null;
      this.clearWardenTimers();
      this.preTeleportWorld = this.getWorld();
      this.preTeleportPlayer = this.getPlayer();
      this.preTeleportPos = this.getPlayer() == null ? null : this.getPlayer().position();
      this.teleportTick = -1;
      this.alreadyConnected = false;
      this.teleportDetected = false;
      this.firstCommandPos = null;
      this.firstCommandWorld = null;
   }

   private String[] lootAnarchyList() {
      String text = this.lootAnarchySetting.get();
      String[] texts = text == null ? new String[0] : text.trim().split("[,\\s]+");
      return texts.length != 0 && !texts[0].isEmpty() ? texts : new String[]{"an239"};
   }

   private void teleportToLoot() {
      BotWalkQueries.resetKeys();
      String[] texts = this.lootAnarchyList();

      for (int i = 0; i < texts.length; i++) {
         int i2 = (this.anarchyIndex + i) % texts.length;
         if (AnarchySlotRegistry.hasRoom(texts[i2], this.botOwner())) {
            this.anarchyIndex = i2;
            break;
         }
      }

      String text = orDefault(this.currentLootAnarchy(), "an239");
      if (!AnarchySlotRegistry.enter(this.botOwner(), text)) {
         this.setQueueNote("Все анки лута заняты - ждём очереди", false);
      } else {
         this.queueNote = "";
         this.getNetworkHandler().sendCommand(text);
         this.resetWarpState();
         this.totalTrips++;
         this.tripChests = 0;
         this.lootedChests.clear();
         this.deferredChests.clear();
         this.skippedChests.clear();
         this.chestBlacklist.clear();
         this.setState(WardenPhase.WARPING_TO_LOOT_BASE);
      }
   }

   private void setQueueNote(String string, boolean bl) {
      int i = AnarchySlotRegistry.position(this.botOwner());
      this.queueNote = Localization.t(string)
         + (
            i > 0
               ? Localization.s(" (#" + i + ")", " (" + i + "-й)")
               : ""
         );
      if (this.tickCount - this.lastNoteTick > 600) {
         this.lastNoteTick = this.tickCount;
         this.notifyUser(this.queueNote, false);
      }

      if (bl) {
         this.wanderTick();
      } else {
         BotWalkQueries.resetKeys();
         this.lookIdle();
      }
   }

   private void warpingToLootTick() {
      BotWalkQueries.resetKeys();
      this.holdLook();
      this.sneakOnClimbable();
      this.warpTicks++;
      if (!this.commandSent) {
         if (this.teleportTick >= 0) {
            if (this.warpTicks - this.teleportTick >= 30 + this.warpExtraDelay) {
               if (this.atWardenTown() || this.atKnownTownChest()) {
                  this.startExploring();
               } else if (this.warpRetries >= 3) {
                  this.tryOtherAnarchy();
               } else {
                  this.sendTeleportCommand(this.teleportCommand());
               }
            }
         } else {
            if (this.teleportedAway() || this.warpTicks >= 200) {
               this.teleportTick = this.warpTicks;
               this.teleportDetected = this.teleportedAway();
            }
         }
      } else if (this.getWorld() != this.commandWorld && !this.teleportDetected) {
         this.teleportDetected = true;
         this.commandSent = false;
         this.teleportTick = this.warpTicks;
         this.arrivalWaitTicks = 0;
         this.firstCommandPos = null;
         this.firstCommandWorld = null;
      } else if (this.teleportCountdown() > 0) {
         this.arrivalWaitTicks = 0;
      } else if (!this.farFromFirstCommand() && !this.atWardenTown() && !this.atKnownTownChest()) {
         if (this.warpTicks - this.commandSentTicks >= 200) {
            if (this.warpRetries < 3) {
               this.sendTeleportCommand(this.teleportCommand());
            } else {
               this.tryOtherAnarchy();
            }
         }
      } else {
         if (++this.arrivalWaitTicks >= 30) {
            this.startExploring();
         }
      }
   }

   private void tryOtherAnarchy() {
      this.notifyUser("Не телепортировало в город - пробуем другую анку", false);
      this.recordFailedTrip(Localization.t("Не телепортировало в город - пробуем другую анку"));
      this.anarchyIndex++;
      this.setState(WardenPhase.TELEPORT_TO_SAVE);
   }

   private void startExploring() {
      BlockPos pos = this.atKnownTownChest() ? this.townChests.get(AnarchySlotRegistry.key(this.currentLootAnarchy())) : null;
      this.townAnchorPos = pos != null ? pos : this.getPlayer().blockPosition();
      this.chestScanCooldown = 0;
      this.arrivalWaitTicks = 0;
      this.setState(WardenPhase.EXPLORING);
   }

   private boolean atKnownTownChest() {
      String text = AnarchySlotRegistry.key(this.currentLootAnarchy());
      BlockPos pos = this.townChests.get(text);
      double d = 100.0;
      return pos != null && this.dimensionId().equals(this.townDimensions.get(text)) && this.getPlayer().blockPosition().distSqr(pos) < d * d;
   }

   private void recordFailedTrip(String string) {
      this.emptyTrips++;
      this.lastFailReason = string;
   }

   private boolean stopIfFailed() {
      if (this.emptyTrips < 3) {
         return false;
      } else {
         if (!this.halted) {
            this.notifyUser(
               Localization.s(
                  "Stopped: "
                     + this.emptyTrips
                     + " trips in a row came back with nothing ("
                     + this.lastFailReason
                     + "). Check the potions, the warp / home and the anarchies, then turn it on again",
                  "Остановлен: "
                     + this.emptyTrips
                     + " захода подряд впустую ("
                     + this.lastFailReason
                     + "). Проверь зелья, варп / хом и анархии и включи снова"
               ),
               false
            );
            this.halted = true;
         }

         return true;
      }
   }

   private boolean teleportedAway() {
      LocalPlayer player = this.getPlayer();
      return this.alreadyConnected || this.getWorld() != this.preTeleportWorld || player != this.preTeleportPlayer || this.preTeleportPos != null && player.position().distanceTo(this.preTeleportPos) > 48.0;
   }

   private boolean atWardenTown() {
      LocalPlayer player = this.getPlayer();
      if (player != null && this.getWorld() != null) {
         WardenHelper wardenHelper = this.wardenHelper();
         if (wardenHelper != null) {
            String text = this.dimensionId();
            Vec3 vec = player.position();

            for (WardenTimerMark rzv2 : wardenHelper.getCachedTimers()) {
               if (!rzv2.untimed && text.equals(rzv2.dimension) && rzv2.pos.distanceToSqr(vec) < 10000.0) {
                  return true;
               }
            }
         }

         return this.findChests(2).size() >= 4 && SignChestFinder.find(this.mc, player.blockPosition(), 24, 8, "сброс") == null;
      } else {
         return false;
      }
   }

   private void sneakOnClimbable() {
      if (BotWalkQueries.onClimbable(this.getPlayer()) && this.mc.options != null) {
         this.mc.options.keyShift.setDown(true);
      }
   }

   private void sendTeleportCommand(String string) {
      this.getNetworkHandler().sendCommand(string);
      this.commandSent = true;
      this.warpRetries++;
      this.commandSentPos = this.getPlayer().blockPosition();
      this.commandWorld = this.getWorld();
      this.commandSentTicks = this.warpTicks;
      this.arrivalWaitTicks = 0;
      if (this.firstCommandPos == null) {
         this.firstCommandPos = this.commandSentPos;
         this.firstCommandWorld = this.commandWorld;
      }
   }

   private boolean movedAfterCommand() {
      return this.commandSentPos != null && this.getPlayer().blockPosition().distSqr(this.commandSentPos) > 9.0;
   }

   private boolean farFromFirstCommand() {
      return this.firstCommandPos != null && (this.getWorld() != this.firstCommandWorld || this.getPlayer().blockPosition().distSqr(this.firstCommandPos) > 576.0);
   }

   private void startSaveTrip(String string) {
      if (this.saveReason == null) {
         this.saveReason = string == null ? "" : string;
         if (string != null) {
            this.notifyUser(string, true);
            if (this.tripChests == 0
               && (
                  "Нет невидимости - на сейв".equals(string)
                     || "Нет еды - на сейв".equals(string)
               )) {
               this.recordFailedTrip(Localization.t(string));
            }
         }
      }

      this.resetWaitTarget();
      this.targetChestPos = null;
      this.pvpWanderPos = null;
      this.botPath = null;
      this.botPathIndex = 0;
      this.setState(WardenPhase.CHECK_PVP_COOLDOWN);
   }

   private void teleportToSaveTick() {
      String text = orDefault(this.saveAnarchySetting.get(), "an238");
      if (!AnarchySlotRegistry.enter(this.botOwner(), text)) {
         this.setQueueNote("На сейве уже 3 наших - ждём очереди", this.townAnchorPos != null);
      } else {
         this.queueNote = "";
         BotWalkQueries.resetKeys();
         this.getNetworkHandler().sendCommand(text);
         this.resetWarpState();
         this.resetChestMemory();
         this.restockPos = null;
         this.restockRetries = 0;
         this.pvpWanderPos = null;
         this.setState(WardenPhase.WARPING_TO_SAVE_BASE);
      }
   }

   private void warpingToSaveTick() {
      BotWalkQueries.resetKeys();
      this.holdLook();
      this.sneakOnClimbable();
      this.warpTicks++;
      if (this.teleportCountdown() > 0) {
         this.arrivalWaitTicks = 0;
      } else if (this.warpTicks >= 60) {
         if (!this.commandSent) {
            if (this.findSignPos("сброс") != null) {
               this.setState(WardenPhase.RESTOCK);
            } else if (this.warpTicks >= 80 + this.warpExtraDelay) {
               this.sendTeleportCommand(this.homeCommand());
            }
         } else if (this.movedAfterCommand() || this.warpTicks - this.commandSentTicks >= 200) {
            if (++this.arrivalWaitTicks >= 30) {
               this.setState(WardenPhase.RESTOCK);
            }
         }
      }
   }

   private int teleportCountdown() {
      return BossBarAccess.teleportSeconds(this.mc, "Телепортация через:");
   }

   private boolean pvpActive() {
      return BossBarAccess.contains(this.mc, "PvP-режим активен");
   }

   private void exploringTick(long l) {
      if (this.townAnchorPos == null) {
         this.townAnchorPos = this.getPlayer().blockPosition();
      }

      if (this.saveReason != null) {
         this.startSaveTrip(null);
      } else if (this.freeSlotCount() < 2) {
         this.startSaveTrip("Инвентарь полон - на сейв");
      } else if (this.tripChests >= this.maxChestsSetting.get()) {
         this.startSaveTrip("Сундуки собраны - на сейв");
      } else if (this.potionDuration(true) >= 100 || this.potionCount(true) != 0 && !this.potionDisabled[0]) {
         if (this.getPlayer().getFoodData().getFoodLevel() < 8 && this.itemCount(Items.GOLDEN_CARROT) == 0) {
            this.startSaveTrip("Нет еды - на сейв");
         } else {
            if (this.chestScanCooldown <= 0) {
               this.chestScanCooldown = 5;
               ChestCandidate nwq2 = this.pickTimedChest(l);
               if (nwq2 != null) {
                  this.setWaitTarget(nwq2);
                  this.setState(WardenPhase.WAITING_FOR_CHEST);
                  return;
               }
            }

            this.findChestTick(l);
         }
      } else {
         this.startSaveTrip("Нет невидимости - на сейв");
      }
   }

   private void setWaitTarget(ChestCandidate arg) {
      this.resetWaitTarget();
      this.waitTimer = arg.timer();
      this.waitChestPos = arg.chest();
      this.waitChestTier = arg.tier();
      this.targetChestPos = null;
      this.botPath = null;
      this.botPathIndex = 0;
      this.useMissCount = 0;
      this.rollClickOffsets();
   }

   private void findChestTick(long l) {
      if (this.targetChestPos != null) {
         double d = this.getPlayer().blockPosition().distSqr(this.targetChestPos);
         if (!this.isChest(this.targetChestPos) || d <= 144.0) {
            this.skipNearbyChests();
            this.targetChestPos = null;
            this.botPath = null;
         }
      }

      if (this.targetChestPos == null && this.targetScanDelay <= 0) {
         this.targetScanDelay = 20;
         this.pickTargetChest(l);
      }

      if (this.targetChestPos != null) {
         if (!this.hasPath() && !this.ensurePath(this.targetChestPos, false) && this.repathCooldown <= 0) {
            this.chestBlacklist.put(this.targetChestPos, l + 60000L);
            this.targetChestPos = null;
         }

         if (this.hasPath()) {
            this.followPathTick();
         } else {
            BotWalkQueries.resetKeys();
            this.holdLook();
         }
      } else {
         this.walkTick();
      }
   }

   private void skipNearbyChests() {
      BlockPos pos = this.getPlayer().blockPosition();

      for (BlockPos pos2 : this.findChests(1)) {
         if (pos2.distSqr(pos) <= 196.0) {
            this.skippedChests.add(pos2);
         }
      }
   }

   private void pickTargetChest(long l) {
      BlockPos pos = this.getPlayer().blockPosition();
      this.skipNearbyChests();
      ArrayList<BlockPos> list = new ArrayList<>();

      for (BlockPos pos2 : this.findChests(4)) {
         if (!this.skippedChests.contains(pos2)) {
            Long num = this.chestBlacklist.get(pos2);
            if ((num == null || num <= l) && (this.townAnchorPos == null || !(pos2.distSqr(this.townAnchorPos) > 14400.0)) && !this.nearWarden(pos2, 7.0)) {
               list.add(pos2);
            }
         }
      }

      if (!list.isEmpty()) {
         list.sort((arg2, arg3) -> Double.compare(arg2.distSqr(pos), arg3.distSqr(pos)));

         for (int i = 0; i < Math.min(2, list.size()); i++) {
            BlockPos pos3 = (BlockPos)list.get(i);
            List list2 = this.planPath(pos3);
            if (list2 != null && !list2.isEmpty()) {
               this.targetChestPos = pos3;
               this.setPath(list2);
               return;
            }

            this.chestBlacklist.put(pos3, l + 60000L);
         }
      }
   }

   private List<BlockPos> findChests(int i) {
      ArrayList<BlockPos> list = new ArrayList<>();
      if (this.mc.level == null) {
         return list;
      } else {
         BlockPos pos = this.getPlayer().blockPosition();
         int i2 = pos.getX() >> 4;
         int i3 = pos.getZ() >> 4;

         for (int i4 = -i; i4 <= i; i4++) {
            for (int i5 = -i; i5 <= i; i5++) {
               LevelChunk worldChunk = this.mc.level.getChunkSource().getChunk(i2 + i4, i3 + i5, false);
               if (worldChunk != null) {
                  for (BlockEntity block : worldChunk.getBlockEntities().values()) {
                     if (block instanceof ChestBlockEntity && Math.abs(block.getBlockPos().getY() - pos.getY()) <= 16) {
                        list.add(block.getBlockPos());
                     }
                  }
               }
            }
         }

         return list;
      }
   }

   private ChestCandidate pickTimedChest(long l) {
      WardenHelper wardenHelper = this.wardenHelper();
      if (wardenHelper == null) {
         return null;
      } else {
         String text = this.dimensionId();
         Vec3 vec = this.getPlayer().getEyePosition();
         ChestCandidate nwq2 = null;

         for (WardenTimerMark rzv2 : wardenHelper.getCachedTimers()) {
            if (text.equals(rzv2.dimension)) {
               BlockPos pos = this.timerChestPos(rzv2);
               if (pos != null) {
                  Long num = this.deferredChests.get(pos);
                  if (num == null || num <= l) {
                     Long num2 = this.lootedChests.get(pos);
                     if ((num2 == null || rzv2.lastNumericUpdate > num2 + 1500L) && (this.townAnchorPos == null || !(pos.distSqr(this.townAnchorPos) > 14400.0))) {
                        long l2 = timerMillisLeft(rzv2, l);
                        boolean flag = l2 <= 0L;
                        double d = vec.distanceToSqr(Vec3.atCenterOf(pos));
                        byte b;
                        if (flag && d <= 25.0) {
                           b = 0;
                        } else if (!flag && l2 <= 5000L && d <= 144.0) {
                           b = 1;
                        } else if (flag && d <= 144.0) {
                           b = 2;
                        } else if (!flag && l2 <= 15000L && d <= 625.0) {
                           b = 3;
                        } else if (flag) {
                           b = 4;
                        } else {
                           if (l2 > 30000L) {
                              continue;
                           }

                           b = 5;
                        }

                        if (!this.nearWarden(pos, 7.0) && !this.playerNearChest(pos)) {
                           double d2 = pos.getY() + 0.5 - vec.y;
                           double d3 = pos.getX() + 0.5 - this.getPlayer().getX();
                           double d4 = pos.getZ() + 0.5 - this.getPlayer().getZ();
                           double d5 = d3 * d3 + d4 * d4 + (d2 > 0.0 ? 2.0 : 1.0) * d2 * d2;
                           if (nwq2 == null || b < nwq2.tier() || b == nwq2.tier() && d5 < nwq2.score()) {
                              nwq2 = new ChestCandidate(rzv2, pos, b, d5);
                           }
                        }
                     }
                  }
               }
            }
         }

         if (nwq2 != null && this.findStandPos(nwq2.chest()) == null) {
            this.deferredChests.put(nwq2.chest(), l + 20000L);
            return null;
         } else {
            return nwq2;
         }
      }
   }

   private static long timerMillisLeft(WardenTimerMark arg, long l) {
      return arg.isReady ? -1L : arg.expirationTime - l;
   }

   private void syncUntimedChests(long l) {
      WardenHelper wardenHelper = this.wardenHelper();
      if (wardenHelper != null && this.worldEnteredAt != 0L && l - this.worldEnteredAt >= 3000L) {
         String text = this.dimensionId();
         HashSet set = new HashSet();

         for (WardenTimerMark rzv2 : wardenHelper.getCachedTimers()) {
            if (!rzv2.untimed && text.equals(rzv2.dimension)) {
               BlockPos pos = this.timerChestPos(rzv2);
               if (pos != null) {
                  set.add(pos);
                  BlockPos pos2 = this.connectedChestPos(pos);
                  if (pos2 != null) {
                     set.add(pos2);
                  }
               }
            }
         }

         wardenHelper.getCachedTimers().removeIf(arg -> {
            if (arg.untimed && text.equals(arg.dimension)) {
               BlockPos var4x = this.timerChestPos(arg);
               return var4x == null || set.contains(var4x);
            } else {
               return false;
            }
         });
         Vec3 vec = this.getPlayer().getEyePosition();
         double d = 196.0;
         HashSet set2 = new HashSet();

         for (BlockPos pos3 : this.findChests(1)) {
            if (!(vec.distanceToSqr(Vec3.atCenterOf(pos3)) > d) && !set.contains(pos3)) {
               BlockPos pos4 = this.canonicalChestPos(pos3);
               if (set2.add(pos4)) {
                  long l2 = this.untimedFirstSeen.computeIfAbsent(pos4, arg -> l);
                  if (l - l2 >= 250L && !this.recentlyLooted(pos4, l) && (this.townAnchorPos == null || !(pos4.distSqr(this.townAnchorPos) > 14400.0))) {
                     wardenHelper.markUntimedReady(pos4, text);
                  }
               }
            }
         }

         this.untimedFirstSeen.keySet().retainAll(set2);
      }
   }

   private boolean recentlyLooted(BlockPos arg, long l) {
      Long num = this.lootedChests.get(arg);
      if (num != null && l - num < 600000L) {
         return true;
      } else {
         BlockPos pos = this.connectedChestPos(arg);
         Long num2 = pos == null ? null : this.lootedChests.get(pos);
         return num2 != null && l - num2 < 600000L;
      }
   }

   private BlockPos connectedChestPos(BlockPos arg) {
      if (this.getWorld() == null) {
         return null;
      } else {
         BlockState state = this.getWorld().getBlockState(arg);
         if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos pos = arg.relative(ChestBlock.getConnectedDirection(state));
            return this.isChest(pos) ? pos : null;
         } else {
            return null;
         }
      }
   }

   private BlockPos canonicalChestPos(BlockPos arg) {
      BlockPos pos = this.connectedChestPos(arg);
      if (pos == null) {
         return arg;
      } else {
         return pos.asLong() < arg.asLong() ? pos : arg;
      }
   }

   private BlockPos timerChestPos(WardenTimerMark arg) {
      BlockPos pos2 = BlockPos.containing(arg.pos.x, arg.pos.y, arg.pos.z);

      for (int i = 0; i >= -3; i--) {
         if (this.isChest(pos2.offset(0, i, 0))) {
            return pos2.offset(0, i, 0);
         }

         for (int i2 = -1; i2 <= 1; i2++) {
            for (int i3 = -1; i3 <= 1; i3++) {
               BlockPos pos3 = pos2.offset(i2, i, i3);
               if (this.isChest(pos3)) {
                  return pos3;
               }
            }
         }
      }

      return null;
   }

   private boolean shouldApproachChest(long l) {
      return this.state == WardenPhase.WAITING_FOR_CHEST && this.waitTimer != null && timerMillisLeft(this.waitTimer, l) < 3500L && this.waitStandPos != null && this.atStandPos();
   }

   private void waitForChestTick(long l) {
      WardenHelper wardenHelper = this.wardenHelper();
      WardenTimerMark rzv2 = this.waitTimer;
      BlockPos pos = this.waitChestPos;
      if (rzv2 != null && pos != null && wardenHelper != null && wardenHelper.getCachedTimers().contains(rzv2) && this.isChest(pos)) {
         long l2 = timerMillisLeft(rzv2, l);
         if (l2 > 31000L) {
            this.lootedChests.put(pos, l);
            this.resetWaitTarget();
            this.setState(WardenPhase.EXPLORING);
         } else if (!this.nearWarden(pos, 7.0) && !this.playerNearChest(pos)) {
            if (this.chestScanCooldown <= 0 && l2 > 4000L) {
               this.chestScanCooldown = 10;
               ChestCandidate nwq2 = this.pickTimedChest(l);
               if (nwq2 != null && !nwq2.chest().equals(pos) && nwq2.tier() < this.waitChestTier) {
                  this.setWaitTarget(nwq2);
                  return;
               }
            }

            if (this.waitStandPos == null || !this.isStandingSpot(this.waitStandPos)) {
               this.waitStandPos = this.findStandPos(pos);
               this.botPath = null;
               if (this.waitStandPos == null) {
                  this.deferredChests.put(pos, l + 20000L);
                  this.resetWaitTarget();
                  this.setState(WardenPhase.EXPLORING);
                  return;
               }
            }

            if (!this.atStandPos()) {
               this.approachStandPos(pos, l);
            } else {
               this.waitTicks = 0;
               this.botPath = null;
               this.botPathIndex = 0;
               BotWalkQueries.resetKeys();
               Vec3 vec = this.visibleChestPoint(pos);
               if (vec == null) {
                  this.waitStandPos = null;
               } else {
                  boolean flag = this.timerReady(rzv2, l2, l);
                  if (!flag && l2 > 2500L) {
                     if (!this.glanceAround()) {
                        this.aimTight(vec);
                     }
                  } else {
                     this.glanceTicks = 0;
                     if (this.isConsumable(this.getPlayer().getMainHandItem())) {
                        this.selectFreeHotbarSlot();
                     }

                     this.aimAtChest(pos, vec);
                     if (flag) {
                        this.openChestTick(pos, ContainerTask.LOOT, l);
                        if (this.openAttempts > 4) {
                           this.deferredChests.put(pos, l + (rzv2.untimed ? 180000L : 25000L));
                           this.resetWaitTarget();
                           this.setState(WardenPhase.EXPLORING);
                        }
                     }
                  }
               }
            }
         } else {
            this.deferredChests.put(pos, l + 20000L);
            this.resetWaitTarget();
            this.setState(WardenPhase.EXPLORING);
         }
      } else {
         this.resetWaitTarget();
         this.setState(WardenPhase.EXPLORING);
      }
   }

   private boolean timerReady(WardenTimerMark arg, long l, long m) {
      if (l > 1000L) {
         return false;
      } else {
         return !arg.countdownShown(m) ? true : arg.zeroShownMs(m) > 10000L;
      }
   }

   private void approachStandPos(BlockPos arg, long l) {
      if (++this.waitTicks > this.scaledTicks(400)) {
         this.deferredChests.put(arg, l + 30000L);
         this.resetWaitTarget();
         this.setState(WardenPhase.EXPLORING);
      } else {
         Vec3 vec = new Vec3(this.waitStandPos.getX() + 0.5, BotWalkQueries.getStandY(this.waitStandPos), this.waitStandPos.getZ() + 0.5);
         double d = Math.hypot(vec.x - this.getPlayer().getX(), vec.z - this.getPlayer().getZ());
         double d2 = vec.y - this.getPlayer().getY();
         boolean flag = d < 5.0 && d2 > -1.6 && d2 < 1.2 && (Math.abs(d2) < 0.6 ? this.reachableOnFoot(vec) : this.reachableJumping(vec));
         if (flag) {
            this.botPath = null;
            this.neuroWalkTo(vec, true);
            if (d < 2.0) {
               this.mc.options.keySprint.setDown(false);
            }
         } else {
            if (!this.hasPath()) {
               this.ensurePath(this.waitStandPos, false);
            }

            if (this.hasPath()) {
               Vec3 vec2 = this.visibleChestPoint(arg);
               double d3 = this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(arg));
               if (!this.chestVisible && vec2 != null && d3 <= 25.0 && this.reachableOnFoot(vec)) {
                  this.chestVisible = true;
               }

               if (this.chestVisible && vec2 != null) {
                  this.lookTarget = vec2;
               }

               this.followPathTick();
            } else {
               BotWalkQueries.resetKeys();
               this.holdLook();
            }
         }
      }
   }

   private boolean glanceAround() {
      if (this.glanceTicks > 0) {
         this.glanceTicks--;
         if (this.glanceTarget != null) {
            this.aimTight(this.glanceTarget);
         }

         return true;
      } else if (this.watchTicks > 0) {
         this.watchTicks--;
         return false;
      } else {
         this.watchTicks = 60 + this.random.nextInt(80);
         this.glanceTicks = 10 + this.random.nextInt(16);
         double d = Math.toRadians(this.currentYaw + 90.0 + (this.random.nextDouble() - 0.5) * 140.0);
         double d2 = 6.0 + this.random.nextDouble() * 8.0;
         Vec3 vec = this.getPlayer().getEyePosition();
         this.glanceTarget = new Vec3(
            vec.x + Math.cos(d) * d2, vec.y + (this.random.nextDouble() - 0.6) * 3.0, vec.z + Math.sin(d) * d2
         );
         return true;
      }
   }

   private boolean atStandPos() {
      if (this.waitStandPos == null) {
         return false;
      } else {
         double d = this.getPlayer().getX() - (this.waitStandPos.getX() + 0.5);
         double d2 = this.getPlayer().getZ() - (this.waitStandPos.getZ() + 0.5);
         double d3 = this.getPlayer().getY() - BotWalkQueries.getStandY(this.waitStandPos);
         double d4 = d * d + d2 * d2;
         if (!this.getPlayer().onGround() || Math.abs(d3) > 0.6) {
            return false;
         } else {
            return d4 < 0.36
               ? true
               : d4 < 2.25
                  && this.waitChestPos != null
                  && this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(this.waitChestPos)) <= 15.0
                  && this.visibleChestPoint(this.waitChestPos) != null;
         }
      }
   }

   private BlockPos findStandPos(BlockPos arg) {
      if (this.getWorld() != null && this.getPlayer() != null) {
         double d = this.getPlayer().getEyeHeight(Pose.STANDING);
         Vec3 vec = Vec3.atCenterOf(arg);
         Vec3 vec2 = this.getPlayer().position();
         BlockPos pos = null;
         double d2 = Double.MAX_VALUE;

         for (int i = -1; i <= 1; i++) {
            for (int i2 = -2; i2 <= 2; i2++) {
               for (int i3 = -2; i3 <= 2; i3++) {
                  if (i2 != 0 || i3 != 0 || i == 1) {
                     BlockPos pos2 = arg.offset(i2, i, i3);
                     if (this.isStandingSpot(pos2) && !this.nearWarden(pos2, 7.0)) {
                        double d3 = BotWalkQueries.getStandY(pos2);
                        Vec3 vec3 = new Vec3(pos2.getX() + 0.5, d3 + d, pos2.getZ() + 0.5);
                        if (!(vec3.distanceToSqr(vec) > 12.9) && this.findVisiblePoint(vec3, arg) != null) {
                           double d4 = Math.max(Math.abs(i2), Math.abs(i3));
                           double d5 = Math.sqrt(vec2.distanceToSqr(Vec3.atBottomCenterOf(pos2)))
                              + (d4 > 1.0 ? 1.2 : 0.0)
                              + (i != 0 ? 0.8 : 0.0)
                              + (i2 == 0 && i3 == 0 ? 1.5 : 0.0);
                           if (d5 < d2) {
                              d2 = d5;
                              pos = pos2;
                           }
                        }
                     }
                  }
               }
            }
         }

         return pos;
      } else {
         return null;
      }
   }

   private boolean isStandingSpot(BlockPos arg) {
      return this.getWorld() == null
         ? false
         : this.getWorld().getBlockState(arg).getCollisionShape(this.getWorld(), arg).isEmpty()
            && this.getWorld().getBlockState(arg.above()).getCollisionShape(this.getWorld(), arg.above()).isEmpty()
            && !this.getWorld().getBlockState(arg.below()).getCollisionShape(this.getWorld(), arg.below()).isEmpty();
   }

   private Vec3 visibleChestPoint(BlockPos arg) {
      return this.findVisiblePoint(this.getPlayer().getEyePosition(), arg);
   }

   private Vec3 findVisiblePoint(Vec3 arg, BlockPos arg2) {
      Vec3 vec = Vec3.atCenterOf(arg2).add(0.0, -0.06, 0.0);
      Vec3 vec2 = vec.add(this.clickOffsetX, this.clickOffsetY * 0.6, this.clickOffsetZ);
      if (this.hitsChest(arg, vec2, arg2)) {
         return vec2;
      } else {
         Vec3 vec3 = null;
         double d = Double.MAX_VALUE;

         for (double d2 = -0.3; d2 <= 0.31; d2 += 0.3) {
            for (double d3 = -0.3; d3 <= 0.31; d3 += 0.3) {
               for (double d4 = -0.3; d4 <= 0.31; d4 += 0.3) {
                  Vec3 vec4 = vec.add(d2, d3, d4);
                  double d5 = vec4.distanceToSqr(vec);
                  if (d5 < d && this.hitsChest(arg, vec4, arg2)) {
                     d = d5;
                     vec3 = vec4;
                  }
               }
            }
         }

         return vec3;
      }
   }

   private boolean hitsChest(Vec3 arg, Vec3 arg2, BlockPos arg3) {
      BlockHitResult hit = this.getWorld().clip(new ClipContext(arg, arg2, Block.OUTLINE, Fluid.NONE, this.getPlayer()));
      return hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg3);
   }

   private void openChestTick(BlockPos arg, ContainerTask arg2, long l) {
      if (this.mc.screen == null) {
         this.usingKey = true;
         this.lastUseTick = this.tickCount;
         BlockHitResult hit = this.aimAtBlock(arg);
         this.trackAimMiss(hit != null);
         boolean flag = false;
         if (hit != null) {
            this.useMissCount = 0;
            if (this.useGraceCount > 0) {
               this.useGraceCount--;
            } else if (l - this.lastUseMillis > this.useRepeatDelay) {
               flag = true;
            }
         } else if (++this.useMissCount > 40 && l - this.lastUseMillis > this.useRepeatDelay && this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(arg)) < 16.0) {
            BlockHitResult hit2 = this.fallbackChestHit(arg);
            if (hit2 != null) {
               CrosshairOverride.later(() -> {
                  if (this.mc.gameMode != null && this.mc.player != null && this.mc.screen == null) {
                     this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hit2);
                     this.mc.player.swing(InteractionHand.MAIN_HAND);
                  }
               });
               this.scheduleOpen(arg, arg2, l);
            }
         }

         if (flag) {
            this.scheduleOpen(arg, arg2, l);
         }

         this.mc.options.keyUse.setDown(flag);
         this.mc.options.keyShift.setDown(false);
      }
   }

   private void scheduleOpen(BlockPos arg, ContainerTask arg2, long l) {
      this.lastUseMillis = l;
      this.useRepeatDelay = 550L + this.random.nextInt(450);
      this.openAttempts++;
      this.queueContainerOpen(arg, arg2, l);
   }

   private BlockHitResult fallbackChestHit(BlockPos arg) {
      Vec3 vec = this.getPlayer().getEyePosition();
      Vec3 vec2 = Vec3.atCenterOf(arg);
      BlockHitResult hit = this.getWorld().clip(new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, this.getPlayer()));
      if (hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg)) {
         return hit;
      } else if (this.useMissCount <= 80) {
         return null;
      } else {
         Direction direction = Direction.getApproximateNearest(vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z);
         Vec3 vec3 = vec2.add(direction.getStepX() * 0.5, direction.getStepY() * 0.5, direction.getStepZ() * 0.5);
         return new BlockHitResult(vec3, direction, arg, false);
      }
   }

   private void trackWardens() {
      if (this.mc.level != null) {
         boolean flag = false;

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof Warden warden && warden.isAlive() && this.wardenSpots.put(warden.blockPosition(), this.tickCount + 100) == null) {
               flag = true;
            }
         }

         if (this.wardenSpots.values().removeIf(integer -> integer < this.tickCount)) {
            flag = true;
         }

         if (this.wardenSpots.size() > 256) {
            this.wardenSpots.clear();
            flag = true;
         }

         if (flag) {
            this.wardenSpotList = new ArrayList<>(this.wardenSpots.keySet());
         }
      }
   }

   private List<BlockPos> getWardenSpots() {
      return this.wardenSpotList;
   }

   private boolean nearWarden(BlockPos arg, double d) {
      double d2 = d * d;

      for (BlockPos pos : this.wardenSpots.keySet()) {
         if (pos.distSqr(arg) < d2) {
            return true;
         }
      }

      return false;
   }

   private Warden nearestWarden(double d) {
      if (this.mc.level == null) {
         return null;
      } else {
         Warden warden = null;
         double d2 = d * d;

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof Warden warden2 && warden2.isAlive()) {
               double d3 = warden2.distanceToSqr(this.getPlayer());
               if (d3 < d2) {
                  d2 = d3;
                  warden = warden2;
               }
            }
         }

         return warden;
      }
   }

   private boolean playerNearChest(BlockPos arg) {
      Vec3 vec = Vec3.atCenterOf(arg);

      for (Player player : this.mc.level.players()) {
         if (player != this.getPlayer()
            && !(player.distanceToSqr(vec) >= 20.0)
            && (
               isArmor(player.getItemBySlot(EquipmentSlot.HEAD))
                  || isArmor(player.getItemBySlot(EquipmentSlot.CHEST))
                  || isArmor(player.getItemBySlot(EquipmentSlot.LEGS))
                  || isArmor(player.getItemBySlot(EquipmentSlot.FEET))
            )) {
            return true;
         }
      }

      return false;
   }

   private static boolean isArmor(ItemStack arg) {
      return !arg.isEmpty()
         && (
            arg.is(ItemTags.HEAD_ARMOR)
               || arg.is(ItemTags.CHEST_ARMOR)
               || arg.is(ItemTags.LEG_ARMOR)
               || arg.is(ItemTags.FOOT_ARMOR)
         );
   }

   private boolean wardenThreat() {
      boolean flag = System.currentTimeMillis() - this.lastWardenSoundMillis < 5000L;

      for (Entity entity : this.mc.level.entitiesForRendering()) {
         if (entity instanceof Warden warden && warden.isAlive()) {
            double d = warden.distanceToSqr(this.getPlayer());
            if (d < 36.0 || flag && d < 900.0 && this.wardenFacing(warden) && (d < 64.0 || this.wardenApproaching(warden))) {
               this.startEscape(true);
               return true;
            }
         }
      }

      if (this.getPlayer().hasEffect(MobEffects.GLOWING)) {
         Player player = this.nearestPlayer();
         if (player != null && player.distanceToSqr(this.getPlayer()) < 576.0) {
            this.startEscape(false);
            return true;
         }
      }

      return false;
   }

   private boolean wardenFacing(Warden arg) {
      double d = Math.toDegrees(Math.atan2(-(this.getPlayer().getX() - arg.getX()), this.getPlayer().getZ() - arg.getZ()));
      return Math.abs(Mth.wrapDegrees(arg.getVisualRotationYInDegrees() - d)) < 30.0;
   }

   private boolean wardenApproaching(Warden arg) {
      return (this.getPlayer().getX() - arg.getX()) * (arg.getX() - arg.xo)
            + (this.getPlayer().getZ() - arg.getZ()) * (arg.getZ() - arg.zo)
         > 0.01;
   }

   private void startEscape(boolean bl) {
      if (this.state != WardenPhase.ESCAPING) {
         this.escapeFromWarden = bl;
         this.escapeTicks = 0;
         this.escapeDirIndex = 0;
         this.blockedTicks = 0;
         this.botPath = null;
         this.botPathIndex = 0;
         this.repathCooldown = 0;
         this.releaseUseKey();
         this.resetWaitTarget();
         this.targetChestPos = null;
         this.setState(WardenPhase.ESCAPING);
      }
   }

   private void escapeTick() {
      this.escapeTicks++;
      this.mc.options.keyAttack.setDown(false);
      this.releaseUseKey();
      Entity cursorX = this.escapeFromWarden ? this.nearestWarden(48.0) : this.nearestPlayer();
      double d = cursorX != null ? cursorX.distanceToSqr(this.getPlayer()) : Double.MAX_VALUE;
      double d2 = this.escapeFromWarden ? 576.0 : 1600.0;
      if ((this.escapeTicks <= 30 || !(d > d2)) && this.escapeTicks <= 240) {
         boolean flag2 = !this.hasPath() || this.escapeTicks % 25 == 0;
         if (cursorX != null && flag2 && this.repathCooldown <= 0) {
            this.repathCooldown = 10;
            this.pickEscapeRoute(cursorX.position());
         }

         if (this.hasPath()) {
            this.followPathTick();
         } else if (cursorX != null) {
            Vec3 vec = rotateVec(this.getPlayer().position().subtract(cursorX.position()).normalize(), Math.toRadians(escapeAngles[this.escapeDirIndex]));
            Vec3 vec2 = this.getPlayer().position().add(vec.scale(12.0));
            this.walkTo(new Vec3(vec2.x, this.getPlayer().getY(), vec2.z));
         } else {
            this.holdLook();
            this.movedKeys = true;
            this.mc.options.keyUp.setDown(true);
            RouteWalker.setSprint(this.mc.options, true);
         }
      } else {
         BotWalkQueries.resetKeys();
         this.botPath = null;
         boolean flag = this.saveReason != null || this.tripChests >= this.maxChestsSetting.get() || this.freeSlotCount() < 2;
         this.setState(flag ? WardenPhase.CHECK_PVP_COOLDOWN : WardenPhase.EXPLORING);
         this.chestScanCooldown = 0;
      }
   }

   private static Vec3 rotateVec(Vec3 arg, double d) {
      double d2 = Math.cos(d);
      double d3 = Math.sin(d);
      return new Vec3(arg.x * d2 - arg.z * d3, 0.0, arg.x * d3 + arg.z * d2).normalize();
   }

   private void pickEscapeRoute(Vec3 arg) {
      Vec3 vec = this.getPlayer().position().subtract(arg).normalize();
      BlockPos pos = this.getPlayer().blockPosition();

      for (int i = 0; i < 2; i++) {
         int i2 = (this.escapeDirIndex + i) % escapeAngles.length;
         double d = escapeAngles[i2] + this.random.nextGaussian() * 12.0;
         Vec3 vec2 = rotateVec(vec, Math.toRadians(d));
         double d2 = 22.0 + this.random.nextDouble() * 12.0;
         BlockPos pos2 = this.clampToTown(this.findStandingSpot(pos.offset((int)(vec2.x * d2), 0, (int)(vec2.z * d2))));
         List list = this.planPath(pos2);
         if (list != null && list.size() >= 5) {
            this.setPath(list);
            this.escapeDirIndex = i2;
            return;
         }
      }

      this.escapeDirIndex = (this.escapeDirIndex + 3) % escapeAngles.length;
      this.botPath = null;
      this.botPathIndex = 0;
   }

   private BlockPos clampToTown(BlockPos arg) {
      if (this.townAnchorPos == null) {
         return arg;
      } else {
         double d = arg.getX() - this.townAnchorPos.getX();
         double d2 = arg.getZ() - this.townAnchorPos.getZ();
         double d3 = Math.hypot(d, d2);
         double d4 = 100.0;
         if (d3 <= d4) {
            return arg;
         } else {
            double d5 = d4 / d3;
            return this.findStandingSpot(new BlockPos(this.townAnchorPos.getX() + (int)(d * d5), arg.getY(), this.townAnchorPos.getZ() + (int)(d2 * d5)));
         }
      }
   }

   private void checkPvpCooldownTick() {
      if (this.tickCount - this.lastPvpTick > 60) {
         this.anarchyIndex++;
         this.pvpWanderPos = null;
         this.setState(WardenPhase.TELEPORT_TO_SAVE);
      } else {
         this.wanderTick();
      }
   }

   private void wanderTick() {
      Player player = this.nearestPlayer();
      BlockPos pos = this.getPlayer().blockPosition();
      if (this.repathCooldown <= 0) {
         if (player == null || this.pvpWanderPos != null && !(this.pvpWanderPos.distSqr(pos) < 10.0) && !(player.distanceToSqr(this.getPlayer()) < 400.0)) {
            if (player == null && (this.pvpWanderPos == null || this.pvpWanderPos.distSqr(pos) < 4.0) && (this.pvpWanderPos == null || this.random.nextInt(120) == 0)) {
               double d3 = this.random.nextDouble() * Math.PI * 2.0;
               double d2 = 12.0 + this.random.nextDouble() * 14.0;
               this.pvpWanderPos = this.clampToTown(this.findStandingSpot(pos.offset((int)Math.round(Math.cos(d3) * d2), 0, (int)Math.round(Math.sin(d3) * d2))));
               this.repathCooldown = 10;
               this.setPath(this.planPath(this.pvpWanderPos));
            }
         } else {
            Vec3 vec = rotateVec(this.getPlayer().position().subtract(player.position()).normalize(), Math.toRadians(this.random.nextGaussian() * 20.0));
            double d = 24.0 + this.random.nextDouble() * 14.0;
            this.pvpWanderPos = this.clampToTown(this.findStandingSpot(pos.offset((int)(vec.x * d), 0, (int)(vec.z * d))));
            this.repathCooldown = 10;
            this.setPath(this.planPath(this.pvpWanderPos));
         }
      }

      if (this.hasPath()) {
         this.followPathTick();
      } else {
         BotWalkQueries.resetKeys();
         this.holdLook();
      }
   }

   private Player nearestPlayer() {
      Player player = null;
      double d = 2500.0;

      for (Player player2 : this.mc.level.players()) {
         if (player2 != this.getPlayer()) {
            double d2 = player2.distanceToSqr(this.getPlayer());
            if (d2 < d) {
               d = d2;
               player = player2;
            }
         }
      }

      return player;
   }

   private void onEnterWorld() {
      this.trackedPlayer = this.getPlayer();
      if (this.trackedPlayer != null) {
         this.applyPlayerSeed(this.trackedPlayer);
         this.rotation.reset(this.trackedPlayer.getYRot(), this.trackedPlayer.getXRot());
         this.currentYaw = this.trackedPlayer.getYRot();
         this.currentPitch = this.trackedPlayer.getXRot();
         this.trackedPos = this.trackedPlayer.position();
      }

      this.cameraOwned = false;
      this.aimActive = false;
      this.worldTicked = false;
      this.attackKeyDown = false;
      this.useKeyDown = false;
      this.worldEnteredAt = System.currentTimeMillis();
   }

   private void onExitWorld() {
      CrosshairOverride.clear();
      if (this.cameraOwned) {
         this.cameraOwned = false;
         if (this.driver == null && this.camera.ownedBy(this)) {
            this.camera.release(this.mc.player);
         }
      }
   }

   private void resyncIfMoved() {
      LocalPlayer player = this.getPlayer();
      if (player != null) {
         boolean flag = this.trackedPlayer != player || this.trackedPos == null || player.position().distanceToSqr(this.trackedPos) > 400.0;
         if (flag) {
            this.worldEnteredAt = System.currentTimeMillis();
            this.untimedFirstSeen.clear();
            if (this.driver == null) {
               this.camera.reset();
            }

            if (this.trackedPlayer != player) {
               this.applyPlayerSeed(player);
            }

            this.rotation.reset(player.getYRot(), player.getXRot());
            this.currentYaw = player.getYRot();
            this.currentPitch = player.getXRot();
            this.trackedPlayer = player;
            this.cameraOwned = false;
            this.botPath = null;
            this.botPathIndex = 0;
            this.walkPlan = null;
            this.neuroWalk.reset();
         }

         this.trackedPos = player.position();
      }
   }

   private void applyPlayerSeed(Player arg) {
      String text = arg.getGameProfile() != null ? arg.getGameProfile().name() : null;
      long l = 1125899906842597L;
      if (text != null) {
         for (int i = 0; i < text.length(); i++) {
            l = l * 31L + Character.toLowerCase(text.charAt(i));
         }
      }

      this.rotation.personalize(l);
      this.neuroWalk.personalize(l);
   }

   private void aimAt(float f, float g) {
      this.startAim(f, g, false);
   }

   private void startAim(float f, float g, boolean bl) {
      this.aimYaw = f;
      this.aimPitch = g;
      this.aimTight = bl;
      this.tightDone = false;
      this.aimJitter = 0.0;
      this.aimActive = true;
      this.holdAim = false;
   }

   private void aimSmooth(Vec3 arg) {
      float[] fs = RotationMath.calculateAngle(arg);
      this.startAim(fs[0], fs[1], false);
   }

   private void aimTight(Vec3 arg) {
      float[] fs = RotationMath.calculateAngle(arg);
      this.startAim(fs[0], fs[1], true);
   }

   private void aimAtChest(BlockPos arg, Vec3 arg2) {
      this.aimSmooth(arg2);
      this.aimJitter = this.aimFallback ? 0.25 : this.chestJitter(arg, arg2);
   }

   private double chestJitter(BlockPos arg, Vec3 arg2) {
      if (this.getWorld() != null && this.getPlayer() != null && arg != null && arg2 != null) {
         VoxelShape voxelShape = this.getWorld().getBlockState(arg).getShape(this.getWorld(), arg);
         AABB box = voxelShape.isEmpty() ? new AABB(arg) : voxelShape.bounds().move(arg);
         double d = Math.min(
            Math.min(
               Math.min(arg2.x - box.minX, box.maxX - arg2.x),
               Math.min(arg2.y - box.minY, box.maxY - arg2.y)
            ),
            Math.min(arg2.z - box.minZ, box.maxZ - arg2.z)
         );
         if (d <= 0.02) {
            return 0.25;
         } else {
            double d2 = Math.max(0.5, this.getPlayer().getEyePosition().distanceTo(arg2));
            return Mth.clamp(Math.toDegrees(Math.atan2(d, d2)) * 0.55, 0.25, 4.0);
         }
      } else {
         return 0.0;
      }
   }

   private void trackAimMiss(boolean bl) {
      if (!bl && !this.rotation.isMoving()) {
         if (++this.aimMissCount >= 3) {
            this.aimFallback = true;
         }
      } else {
         this.aimMissCount = 0;
      }
   }

   private void holdLook() {
      if (!this.aimActive) {
         this.holdAim = true;
      }
   }

   private void lookIdle() {
      float f = this.rotation.intentPitch();
      if (Math.abs(f - this.idlePitch) > 6.0F) {
         this.startAim(this.rotation.intentYaw(), this.idlePitch, true);
      } else {
         this.holdLook();
      }
   }

   private void rollClickOffsets() {
      this.chestVisible = false;
      this.aimFallback = false;
      this.aimMissCount = 0;
      this.clickOffsetX = (this.random.nextDouble() - 0.5) * 0.3;
      this.clickOffsetY = (this.random.nextDouble() - 0.5) * 0.36;
      this.clickOffsetZ = (this.random.nextDouble() - 0.5) * 0.3;
      this.useGraceCount = 1 + this.random.nextInt(4);
   }

   private float walkMoveYaw() {
      return (float)this.neuroWalk.moveYaw(this.currentYaw);
   }

   private void applyLookTick() {
      if (this.getPlayer() != null) {
         this.aiming = this.aimActive && !this.aimTight;
         boolean flag = this.neuroWalk.takeTurn(this.turnDelta);
         if (this.isWalkGuided() && !this.aiming) {
            this.releaseLook();
         } else {
            if (this.mc.screen == null) {
               this.rotation.setMouseStep(this.driver != null ? this.driver.mouseStep() : MouseSensitivityGrid.step());
               if (this.inventoryJobActive || this.inventoryScreenOpen) {
                  this.rotation.freeze();
               } else if (this.aimActive) {
                  if (this.aimTight && this.tightDone) {
                     this.rotation.aimTight(this.aimYaw, this.aimPitch);
                  } else if (this.aimTight) {
                     this.rotation.aimRelaxed(this.aimYaw, this.aimPitch);
                  } else {
                     this.rotation.aim(this.aimYaw, this.aimPitch, this.aimJitter);
                  }
               } else if (flag) {
                  this.rotation.turn(this.turnDelta[0], this.turnDelta[1]);
               } else if (this.holdAim) {
                  this.rotation.hold();
               } else {
                  this.rotation.idle();
               }

               this.currentYaw = this.rotation.getYaw();
               this.currentPitch = this.rotation.getPitch();
            }

            this.aimActive = false;
            this.holdAim = false;
            if (this.driver != null) {
               if (this.mc.screen == null) {
                  this.driver.look(this.currentYaw, Mth.clamp(this.currentPitch, -90.0F, 90.0F));
               }
            } else {
               this.camera.set(this, this.currentYaw, Mth.clamp(this.currentPitch, -90.0F, 90.0F));
            }

            this.cameraOwned = true;
            if (this.mc.screen != null) {
               CrosshairOverride.clear();
            } else if (this.aimBlockPos != null) {
               CrosshairOverride.aimAt(this.aimBlockPos, this.currentYaw, this.currentPitch);
            }

            this.aimBlockPos = null;
         }
      }
   }

   private void releaseLook() {
      this.aimActive = false;
      this.holdAim = false;
      LocalPlayer player = this.getPlayer();
      this.rotation.reset(player.getYRot(), player.getXRot());
      this.currentYaw = player.getYRot();
      this.currentPitch = player.getXRot();
      if (this.cameraOwned) {
         this.cameraOwned = false;
         if (this.camera.ownedBy(this)) {
            this.camera.release(this.mc.player);
         }
      }

      if (this.mc.screen != null) {
         CrosshairOverride.clear();
      } else if (this.aimBlockPos != null) {
         CrosshairOverride.aimAt(this.aimBlockPos, this.currentYaw, this.currentPitch);
      }

      this.aimBlockPos = null;
   }

   private BlockHitResult crosshairRay() {
      if (this.getWorld() != null && this.getPlayer() != null) {
         Vec3 vec = this.getPlayer().getEyePosition();
         Vec3 vec2 = Vec3.directionFromRotation(this.currentPitch, this.currentYaw);
         double d = 4.5;
         Vec3 vec3 = vec.add(vec2.x * d, vec2.y * d, vec2.z * d);
         return this.getWorld().clip(new ClipContext(vec, vec3, Block.OUTLINE, Fluid.NONE, this.getPlayer()));
      } else {
         return null;
      }
   }

   private BlockHitResult aimAtBlock(BlockPos arg) {
      BlockHitResult hit = this.crosshairRay();
      if (hit != null && hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg)) {
         this.aimBlockPos = arg;
         return hit;
      } else {
         return null;
      }
   }

   private boolean hasPath() {
      return this.botPath != null && this.botPathIndex < this.botPath.size();
   }

   private boolean ensurePath(BlockPos arg, boolean bl) {
      if (arg == null) {
         return false;
      } else if (!bl && this.repathCooldown > 0) {
         return this.hasPath();
      } else {
         this.repathCooldown = 8;
         this.setPath(this.planPath(arg));
         return this.botPath != null && !this.botPath.isEmpty();
      }
   }

   private List<BlockPos> planPath(BlockPos arg) {
      this.pathTarget = arg;
      this.pathStart = this.groundPos();
      if (this.pathProfile == null || !arg.equals(this.pathProfileKey)) {
         this.pathProfile = ValueNoise2D.random(this.random);
         this.pathProfileKey = arg;
      }

      return WalkPathfinder.findPath(this.getWorld(), this.getPlayer(), this.pathStart, arg, this.getWardenSpots(), 7.0, true, this.avoidedChests(), this.pathProfile);
   }

   private BlockPos groundPos() {
      LocalPlayer player = this.getPlayer();
      BlockPos pos = BlockPos.containing(player.getX(), player.getY() + 0.001, player.getZ());
      if (!this.blockPassable(pos)) {
         pos = pos.above();
      }

      if (!player.onGround() && !player.isInWater()) {
         MutableBlockPos cursorX = pos.mutable();

         for (int i = 0; i < 6 && this.blockPassable(cursorX.below()); i++) {
            cursorX.move(Direction.DOWN);
         }

         return cursorX.immutable();
      } else {
         return pos;
      }
   }

   private void setPath(List<BlockPos> list) {
      this.botPath = list;
      this.botPathIndex = 0;
      this.bestNodeIndex = 0;
      this.noProgressTicks = 0;
      this.walkPlan = null;
      if (list != null && !list.isEmpty()) {
         WalkConstraints prz2 = new WalkConstraints();
         prz2.danger = this.getWardenSpots();
         prz2.radius = 7.0;
         prz2.avoid = this.avoidedChests();
         this.walkPlan = this.neuroWalk.plan(this.getWorld(), this.getPlayer(), list, this.pathTarget, prz2);
      }

      if (this.walkPlan == null) {
         this.botPath = null;
      }
   }

   private void resetWalkState() {
      this.pathTarget = null;
      this.pathStart = null;
      this.lastNode = null;
      this.lastStuckCheckPos = null;
      this.stuckCheckTicks = 0;
      this.bestNodeIndex = 0;
      this.noProgressTicks = 0;
      this.walkedNodes = 0;
      this.wasMoving = false;
      this.detourTicks = 0;
      this.hopCount = 0;
      this.jumpStartPos = null;
      this.wasOnGround = true;
      this.lastGroundY = Double.NaN;
   }

   private BlockPos findStandingSpot(BlockPos arg) {
      if (this.getWorld() == null) {
         return arg;
      } else {
         MutableBlockPos cursorX = new MutableBlockPos();

         for (int i = 0; i <= 10; i++) {
            for (byte b = 1; b >= -1; b -= 2) {
               cursorX.set(arg.getX(), arg.getY() + i * b, arg.getZ());
               if (this.isStandingSpot(cursorX)) {
                  return cursorX.immutable();
               }

               if (i == 0) {
                  break;
               }
            }
         }

         return arg;
      }
   }

   private void walkTick() {
      if (this.hasPath() && this.walkPlan != null && this.repathCooldown <= 0 && !this.isWalkGuided() && this.neuroWalk.remaining(this.walkPlan) < 3.5) {
         this.repathCooldown = 8;
         this.pickWanderTarget();
      }

      if (!this.hasPath()) {
         if (this.repathCooldown > 0) {
            BotWalkQueries.resetKeys();
            this.holdLook();
            return;
         }

         this.repathCooldown = 8;
         this.pickWanderTarget();
      }

      if (this.hasPath()) {
         this.followPathTick();
      } else {
         BotWalkQueries.resetKeys();
         this.holdLook();
      }
   }

   private void pickWanderTarget() {
      BlockPos pos = this.getPlayer().blockPosition();
      this.markChunkVisited(pos);
      if (Double.isNaN(this.wanderAngle)) {
         this.wanderAngle = Math.toRadians(this.walkMoveYaw() + 90.0);
      }

      if (this.townAnchorPos != null && pos.distSqr(this.townAnchorPos) > 4900.0) {
         this.wanderAngle = Math.atan2(this.townAnchorPos.getZ() - pos.getZ(), this.townAnchorPos.getX() - pos.getX());
      }

      double[] ds = new double[]{0.0, 0.9, -0.9, 2.1, -2.1, Math.PI};
      int i = 0;

      for (int i2 = 0; i2 < ds.length && i < 2; i2++) {
         double d = this.wanderAngle + ds[(i2 + this.wanderOffsetIndex) % ds.length] + this.random.nextGaussian() * 0.28;
         double d2 = 14.0 + this.random.nextDouble() * 16.0;
         BlockPos pos2 = pos.offset((int)Math.round(Math.cos(d) * d2), 0, (int)Math.round(Math.sin(d) * d2));
         if (!this.chunkVisited(pos2) || this.wanderFails >= 2) {
            i++;
            List list = this.planPath(this.clampToTown(this.findStandingSpot(pos2)));
            if (list != null && list.size() >= 5) {
               this.wanderAngle = d;
               this.wanderFails = 0;
               this.wanderOffsetIndex = 0;
               this.setPath(list);
               return;
            }
         }
      }

      this.wanderFails++;
      this.wanderOffsetIndex = (this.wanderOffsetIndex + 2) % ds.length;
      this.wanderAngle = this.wanderAngle + ((Math.PI / 2) + this.random.nextDouble() * Math.PI);
      this.setPath(null);
   }

   private static long chunkKey(BlockPos arg) {
      return (long)(arg.getX() >> 4) << 32 ^ arg.getZ() >> 4 & 4294967295L;
   }

   private void markChunkVisited(BlockPos arg) {
      if (this.visitedChunks.size() > 512) {
         this.visitedChunks.clear();
      }

      this.visitedChunks.add(chunkKey(arg));
   }

   private boolean chunkVisited(BlockPos arg) {
      return this.visitedChunks.contains(chunkKey(arg));
   }

   private void walkTo(Vec3 arg) {
      this.neuroWalkTo(arg, false);
   }

   private void neuroWalkTo(Vec3 arg, boolean bl) {
      int i = this.neuroWalk.walkTo(this.mc, this.getPlayer(), this.getWorld(), arg, this.currentYaw, this.currentPitch, null, this.state == WardenPhase.ESCAPING, this.isWalkGuided(), this.walkModel());
      if (i != 0 && !this.isWalkGuided()) {
         BotWalkQueries.resetKeys();
      }

      this.movedKeys = true;
      this.botSteering = true;
   }

   private double horizDistSqr(BlockPos arg) {
      double d = this.getPlayer().getX() - (arg.getX() + 0.5);
      double d2 = this.getPlayer().getZ() - (arg.getZ() + 0.5);
      return d * d + d2 * d2;
   }

   private void followPathTick() {
      if (this.hasPath()) {
         if (!this.isWalkGuided() && this.idleWalkPause()) {
            BotWalkQueries.resetKeys();
            this.holdLook();
         } else {
            if (this.walkPlan == null) {
               WalkConstraints prz2 = new WalkConstraints();
               prz2.danger = this.getWardenSpots();
               prz2.radius = 7.0;
               prz2.avoid = this.avoidedChests();
               this.walkPlan = this.neuroWalk.plan(this.getWorld(), this.getPlayer(), this.botPath, this.pathTarget, prz2);
               if (this.walkPlan == null) {
                  this.botPath = null;
                  this.botPathIndex = 0;
                  return;
               }
            }

            Vec3 vec = this.lookTarget;
            this.lookTarget = null;
            int i = this.neuroWalk
               .follow(this.mc, this.getPlayer(), this.getWorld(), this.walkPlan, this.currentYaw, this.currentPitch, vec, this.state == WardenPhase.ESCAPING, this.isWalkGuided(), this.walkModel());
            if (i == 2) {
               List list = this.pathTarget != null ? this.planPath(this.pathTarget) : null;
               if (list != null && !list.isEmpty()) {
                  this.setPath(list);
               } else {
                  this.botPath = null;
                  this.botPathIndex = 0;
                  this.walkPlan = null;
                  this.repathCooldown = 0;
                  if (!this.isWalkGuided()) {
                     BotWalkQueries.resetKeys();
                  }
               }
            } else if (i == 1) {
               this.botPathIndex = this.botPath.size();
               this.walkPlan = null;
               if (!this.isWalkGuided()) {
                  BotWalkQueries.resetKeys();
               }
            } else {
               this.botPathIndex = Math.min(this.botPath.size() - 1, this.walkPlan.nodeIndex(this.neuroWalk.stride.at()));
               if (this.botPathIndex > this.bestNodeIndex) {
                  this.walkedNodes = this.walkedNodes + (this.botPathIndex - this.bestNodeIndex);
                  this.bestNodeIndex = this.botPathIndex;
                  this.noProgressTicks = 0;
                  if (this.walkedNodes >= 10) {
                     this.repathCount = 0;
                     this.lastNode = null;
                  }
               } else if (!this.isWalkGuided() && this.wasMoving && ++this.noProgressTicks > 90) {
                  this.noProgressTicks = 0;
                  this.onPathAborted(false);
                  BotWalkQueries.resetKeys();
                  return;
               }

               this.movedKeys = true;
               this.botSteering = true;
            }
         }
      }
   }

   private double standY() {
      LocalPlayer player = this.getPlayer();
      return !player.onGround() && !Double.isNaN(this.lastGroundY) ? this.lastGroundY : player.getY();
   }

   private boolean idleWalkPause() {
      if (this.idleWalkTicks > 0) {
         this.idleWalkTicks--;
         return true;
      } else if (this.idlePauseTicks > 0) {
         this.idlePauseTicks--;
         return false;
      } else if (this.state == WardenPhase.EXPLORING && this.targetChestPos == null) {
         this.idlePauseTicks = 2400 + this.random.nextInt(4200);
         this.idleWalkTicks = 8 + this.random.nextInt(26);
         return true;
      } else {
         return false;
      }
   }

   private boolean reachableOnFoot(Vec3 arg) {
      return this.pathClear(arg, true);
   }

   private boolean reachableJumping(Vec3 arg) {
      return this.pathClear(arg, false);
   }

   private boolean pathClear(Vec3 arg, boolean bl) {
      if (this.getWorld() != null && this.getPlayer() != null) {
         Vec3 vec = this.getPlayer().position();
         double d = arg.x - vec.x;
         double d2 = arg.z - vec.z;
         double d3 = Math.hypot(d, d2);
         if (d3 < 0.1) {
            return true;
         } else {
            double d4 = this.walkStandY();
            int i = (int)Math.ceil(d3 / 0.45);

            for (int i2 = 1; i2 <= i; i2++) {
               double d5 = (double)i2 / i;
               double d6 = vec.x + d * d5;
               double d7 = vec.z + d2 * d5;
               if (!this.boxClearAt(d6, d7, d4)) {
                  return false;
               }

               if (bl && this.blockPassable(BlockPos.containing(d6, d4 - 0.2, d7))) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private double walkStandY() {
      double d = this.standY();
      if (!this.hasPath()) {
         return d;
      } else {
         double d2 = BotWalkQueries.getStandY(this.botPath.get(this.botPathIndex));
         double d3 = d2 - d;
         return d3 > 0.0 && d3 <= 0.6 ? d2 : d;
      }
   }

   private boolean boxClearAt(double d, double e, double f) {
      return this.boxClear(new AABB(d - 0.31, f + 0.6, e - 0.31, d + 0.31, f + 1.8, e + 0.31));
   }

   private boolean boxClear(AABB arg) {
      for (VoxelShape voxelShape : this.getWorld().getBlockCollisions(this.getPlayer(), arg)) {
         if (!voxelShape.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private boolean blockPassable(BlockPos arg) {
      return this.getWorld().getBlockState(arg).getCollisionShape(this.getWorld(), arg).isEmpty();
   }

   private boolean isTrashItem(ItemStack arg) {
      if (!arg.isEmpty() && !arg.is(Items.GLASS_BOTTLE)) {
         return !this.isPotionOf(arg, true) && (!this.takeSpeedSetting.get() || !this.isPotionOf(arg, false)) ? !this.isLootable(arg) : false;
      } else {
         return true;
      }
   }

   private boolean isJunkItem(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else {
         return arg.is(Items.GLASS_BOTTLE) ? true : !this.isKeepItem(arg) && isBulkJunk(arg) && !this.isLootable(arg);
      }
   }

   private static boolean isBulkJunk(ItemStack arg) {
      Item item = arg.getItem();
      return item instanceof ShovelItem
         || item instanceof AxeItem
         || item instanceof BannerItem
         || item instanceof SmithingTemplateItem && !arg.is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
         || arg.is(Items.BLAZE_ROD)
         || arg.is(Items.ENCHANTED_BOOK)
         || arg.is(Items.TRIDENT)
         || arg.is(Items.NAME_TAG)
         || arg.is(Items.SCULK)
         || arg.is(Items.SCULK_SENSOR)
         || arg.is(Items.ENDER_CHEST)
         || arg.is(Items.REINFORCED_DEEPSLATE)
         || arg.is(Items.PUFFERFISH)
         || arg.is(Items.HONEY_BOTTLE)
         || arg.is(Items.FERMENTED_SPIDER_EYE)
         || arg.is(Items.ANVIL)
         || arg.is(Items.COOKED_PORKCHOP);
   }

   private boolean isKeepItem(ItemStack arg) {
      if (arg.isEmpty()) {
         return true;
      } else if (arg.is(Items.GOLDEN_CARROT) || arg.is(Items.TOTEM_OF_UNDYING) || arg.is(Items.MACE)) {
         return true;
      } else {
         return !this.isPotionOf(arg, true) && !this.isPotionOf(arg, false)
            ? arg.getItem().getDescriptionId().contains("_sword")
            : true;
      }
   }

   private boolean isDumpable(ItemStack arg) {
      if (this.isPotionOf(arg, true) || this.isPotionOf(arg, false)) {
         return true;
      } else {
         return arg.is(Items.GOLDEN_CARROT) ? this.itemCount(Items.GOLDEN_CARROT) <= this.targetFoodStacks : this.isKeepItem(arg) && !this.isLootable(arg);
      }
   }

   private boolean isPotionOf(ItemStack arg, boolean bl) {
      if (arg.isEmpty()) {
         return false;
      } else if (!arg.is(Items.POTION) && !arg.is(Items.SPLASH_POTION) && !arg.is(Items.LINGERING_POTION)) {
         return false;
      } else {
         PotionContents potionContentsComponent = (PotionContents)arg.get(DataComponents.POTION_CONTENTS);
         if (potionContentsComponent != null) {
            int i = 0;
            boolean flag = false;

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
               i++;
               if (statusEffectInstance.getEffect() == (bl ? MobEffects.INVISIBILITY : MobEffects.SPEED)) {
                  flag = true;
               }
            }

            if (i > 0) {
               return i == 1 && flag;
            }
         }

         String text = arg.getHoverName().getString().toLowerCase();
         return bl
            ? text.contains("невидим")
            : text.contains("скорост") || text.contains("speed");
      }
   }

   private int potionCount(boolean bl) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i2);
         if (this.isPotionOf(stack, bl)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private int itemCount(Item arg) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i2);
         if (stack.is(arg)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private int hotbarIndexOf(Predicate<ItemStack> predicate) {
      for (int i = 0; i < 9; i++) {
         if (predicate.test(this.getPlayer().getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private int inventoryIndexOf(Predicate<ItemStack> predicate) {
      for (int i = 9; i < 36; i++) {
         if (predicate.test(this.getPlayer().getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private int junkCount() {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         if (this.isJunkItem(this.getPlayer().getInventory().getItem(i2))) {
            i++;
         }
      }

      return i;
   }

   private int freeSlotCount() {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i2);
         if (stack.isEmpty() || this.isJunkItem(stack)) {
            i++;
         }
      }

      return i;
   }
}
