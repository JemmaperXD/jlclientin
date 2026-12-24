package jldlc.internal;

import jldlc.Jldlc;
import java.util.Locale;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.player.LocalPlayer;

public final class MaceWindChargeSelfTest {
   private static final int hgf = 20;
   private static final int hgg = 5;
   private static int failures;
   private static boolean maceSeen;

   private MaceWindChargeSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      LocalPlayer player = arg.player;
      if (i == 1) {
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "time set 6000");
         sendCommand(arg, "effect give @s minecraft:resistance 120 10 true");
      }

      if (i == 20) {
         setupInventory(arg, 20);
         Jldlc.getInstance().getModuleManager().getByName("AutoMace").setEnabled(true);
      }

      if (i == 30) {
         throwWindCharge(arg);
      }

      if (i > 30 && i < 110) {
         trace(player, "inventory", i);
      }

      if (i == 110) {
         Inventory playerInventory = player.getInventory();
         check(maceSeen, "inventory: the mace never came into the hand");
         check(
            playerInventory.getItem(20).is(Items.MACE),
            "inventory: the mace didn't go back to 20 (there: "
               + playerInventory.getItem(20)
               + ")"
         );
         check(
            playerInventory.getItem(0).is(Items.WIND_CHARGE),
            "inventory: slot 0 isn't the wind charge: " + playerInventory.getItem(0)
         );
         maceSeen = false;
         setupInventory(arg, 5);
      }

      if (i == 125) {
         throwWindCharge(arg);
      }

      if (i > 125 && i < 205) {
         trace(player, "hotbar", i);
      }

      if (i == 205) {
         Inventory playerInventory2 = player.getInventory();
         check(maceSeen, "hotbar: the mace never came into the hand");
         check(
            playerInventory2.getSelectedSlot() == 0,
            "hotbar: the slot didn't come back to 0: " + playerInventory2.getSelectedSlot()
         );
         check(playerInventory2.getItem(5).is(Items.MACE), "hotbar: the mace moved");
         Jldlc.getInstance().getModuleManager().getByName("AutoMace").setEnabled(false);
         System.out
            .println(
               "wind mace test "
                  + (
                     failures == 0
                        ? "PASS"
                        : "FAIL (" + failures + ")"
                  )
            );
         return true;
      } else {
         return false;
      }
   }

   private static void setupInventory(Minecraft arg, int i) {
      arg.getSingleplayerServer().execute(() -> {
         ServerPlayer player = arg.getSingleplayerServer().getPlayerList().getPlayerByName(arg.player.getName().getString());
         player.getInventory().clearContent();
         player.getInventory().setItem(0, new ItemStack(Items.WIND_CHARGE, 16));
         player.getInventory().setItem(1, new ItemStack(Items.DIAMOND_SWORD));
         player.getInventory().setItem(i, new ItemStack(Items.MACE));
      });
      arg.player.getInventory().setSelectedSlot(0);
   }

   private static void throwWindCharge(Minecraft arg) {
      arg.player.setXRot(89.0F);
      arg.player.xRotO = 89.0F;
      arg.gameMode.useItem(arg.player, InteractionHand.MAIN_HAND);
      arg.player.swing(InteractionHand.MAIN_HAND);
      System.out
         .println(
            "wind mace test: thrown, cooldown "
               + arg.player.getCooldowns().isOnCooldown(new ItemStack(Items.WIND_CHARGE))
         );
   }

   private static void trace(LocalPlayer arg, String string, int i) {
      boolean flag = arg.getMainHandItem().is(Items.MACE);
      maceSeen = maceSeen | (flag && !arg.onGround());
      if (i % 5 == 0) {
         System.out
            .println(
               "wind mace test "
                  + string
                  + " t="
                  + i
                  + " ground="
                  + arg.onGround()
                  + " y="
                  + String.format(Locale.ROOT, "%.2f", arg.getY())
                  + " held="
                  + arg.getInventory().getSelectedSlot()
                  + " hand="
                  + arg.getMainHandItem().getItem()
            );
      }
   }

   private static void check(boolean bl, String string) {
      if (!bl) {
         failures++;
         System.out.println("wind mace test check failed: " + string);
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
