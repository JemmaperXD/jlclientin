package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

public class PacketTapHandler extends ChannelInboundHandlerAdapter {
   PacketTapHandler() {
   }

   public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
      GuiMoveSelfTest.recordPacket(object);
      super.channelRead(channelHandlerContext, object);
   }
}
