package jldlc.internal;

import com.mojang.authlib.GameProfile;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.login.ClientLoginPacketListener;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.network.protocol.login.ServerboundCustomQueryAnswerPacket;
import net.minecraft.network.protocol.login.ServerboundKeyPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Crypt;
import net.minecraft.network.PacketSendListener;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.client.multiplayer.ClientRegistryLayer;
import net.minecraft.client.telemetry.TelemetryEventSender;
import net.minecraft.client.telemetry.WorldSessionTelemetryManager;
import net.minecraft.network.protocol.login.ServerboundLoginAcknowledgedPacket;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.server.ServerLinks;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.client.ClientBrandRetriever;

public final class BotLoginListener implements ClientLoginPacketListener {
   private final BotClient bot;
   private final Connection connection;
   private final Minecraft client = Minecraft.getInstance();

   BotLoginListener(BotClient arg, Connection arg2) {
      this.bot = arg;
      this.connection = arg2;
   }

   public void handleHello(ClientboundHelloPacket arg) {
      if (arg.shouldAuthenticate()) {
         this.connection.disconnect(Component.literal("Сервер требует лицензионный аккаунт"));
      } else {
         try {
            SecretKey secretKey = Crypt.generateSecretKey();
            PublicKey publicKey = arg.getPublicKey();
            Cipher cipher = Crypt.getCipher(2, secretKey);
            Cipher cipher2 = Crypt.getCipher(1, secretKey);
            ServerboundKeyPacket loginKeyC2SPacket = new ServerboundKeyPacket(secretKey, publicKey, arg.getChallenge());
            this.connection.send(loginKeyC2SPacket, PacketSendListener.thenRun(() -> this.connection.setEncryptionKey(cipher, cipher2)));
         } catch (Exception exception) {
            this.connection.disconnect(Component.literal("Ошибка шифрования"));
         }
      }
   }

   public void handleLoginFinished(ClientboundLoginFinishedPacket arg) {
      GameProfile gameProfile = arg.gameProfile();
      WorldSessionTelemetryManager worldSession = new WorldSessionTelemetryManager(TelemetryEventSender.DISABLED, false, null, null);
      Frozen obj = ClientRegistryLayer.createRegistryAccess().compositeAccess();
      HashMap map = new HashMap();
      CommonListenerCookie ConnectionState = new CommonListenerCookie(
         new LevelLoadTracker(),
         gameProfile,
         worldSession,
         obj,
         FeatureFlags.DEFAULT_FLAGS,
         null,
         this.bot.serverInfo(),
         null,
         map,
         null,
         Map.of(),
         ServerLinks.EMPTY,
         new HashMap(),
         false
      );
      this.connection.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, BotConfigurationListener.create(this.client, this.connection, ConnectionState, this.bot, gameProfile, obj));
      this.connection.send(ServerboundLoginAcknowledgedPacket.INSTANCE);
      this.connection.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
      this.connection.send(new ServerboundCustomPayloadPacket(new BrandPayload(ClientBrandRetriever.getClientModName())));
      this.connection.send(new ServerboundClientInformationPacket(this.bot.syncedOptions()));
      this.bot.onLoginSuccess(gameProfile);
   }

   public void handleDisconnect(ClientboundLoginDisconnectPacket arg) {
      this.connection.disconnect(arg.reason());
   }

   public void handleCompression(ClientboundLoginCompressionPacket arg) {
      if (!this.connection.isMemoryConnection()) {
         this.connection.setupCompression(arg.getCompressionThreshold(), false);
      }
   }

   public void handleCustomQuery(ClientboundCustomQueryPacket arg) {
      this.connection.send(new ServerboundCustomQueryAnswerPacket(arg.transactionId(), null));
   }

   public void handleRequestCookie(ClientboundCookieRequestPacket arg) {
      this.connection.send(new ServerboundCookieResponsePacket(arg.key(), null));
   }

   public void onDisconnect(DisconnectionDetails arg) {
      this.bot.onDisconnected(arg.reason());
   }

   public boolean isAcceptingMessages() {
      return this.connection.isConnected();
   }
}
