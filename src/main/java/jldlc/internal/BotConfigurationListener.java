package jldlc.internal;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.network.protocol.configuration.ClientboundCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ServerboundAcceptCodeOfConductPacket;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.network.protocol.configuration.ClientboundUpdateEnabledFeaturesPacket;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ClientboundRegistryDataPacket;
import net.minecraft.network.protocol.configuration.ServerboundFinishConfigurationPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.client.multiplayer.RegistryDataCollector;
import net.minecraft.network.protocol.configuration.ServerboundSelectKnownPacks;
import net.minecraft.client.multiplayer.KnownPacksManager;
import net.minecraft.network.protocol.configuration.ClientboundSelectKnownPacks;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.network.protocol.game.GameProtocols.Context;

public final class BotConfigurationListener extends ClientConfigurationPacketListenerImpl {
   private final BotClient bot;
   private final GameProfile profile;
   private final Frozen registries;
   private final RegistryDataCollector registryCollector = new RegistryDataCollector();
   private KnownPacksManager knownPacks;
   private FeatureFlagSet features;

   private BotConfigurationListener(Minecraft arg, Connection arg2, CommonListenerCookie arg3, BotClient arg4, GameProfile gameProfile, Frozen arg5) {
      super(arg, arg2, arg3);
      this.bot = arg4;
      this.profile = gameProfile;
      this.registries = arg5;
      this.features = arg3.enabledFeatures();
   }

   static BotConfigurationListener create(Minecraft arg, Connection arg2, CommonListenerCookie arg3, BotClient arg4, GameProfile gameProfile, Frozen arg5) {
      boolean flag = BotSessionState.current() == arg4;
      Object[] objs = NetworkingAddonSwap.saveAddons();

      BotConfigurationListener ecr3;
      try {
         BotConfigurationListener ecr2 = new BotConfigurationListener(arg, arg2, arg3, arg4, gameProfile, arg5);
         arg4.fabricAddons = NetworkingAddonSwap.created(objs, flag ? arg4.fabricAddons : null);
         ecr3 = ecr2;
      } finally {
         if (!flag) {
            NetworkingAddonSwap.restoreAddons(objs);
         }
      }

      return ecr3;
   }

   public void handleRegistryData(ClientboundRegistryDataPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.registryCollector.appendContents(arg.registry(), arg.entries());
   }

   public void handleUpdateTags(ClientboundUpdateTagsPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.registryCollector.appendTags(arg.getTags());
   }

   public void handleEnabledFeatures(ClientboundUpdateEnabledFeaturesPacket arg) {
      super.handleEnabledFeatures(arg);
      this.features = FeatureFlags.REGISTRY.fromNames(arg.features());
   }

   public void handleSelectKnownPacks(ClientboundSelectKnownPacks arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      if (this.knownPacks == null) {
         this.knownPacks = new KnownPacksManager();
      }

      this.send(new ServerboundSelectKnownPacks(this.knownPacks.trySelectingPacks(arg.knownPacks())));
   }

   public void handleCodeOfConduct(ClientboundCodeOfConductPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      this.send(ServerboundAcceptCodeOfConductPacket.INSTANCE);
      this.bot.chat.system("Сервер прислал правила - приняты");
   }

   public void handleConfigurationFinished(ClientboundFinishConfigurationPacket arg) {
      PacketUtils.ensureRunningOnSameThread(arg, this, this.minecraft.packetProcessor());
      Frozen obj = this.collectRegistries();
      CommonListenerCookie ConnectionState = new CommonListenerCookie(
         null,
         this.profile,
         this.telemetryManager,
         obj,
         this.features,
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
      NetworkingAddonSwap.clearConfiguration();
      BotPacketListener ehy2 = BotPacketListener.create(this.minecraft, this.connection, ConnectionState, this.bot);
      ProtocolInfo networkState = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(obj));
      ProtocolInfo networkState2 = GameProtocols.SERVERBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(obj), (Context)() -> true);
      Connection Connection = this.connection;
      ((BotConnection)Connection).runInLoop(() -> {
         Connection.setupInboundProtocol(networkState, ehy2);
         Connection.send(ServerboundFinishConfigurationPacket.INSTANCE);
         Connection.setupOutboundProtocol(networkState2);
      });
   }

   private Frozen collectRegistries() {
      if (this.knownPacks == null) {
         return this.registryCollector.collectGameRegistries(ResourceProvider.EMPTY, this.registries, this.connection.isMemoryConnection());
      } else {
         CloseableResourceManager lifecycledResource = this.knownPacks.createResourceManager();

         Frozen obj;
         try {
            obj = this.registryCollector.collectGameRegistries(lifecycledResource, this.registries, this.connection.isMemoryConnection());
         } catch (Throwable throwable2) {
            if (lifecycledResource != null) {
               try {
                  lifecycledResource.close();
               } catch (Throwable throwable) {
                  throwable2.addSuppressed(throwable);
               }
            }

            throw throwable2;
         }

         if (lifecycledResource != null) {
            lifecycledResource.close();
         }

         return obj;
      }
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
               "Сервер перекинул на другой адрес: " + arg.host() + ":" + arg.port()
            )
         );
   }

   public void handleShowDialog(ClientboundShowDialogPacket arg) {
      this.bot.chat.system("Сервер показал диалог - пропущен");
   }

   public void handleClearDialog(ClientboundClearDialogPacket arg) {
   }

   public void tick() {
      super.tick();
      this.bot.packs.tick(this.connection);
   }

   public void onDisconnect(DisconnectionDetails arg) {
      this.bot.onDisconnected(arg.reason());
   }

   public DisconnectionDetails createDisconnectionInfo(Component arg, Throwable throwable) {
      return new DisconnectionDetails(arg);
   }

   public void onPacketError(Packet arg, Exception exception) {
      this.bot.onPacketError(arg, exception);
   }
}
