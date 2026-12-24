package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class SwingPacketCounter {
   private static final String HANDLER_NAME = "jldlc_swing";
   private static final String NETTY_PACKET_HANDLER = "packet_handler";
   public static volatile int swingCount;

   private SwingPacketCounter() {
   }

   public static int count() {
      return swingCount;
   }

   public static void ensure(Minecraft arg) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      if (PlayNetwork != null && !BotSessionState.isActive()) {
         Channel channel2 = PacketChannelHook.channel(PlayNetwork.getConnection());
         if (channel2 != null && channel2.isOpen()) {
            ChannelPipeline channelPipeline = channel2.pipeline();
            if (channelPipeline.get("jldlc_swing") == null && channelPipeline.get("packet_handler") != null) {
               try {
                  channelPipeline.addBefore("packet_handler", "jldlc_swing", new SwingCountHandler());
               } catch (RuntimeException runtimeException) {
               }
            }
         }
      }
   }
}
