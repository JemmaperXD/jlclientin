package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;

public final class SwingCountHandler extends ChannelOutboundHandlerAdapter {
   public SwingCountHandler() {
   }

   public void write(ChannelHandlerContext channelHandlerContext, Object object, ChannelPromise channelPromise) throws Exception {
      if (object instanceof ServerboundSwingPacket) {
         SwingPacketCounter.swingCount++;
      }

      super.write(channelHandlerContext, object, channelPromise);
   }
}
