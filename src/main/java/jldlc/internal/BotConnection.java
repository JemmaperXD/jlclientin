package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.login.ClientLoginPacketListener;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.network.DisconnectionDetails;

public final class BotConnection extends Connection {
   private final BotClient bot;
   private final ConcurrentLinkedQueue<Packet<?>> packetQueue = new ConcurrentLinkedQueue<>();
   private volatile Channel channel;

   BotConnection(BotClient arg) {
      super(PacketFlow.CLIENTBOUND);
      this.bot = arg;
   }

   public void channelActive(ChannelHandlerContext channelHandlerContext) throws Exception {
      this.channel = channelHandlerContext.channel();
      super.channelActive(channelHandlerContext);
   }

   void runInLoop(Runnable runnable) {
      Channel channel = this.channel;
      if (channel != null && !channel.eventLoop().inEventLoop()) {
         channel.eventLoop().execute(runnable);
      } else {
         runnable.run();
      }
   }

   public void disconnect(DisconnectionDetails arg) {
      Channel channel = this.channel;
      if (channel != null && !channel.eventLoop().inEventLoop()) {
         channel.eventLoop().execute(() -> this.doDisconnect(arg));
      } else {
         super.disconnect(arg);
      }
   }

   private void doDisconnect(DisconnectionDetails arg) {
      super.disconnect(arg);
   }

   protected void channelRead0(ChannelHandlerContext channelHandlerContext, Packet<?> arg) {
      PacketListener packetListener = this.getPacketListener();
      if (packetListener == null || packetListener instanceof ClientLoginPacketListener) {
         super.channelRead0(channelHandlerContext, arg);
      } else if (arg instanceof ClientboundDisconnectPacket disconnectS2CPacket) {
         this.disconnect(disconnectS2CPacket.reason());
      } else {
         if (this.isConnected()) {
            this.packetQueue.add(arg);
            this.bot.onPacketReceived();
         }
      }
   }

   public void channelInactive(ChannelHandlerContext channelHandlerContext) {
      this.disconnect(Component.translatable("disconnect.endOfStream"));
   }

   void drain(long l) {
      long l2 = System.nanoTime();

      Packet packet;
      while ((packet = this.packetQueue.poll()) != null) {
         PacketListener packetListener = this.getPacketListener();
         if (packetListener == null || !this.isConnected()) {
            this.packetQueue.clear();
            return;
         }

         if (packetListener.shouldHandleMessage(packet)) {
            this.bot.beforePacket(packet);

            try {
               dispatch(packet, packetListener);
            } catch (RunningOnDifferentThreadException offThreadException) {
            } catch (RejectedExecutionException rejectedExecutionException) {
               this.disconnect(
                  Component.translatable("multiplayer.disconnect.server_shutdown")
               );
               return;
            } catch (ClassCastException classCastException) {
               this.disconnect(Component.translatable("multiplayer.disconnect.invalid_packet"));
               return;
            } catch (Throwable throwable) {
               this.bot.onPacketError(packet, throwable);
            }
         }

         if (System.nanoTime() - l2 > l) {
            return;
         }
      }
   }

   int pending() {
      return this.packetQueue.size();
   }

   private static <T extends PacketListener> void dispatch(Packet<T> arg, PacketListener arg2) {
      arg.handle((T)arg2);
   }
}
