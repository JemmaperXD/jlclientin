package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.modules.render.Nametags;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class NametagsSelfTest {
   private static final List<Entity> spawnedPlayers = new ArrayList<>();
   private static PlayerTeam friendTeam;

   private NametagsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Nametags nametags = Nametags.get();
      aimCamera(arg);
      switch (i) {
         case 1:
            nametags.setEnabled(true);
            nametags.background.set("Solid");
            nametags.items.set("Above");
            nametags.health.set("Text");
            nametags.size.set(2.0);
            nametags.shrink.set(0.0);
            Player player = spawnPlayer(arg, "erergetjhert", 4.0, 0.9);
            spawnPlayer(arg, "Enemy", 4.6, -1.4);
            Scoreboard scoreboard = arg.level.getScoreboard();
            friendTeam = scoreboard.addPlayerTeam("jldlctag");
            friendTeam.setPlayerSuffix(Component.literal(" Grim").withStyle(ChatFormatting.GREEN));
            scoreboard.addPlayerToTeam(player.getGameProfile().name(), friendTeam);
            FriendList.add("erergetjhert");
            break;
         case 30:
            snapshot(arg, "tag-friend-solid-x2");
            break;
         case 31:
            nametags.background.set("Glass");
            break;
         case 45:
            snapshot(arg, "tag-friend-glass-x2");
            break;
         case 46:
            nametags.background.set("Liquid");
            break;
         case 60:
            snapshot(arg, "tag-friend-liquid-x2");
            break;
         case 61:
            nametags.background.set("None");
            break;
         case 75:
            snapshot(arg, "tag-friend-none-x2");
            break;
         case 76:
            nametags.background.set("Solid");
            nametags.items.set("Inline");
            nametags.size.set(1.0);
            break;
         case 90:
            snapshot(arg, "tag-friend-solid-x1");
            break;
         case 91:
            for (Entity entity : spawnedPlayers) {
               arg.level.removeEntity(entity.getId(), RemovalReason.DISCARDED);
            }

            spawnedPlayers.clear();
            arg.level.getScoreboard().removePlayerTeam(friendTeam);
            FriendList.remove("erergetjhert");
            nametags.background.set("Solid");
            nametags.items.set("Inline");
            nametags.size.set(1.0);
            nametags.shrink.set(0.7);
            MenuSettingsStore.save();
            return true;
      }

      return false;
   }

   private static void aimCamera(Minecraft arg) {
      arg.player.setYRot(0.0F);
      arg.player.setXRot(-4.0F);
      arg.player.yRotO = 0.0F;
      arg.player.xRotO = -4.0F;
   }

   private static Player spawnPlayer(Minecraft arg, String string, double d, double e) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player
         .position()
         .add(new Vec3(0.0, 0.0, 1.0).scale(d))
         .add(new Vec3(-1.0, 0.0, 0.0).scale(e));
      otherClientPlayer.snapTo(vec.x, arg.player.getY(), vec.z, 180.0F, 0.0F);
      otherClientPlayer.setYBodyRot(180.0F);
      otherClientPlayer.setYHeadRot(180.0F);
      otherClientPlayer.yBodyRotO = 180.0F;
      otherClientPlayer.yHeadRotO = 180.0F;
      otherClientPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
      otherClientPlayer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
      otherClientPlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
      otherClientPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
      otherClientPlayer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 64));
      otherClientPlayer.setHealth(15.0F);
      arg.level.addEntity(otherClientPlayer);
      spawnedPlayers.add(otherClientPlayer);
      return otherClientPlayer;
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out
         .println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> System.out.println("" + argx.getString())
      );
   }
}
