package jldlc.internal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.player.LocalPlayer;

public final class AutoSitSelfTest {
   private static final AtomicInteger sitCount = new AtomicInteger();
   private static MinerWalker sitController;
   private static final AimEngine gwy = new AimEngine();
   private static final SilentAimController gwz = new SilentAimController();
   private static BlockPos stairsPos;
   private static volatile BlockPos sitPos;
   private static int riddenTick = -1;

   private AutoSitSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      LocalPlayer player3 = arg.player;
      if (i == 1) {
         arg.options.pauseOnLostFocus = false;
         arg.getConnection().sendCommand("gamemode survival");
         BlockPos pos2 = player3.blockPosition();
         stairsPos = pos2.offset(4, 0, 3);
         arg.getSingleplayerServer().execute(() -> {
            IntegratedServer var3x = arg.getSingleplayerServer();
            ServerLevel var4x = var3x.overworld();

            for (int i2 = -2; i2 <= 7; i2++) {
               for (int i3 = -2; i3 <= 6; i3++) {
                  var4x.setBlockAndUpdate(pos2.offset(i2, -1, i3), Blocks.STONE.defaultBlockState());

                  for (int i4 = 0; i4 <= 2; i4++) {
                     var4x.setBlockAndUpdate(pos2.offset(i2, i4, i3), Blocks.AIR.defaultBlockState());
                  }
               }
            }

            var4x.setBlockAndUpdate(stairsPos, Blocks.OAK_STAIRS.defaultBlockState());
            var3x.getCommands().getDispatcher().register((LiteralArgumentBuilder)Commands.literal("sit").executes(commandContext -> {
               ServerPlayer player2 = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
               sitCount.incrementAndGet();
               sitPos = player2.blockPosition();
               ArmorStand var2x = new ArmorStand(player2.level(), player2.getX(), player2.getY() - 0.3, player2.getZ());
               var2x.setInvisible(true);
               var2x.setNoGravity(true);
               player2.level().addFreshEntity(var2x);
               player2.startRiding(var2x, true, true);
               return 1;
            }));
            ServerPlayer player4 = var3x.getPlayerList().getPlayerByName(player3.getName().getString());
            var3x.getPlayerList().sendPlayerPermissionLevel(player4);
         });
      }

      if (i == 30) {
         sitController = new MinerWalker();
         sitController.onSit(() -> arg.getConnection().sendCommand("sit"));
         sitController.park(MineBounds.empty(stairsPos), stairsPos, true);
         System.out
            .println(
               "sit test: stairs at "
                  + stairsPos.toShortString()
                  + ", player at "
                  + player3.blockPosition().toShortString()
            );
      }

      if (sitController != null && riddenTick < 0) {
         gwy.newTick();
         gwy.use(AimModel.profile1());
         gwy.tune(1.0, 1.0, 1.0);
         gwy.cap(0.0);
         gwz.cap(110.0);
         sitController.configure(gwz, false, false);
         sitController.startTick(arg, player3);
         sitController.endTick(arg, player3, gwy);
         if (i % 10 == 0) {
            System.out
               .println(
                  "sit test t="
                     + i
                     + " pos="
                     + player3.blockPosition().toShortString()
                     + " parked="
                     + sitController.parked()
                     + " vehicle="
                     + player3.isPassenger()
                     + " sits="
                     + sitCount.get()
               );
         }

         if (player3.isPassenger()) {
            riddenTick = i;
            sitController.stop(arg);
         }
      }

      if ((riddenTick <= 0 || i != riddenTick + 10) && i <= 530) {
         return false;
      } else {
         boolean flag = riddenTick > 0 && sitCount.get() >= 1 && sitPos != null && (sitPos.equals(stairsPos) || sitPos.equals(stairsPos.above()));
         System.out
            .println(
               "sit test: /sit sent "
                  + sitCount.get()
                  + "x, stood at "
                  + (sitPos == null ? "-" : sitPos.toShortString())
                  + " (stairs "
                  + stairsPos.toShortString()
                  + ")"
            );
         System.out.println("sit test " + (flag ? "PASS" : "FAIL"));
         if (sitController != null) {
            sitController.stop(arg);
         }

         return true;
      }
   }
}
