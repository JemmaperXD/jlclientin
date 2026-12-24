package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import net.minecraft.world.entity.player.Input;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;

public final class PacketGateManager {
   private static final String vwz = "jldlc_gate";
   private static final String vxa = "packet_handler";
   private static final int vxb = 4;
   public static volatile boolean active;
   public static volatile boolean waitingFlag;
   public static volatile ContainerPacketGate gate;
   public static volatile boolean sneakPending;
   private static volatile int sneakSeq;
   private static LocalPlayer lastPlayer;

   private PacketGateManager() {
   }

   public static boolean waiting() {
      return waitingFlag;
   }

   public static void setActive(boolean bl) {
      if (active != bl) {
         active = bl;
         if (!bl) {
            poke(true);
         }
      }
   }

   public static void ensure(Minecraft arg) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      LocalPlayer player = arg.player;
      if (PlayNetwork != null && player != null) {
         Channel channel2 = PacketChannelHook.channel(PlayNetwork.getConnection());
         if (channel2 != null && channel2.isOpen()) {
            ChannelPipeline channelPipeline = channel2.pipeline();
            ContainerPacketGate vwh2 = gate;
            if (channelPipeline.get("jldlc_gate") != null) {
               if (vwh2 != null && player != lastPlayer) {
                  lastPlayer = player;
                  Input playerInput = InputHold.lastSent(player);
                  boolean flag = ForwardKeyHold.serverSprinting(player);
                  channel2.eventLoop().execute(() -> vwh2.reset(playerInput, flag));
               }
            } else if (channelPipeline.get("packet_handler") != null) {
               ContainerPacketGate vwh3 = new ContainerPacketGate(channel2, InputHold.lastSent(player), ForwardKeyHold.serverSprinting(player));

               try {
                  channelPipeline.addBefore("packet_handler", "jldlc_gate", vwh3);
                  gate = vwh3;
                  lastPlayer = player;
               } catch (RuntimeException runtimeException) {
               }
            }
         }
      }
   }

   public static void sneakOk(boolean bl) {
      if (bl) {
         sneakSeq++;
         sneakPending = true;
      } else if (sneakPending) {
         int i = sneakSeq;
         ContainerPacketGate vwh2 = gate;
         if (vwh2 != null && vwh2.channel.isOpen()) {
            vwh2.channel.eventLoop().execute(() -> {
               if (sneakSeq == i) {
                  sneakPending = false;
               }
            });
         } else {
            sneakPending = false;
         }
      }
   }

   public static void poke(boolean bl) {
      ContainerPacketGate vwh2 = gate;
      if (vwh2 != null && vwh2.channel.isOpen()) {
         vwh2.channel.eventLoop().execute(() -> vwh2.release(bl));
      }
   }

   public static boolean hasMovement(Input arg) {
      return arg.forward() || arg.backward() || arg.left() || arg.right() || arg.jump();
   }
}
