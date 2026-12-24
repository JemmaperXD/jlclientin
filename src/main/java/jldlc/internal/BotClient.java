package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.modules.ModuleManager;
import jldlc.modules.player.AutoMine;
import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.UUIDUtil;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.network.protocol.login.LoginProtocols;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.world.InteractionResult.Fail;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.client.multiplayer.ServerData.ServerPackStatus;

public final class BotClient implements BotDriver {
   private static final Minecraft CLIENT = Minecraft.getInstance();
   private static final long TICK_NANOS = 50000000L;
   private static final long DRAIN_NANOS = 6000000L;
   private static final String LOGIN_PREFIX = "/login ";
   private static final Pattern AN_COMMAND_PATTERN = Pattern.compile("/an\\s*(\\d+)\\s*", 2);
   private static final double ENTITY_TICK_RANGE_SQ = 2304.0;
   private static final double[] SENSITIVITIES = new double[]{0.5, 0.47, 0.43, 0.39, 0.52, 0.55, 0.36, 0.45, 0.41};
   private final String name;
   private final UUID uuid;
   private final Random random = new Random();
   private final double sensitivity;
   volatile String address;
   private volatile BotConnectionState status = BotConnectionState.OFFLINE;
   private volatile String statusText = "";
   private volatile long statusTime = System.currentTimeMillis();
   volatile BotConnection connection;
   private volatile boolean quitRequested;
   private volatile boolean connecting;
   BotPacketListener handler;
   LocalPlayer player;
   ClientLevel world;
   MultiPlayerGameMode interaction;
   Screen screen;
   HitResult crosshair;
   Entity targeted;
   Entity camera;
   boolean[] keyPressed = new boolean[0];
   int[] keyTimes = new int[0];
   final Map<UUID, LerpingBossEvent> bossBars = new LinkedHashMap<>();
   final SilentHitState silent = new SilentHitState();
   volatile Object[] fabricAddons;
   final BotChatLog chat = new BotChatLog();
   final ResourcePackResponder packs = new ResourcePackResponder();
   final BotInputState control = new BotInputState();
   final CaptchaTracker captcha = new CaptchaTracker(this);
   private final ArrayDeque<Runnable> postedTasks = new ArrayDeque<>();
   private final List<ScheduledTask> scheduledTasks = new ArrayList<>();
   private volatile boolean freshLogin;
   private long lastSentTime;
   Component tabHeader;
   Component tabFooter;
   Component serverLabel;
   private Component actionBar;
   private long actionBarTime;
   private Component title;
   private Component subtitle;
   private long titleTime;
   private String screenTitle;
   private final AutoEndModule autoEnd;
   private boolean wantAutoEnd;
   private final AutoWarden autoWarden;
   private boolean wantAutoWarden;
   private final AutoMine autoMine;
   private boolean wantAutoMine;
   private final AncientFarmerModule ancientFarmer;
   private boolean wantAncientFarmer;
   private final BotCameraRenderer cameraRenderer = new BotCameraRenderer(this);
   private int loadStage;
   private int loadTicks;
   private int deadTicks;
   private int respawnDelay = 35;
   private int attackPauseTicks;
   int itemUseCooldown;
   private long nextTickNanos;
   private int errorCount;
   private long errorWindowStart;
   private float tickMillis;
   private long lastTickNanos;
   private float peakTickMillis;
   private volatile long lastPacketTime;
   private String pendingAnCommand;
   private long anCommandTime;
   private boolean autoReconnect = true;
   private boolean userDisconnect;
   private long reconnectAt;
   private String loginCommand;
   private int loginRetryTicks = -1;
   private long loginPromptUntil;
   private int automationRestartTicks = -1;
   private final BotRadarTexture radar = new BotRadarTexture(this);

   BotClient(String string, String string2) {
      this.name = string;
      this.uuid = UUIDUtil.createOfflinePlayerUUID(string);
      this.address = string2;
      this.sensitivity = SENSITIVITIES[this.random.nextInt(SENSITIVITIES.length)];
      this.autoEnd = new AutoEndModule();
      this.autoEnd.attachBot(this);
      AutoEndModule mpq2 = mainAutoEnd();
      if (mpq2 != null) {
         this.autoEnd.copySettingsFrom(mpq2);
      }

      this.autoWarden = new AutoWarden();
      this.autoWarden.attachBot(this);
      AutoWarden nxa2 = mainAutoWarden();
      if (nxa2 != null) {
         this.autoWarden.copySettingsFrom(nxa2);
      }

      this.autoMine = new AutoMine();
      this.autoMine.attachBot(this);
      ModuleManager module = moduleManager();
      AutoMine autoMine = module == null ? null : module.get(AutoMine.class);
      if (autoMine != null && !autoMine.isBotInstance()) {
         this.autoMine.copySettingsFrom(autoMine);
      }

      this.ancientFarmer = new AncientFarmerModule();
      this.ancientFarmer.attachBot(this);
      AncientFarmerModule lqq2 = AncientFarmerModule.get();
      if (lqq2 != null && lqq2 != this.ancientFarmer) {
         this.ancientFarmer.copySettingsFrom(lqq2);
      }
   }

   double sensitivity() {
      return this.sensitivity;
   }

   private static ModuleManager moduleManager() {
      Jldlc client = Jldlc.getInstance();
      return client == null ? null : client.getModuleManager();
   }

   private static AutoEndModule mainAutoEnd() {
      ModuleManager module = moduleManager();
      AutoEndModule mpq2 = module == null ? null : module.get(AutoEndModule.class);
      return mpq2 != null && !mpq2.isBotInstance() ? mpq2 : null;
   }

   private static AutoWarden mainAutoWarden() {
      ModuleManager module = moduleManager();
      AutoWarden nxa2 = module == null ? null : module.get(AutoWarden.class);
      return nxa2 != null && !nxa2.isBotInstance() ? nxa2 : null;
   }

   public void connect() {
      if (this.connection == null && !this.connecting) {
         this.quitRequested = false;
         this.userDisconnect = false;
         this.reconnectAt = 0L;
         if (!BotManager.get().tryStartJoin(this)) {
            this.reconnectAt = System.currentTimeMillis() + 1200L + this.random.nextInt(1300);
            this.setStatus(BotConnectionState.QUEUED, "в очереди на вход");
         } else {
            this.connecting = true;
            this.setStatus(BotConnectionState.CONNECTING, "подключение");
            String text = this.address;
            Util.ioPool().execute(() -> this.connectAsync(text));
         }
      }
   }

   boolean isJoining() {
      return this.connecting || this.status == BotConnectionState.CONNECTING || this.status == BotConnectionState.LOGIN || this.status == BotConnectionState.JOINING;
   }

   private void connectAsync(String string) {
      try {
         ServerAddress serverAddress = ServerAddress.parseString(string);
         Optional opt = ServerNameResolver.DEFAULT.resolveAddress(serverAddress).map(ResolvedServerAddress::asInetSocketAddress);
         if (opt.isEmpty()) {
            this.connectFailed("сервер не найден");
            return;
         }

         InetSocketAddress inetSocketAddress = (InetSocketAddress)opt.get();
         BotConnection edb2 = new BotConnection(this);
         Connection.connect(inetSocketAddress, EventLoopGroupHolder.remote(CLIENT.options.useNativeTransport()), edb2).syncUninterruptibly();
         synchronized (this) {
            this.connecting = false;
            if (this.quitRequested) {
               edb2.disconnect(Component.translatable("multiplayer.status.quitting"));
               this.setStatus(BotConnectionState.OFFLINE, "отключён");
               return;
            }

            this.connection = edb2;
         }

         edb2.initiateServerboundPlayConnection(inetSocketAddress.getHostName(), inetSocketAddress.getPort(), LoginProtocols.SERVERBOUND, LoginProtocols.CLIENTBOUND, new BotLoginListener(this, edb2), false);
         edb2.send(new ServerboundHelloPacket(this.name, this.uuid));
         this.setStatus(BotConnectionState.LOGIN, "вход");
      } catch (Throwable throwable2) {
         Throwable throwable = throwable2.getCause() != null ? throwable2.getCause() : throwable2;
         this.connectFailed(throwable.getMessage() == null ? throwable.getClass().getSimpleName() : throwable.getMessage());
      }
   }

   private void connectFailed(String string) {
      this.connecting = false;
      this.connection = null;
      this.setStatus(BotConnectionState.FAILED, string);
      CLIENT.execute(() -> {
         this.chat.system("Не удалось подключиться: " + string);
         this.scheduleReconnect();
      });
   }

   public void disconnect() {
      this.userDisconnect = true;
      this.reconnectAt = 0L;
      synchronized (this) {
         this.quitRequested = true;
      }

      BotConnection edb2 = this.connection;
      if (edb2 != null) {
         edb2.disconnect(Component.translatable("multiplayer.status.quitting"));
      } else {
         if (this.status == BotConnectionState.CONNECTING || this.status == BotConnectionState.LOGIN || this.status == BotConnectionState.QUEUED) {
            this.setStatus(BotConnectionState.OFFLINE, "отключён");
         }
      }
   }

   ServerData serverInfo() {
      ServerData serverInfo2 = new ServerData(this.name, this.address, net.minecraft.client.multiplayer.ServerData.Type.OTHER);
      serverInfo2.setResourcePackStatus(ServerPackStatus.ENABLED);
      return serverInfo2;
   }

   ClientInformation syncedOptions() {
      int i = 0;

      for (PlayerModelPart playerModelPart : PlayerModelPart.values()) {
         i |= playerModelPart.getMask();
      }

      String text = CLIENT.options == null ? "en_us" : CLIENT.options.languageCode;
      return new ClientInformation(text, BotManager.get().getViewDistance(), ChatVisiblity.FULL, true, i, HumanoidArm.RIGHT, false, true, ParticleStatus.ALL);
   }

   void onLoginSuccess(GameProfile gameProfile) {
      this.freshLogin = true;
      this.setStatus(BotConnectionState.JOINING, "загрузка мира");
   }

   void onPlayHandler(BotPacketListener arg) {
      this.handler = arg;
   }

   void onJoinWorld(ClientLevel arg, LocalPlayer arg2) {
      this.cameraRenderer.reset();
      this.loadStage = 0;
      this.loadTicks = 0;
      this.deadTicks = 0;
      this.bossBars.clear();
      this.radar.reset();
      boolean flag = this.freshLogin;
      if (flag) {
         this.freshLogin = false;
         this.captcha.arm();
      } else {
         this.captcha.reset();
      }

      this.setStatus(BotConnectionState.ONLINE, "в игре");
      if (!flag) {
         this.loginPromptUntil = this.loginCommand == null ? 0L : System.currentTimeMillis() + 15000L;
      } else {
         this.chat.system("Зашёл на сервер");
         this.notifyHud("вошёл", true);
         if (this.loginCommand != null) {
            this.loginRetryTicks = 30 + this.random.nextInt(40);
         } else if (this.wantAutoEnd || this.wantAutoWarden || this.wantAutoMine || this.wantAncientFarmer) {
            this.automationRestartTicks = 100 + this.random.nextInt(80);
         }
      }
   }

   void onRespawn(ClientLevel arg, LocalPlayer arg2, boolean bl) {
      this.loadStage = 0;
      this.loadTicks = 0;
      this.deadTicks = 0;
      if (bl) {
         this.radar.reset();
         this.captcha.reset();
         this.cameraRenderer.reset();
      }
   }

   void onReconfigure() {
      CLIENT.player = null;
      CLIENT.level = null;
      CLIENT.gameMode = null;
      CLIENT.screen = null;
      ClientContextSwitcher.camera(null);
      CLIENT.hitResult = null;
      CLIENT.crosshairPickEntity = null;
      this.handler = null;
      this.bossBars.clear();
      this.setStatus(BotConnectionState.JOINING, "переконфигурация");
   }

   void onChunksComing() {
      if (this.loadStage == 0) {
         this.loadStage = 1;
      }
   }

   void tickLoading(BotPacketListener arg) {
      LocalPlayer player = CLIENT.player;
      ClientLevel world = CLIENT.level;
      if (player != null && world != null && !arg.hasClientLoaded()) {
         if (this.loadStage == 0 && ++this.loadTicks > 100) {
            this.loadStage = 1;
         }

         if (this.loadStage == 1) {
            BlockPos pos = player.blockPosition();
            boolean flag = world.isOutsideBuildHeight(pos.getY())
               || world.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, false) != null
               || player.isSpectator()
               || !player.isAlive();
            if (flag) {
               this.loadStage = 2;
               arg.markLoaded();
            }
         }
      }
   }

   void onServerMessage(Component arg, boolean bl) {
      this.onServerMessage(arg, bl, false);
   }

   void onLocalMessage(Component arg, boolean bl) {
      if (arg != null) {
         if (bl) {
            this.actionBar = arg;
            this.actionBarTime = System.currentTimeMillis();
         } else {
            this.chat.server(arg, false);
         }
      }
   }

   void onServerMessage(Component arg, boolean bl, boolean bl2) {
      if (arg != null) {
         if (bl) {
            this.actionBar = arg;
            this.actionBarTime = System.currentTimeMillis();
         } else {
            this.chat.server(arg, bl2);
            this.captcha.onHint(arg.getString());
            if (!bl2) {
               if (this.loginPromptUntil != 0L) {
                  if (System.currentTimeMillis() > this.loginPromptUntil) {
                     this.loginPromptUntil = 0L;
                  } else {
                     String text = arg.getString().toLowerCase(Locale.ROOT);
                     if (text.contains("/login")
                        || text.contains("/l ")
                        || text.contains("авторизуй")
                        || text.contains("войдите")) {
                        this.loginPromptUntil = 0L;
                        this.loginRetryTicks = 20 + this.random.nextInt(30);
                     }
                  }
               }

               if (this.autoEnd.isEnabled()) {
                  try {
                     this.autoEnd.onChatMessage(arg.getString());
                  } catch (Throwable throwable3) {
                  }
               }

               if (this.autoMine.isEnabled()) {
                  try {
                     this.autoMine.onChat(arg);
                  } catch (Throwable throwable2) {
                  }
               }

               if (this.ancientFarmer.isEnabled()) {
                  try {
                     this.ancientFarmer.onChat(arg);
                  } catch (Throwable throwable) {
                  }
               }
            }
         }
      }
   }

   void onTitle(Component arg, boolean bl) {
      if (arg == null) {
         this.title = null;
         this.subtitle = null;
      } else {
         if (bl) {
            this.subtitle = arg;
         } else {
            this.title = arg;
         }

         this.titleTime = System.currentTimeMillis();
      }
   }

   void onTotemPop() {
      this.chat.system("Сработал тотем");
      this.notifyHud("тотем", false);
   }

   void onDeath(Component arg) {
      this.chat.system("Смерть: " + (arg == null ? "" : arg.getString()));
      this.notifyHud("умер", false);
   }

   void onScreenOpened(Component arg) {
      this.screenTitle = arg == null ? null : arg.getString();
   }

   void onChunkLoaded(LevelChunk arg) {
      this.radar.onChunk(arg);
   }

   void onMapUpdated(MapId arg) {
      this.radar.onMap(arg);
      this.captcha.onMap();
   }

   void onCaptcha() {
      this.chat.system("Капча на входе: картинка и поле для кода - в окне бота");
      this.notifyHud("капча - нужен код", false);
   }

   void onCaptchaGone() {
      this.chat.system("Картинка капчи пропала");
   }

   void onCaptchaSolved(String string) {
      this.chat.system("Капча прочитана сетью: " + string);
      this.notifyHud("капча: " + string, true);
      this.sendChat(string);
   }

   void onCaptchaUnsolved(String string) {
      this.chat.system("Капча не прочиталась (" + string + ") - введи код в окне бота");
   }

   void onPacketReceived() {
      this.lastPacketTime = System.currentTimeMillis();
   }

   void beforePacket(Packet<?> arg) {
      if (!(arg instanceof BundlePacket bundlePacket)) {
         if (this.autoWarden.isEnabled()) {
            try {
               this.autoWarden.onPacket(arg);
            } catch (Throwable throwable3) {
            }
         }

         if (this.ancientFarmer.isEnabled()) {
            try {
               this.ancientFarmer.onPacket(arg);
            } catch (Throwable throwable2) {
            }
         }

         if (this.autoMine.isEnabled()) {
            try {
               this.autoMine.onPacket(arg);
            } catch (Throwable throwable) {
            }
         }
      } else {
         for (Packet packet : (Iterable<Packet>)(bundlePacket.subPackets())) {
            this.beforePacket(packet);
         }
      }
   }

   void onPacketError(Packet<?> arg, Throwable throwable) {
      if (this.canReportError()) {
         this.chat.system("Ошибка пакета " + arg.getClass().getSimpleName() + ": " + throwable);
         if (Boolean.getBoolean("jldlc.selftest")) {
            throwable.printStackTrace(System.out);
         }
      }
   }

   void onDisconnected(Component arg) {
      boolean flag = this.status == BotConnectionState.ONLINE;
      if (this.autoEnd.isEnabled()) {
         try {
            this.autoEnd.setBotRunning(false);
         } catch (Throwable throwable4) {
         }
      }

      if (this.autoWarden.isEnabled()) {
         try {
            this.autoWarden.setBotRunning(false);
         } catch (Throwable throwable3) {
         }
      }

      if (this.autoMine.isEnabled()) {
         try {
            this.autoMine.setEnabledSilently(false);
         } catch (Throwable throwable2) {
         }
      }

      if (this.ancientFarmer.isEnabled()) {
         try {
            this.ancientFarmer.setBotRunning(false);
         } catch (Throwable throwable) {
         }
      }

      if (BotSessionState.current() == this) {
         CLIENT.player = null;
         CLIENT.level = null;
         CLIENT.gameMode = null;
         CLIENT.screen = null;
         ClientContextSwitcher.camera(null);
         CLIENT.hitResult = null;
         CLIENT.crosshairPickEntity = null;
      }

      this.player = null;
      this.world = null;
      this.interaction = null;
      this.screen = null;
      this.camera = null;
      this.handler = null;
      this.connection = null;
      this.bossBars.clear();
      this.packs.clear();
      this.postedTasks.clear();
      this.scheduledTasks.clear();
      this.control.release();
      this.radar.reset();
      this.captcha.reset();
      this.cameraRenderer.reset();
      AnarchySlotRegistry.leave(this);
      this.pendingAnCommand = null;
      String text = arg == null ? "" : arg.getString();
      this.setStatus(this.userDisconnect ? BotConnectionState.OFFLINE : BotConnectionState.FAILED, this.userDisconnect ? "отключён" : text);
      this.chat.system("Отключён: " + text);
      if (flag) {
         this.notifyHud("отключён", false);
      }

      this.scheduleReconnect();
   }

   private void scheduleReconnect() {
      if (!this.userDisconnect && this.autoReconnect && BotManager.get().getBots().indexOf(this) >= 0) {
         long l = 9000L + this.random.nextInt(9000);
         this.reconnectAt = System.currentTimeMillis() + l;
         this.chat.system("Переподключение через " + l / 1000L + " с");
      }
   }

   void frame(long l) {
      this.runScheduled();
      if (this.connection == null) {
         if (this.reconnectAt != 0L && System.currentTimeMillis() >= this.reconnectAt) {
            this.reconnectAt = 0L;
            this.connect();
         }

         this.nextTickNanos = l;
      } else {
         if (this.nextTickNanos == 0L || l - this.nextTickNanos > 400000000L) {
            this.nextTickNanos = l;
         }

         for (int i = 0; l - this.nextTickNanos >= 0L && i < 3 && this.connection != null; i++) {
            this.drainAndTick();
            this.nextTickNanos += 50000000L;
         }

         if (this.player != null) {
            AnarchySlotRegistry.keep(this);
            this.retryAnCommand();
         }

         this.wardenFrame();
      }
   }

   private void wardenFrame() {
      if (this.connection != null && this.autoWarden.wantsBotFrame() && ClientContextSwitcher.enter(this)) {
         try {
            if (CLIENT.player != null && CLIENT.level != null && CLIENT.gameMode != null) {
               this.autoWarden.onBotFrame();
            }
         } catch (Throwable throwable) {
            if (this.canReportError()) {
               this.chat.system("Ошибка кадра AutoWarden: " + throwable);
            }
         } finally {
            ClientContextSwitcher.exit();
         }
      }
   }

   private boolean canReportError() {
      long l = System.currentTimeMillis();
      if (l - this.errorWindowStart > 60000L) {
         this.errorWindowStart = l;
         this.errorCount = 0;
      }

      return ++this.errorCount <= 5;
   }

   void stagger(long l, int i, int j) {
      this.nextTickNanos = l + 50000000L * i / Math.max(1, j);
   }

   private void drainAndTick() {
      BotConnection edb2 = this.connection;
      if (edb2 != null && ClientContextSwitcher.enter(this)) {
         long l = System.nanoTime();

         try {
            edb2.drain(6000000L);
            if (this.connection != null) {
               if (CLIENT.player != null && CLIENT.level != null && CLIENT.gameMode != null && this.handler != null) {
                  this.tickWorld();
                  return;
               }

               edb2.tick();
               return;
            }
         } catch (Throwable throwable) {
            if (this.canReportError()) {
               this.chat.system("Ошибка тика: " + throwable);
               if (Boolean.getBoolean("jldlc.selftest")) {
                  throwable.printStackTrace(System.out);
                  return;
               }
            }

            return;
         } finally {
            ClientContextSwitcher.exit();
            long l2 = System.nanoTime();
            this.tickMillis = this.tickMillis * 0.9F + (float)(l2 - l) / 1000000.0F * 0.1F;
            this.lastTickNanos = l2;
            this.peakTickMillis = Math.max(this.peakTickMillis, (float)(l2 - l) / 1000000.0F);
         }
      }
   }

   private void tickWorld() {
      Runnable task;
      while ((task = this.postedTasks.poll()) != null) {
         task.run();
         if (CLIENT.player == null || CLIENT.level == null) {
            return;
         }
      }

      if (this.autoEnd.isEnabled()) {
         this.autoEnd.onStartTick(CLIENT);
      }

      if (this.autoWarden.isEnabled()) {
         this.autoWarden.onStartTick(CLIENT);
      }

      if (this.autoMine.isEnabled()) {
         this.autoMine.onStartTick(CLIENT);
      }

      if (this.ancientFarmer.isEnabled()) {
         this.ancientFarmer.onStartTick(CLIENT);
      }

      if (CLIENT.player != null && CLIENT.level != null) {
         ClientLevel world = CLIENT.level;
         world.tickRateManager().tick();
         int i = this.useCooldown();
         if (i > 0) {
            this.setUseCooldown(i - 1);
         }

         this.control.apply(this);
         CLIENT.gameRenderer.pick(1.0F);
         CLIENT.gameMode.tick();
         if (this.connection != null && CLIENT.player != null && CLIENT.level != null) {
            world = CLIENT.level;
            LocalPlayer player = CLIENT.player;
            this.handleRespawn(player, this.autoWarden.isEnabled());
            if (CLIENT.screen != null) {
               this.attackPauseTicks = 10000;

               try {
                  CLIENT.screen.tick();
               } catch (Throwable throwable) {
               }
            }

            if (CLIENT.screen == null) {
               this.handleKeybinds(player);
               if (this.attackPauseTicks > 0) {
                  this.attackPauseTicks--;
               }
            }

            this.tickEntities(world, player);
            world.tick(() -> true);
            world.pollLightUpdates();
            world.getChunkSource().getLightEngine().runLightUpdates();
            if (this.handler != null) {
               this.handler.send(ServerboundClientTickEndPacket.INSTANCE);
            }

            if (this.autoEnd.isEnabled() && CLIENT.player != null) {
               this.autoEnd.onEndTick(CLIENT);
            }

            if (this.autoWarden.isEnabled() && CLIENT.player != null) {
               this.autoWarden.onEndTick(CLIENT);
            }

            if (this.autoMine.isEnabled() && CLIENT.player != null) {
               this.autoMine.onEndTick(CLIENT);
            }

            if (this.ancientFarmer.isEnabled() && CLIENT.player != null) {
               this.ancientFarmer.onEndTick(CLIENT);
            }

            this.handleRetries();
            this.radar.tick();
            this.captcha.tick();
         }
      }
   }

   private void tickEntities(ClientLevel arg, LocalPlayer arg2) {
      Entity entity = arg2.getRootVehicle();
      if (!entity.isRemoved()) {
         arg.tickNonPassenger(entity);
      }

      for (Entity entity2 : arg.entitiesForRendering()) {
         if (entity2 != entity && entity2 != arg2 && !entity2.isRemoved() && !entity.hasIndirectPassenger(entity2)) {
            if ((entity2 instanceof LivingEntity && !(entity2 instanceof Player) || entity2 instanceof ItemEntity)
               && !entity2.isPassenger()
               && entity2.distanceToSqr(arg2) < 2304.0) {
               try {
                  arg.tickNonPassenger(entity2);
               } catch (Throwable throwable) {
               }
            } else {
               entity2.setOldPosAndRot();
               InterpolationHandler positionInterpolator = entity2.getInterpolation();
               if (positionInterpolator != null && positionInterpolator.hasActiveInterpolation()) {
                  Vec3 vec = positionInterpolator.position();
                  float f = positionInterpolator.yRot();
                  float f2 = positionInterpolator.xRot();
                  positionInterpolator.cancel();
                  entity2.setPos(vec);
                  entity2.setYRot(f);
                  entity2.setXRot(f2);
               }
            }
         }
      }
   }

   private void handleRespawn(LocalPlayer arg, boolean bl) {
      if (!arg.isDeadOrDying()) {
         this.deadTicks = 0;
      } else {
         if (++this.deadTicks == 1) {
            this.respawnDelay = 30 + this.random.nextInt(10);
         }

         if (!bl && this.deadTicks == this.respawnDelay || this.deadTicks % 200 == 0) {
            arg.respawn();
         }
      }
   }

   private void handleRetries() {
      if (this.loginRetryTicks > 0 && --this.loginRetryTicks == 0) {
         this.loginRetryTicks = -1;
         if (this.loginCommand != null && this.handler != null) {
            this.handler.sendCommand(this.loginCommand.substring(1));
            this.chat.system("Повторный вход отправлен");
         }

         if (this.wantAutoEnd || this.wantAutoWarden || this.wantAutoMine || this.wantAncientFarmer) {
            this.automationRestartTicks = 100 + this.random.nextInt(80);
         }
      }

      if (this.automationRestartTicks > 0 && --this.automationRestartTicks == 0) {
         this.automationRestartTicks = -1;
         if (this.wantAutoEnd && !this.autoEnd.isEnabled() && CLIENT.player != null) {
            this.autoEnd.setBotRunning(true);
            this.chat.system("AutoEnd снова запущен");
         } else if (this.wantAutoWarden && !this.autoWarden.isEnabled() && CLIENT.player != null) {
            this.autoWarden.setBotRunning(true);
            this.chat.system("AutoWarden снова запущен");
         } else if (this.wantAutoMine && !this.autoMine.isEnabled() && CLIENT.player != null) {
            this.autoMine.setEnabledSilently(true);
            this.chat.system("AutoMine снова запущен");
         } else if (this.wantAncientFarmer && !this.ancientFarmer.isEnabled() && CLIENT.player != null) {
            this.ancientFarmer.setBotRunning(true);
            this.chat.system("AncientFarmer снова запущен");
         }
      }
   }

   private void handleKeybinds(LocalPlayer arg) {
      Options options = CLIENT.options;

      for (int i = 0; i < 9; i++) {
         if (options.keyHotbarSlots[i].consumeClick() && !arg.isSpectator()) {
            arg.getInventory().setSelectedSlot(i);
         }
      }

      while (options.keySwapOffhand.consumeClick()) {
         if (!arg.isSpectator() && this.handler != null) {
            this.handler.send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
         }
      }

      while (options.keyDrop.consumeClick()) {
         if (!arg.isSpectator() && arg.drop(false)) {
            arg.swing(InteractionHand.MAIN_HAND);
         }
      }

      boolean flag = false;
      if (arg.isUsingItem()) {
         if (!options.keyUse.isDown()) {
            CLIENT.gameMode.releaseUsingItem(arg);
         }

         while (options.keyAttack.consumeClick()) {
         }

         while (options.keyUse.consumeClick()) {
         }

         while (options.keyPickItem.consumeClick()) {
         }
      } else {
         while (options.keyAttack.consumeClick()) {
            flag |= this.doAttack(arg);
         }

         while (options.keyUse.consumeClick()) {
            this.doUseItem(arg);
         }

         while (options.keyPickItem.consumeClick()) {
         }
      }

      if (options.keyUse.isDown() && this.useCooldown() == 0 && !arg.isUsingItem()) {
         this.doUseItem(arg);
      }

      this.handleMining(arg, CLIENT.screen == null && !flag && options.keyAttack.isDown());
   }

   private void handleMining(LocalPlayer arg, boolean bl) {
      if (!bl) {
         this.attackPauseTicks = 0;
      }

      if (this.attackPauseTicks <= 0 && !arg.isUsingItem()) {
         if (!arg.getItemInHand(InteractionHand.MAIN_HAND).has(DataComponents.PIERCING_WEAPON)) {
            if (bl && CLIENT.hitResult != null && CLIENT.hitResult.getType() == Type.BLOCK) {
               BlockHitResult hit = (BlockHitResult)CLIENT.hitResult;
               BlockPos pos = hit.getBlockPos();
               if (!CLIENT.level.getBlockState(pos).isAir() && CLIENT.gameMode.continueDestroyBlock(pos, hit.getDirection())) {
                  arg.swing(InteractionHand.MAIN_HAND);
               }
            } else {
               CLIENT.gameMode.stopDestroyBlock();
            }
         }
      }
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private boolean doAttack(LocalPlayer arg) {
      if (this.attackPauseTicks > 0) {
         return false;
      } else if (CLIENT.hitResult == null) {
         if (CLIENT.gameMode.hasMissTime()) {
            this.attackPauseTicks = 10;
         }

         return false;
      } else if (arg.isHandsBusy()) {
         return false;
      } else {
         ItemStack stack = arg.getItemInHand(InteractionHand.MAIN_HAND);
         if (!stack.isItemEnabled(CLIENT.level.enabledFeatures())) {
            return false;
         } else if (arg.cannotAttackWithItem(stack, 0)) {
            return false;
         } else {
            PiercingWeapon piercingWeaponComponent = (PiercingWeapon)stack.get(DataComponents.PIERCING_WEAPON);
            if (piercingWeaponComponent != null && !CLIENT.gameMode.isSpectator()) {
               CLIENT.gameMode.piercingAttack(piercingWeaponComponent);
               arg.swing(InteractionHand.MAIN_HAND);
               return true;
            } else {
               boolean flag = false;
               switch (CLIENT.hitResult.getType()) {
                  case ENTITY:
                     AttackRange attackRangeComponent = (AttackRange)stack.get(DataComponents.ATTACK_RANGE);
                     if (attackRangeComponent == null || attackRangeComponent.isInRange(arg, CLIENT.hitResult.getLocation())) {
                        CLIENT.gameMode.attack(arg, ((EntityHitResult)CLIENT.hitResult).getEntity());
                     }
                     break;
                  case BLOCK:
                     BlockHitResult hit = (BlockHitResult)CLIENT.hitResult;
                     BlockPos pos = hit.getBlockPos();
                     if (!CLIENT.level.getBlockState(pos).isAir()) {
                        CLIENT.gameMode.startDestroyBlock(pos, hit.getDirection());
                        if (CLIENT.level.getBlockState(pos).isAir()) {
                           flag = true;
                        }
                        break;
                     }
                  case MISS:
                     if (CLIENT.gameMode.hasMissTime()) {
                        this.attackPauseTicks = 10;
                     }

                     arg.resetAttackStrengthTicker();
               }

               if (!arg.isSpectator()) {
                  arg.swing(InteractionHand.MAIN_HAND);
               }

               return flag;
            }
         }
      }
   }

   private void doUseItem(LocalPlayer arg) {
      if (!CLIENT.gameMode.isDestroying()) {
         this.setUseCooldown(4);
         if (!arg.isHandsBusy()) {
            for (InteractionHand hand : InteractionHand.values()) {
               ItemStack stack = arg.getItemInHand(hand);
               if (!stack.isItemEnabled(CLIENT.level.enabledFeatures())) {
                  return;
               }

               HitResult hit = CLIENT.hitResult;
               if (hit != null) {
                  if (hit.getType() == Type.ENTITY) {
                     EntityHitResult entityHitResult = (EntityHitResult)hit;
                     Entity entity = entityHitResult.getEntity();
                     if (!CLIENT.level.getWorldBorder().isWithinBounds(entity.blockPosition())) {
                        return;
                     }

                     if (arg.isWithinEntityInteractionRange(entity, 0.0)) {
                        InteractionResult actionResult = CLIENT.gameMode.interactAt(arg, entity, entityHitResult, hand);
                        if (!actionResult.consumesAction()) {
                           actionResult = CLIENT.gameMode.interact(arg, entity, hand);
                        }

                        if (actionResult instanceof Success obj) {
                           if (obj.swingSource() == SwingSource.CLIENT) {
                              arg.swing(hand);
                           }

                           return;
                        }
                     }
                  } else if (hit.getType() == Type.BLOCK) {
                     InteractionResult actionResult2 = CLIENT.gameMode.useItemOn(arg, hand, (BlockHitResult)hit);
                     if (actionResult2 instanceof Success obj3) {
                        if (obj3.swingSource() == SwingSource.CLIENT) {
                           arg.swing(hand);
                        }

                        return;
                     }

                     if (actionResult2 instanceof Fail) {
                        return;
                     }
                  }
               }

               if (!stack.isEmpty() && CLIENT.gameMode.useItem(arg, hand) instanceof Success obj2) {
                  if (obj2.swingSource() == SwingSource.CLIENT) {
                     arg.swing(hand);
                  }

                  return;
               }
            }
         }
      }
   }

   int loadDistance() {
      BotPacketListener ehy2 = this.handler;
      return ehy2 == null ? BotManager.get().getViewDistance() : ehy2.loadDistance();
   }

   float partialTick() {
      return Mth.clamp((float)(System.nanoTime() - this.lastTickNanos) / 5.0E7F, 0.0F, 1.0F);
   }

   double mouseMultiplier() {
      double d = this.sensitivity * 0.6F + 0.2F;
      return d * d * d * 8.0;
   }

   @Override
   public double mouseStep() {
      return MouseSensitivityGrid.step(this.mouseMultiplier());
   }

   @Override
   public void look(float f, float g) {
      LocalPlayer player = CLIENT.player;
      if (player != null && BotSessionState.current() == this && Float.isFinite(f) && Float.isFinite(g)) {
         double d = this.mouseMultiplier();
         float f2 = player.getYRot();
         float f3 = player.getXRot();
         double d2 = (double)f - f2;
         double d3 = Math.floor((d2 + 180.0) / 360.0) * 360.0;
         float f4 = (float)(f2 + d3) + MouseSensitivityGrid.quantize(d2 - d3, d);
         float f5 = Mth.clamp(f3 + MouseSensitivityGrid.quantize((double)g - f3, d), -90.0F, 90.0F);
         player.setYRot(f4);
         player.setXRot(f5);
      }
   }

   @Override
   public boolean heldByHuman(KeyMapping arg) {
      return this.control.isHeld(arg);
   }

   @Override
   public String getName() {
      return this.name;
   }

   @Override
   public void report(String string, boolean bl) {
      if (string != null && !string.isEmpty()) {
         this.chat.system(string);
      }
   }

   public void post(Runnable runnable) {
      if (this.connection != null) {
         this.postedTasks.add(runnable);
      }
   }

   public void schedule(long l, Runnable runnable) {
      this.scheduledTasks.add(new ScheduledTask(System.currentTimeMillis() + Math.max(0L, l), runnable));
   }

   public boolean hasScheduled() {
      return !this.scheduledTasks.isEmpty();
   }

   private void runScheduled() {
      if (!this.scheduledTasks.isEmpty()) {
         long l = System.currentTimeMillis();
         ArrayList list = null;
         Iterator iter = this.scheduledTasks.iterator();

         while (iter.hasNext()) {
            ScheduledTask dtn2 = (ScheduledTask)iter.next();
            if (l >= dtn2.at()) {
               iter.remove();
               if (list == null) {
                  list = new ArrayList();
               }

               list.add(dtn2.action());
            }
         }

         if (list != null) {
            for (Runnable task : (Iterable<Runnable>)(list)) {
               try {
                  task.run();
               } catch (Throwable throwable) {
               }
            }
         }
      }
   }

   public void sendChat(String string) {
      String text = string == null ? "" : string.trim();
      if (!text.isEmpty()) {
         if (text.length() > 256) {
            text = text.substring(0, 256);
         }

         this.rememberLogin(text);
         this.chat.own(text);
         Matcher matcher2 = AN_COMMAND_PATTERN.matcher(text);
         if (matcher2.matches() && !AnarchySlotRegistry.enter(this, matcher2.group(1))) {
            if (text.equalsIgnoreCase(this.pendingAnCommand)) {
               AnarchySlotRegistry.cancel(this);
               this.pendingAnCommand = null;
               this.chat.system("Очередь на an" + matcher2.group(1) + " отменена");
            } else {
               this.pendingAnCommand = text;
               this.anCommandTime = System.currentTimeMillis();
               this.chat
                  .system(
                     "На an"
                        + matcher2.group(1)
                        + " уже "
                        + 3
                        + " наших — жду места ("
                        + AnarchySlotRegistry.position(this)
                        + "-й). Повтори команду, чтобы отменить"
                  );
            }
         } else {
            if (matcher2.matches()) {
               this.pendingAnCommand = null;
            }

            String text2 = text;
            this.post(() -> {
               if (this.handler != null) {
                  this.lastSentTime = System.currentTimeMillis();
                  if (text2.startsWith("/")) {
                     this.handler.sendCommand(text2.substring(1));
                  } else {
                     this.handler.sendChat(text2);
                  }
               }
            });
         }
      }
   }

   private void retryAnCommand() {
      String text = this.pendingAnCommand;
      long l = System.currentTimeMillis();
      if (text != null && l - this.anCommandTime >= 1000L) {
         this.anCommandTime = l;
         if (this.isActive()) {
            this.pendingAnCommand = null;
         } else {
            Matcher matcher2 = AN_COMMAND_PATTERN.matcher(text);
            if (matcher2.matches() && AnarchySlotRegistry.enter(this, matcher2.group(1))) {
               this.pendingAnCommand = null;
               this.chat.system("Место на an" + matcher2.group(1) + " освободилось — перехожу");
               this.sendChat(text);
            }
         }
      }
   }

   private void rememberLogin(String string) {
      String text = string.toLowerCase(Locale.ROOT);
      String[] texts = string.split("\\s+");
      String text2 = null;
      if ((text.startsWith("/login ") || text.startsWith("/l ") || text.startsWith("/log "))
         && texts.length >= 2) {
         text2 = "/login " + texts[1];
      } else if ((text.startsWith("/reg ") || text.startsWith("/register ")) && texts.length >= 2) {
         text2 = "/login " + texts[1];
      }

      if (text2 != null && !text2.equals(this.loginCommand)) {
         this.loginCommand = text2;
         BotManager.get().persist();
      }
   }

   String loginPassword() {
      return this.loginCommand == null ? null : this.loginCommand.substring("/login ".length());
   }

   void restore(String string, boolean bl) {
      this.loginCommand = string != null && !string.isBlank() ? "/login " + string : null;
      this.autoReconnect = bl;
   }

   private void stopFarmer() {
      if (this.ancientFarmer.isEnabled()) {
         this.ancientFarmer.setBotRunning(false);
         this.chat.system("AncientFarmer остановлен");
      }
   }

   public void setF0(boolean bl) {
      this.wantAutoEnd = bl;
      if (bl) {
         this.wantAutoWarden = false;
         this.wantAutoMine = false;
         this.wantAncientFarmer = false;
      }

      this.post(() -> {
         if (CLIENT.player != null) {
            if (bl) {
               this.stopFarmer();
            }

            if (bl && this.autoWarden.isEnabled()) {
               this.autoWarden.setBotRunning(false);
               this.chat.system("AutoWarden остановлен");
            }

            if (bl && this.autoMine.isEnabled()) {
               this.autoMine.setEnabledSilently(false);
               this.chat.system("AutoMine остановлен");
            }

            if (bl && !this.autoEnd.isEnabled()) {
               this.autoEnd.setBotRunning(true);
               this.chat.system("AutoEnd запущен");
            } else if (!bl && this.autoEnd.isEnabled()) {
               this.autoEnd.setBotRunning(false);
               this.chat.system("AutoEnd остановлен");
            }
         }
      });
   }

   public void setF1(boolean bl) {
      this.wantAutoWarden = bl;
      if (bl) {
         this.wantAutoEnd = false;
         this.wantAutoMine = false;
         this.wantAncientFarmer = false;
      }

      this.post(() -> {
         if (CLIENT.player != null) {
            if (bl) {
               this.stopFarmer();
               if (this.autoEnd.isEnabled()) {
                  this.autoEnd.setBotRunning(false);
                  this.chat.system("AutoEnd остановлен");
               }

               if (this.autoMine.isEnabled()) {
                  this.autoMine.setEnabledSilently(false);
                  this.chat.system("AutoMine остановлен");
               }

               if (!this.autoWarden.isEnabled()) {
                  this.autoWarden.setBotRunning(true);
                  this.chat.system("AutoWarden запущен, лут: " + this.autoWarden.getCurrentLootAnarchy());
               }
            } else if (this.autoWarden.isEnabled()) {
               this.autoWarden.setBotRunning(false);
               this.chat.system("AutoWarden остановлен");
            }
         }
      });
   }

   public void setF2(boolean bl) {
      this.wantAutoMine = bl;
      if (bl) {
         this.wantAutoEnd = false;
         this.wantAutoWarden = false;
         this.wantAncientFarmer = false;
      }

      this.post(() -> {
         if (CLIENT.player != null) {
            if (bl) {
               this.stopFarmer();
               if (this.autoEnd.isEnabled()) {
                  this.autoEnd.setBotRunning(false);
                  this.chat.system("AutoEnd остановлен");
               }

               if (this.autoWarden.isEnabled()) {
                  this.autoWarden.setBotRunning(false);
                  this.chat.system("AutoWarden остановлен");
               }

               if (!this.autoMine.isEnabled()) {
                  this.autoMine.setEnabledSilently(true);
                  this.chat.system("AutoMine запущен");
               }
            } else if (this.autoMine.isEnabled()) {
               this.autoMine.setEnabledSilently(false);
               this.chat.system("AutoMine остановлен");
            }
         }
      });
   }

   public void setF3(boolean bl) {
      if (!bl || !this.ancientFarmer.isLocked()) {
         this.wantAncientFarmer = bl;
         if (bl) {
            this.wantAutoEnd = false;
            this.wantAutoWarden = false;
            this.wantAutoMine = false;
         }

         this.post(() -> {
            if (CLIENT.player != null) {
               if (bl) {
                  if (this.autoEnd.isEnabled()) {
                     this.autoEnd.setBotRunning(false);
                     this.chat.system("AutoEnd остановлен");
                  }

                  if (this.autoWarden.isEnabled()) {
                     this.autoWarden.setBotRunning(false);
                     this.chat.system("AutoWarden остановлен");
                  }

                  if (this.autoMine.isEnabled()) {
                     this.autoMine.setEnabledSilently(false);
                     this.chat.system("AutoMine остановлен");
                  }

                  if (!this.ancientFarmer.isEnabled()) {
                     this.ancientFarmer.setBotRunning(true);
                     this.chat.system("AncientFarmer запущен");
                  }
               } else {
                  this.stopFarmer();
               }
            }
         });
      }
   }

   public void stopAutomation() {
      this.wantAutoEnd = false;
      this.wantAutoWarden = false;
      this.wantAutoMine = false;
      this.wantAncientFarmer = false;
      this.post(() -> {
         this.stopFarmer();
         if (this.autoMine.isEnabled()) {
            this.autoMine.setEnabledSilently(false);
            this.chat.system("AutoMine остановлен");
         }

         if (this.autoEnd.isEnabled()) {
            this.autoEnd.setBotRunning(false);
            this.chat.system("AutoEnd остановлен");
         }

         if (this.autoWarden.isEnabled()) {
            this.autoWarden.setBotRunning(false);
            this.chat.system("AutoWarden остановлен");
         }
      });
   }

   public void boostItemUse(int i) {
      if (this.useCooldown() > i) {
         this.setUseCooldown(Math.max(0, i));
      }
   }

   private int useCooldown() {
      return ClientContextSwitcher.holdsUseCooldown(this) ? ClientContextSwitcher.useCooldown() : this.itemUseCooldown;
   }

   private void setUseCooldown(int i) {
      if (ClientContextSwitcher.holdsUseCooldown(this)) {
         ClientContextSwitcher.useCooldown(i);
      } else {
         this.itemUseCooldown = i;
      }
   }

   public void selectSlot(int i) {
      this.post(() -> {
         if (CLIENT.player != null && i >= 0 && i < 9) {
            CLIENT.player.getInventory().setSelectedSlot(i);
         }
      });
   }

   public void clickSlot(int i, int j, int k, ClickType arg) {
      this.post(() -> {
         if (CLIENT.player != null && CLIENT.gameMode != null && CLIENT.player.containerMenu.containerId == i) {
            CLIENT.gameMode.handleInventoryMouseClick(i, j, k, arg, CLIENT.player);
         }
      });
   }

   public void closeScreen() {
      this.post(() -> {
         if (CLIENT.player != null) {
            if (CLIENT.player.containerMenu != CLIENT.player.inventoryMenu) {
               CLIENT.player.closeContainer();
            } else if (CLIENT.screen != null) {
               CLIENT.setScreen(null);
            }

            this.screenTitle = null;
         }
      });
   }

   public void dropSelected(boolean bl) {
      this.post(() -> {
         if (CLIENT.player != null && !CLIENT.player.isSpectator() && CLIENT.player.drop(bl)) {
            CLIENT.player.swing(InteractionHand.MAIN_HAND);
         }
      });
   }

   public void swapHands() {
      this.post(() -> {
         if (this.handler != null && CLIENT.player != null && !CLIENT.player.isSpectator()) {
            this.handler.send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
         }
      });
   }

   public void syncOptionsLive() {
      this.post(() -> {
         if (this.handler != null) {
            this.handler.broadcastClientInformation(this.syncedOptions());
         }
      });
   }

   public void respawn() {
      this.post(() -> {
         if (CLIENT.player != null && CLIENT.player.isDeadOrDying()) {
            CLIENT.player.respawn();
         }
      });
   }

   void ensureKeys(int i) {
      if (this.keyPressed.length != i) {
         boolean[] flags = new boolean[i];
         int[] is = new int[i];
         System.arraycopy(this.keyPressed, 0, flags, 0, Math.min(i, this.keyPressed.length));
         System.arraycopy(this.keyTimes, 0, is, 0, Math.min(i, this.keyTimes.length));
         this.keyPressed = flags;
         this.keyTimes = is;
      }
   }

   void release() {
      this.autoReconnect = false;
      this.disconnect();
      if ((this.autoEnd.isEnabled() || this.autoWarden.isEnabled() || this.autoMine.isEnabled() || this.ancientFarmer.isEnabled()) && this.player != null && ClientContextSwitcher.enter(this)) {
         try {
            if (this.ancientFarmer.isEnabled()) {
               this.ancientFarmer.setBotRunning(false);
            }

            if (this.autoEnd.isEnabled()) {
               this.autoEnd.setBotRunning(false);
            }

            if (this.autoWarden.isEnabled()) {
               this.autoWarden.setBotRunning(false);
            }

            if (this.autoMine.isEnabled()) {
               this.autoMine.setEnabledSilently(false);
            }
         } catch (Throwable throwable) {
         } finally {
            ClientContextSwitcher.exit();
         }
      }

      AnarchySlotRegistry.leave(this);
      this.radar.close();
      this.captcha.close();
      this.cameraRenderer.close();
      this.scheduledTasks.clear();
      this.connection = null;
      this.handler = null;
      this.player = null;
      this.world = null;
      this.interaction = null;
      this.screen = null;
      this.camera = null;
      this.bossBars.clear();
      this.postedTasks.clear();
   }

   void notifyHud(String string, boolean bl) {
      try {
         CLIENT.schedule(() -> {
            try {
               HudManager.alert(this.name, string, Icons.INFO, bl);
            } catch (Throwable var4x) {
            }
         });
      } catch (Throwable throwable) {
      }
   }

   private void setStatus(BotConnectionState arg, String string) {
      this.status = arg;
      this.statusText = string == null ? "" : string;
      this.statusTime = System.currentTimeMillis();
   }

   public String getAddress() {
      return this.address;
   }

   public void setAddress(String string) {
      if (string != null && !string.equals(this.address)) {
         this.address = string;
         BotManager.get().persist();
      }
   }

   public BotConnectionState getStatus() {
      return this.status;
   }

   public String getStatusText() {
      return this.statusText;
   }

   public long getStatusTime() {
      return this.statusTime;
   }

   public LocalPlayer getPlayer() {
      return this.player;
   }

   public ClientLevel getWorld() {
      return this.world;
   }

   public Screen getScreen() {
      return this.screen;
   }

   public String getOpenedScreenTitle() {
      return this.screenTitle;
   }

   public BotChatLog getChat() {
      return this.chat;
   }

   public BotInputState getControl() {
      return this.control;
   }

   public BotRadarTexture getRadar() {
      return this.radar;
   }

   public CaptchaTracker getCaptcha() {
      return this.captcha;
   }

   public long getLastSent() {
      return this.lastSentTime;
   }

   public Component replyToLastSent() {
      ChatLogEntry ech2 = this.lastSentTime == 0L ? null : this.chat.firstServerAfter(this.lastSentTime, 5000L);
      return ech2 == null ? null : ech2.text;
   }

   public AutoEndModule f0ref() {
      return this.autoEnd;
   }

   public AutoWarden f1ref() {
      return this.autoWarden;
   }

   public boolean f1Run() {
      return this.autoWarden.isEnabled();
   }

   public boolean f1Want() {
      return this.wantAutoWarden;
   }

   public boolean f0Run() {
      return this.autoEnd.isEnabled();
   }

   public boolean f0Want() {
      return this.wantAutoEnd;
   }

   public boolean isActive() {
      return this.autoEnd.isEnabled() || this.autoWarden.isEnabled() || this.autoMine.isEnabled() || this.ancientFarmer.isEnabled();
   }

   public AncientFarmerModule f3ref() {
      return this.ancientFarmer;
   }

   public boolean f3Run() {
      return this.ancientFarmer.isEnabled();
   }

   public boolean f3Want() {
      return this.wantAncientFarmer;
   }

   public AutoMine f2ref() {
      return this.autoMine;
   }

   public boolean f2Run() {
      return this.autoMine.isEnabled();
   }

   public boolean f2Want() {
      return this.wantAutoMine;
   }

   public BotCameraRenderer getCamera() {
      return this.cameraRenderer;
   }

   public boolean isAutoReconnect() {
      return this.autoReconnect;
   }

   public void setAutoReconnect(boolean bl) {
      boolean flag = this.autoReconnect != bl;
      this.autoReconnect = bl;
      if (!bl) {
         this.reconnectAt = 0L;
      }

      if (flag) {
         BotManager.get().persist();
      }
   }

   public boolean hasLoginCommand() {
      return this.loginCommand != null;
   }

   public void forgetLogin() {
      if (this.loginCommand != null) {
         this.loginCommand = null;
         BotManager.get().persist();
      }
   }

   public long getReconnectAt() {
      return this.reconnectAt;
   }

   public Component getActionBar() {
      return System.currentTimeMillis() - this.actionBarTime < 3000L ? this.actionBar : null;
   }

   public Component getTitle() {
      return System.currentTimeMillis() - this.titleTime < 4000L ? this.title : null;
   }

   public Component getSubtitle() {
      return System.currentTimeMillis() - this.titleTime < 4000L ? this.subtitle : null;
   }

   public Map<UUID, LerpingBossEvent> getBossBars() {
      return this.bossBars;
   }

   public float getTickMillis() {
      return this.tickMillis;
   }

   public int getPing() {
      BotPacketListener ehy2 = this.handler;
      if (ehy2 == null) {
         return -1;
      } else {
         PlayerInfo playerListEntry = ehy2.getPlayerInfo(this.uuid);
         return playerListEntry == null ? -1 : playerListEntry.getLatency();
      }
   }

   public float takePeakTickMillis() {
      float f = this.peakTickMillis;
      this.peakTickMillis = 0.0F;
      return f;
   }

   public int getPendingPackets() {
      BotConnection edb2 = this.connection;
      return edb2 == null ? 0 : edb2.pending();
   }

   @Override
   public void halted() {
      this.wantAutoEnd = false;
      this.wantAutoWarden = false;
   }

   @Override
   public int pendingPackets() {
      return this.getPendingPackets();
   }

   public long getLastPacket() {
      return this.lastPacketTime;
   }

   Component getTabHeader() {
      return this.tabHeader;
   }

   Component getTabFooter() {
      return this.tabFooter;
   }

   ClientPacketListener getHandler() {
      return this.handler;
   }
}
