package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.BundlePacket;

public final class PacketChannelHook {
   private static final String READER_HANDLER_NAME = "jldlc_reader";
   private static final String PACKET_HANDLER_NAME = "packet_handler";
   private static final List<Consumer<Packet<?>>> listeners = new CopyOnWriteArrayList<>();
   private static final List<UnaryOperator<Packet<?>>> rewriters = new CopyOnWriteArrayList<>();
   private static Field channelField;
   private static boolean hookFailed;

   private PacketChannelHook() {
   }

   public static void listen(Consumer<Packet<?>> consumer) {
      listeners.add(consumer);
   }

   public static void rewrite(UnaryOperator<Packet<?>> unaryOperator) {
      rewriters.add(unaryOperator);
   }

   public static void ensure(Minecraft arg) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      if (PlayNetwork != null && !hookFailed && !BotSessionState.isActive()) {
         Channel channel2 = channel(PlayNetwork.getConnection());
         if (channel2 != null && channel2.isOpen()) {
            ChannelPipeline channelPipeline = channel2.pipeline();
            if (channelPipeline.get("jldlc_reader") == null && channelPipeline.get("packet_handler") != null) {
               try {
                  channelPipeline.addBefore("packet_handler", "jldlc_reader", new BotPacketInterceptor());
               } catch (RuntimeException runtimeException) {
               }
            }
         }
      }
   }

   static Channel channel(Connection arg) {
      try {
         if (channelField == null) {
            for (Field field2 : Connection.class.getDeclaredFields()) {
               if (!Modifier.isStatic(field2.getModifiers()) && Channel.class.isAssignableFrom(field2.getType())) {
                  field2.setAccessible(true);
                  channelField = field2;
                  break;
               }
            }

            if (channelField == null) {
               throw new IllegalStateException("no channel field");
            }
         }

         return (Channel)channelField.get(arg);
      } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
         hookFailed = true;
         System.out.println("packet hook unavailable: " + reflectiveOperationException);
         return null;
      }
   }

   public static void dispatch(Packet<?> arg) {
      if (arg instanceof BundlePacket bundlePacket) {
         for (Packet packet : (Iterable<Packet>)(bundlePacket.subPackets())) {
            dispatch(packet);
         }
      } else {
         for (Consumer consumer : listeners) {
            try {
               consumer.accept(arg);
            } catch (Throwable throwable) {
            }
         }
      }
   }

   public static Packet<?> applyRewriters(Packet<?> arg) {
      for (UnaryOperator unaryOperator : rewriters) {
         try {
            Packet packet = (Packet)unaryOperator.apply(arg);
            if (packet != null) {
               arg = packet;
            }
         } catch (Throwable throwable) {
         }
      }

      return arg;
   }
}
