package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

public class OutboundPacketTapHandler extends ChannelInboundHandlerAdapter {
   OutboundPacketTapHandler() {
   }

   public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
      BundleSelfTest.onServerPacket(object);
      super.channelRead(channelHandlerContext, object);
   }
}
