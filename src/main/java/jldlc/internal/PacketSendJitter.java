package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import java.util.concurrent.LinkedBlockingQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class PacketSendJitter {
   private static final String wdg = "jldlc_jitter";
   private static final String wdh = "packet_handler";
   private static final LinkedBlockingQueue<OutboundJitterHandler> holdQueue = new LinkedBlockingQueue<>();
   private static Thread workerThread;

   private PacketSendJitter() {
   }

   public static void hold(Minecraft arg, long l) {
      if (l > 0L && !BotSessionState.isActive()) {
         ClientPacketListener PlayNetwork = arg.getConnection();
         if (PlayNetwork != null) {
            Channel channel2 = PacketChannelHook.channel(PlayNetwork.getConnection());
            if (channel2 != null && channel2.isOpen()) {
               OutboundJitterHandler wcy2 = gate(channel2.pipeline());
               if (wcy2 != null) {
                  wcy2.until = Math.max(wcy2.until, System.nanoTime() + l);
                  ensureThread();
                  holdQueue.add(wcy2);
               }
            }
         }
      }
   }

   private static OutboundJitterHandler gate(ChannelPipeline channelPipeline) {
      if (channelPipeline.get("jldlc_jitter") instanceof OutboundJitterHandler wcy3) {
         return wcy3;
      } else if (channelPipeline.get("packet_handler") == null) {
         return null;
      } else {
         OutboundJitterHandler wcy2 = new OutboundJitterHandler();

         try {
            channelPipeline.addBefore("packet_handler", "jldlc_jitter", wcy2);
            return wcy2;
         } catch (RuntimeException runtimeException) {
            return null;
         }
      }
   }

   private static synchronized void ensureThread() {
      if (workerThread == null && !Lifecycle.isStopping()) {
         workerThread = Lifecycle.newThread("jldlc Send Jitter", PacketSendJitter::runWorker);
         workerThread.start();
      }
   }

   private static void runWorker() {
      while (!Lifecycle.isStopping()) {
         try {
            OutboundJitterHandler wcy2 = holdQueue.take();
            waitUntil(wcy2.until);
            wcy2.wake();
         } catch (InterruptedException interruptedException) {
            return;
         } catch (RuntimeException runtimeException) {
         }
      }
   }

   private static void waitUntil(long l) throws InterruptedException {
      long l2;
      while ((l2 = l - System.nanoTime()) > 0L) {
         long l3 = l2 / 1000000L - 1L;
         if (l3 > 0L) {
            Thread.sleep(l3 % 10L == 0L ? l3 - 1L : l3);
         } else {
            Thread.onSpinWait();
         }
      }
   }
}
