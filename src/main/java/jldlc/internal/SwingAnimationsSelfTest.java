package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class SwingAnimationsSelfTest {
   private static final String[] swingModes = new String[]{
      "Smooth",
      "Static",
      "Down",
      "Poke",
      "SelfBack",
      "Feast",
      "ToBack",
      "Block",
      "Akrien",
      "Break",
      "Pander",
      "Slant"
   };
   private static Entity ghost;

   private SwingAnimationsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      if (i == 1) {
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "time set 6000");
         sendCommand(arg, "weather clear");
         HudManager.TARGET.enabled.set(false);
      }

      if (i == 6) {
         setLook(arg, 0.0F, 6.0F);
         ghost = spawnGhost(arg, "Ghost", 3.0);
         module.getByName("ShowInvisible").setEnabled(true);
      }

      if (i == 16) {
         screenshot(arg, "swing-invisible-armour");
      }

      if (i == 18) {
         module.getByName("ShowInvisible").setEnabled(false);
         arg.level.removeEntity(ghost.getId(), RemovalReason.DISCARDED);
         arg.player.getInventory().setSelectedSlot(0);
         arg.player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
         module.getByName("SwingAnimations").setEnabled(true);
      }

      if (i == 22) {
         screenshot(arg, "swing-rest");
      }

      for (int i2 = 0; i2 < swingModes.length; i2++) {
         int i3 = 26 + i2 * 14;
         if (i == i3) {
            ((EnumSetting)findSetting(module.getByName("SwingAnimations"), "Mode")).set(swingModes[i2]);
         } else if (i == i3 + 2) {
            arg.player.swing(InteractionHand.MAIN_HAND);
         } else if (i == i3 + 5) {
            screenshot(arg, "swing-" + swingModes[i2].toLowerCase());
         }
      }

      int i4 = 26 + swingModes.length * 14 + 30;
      if (i == i4 - 28) {
         arg.player.getInventory().setItem(0, new ItemStack(Items.MACE));
      }

      if (i == i4 - 2) {
         screenshot(arg, "swing-mace-rest");
      }

      if (i == i4) {
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "effect give @s minecraft:resistance 30 10 true");
         sendCommand(arg, "tp @s ~ ~14 ~");
      }

      if (i == i4 + 22) {
         screenshot(arg, "swing-mace-charge");
      }

      if (i == i4 + 60) {
         sendCommand(arg, "gamemode creative");
         module.getByName("SwingAnimations").setEnabled(false);
         System.out.println("swing test done");
         return true;
      } else {
         return false;
      }
   }

   private static Entity spawnGhost(Minecraft arg, String string, double d) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player.position().add(0.0, 0.0, d);
      otherClientPlayer.snapTo(vec.x, arg.player.getY(), vec.z, 180.0F, 0.0F);
      otherClientPlayer.setYBodyRot(180.0F);
      otherClientPlayer.setYHeadRot(180.0F);
      otherClientPlayer.yBodyRotO = 180.0F;
      otherClientPlayer.yHeadRotO = 180.0F;
      otherClientPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
      otherClientPlayer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
      otherClientPlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
      otherClientPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
      otherClientPlayer.setInvisible(true);
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void setLook(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out.println("self test " + string);
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
