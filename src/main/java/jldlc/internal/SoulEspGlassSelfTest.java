package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.render.SoulESP;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity.RemovalReason;

public final class SoulEspGlassSelfTest {
   private static final int fxq = 40;
   private static final int fxr = 120;
   private static final int fxs = 200;
   private static final int fxt = 280;
   private static final int fxu = 360;
   private static RemotePlayer actor;
   private static int glassTicks;

   private SoulEspGlassSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      Module module2 = module.getByName("SoulESP");
      if (i == 1) {
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "time set 6000");
         sendCommand(arg, "weather clear");
         sendCommand(arg, "kill @e[type=minecraft:zombie]");
         sendCommand(arg, "fill ~-5 ~ ~8 ~5 ~5 ~8 minecraft:stone_bricks");
         sendCommand(arg, "fill ~-4 ~1 ~8 ~-3 ~3 ~8 minecraft:red_wool");
         sendCommand(arg, "fill ~3 ~1 ~8 ~4 ~3 ~8 minecraft:blue_wool");
         sendCommand(arg, "fill ~-1 ~2 ~8 ~1 ~2 ~8 minecraft:glowstone");
         arg.options.setCameraType(CameraType.FIRST_PERSON);
         HudManager.TARGET.enabled.set(false);
         setEnumSetting(module2, "Style", "Glass");
         setEnumSetting(module2, "Pieces", "Shards");
         ((BoolSetting)findSetting(module2, "Only my targets")).set(false);
         ((BoolSetting)findSetting(module2, "Mobs")).set(true);
         module2.setEnabled(true);
      }

      if (i == 20) {
         setLook(arg, 0.0F, 12.0F);
      }

      if (i >= 40 && i < 280) {
         setLook(arg, 0.0F, 12.0F);
      }

      if (i == 34) {
         actor = spawnDummy(arg, "Victim", 3.6);
      }

      if (i == 38 && actor != null) {
         actor.swing(InteractionHand.MAIN_HAND);
      }

      if (i == 40) {
         triggerSoul(actor, false);
      }

      shotAtOffsets(arg, i, 40, "kill", new int[]{4, 10, 18, 27, 33, 44});
      if (i == 62) {
         removeEntity(arg, actor);
      }

      if (i == 114) {
         actor = spawnDummy(arg, "Totem", 3.6);
      }

      if (i == 120) {
         triggerSoul(actor, true);
      }

      shotAtOffsets(arg, i, 120, "totem", new int[]{6, 18, 28, 40});
      if (i == 176) {
         removeEntity(arg, actor);
      }

      if (i == 192) {
         setEnumSetting(module2, "Pieces", "Cubes");
         actor = spawnDummy(arg, "Cubes", 3.6);
      }

      if (i == 200) {
         triggerSoul(actor, false);
      }

      shotAtOffsets(arg, i, 200, "cubes", new int[]{18, 27, 33, 44});
      if (i == 222) {
         removeEntity(arg, actor);
      }

      if (i == 270) {
         setEnumSetting(module2, "Pieces", "Shards");
         setLook(arg, 0.0F, 8.0F);
         sendCommand(
            arg,
            "summon minecraft:zombie ~ ~ ~4 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}"
         );
      }

      if (i == 280) {
         sendCommand(arg, "kill @e[type=minecraft:zombie]");
      }

      shotAtOffsets(arg, i, 280, "zombie", new int[]{8, 20, 28, 36});
      if (SoulESP.activeGlass() > 0) {
         glassTicks++;
      }

      if (i >= 360) {
         module2.setEnabled(false);
         setEnumSetting(module2, "Style", "Angel");
         sendCommand(arg, "fill ~-5 ~ ~8 ~5 ~5 ~8 minecraft:air");
         HudManager.TARGET.enabled.set(true);
         System.out
            .println(
               "glass test "
                  + (glassTicks > 100 ? "PASS" : "FAIL")
                  + " (glass seen "
                  + glassTicks
                  + " ticks)"
            );
         return true;
      } else {
         return false;
      }
   }

   private static void shotAtOffsets(Minecraft arg, int i, int j, String string, int[] is) {
      for (int i2 : is) {
         if (i == j + i2) {
            screenshot(arg, "glass-" + string + "-" + String.format("%02d", i2));
         }
      }
   }

   private static void triggerSoul(RemotePlayer arg, boolean bl) {
      if (arg != null) {
         SoulESP.onAttack(arg);
         SoulESP.trigger(arg, bl);
         if (!bl) {
            arg.setHealth(0.0F);
         }
      }
   }

   private static RemotePlayer spawnDummy(Minecraft arg, String string, double d) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player.position().add(0.0, 0.0, d);
      otherClientPlayer.snapTo(vec.x, arg.player.getY(), vec.z, 160.0F, 0.0F);
      otherClientPlayer.setYBodyRot(160.0F);
      otherClientPlayer.setYHeadRot(170.0F);
      otherClientPlayer.yBodyRotO = 160.0F;
      otherClientPlayer.yHeadRotO = 170.0F;
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
      otherClientPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static void removeEntity(Minecraft arg, Entity arg2) {
      if (arg2 != null && arg.level.getEntity(arg2.getId()) != null) {
         arg.level.removeEntity(arg2.getId(), RemovalReason.DISCARDED);
      }
   }

   private static void setEnumSetting(Module module, String string, String string2) {
      ((EnumSetting)findSetting(module, string)).set(string2);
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
      System.out.println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
