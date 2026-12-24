package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.ProtocolInfo;

public final class BotServerConnection extends Connection {
   private final EmbeddedChannel embeddedChannel = new EmbeddedChannel();

   BotServerConnection() {
      super(PacketFlow.SERVERBOUND);

      try {
         for (Field field : Connection.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && field.getType() == Channel.class) {
               field.setAccessible(true);
               field.set(this, this.embeddedChannel);
            }
         }
      } catch (ReflectiveOperationException reflectiveOperationException) {
         throw new IllegalStateException(reflectiveOperationException);
      }
   }

   void drain() {
      this.embeddedChannel.releaseOutbound();
   }

   public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> arg, T arg2) {
   }

   public void setupOutboundProtocol(ProtocolInfo<?> arg) {
   }

   public void handleDisconnection() {
   }

   public void setReadOnly() {
   }
}
