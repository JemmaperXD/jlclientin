package jldlc.internal;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.ArrayDeque;
import net.minecraft.world.entity.player.Input;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;

public final class ContainerPacketGate extends ChannelOutboundHandlerAdapter {
   final Channel channel;
   private final ArrayDeque<PendingWrite> pending = new ArrayDeque<>();
   private ChannelHandlerContext ctx;
   private boolean movingKeys;
   private boolean sneaking;
   private boolean sprinting;
   private int flushCount;

   ContainerPacketGate(Channel channel, Input arg, boolean bl) {
      this.channel = channel;
      this.reset(arg, bl);
   }

   void reset(Input arg, boolean bl) {
      this.movingKeys = PacketGateManager.hasMovement(arg);
      this.sneaking = arg.shift();
      this.sprinting = bl;
   }

   public void handlerAdded(ChannelHandlerContext channelHandlerContext) {
      this.ctx = channelHandlerContext;
   }

   public void handlerRemoved(ChannelHandlerContext channelHandlerContext) {
      this.pending.clear();
      this.ctx = null;
      if (PacketGateManager.gate == this) {
         PacketGateManager.gate = null;
         PacketGateManager.waitingFlag = false;
      }
   }

   public void write(ChannelHandlerContext channelHandlerContext, Object object, ChannelPromise channelPromise) throws Exception {
      this.trackMovementState(object);
      if (!PacketGateManager.active
         || !(object instanceof ServerboundContainerClickPacket) && !(object instanceof ServerboundContainerClosePacket) && !(object instanceof ServerboundSelectBundleItemPacket)
         || this.pending.isEmpty() && !this.isMoving()) {
         channelHandlerContext.write(object, channelPromise);
         if (object instanceof ServerboundClientTickEndPacket && !this.pending.isEmpty() && (!this.isMoving() || ++this.flushCount >= 4)) {
            this.flushPending(channelHandlerContext);
         }
      } else {
         this.pending.add(new PendingWrite(object, channelPromise));
         PacketGateManager.waitingFlag = true;
      }
   }

   void release(boolean bl) {
      ChannelHandlerContext channelHandlerContext = this.ctx;
      if (channelHandlerContext != null && !this.pending.isEmpty() && (bl || !PacketGateManager.active || !this.isMoving())) {
         this.flushPending(channelHandlerContext);
      }
   }

   private void trackMovementState(Object object) {
      if (object instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
         this.movingKeys = PacketGateManager.hasMovement(playerInputC2SPacket.input());
         this.sneaking = playerInputC2SPacket.input().shift();
      } else if (object instanceof ServerboundPlayerCommandPacket CommandC2SPacket) {
         if (CommandC2SPacket.getAction() == Action.START_SPRINTING) {
            this.sprinting = true;
         } else if (CommandC2SPacket.getAction() == Action.STOP_SPRINTING) {
            this.sprinting = false;
         }
      }
   }

   private boolean isMoving() {
      return this.movingKeys || this.sneaking && !PacketGateManager.sneakPending || this.sprinting;
   }

   private void flushPending(ChannelHandlerContext channelHandlerContext) {
      PendingWrite vwt2;
      while ((vwt2 = this.pending.poll()) != null) {
         channelHandlerContext.write(vwt2.msg(), vwt2.promise());
      }

      channelHandlerContext.flush();
      this.flushCount = 0;
      PacketGateManager.waitingFlag = false;
   }
}
