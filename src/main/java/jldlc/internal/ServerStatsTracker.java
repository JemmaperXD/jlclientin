package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import java.lang.reflect.Field;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;

public final class ServerStatsTracker {
   private static final String PIPELINE_NAME = "jldlc_tps";
   private static final int SAMPLE_WINDOW = 6;
   private static final long[] gameTimes = new long[6];
   private static final long[] nanoTimes = new long[6];
   private static int sampleCount;
   private static int ringIndex;
   private static Field channelField;
   private static boolean channelFieldFound;
   private static Connection connection;
   private static double lastX = Double.NaN;
   private static double lastZ;
   private static float speedBps;
   private static boolean warned;

   private ServerStatsTracker() {
   }

   public static void tick(Minecraft arg) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      Connection Connection = PlayNetwork != null ? PlayNetwork.getConnection() : null;
      if (Connection != connection) {
         resetSamples();
         connection = Connection != null && hookConnection(Connection) ? Connection : null;
      }

      LocalPlayer player = arg.player;
      if (player == null) {
         lastX = Double.NaN;
         speedBps = 0.0F;
      } else {
         if (!Double.isNaN(lastX)) {
            double d = player.getX() - lastX;
            double d2 = player.getZ() - lastZ;
            float f = (float)Math.sqrt(d * d + d2 * d2) * 20.0F;
            if (f > 400.0F) {
               f = speedBps;
            }

            speedBps = speedBps + (f - speedBps) * 0.45F;
            if (speedBps < 0.005F) {
               speedBps = 0.0F;
            }
         }

         lastX = player.getX();
         lastZ = player.getZ();
      }
   }

   public static float bps() {
      return speedBps;
   }

   public static synchronized float tps() {
      if (sampleCount < 2) {
         return -1.0F;
      } else {
         int i = (ringIndex - 1 + 6) % 6;
         int i2 = (ringIndex - sampleCount + 6) % 6;
         double d = (nanoTimes[i] - nanoTimes[i2]) / 1.0E9;
         long l = gameTimes[i] - gameTimes[i2];
         if (!(d <= 0.05) && l > 0L) {
            float f = (float)Math.min(20.0, l / d);
            double d2 = (System.nanoTime() - nanoTimes[i]) / 1.0E9;
            if (d2 > 1.5) {
               f = (float)Math.min((double)f, 20.0 / d2);
            }

            return f;
         } else {
            return -1.0F;
         }
      }
   }

   private static synchronized void resetSamples() {
      sampleCount = 0;
      ringIndex = 0;
   }

   public static synchronized void recordSample(long l) {
      long l2 = System.nanoTime();
      if (sampleCount > 0 && l <= gameTimes[(ringIndex - 1 + 6) % 6]) {
         sampleCount = 0;
      }

      gameTimes[ringIndex] = l;
      nanoTimes[ringIndex] = l2;
      ringIndex = (ringIndex + 1) % 6;
      sampleCount = Math.min(6, sampleCount + 1);
   }

   private static boolean hookConnection(Connection arg) {
      Channel channel = findChannel(arg);
      if (channel == null) {
         return false;
      } else {
         try {
            ChannelPipeline channelPipeline = channel.pipeline();
            if (channelPipeline.get("jldlc_tps") != null) {
               return true;
            } else {
               ChannelHandlerContext channelHandlerContext2 = channelPipeline.context(arg);
               if (channelHandlerContext2 == null) {
                  return false;
               } else {
                  channelPipeline.addBefore(channelHandlerContext2.name(), "jldlc_tps", new ChannelInboundHandlerAdapter() {
                     public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
                        if (object instanceof ClientboundSetTimePacket var3x) {
                           ServerStatsTracker.recordSample(var3x.gameTime());
                        }

                        super.channelRead(channelHandlerContext, object);
                     }
                  });
                  return true;
               }
            }
         } catch (Throwable throwable) {
            if (!warned) {
               warned = true;
               System.out.println("can't watch the server's time updates (no TPS): " + throwable);
            }

            return false;
         }
      }
   }

   private static Channel findChannel(Connection arg) {
      if (channelField == null && !channelFieldFound) {
         for (Field field : Connection.class.getDeclaredFields()) {
            if (Channel.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               channelField = field;
               break;
            }
         }

         channelFieldFound = channelField == null;
      }

      if (channelField == null) {
         return null;
      } else {
         try {
            return (Channel)channelField.get(arg);
         } catch (IllegalAccessException illegalAccessException) {
            return null;
         }
      }
   }
}
