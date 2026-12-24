package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.minecraft.network.protocol.Packet;

public final class BotPacketInterceptor extends ChannelInboundHandlerAdapter {
   public BotPacketInterceptor() {
   }

   public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
      if (object instanceof Packet packet) {
         boolean flag = BotSessionState.lockMain();

         try {
            PacketChannelHook.dispatch(packet);
            object = PacketChannelHook.applyRewriters(packet);
         } finally {
            if (flag) {
               BotSessionState.unlockMain();
            }
         }
      }

      super.channelRead(channelHandlerContext, object);
   }
}
