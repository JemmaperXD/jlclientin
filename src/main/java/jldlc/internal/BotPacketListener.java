package jldlc.internal;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.network.protocol.game.ClientboundGameTestHighlightPosPacket;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSelectAdvancementsTabPacket;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.stats.StatsCounter;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundServerDataPacket;
import net.minecraft.network.protocol.game.ClientboundDeleteChatPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.CommonPlayerSpawnInfo;
import net.minecraft.network.protocol.game.ServerboundConfigurationAcknowledgedPacket;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.game.ClientboundDebugSamplePacket;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket.Entry;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket.Handler;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket.Type;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action;
import net.minecraft.client.gui.screens.DeathScreen.TitleConfirmScreen;
import net.minecraft.client.multiplayer.ClientLevel.ClientLevelData;

public final class BotPacketListener extends ClientPacketListener {
   private static final long levelFieldOffset = UnsafeAccess.offset(ClientPacketListener.class, ClientLevel.class);
   private static final long levelDataFieldOffset = UnsafeAccess.offset(ClientPacketListener.class, ClientLevelData.class);
   private static final long searchTreesFieldOffset = UnsafeAccess.offset(ClientPacketListener.class, SessionSearchTrees.class);
   private static final Field playerLoadedField = MappedFieldAccess.find(
      ClientPacketListener.class,
      "net.minecraft.class_634",
      "field_64674",
      "Z"
   );
   private final BotClient bot;
   private ClientLevelData levelData;
   private int chunkRadius = 3;
   private int simulationDistance = 3;

   private BotPacketListener(Minecraft arg, Connection arg2, CommonListenerCookie arg3, BotClient arg4) {
      super(arg, arg2, arg3);
      this.bot = arg4;
      UnsafeAccess.put(this, searchTreesFieldOffset, McDummyInstances.SEARCH);
   }

   static BotPacketListener create(Minecraft arg, Connection arg2, CommonListenerCookie arg3, BotClient arg4) {
      boolean flag = BotSessionState.current() == arg4;
      Object[] objs = NetworkingAddonSwap.saveAddons();

      BotPacketListener ehy3;
      try {
         BotPacketListener ehy2 = new BotPacketListener(arg, arg2, arg3, arg4);
         arg4.fabricAddons = NetworkingAddonSwap.created(objs, arg4.fabricAddons);
         arg4.onPlayHandler(ehy2);
         ehy3 = ehy2;
      } finally {
         if (!flag) {
            NetworkingAddonSwap.restoreAddons(objs);
         }
      }

      return ehy3;
   }

   private void installLevel(ClientLevel arg) {
      UnsafeAccess.put(this, levelFieldOffset, arg);
      UnsafeAccess.put(this, levelDataFieldOffset, this.levelData);
   }

   void setPlayerLoaded(boolean bl) {
      if (playerLoadedField != null) {
         try {
            playerLoadedField.setBoolean(this, bl);
         } catch (IllegalAccessException illegalAccessException) {
         }
      }
   }

   void markLoaded() {
      if (!this.hasClientLoaded()) {
         this.send(new ServerboundPlayerLoadedPacket());
         this.setPlayerLoaded(true);
      }
   }

   public void handleLogin(ClientboundLoginPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      MultiPlayerGameMode interaction = new MultiPlayerGameMode(this.minecraft, this);
      this.minecraft.gameMode = interaction;
      CommonPlayerSpawnInfo commonPlayerSpawnInfo = arg.commonPlayerSpawnInfo();
      this.chunkRadius = arg.chunkRadius();
      this.simulationDistance = arg.simulationDistance();
      this.levelData = new ClientLevelData(Difficulty.NORMAL, arg.hardcore(), commonPlayerSpawnInfo.isFlat());
      BotClientLevel elh2 = new BotClientLevel(
         this,
         this.levelData,
         commonPlayerSpawnInfo.dimension(),
         commonPlayerSpawnInfo.dimensionType(),
         this.chunkRadius,
         this.simulationDistance,
         McDummyInstances.WORLD_RENDERER,
         commonPlayerSpawnInfo.isDebug(),
         commonPlayerSpawnInfo.seed(),
         commonPlayerSpawnInfo.seaLevel(),
         this.bot
      );
      this.installLevel(elh2);
      this.minecraft.level = elh2;
      this.setPlayerLoaded(false);
      BotLocalPlayer eik2 = new BotLocalPlayer(this.minecraft, elh2, this, new StatsCounter(), new ClientRecipeBook(), Input.EMPTY, false, this.bot);
      eik2.setYRot(-180.0F);
      eik2.resetPos();
      eik2.setId(arg.playerId());
      elh2.addEntity(eik2);
      eik2.input = new KeyboardInput(this.minecraft.options);
      this.minecraft.player = eik2;
      ClientContextSwitcher.camera(eik2);
      interaction.adjustPlayer(eik2);
      eik2.setReducedDebugInfo(arg.reducedDebugInfo());
      eik2.setShowDeathScreen(arg.showDeathScreen());
      eik2.setDoLimitedCrafting(arg.doLimitedCrafting());
      eik2.setLastDeathLocation(commonPlayerSpawnInfo.lastDeathLocation());
      eik2.setPortalCooldown(commonPlayerSpawnInfo.portalCooldown());
      interaction.setLocalMode(commonPlayerSpawnInfo.gameType(), commonPlayerSpawnInfo.previousGameType());
      this.telemetryManager.onPlayerInfoReceived(commonPlayerSpawnInfo.gameType(), arg.hardcore());
      this.bot.onJoinWorld(elh2, eik2);
   }

   public void handleRespawn(ClientboundRespawnPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      CommonPlayerSpawnInfo commonPlayerSpawnInfo = arg.commonPlayerSpawnInfo();
      ResourceKey registryKey = commonPlayerSpawnInfo.dimension();
      LocalPlayer player = this.minecraft.player;
      Object obj = this.getLevel();
      boolean flag = player == null || obj == null || registryKey != player.level().dimension();
      if (flag) {
         Map map = obj instanceof BotClientLevel elh2 ? elh2.maps() : null;
         Difficulty difficulty = this.levelData == null ? Difficulty.NORMAL : this.levelData.getDifficulty();
         boolean flag2 = this.levelData != null && this.levelData.isHardcore();
         this.levelData = new ClientLevelData(difficulty, flag2, commonPlayerSpawnInfo.isFlat());
         BotClientLevel elh3 = new BotClientLevel(
            this, this.levelData, registryKey, commonPlayerSpawnInfo.dimensionType(), this.chunkRadius, this.simulationDistance, McDummyInstances.WORLD_RENDERER, commonPlayerSpawnInfo.isDebug(), commonPlayerSpawnInfo.seed(), commonPlayerSpawnInfo.seaLevel(), this.bot
         );
         if (map != null) {
            elh3.copyMaps(map);
         }

         this.installLevel(elh3);
         this.minecraft.level = elh3;
         obj = elh3;
      }

      ClientContextSwitcher.camera(null);
      if (player != null && player.hasContainerOpen()) {
         player.closeContainer();
      }

      boolean flag3 = arg.shouldKeep((byte)2);
      BotLocalPlayer eik2 = new BotLocalPlayer(
         this.minecraft,
         (ClientLevel)obj,
         this,
         player == null ? new StatsCounter() : player.getStats(),
         player == null ? new ClientRecipeBook() : player.getRecipeBook(),
         flag3 && player != null ? player.getLastSentInput() : Input.EMPTY,
         flag3 && player != null && player.isSprinting(),
         this.bot
      );
      this.setPlayerLoaded(false);
      if (player != null) {
         eik2.setId(player.getId());
      }

      this.minecraft.player = eik2;
      ClientContextSwitcher.camera(eik2);
      if (flag3 && player != null) {
         List list = player.getEntityData().getNonDefaultValues();
         if (list != null) {
            eik2.getEntityData().assignValues(list);
         }

         eik2.setDeltaMovement(player.getDeltaMovement());
         eik2.setYRot(player.getYRot());
         eik2.setXRot(player.getXRot());
      } else {
         eik2.resetPos();
         eik2.setYRot(-180.0F);
      }

      if (player != null) {
         if (arg.shouldKeep((byte)1)) {
            eik2.getAttributes().assignAllValues(player.getAttributes());
         } else {
            eik2.getAttributes().assignBaseValues(player.getAttributes());
         }
      }

      ((BotClientLevel)obj).addEntity(eik2);
      eik2.input = new KeyboardInput(this.minecraft.options);
      this.minecraft.gameMode.adjustPlayer(eik2);
      if (player != null) {
         eik2.setReducedDebugInfo(player.isReducedDebugInfo());
         eik2.setShowDeathScreen(player.shouldShowDeathScreen());
         eik2.portalEffectIntensity = player.portalEffectIntensity;
         eik2.oPortalEffectIntensity = player.oPortalEffectIntensity;
      }

      eik2.setLastDeathLocation(commonPlayerSpawnInfo.lastDeathLocation());
      eik2.setPortalCooldown(commonPlayerSpawnInfo.portalCooldown());
      if (this.minecraft.screen instanceof DeathScreen || this.minecraft.screen instanceof TitleConfirmScreen) {
         this.minecraft.setScreen(null);
      }

      this.minecraft.gameMode.setLocalMode(commonPlayerSpawnInfo.gameType(), commonPlayerSpawnInfo.previousGameType());
      this.bot.onRespawn((ClientLevel)obj, eik2, flag);
   }

   public void handleConfigurationStart(ClientboundStartConfigurationPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      CommonListenerCookie ConnectionState = new CommonListenerCookie(
         null,
         this.getLocalGameProfile(),
         this.telemetryManager,
         this.registryAccess(),
         this.enabledFeatures(),
         this.serverBrand,
         this.serverData,
         null,
         this.serverCookies,
         null,
         this.customReportDetails,
         this.serverLinks(),
         this.seenPlayers,
         this.seenInsecureChatWarning
      );
      BotConfigurationListener ecr2 = BotConfigurationListener.create(this.minecraft, this.connection, ConnectionState, this.bot, this.getLocalGameProfile(), this.registryAccess());
      Connection Connection = this.connection;
      ((BotConnection)Connection).runInLoop(() -> {
         Connection.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, ecr2);
         Connection.send(ServerboundConfigurationAcknowledgedPacket.INSTANCE);
         Connection.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
      });
      this.bot.onReconfigure();
   }

   public void handleSetCamera(ClientboundSetCameraPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      Entity entity = arg.getEntity(this.getLevel());
      if (entity != null) {
         ClientContextSwitcher.camera(entity);
      }
   }

   public void handleSetEntityPassengersPacket(ClientboundSetPassengersPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      ClientLevel world = this.getLevel();
      Entity entity = world.getEntity(arg.getVehicle());
      if (entity != null) {
         boolean flag = entity.hasIndirectPassenger(this.minecraft.player);
         entity.ejectPassengers();

         for (int i : arg.getPassengers()) {
            Entity entity2 = world.getEntity(i);
            if (entity2 != null) {
               entity2.startRiding(entity, true, false);
               if (entity2 == this.minecraft.player && !flag && entity instanceof AbstractBoat) {
                  this.minecraft.player.yRotO = entity.getYRot();
                  this.minecraft.player.setYRot(entity.getYRot());
                  this.minecraft.player.setYHeadRot(entity.getYRot());
               }
            }
         }
      }
   }

   public void handleEntityEvent(ClientboundEntityEventPacket arg) {
      if (arg.getEventId() == 35) {
         PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
         Entity entity = arg.getEntity(this.getLevel());
         if (entity != null && entity == this.minecraft.player) {
            this.bot.onTotemPop();
         }
      } else {
         super.handleEntityEvent(arg);
      }
   }

   public void handleGameEvent(ClientboundGameEventPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      Type obj = arg.getEvent();
      if (obj == ClientboundGameEventPacket.WIN_GAME) {
         this.send(new ServerboundClientCommandPacket(Action.PERFORM_RESPAWN));
      } else {
         if (obj == ClientboundGameEventPacket.DEMO_EVENT) {
            return;
         }

         if (obj == ClientboundGameEventPacket.LEVEL_CHUNKS_LOAD_START) {
            this.bot.onChunksComing();
         } else if (obj == ClientboundGameEventPacket.NO_RESPAWN_BLOCK_AVAILABLE) {
            this.bot.chat.system(Component.translatable("block.minecraft.spawn.not_valid").getString());
         } else {
            super.handleGameEvent(arg);
         }
      }
   }

   public void handleExplosion(ClientboundExplodePacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      if (this.minecraft.player != null) {
         arg.playerKnockback().ifPresent(this.minecraft.player::addDeltaMovement);
      }
   }

   public void handlePlayerCombatKill(ClientboundPlayerCombatKillPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      Entity entity = this.getLevel().getEntity(arg.playerId());
      if (entity != null && entity == this.minecraft.player) {
         this.bot.onDeath(arg.message());
      }

      super.handlePlayerCombatKill(arg);
   }

   public void handleOpenScreen(ClientboundOpenScreenPacket arg) {
      super.handleOpenScreen(arg);
      this.bot.onScreenOpened(arg.getTitle());
   }

   public void handleOpenBook(ClientboundOpenBookPacket arg) {
   }

   public void handleTakeItemEntity(ClientboundTakeItemEntityPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      ClientLevel world = this.getLevel();
      Entity entity = world.getEntity(arg.getItemId());
      if (entity != null) {
         if (entity instanceof ItemEntity item) {
            ItemStack stack = item.getItem();
            if (!stack.isEmpty()) {
               stack.shrink(arg.getAmount());
            }

            if (stack.isEmpty()) {
               world.removeEntity(arg.getItemId(), RemovalReason.DISCARDED);
            }
         } else if (!(entity instanceof ExperienceOrb)) {
            world.removeEntity(arg.getItemId(), RemovalReason.DISCARDED);
         }
      }
   }

   public void handleLevelChunkWithLight(ClientboundLevelChunkWithLightPacket arg) {
      super.handleLevelChunkWithLight(arg);
      ClientLevel world = this.getLevel();
      int i = arg.getX();
      int i2 = arg.getZ();
      world.queueLightUpdate(() -> {
         LevelChunk var4x = world.getChunkSource().getChunk(i, i2, false);
         if (var4x != null) {
            this.bot.onChunkLoaded(var4x);
         }
      });
   }

   public void handleSetChunkCacheRadius(ClientboundSetChunkCacheRadiusPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.chunkRadius = arg.getRadius();
      this.getLevel().getChunkSource().updateViewRadius(arg.getRadius());
   }

   public void handleSystemChat(ClientboundSystemChatPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.onServerMessage(arg.content(), arg.overlay());
   }

   public void handlePlayerChat(ClientboundPlayerChatPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      Object obj = arg.unsignedContent() != null ? arg.unsignedContent() : Component.literal(arg.body().content());

      Object obj2;
      try {
         obj2 = arg.chatType().decorate((Component)obj);
      } catch (Throwable throwable) {
         obj2 = obj;
      }

      this.bot.onServerMessage((Component)obj2, false, true);
   }

   public void handleDisguisedChat(ClientboundDisguisedChatPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());

      Component message;
      try {
         message = arg.chatType().decorate(arg.message());
      } catch (Throwable throwable) {
         message = arg.message();
      }

      this.bot.onServerMessage(message, false, true);
   }

   public void handleDeleteChat(ClientboundDeleteChatPacket arg) {
   }

   public void setActionBarText(ClientboundSetActionBarTextPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.onServerMessage(arg.text(), true);
   }

   public void setTitleText(ClientboundSetTitleTextPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.onTitle(arg.text(), false);
   }

   public void setSubtitleText(ClientboundSetSubtitleTextPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.onTitle(arg.text(), true);
   }

   public void setTitlesAnimation(ClientboundSetTitlesAnimationPacket arg) {
   }

   public void handleTitlesClear(ClientboundClearTitlesPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.onTitle(null, false);
   }

   public void handleTabListCustomisation(ClientboundTabListPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.tabHeader = arg.header();
      this.bot.tabFooter = arg.footer();
   }

   public void handleBossUpdate(ClientboundBossEventPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      final Map map = this.bot.bossBars;
      arg.dispatch(new Handler() {
         public void add(UUID uUID, Component argx, float f, BossBarColor arg2, BossBarOverlay arg3, boolean bl, boolean bl2, boolean bl3) {
            map.put(uUID, new LerpingBossEvent(uUID, argx, f, arg2, arg3, bl, bl2, bl3));
         }

         public void remove(UUID uUID) {
            map.remove(uUID);
         }

         public void updateProgress(UUID uUID, float f) {
            LerpingBossEvent BossBar = (LerpingBossEvent)map.get(uUID);
            if (BossBar != null) {
               BossBar.setProgress(f);
            }
         }

         public void updateName(UUID uUID, Component argx) {
            LerpingBossEvent BossBar = (LerpingBossEvent)map.get(uUID);
            if (BossBar != null) {
               BossBar.setName(argx);
            }
         }

         public void updateStyle(UUID uUID, BossBarColor argx, BossBarOverlay arg2) {
            LerpingBossEvent BossBar2 = (LerpingBossEvent)map.get(uUID);
            if (BossBar2 != null) {
               BossBar2.setColor(argx);
               BossBar2.setOverlay(arg2);
            }
         }

         public void updateProperties(UUID uUID, boolean bl, boolean bl2, boolean bl3) {
            LerpingBossEvent BossBar3 = (LerpingBossEvent)map.get(uUID);
            if (BossBar3 != null) {
               BossBar3.setDarkenScreen(bl);
               BossBar3.setPlayBossMusic(bl2);
               BossBar3.setCreateWorldFog(bl3);
            }
         }
      });
   }

   public void handleUpdateAdvancementsPacket(ClientboundUpdateAdvancementsPacket arg) {
   }

   public void handleSelectAdvancementsTab(ClientboundSelectAdvancementsTabPacket arg) {
   }

   public void handleRecipeBookAdd(ClientboundRecipeBookAddPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      if (this.minecraft.player != null) {
         ClientRecipeBook RecipeBook = this.minecraft.player.getRecipeBook();
         if (arg.replace()) {
            RecipeBook.clear();
         }

         for (Entry obj : arg.entries()) {
            RecipeBook.add(obj.contents());
            if (obj.highlight()) {
               RecipeBook.addHighlight(obj.contents().id());
            }
         }

         RecipeBook.rebuildCollections();
      }
   }

   public void handleServerData(ClientboundServerDataPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.bot.serverLabel = arg.motd();
   }

   public void handleMapItemData(ClientboundMapItemDataPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      ClientLevel world = this.getLevel();
      MapId mapIdComponent = arg.mapId();
      MapItemSavedData mapState = world.getMapData(mapIdComponent);
      if (mapState == null) {
         mapState = MapItemSavedData.createForClient(arg.scale(), arg.locked(), world.dimension());
         world.overrideMapData(mapIdComponent, mapState);
      }

      arg.applyToMap(mapState);
      this.bot.onMapUpdated(mapIdComponent);
   }

   public void handleDebugSample(ClientboundDebugSamplePacket arg) {
   }

   public void handleGameTestHighlightPos(ClientboundGameTestHighlightPosPacket arg) {
   }

   public void handleCustomPayload(CustomPacketPayload arg) {
   }

   public void handleSoundEvent(ClientboundSoundPacket arg) {
   }

   public void handleSoundEntityEvent(ClientboundSoundEntityPacket arg) {
   }

   public void handleStopSoundEvent(ClientboundStopSoundPacket arg) {
   }

   public void handleParticleEvent(ClientboundLevelParticlesPacket arg) {
   }

   public void handleLevelEvent(ClientboundLevelEventPacket arg) {
   }

   public void handleResourcePackPush(ClientboundResourcePackPushPacket arg) {
      this.bot.packs.offer(arg, this.connection);
   }

   public void handleResourcePackPop(ClientboundResourcePackPopPacket arg) {
   }

   public void handleTransfer(ClientboundTransferPacket arg) {
      this.connection
         .disconnect(
            Component.literal(
               "Сервер перекинул на другой адрес: "
                  + arg.host()
                  + ":"
                  + arg.port()
            )
         );
   }

   public void handleShowDialog(ClientboundShowDialogPacket arg) {
      this.bot.chat.system("Сервер показал диалог - пропущен");
   }

   public void handleClearDialog(ClientboundClearDialogPacket arg) {
   }

   public void tick() {
      this.sendDeferredPackets();
      this.telemetryManager.tick();
      this.bot.packs.tick(this.connection);
      this.bot.tickLoading(this);
   }

   public void onDisconnect(DisconnectionDetails arg) {
      this.telemetryManager.onDisconnect();
      this.bot.onDisconnected(arg.reason());
   }

   public DisconnectionDetails createDisconnectionInfo(Component arg, Throwable throwable) {
      return new DisconnectionDetails(arg);
   }

   public void onPacketError(Packet arg, Exception exception) {
      this.bot.onPacketError(arg, exception);
   }

   int loadDistance() {
      return this.chunkRadius;
   }

   void acceptPack(UUID uUID, net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action arg) {
      this.send(new ServerboundResourcePackPacket(uUID, arg));
   }
}
