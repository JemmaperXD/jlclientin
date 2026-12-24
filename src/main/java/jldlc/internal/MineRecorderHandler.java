package jldlc.internal;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.util.Locale;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.MinecraftServer;

public class MineRecorderHandler extends ChannelInboundHandlerAdapter {
   private final MinecraftServer val$server;

   MineRecorderHandler(MinecraftServer minecraftServer) {
      this.val$server = minecraftServer;
   }

   public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
      if (object instanceof ServerboundMovePlayerPacket playerMoveC2SPacket && playerMoveC2SPacket.hasRotation()) {
         float f = playerMoveC2SPacket.getYRot(0.0F);
         float f2 = playerMoveC2SPacket.getXRot(0.0F);
         if (AutoMineSelfTest.serverTicks < AutoMineSelfTest.packetIgnoreUntil) {
            AutoMineSelfTest.hasPrevPacketRotation = false;
         } else if (AutoMineSelfTest.hasPrevPacketRotation && AutoMineSelfTest.miningActive) {
            double d2 = Mth.wrapDegrees(f - AutoMineSelfTest.lastPacketYaw);
            double d3 = f2 - AutoMineSelfTest.lastPacketPitch;
            double d4 = Math.sqrt(d2 * d2 + d3 * d3);
            AutoMineSelfTest.packetTurns.add(d4);
            if (d4 > 30.0) {
               System.out
                  .println(
                     String.format(
                        Locale.ROOT,
                        "mine packet turn %.1f yaw %.1f->%.1f pitch %.1f->%.1f t=%d",
                        d4,
                        AutoMineSelfTest.lastPacketYaw,
                        f,
                        AutoMineSelfTest.lastPacketPitch,
                        f2,
                        AutoMineSelfTest.serverTicks
                     )
                  );
            }
         }

         AutoMineSelfTest.lastPacketYaw = f;
         AutoMineSelfTest.lastPacketPitch = f2;
         AutoMineSelfTest.hasPrevPacketRotation = true;
      }

      if (object instanceof ServerboundPlayerActionPacket playerActionC2SPacket && playerActionC2SPacket.getAction() == Action.START_DESTROY_BLOCK) {
         AutoMineSelfTest.lastBreakPos = playerActionC2SPacket.getPos().immutable();
         AutoMineSelfTest.lastBreakDir = playerActionC2SPacket.getDirection();
         if (AutoMineSelfTest.miningActive) {
            AutoMineSelfTest.breakClicks++;
         }
      }

      if (AutoMineSelfTest.miningActive && object instanceof ServerboundInteractPacket) {
         AutoMineSelfTest.entityHits++;
      }

      if (AutoMineSelfTest.TRACE && object instanceof ServerboundPlayerActionPacket playerActionC2SPacket2) {
         this.val$server
            .execute(
               () -> {
                  ServerPlayer player = this.val$server.getPlayerList().getPlayerByName(AutoMineSelfTest.playerName);
                  BlockState var3x = player.level().getBlockState(playerActionC2SPacket2.getPos());
                  System.out
                     .println(
                        String.format(
                           Locale.ROOT,
                           "srv %s %s t=%d delta=%.3f ground=%s hand=%s dist=%.2f %s",
                           playerActionC2SPacket2.getAction(),
                           playerActionC2SPacket2.getPos().toShortString(),
                           AutoMineSelfTest.serverTicks,
                           var3x.getDestroyProgress(player, player.level(), playerActionC2SPacket2.getPos()),
                           player.onGround(),
                           player.getMainHandItem().getItem(),
                           Math.sqrt(new AABB(playerActionC2SPacket2.getPos()).distanceToSqr(player.getEyePosition())),
                           var3x.getBlock()
                        )
                     );
               }
            );
      }

      super.channelRead(channelHandlerContext, object);
   }
}
