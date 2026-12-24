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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class AutoEndModule extends BotModule {
   private static final String OPTION_HOME = "Home";
   private static final String OPTION_WARP = "Warp";
   private static final List<BlockPos> EMPTY_WAYPOINTS = Collections.emptyList();
   private static final int[] ESCAPE_YAW_OFFSETS = new int[]{0, 45, -45, 90, -90, 135, -135, 180};
   private static final float EAT_LOOK_PITCH = -55.0F;
   private static final int STILLNESS_LIMIT_TICKS = 2400;
   private static final long LOBBY_DETECT_MILLIS = 6000L;
   private static final int mpy = 2;
   private static final int ACTION_TIMEOUT_TICKS = 200;
   private static final int MAX_CONSECUTIVE_FAILURES = 3;
   private static final int SHORT_ACTION_TIMEOUT_TICKS = 100;
   private static final float POTION_DRINK_PITCH = 86.0F;
   private final NumberSetting maxVases = this.add(new NumberSetting("Max vases", 10.0, 1.0, 30.0, 1.0));
   private final SetSetting lootList = this.add(new SetSetting("Loot list", ItemListKind.LOOT, LootItemCatalog.END_DEFAULTS));
   private final BoolSetting useBrush = this.add(new BoolSetting("Use brush", false));
   private final BoolSetting takeSpeed = this.add(new BoolSetting("Take speed", false));
   private final StringSetting saveEndCommand = this.add(new StringSetting("Save End", "an507", 32));
   private final StringSetting lootEndCommand = this.add(new StringSetting("Loot End", "an508", 120));
   private final EnumSetting teleportBy = this.add(
      new EnumSetting(
         "Teleport by", "Home", "Home", "Warp"
      )
   );
   private final StringSetting warpName = this.add(new StringSetting("Warp name", "end", 32));
   private final BoolSetting showRoute = this.add(new BoolSetting("Show route", false));
   private final ActionButtonsSetting neuroWalkingSetting = this.add(
      new ActionButtonsSetting(
         "Neuro walking",
         new ActionButton("Record and train", Icons.LAYERS, () -> NeuroStudioOverlay.openWalk("AutoEnd"))
      )
   );
   private static AutoEndModule mainInstance;
   private final LobbyDetector lobbyDetector = new LobbyDetector();
   private int lootAnarchyIndex = 0;
   private AutoEndPhase phase = AutoEndPhase.RESTOCK_AND_DUMP;
   private int brokenVases = 0;
   private long farmMillis = 0L;
   private long lastFarmTickMs = 0L;
   private int totalVases = 0;
   private int totalSand = 0;
   private int totalBrushes = 0;
   private int lastBrushCount = -1;
   private List<BlockPos> path = null;
   private int pathIndex = 0;
   private final Set<BlockPos> skippedTargets = new HashSet<>();
   private int potionRestockRetries = 0;
   private int carrotRestockTries = 0;
   private final List<String> restockOrder = new ArrayList<>(
      List.of("еда", "инвиз", "скорость")
   );
   private int carrotTarget = 3;
   private ContainerLootTask containerLootTask = null;
   private int lootTaskTicks = 0;
   private boolean dumpDone = false;
   private boolean foodRestocked = false;
   private boolean invisRestocked = false;
   private boolean speedRestocked = false;
   private BlockPos restockChestPos = null;
   private String restockKind = "";
   private int warpPhaseTicks = 0;
   private boolean warpHomeSent = false;
   private BlockPos warpCommandPos = null;
   private int portalWaitTicks = 0;
   private BlockPos vaseTarget = null;
   private int lootingTicks = 0;
   private BlockPos wanderDestPos = null;
   private int escapeTicks = 0;
   private int escapeYawIndex = 0;
   private int mrw = 0;
   private int strafeDirection = 1;
   private boolean botSteerActive = false;
   private BlockPos sandTarget = null;
   private int brushTicks = 0;
   private boolean brushEngaged = false;
   private int portalEnterTicks = 0;
   private int farmRunRetryDelay = 0;
   private int repathCooldown = 0;
   private int vaseSearchCooldown = 0;
   private int sandSearchCooldown = 0;
   private int restockRetryDelay = 0;
   private int targetPursuitTicks = 0;
   private Vec3 dropAnchorPos = null;
   private boolean newDropsAppeared = false;
   private final Set<Integer> ignoredDropIds = new HashSet<>();
   private final Set<Integer> preexistingDropIds = new HashSet<>();
   private int dropStallTicks = 0;
   private double dropBestDist = Double.MAX_VALUE;
   private int currentDropId = -1;
   private boolean lootWarpSettled = false;
   private int msr = 0;
   private int warpSettleTick = 0;
   private boolean inventoryHandlingPaused = false;
   private boolean collectingDrops = false;
   private int noDropTicks = 0;
   private int potionDrinkTicks = 0;
   private int noPathTicks = 0;
   private final Queue<Runnable> clickQueue = new LinkedList<>();
   private int clickPaceTicks = 0;
   private long lastChestClickMs = 0L;
   private int containerClickDelay = 0;
   private float lastHealth = 0.0F;
   private boolean wasFalling = false;
   private int postFallGraceTicks = 0;
   private int eatState = 0;
   private float preEatPitch = 0.0F;
   private int eatStateTicks = 0;
   private Vec3 stillnessCheckPos = null;
   private int stillnessTicks = 0;
   private int stillnessCooldown = 0;
   private final HumanAimController lookPlanner = new HumanAimController().neuro(BotScenario.END);
   private final SilentView view = SilentView.INSTANCE;
   private boolean silentViewOwned = false;
   private boolean aimPending = false;
   private boolean holdLookPending = false;
   private boolean relaxedAimRequested = false;
   private boolean tightAimEngaged = false;
   private float aimYaw = 0.0F;
   private float aimPitch = 0.0F;
   private float currentYaw = 0.0F;
   private float currentPitch = 0.0F;
   private Player trackedPlayer = null;
   private Vec3 trackedPlayerPos = null;
   private final Random random = new Random();
   private float lastPlayerYaw = 0.0F;
   private boolean endTickRan = false;
   private boolean humanAttackDown = false;
   private boolean humanUseDown = false;
   private int throwingTrash = 0;
   private int trashThrowRemaining = 0;
   private int trashThrowDelay = 0;
   private int trashThrowElapsed = 0;
   private int trashThrowTimeout = 0;
   private int lastThrownSlot = -1;
   private int clickQueueTicks = 0;
   private int quickDropSlot = -1;
   private int quickDropDelay = 0;
   private int quickDropCooldown = 0;
   private boolean quickDropPending = false;
   private int quickDropWaitTicks = 0;
   private int quickDropResult = 0;
   private int quickDropAttemptId = 0;
   private float quickDropRate = 0.0F;
   private boolean recentlyAtBase = false;
   private Level warpOriginLevel = null;
   private int baseLeaveDelayTicks = -1;
   private int postBaseTrashTicks = 0;
   private boolean inventoryClosePending = false;
   private boolean botKeysActive = false;
   private Vec3 lookAheadTarget = null;
   private double aimOffsetX = 0.0;
   private double aimOffsetY = 0.0;
   private double aimOffsetZ = 0.0;
   private int attackSuppressTicks = 0;
   private double aimTolerance = 0.0;
   private boolean tightAimMode = false;
   private int aimIdleTicks = 0;
   private int chestRayMissTicks = 0;
   private boolean directPathConfirmed = false;
   private int lookAroundTicks = 0;
   private int lookAroundCooldown = 0;
   private BlockPos crosshairAimPos = null;
   private final RouteWalker walkPlanner = new RouteWalker();
   private WalkTrackBuilder walkTrack = null;
   private ValueNoise2D pathNoise = null;
   private BlockPos pathNoiseTarget = null;
   private boolean humanSprintDown = false;
   private boolean humanShiftDown = false;
   private boolean aimEngaged = false;
   private final double[] turnDelta = new double[2];
   private double wanderAngle = Double.NaN;
   private int wanderFailures = 0;
   private int wanderOffsetIndex = 0;
   private final Set<Long> visitedChunks = new HashSet<>();
   private int deathRestartTicks = 0;
   private boolean deathPending = false;
   private String pendingDeathKiller = null;
   private int tickCounter = 0;
   private int lastPvpTick = 0;
   private final Map<ItemStack, Boolean> trashCache = new IdentityHashMap<>();
   private int trashCacheTick = -1;
   private int trashCacheVersion = -1;
   private int climbableTicks = 0;
   private float idleLookPitch = 10.0F;
   private int restockStartTick = 0;
   private int restockChestFails = 0;
   private BlockPos requestedChestPos = null;
   private long requestedChestMs = 0L;
   private int validatedChestId = -1;
   private int lastNotifyTick = -100000;
   private String statusNote = "";
   private Vec3 lastTickPos = null;
   private int notMovingTicks = 0;
   private int stuckEpisodes = 0;
   private int drinkingPotionIndex = -1;
   private int drinkStartTick = -100000;
   private final int[] lastPotionCounts = new int[]{-1, -1};
   private final int[] effectWaitTicks = new int[2];
   private final int[] drinkEffectDuration = new int[2];
   private final int[] knownEffectDuration = new int[2];
   private final int[] failedDrinkAttempts = new int[2];
   private final boolean[] potionUselessFlags = new boolean[2];
   private Level lootWarpLevel = null;
   private Player lootWarpPlayer = null;
   private Vec3 lootWarpPos = null;
   private int arrivalTick = -1;
   private volatile boolean alreadyConnectedSeen = false;
   private int warpRetryCount = 0;
   private int lastWarpRetryTick = 0;
   private int emptyTrips = 0;
   private int noEffectTrips = 0;
   private String lastFailReason = "";
   private boolean haltRequested = false;
   private boolean waitingForInvis = false;
   private volatile int deathMessageTick = -100000;
   private volatile String deathKillerName = null;
   private Player lastPlayerRef = null;
   private int playerChangedTick = -100000;

   public AutoEndModule() {
      super("AutoEnd", "Breaks End pots, keeps your loot", Category.PLAYER);
      this.warpName.visibleWhen(() -> "Warp".equals(this.teleportBy.get()));
      if (mainInstance == null) {
         mainInstance = this;
      }
   }

   @Override
   public boolean isMaintenance() {
      return false;
   }

   public static AutoEndModule mainInstance() {
      return mainInstance;
   }

   public static void onMessage(Component arg) {
      AutoEndModule mpq2 = mainInstance;
      if (mpq2 != null && mpq2.isEnabled() && arg != null) {
         mpq2.onChatMessage(arg.getString());
      }
   }

   public void copySettingsFrom(AutoEndModule arg) {
      if (arg != null && arg != this) {
         this.maxVases.set(arg.maxVases.get());
         this.lootList.set(arg.lootList.ids());
         this.useBrush.set(arg.useBrush.get());
         this.takeSpeed.set(arg.takeSpeed.get());
         this.saveEndCommand.set(arg.saveEndCommand.get());
         this.lootEndCommand.set(arg.lootEndCommand.get());
         this.teleportBy.set(arg.teleportBy.get());
         this.warpName.set(arg.warpName.get());
      }
   }

   public String getStateDescription() {
      if (!this.statusNote.isEmpty()) {
         return this.statusNote;
      } else {
         return this.phase == null ? "" : this.phase.label;
      }
   }

   public Setting[] botSettings() {
      return new Setting[]{this.saveEndCommand, this.lootEndCommand, this.teleportBy, this.warpName, this.maxVases, this.useBrush, this.takeSpeed};
   }

   public void onBotSettingChanged() {
   }

   public SetSetting lootList() {
      AutoEndModule mpq2 = mainInstance;
      return this.driver != null && mpq2 != null && mpq2 != this && !mpq2.isBotInstance() ? mpq2.lootList : this.lootList;
   }

   private boolean isWantedLoot(ItemStack arg) {
      return LootItemCatalog.picked(arg, this.lootList().ids());
   }

   public String queueNote() {
      return this.statusNote;
   }

   private Object anarchySlotKey() {
      return this.driver != null ? this.driver : AnarchySlotRegistry.MAIN;
   }

   public WalkBrain walkBrain() {
      return this.walkPlanner.brain();
   }

   public List<BlockPos> getBotPath() {
      return this.path;
   }

   public int getBotPathIndex() {
      return this.pathIndex;
   }

   public BlockPos getBotTarget() {
      if (this.vaseTarget != null) {
         return this.vaseTarget;
      } else {
         return this.sandTarget != null ? this.sandTarget : this.restockChestPos;
      }
   }

   public int getBrokenVases() {
      return this.brokenVases;
   }

   public long getFarmMillis() {
      return this.farmMillis;
   }

   public int getTotalVases() {
      return this.totalVases;
   }

   public int getTotalSand() {
      return this.totalSand;
   }

   public int getTotalBrushes() {
      return this.totalBrushes;
   }

   public void resetFarmStats() {
      this.farmMillis = 0L;
      this.totalVases = 0;
      this.totalSand = 0;
      this.totalBrushes = 0;
   }

   private String buildWarpCommand() {
      if (!"Warp".equals(this.teleportBy.get())) {
         return "home home";
      } else {
         String text = this.warpName.get();
         text = text == null ? "" : text.trim();

         while (text.startsWith("/")) {
            text = text.substring(1).trim();
         }

         if (text.toLowerCase().startsWith("warp ")) {
            text = text.substring(5).trim();
         }

         if (text.isEmpty()) {
            text = "end";
         }

         return "warp " + text;
      }
   }

   @Override
   protected void onEnable() {
      if (this.getPlayer() != null) {
         this.lastHealth = this.getPlayer().getHealth();
      }

      if (this.driver == null) {
         try {
            AutoWarden nxa2 = Jldlc.getInstance().getModuleManager().get(AutoWarden.class);
            if (nxa2 != null && nxa2.isEnabled()) {
               nxa2.setEnabled(false);
            }
         } catch (Exception exception) {
         }
      }

      this.capturePlayerSnapshot();
      this.visitedChunks.clear();
      this.wanderAngle = Double.NaN;
      this.wanderFailures = 0;
      this.lobbyDetector.reset();
      this.emptyTrips = 0;
      this.noEffectTrips = 0;
      this.haltRequested = false;
      this.waitingForInvis = false;
      this.deathMessageTick = -100000;
      this.lastPlayerRef = null;
      this.resetTripState();
      if (this.isInEnd()) {
         AnarchySlotRegistry.at(this.anarchySlotKey(), stripLeadingSlashes(this.currentLootCommand()));
         this.setPhase(AutoEndPhase.FARMING);
      } else if (this.getPlayer() != null && this.findRestockChest("сброс") != null) {
         AnarchySlotRegistry.at(this.anarchySlotKey(), stripLeadingSlashes(this.saveEndCommand.get()));
      }
   }

   @Override
   protected void onDisable() {
      this.resetTripState();
      this.releaseViewIfNeeded();
      if (this.driver == null) {
         RouteStatus.clear();
      }

      this.lastFarmTickMs = 0L;
      this.lastBrushCount = -1;
      AnarchySlotRegistry.cancel(this.anarchySlotKey());
      this.statusNote = "";
   }

   private void resetTripState() {
      this.setPhase(AutoEndPhase.RESTOCK_AND_DUMP);
      this.brokenVases = 0;
      this.path = null;
      this.pathIndex = 0;
      this.skippedTargets.clear();
      this.dumpDone = false;
      this.foodRestocked = false;
      this.invisRestocked = false;
      this.speedRestocked = false;
      this.restockChestPos = null;
      this.restockKind = "";
      this.potionRestockRetries = 0;
      this.resetRestockTrip();
      this.warpPhaseTicks = 0;
      this.warpHomeSent = false;
      this.warpCommandPos = null;
      this.portalWaitTicks = 0;
      this.vaseTarget = null;
      this.lootingTicks = 0;
      this.wanderDestPos = null;
      this.escapeTicks = 0;
      this.escapeYawIndex = 0;
      this.mrw = 0;
      this.strafeDirection = 1;
      this.sandTarget = null;
      this.brushTicks = 0;
      this.brushEngaged = false;
      this.stuckEpisodes = 0;
      this.portalEnterTicks = 0;
      this.lootWarpSettled = false;
      this.msr = 0;
      this.warpSettleTick = 0;
      this.inventoryHandlingPaused = false;
      this.collectingDrops = false;
      this.noDropTicks = 0;
      this.noPathTicks = 0;
      this.potionDrinkTicks = 0;
      this.drinkingPotionIndex = -1;
      this.resetPotionEffectTracking();
      this.arrivalTick = -1;
      this.warpRetryCount = 0;
      this.repathCooldown = 0;
      this.vaseSearchCooldown = 0;
      this.sandSearchCooldown = 0;
      this.restockRetryDelay = 0;
      this.targetPursuitTicks = 0;
      this.dropAnchorPos = null;
      this.newDropsAppeared = false;
      this.ignoredDropIds.clear();
      this.preexistingDropIds.clear();
      this.dropStallTicks = 0;
      this.dropBestDist = Double.MAX_VALUE;
      this.currentDropId = -1;
      if (this.mc.gameMode != null) {
         this.mc.gameMode.stopDestroyBlock();
      }

      CrosshairOverride.clear();
      this.crosshairAimPos = null;
      this.lookAheadTarget = null;
      this.closeInventoryIfNeeded();
      this.throwingTrash = 0;
      this.trashThrowRemaining = 0;
      this.trashThrowDelay = 0;
      this.trashThrowElapsed = 0;
      this.trashThrowTimeout = 0;
      this.lastThrownSlot = -1;
      this.resetQuickDrop();
      this.quickDropCooldown = 0;
      this.quickDropRate = 0.0F;
      this.recentlyAtBase = false;
      this.warpOriginLevel = null;
      this.baseLeaveDelayTicks = -1;
      this.postBaseTrashTicks = 0;
      this.lookAroundTicks = 0;
      this.lookAroundCooldown = 1200 + this.random.nextInt(3000);
      this.attackSuppressTicks = 0;
      this.walkPlanner.reset();
      this.walkTrack = null;
      this.aimTolerance = 0.0;
      this.tightAimMode = false;
      this.aimIdleTicks = 0;
      this.chestRayMissTicks = 0;
      this.deathPending = false;
      this.pendingDeathKiller = null;
      this.deathRestartTicks = 0;
      this.clickQueue.clear();
      this.containerLootTask = null;
      this.lootTaskTicks = 0;
      this.containerClickDelay = 0;
      this.wasFalling = false;
      this.postFallGraceTicks = 0;
      this.eatState = 0;
      this.eatStateTicks = 0;
      this.stillnessTicks = 0;
      this.stillnessCheckPos = null;
      this.climbableTicks = 0;
      this.restockChestFails = 0;
      this.requestedChestPos = null;
      this.validatedChestId = -1;
      this.releaseBotOnlyKeys();
   }

   private void holdUseWithSneak() {
      this.holdUseKey(true);
   }

   private void holdUseKey(boolean bl) {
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

   private boolean aimAtPitch(float f) {
      this.setAim(this.aimPending ? this.aimYaw : this.lookPlanner.intentYaw(), f);
      return Math.abs(this.lookPlanner.intentPitch() - f) <= 0.75F;
   }

   private boolean handleEating() {
      boolean flag = this.getPlayer().getFoodData().getFoodLevel() < 18;
      int i = this.findHotbarItemSlot(Items.GOLDEN_CARROT);
      boolean flag2 = this.hasActivePath();
      if (this.eatState == 0) {
         if (!flag || i == -1) {
            if (this.mc.options.keyUse.isDown() && this.phase != AutoEndPhase.BRUSHING_SAND) {
               this.releaseUseKey();
               if (this.getPlayer().getMainHandItem().getItem() == Items.GOLDEN_CARROT) {
                  this.selectSafeHotbarSlot();
               }
            }

            return false;
         }

         this.preEatPitch = this.lookPlanner.intentPitch();
         this.eatState = flag2 ? 2 : 1;
         this.eatStateTicks = 0;
      }

      if (this.eatState != 3 && (!flag || i == -1)) {
         this.releaseUseKey();
         this.eatState = flag2 ? 0 : 3;
         if (this.eatState == 0) {
            this.selectSafeHotbarSlot();
            return false;
         }
      }

      switch (this.eatState) {
         case 1:
            this.releaseUseKey();
            if (flag2 || this.aimAtPitch(-55.0F)) {
               this.eatState = 2;
               this.eatStateTicks = 0;
            }
            break;
         case 2:
            if (!flag2) {
               this.aimAtPitch(-55.0F);
            }

            this.getPlayer().getInventory().setSelectedSlot(i);
            this.holdUseKey(!flag2);
            this.eatStateTicks++;
            if (this.eatStateTicks > 200) {
               this.releaseUseKey();
               this.eatState = 3;
            }
            break;
         case 3:
            this.releaseUseKey();
            if (flag2 || this.aimAtPitch(this.preEatPitch)) {
               this.eatState = 0;
               this.selectSafeHotbarSlot();
               return false;
            }
      }

      return true;
   }

   private void walkWhileEating() {
      if (this.hasActivePath()) {
         this.followPath();
         this.mc.options.keySprint.setDown(false);
         this.mc.options.keyJump.setDown(false);
      } else {
         BotWalkQueries.resetKeys();
         this.requestLookHold();
      }
   }

   private void resetEatingState() {
      this.releaseUseKey();
      this.eatState = 0;
      this.eatStateTicks = 0;
   }

   private boolean isHoldUseItem(ItemStack arg) {
      return arg.isEmpty()
         ? false
         : arg.getItem() == Items.GOLDEN_CARROT || arg.getItem() == Items.WATER_BUCKET || this.isInvisibilityPotion(arg) || this.isSpeedPotion(arg);
   }

   private void setPhase(AutoEndPhase arg) {
      if (this.phase != arg) {
         this.phase = arg;
         this.statusNote = "";
      }
   }

   private void handleDeath(String string) {
      if (!this.deathPending) {
         this.deathPending = true;
         this.deathRestartTicks = 0;
         this.lootAnarchyIndex++;
      }

      if (string != null && this.pendingDeathKiller == null) {
         this.pendingDeathKiller = string;
      }
   }

   public void onChatMessage(String string) {
      String text = string.toLowerCase();
      if ((
            text.contains("помяним")
               || text.contains("помянем")
               || text.contains("вы погибли")
               || text.contains("вас убил")
               || text.contains("смерть на координатах")
         )
         && this.isEnabled()) {
         String text2 = null;
         if (text.contains("убил ")) {
            String[] texts = string.split("убил ");
            if (texts.length > 1) {
               text2 = texts[1].split(" ")[0].replaceAll("[^a-zA-Z0-9_]", "");
               if (text2.isEmpty() && texts.length > 2) {
                  text2 = texts[2].split(" ")[0].replaceAll("[^a-zA-Z0-9_]", "");
               }
            }
         }

         this.deathKillerName = text2;
         this.deathMessageTick = this.tickCounter;
      }

      boolean flag = text.contains("уже")
            && (
               text.contains("сервер")
                  || text.contains("подключ")
                  || text.contains("находит")
            )
         || text.contains("already connected");
      if (this.phase == AutoEndPhase.WARPING_TO_LOOT_BASE && !this.warpHomeSent && flag) {
         this.alreadyConnectedSeen = true;
      }

      if (flag && (this.phase == AutoEndPhase.WARPING_TO_SAVE_BASE || this.phase == AutoEndPhase.TELEPORT_TO_SAVE)) {
         this.lobbyDetector.dismiss(this.getWorld());
      }
   }

   private void trackPlayerChange() {
      LocalPlayer player = this.getPlayer();
      if (player != this.lastPlayerRef) {
         this.playerChangedTick = this.tickCounter;
      }

      this.lastPlayerRef = player;
   }

   private void checkDeathDetected() {
      int i = this.deathMessageTick;
      if (this.tickCounter - i <= 100) {
         LocalPlayer player = this.getPlayer();
         boolean flag = player.isDeadOrDying() || player.getHealth() <= 0.0F;
         boolean flag2 = this.phase == AutoEndPhase.TELEPORT_TO_LOOT
            || this.phase == AutoEndPhase.TELEPORT_TO_SAVE
            || this.phase == AutoEndPhase.WARPING_TO_SAVE_BASE
            || this.phase == AutoEndPhase.WARPING_TO_LOOT_BASE && (this.arrivalTick < 0 || this.warpPhaseTicks - this.arrivalTick < 100);
         boolean flag3 = !flag2 && this.playerChangedTick >= i - 100;
         if (flag || flag3) {
            this.deathMessageTick = -100000;
            this.handleDeath(this.deathKillerName);
         }
      }
   }

   private boolean hasLongInvisibility() {
      MobEffectInstance statusEffectInstance = this.getPlayer().getEffect(MobEffects.INVISIBILITY);
      return statusEffectInstance != null ? statusEffectInstance.getDuration() > 600 : false;
   }

   private boolean hasLongSpeed() {
      MobEffectInstance statusEffectInstance = this.getPlayer().getEffect(MobEffects.SPEED);
      return statusEffectInstance != null ? statusEffectInstance.getDuration() > 600 : false;
   }

   private int potionEffectDuration(boolean bl) {
      MobEffectInstance statusEffectInstance = this.getPlayer().getEffect(bl ? MobEffects.INVISIBILITY : MobEffects.SPEED);
      return statusEffectInstance == null ? 0 : (statusEffectInstance.isInfiniteDuration() ? Integer.MAX_VALUE : statusEffectInstance.getDuration());
   }

   private boolean shouldDrinkPotion(boolean bl) {
      int i = bl ? 0 : 1;
      if (!this.potionUselessFlags[i] && this.effectWaitTicks[i] <= 0 && this.countPotions(bl) != 0) {
         int i2 = this.knownEffectDuration[i] > 0 ? Math.min(600, this.knownEffectDuration[i] * 3 / 4) : 600;
         return this.potionEffectDuration(bl) <= i2;
      } else {
         return false;
      }
   }

   private void updatePotionEffectTracking() {
      for (int i = 0; i < 2; i++) {
         boolean flag = i == 0;
         int i2 = this.countPotions(flag);
         int i3 = this.potionEffectDuration(flag);
         if (this.lastPotionCounts[i] >= 0 && i2 < this.lastPotionCounts[i] && this.drinkingPotionIndex == i && this.tickCounter - this.drinkStartTick <= 3) {
            this.effectWaitTicks[i] = 60;
            this.drinkEffectDuration[i] = i3;
            this.failedDrinkAttempts[i] = 0;
         }

         this.lastPotionCounts[i] = i2;
         if (this.effectWaitTicks[i] > 0) {
            if (i3 > this.drinkEffectDuration[i]) {
               this.effectWaitTicks[i] = 0;
               this.knownEffectDuration[i] = i3;
               if (i == 0) {
                  this.noEffectTrips = 0;
               }
            } else if (--this.effectWaitTicks[i] == 0) {
               this.markPotionUseless(i);
            }
         }
      }
   }

   private void markPotionUseless(int i) {
      if (!this.potionUselessFlags[i]) {
         this.potionUselessFlags[i] = true;
         if (i == 0) {
            this.noEffectTrips++;
            this.lastFailReason = Localization.s(
               "the invisibility potion gives no effect",
               "зелье невидимости не действует"
            );
         }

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

   private void resetPotionEffectTracking() {
      for (int i = 0; i < 2; i++) {
         this.effectWaitTicks[i] = 0;
         this.potionUselessFlags[i] = false;
         this.failedDrinkAttempts[i] = 0;
      }
   }

   private void recordEmptyTrip(String string) {
      this.emptyTrips++;
      this.lastFailReason = string;
   }

   private boolean shouldStopAfterEmptyTrips() {
      int i = Math.max(this.emptyTrips, this.noEffectTrips);
      if (i < 3) {
         return false;
      } else {
         if (!this.haltRequested) {
            this.notifyUser(
               Localization.s(
                  "Stopped: "
                     + i
                     + " trips in a row came back with nothing ("
                     + this.lastFailReason
                     + "). Check the potions, the warp / home and the anarchies, then turn it on again",
                  "Остановлен: "
                     + i
                     + " захода подряд впустую ("
                     + this.lastFailReason
                     + "). Проверь зелья, варп / хом и анархии и включи снова"
               ),
               false
            );
            this.haltRequested = true;
         }

         return true;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.tickCounter++;
      if (this.isNotInWorld()) {
         if (this.silentViewOwned) {
            this.silentViewOwned = false;
            if (this.driver == null) {
               this.view.reset();
            }
         }

         this.trackedPlayer = null;
         this.trackedPlayerPos = null;
         this.endTickRan = false;
         this.humanAttackDown = false;
         this.humanUseDown = false;
         CrosshairOverride.clear();
         this.lastFarmTickMs = 0L;
         this.lastBrushCount = -1;
      } else if (this.haltRequested) {
         this.haltRequested = false;
         BotWalkQueries.resetKeys();
         if (this.driver != null) {
            this.setBotRunning(false);
            this.driver.halted();
         } else {
            this.setEnabled(false);
         }
      } else {
         this.updateFarmMillis();
         this.updateBrushCount();
         AnarchySlotRegistry.keep(this.anarchySlotKey());
         this.checkPlayerChanged();
         this.lastPlayerYaw = this.getPlayer().getYRot();
         this.endTickRan = true;
         this.walkPlanner.beginTick();
         boolean flag = this.isWalkGuideActive();
         if (flag && this.mc.options != null) {
            this.humanSprintDown = this.mc.options.keySprint.isDown();
            this.humanShiftDown = this.mc.options.keyShift.isDown();
         }

         try {
            this.mainTick();
         } finally {
            if (flag) {
               this.restoreHumanKeys();
            }

            this.applyLook();
            if (this.throwingTrash > 0 && this.mc.options != null) {
               this.mc.options.keyAttack.setDown(false);
               this.mc.options.keyUse.setDown(false);
            }

            this.repressHeldKeys();
            this.humanAttackDown = this.mc.options != null && this.mc.options.keyAttack.isDown();
            this.humanUseDown = this.mc.options != null && this.mc.options.keyUse.isDown();
            if (this.driver == null) {
               RouteStatus.publish(this.walkPlanner.shown(), this.walkPlanner.shownAt(), flag, flag && this.isInteractionBusy(), this.showRoute.get(), this.getName());
            }
         }
      }
   }

   private boolean isWalkGuideActive() {
      return this.driver == null && mainInstance == this && this.isEnabled() && TrainingCoordinator.walkGuide();
   }

   private boolean isInteractionBusy() {
      return this.aimEngaged || this.getPlayer().isUsingItem() || this.isContainerBusy() || this.containerLootTask != null || this.inventoryClosePending || this.mc.screen != null;
   }

   private int scaledTimeout(int i) {
      return this.isWalkGuideActive() ? i * 3 : i;
   }

   private WalkModel walkModel() {
      return NeuroRotation.walkModel(BotScenario.END);
   }

   private void restoreHumanKeys() {
      Options options = this.mc.options;
      if (options != null && !this.isContainerBusy() && this.containerLootTask == null && !this.inventoryClosePending) {
         KeyMapping[] keyBindings = new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump};

         for (KeyMapping keyBinding : keyBindings) {
            keyBinding.setDown(this.heldByHuman(keyBinding));
         }

         if ((Boolean)options.toggleSprint().get()) {
            if (options.keySprint.isDown() != this.humanSprintDown) {
               options.keySprint.setDown(true);
            }
         } else {
            options.keySprint.setDown(this.heldByHuman(options.keySprint));
         }

         if ((Boolean)options.toggleCrouch().get()) {
            if (options.keyShift.isDown() != this.humanShiftDown) {
               options.keyShift.setDown(true);
            }
         } else {
            options.keyShift.setDown(this.heldByHuman(options.keyShift));
         }
      }
   }

   private void updateFarmMillis() {
      long l = System.currentTimeMillis();
      if (this.lastFarmTickMs != 0L) {
         long l2 = l - this.lastFarmTickMs;
         if (l2 > 0L && l2 < 5000L) {
            this.farmMillis += l2;
         }
      }

      this.lastFarmTickMs = l;
   }

   private void updateBrushCount() {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = 0;

      for (int i2 = 0; i2 < playerInventory.getContainerSize(); i2++) {
         ItemStack stack = playerInventory.getItem(i2);
         if (isUnbreakableBrush(stack)) {
            i += stack.getCount();
         }
      }

      boolean flag = this.phase == AutoEndPhase.FARMING
         || this.phase == AutoEndPhase.LOOTING_VASE
         || this.phase == AutoEndPhase.FARMING_SAND
         || this.phase == AutoEndPhase.BRUSHING_SAND
         || this.phase == AutoEndPhase.LOOTING_SAND
         || this.phase == AutoEndPhase.CHECK_PVP_COOLDOWN
         || this.phase == AutoEndPhase.ESCAPING
         || this.phase == AutoEndPhase.RUN_TO_FARM_COORDS;
      boolean flag2 = this.getPlayer().containerMenu != this.getPlayer().inventoryMenu;
      if (this.lastBrushCount >= 0 && i > this.lastBrushCount && flag && !flag2) {
         this.totalBrushes = this.totalBrushes + (i - this.lastBrushCount);
      }

      this.lastBrushCount = i;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (this.mc.options != null) {
         this.mc.options.keyAttack.setDown(this.humanAttackDown);
         this.mc.options.keyUse.setDown(this.humanUseDown);

         while (this.mc.options.keyAttack.consumeClick()) {
         }

         while (this.mc.options.keyUse.consumeClick()) {
         }

         if (this.throwingTrash > 0) {
            this.silenceMovement();
         }

         if (this.mc.player != null && this.mc.level != null) {
            if (this.driver == null && !this.botKeysActive && this.endTickRan && this.silentViewOwned && this.throwingTrash == 0) {
               this.view.remapHumanKeys(this.mc, this.view.cameraYaw(this.mc.player), this.currentYaw);
            }

            CrosshairOverride.applyOwn(this.mc);
         }
      }
   }

   private void repressHeldKeys() {
      if (this.mc.options != null && this.throwingTrash <= 0) {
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

   private void releaseBotOnlyKeys() {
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

   private void mainTick() {
      this.lookAheadTarget = null;
      this.botKeysActive = false;
      this.botSteerActive = false;
      if (this.repathCooldown > 0) {
         this.repathCooldown--;
      }

      if (this.quickDropCooldown > 0) {
         this.quickDropCooldown--;
      }

      this.quickDropRate *= 0.99F;
      if (this.vaseSearchCooldown > 0) {
         this.vaseSearchCooldown--;
      }

      if (this.sandSearchCooldown > 0) {
         this.sandSearchCooldown--;
      }

      if (this.restockRetryDelay > 0) {
         this.restockRetryDelay--;
      }

      this.updateBaseTransition();
      this.trackPlayerChange();
      this.checkDeathDetected();
      this.updatePotionEffectTracking();
      if (this.deathPending) {
         this.deathRestartTicks++;
         if (this.deathRestartTicks >= 40) {
            this.deathPending = false;
            this.resetTripState();
            this.setPhase(AutoEndPhase.TELEPORT_TO_SAVE);
         }
      } else if (this.phase != AutoEndPhase.TELEPORT_TO_SAVE
         && this.phase != AutoEndPhase.WARPING_TO_SAVE_BASE
         && this.lobbyDetector.check(this.getPlayer(), System.currentTimeMillis(), 6000L)) {
         AnarchySlotRegistry.leave(this.anarchySlotKey());
         this.resetTripState();
         this.setPhase(AutoEndPhase.TELEPORT_TO_SAVE);
         this.notifyUser("В лобби (компас в слотах) — иду на сейв " + stripLeadingSlashes(this.saveEndCommand.get()), false);
      } else if (!this.checkStillnessWatchdog()) {
         boolean flag = this.phase != AutoEndPhase.WARPING_TO_LOOT_BASE && this.phase != AutoEndPhase.WARPING_TO_SAVE_BASE && this.phase != AutoEndPhase.RESTOCK_AND_DUMP;
         if (this.lastTickPos != null
            && this.getPlayer().position().distanceToSqr(this.lastTickPos) < 1.0E-4
            && flag
            && this.lookAroundTicks <= 0
            && this.throwingTrash == 0
            && !this.isWalkGuideActive()
            && (this.mc.options.keyUp.isDown() || this.path != null)) {
            this.notMovingTicks++;
            if (this.notMovingTicks > 6 && this.getPlayer().onGround() && BotWalkQueries.isJumpUseful(this.currentMoveYaw())) {
               this.mc.options.keyJump.setDown(true);
            }

            if (this.notMovingTicks > 16) {
               this.path = null;
               this.pathIndex = 0;
               this.repathCooldown = 0;
               this.notMovingTicks = 0;
               this.stuckEpisodes++;
               if (this.stuckEpisodes >= 3) {
                  this.stuckEpisodes = 0;
                  if (this.vaseTarget != null) {
                     this.abandonVaseTarget(true);
                  } else if (this.sandTarget != null) {
                     this.abandonSandTarget(true);
                  }
               }
            }
         } else {
            if (this.notMovingTicks > 0) {
               this.stuckEpisodes = 0;
            }

            this.notMovingTicks = 0;
            this.lastTickPos = this.getPlayer().position();
         }

         this.climbableTicks = BotWalkQueries.onClimbable(this.getPlayer()) ? this.climbableTicks + 1 : 0;
         if (this.mc.screen instanceof AbstractSignEditScreen) {
            this.mc.screen.onClose();
         } else if (this.phase != AutoEndPhase.RESTOCK_AND_DUMP && this.mc.screen instanceof AbstractContainerScreen && !(this.mc.screen instanceof InventoryScreen)) {
            this.releaseUseKey();
            this.mc.player.closeContainer();
         } else {
            this.mc.options.keyShift.setDown(this.mc.options.keyUse.isDown() && this.isHoldUseItem(this.getPlayer().getMainHandItem()) && !this.hasActivePath());
            if (!(this.getPlayer().getHealth() <= 0.0F) && !this.getPlayer().isDeadOrDying()) {
               if (this.postFallGraceTicks > 0) {
                  this.postFallGraceTicks--;
               }

               if (this.getPlayer().fallDistance > 3.0) {
                  this.wasFalling = true;
               } else if (this.wasFalling) {
                  this.wasFalling = false;
                  this.postFallGraceTicks = 6;
               }

               float f = this.getPlayer().getHealth();
               if (f < this.lastHealth
                  && this.postFallGraceTicks <= 0
                  && this.phase != AutoEndPhase.ESCAPING
                  && this.phase != AutoEndPhase.TELEPORT_TO_SAVE
                  && this.phase != AutoEndPhase.WARPING_TO_SAVE_BASE
                  && this.phase != AutoEndPhase.RESTOCK_AND_DUMP
                  && this.phase != AutoEndPhase.WARPING_TO_LOOT_BASE
                  && this.isInEnd()) {
                  this.setPhase(AutoEndPhase.ESCAPING);
                  this.escapeTicks = 0;
                  this.escapeYawIndex = 0;
                  this.mrw = 0;
                  this.path = null;
                  this.pathIndex = 0;
               }

               this.lastHealth = f;
               if (this.isPvpModeActive()) {
                  this.lastPvpTick = this.tickCounter;
               }

               if (!this.inventoryHandlingPaused && !this.mc.options.keyUse.isDown()) {
                  this.stowHotbarLoot();
                  this.manageTrashItems();
                  if (this.quickDropSlot == -1 && !this.isContainerBusy() && !this.inventoryClosePending && this.phase != AutoEndPhase.BRUSHING_SAND && this.phase != AutoEndPhase.ESCAPING) {
                     ItemStack stack = this.getPlayer().getMainHandItem();
                     if (!stack.isEmpty()
                        && !stack.getItem().getDescriptionId().contains("sword")
                        && !stack.getItem().getDescriptionId().contains("mace")
                        && stack.getItem() != Items.GOLDEN_CARROT
                        && !this.isInvisibilityPotion(stack)
                        && !this.isSpeedPotion(stack)) {
                        this.selectSafeHotbarSlot();
                     }
                  }
               } else {
                  this.resetQuickDrop();
               }

               if (this.throwingTrash > 0) {
                  this.driveTrashThrowing();
                  if (this.throwingTrash > 0) {
                     BotWalkQueries.resetKeys();
                     return;
                  }
               }

               if (this.containerClickDelay > 0) {
                  this.containerClickDelay--;
               } else if (this.containerLootTask != null) {
                  BotWalkQueries.resetKeys();
                  this.driveContainerLootTask();
               } else if (!this.clickQueue.isEmpty()) {
                  BotWalkQueries.resetKeys();
                  if (++this.clickQueueTicks > 400) {
                     this.clickQueue.clear();
                     this.clickPaceTicks = 0;
                     this.clickQueueTicks = 0;
                     this.stashCarriedItem();
                     if (this.mc.player != null && this.mc.screen != null) {
                        this.mc.player.closeContainer();
                     }
                  } else {
                     this.clickPaceTicks++;
                     boolean flag4 = this.mc.screen instanceof ContainerScreen;
                     if (this.clickPaceTicks >= (flag4 ? 4 : 2)) {
                        this.clickQueue.poll().run();
                        this.clickPaceTicks = 0;
                        this.containerClickDelay = flag4 ? 2 + this.random.nextInt(5) : 1 + this.random.nextInt(3);
                     }
                  }
               } else {
                  this.clickQueueTicks = 0;
                  if (this.throwingTrash == 0) {
                     this.closeInventoryIfNeeded();
                  }

                  if (!this.inventoryHandlingPaused && this.phase != AutoEndPhase.ESCAPING && this.isInEnd()) {
                     boolean flag3 = this.shouldDrinkPotion(true);
                     boolean flag2 = this.takeSpeed.get() && this.shouldDrinkPotion(false);
                     if (flag3 || flag2) {
                        int i = -1;
                        if (flag3) {
                           i = this.findInvisHotbarSlot();
                           if (i == -1) {
                              int i2 = this.findInvisPotionSlot();
                              if (i2 != -1 && this.clickQueue.isEmpty()) {
                                 this.queueSwapToHotbar(i2);
                              }

                              if (i2 != -1) {
                                 return;
                              }

                              flag3 = false;
                           }
                        }

                        if (!flag3 && flag2) {
                           i = this.findSpeedHotbarSlot();
                           if (i == -1) {
                              int i3 = this.findSpeedPotionSlot();
                              if (i3 != -1 && this.clickQueue.isEmpty()) {
                                 this.queueSwapToHotbar(i3);
                              }

                              if (i3 != -1) {
                                 return;
                              }

                              flag2 = false;
                           }
                        }

                        if (i != -1) {
                           BotWalkQueries.resetKeys();
                           if (this.getPlayer().getInventory().getSelectedSlot() != i) {
                              this.getPlayer().getInventory().setSelectedSlot(i);
                              this.releaseUseKey();
                              this.potionDrinkTicks = 0;
                              return;
                           }

                           int i4 = flag3 ? 0 : 1;
                           this.potionDrinkTicks++;
                           if (this.getPlayer().getInventory().getItem(i).is(Items.POTION) || this.aimAtPitch(86.0F) && !(this.currentPitch < 78.0F)) {
                              this.drinkingPotionIndex = i4;
                              this.drinkStartTick = this.tickCounter;
                              this.holdUseWithSneak();
                              if (!this.getPlayer().isUsingItem() && this.potionDrinkTicks % 5 == 0) {
                                 CrosshairOverride.later(() -> {
                                    if (this.mc.player != null && this.mc.gameMode != null && !this.mc.player.isUsingItem()) {
                                       this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
                                    }
                                 });
                              }

                              if (this.potionDrinkTicks > 100) {
                                 this.releaseUseKey();
                                 this.discardGlassBottles();
                                 this.potionDrinkTicks = 0;
                                 if (++this.failedDrinkAttempts[i4] >= 3) {
                                    this.markPotionUseless(i4);
                                 }
                              }

                              return;
                           }

                           this.releaseUseKey();
                           if (this.potionDrinkTicks > 100) {
                              this.potionDrinkTicks = 0;
                              if (++this.failedDrinkAttempts[i4] >= 3) {
                                 this.markPotionUseless(i4);
                              }
                           }

                           return;
                        }
                     }

                     if (this.potionDrinkTicks > 0) {
                        this.releaseUseKey();
                        this.discardGlassBottles();
                        this.potionDrinkTicks = 0;
                        this.drinkingPotionIndex = -1;
                        if (this.quickDropSlot == -1) {
                           this.selectSafeHotbarSlot();
                        }
                     }
                  }

                  if (!this.inventoryHandlingPaused && this.phase != AutoEndPhase.ESCAPING) {
                     if (this.handleEating()) {
                        this.walkWhileEating();
                        return;
                     }
                  } else if (this.eatState != 0) {
                     this.resetEatingState();
                  }

                  if (this.useBrush.get() && this.hasUsableBrush() && (this.phase == AutoEndPhase.FARMING || this.phase == AutoEndPhase.LOOTING_VASE)) {
                     this.mc.options.keyAttack.setDown(false);
                     this.mc.options.keyUse.setDown(false);
                     if (this.mc.gameMode != null) {
                        this.mc.gameMode.stopDestroyBlock();
                     }

                     this.vaseTarget = null;
                     this.collectingDrops = false;
                     this.targetPursuitTicks = 0;
                     this.noPathTicks = 0;
                     this.path = null;
                     this.pathIndex = 0;
                     this.setPhase(AutoEndPhase.FARMING_SAND);
                  }

                  if ((
                        this.phase == AutoEndPhase.FARMING
                           || this.phase == AutoEndPhase.FARMING_SAND
                           || this.phase == AutoEndPhase.LOOTING_VASE
                           || this.phase == AutoEndPhase.LOOTING_SAND
                           || this.phase == AutoEndPhase.BRUSHING_SAND
                           || this.phase == AutoEndPhase.RUN_TO_FARM_COORDS
                     )
                     && !this.isInEnd()) {
                     if (this.tickCounter % 60 == 0) {
                        this.setPhase(AutoEndPhase.TELEPORT_TO_SAVE);
                     }
                  } else if (!flag || this.phase == AutoEndPhase.ENTER_PORTAL || this.isWalkGuideActive() || !this.escapeClimbable()) {
                     switch (this.phase) {
                        case RESTOCK_AND_DUMP:
                           this.tickRestockAndDump();
                           break;
                        case TELEPORT_TO_LOOT:
                           this.tickTeleportToLoot();
                           break;
                        case WARPING_TO_LOOT_BASE:
                           this.tickWarpingToLootBase();
                           break;
                        case ENTER_PORTAL:
                           this.tickEnterPortal();
                           break;
                        case RUN_TO_FARM_COORDS:
                           this.tickRunToFarmCoords();
                           break;
                        case FARMING:
                           this.tickFarming();
                           break;
                        case LOOTING_VASE:
                           this.tickLootingVase();
                           break;
                        case FARMING_SAND:
                           this.tickFarmingSand();
                           break;
                        case BRUSHING_SAND:
                           this.tickBrushingSand();
                           break;
                        case LOOTING_SAND:
                           this.tickLootingSand();
                           break;
                        case CHECK_PVP_COOLDOWN:
                           this.tickCheckPvpCooldown();
                           break;
                        case TELEPORT_TO_SAVE:
                           this.tickTeleportToSave();
                           break;
                        case WARPING_TO_SAVE_BASE:
                           this.tickWarpingToSaveBase();
                           break;
                        case ESCAPING:
                           this.tickEscaping();
                     }

                     if (!this.isWalkGuideActive()) {
                        this.unstuckWhenBlocked(flag);
                     }
                  }
               }
            } else {
               if (this.phase != AutoEndPhase.TELEPORT_TO_SAVE && this.phase != AutoEndPhase.WARPING_TO_SAVE_BASE && !this.deathPending) {
                  this.handleDeath(null);
               }
            }
         }
      }
   }

   private boolean checkStillnessWatchdog() {
      if (this.stillnessCooldown > 0) {
         this.stillnessCooldown--;
      }

      Vec3 vec = this.getPlayer().position();
      if (this.stillnessCheckPos != null && !(vec.distanceToSqr(this.stillnessCheckPos) > 2.25)) {
         this.stillnessTicks++;
         if (this.phase == AutoEndPhase.RESTOCK_AND_DUMP && this.waitingForInvis) {
            this.stillnessTicks = 0;
            return false;
         } else if (this.stillnessTicks >= 2400 && this.stillnessCooldown <= 0) {
            BotWalkQueries.resetKeys();
            this.releaseUseKey();
            if (this.mc.player != null && this.mc.screen != null) {
               this.mc.player.closeContainer();
            }

            if (this.phase == AutoEndPhase.WARPING_TO_LOOT_BASE
               || this.phase == AutoEndPhase.ENTER_PORTAL
               || this.phase == AutoEndPhase.RUN_TO_FARM_COORDS
               || this.phase == AutoEndPhase.RESTOCK_AND_DUMP
               || this.phase == AutoEndPhase.WARPING_TO_SAVE_BASE) {
               this.recordEmptyTrip(
                  Localization.s("stood still for 2 minutes", "стоял на месте 2 минуты")
               );
               if (this.shouldStopAfterEmptyTrips()) {
                  return true;
               }
            }

            this.resetTripState();
            this.stillnessCheckPos = vec;
            this.stillnessCooldown = 600;
            this.setPhase(AutoEndPhase.TELEPORT_TO_SAVE);
            return true;
         } else {
            return false;
         }
      } else {
         this.stillnessCheckPos = vec;
         this.stillnessTicks = 0;
         return false;
      }
   }

   private void unstuckWhenBlocked(boolean bl) {
      boolean flag = this.mc.options.keyUp.isDown();
      if (bl && flag && BotWalkQueries.isBlockedHorizontally()) {
         this.mrw++;
         if (this.mrw >= 8) {
            this.botKeysActive = true;
            if (this.mrw % 20 == 0) {
               this.strafeDirection = -this.strafeDirection;
            }

            if (this.strafeDirection > 0) {
               this.mc.options.keyRight.setDown(true);
               this.mc.options.keyLeft.setDown(false);
            } else {
               this.mc.options.keyLeft.setDown(true);
               this.mc.options.keyRight.setDown(false);
            }

            if (this.mrw > 30) {
               this.mrw = 0;
               this.path = null;
               this.pathIndex = 0;
               this.repathCooldown = 0;
               this.escapeYawIndex = (this.escapeYawIndex + 1) % ESCAPE_YAW_OFFSETS.length;
            }
         }
      } else {
         this.mrw = 0;
         if (!this.botSteerActive) {
            this.mc.options.keyLeft.setDown(false);
            this.mc.options.keyRight.setDown(false);
         }
      }
   }

   private void pressKeysTowardYaw(float f) {
      float f2 = 1.0F;
      float f3 = 0.0F;
      float f4 = Float.MAX_VALUE;

      for (float f5 = -1.0F; f5 <= 1.0F; f5++) {
         for (float f6 = -1.0F; f6 <= 1.0F; f6++) {
            if (f5 != 0.0F || f6 != 0.0F) {
               double d = Math.toDegrees(SilentView.inputDirection(this.currentYaw, f5, f6));
               float f7 = Math.abs(Mth.wrapDegrees((float)d - f));
               if (f7 < f4) {
                  f4 = f7;
                  f2 = f5;
                  f3 = f6;
               }
            }
         }
      }

      this.botKeysActive = true;
      this.botSteerActive = true;
      this.mc.options.keyUp.setDown(f2 > 0.0F);
      this.mc.options.keyDown.setDown(f2 < 0.0F);
      this.mc.options.keyLeft.setDown(f3 > 0.0F);
      this.mc.options.keyRight.setDown(f3 < 0.0F);
   }

   private static float yawFromDirection(double d, double e) {
      return (float)Math.toDegrees(Math.atan2(-d, e));
   }

   private boolean escapeClimbable() {
      if (this.climbableTicks < 6) {
         return false;
      } else {
         LocalPlayer player = this.getPlayer();
         if (this.hasActivePath() && BotWalkQueries.getStandY(this.path.get(this.pathIndex)) > player.getY() + 0.6) {
            return false;
         } else {
            this.path = null;
            this.pathIndex = 0;
            this.repathCooldown = 0;
            this.requestLookHold();
            Vec3 vec = BotWalkQueries.awayFromClimbable(player);
            BotWalkQueries.resetKeys();
            this.pressKeysTowardYaw(vec != null ? yawFromDirection(vec.x, vec.z) : this.currentMoveYaw() + 180.0F);
            this.mc.options.keySprint.setDown(false);
            if (this.climbableTicks > 200) {
               this.climbableTicks = 0;
               if (this.vaseTarget != null) {
                  this.abandonVaseTarget(true);
               } else if (this.sandTarget != null) {
                  this.abandonSandTarget(true);
               }
            }

            return true;
         }
      }
   }

   private void sneakOnClimbable() {
      if (BotWalkQueries.onClimbable(this.getPlayer()) && this.mc.options != null) {
         this.mc.options.keyShift.setDown(true);
      }
   }

   private void lookAtIdlePitch() {
      if (Math.abs(this.lookPlanner.intentPitch() - this.idleLookPitch) > 6.0F) {
         this.setAimRelaxed(this.lookPlanner.intentYaw(), this.idleLookPitch, true);
      } else {
         this.requestLookHold();
      }
   }

   private boolean isInEnd() {
      if (this.mc.level != null && this.getPlayer() != null) {
         String text = this.mc.level.dimension().identifier().toString().toLowerCase();
         Optional opt = this.mc.level.getBiome(this.getPlayer().blockPosition()).unwrapKey();
         String text2 = opt.isPresent() ? ((ResourceKey)opt.get()).identifier().toString().toLowerCase() : "";
         return text.contains("end") || text2.contains("end");
      } else {
         return false;
      }
   }

   private void tickEscaping() {
      this.escapeTicks++;
      this.mc.options.keyAttack.setDown(false);
      this.releaseUseKey();
      if (this.mc.gameMode != null) {
         this.mc.gameMode.stopDestroyBlock();
      }

      Player player = this.nearestOtherPlayer();
      double d = player != null ? player.distanceToSqr(this.getPlayer()) : Double.MAX_VALUE;
      if (this.escapeTicks > 20 && d > 1600.0) {
         BotWalkQueries.resetKeys();
         this.setPhase(AutoEndPhase.FARMING);
      } else {
         boolean flag = this.path == null || this.pathIndex >= this.path.size() || this.escapeTicks % 25 == 0;
         if (player != null && flag && this.repathCooldown <= 0) {
            this.repathCooldown = 10;
            this.planEscapePath(player);
         }

         if (this.path != null && this.pathIndex < this.path.size()) {
            this.followPath();
         } else if (player != null) {
            Vec3 vec = this.rotateFlat(this.getPlayer().position().subtract(player.position()).normalize(), Math.toRadians(ESCAPE_YAW_OFFSETS[this.escapeYawIndex]));
            Vec3 vec2 = this.getPlayer().position().add(vec.scale(12.0));
            this.walkTowardPoint(new Vec3(vec2.x, this.getPlayer().getY(), vec2.z));
         } else {
            this.requestLookHold();
            this.botKeysActive = true;
            this.mc.options.keyUp.setDown(true);
            RouteWalker.setSprint(this.mc.options, true);
         }

         if (this.escapeTicks > 200) {
            BotWalkQueries.resetKeys();
            this.setPhase(AutoEndPhase.FARMING);
         }
      }
   }

   private Vec3 rotateFlat(Vec3 arg, double d) {
      double d2 = Math.cos(d);
      double d3 = Math.sin(d);
      return new Vec3(arg.x * d2 - arg.z * d3, 0.0, arg.x * d3 + arg.z * d2).normalize();
   }

   private void planEscapePath(Player arg) {
      Vec3 vec = this.getPlayer().position().subtract(arg.position()).normalize();
      BlockPos pos = this.getPlayer().blockPosition();

      for (int i = 0; i < 3; i++) {
         int i2 = (this.escapeYawIndex + i) % ESCAPE_YAW_OFFSETS.length;
         double d = ESCAPE_YAW_OFFSETS[i2] + this.random.nextGaussian() * 12.0;
         Vec3 vec2 = this.rotateFlat(vec, Math.toRadians(d));
         double d2 = 26.0 + this.random.nextDouble() * 12.0;
         BlockPos pos2 = this.findStandableNear(pos.offset((int)(vec2.x * d2), 0, (int)(vec2.z * d2)));
         List list = this.findPathBetween(pos, pos2);
         if (list != null && list.size() >= 5) {
            this.adoptPath(list);
            this.escapeYawIndex = i2;
            return;
         }
      }

      this.escapeYawIndex = (this.escapeYawIndex + 3) % ESCAPE_YAW_OFFSETS.length;
      this.path = null;
      this.pathIndex = 0;
   }

   private void tickRestockAndDump() {
      this.inventoryHandlingPaused = false;
      if (!this.invisRestocked && this.countPotions(true) == 1) {
         this.invisRestocked = true;
      }

      if (this.takeSpeed.get()) {
         if (!this.speedRestocked && this.countPotions(false) == 1) {
            this.speedRestocked = true;
         }
      } else if (!this.speedRestocked) {
         this.speedRestocked = true;
      }

      this.discardGlassBottles();
      if (this.dumpDone && this.foodRestocked && this.invisRestocked && this.speedRestocked) {
         if (this.countPotions(true) != 0 || this.hasLongInvisibility() && this.findRestockChest("инвиз") == null) {
            this.waitingForInvis = false;
            if (this.shouldStopAfterEmptyTrips()) {
               BotWalkQueries.resetKeys();
               this.lookAtIdlePitch();
            } else {
               this.setPhase(AutoEndPhase.TELEPORT_TO_LOOT);
            }
         } else {
            if (!this.waitingForInvis) {
               this.waitingForInvis = true;
               this.notifyUser("Нет невидимости на базе - ждём", false);
            }

            this.invisRestocked = false;
            this.restockRetryDelay = 600;
         }
      } else {
         if (this.restockChestPos != null && !(this.mc.screen instanceof ContainerScreen) && this.tickCounter - this.restockStartTick > 400) {
            this.restockChestPos = null;
            this.path = null;
            this.mc.options.keyUse.setDown(false);
            this.restockRetryDelay = 40;
            if (++this.restockChestFails >= 3) {
               this.restockChestFails = 0;
               this.markRestockDone(this.restockKind);
            }
         }

         if (this.restockChestPos == null) {
            String text = !this.dumpDone ? "сброс" : this.nextRestockKind();
            if (this.restockRetryDelay > 0) {
               BotWalkQueries.resetKeys();
               this.lookAtIdlePitch();
               return;
            }

            BlockPos pos = this.findRestockChest(text);
            if (pos != null) {
               this.restockChestPos = pos;
               this.restockKind = text;
               this.restockStartTick = this.tickCounter;
               this.chestRayMissTicks = 0;
               this.randomizeAimOffsets();
               this.repathTo(this.restockChestPos, true);
            } else {
               this.restockRetryDelay = 10;
               if (!text.equals("сброс") && this.findRestockChest("сброс") != null) {
                  this.markRestockDone(text);
               }

               BotWalkQueries.resetKeys();
               this.lookAtIdlePitch();
            }
         } else if (this.path != null && this.pathIndex < this.path.size()) {
            this.followPath();
         } else {
            BotWalkQueries.resetKeys();
            Vec3 vec = this.findAimPoint(this.restockChestPos);
            this.aimAtBlockPoint(this.restockChestPos, vec != null ? vec : Vec3.atCenterOf(this.restockChestPos));
            if (this.mc.screen instanceof ContainerScreen genericContainerScreen && !this.isExpectedChestScreen(genericContainerScreen)) {
               this.mc.player.closeContainer();
               return;
            }

            if (!(this.mc.screen instanceof ContainerScreen)) {
               BlockHitResult hit2 = this.crosshairHitOn(this.restockChestPos);
               boolean flag = false;
               if (hit2 != null && this.attackSuppressTicks > 0) {
                  this.attackSuppressTicks--;
               } else if (hit2 != null) {
                  flag = System.currentTimeMillis() - this.lastChestClickMs > 500L;
               } else {
                  this.chestRayMissTicks++;
                  if (this.chestRayMissTicks > 40 && this.getPlayer().blockPosition().distSqr(this.restockChestPos) < 16.0 && System.currentTimeMillis() - this.lastChestClickMs > 500L) {
                     BlockHitResult hit = this.chestBlockHit(this.restockChestPos);
                     if (hit != null) {
                        CrosshairOverride.later(() -> {
                           if (this.mc.gameMode != null && this.mc.player != null && this.mc.screen == null) {
                              this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hit);
                              this.mc.player.swing(InteractionHand.MAIN_HAND);
                           }
                        });
                        this.lastChestClickMs = System.currentTimeMillis();
                        this.rememberChestClick(this.restockChestPos);
                     }
                  }
               }

               if (flag) {
                  this.lastChestClickMs = System.currentTimeMillis();
                  this.rememberChestClick(this.restockChestPos);
               }

               this.mc.options.keyUse.setDown(flag);
            } else {
               this.mc.options.keyUse.setDown(false);
               ContainerScreen genericContainerScreen2 = (ContainerScreen)this.mc.screen;
               if (this.restockKind.equals("сброс")) {
                  this.depositInventoryToChest(genericContainerScreen2);
                  this.clickQueue.add(() -> {
                     this.dumpDone = true;
                     this.mc.player.closeContainer();
                     this.restockChestPos = null;
                  });
               } else if (this.restockKind.equals("еда")) {
                  if (this.clickQueue.isEmpty()) {
                     int i = 0;

                     for (int i2 = 0; i2 < this.getPlayer().getInventory().getContainerSize(); i2++) {
                        if (this.getPlayer().getInventory().getItem(i2).getItem() == Items.GOLDEN_CARROT) {
                           i += this.getPlayer().getInventory().getItem(i2).getCount();
                        }
                     }

                     if (i > this.carrotTarget && this.carrotRestockTries < 4) {
                        this.carrotRestockTries++;
                        if (!this.depositMatching(genericContainerScreen2, arg -> arg.getItem() == Items.GOLDEN_CARROT)) {
                           this.carrotRestockTries = 4;
                        }
                     } else if (i < this.carrotTarget && this.carrotRestockTries < 4) {
                        this.carrotRestockTries++;
                        if (!this.planCarrotWithdraw(genericContainerScreen2, this.carrotTarget - i)) {
                           this.carrotRestockTries = 0;
                           this.clickQueue.add(() -> {
                              this.foodRestocked = true;
                              this.mc.player.closeContainer();
                              this.restockChestPos = null;
                           });
                        }
                     } else {
                        this.carrotRestockTries = 0;
                        this.clickQueue.add(() -> {
                           this.foodRestocked = true;
                           this.mc.player.closeContainer();
                           this.restockChestPos = null;
                        });
                     }
                  }
               } else if ((this.restockKind.equals("инвиз") || this.restockKind.equals("скорость"))
                  && this.clickQueue.isEmpty()) {
                  this.restockPotionChest(genericContainerScreen2, this.restockKind.equals("инвиз"));
               }
            }
         }
      }
   }

   private void discardGlassBottles() {
      if (this.mc.screen == null && !this.collectingDrops && !this.recentlyAtBase) {
         for (int i = 0; i < 9; i++) {
            if (this.getPlayer().getInventory().getItem(i).getItem() == Items.GLASS_BOTTLE) {
               if (this.quickDropSlot == -1 && this.quickDropCooldown <= 0 && this.canQuickDrop()) {
                  this.beginQuickDrop(i);
               }

               return;
            }
         }

         if (this.clickQueue.isEmpty() && this.throwingTrash <= 0) {
            for (int i3 = 9; i3 < 36; i3++) {
               if (this.getPlayer().getInventory().getItem(i3).getItem() == Items.GLASS_BOTTLE) {
                  int i2 = i3;
                  this.clickQueue.add(() -> this.clickInventorySlot(i2, 1, ClickType.THROW));
                  return;
               }
            }
         }
      }
   }

   private BlockPos findRestockChest(String string) {
      if (this.getWorld() != null && this.getPlayer() != null) {
         String[] texts = switch (string) {
            case "инвиз" -> new String[]{"инвиз", "невидим"};
            case "скорость" -> new String[]{"скорост"};
            default -> new String[]{string};
         };
         return SignChestFinder.find(this.mc, this.getPlayer().blockPosition(), texts);
      } else {
         return null;
      }
   }

   private void rememberChestClick(BlockPos arg) {
      this.requestedChestPos = arg;
      this.requestedChestMs = System.currentTimeMillis();
   }

   private boolean isExpectedChestScreen(ContainerScreen arg) {
      int i = ((ChestMenu)arg.getMenu()).containerId;
      if (i == this.validatedChestId) {
         return true;
      } else if (this.requestedChestPos != null && this.requestedChestPos.equals(this.restockChestPos) && System.currentTimeMillis() - this.requestedChestMs <= 3000L) {
         BlockState state = this.getWorld().getBlockState(this.requestedChestPos);
         if (!(state.getBlock() instanceof ChestBlock)) {
            return false;
         } else {
            int i2 = state.getValue(ChestBlock.TYPE) == ChestType.SINGLE ? 27 : 54;
            if (((ChestMenu)arg.getMenu()).getRowCount() * 9 != i2) {
               return false;
            } else {
               this.validatedChestId = i;
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void markRestockDone(String string) {
      switch (string) {
         case "сброс":
            this.dumpDone = true;
            break;
         case "еда":
            this.foodRestocked = true;
            break;
         case "инвиз":
            this.invisRestocked = true;
            break;
         case "скорость":
            this.speedRestocked = true;
      }
   }

   private BlockHitResult chestBlockHit(BlockPos arg) {
      Vec3 vec = this.getPlayer().getEyePosition();
      Vec3 vec2 = Vec3.atCenterOf(arg);
      BlockHitResult hit = this.getWorld().clip(new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, this.getPlayer()));
      if (hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg)) {
         return hit;
      } else if (this.chestRayMissTicks <= 80) {
         return null;
      } else {
         Direction direction = Direction.getApproximateNearest(vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z);
         Vec3 vec3 = vec2.add(direction.getStepX() * 0.5, direction.getStepY() * 0.5, direction.getStepZ() * 0.5);
         return new BlockHitResult(vec3, direction, arg, false);
      }
   }

   private boolean isRegularChest(BlockPos arg) {
      if (this.getWorld() == null) {
         return false;
      } else {
         String text = this.getWorld().getBlockState(arg).getBlock().getDescriptionId().toLowerCase();
         return text.contains("chest") && !text.contains("ender_chest");
      }
   }

   private void depositInventoryToChest(ContainerScreen arg) {
      int i = this.countItem(Items.GOLDEN_CARROT);
      int i2 = ((ChestMenu)arg.getMenu()).getContainer().getContainerSize();

      for (int i3 = i2; i3 < ((ChestMenu)arg.getMenu()).slots.size(); i3++) {
         Slot slot = (Slot)((ChestMenu)arg.getMenu()).slots.get(i3);
         if (slot.container == this.getPlayer().getInventory() && slot.getContainerSlot() < 36) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()
               && !stack.is(Items.BRUSH)
               && !stack.is(Items.GLASS_BOTTLE)
               && !this.isTrashItem(stack)
               && !this.isInvisibilityPotion(stack)
               && !this.isSpeedPotion(stack)
               && !stack.is(Items.WATER_BUCKET)
               && (
                  stack.is(Items.GOLDEN_CARROT)
                     ? i > this.carrotTarget
                     : this.isWantedLoot(stack)
                        || !stack.getItem().getDescriptionId().contains("sword")
                           && !stack.getItem().getDescriptionId().contains("mace")
                           && !stack.is(Items.TOTEM_OF_UNDYING)
               )) {
               int i4 = i3;
               int i5 = ((ChestMenu)arg.getMenu()).containerId;
               this.clickQueue.add(() -> {
                  if (this.mc.gameMode != null && this.getPlayer() != null && this.getPlayer().containerMenu.containerId == i5 && !this.isBrushSlot(i4)) {
                     this.mc.gameMode.handleInventoryMouseClick(i5, i4, 0, ClickType.QUICK_MOVE, this.getPlayer());
                  }
               });
            }
         }
      }
   }

   private boolean isBrushSlot(int i) {
      AbstractContainerMenu handler = this.getPlayer().containerMenu;
      return i >= 0 && i < handler.slots.size() && ((Slot)handler.slots.get(i)).getItem().is(Items.BRUSH);
   }

   private int countItem(Item arg) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i2);
         if (stack.is(arg)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private boolean planCarrotWithdraw(ContainerScreen arg, int i) {
      this.containerLootTask = ContainerLootTask.plan(
         arg.getMenu(), this.getPlayer().getInventory(), argx -> argx.getItem() == Items.GOLDEN_CARROT, i, this.random, System.currentTimeMillis()
      );
      this.lootTaskTicks = 0;
      return this.containerLootTask != null;
   }

   private void driveContainerLootTask() {
      if (this.mc.screen instanceof ContainerScreen genericContainerScreen && this.mc.gameMode != null && this.getPlayer() != null) {
         AbstractContainerMenu handler = genericContainerScreen.getMenu();
         if (++this.lootTaskTicks == 120) {
            this.containerLootTask.abort();
         }

         MovePlanStatus pmc2 = this.containerLootTask
            .drive(handler, System.currentTimeMillis(), (i, j, arg2) -> this.mc.gameMode.handleInventoryMouseClick(handler.containerId, i, j, arg2, this.getPlayer()));
         if (pmc2 == MovePlanStatus.DONE || pmc2 == MovePlanStatus.GAVE_UP || this.lootTaskTicks > 160) {
            this.containerLootTask = null;
            this.lootTaskTicks = 0;
            this.containerClickDelay = 2 + this.random.nextInt(4);
         }
      } else {
         this.containerLootTask = null;
         this.lootTaskTicks = 0;
      }
   }

   private void stashCarriedItem() {
      if (this.mc.screen instanceof ContainerScreen genericContainerScreen && this.mc.gameMode != null && this.getPlayer() != null) {
         AbstractContainerMenu handler = genericContainerScreen.getMenu();
         int i = ContainerLootTask.stashSlot(handler, this.getPlayer().getInventory(), handler.getCarried(), -1);
         if (i != -1) {
            this.mc.gameMode.handleInventoryMouseClick(handler.containerId, i, 0, ClickType.PICKUP, this.getPlayer());
         }
      }
   }

   private String nextRestockKind() {
      for (String text : this.restockOrder) {
         if (text.equals("еда") && !this.foodRestocked) {
            return text;
         }

         if (text.equals("инвиз") && !this.invisRestocked) {
            return text;
         }

         if (text.equals("скорость") && !this.speedRestocked) {
            return text;
         }
      }

      return "скорость";
   }

   private void resetRestockTrip() {
      Collections.shuffle(this.restockOrder, this.random);
      this.carrotTarget = 3;
      this.carrotRestockTries = 0;
      this.idleLookPitch = 4.0F + this.random.nextFloat() * 14.0F;
   }

   private int countPotions(boolean bl) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i2);
         if (bl ? this.isInvisibilityPotion(stack) : this.isSpeedPotion(stack)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private int toMenuSlot(ContainerScreen arg, int i) {
      int i2 = ((ChestMenu)arg.getMenu()).getContainer().getContainerSize();
      return i < 9 ? i2 + 27 + i : i2 + (i - 9);
   }

   private boolean depositPotions(ContainerScreen arg, boolean bl) {
      return this.depositMatching(arg, argx -> bl ? this.isInvisibilityPotion(argx) : this.isSpeedPotion(argx));
   }

   private boolean depositMatching(ContainerScreen arg, Predicate<ItemStack> predicate) {
      boolean flag = false;

      for (int i = 0; i < 36; i++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i);
         if (predicate.test(stack)) {
            int i2 = this.toMenuSlot(arg, i);
            this.clickQueue.add(() -> this.mc.gameMode.handleInventoryMouseClick(((ChestMenu)arg.getMenu()).containerId, i2, 0, ClickType.QUICK_MOVE, this.getPlayer()));
            flag = true;
         }
      }

      return flag;
   }

   private void restockPotionChest(ContainerScreen arg, boolean bl) {
      int i = this.countPotions(bl);
      if (this.potionRestockRetries > 4) {
         this.clickQueue.add(() -> this.finishPotionRestock(bl));
      } else if (i == 1) {
         this.potionRestockRetries = 0;
         this.clickQueue.add(() -> this.finishPotionRestock(bl));
      } else {
         this.potionRestockRetries++;
         if (i > 1) {
            if (!this.depositPotions(arg, bl)) {
               this.clickQueue.add(() -> this.finishPotionRestock(bl));
            }
         } else {
            if (!this.planPotionWithdraw(arg, bl)) {
               this.clickQueue.add(() -> this.finishPotionRestock(bl));
            }
         }
      }
   }

   private void finishPotionRestock(boolean bl) {
      if (bl) {
         this.invisRestocked = true;
      } else {
         this.speedRestocked = true;
      }

      this.potionRestockRetries = 0;
      this.mc.player.closeContainer();
      this.restockChestPos = null;
   }

   private boolean planPotionWithdraw(ContainerScreen arg, boolean bl) {
      this.containerLootTask = ContainerLootTask.plan(
         arg.getMenu(), this.getPlayer().getInventory(), argx -> bl ? this.isInvisibilityPotion(argx) : this.isSpeedPotion(argx), 1, this.random, System.currentTimeMillis()
      );
      this.lootTaskTicks = 0;
      return this.containerLootTask != null;
   }

   private String[] lootEndCommands() {
      String text = this.lootEndCommand.get();
      String[] texts = text == null ? new String[0] : text.trim().split("[,\\s]+");
      return texts.length != 0 && !texts[0].isEmpty() ? texts : new String[]{"an508"};
   }

   private String currentLootCommand() {
      String[] texts = this.lootEndCommands();
      if (this.lootAnarchyIndex >= texts.length) {
         this.lootAnarchyIndex = 0;
      }

      return texts[this.lootAnarchyIndex];
   }

   private static String stripLeadingSlashes(String string) {
      String text = string == null ? "" : string.trim();

      while (text.startsWith("/")) {
         text = text.substring(1).trim();
      }

      return text;
   }

   private void notifyQueueWait(String string) {
      int i = AnarchySlotRegistry.position(this.anarchySlotKey());
      this.statusNote = Localization.t(string)
         + (
            i > 0
               ? Localization.s(
                  " (#" + i + ")", " (" + i + "-й)"
               )
               : ""
         );
      if (this.tickCounter - this.lastNotifyTick > 600) {
         this.lastNotifyTick = this.tickCounter;
         this.notifyUser(this.statusNote, false);
      }

      if (this.isInEnd()) {
         this.wanderWhileWaiting();
      } else {
         BotWalkQueries.resetKeys();
         this.lookAtIdlePitch();
      }
   }

   private void tickTeleportToLoot() {
      String[] texts = this.lootEndCommands();

      for (int i = 0; i < texts.length; i++) {
         int i2 = (this.lootAnarchyIndex + i) % texts.length;
         if (AnarchySlotRegistry.hasRoom(texts[i2], this.anarchySlotKey())) {
            this.lootAnarchyIndex = i2;
            break;
         }
      }

      String text = stripLeadingSlashes(this.currentLootCommand());
      if (!AnarchySlotRegistry.enter(this.anarchySlotKey(), text)) {
         this.notifyQueueWait("Все анки лута заняты - ждём очереди");
      } else {
         this.statusNote = "";
         this.getNetworkHandler().sendCommand(text);
         this.warpPhaseTicks = 0;
         this.warpHomeSent = false;
         this.warpCommandPos = null;
         this.portalWaitTicks = 0;
         this.lootWarpSettled = false;
         this.msr = 0;
         this.warpSettleTick = 0;
         this.inventoryHandlingPaused = false;
         this.warpOriginLevel = this.getWorld();
         this.lootWarpLevel = this.getWorld();
         this.lootWarpPlayer = this.getPlayer();
         this.lootWarpPos = this.getPlayer() == null ? null : this.getPlayer().position();
         this.arrivalTick = -1;
         this.alreadyConnectedSeen = false;
         this.warpRetryCount = 0;
         this.lastWarpRetryTick = 0;
         this.setPhase(AutoEndPhase.WARPING_TO_LOOT_BASE);
      }
   }

   private boolean arrivedAtLootBase() {
      LocalPlayer player = this.getPlayer();
      return this.alreadyConnectedSeen || this.getWorld() != this.lootWarpLevel || player != this.lootWarpPlayer || this.lootWarpPos != null && player.position().distanceTo(this.lootWarpPos) > 48.0;
   }

   private void tickWarpingToLootBase() {
      BotWalkQueries.resetKeys();
      this.sneakOnClimbable();
      this.warpPhaseTicks++;
      this.inventoryHandlingPaused = false;
      if (!this.lootWarpSettled) {
         if (this.warpPhaseTicks >= 12) {
            this.settleLootWarp();
         }
      } else if (!this.warpHomeSent) {
         if (this.arrivalTick >= 0) {
            if (this.warpPhaseTicks - this.arrivalTick >= 10) {
               if (this.isInEnd()) {
                  this.warpHomeSent = true;
                  this.setPhase(AutoEndPhase.RUN_TO_FARM_COORDS);
                  return;
               }

               this.sendWarpHome();
            }
         } else {
            if (this.warpPhaseTicks - this.warpSettleTick >= 10 && (this.arrivedAtLootBase() || this.warpPhaseTicks >= 200)) {
               this.arrivalTick = this.warpPhaseTicks;
            }
         }
      } else {
         int i = this.teleportCountdownSeconds();
         if (i > 0) {
            this.portalWaitTicks = 0;
         } else {
            if (this.mc.options != null) {
               this.mc.options.keyUse.setDown(false);
            }

            boolean flag = this.warpCommandPos != null && this.getPlayer().blockPosition().distSqr(this.warpCommandPos) > 9.0;
            if (flag || this.warpPhaseTicks - this.lastWarpRetryTick >= 200) {
               if (!flag && this.warpRetryCount < 2) {
                  this.sendWarpHome();
               } else {
                  this.portalWaitTicks++;
                  if (this.portalWaitTicks >= 40) {
                     this.setPhase(AutoEndPhase.ENTER_PORTAL);
                  }
               }
            }
         }
      }
   }

   private void sendWarpHome() {
      this.getNetworkHandler().sendCommand(this.buildWarpCommand());
      this.warpHomeSent = true;
      this.warpRetryCount++;
      this.warpCommandPos = this.getPlayer().blockPosition();
      this.lastWarpRetryTick = this.warpPhaseTicks;
      this.portalWaitTicks = 0;
   }

   private void tickEnterPortal() {
      if (this.isInEnd()) {
         BotWalkQueries.resetKeys();
         this.portalEnterTicks = 0;
         this.setPhase(AutoEndPhase.RUN_TO_FARM_COORDS);
      } else {
         this.requestLookHold();
         this.botKeysActive = true;
         this.mc.options.keyUp.setDown(true);
         this.mc.options.keySprint.setDown(true);
         this.mc.options.keyJump.setDown(this.getPlayer().horizontalCollision && this.getPlayer().onGround());
         this.portalEnterTicks++;
         if (this.portalEnterTicks > 600) {
            this.portalEnterTicks = 0;
            BotWalkQueries.resetKeys();
            String text = Localization.s(
               "Didn't get into the End - back to the save",
               "Не попал в Энд - на сейв"
            );
            this.notifyUser(text, false);
            this.recordEmptyTrip(text);
            this.resetTripState();
            this.setPhase(AutoEndPhase.TELEPORT_TO_SAVE);
         }
      }
   }

   private void tickRunToFarmCoords() {
      BlockPos pos = new BlockPos(0, 66, 1);
      if (Math.abs(this.getPlayer().getX()) <= 10.0
         && Math.abs(this.getPlayer().getZ() - 1.0) <= 10.0
         && Math.abs(this.getPlayer().getY() - 66.0) <= 3.0) {
         BotWalkQueries.resetKeys();
         this.path = null;
         this.emptyTrips = 0;
         this.setPhase(AutoEndPhase.FARMING);
      } else if (this.farmRunRetryDelay > 0) {
         this.farmRunRetryDelay--;
         BotWalkQueries.resetKeys();
      } else {
         if (this.path == null || this.pathIndex >= this.path.size()) {
            this.adoptPath(this.pathFromPlayer(pos));
            if (this.path == null || this.path.isEmpty()) {
               this.farmRunRetryDelay = 20;
            }
         }

         if (this.path != null && this.pathIndex < this.path.size()) {
            this.followPath();
         } else {
            BotWalkQueries.resetKeys();
         }

         if (this.getPlayer().fallDistance > 3.0) {
            int i = this.findHotbarItemSlot(Items.WATER_BUCKET);
            if (i != -1) {
               this.getPlayer().getInventory().setSelectedSlot(i);
               this.setAim(this.lookPlanner.intentYaw(), 89.0F);
               if (this.lookPlanner.intentPitch() > 65.0F) {
                  this.holdUseWithSneak();
               }
            }
         }
      }
   }

   private void settleLootWarp() {
      this.lootWarpSettled = true;
      this.inventoryHandlingPaused = false;
      this.warpSettleTick = this.warpPhaseTicks;
      this.mc.options.keyUse.setDown(false);
      this.selectSafeHotbarSlot();
   }

   private void selectSafeHotbarSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.getPlayer().getInventory().getItem(i).isEmpty()) {
            this.getPlayer().getInventory().setSelectedSlot(i);
            return;
         }
      }

      for (int i2 = 0; i2 < 9; i2++) {
         ItemStack stack = this.getPlayer().getInventory().getItem(i2);
         if (!this.isInvisibilityPotion(stack) && !this.isSpeedPotion(stack) && stack.getItem() != Items.GOLDEN_CARROT) {
            this.getPlayer().getInventory().setSelectedSlot(i2);
            return;
         }
      }
   }

   private void queueSwapToHotbar(int i) {
      int i2 = this.findEmptyHotbarSlot();
      int i3 = i2 != -1 ? i2 : 8;
      this.clickQueue.add(() -> this.clickInventorySlot(i, i3, ClickType.SWAP));
   }

   private int findEmptyHotbarSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.getPlayer().getInventory().getItem(i).isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   private int teleportCountdownSeconds() {
      return BossBarAccess.teleportSeconds(this.mc, "Телепортация через:");
   }

   private void tickFarming() {
      this.collectingDrops = false;
      this.noDropTicks = 0;
      if (!(this.brokenVases >= this.maxVases.get()) && this.getPlayer().getInventory().getFreeSlot() != -1) {
         if (this.vaseTarget != null && (this.skippedTargets.contains(this.vaseTarget) || !this.isDecoratedPot(this.vaseTarget))) {
            this.abandonVaseTarget(false);
         }

         if (this.vaseTarget == null && this.vaseSearchCooldown <= 0) {
            this.vaseTarget = this.findVaseTarget();
            if (this.vaseTarget == null) {
               this.vaseSearchCooldown = 10;
            } else {
               this.targetPursuitTicks = 0;
               this.noPathTicks = 0;
               this.randomizeAimOffsets();
               this.repathTo(this.vaseTarget, true);
            }
         }

         if (this.vaseTarget == null) {
            this.wanderForTarget();
         } else {
            this.targetPursuitTicks++;
            double d = this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(this.vaseTarget));
            boolean flag = this.hasExposedAimPoint(this.vaseTarget);
            if (flag && d <= 16.0) {
               this.path = null;
               this.pathIndex = 0;
               this.setPhase(AutoEndPhase.LOOTING_VASE);
               this.lootingTicks = 0;
               this.collectingDrops = false;
               this.noPathTicks = 0;
            } else if (this.targetPursuitTicks > this.scaledTimeout(300)) {
               this.abandonVaseTarget(true);
            } else {
               if (!this.directPathConfirmed && flag && d <= 36.0 && this.isStraightPathClear(Vec3.atCenterOf(this.vaseTarget))) {
                  this.directPathConfirmed = true;
               }

               if (this.directPathConfirmed && flag) {
                  this.lookAheadTarget = this.findAimPoint(this.vaseTarget);
               }

               if (this.path != null && this.pathIndex < this.path.size()) {
                  this.followPath();
                  this.noPathTicks = 0;
               } else {
                  this.noPathTicks++;
                  if (this.noPathTicks >= 40) {
                     this.abandonVaseTarget(true);
                  } else {
                     if (flag && d < 100.0) {
                        this.walkTowardPoint(Vec3.atCenterOf(this.vaseTarget));
                     } else if (!this.repathTo(this.vaseTarget, false)) {
                        BotWalkQueries.resetKeys();
                     }
                  }
               }
            }
         }
      } else {
         this.setPhase(AutoEndPhase.CHECK_PVP_COOLDOWN);
      }
   }

   private void abandonVaseTarget(boolean bl) {
      if (bl && this.vaseTarget != null) {
         this.skippedTargets.add(this.vaseTarget);
      }

      this.directPathConfirmed = false;
      this.vaseTarget = null;
      this.path = null;
      this.pathIndex = 0;
      this.noPathTicks = 0;
      this.targetPursuitTicks = 0;
      if (this.mc.gameMode != null) {
         this.mc.gameMode.stopDestroyBlock();
      }

      this.mc.options.keyAttack.setDown(false);
   }

   private boolean repathTo(BlockPos arg, boolean bl) {
      if (arg == null) {
         return false;
      } else if (!bl && this.repathCooldown > 0) {
         return this.path != null && this.pathIndex < this.path.size();
      } else {
         this.repathCooldown = 8;
         this.adoptPath(this.pathFromPlayer(arg));
         return this.path != null && !this.path.isEmpty();
      }
   }

   private List<BlockPos> pathFromPlayer(BlockPos arg) {
      return this.findPathBetween(this.getPlayer().blockPosition(), arg);
   }

   private List<BlockPos> findPathBetween(BlockPos arg, BlockPos arg2) {
      if (arg2 != null && this.getWorld() != null) {
         if (this.pathNoise == null || !arg2.equals(this.pathNoiseTarget)) {
            this.pathNoise = ValueNoise2D.random(this.random);
            this.pathNoiseTarget = arg2;
         }

         return WalkPathfinder.findPath(this.getWorld(), this.getPlayer(), arg, arg2, EMPTY_WAYPOINTS, 0.0, true, Collections.emptySet(), this.pathNoise);
      } else {
         return null;
      }
   }

   private void adoptPath(List<BlockPos> list) {
      this.path = list;
      this.pathIndex = 0;
      this.walkTrack = list != null && !list.isEmpty()
         ? this.walkPlanner.plan(this.getWorld(), this.getPlayer(), list, (BlockPos)list.get(list.size() - 1), new WalkConstraints())
         : null;
      if (this.walkTrack == null) {
         this.path = null;
      }
   }

   private BlockPos findStandableNear(BlockPos arg) {
      if (this.getWorld() == null) {
         return arg;
      } else {
         MutableBlockPos obj = new MutableBlockPos();

         for (int i = 0; i <= 10; i++) {
            for (byte b = 1; b >= -1; b -= 2) {
               obj.set(arg.getX(), arg.getY() + i * b, arg.getZ());
               if (this.isStandablePos(obj)) {
                  return obj.immutable();
               }

               if (i == 0) {
                  break;
               }
            }
         }

         return arg;
      }
   }

   private boolean isStandablePos(BlockPos arg) {
      return this.getWorld() == null
         ? false
         : this.getWorld().getBlockState(arg).getCollisionShape(this.getWorld(), arg).isEmpty()
            && this.getWorld().getBlockState(arg.above()).getCollisionShape(this.getWorld(), arg.above()).isEmpty()
            && !this.getWorld().getBlockState(arg.below()).getCollisionShape(this.getWorld(), arg.below()).isEmpty();
   }

   private void wanderForTarget() {
      if (this.hasActivePath() && this.walkTrack != null && this.repathCooldown <= 0 && !this.isWalkGuideActive() && this.walkPlanner.remaining(this.walkTrack) < 3.5) {
         this.repathCooldown = 8;
         this.pickWanderDestination();
      }

      if (this.path == null || this.pathIndex >= this.path.size()) {
         if (this.repathCooldown > 0) {
            BotWalkQueries.resetKeys();
            this.requestLookHold();
            return;
         }

         this.repathCooldown = 8;
         this.pickWanderDestination();
      }

      if (this.path != null && this.pathIndex < this.path.size()) {
         this.followPath();
      } else {
         BotWalkQueries.resetKeys();
         this.requestLookHold();
      }
   }

   private void pickWanderDestination() {
      BlockPos pos = this.getPlayer().blockPosition();
      this.markChunkVisited(pos);
      if (Double.isNaN(this.wanderAngle)) {
         this.wanderAngle = Math.toRadians(this.currentMoveYaw() + 90.0);
      }

      double[] ds = new double[]{0.0, 0.9, -0.9, 2.1, -2.1, Math.PI};
      int i = 0;

      for (int i2 = 0; i2 < ds.length && i < 2; i2++) {
         double d = this.wanderAngle + ds[(i2 + this.wanderOffsetIndex) % ds.length] + this.random.nextGaussian() * 0.28;
         double d2 = 17.0 + this.random.nextDouble() * 19.0;
         BlockPos pos2 = pos.offset((int)Math.round(Math.cos(d) * d2), 0, (int)Math.round(Math.sin(d) * d2));
         if (!this.isChunkVisited(pos2) || this.wanderFailures >= 2) {
            i++;
            List list = this.findPathBetween(pos, this.findStandableNear(pos2));
            if (list != null && list.size() >= 5) {
               this.wanderAngle = d;
               this.wanderFailures = 0;
               this.wanderOffsetIndex = 0;
               this.adoptPath(list);
               return;
            }
         }
      }

      this.wanderFailures++;
      this.wanderOffsetIndex = (this.wanderOffsetIndex + 2) % ds.length;
      this.wanderAngle = this.wanderAngle + ((Math.PI / 2) + this.random.nextDouble() * Math.PI);
      this.adoptPath(null);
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

   private boolean isChunkVisited(BlockPos arg) {
      return this.visitedChunks.contains(chunkKey(arg));
   }

   private BlockPos findVaseTarget() {
      BlockPos pos = this.getPlayer().blockPosition();
      MutableBlockPos obj = new MutableBlockPos();
      ArrayList list = new ArrayList();
      if (this.getWorld() != null) {
         for (Player player : this.getWorld().players()) {
            if (player != this.getPlayer()) {
               list.add(player.position());
            }
         }
      }

      BlockPos pos2 = null;
      double d2 = Double.MAX_VALUE;
      int i = 0;
      int i2 = -1;

      for (int i3 = 0; i3 <= 32; i3++) {
         for (int i4 = -i3; i4 <= i3; i4++) {
            for (int i5 = -i3; i5 <= i3; i5++) {
               if (Math.max(Math.abs(i4), Math.abs(i5)) == i3) {
                  for (int i6 = -8; i6 <= 8; i6++) {
                     int i7 = pos.getY() + i6;
                     if (i7 < 80 || i7 > 90) {
                        obj.set(pos.getX() + i4, i7, pos.getZ() + i5);
                        if (this.isDecoratedPot(obj) && !this.skippedTargets.contains(obj)) {
                           double d = obj.distSqr(pos) * (0.8 + this.random.nextDouble() * 0.65);
                           if (!this.hasLineOfSight(obj)) {
                              d *= 2.4;
                           }

                           Vec3 vec = Vec3.atCenterOf(obj);

                           for (Vec3 vec2 : (Iterable<Vec3>)(list)) {
                              if (vec2.distanceToSqr(vec) < 1600.0) {
                                 d += 100000.0;
                                 break;
                              }
                           }

                           i++;
                           if (d < d2) {
                              d2 = d;
                              pos2 = obj.immutable();
                           }
                        }
                     }
                  }
               }
            }
         }

         if (pos2 != null) {
            if (i2 < 0) {
               i2 = i3;
            }

            if (i3 >= i2 + 4 || i >= 12) {
               return pos2;
            }
         }
      }

      return pos2;
   }

   private boolean isDecoratedPot(BlockPos arg) {
      return this.getWorld() != null && arg != null ? this.getWorld().getBlockState(arg).is(Blocks.DECORATED_POT) : false;
   }

   private boolean hasExposedAimPoint(BlockPos arg) {
      return this.findAimPoint(arg) != null;
   }

   private boolean hasLineOfSight(BlockPos arg) {
      Vec3 vec = this.getPlayer().getEyePosition();
      Vec3[] vecs = new Vec3[]{Vec3.atCenterOf(arg), Vec3.atCenterOf(arg).add(0.0, 0.4, 0.0)};

      for (Vec3 vec2 : vecs) {
         BlockHitResult hit = this.getWorld().clip(new ClipContext(vec, vec2, Block.OUTLINE, Fluid.NONE, this.getPlayer()));
         if (hit.getType() == Type.MISS || hit.getBlockPos().equals(arg)) {
            return true;
         }
      }

      return false;
   }

   private Vec3 findAimPoint(BlockPos arg) {
      if (this.getWorld() != null && this.getPlayer() != null && arg != null) {
         Vec3 vec = this.getPlayer().getEyePosition();
         Vec3 vec2 = Vec3.atCenterOf(arg);
         Vec3[] vecs = new Vec3[]{
            vec2.add(this.aimOffsetX, this.aimOffsetY, this.aimOffsetZ),
            vec2.add(0.0, 0.35, 0.0),
            vec2.add(0.0, -0.35, 0.0),
            vec2.add(0.3, 0.0, 0.0),
            vec2.add(-0.3, 0.0, 0.0),
            vec2.add(0.0, 0.0, 0.3),
            vec2.add(0.0, 0.0, -0.3)
         };

         for (Vec3 vec3 : vecs) {
            BlockHitResult hit = this.getWorld().clip(new ClipContext(vec, vec3, Block.OUTLINE, Fluid.NONE, this.getPlayer()));
            if (hit.getType() == Type.MISS || hit.getBlockPos().equals(arg)) {
               return vec3;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private void beginDropPickup(Vec3 arg) {
      this.collectingDrops = true;
      this.lootingTicks = 0;
      this.noDropTicks = 0;
      this.newDropsAppeared = false;
      this.dropStallTicks = 0;
      this.dropBestDist = Double.MAX_VALUE;
      this.currentDropId = -1;
      this.ignoredDropIds.clear();
      this.path = null;
      this.pathIndex = 0;
      this.mc.options.keyAttack.setDown(false);
      this.releaseUseKey();
      if (this.mc.gameMode != null) {
         this.mc.gameMode.stopDestroyBlock();
      }

      this.dropAnchorPos = arg;
      this.preexistingDropIds.clear();
      if (this.mc.level != null) {
         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof ItemEntity item && item.distanceToSqr(arg) < 100.0 && item.getAge() > 20) {
               this.preexistingDropIds.add(item.getId());
            }
         }
      }
   }

   private void tickLootingVase() {
      if (this.vaseTarget != null && this.isDecoratedPot(this.vaseTarget)) {
         this.lootingTicks++;
         Vec3 vec2 = this.findAimPoint(this.vaseTarget);
         double d = this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(this.vaseTarget));
         if (vec2 != null && !(d > 20.25)) {
            if (this.canApproachPot(this.vaseTarget)) {
               this.botKeysActive = true;
               this.mc.options.keyUp.setDown(true);
               this.mc.options.keySprint.setDown(true);
               this.mc.options.keyJump.setDown(false);
            } else {
               BotWalkQueries.resetKeys();
            }

            this.aimAtBlockPoint(this.vaseTarget, vec2);
            boolean flag = this.crosshairHitOn(this.vaseTarget) != null;
            this.updateAimTightening(flag);
            if (flag && this.attackSuppressTicks > 0) {
               this.attackSuppressTicks--;
               flag = false;
            }

            this.mc.options.keyAttack.setDown(flag);
            if (this.lootingTicks > this.scaledTimeout(100)) {
               this.abandonVaseTarget(true);
               this.setPhase(AutoEndPhase.FARMING);
            }
         } else {
            this.mc.options.keyAttack.setDown(false);
            if (this.mc.gameMode != null) {
               this.mc.gameMode.stopDestroyBlock();
            }

            if (this.path == null || this.pathIndex >= this.path.size()) {
               this.repathTo(this.vaseTarget, false);
            }

            if (this.path != null && this.pathIndex < this.path.size()) {
               this.followPath();
            } else {
               BotWalkQueries.resetKeys();
            }

            if (this.lootingTicks > this.scaledTimeout(80)) {
               this.abandonVaseTarget(true);
               this.setPhase(AutoEndPhase.FARMING);
            }
         }
      } else {
         if (!this.collectingDrops) {
            Vec3 vec = this.vaseTarget != null ? Vec3.atCenterOf(this.vaseTarget) : this.getPlayer().position();
            if (this.vaseTarget != null) {
               this.skippedTargets.add(this.vaseTarget);
               this.totalVases++;
            }

            this.vaseTarget = null;
            this.beginDropPickup(vec);
         }

         this.collectDrops(AutoEndPhase.FARMING);
      }
   }

   private boolean canApproachPot(BlockPos arg) {
      if (this.getPlayer().onGround() && !this.getPlayer().isInWater()) {
         if (Math.abs(arg.getY() - this.getPlayer().getY()) > 1.0) {
            return false;
         } else {
            double d = arg.getX() + 0.5 - this.getPlayer().getX();
            double d2 = arg.getZ() + 0.5 - this.getPlayer().getZ();
            double d3 = Math.hypot(d, d2);
            if (d3 < 2.0) {
               return false;
            } else {
               double d4 = (d3 - 1.3) / d3;
               return this.isWalkableLine(
                  new Vec3(this.getPlayer().getX() + d * d4, this.getPlayer().getY(), this.getPlayer().getZ() + d2 * d4),
                  true
               );
            }
         }
      } else {
         return false;
      }
   }

   private void collectDrops(AutoEndPhase arg) {
      this.lootingTicks++;
      this.mc.options.keyAttack.setDown(false);
      this.mc.options.keyUse.setDown(false);
      Vec3 vec = this.dropAnchorPos != null ? this.dropAnchorPos : this.getPlayer().position();
      ItemEntity item = null;
      double d = Double.MAX_VALUE;
      if (this.mc.level != null) {
         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof ItemEntity item2 && item2.isAlive() && (!(item2.distanceToSqr(vec) > 64.0) || !(item2.distanceToSqr(this.getPlayer()) > 36.0))) {
               if (!this.preexistingDropIds.contains(item2.getId())) {
                  this.newDropsAppeared = true;
               }

               if (!this.isTrashItem(item2.getItem()) && !this.ignoredDropIds.contains(item2.getId())) {
                  double d2 = item2.distanceToSqr(this.getPlayer());
                  if (d2 < d) {
                     d = d2;
                     item = item2;
                  }
               }
            }
         }
      }

      if (item != null) {
         this.noDropTicks = 0;
         if (item.getId() != this.currentDropId) {
            this.currentDropId = item.getId();
            this.dropStallTicks = 0;
            this.dropBestDist = d;
            this.path = null;
            this.pathIndex = 0;
         }

         this.dropStallTicks++;
         if (d < this.dropBestDist - 0.05) {
            this.dropBestDist = d;
            this.dropStallTicks = 0;
         }

         int i = this.scaledTimeout(d < 2.25 ? 30 : 60);
         if (this.dropStallTicks > i) {
            this.ignoredDropIds.add(item.getId());
            this.currentDropId = -1;
            this.path = null;
            this.pathIndex = 0;
            BotWalkQueries.resetKeys();
            return;
         }

         if (d > 6.25) {
            BlockPos pos = item.blockPosition();
            if (this.path == null || this.path.isEmpty() || this.pathIndex >= this.path.size() || this.path.get(this.path.size() - 1).distSqr(pos) > 4.0) {
               this.repathTo(pos, false);
            }

            if (this.path != null && this.pathIndex < this.path.size()) {
               this.followPath();
            } else {
               this.walkToward(item.position(), true);
            }
         } else if (BotWalkQueries.isBlockedHorizontally() && this.dropStallTicks > 12) {
            if (this.path == null || this.pathIndex >= this.path.size()) {
               this.repathTo(item.blockPosition(), false);
            }

            if (this.path != null && this.pathIndex < this.path.size()) {
               this.followPath();
            } else {
               this.walkToDrop(item.position());
            }
         } else {
            this.path = null;
            this.walkToDrop(item.position());
         }
      } else {
         this.noDropTicks++;
         double d3 = Math.hypot(vec.x - this.getPlayer().getX(), vec.z - this.getPlayer().getZ());
         if (!this.newDropsAppeared && this.dropAnchorPos != null && this.lootingTicks < 12 && d3 > 1.1 && this.isBlockPassable(BlockPos.containing(this.dropAnchorPos))) {
            this.walkToward(new Vec3(vec.x, this.getPlayer().getY(), vec.z), true);
         } else {
            BotWalkQueries.resetKeys();
         }
      }

      int i2 = this.newDropsAppeared ? 4 : 24;
      if (this.noDropTicks > i2 && this.lootingTicks > 8 || this.lootingTicks > this.scaledTimeout(160)) {
         BotWalkQueries.resetKeys();
         this.finishLootCycle(arg);
      }
   }

   private void walkToDrop(Vec3 arg) {
      LocalPlayer player = this.getPlayer();
      Vec3 vec = new Vec3(arg.x, player.getEyePosition().y - 0.6, arg.z);
      int i = this.walkPlanner.walkTo(this.mc, player, this.getWorld(), arg, this.currentYaw, this.currentPitch, vec, false, this.isWalkGuideActive(), this.walkModel());
      if (i != 0 && !this.isWalkGuideActive()) {
         BotWalkQueries.resetKeys();
      }

      this.botKeysActive = true;
      this.botSteerActive = true;
   }

   private void finishLootCycle(AutoEndPhase arg) {
      this.brokenVases++;
      this.vaseTarget = null;
      this.sandTarget = null;
      this.path = null;
      this.pathIndex = 0;
      this.collectingDrops = false;
      this.noDropTicks = 0;
      this.dropAnchorPos = null;
      this.newDropsAppeared = false;
      this.ignoredDropIds.clear();
      this.preexistingDropIds.clear();
      this.currentDropId = -1;
      this.dropStallTicks = 0;
      this.dropBestDist = Double.MAX_VALUE;
      this.targetPursuitTicks = 0;
      this.noPathTicks = 0;
      this.brushEngaged = false;
      this.vaseSearchCooldown = 0;
      this.sandSearchCooldown = 0;
      this.repathCooldown = 0;
      this.setPhase(arg);
   }

   private void capturePlayerSnapshot() {
      this.trackedPlayer = this.getPlayer();
      if (this.trackedPlayer != null) {
         this.personalizeByProfile(this.trackedPlayer);
         this.lookPlanner.reset(this.trackedPlayer.getYRot(), this.trackedPlayer.getXRot());
         this.currentYaw = this.trackedPlayer.getYRot();
         this.currentPitch = this.trackedPlayer.getXRot();
         this.trackedPlayerPos = this.trackedPlayer.position();
      }

      this.silentViewOwned = false;
      this.aimPending = false;
      this.endTickRan = false;
      this.humanAttackDown = false;
      this.humanUseDown = false;
   }

   private void releaseViewIfNeeded() {
      CrosshairOverride.clear();
      if (this.silentViewOwned) {
         this.silentViewOwned = false;
         if (this.driver == null && this.view.ownedBy(this)) {
            this.view.release(this.mc.player);
         }
      }
   }

   private boolean checkPlayerChanged() {
      LocalPlayer player = this.getPlayer();
      if (player == null) {
         return false;
      } else {
         boolean flag = this.trackedPlayer != player || this.trackedPlayerPos == null || player.position().distanceToSqr(this.trackedPlayerPos) > 400.0;
         if (flag) {
            if (this.driver == null) {
               this.view.reset();
            }

            if (this.trackedPlayer != player) {
               this.personalizeByProfile(player);
            }

            this.lookPlanner.reset(player.getYRot(), player.getXRot());
            this.currentYaw = player.getYRot();
            this.currentPitch = player.getXRot();
            this.trackedPlayer = player;
            this.silentViewOwned = false;
            this.path = null;
            this.pathIndex = 0;
            this.walkTrack = null;
            this.walkPlanner.reset();
         }

         this.trackedPlayerPos = player.position();
         return flag;
      }
   }

   private void setAim(float f, float g) {
      this.setAimRelaxed(f, g, false);
   }

   private void setAimRelaxed(float f, float g, boolean bl) {
      this.aimYaw = f;
      this.aimPitch = g;
      this.relaxedAimRequested = bl;
      this.tightAimEngaged = false;
      this.aimTolerance = 0.0;
      this.aimPending = true;
      this.holdLookPending = false;
   }

   private void aimAtPoint(Vec3 arg) {
      float[] fs = RotationMath.calculateAngle(arg);
      this.setAimRelaxed(fs[0], fs[1], false);
   }

   private void aimAtBlockPoint(BlockPos arg, Vec3 arg2) {
      this.aimAtPoint(arg2);
      this.aimTolerance = this.tightAimMode ? 0.25 : this.aimToleranceFor(arg, arg2);
   }

   private double aimToleranceFor(BlockPos arg, Vec3 arg2) {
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

   private void updateAimTightening(boolean bl) {
      if (!bl && !this.lookPlanner.isMoving()) {
         if (++this.aimIdleTicks >= 3) {
            this.tightAimMode = true;
         }
      } else {
         this.aimIdleTicks = 0;
      }
   }

   private void personalizeByProfile(Player arg) {
      String text = arg.getGameProfile() != null ? arg.getGameProfile().name() : null;
      long l = 1125899906842597L;
      if (text != null) {
         for (int i = 0; i < text.length(); i++) {
            l = l * 31L + Character.toLowerCase(text.charAt(i));
         }
      }

      this.lookPlanner.personalize(l);
      this.walkPlanner.personalize(l);
   }

   private void requestLookHold() {
      if (!this.aimPending) {
         this.holdLookPending = true;
      }
   }

   private boolean shouldLookAround() {
      if (this.lookAroundTicks > 0) {
         this.lookAroundTicks--;
         return true;
      } else if (this.lookAroundCooldown > 0) {
         this.lookAroundCooldown--;
         return false;
      } else if (!this.collectingDrops && (this.phase == AutoEndPhase.FARMING || this.phase == AutoEndPhase.FARMING_SAND || this.phase == AutoEndPhase.RUN_TO_FARM_COORDS)) {
         this.lookAroundCooldown = 2400 + this.random.nextInt(4200);
         this.lookAroundTicks = 8 + this.random.nextInt(26);
         return true;
      } else {
         return false;
      }
   }

   private void randomizeAimOffsets() {
      this.directPathConfirmed = false;
      this.tightAimMode = false;
      this.aimIdleTicks = 0;
      this.aimOffsetX = (this.random.nextDouble() - 0.5) * 0.34;
      this.aimOffsetY = (this.random.nextDouble() - 0.5) * 0.44;
      this.aimOffsetZ = (this.random.nextDouble() - 0.5) * 0.34;
      this.attackSuppressTicks = 1 + this.random.nextInt(4);
   }

   private boolean hasActivePath() {
      return this.path != null && this.pathIndex < this.path.size();
   }

   private float currentMoveYaw() {
      return (float)this.walkPlanner.moveYaw(this.currentYaw);
   }

   private void applyLook() {
      if (this.getPlayer() != null) {
         this.aimEngaged = this.aimPending && !this.relaxedAimRequested;
         boolean flag = this.walkPlanner.takeTurn(this.turnDelta);
         if (this.isWalkGuideActive() && !this.aimEngaged) {
            this.resetLookToPlayer();
         } else {
            if (this.mc.screen == null) {
               this.lookPlanner.setMouseStep(this.driver != null ? this.driver.mouseStep() : MouseSensitivityGrid.step());
               if (this.isContainerBusy()) {
                  this.lookPlanner.freeze();
               } else if (this.aimPending) {
                  if (this.relaxedAimRequested && this.tightAimEngaged) {
                     this.lookPlanner.aimTight(this.aimYaw, this.aimPitch);
                  } else if (this.relaxedAimRequested) {
                     this.lookPlanner.aimRelaxed(this.aimYaw, this.aimPitch);
                  } else {
                     this.lookPlanner.aim(this.aimYaw, this.aimPitch, this.aimTolerance);
                  }
               } else if (flag) {
                  this.lookPlanner.turn(this.turnDelta[0], this.turnDelta[1]);
               } else if (this.holdLookPending) {
                  this.lookPlanner.hold();
               } else {
                  this.lookPlanner.idle();
               }

               this.currentYaw = this.lookPlanner.getYaw();
               this.currentPitch = this.lookPlanner.getPitch();
            }

            this.aimPending = false;
            this.holdLookPending = false;
            if (this.driver != null) {
               if (this.mc.screen == null) {
                  this.driver.look(this.currentYaw, Mth.clamp(this.currentPitch, -90.0F, 90.0F));
               }
            } else {
               this.view.set(this, this.currentYaw, Mth.clamp(this.currentPitch, -90.0F, 90.0F));
            }

            this.silentViewOwned = true;
            if (this.mc.screen != null) {
               CrosshairOverride.clear();
            } else if (this.crosshairAimPos != null) {
               CrosshairOverride.aimAt(this.crosshairAimPos, this.currentYaw, this.currentPitch);
            }

            this.crosshairAimPos = null;
         }
      }
   }

   private void resetLookToPlayer() {
      this.aimPending = false;
      this.holdLookPending = false;
      LocalPlayer player = this.getPlayer();
      this.lookPlanner.reset(player.getYRot(), player.getXRot());
      this.currentYaw = player.getYRot();
      this.currentPitch = player.getXRot();
      if (this.silentViewOwned) {
         this.silentViewOwned = false;
         if (this.view.ownedBy(this)) {
            this.view.release(this.mc.player);
         }
      }

      if (this.mc.screen != null) {
         CrosshairOverride.clear();
      } else if (this.crosshairAimPos != null) {
         CrosshairOverride.aimAt(this.crosshairAimPos, this.currentYaw, this.currentPitch);
      }

      this.crosshairAimPos = null;
   }

   private boolean isContainerBusy() {
      return this.throwingTrash > 0 || !this.clickQueue.isEmpty() || this.containerClickDelay > 0;
   }

   private BlockHitResult crosshairBlockHit() {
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

   private BlockHitResult crosshairHitOn(BlockPos arg) {
      BlockHitResult hit = this.crosshairBlockHit();
      if (hit != null && hit.getType() == Type.BLOCK && hit.getBlockPos().equals(arg)) {
         this.crosshairAimPos = arg;
         return hit;
      } else {
         return null;
      }
   }

   private void walkTowardPoint(Vec3 arg) {
      this.walkToward(arg, false);
   }

   private void walkToward(Vec3 arg, boolean bl) {
      int i = this.walkPlanner.walkTo(this.mc, this.getPlayer(), this.getWorld(), arg, this.currentYaw, this.currentPitch, null, this.phase == AutoEndPhase.ESCAPING, this.isWalkGuideActive(), this.walkModel());
      if (i != 0 && !this.isWalkGuideActive()) {
         BotWalkQueries.resetKeys();
      }

      this.botKeysActive = true;
      this.botSteerActive = true;
   }

   private void followPath() {
      if (this.path != null && this.pathIndex < this.path.size()) {
         if (!this.isWalkGuideActive() && this.shouldLookAround()) {
            BotWalkQueries.resetKeys();
            this.requestLookHold();
         } else {
            if (this.walkTrack == null) {
               this.walkTrack = this.walkPlanner.plan(this.getWorld(), this.getPlayer(), this.path, this.path.get(this.path.size() - 1), new WalkConstraints());
               if (this.walkTrack == null) {
                  this.path = null;
                  this.pathIndex = 0;
                  return;
               }
            }

            Vec3 vec = this.lookAheadTarget;
            this.lookAheadTarget = null;
            int i = this.walkPlanner
               .follow(this.mc, this.getPlayer(), this.getWorld(), this.walkTrack, this.currentYaw, this.currentPitch, vec, this.phase == AutoEndPhase.ESCAPING, this.isWalkGuideActive(), this.walkModel());
            if (i == 2) {
               this.path = null;
               this.pathIndex = 0;
               this.walkTrack = null;
               this.repathCooldown = 0;
               if (!this.isWalkGuideActive()) {
                  BotWalkQueries.resetKeys();
               }
            } else if (i == 1) {
               this.pathIndex = this.path.size();
               this.walkTrack = null;
               if (!this.isWalkGuideActive()) {
                  BotWalkQueries.resetKeys();
               }
            } else {
               this.pathIndex = Math.min(this.path.size() - 1, this.walkTrack.nodeIndex(this.walkPlanner.stride.at()));
               this.botKeysActive = true;
               this.botSteerActive = true;
            }
         }
      }
   }

   private boolean isStraightPathClear(Vec3 arg) {
      return this.isWalkableLine(arg, true);
   }

   private boolean isWalkableLine(Vec3 arg, boolean bl) {
      if (this.getWorld() != null && this.getPlayer() != null) {
         Vec3 vec = this.getPlayer().position();
         double d = arg.x - vec.x;
         double d2 = arg.z - vec.z;
         double d3 = Math.hypot(d, d2);
         if (d3 < 0.1) {
            return true;
         } else {
            double d4 = this.currentStandY();
            int i = (int)Math.ceil(d3 / 0.45);

            for (int i2 = 1; i2 <= i; i2++) {
               double d5 = (double)i2 / i;
               double d6 = vec.x + d * d5;
               double d7 = vec.z + d2 * d5;
               if (!this.isColumnClearAt(d6, d7, d4)) {
                  return false;
               }

               if (bl && this.isBlockPassable(BlockPos.containing(d6, d4 - 0.2, d7))) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private double currentStandY() {
      return this.hasActivePath() ? BotWalkQueries.getStandY(this.path.get(this.pathIndex)) : this.getPlayer().getY();
   }

   private boolean isColumnClearAt(double d, double e, double f) {
      return this.isBoxClear(new AABB(d - 0.31, f + 0.6, e - 0.31, d + 0.31, f + 1.8, e + 0.31));
   }

   private boolean isBoxClear(AABB arg) {
      for (VoxelShape voxelShape : this.getWorld().getBlockCollisions(this.getPlayer(), arg)) {
         if (!voxelShape.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private boolean isBlockPassable(BlockPos arg) {
      return this.getWorld().getBlockState(arg).getCollisionShape(this.getWorld(), arg).isEmpty();
   }

   private void tickFarmingSand() {
      if (!this.hasUsableBrush()) {
         this.setPhase(AutoEndPhase.CHECK_PVP_COOLDOWN);
      } else {
         this.collectingDrops = false;
         this.noDropTicks = 0;
         if (this.sandTarget != null && (this.skippedTargets.contains(this.sandTarget) || !this.isSuspiciousSand(this.sandTarget))) {
            this.abandonSandTarget(false);
         }

         if (this.sandTarget == null && this.sandSearchCooldown <= 0) {
            this.sandTarget = this.findSandTarget();
            if (this.sandTarget == null) {
               this.sandSearchCooldown = 10;
            } else {
               this.targetPursuitTicks = 0;
               this.noPathTicks = 0;
               this.randomizeAimOffsets();
               this.repathTo(this.sandTarget, true);
            }
         }

         if (this.sandTarget == null) {
            this.wanderForTarget();
         } else {
            this.targetPursuitTicks++;
            double d = this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(this.sandTarget));
            boolean flag = this.hasExposedAimPoint(this.sandTarget);
            if (flag && d <= 16.0) {
               BotWalkQueries.resetKeys();
               this.path = null;
               this.pathIndex = 0;
               this.setPhase(AutoEndPhase.BRUSHING_SAND);
               this.brushTicks = 0;
               this.brushEngaged = false;
               this.noPathTicks = 0;
            } else if (this.targetPursuitTicks > this.scaledTimeout(300)) {
               this.abandonSandTarget(true);
            } else {
               if (!this.directPathConfirmed && flag && d <= 36.0 && this.isStraightPathClear(Vec3.atCenterOf(this.sandTarget))) {
                  this.directPathConfirmed = true;
               }

               if (this.directPathConfirmed && flag) {
                  this.lookAheadTarget = this.findAimPoint(this.sandTarget);
               }

               if (this.path != null && this.pathIndex < this.path.size()) {
                  this.followPath();
                  this.noPathTicks = 0;
               } else {
                  this.noPathTicks++;
                  if (this.noPathTicks >= 40) {
                     this.abandonSandTarget(true);
                  } else {
                     if (flag && d < 100.0) {
                        this.walkTowardPoint(Vec3.atCenterOf(this.sandTarget));
                     } else if (!this.repathTo(this.sandTarget, false)) {
                        BotWalkQueries.resetKeys();
                     }
                  }
               }
            }
         }
      }
   }

   private void abandonSandTarget(boolean bl) {
      if (bl && this.sandTarget != null) {
         this.skippedTargets.add(this.sandTarget);
      }

      this.directPathConfirmed = false;
      this.sandTarget = null;
      this.path = null;
      this.pathIndex = 0;
      this.noPathTicks = 0;
      this.targetPursuitTicks = 0;
      this.brushEngaged = false;
      this.mc.options.keyUse.setDown(false);
   }

   private BlockPos findSandTarget() {
      BlockPos pos = this.getPlayer().blockPosition();
      MutableBlockPos obj = new MutableBlockPos();
      ArrayList list = new ArrayList();

      for (Player player : this.getWorld().players()) {
         if (player != this.getPlayer()) {
            list.add(player.position());
         }
      }

      BlockPos pos2 = null;
      double d2 = Double.MAX_VALUE;

      for (int i = 0; i <= 32; i++) {
         for (int i2 = -i; i2 <= i; i2++) {
            for (int i3 = -i; i3 <= i; i3++) {
               if (Math.max(Math.abs(i2), Math.abs(i3)) == i) {
                  for (int i4 = -8; i4 <= 8; i4++) {
                     obj.set(pos.getX() + i2, pos.getY() + i4, pos.getZ() + i3);
                     if (this.isSuspiciousSand(obj) && !this.skippedTargets.contains(obj)) {
                        double d = obj.distSqr(pos);
                        Vec3 vec = Vec3.atCenterOf(obj);

                        for (Vec3 vec2 : (Iterable<Vec3>)(list)) {
                           if (vec2.distanceToSqr(vec) < 1600.0) {
                              d += 100000.0;
                              break;
                           }
                        }

                        if (d < d2) {
                           d2 = d;
                           pos2 = obj.immutable();
                        }
                     }
                  }
               }
            }
         }

         if (pos2 != null && d2 < 100000.0) {
            return pos2;
         }
      }

      return pos2;
   }

   private boolean isSuspiciousSand(BlockPos arg) {
      return this.getWorld() != null && arg != null ? this.getWorld().getBlockState(arg).is(Blocks.SUSPICIOUS_SAND) : false;
   }

   private void tickBrushingSand() {
      if (!this.hasUsableBrush()) {
         this.mc.options.keyUse.setDown(false);
         this.dropAnchorPos = this.sandTarget != null ? Vec3.atCenterOf(this.sandTarget) : this.getPlayer().position();
         this.sandTarget = null;
         this.collectingDrops = false;
         this.setPhase(AutoEndPhase.LOOTING_SAND);
      } else if (this.sandTarget != null && this.isSuspiciousSand(this.sandTarget)) {
         this.brushTicks++;
         int i = this.findBrushSlot(0, 9);
         if (i == -1) {
            int i3 = this.findBrushSlot(9, 36);
            if (i3 != -1 && this.clickQueue.isEmpty()) {
               int i2 = this.findEmptyHotbarSlot();
               if (i2 == -1) {
                  i2 = 8;
               }

               int i4 = i2;
               this.clickQueue.add(() -> this.clickInventorySlot(i3, i4, ClickType.SWAP));
            }
         } else {
            this.getPlayer().getInventory().setSelectedSlot(i);
            double d = this.getPlayer().getEyePosition().distanceToSqr(Vec3.atCenterOf(this.sandTarget));
            if (!(d > 5.0)) {
               if (!this.brushEngaged) {
                  this.brushEngaged = true;
                  this.brushTicks = 0;
                  this.path = null;
                  this.pathIndex = 0;
               }

               BotWalkQueries.resetKeys();
               this.aimAtBlockPoint(this.sandTarget, Vec3.atCenterOf(this.sandTarget));
               BlockHitResult hit = this.crosshairHitOn(this.sandTarget);
               boolean flag = hit != null;
               this.updateAimTightening(flag);
               if (flag && this.attackSuppressTicks > 0) {
                  this.attackSuppressTicks--;
                  flag = false;
                  hit = null;
               }

               if (flag) {
                  this.mc.options.keyUse.setDown(true);
                  if (!this.getPlayer().isUsingItem()) {
                     BlockHitResult hit2 = hit;
                     CrosshairOverride.later(
                        () -> {
                           if (this.mc.gameMode != null
                              && this.mc.player != null
                              && !this.mc.player.isUsingItem()
                              && isUnbreakableBrush(this.mc.player.getMainHandItem())) {
                              this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hit2);
                              this.mc.player.startUsingItem(InteractionHand.MAIN_HAND);
                           }
                        }
                     );
                  }

                  this.noPathTicks = 0;
               } else {
                  this.mc.options.keyUse.setDown(false);
                  this.noPathTicks++;
                  if (this.noPathTicks > 40) {
                     this.skippedTargets.add(this.sandTarget);
                     this.sandTarget = null;
                     this.noPathTicks = 0;
                     this.brushEngaged = false;
                     this.setPhase(AutoEndPhase.FARMING_SAND);
                     return;
                  }
               }

               if (this.brushTicks > 200) {
                  this.skippedTargets.add(this.sandTarget);
                  this.dropAnchorPos = Vec3.atCenterOf(this.sandTarget);
                  this.sandTarget = null;
                  this.brushEngaged = false;
                  this.mc.options.keyUse.setDown(false);
                  this.collectingDrops = false;
                  this.setPhase(AutoEndPhase.LOOTING_SAND);
               }
            } else {
               this.brushEngaged = false;
               this.mc.options.keyUse.setDown(false);
               if (this.hasExposedAimPoint(this.sandTarget)) {
                  this.walkTowardPoint(Vec3.atCenterOf(this.sandTarget));
               } else {
                  if (this.path == null || this.pathIndex >= this.path.size()) {
                     this.repathTo(this.sandTarget, false);
                  }

                  if (this.path != null && this.pathIndex < this.path.size()) {
                     this.followPath();
                  } else {
                     BotWalkQueries.resetKeys();
                  }
               }

               if (this.brushTicks > this.scaledTimeout(120)) {
                  this.skippedTargets.add(this.sandTarget);
                  this.sandTarget = null;
                  this.mc.options.keyUse.setDown(false);
                  this.setPhase(AutoEndPhase.FARMING_SAND);
               }
            }
         }
      } else {
         this.mc.options.keyUse.setDown(false);
         this.dropAnchorPos = this.sandTarget != null ? Vec3.atCenterOf(this.sandTarget) : this.getPlayer().position();
         if (this.sandTarget != null) {
            this.skippedTargets.add(this.sandTarget);
            this.totalSand++;
         }

         this.sandTarget = null;
         this.collectingDrops = false;
         this.setPhase(AutoEndPhase.LOOTING_SAND);
      }
   }

   private void tickLootingSand() {
      if (!this.collectingDrops) {
         this.beginDropPickup(this.dropAnchorPos != null ? this.dropAnchorPos : this.getPlayer().position());
      }

      this.collectDrops(this.hasUsableBrush() ? AutoEndPhase.FARMING_SAND : AutoEndPhase.CHECK_PVP_COOLDOWN);
   }

   private boolean hasUsableBrush() {
      return this.findBrushSlot(0, 36) != -1;
   }

   private static boolean isUnbreakableBrush(ItemStack arg) {
      if (!arg.is(Items.BRUSH)) {
         return false;
      } else if (arg.has(DataComponents.UNBREAKABLE)) {
         return true;
      } else {
         ItemLore loreComponent = (ItemLore)arg.get(DataComponents.LORE);
         if (loreComponent == null) {
            return false;
         } else {
            for (Component message : loreComponent.lines()) {
               if (message.getString().toLowerCase().contains("неразрушаем")) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private int findBrushSlot(int i, int j) {
      for (int i2 = i; i2 < j; i2++) {
         if (isUnbreakableBrush(this.getPlayer().getInventory().getItem(i2))) {
            return i2;
         }
      }

      return -1;
   }

   private void tickCheckPvpCooldown() {
      if (this.tickCounter - this.lastPvpTick > 60) {
         this.lootAnarchyIndex++;
         this.setPhase(AutoEndPhase.TELEPORT_TO_SAVE);
         this.wanderDestPos = null;
      } else {
         this.wanderWhileWaiting();
      }
   }

   private void wanderWhileWaiting() {
      Player player = this.nearestOtherPlayer();
      if (player != null) {
         if (this.repathCooldown <= 0 && (this.wanderDestPos == null || this.wanderDestPos.distSqr(this.getPlayer().blockPosition()) < 10.0 || player.distanceToSqr(this.getPlayer()) < 400.0)
            )
          {
            Vec3 vec = this.rotateFlat(
               this.getPlayer().position().subtract(player.position()).normalize(), Math.toRadians(this.random.nextGaussian() * 20.0)
            );
            double d = 26.0 + this.random.nextDouble() * 14.0;
            this.wanderDestPos = this.findStandableNear(this.getPlayer().blockPosition().offset((int)(vec.x * d), 0, (int)(vec.z * d)));
            this.repathCooldown = 10;
            this.adoptPath(this.pathFromPlayer(this.wanderDestPos));
         }
      } else if (this.repathCooldown <= 0 && (this.wanderDestPos == null || this.wanderDestPos.distSqr(this.getPlayer().blockPosition()) < 4.0)) {
         double d3 = this.random.nextDouble() * Math.PI * 2.0;
         double d2 = 18.0 + this.random.nextDouble() * 20.0;
         this.wanderDestPos = this.findStandableNear(this.getPlayer().blockPosition().offset((int)Math.round(Math.cos(d3) * d2), 0, (int)Math.round(Math.sin(d3) * d2)));
         this.repathCooldown = 10;
         this.adoptPath(this.pathFromPlayer(this.wanderDestPos));
      }

      if (this.path != null && this.pathIndex < this.path.size()) {
         this.followPath();
      } else {
         BotWalkQueries.resetKeys();
      }
   }

   private boolean isPvpModeActive() {
      return BossBarAccess.contains(this.mc, "PvP-режим активен");
   }

   private void tickTeleportToSave() {
      String text = stripLeadingSlashes(this.saveEndCommand.get());
      if (!AnarchySlotRegistry.enter(this.anarchySlotKey(), text)) {
         this.notifyQueueWait("На сейве уже 3 наших - ждём очереди");
      } else {
         this.statusNote = "";
         this.getNetworkHandler().sendCommand(text);
         this.dumpDone = false;
         this.foodRestocked = false;
         this.invisRestocked = false;
         this.speedRestocked = false;
         this.resetPotionEffectTracking();
         this.resetRestockTrip();
         this.restockChestPos = null;
         this.brokenVases = 0;
         this.skippedTargets.clear();
         this.wanderDestPos = null;
         this.warpPhaseTicks = 0;
         this.warpHomeSent = false;
         this.warpCommandPos = null;
         this.portalWaitTicks = 0;
         this.inventoryHandlingPaused = false;
         this.setPhase(AutoEndPhase.WARPING_TO_SAVE_BASE);
      }
   }

   private void tickWarpingToSaveBase() {
      BotWalkQueries.resetKeys();
      this.sneakOnClimbable();
      this.warpPhaseTicks++;
      if (this.teleportCountdownSeconds() > 0) {
         this.portalWaitTicks = 0;
      } else if (this.warpPhaseTicks >= 60) {
         this.setPhase(AutoEndPhase.RESTOCK_AND_DUMP);
      }
   }

   public boolean isTrashItem(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else {
         SetSetting setSetting = this.lootList();
         if (this.trashCacheTick != this.tickCounter || this.trashCacheVersion != setSetting.version() || this.trashCache.size() > 512) {
            this.trashCache.clear();
            this.trashCacheTick = this.tickCounter;
            this.trashCacheVersion = setSetting.version();
         }

         Boolean bool = this.trashCache.get(arg);
         if (bool == null) {
            bool = this.computeTrashItem(arg, setSetting);
            this.trashCache.put(arg, bool);
         }

         return bool;
      }
   }

   private boolean computeTrashItem(ItemStack arg, SetSetting setSetting) {
      if (this.isKeepItem(arg)) {
         return false;
      } else if (arg.is(Items.BRUSH)) {
         return true;
      } else if (LootItemCatalog.picked(arg, setSetting.ids())) {
         return false;
      } else if (LootItemCatalog.known(arg)) {
         return true;
      } else {
         Item item = arg.getItem();
         String text = item.getDescriptionId().toLowerCase();
         if (item == Items.DRAGON_HEAD) {
            return false;
         } else if (item == Items.GOLDEN_CARROT) {
            return false;
         } else if (item == Items.VILLAGER_SPAWN_EGG || item == Items.ZOMBIE_VILLAGER_SPAWN_EGG) {
            return false;
         } else if (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE) {
            return false;
         } else if (item == Items.HEAVY_CORE) {
            return false;
         } else if (text.contains("head") || text.contains("skull")) {
            return false;
         } else if (item == Items.IRON_NUGGET) {
            return false;
         } else {
            String text2 = arg.getHoverName().getString().toLowerCase();
            if (text.contains("arrow")) {
               return text2.contains("зевс")
                     || text2.contains("кровав")
                     || text2.contains("мучительн")
                  ? true
                  : item != Items.TIPPED_ARROW && !arg.has(DataComponents.CUSTOM_NAME);
            } else if (text2.contains("хлопушк")) {
               return true;
            } else if (item == Items.LEAD) {
               return true;
            } else if (item == Items.DRAGON_BREATH) {
               return true;
            } else if (item == Items.EGG) {
               return true;
            } else if (item == Items.GLASS_BOTTLE) {
               return true;
            } else if (item == Items.FEATHER) {
               return !arg.has(DataComponents.CUSTOM_NAME);
            } else if (item == Items.HONEY_BOTTLE || item == Items.HONEYCOMB) {
               return true;
            } else if (item == Items.ENCHANTING_TABLE) {
               return true;
            } else if (item == Items.BOOKSHELF) {
               return true;
            } else if (item == Items.GHAST_TEAR) {
               return true;
            } else if (item == Items.SHULKER_SHELL) {
               return true;
            } else if (item == Items.FERMENTED_SPIDER_EYE) {
               return true;
            } else if (item == Items.END_CRYSTAL) {
               return true;
            } else if (item == Items.BOW) {
               return true;
            } else if (item == Items.LEATHER) {
               return true;
            } else if (item == Items.EMERALD) {
               return true;
            } else if (item == Items.IRON_INGOT) {
               return true;
            } else if (item == Items.GOLD_INGOT || item == Items.GOLD_NUGGET) {
               return true;
            } else if (item == Items.NAUTILUS_SHELL) {
               return true;
            } else if (item == Items.GUNPOWDER) {
               return true;
            } else if (item == Items.CHORUS_FRUIT || item == Items.POPPED_CHORUS_FRUIT) {
               return true;
            } else if (text.contains("_sword")) {
               return true;
            } else if (item == Items.BONE) {
               return true;
            } else if (text.contains("horse_armor") || text.contains("wolf_armor")) {
               return true;
            } else if (item == Items.BLAZE_ROD) {
               return true;
            } else if (item == Items.SLIME_BALL) {
               return true;
            } else if (arg.has(DataComponents.FOOD)) {
               return true;
            } else if (text.contains("spawn_egg")) {
               return true;
            } else if (item == Items.ENDER_CHEST) {
               return true;
            } else if (item == Items.FIREWORK_ROCKET) {
               return true;
            } else if (item == Items.ENCHANTED_BOOK || item == Items.BOOK || item == Items.WRITTEN_BOOK || item == Items.WRITABLE_BOOK) {
               return true;
            } else if (text.contains("anvil")) {
               return true;
            } else if (text.contains("template")) {
               return true;
            } else if (text.contains("shovel")) {
               return true;
            } else if (item == Items.WITHER_ROSE) {
               return true;
            } else if (item == Items.TRIDENT) {
               return true;
            } else if (item == Items.CONDUIT) {
               return true;
            } else if (text.contains("music_disc")) {
               return true;
            } else if (text.contains("vault")) {
               return true;
            } else if (item == Items.PUFFERFISH) {
               return true;
            } else if (item == Items.COD_BUCKET || item == Items.SALMON_BUCKET || item == Items.TROPICAL_FISH_BUCKET || item == Items.PUFFERFISH_BUCKET) {
               return true;
            } else if (text.contains("banner")) {
               return true;
            } else if (item == Items.STRING) {
               return true;
            } else if (item == Items.NAME_TAG) {
               return true;
            } else if (item == Items.HEART_OF_THE_SEA) {
               return true;
            } else if ((
                  text.endsWith("_helmet")
                     || text.endsWith("_chestplate")
                     || text.endsWith("_leggings")
                     || text.endsWith("_boots")
               )
               && !text.contains("netherite")) {
               return true;
            } else if (text.contains("diamond_pickaxe") || text.contains("diamond_axe")) {
               return true;
            } else {
               return !text.contains("netherite_pickaxe") && !text.contains("netherite_axe")
                  ? item == Items.STONE_AXE
                  : true;
            }
         }
      }
   }

   private void updateBaseTransition() {
      if (this.phase == AutoEndPhase.TELEPORT_TO_SAVE || this.phase == AutoEndPhase.WARPING_TO_SAVE_BASE || this.phase == AutoEndPhase.RESTOCK_AND_DUMP || this.phase == AutoEndPhase.TELEPORT_TO_LOOT) {
         this.recentlyAtBase = true;
         this.baseLeaveDelayTicks = -1;
         this.postBaseTrashTicks = 0;
      } else if (!this.recentlyAtBase) {
         if (this.postBaseTrashTicks > 0) {
            this.postBaseTrashTicks--;
         }
      } else {
         if (this.baseLeaveDelayTicks < 0) {
            boolean flag = this.warpOriginLevel != null && this.getWorld() != this.warpOriginLevel;
            if (!flag && !this.isInEnd()) {
               return;
            }

            this.baseLeaveDelayTicks = 10 + this.random.nextInt(20);
         }

         if (this.baseLeaveDelayTicks-- <= 0) {
            this.recentlyAtBase = false;
            this.warpOriginLevel = null;
            this.baseLeaveDelayTicks = -1;
            this.postBaseTrashTicks = 400;
         }
      }
   }

   private void manageTrashItems() {
      if (!this.driveQuickDrop()) {
         if (this.mc.screen == null && this.clickQueue.isEmpty() && this.throwingTrash <= 0) {
            if (this.quickDropCooldown <= 0 && this.canQuickDrop()) {
               int i = this.nearestTrashHotbarSlot();
               if (i != -1) {
                  if (this.quickDropRate > 10.0F) {
                     this.quickDropCooldown = 200 + this.random.nextInt(200);
                     return;
                  }

                  this.beginQuickDrop(i);
                  return;
               }
            }

            if (!this.recentlyAtBase && this.phase != AutoEndPhase.ESCAPING) {
               if (!this.mc.options.keyAttack.isDown()) {
                  if (!this.collectingDrops || this.getPlayer().getInventory().getFreeSlot() == -1) {
                     int i4 = 0;
                     int i2 = 0;

                     for (int i3 = 9; i3 < 36; i3++) {
                        ItemStack stack = this.getPlayer().getInventory().getItem(i3);
                        if (stack.isEmpty()) {
                           i2++;
                        } else if (this.isTrashItem(stack)) {
                           i4++;
                        }
                     }

                     if (i4 != 0) {
                        if (this.postBaseTrashTicks > 0 || i2 <= 3 || i4 >= 5 || this.getPlayer().getInventory().getFreeSlot() == -1) {
                           this.postBaseTrashTicks = 0;

                           for (int i5 = 0; i5 < 9; i5++) {
                              if (this.isTrashItem(this.getPlayer().getInventory().getItem(i5))) {
                                 i4++;
                              }
                           }

                           this.throwingTrash = 1;
                           this.trashThrowRemaining = i4;
                           this.trashThrowDelay = 3 + (this.random.nextFloat() < 0.4F ? 1 : 0);
                           this.trashThrowElapsed = 0;
                           this.trashThrowTimeout = 30 + i4 * 6;
                           this.lastThrownSlot = -1;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void driveTrashThrowing() {
      this.trashThrowElapsed++;
      if (this.trashThrowElapsed > this.trashThrowTimeout || this.mc.screen != null || this.getPlayer() == null || this.phase == AutoEndPhase.ESCAPING || this.recentlyAtBase) {
         this.finishTrashThrowing();
      } else if (this.trashThrowDelay > 0) {
         this.trashThrowDelay--;
      } else if (this.isMovementSilent()) {
         if (this.trashThrowRemaining <= 0) {
            this.finishTrashThrowing();
         } else {
            int i = this.nearestTrashSlot();
            if (i == -1) {
               this.trashThrowRemaining = 0;
               this.trashThrowDelay = 1 + this.random.nextInt(2);
            } else {
               this.clickInventorySlot(i, 1, ClickType.THROW);
               this.lastThrownSlot = i;
               this.trashThrowRemaining--;
               int i2 = this.trashThrowRemaining > 0 ? this.nearestTrashSlot() : -1;
               if (i2 == -1) {
                  this.trashThrowRemaining = 0;
                  this.trashThrowDelay = 1 + this.random.nextInt(2);
               } else {
                  this.trashThrowDelay = this.throwDelayForDistance(slotDistance(i, i2));
               }
            }
         }
      }
   }

   private void finishTrashThrowing() {
      this.throwingTrash = 0;
      this.trashThrowRemaining = 0;
      this.trashThrowDelay = 0;
      this.trashThrowElapsed = 0;
      this.trashThrowTimeout = 0;
      this.lastThrownSlot = -1;
      this.closeInventoryIfNeeded();
      this.restoreMovementKeys();
   }

   private int nearestTrashSlot() {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = this.lastThrownSlot != -1 ? this.lastThrownSlot : 13;
      int i2 = -1;
      double d = Double.MAX_VALUE;

      for (int i3 = 0; i3 < 36; i3++) {
         if (this.isTrashItem(playerInventory.getItem(i3))) {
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

   private int throwDelayForDistance(double d) {
      int i = d <= 1.5 ? 2 : (d <= 4.0 ? 3 : 4);
      float f = this.random.nextFloat();
      if (i == 2 && f < 0.12F) {
         i = 1;
      } else if (f > 0.65F) {
         i++;
      }

      return i - 1;
   }

   private void restoreMovementKeys() {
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

   private void clickInventorySlot(int i, int j, ClickType arg) {
      if (this.mc.gameMode != null && this.getPlayer() != null) {
         int i2 = i < 9 ? i + 36 : i;
         this.mc.gameMode.handleInventoryMouseClick(this.getPlayer().inventoryMenu.containerId, i2, j, arg, this.getPlayer());
         if (this.mc.screen == null) {
            this.inventoryClosePending = true;
         }
      }
   }

   private void closeInventoryIfNeeded() {
      if (this.inventoryClosePending) {
         this.inventoryClosePending = false;
         if (this.mc.screen == null && this.getPlayer() != null && this.getNetworkHandler() != null) {
            this.getNetworkHandler().send(new ServerboundContainerClosePacket(this.getPlayer().inventoryMenu.containerId));
         }
      }
   }

   private boolean canQuickDrop() {
      return this.mc.screen == null
         && !this.inventoryClosePending
         && this.clickQueue.isEmpty()
         && this.throwingTrash == 0
         && !this.recentlyAtBase
         && !this.mc.options.keyAttack.isDown()
         && !this.mc.options.keyUse.isDown()
         && !this.getPlayer().isUsingItem()
         && !this.getPlayer().isSpectator()
         && this.phase != AutoEndPhase.BRUSHING_SAND
         && this.phase != AutoEndPhase.ESCAPING
         && this.phase != AutoEndPhase.LOOTING_VASE
         && !this.directPathConfirmed;
   }

   private int nearestTrashHotbarSlot() {
      Inventory playerInventory = this.getPlayer().getInventory();
      int i = playerInventory.getSelectedSlot();
      int i2 = -1;

      for (int i3 = 0; i3 < 9; i3++) {
         if (this.isTrashItem(playerInventory.getItem(i3)) && (i2 == -1 || Math.abs(i3 - i) < Math.abs(i2 - i))) {
            i2 = i3;
         }
      }

      return i2;
   }

   private void beginQuickDrop(int i) {
      this.resetQuickDrop();
      this.quickDropSlot = i;
      boolean flag = this.getPlayer().getInventory().getSelectedSlot() == i;
      this.quickDropDelay = flag ? 0 : this.randomQuickDropDelay();
      this.getPlayer().getInventory().setSelectedSlot(i);
   }

   private int randomQuickDropDelay() {
      float f = this.random.nextFloat();
      return f < 0.2F ? 0 : (f < 0.6F ? 1 : (f < 0.9F ? 2 : 3));
   }

   private void resetQuickDrop() {
      this.quickDropSlot = -1;
      this.quickDropDelay = 0;
      this.quickDropPending = false;
      this.quickDropWaitTicks = 0;
      this.quickDropResult = 0;
   }

   private boolean driveQuickDrop() {
      if (this.quickDropSlot == -1) {
         return false;
      } else if (this.quickDropPending) {
         if (this.quickDropResult == 0 && ++this.quickDropWaitTicks <= 3) {
            return true;
         } else {
            boolean flag = this.quickDropResult > 0;
            this.resetQuickDrop();
            if (flag) {
               this.quickDropRate++;
               this.quickDropCooldown = this.random.nextInt(3);
            } else {
               this.quickDropCooldown = 8 + this.random.nextInt(12);
            }

            return false;
         }
      } else {
         Inventory playerInventory = this.getPlayer().getInventory();
         if (this.canQuickDrop() && this.isTrashItem(playerInventory.getItem(this.quickDropSlot))) {
            if (playerInventory.getSelectedSlot() != this.quickDropSlot) {
               this.resetQuickDrop();
               this.quickDropCooldown = 10 + this.random.nextInt(10);
               return false;
            } else if (this.quickDropDelay-- > 0) {
               return true;
            } else {
               int i = this.quickDropSlot;
               int i2 = ++this.quickDropAttemptId;
               this.quickDropPending = true;
               this.quickDropWaitTicks = 0;
               this.quickDropResult = 0;
               CrosshairOverride.later(() -> {
                  boolean var3x = this.performQuickDrop(i, i2);
                  if (i2 == this.quickDropAttemptId) {
                     this.quickDropResult = var3x ? 1 : -1;
                  }
               });
               return true;
            }
         } else {
            this.resetQuickDrop();
            this.quickDropCooldown = 4 + this.random.nextInt(8);
            return false;
         }
      }
   }

   private boolean performQuickDrop(int i, int j) {
      LocalPlayer player = this.mc.player;
      if (j == this.quickDropAttemptId && this.quickDropPending && player != null && this.mc.screen == null && !player.isSpectator() && player.getInventory().getSelectedSlot() == i) {
         ItemStack stack = player.getMainHandItem();
         if (!this.isTrashItem(stack)) {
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

   public boolean busy() {
      return !this.clickQueue.isEmpty() || this.throwingTrash > 0 || this.containerClickDelay > 0 || this.mc.screen instanceof ContainerScreen;
   }

   private void stowHotbarLoot() {
      if (this.mc.screen == null && this.clickQueue.isEmpty() && this.throwingTrash <= 0 && this.quickDropSlot == -1) {
         int i = 0;

         for (int i2 = 0; i2 < 9; i2++) {
            if (this.getPlayer().getInventory().getItem(i2).isEmpty()) {
               i++;
            }
         }

         if (i < 2) {
            for (int i5 = 0; i5 < 9; i5++) {
               ItemStack stack = this.getPlayer().getInventory().getItem(i5);
               if (!this.isTrashItem(stack) && !this.isKeepItem(stack)) {
                  int i3 = this.findEmptyMainSlot();
                  if (i3 == -1) {
                     return;
                  }

                  int i4 = i5;
                  this.clickQueue.add(() -> this.clickInventorySlot(i3, i4, ClickType.SWAP));
                  return;
               }
            }
         }
      }
   }

   private int findEmptyMainSlot() {
      for (int i = 9; i < 36; i++) {
         if (this.getPlayer().getInventory().getItem(i).isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   private boolean isKeepItem(ItemStack arg) {
      if (arg.isEmpty()) {
         return true;
      } else {
         return arg.getItem() != Items.GOLDEN_CARROT && !isUnbreakableBrush(arg) && arg.getItem() != Items.WATER_BUCKET ? this.isInvisibilityPotion(arg) || this.isSpeedPotion(arg) : true;
      }
   }

   private Player nearestOtherPlayer() {
      Player player = null;
      double d = 2500.0;

      for (Player player2 : this.getWorld().players()) {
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

   private int findHotbarItemSlot(Item arg) {
      for (int i = 0; i < 9; i++) {
         if (this.getPlayer().getInventory().getItem(i).getItem() == arg) {
            return i;
         }
      }

      return -1;
   }

   private int findInvisHotbarSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.isInvisibilityPotion(this.getPlayer().getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private int findInvisPotionSlot() {
      for (int i = 9; i < 36; i++) {
         if (this.isInvisibilityPotion(this.getPlayer().getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private boolean isInvisibilityPotion(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else if (arg.getItem() != Items.POTION && arg.getItem() != Items.SPLASH_POTION && arg.getItem() != Items.LINGERING_POTION) {
         return false;
      } else {
         PotionContents potionContentsComponent = (PotionContents)arg.get(DataComponents.POTION_CONTENTS);
         if (potionContentsComponent != null) {
            int i = 0;
            boolean flag = false;

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
               i++;
               if (statusEffectInstance.getEffect() == MobEffects.INVISIBILITY) {
                  flag = true;
               }
            }

            if (i > 0) {
               return i == 1 && flag;
            }
         }

         String text = arg.getHoverName().getString().toLowerCase();
         return text.contains("невидим");
      }
   }

   private int findSpeedHotbarSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.isSpeedPotion(this.getPlayer().getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private int findSpeedPotionSlot() {
      for (int i = 9; i < 36; i++) {
         if (this.isSpeedPotion(this.getPlayer().getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private boolean isSpeedPotion(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else if (arg.getItem() != Items.POTION && arg.getItem() != Items.SPLASH_POTION && arg.getItem() != Items.LINGERING_POTION) {
         return false;
      } else {
         PotionContents potionContentsComponent = (PotionContents)arg.get(DataComponents.POTION_CONTENTS);
         if (potionContentsComponent != null) {
            int i = 0;
            boolean flag = false;

            for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
               i++;
               if (statusEffectInstance.getEffect() == MobEffects.SPEED) {
                  flag = true;
               }
            }

            if (i > 0) {
               return i == 1 && flag;
            }
         }

         String text = arg.getHoverName().getString().toLowerCase();
         return text.contains("скорост") || text.contains("speed");
      }
   }
}
