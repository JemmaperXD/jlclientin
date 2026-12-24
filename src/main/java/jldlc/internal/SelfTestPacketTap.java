package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

public class SelfTestPacketTap extends ChannelInboundHandlerAdapter {
   SelfTestPacketTap() {
   }

   public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
      InventorySwapSelfTest.onServerPacket(object);
      super.channelRead(channelHandlerContext, object);
   }
}
