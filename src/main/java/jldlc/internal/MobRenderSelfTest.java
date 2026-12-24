package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import jldlc.cosmetic.PetFollowTest;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.render.MobESP;
import java.lang.reflect.Field;
import java.util.Locale;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class MobRenderSelfTest {
   private static final String[] MODULES = new String[]{
      "MobESP", "Nametags", "Arrows"
   };
   private static double originX;
   private static double originY;
   private static double originZ;

   private MobRenderSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      switch (i) {
         case 1:
            for (String text2 : MODULES) {
               setModuleEnabled(module, text2, false);
            }

            sendCommand(arg, "gamemode creative");
            sendCommand(arg, "time set 6000");
            sendCommand(arg, "weather clear");
            sendCommand(arg, "gamerule doMobSpawning false");
            originX = Math.floor(arg.player.getX()) + 0.5;
            originY = Math.floor(arg.player.getY());
            originZ = Math.floor(arg.player.getZ()) + 0.5;
            sendCommand(arg, formatCommand("tp @s %.1f %.1f %.1f 0 12", originX, originY, originZ));
            arg.options.hideGui = false;
            HudManager.TARGET.enabled.set(false);
            break;
         case 5:
            sendCommand(arg, formatCommand("fill %d %d %d %d %d %d minecraft:air", -8, 0, 2, 8, 4, 20));
            sendCommand(arg, formatCommand("fill %d %d %d %d %d %d minecraft:stone", -7, 0, 9, 7, 3, 9));

            for (int i2 = 0; i2 < 30; i2++) {
               int i3 = -6 + i2 % 10 * 4 / 3;
               int i4 = 11 + i2 / 10 * 2;
               sendCommand(
                  arg,
                  formatCommand(
                     "summon minecraft:villager %.1f %.1f %.1f {NoAI:1b,Rotation:[180f,0f]}",
                     originX + i3,
                     originY,
                     originZ + i4
                  )
               );
            }

            summonMob(arg, "magma_cube", -3.0, 5.0, "{NoAI:1b,Size:1}");
            summonMob(arg, "magma_cube", -1.5, 6.0, "{NoAI:1b,Size:0}");
            summonMob(arg, "iron_golem", 3.0, 6.0, "{NoAI:1b,Rotation:[180f,0f]}");
            summonMob(arg, "wolf", 1.5, 4.0, "{NoAI:1b,Rotation:[180f,0f]}");
            summonMob(arg, "cow", 0.0, 7.0, "{NoAI:1b,Rotation:[180f,0f]}");
            summonMob(
               arg,
               "villager",
               5.0,
               4.0,
               "{NoAI:1b,CustomName:'\"Bob\"',Rotation:[180f,0f]}"
            );
            break;
         case 60:
            setPlayerRotation(arg, 0.0F, 12.0F);
            screenshot(arg, "mob-plain");
            setModuleEnabled(module, "MobESP", true);
            break;
         case 80:
            screenshot(arg, "mob-esp-outline");
            System.out
               .println(
                  "mob test entity fx failed: "
                     + readStaticFlag("jldlc.internal.EntityFxRenderer", "failed")
                     + ", picked around: "
                     + pickedEntityCount(arg)
               );
            setEnumSetting(module.getByName("MobESP"), "Mode", "Box");
            break;
         case 100:
            screenshot(arg, "mob-esp-box");
            setEnumSetting(module.getByName("MobESP"), "Mode", "Outline");
            setBoolSetting(module.getByName("Nametags"), "Mobs", true);
            setModuleEnabled(module, "Nametags", true);
            break;
         case 120:
            screenshot(arg, "mob-tags");
            setBoolSetting(module.getByName("Arrows"), "Mobs", true);
            setModuleEnabled(module, "Arrows", true);
            setPlayerRotation(arg, 180.0F, 12.0F);
            break;
         case 140:
            setPlayerRotation(arg, 180.0F, 12.0F);
            screenshot(arg, "mob-arrows");
            break;
         case 141:
            for (String text : MODULES) {
               setModuleEnabled(module, text, false);
            }

            setBoolSetting(module.getByName("Nametags"), "Mobs", false);
            setBoolSetting(module.getByName("Arrows"), "Mobs", false);
            sendCommand(arg, "kill @e[type=!player]");
            sendCommand(arg, formatCommand("tp @s %.1f %.1f %.1f 0 0", originX, originY, originZ - 6.0));
            sendCommand(arg, formatCommand("fill %d %d %d %d %d %d minecraft:stone_slab", -3, 0, -1, 3, 0, 6));
            HudManager.TARGET.enabled.set(true);
            break;
         default:
            if (i > 141) {
               return petPhase(arg, i - 141);
            }
      }

      return false;
   }

   private static boolean petPhase(Minecraft arg, int i) {
      String text = PetFollowTest.step(arg, 0.05F);
      if (i < 120) {
         setPlayerRotation(arg, 0.0F, 0.0F);
      }

      switch (i) {
         case 20:
            arg.options.keyUp.setDown(true);
            break;
         case 60:
            arg.options.keyUp.setDown(false);
            break;
         case 100:
            System.out.println("mob test pet: turning in place");
      }

      if (i >= 100 && i < 140) {
         setPlayerRotation(arg, (i - 100) * 9.0F, 0.0F);
      }

      if (i == 1 || i == 19 || i % 10 == 0 && i <= 160) {
         System.out
            .println(
               "mob test pet t"
                  + i
                  + ": "
                  + text
                  + ", player y "
                  + String.format(Locale.ROOT, "%.2f", arg.player.getY())
            );
      }

      if (i >= 170) {
         System.out.println("mob test done");
         return true;
      } else {
         return false;
      }
   }

   private static int pickedEntityCount(Minecraft arg) {
      MobESP mobESP = MobESP.get();
      int i = 0;

      for (Entity entity : arg.level.entitiesForRendering()) {
         if (mobESP.picks(entity)) {
            i++;
         }
      }

      return i;
   }

   private static void summonMob(Minecraft arg, String string, double d, double e, String string2) {
      sendCommand(
         arg,
         formatCommand("summon minecraft:%s %.1f %.1f %.1f %s", string, originX + d, originY, originZ + e, string2)
      );
   }

   private static String formatCommand(String string, Object... objects) {
      Object[] objs = (Object[])objects.clone();
      if (string.startsWith("fill")) {
         int i = (int)Math.floor(originX);
         int i2 = (int)originY;
         int i3 = (int)Math.floor(originZ);

         for (int i4 = 0; i4 < objs.length; i4++) {
            int i5 = i4 % 3 == 0 ? i : (i4 % 3 == 1 ? i2 : i3);
            objs[i4] = i5 + (Integer)objs[i4];
         }
      }

      return String.format(Locale.ROOT, string, objs);
   }

   private static void setModuleEnabled(ModuleManager moduleManager, String string, boolean bl) {
      moduleManager.getByName(string).setEnabled(bl);
   }

   private static void setBoolSetting(Module module, String string, boolean bl) {
      ((BoolSetting)findSetting(module, string)).set(bl);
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

   private static boolean readStaticFlag(String string, String string2) {
      try {
         Field field = Class.forName(string).getDeclaredField(string2);
         field.setAccessible(true);
         return field.getBoolean(null);
      } catch (Exception exception) {
         return true;
      }
   }

   private static void setPlayerRotation(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
      arg.player.setYBodyRot(f);
      arg.player.yBodyRotO = f;
      arg.player.setYHeadRot(f);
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
