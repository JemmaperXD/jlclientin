package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

public class TimePacketHandler extends ChannelInboundHandlerAdapter {
   TimePacketHandler() {
   }

   public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
      if (object instanceof ClientboundSetTimePacket worldTimeUpdateS2CPacket) {
         ServerStatsTracker.recordSample(worldTimeUpdateS2CPacket.gameTime());
      }

      super.channelRead(channelHandlerContext, object);
   }
}
