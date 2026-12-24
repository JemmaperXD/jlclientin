package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class WinterPlantsSelfTest {
   private static String pendingLabel;
   private static int snapTick = -1;

   private WinterPlantsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
      if (i == snapTick) {
         snap(arg, "winterplants-" + pendingLabel);
      }

      switch (i) {
         case 1:
            command(arg, "gamemode creative");
            command(arg, "time set 2500");
            command(arg, "weather clear");
            command(arg, "gamerule doDaylightCycle false");
            command(arg, "tp @s 0 ~ 0");
            break;
         case 3:
            command(arg, "fill -12 ~ -4 12 ~8 16 minecraft:air");
            break;
         case 4:
            command(arg, "fill -12 ~-1 -4 12 ~-1 16 minecraft:grass_block");
            break;
         case 5:
            command(arg, "fill -5 ~ 3 -1 ~ 7 minecraft:short_grass");
            break;
         case 6:
            command(arg, "setblock 1 ~ 4 minecraft:poppy");
            command(arg, "setblock 2 ~ 5 minecraft:dandelion");
            command(arg, "setblock 1 ~ 6 minecraft:cornflower");
            command(arg, "setblock 3 ~ 3 minecraft:fern");
            command(arg, "setblock 0 ~ 9 minecraft:birch_sapling");
            break;
         case 7:
            command(arg, "setblock 2 ~ 7 minecraft:tall_grass[half=lower]");
            command(arg, "setblock 2 ~1 7 minecraft:tall_grass[half=upper]");
            break;
         case 8:
            command(arg, "fill 6 ~-1 8 6 ~-1 10 minecraft:water");
            command(arg, "fill 5 ~ 8 5 ~2 10 minecraft:sugar_cane");
            break;
         case 9:
            command(arg, "fill -8 ~ 8 -6 ~1 10 minecraft:oak_leaves[persistent=true]");
            break;
         case 10:
            command(arg, "fill 8 ~ 4 10 ~2 6 minecraft:spruce_leaves[persistent=true]");
            break;
         case 11:
            command(
               arg,
               "fill -8 ~ 2 -6 ~1 4 minecraft:birch_leaves[persistent=true]"
            );
            break;
         case 12:
            command(arg, "fill -3 ~ 12 -3 ~3 12 minecraft:oak_log");
            break;
         case 13:
            command(
               arg,
               "fill -5 ~3 10 -1 ~4 14 minecraft:oak_leaves[persistent=true] keep"
            );
            break;
         case 30:
            aimAndSnap(arg, 0.0F, 28.0F, "vanilla-day", i);
            break;
         case 40:
            ((EnumSetting)setting(module, "Season")).set("Winter");
            ((NumberSetting)setting(module, "Particles")).set(0.25);
            module.setEnabled(true);
            WeatherRenderer.timing(true);
            break;
         case 60:
            WeatherRenderer.gpuMillis();
            break;
         case 70:
            System.out.println("winterplants gpu day " + WeatherRenderer.gpuMillis() + " ms");
            aimAndSnap(arg, 0.0F, 28.0F, "day", i);
            break;
         case 85:
            command(arg, "tp @s 0 ~ 2");
            aimAndSnap(arg, 0.0F, 42.0F, "day-close", i);
            break;
         case 105:
            aimAndSnap(arg, 45.0F, 18.0F, "day-leaves", i);
            break;
         case 120:
            aimAndSnap(arg, -35.0F, 4.0F, "day-cane", i);
            break;
         case 135:
            aimAndSnap(arg, 20.0F, -5.0F, "day-tree", i);
            break;
         case 150:
            aimAndSnap(arg, -78.0F, 8.0F, "day-spruce", i);
            break;
         case 165:
            aimAndSnap(arg, 92.0F, 14.0F, "day-birch", i);
            break;
         case 180:
            command(arg, "time set 18000");
            command(
               arg,
               "summon minecraft:zombie 0 ~ 6 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}"
            );
            command(
               arg,
               "summon minecraft:creeper 2 ~ 8 {NoAI:1b,PersistenceRequired:1b,Rotation:[200f,0f]}"
            );
            command(
               arg,
               "summon minecraft:pig -2 ~ 7 {NoAI:1b,PersistenceRequired:1b,Rotation:[150f,0f]}"
            );
            break;
         case 190:
            WeatherRenderer.gpuMillis();
            break;
         case 200:
            System.out.println("winterplants gpu night " + WeatherRenderer.gpuMillis() + " ms");
            aimAndSnap(arg, 0.0F, 20.0F, "night-mobs", i);
            break;
         case 215:
            command(arg, "tp @s 0 ~ 3.5");
            aimAndSnap(arg, 0.0F, 12.0F, "night-zombie", i);
            break;
         case 230:
            aimAndSnap(arg, 60.0F, 14.0F, "night-leaves", i);
            break;
         case 245:
            aimAndSnap(arg, 22.0F, -5.0F, "night-tree", i);
            break;
         case 260:
            command(arg, "time set 2500");
            aimAndSnap(arg, 0.0F, 12.0F, "day-zombie", i);
            break;
         case 262:
            WeatherRenderer.gpuMillis();
            break;
         case 274:
            System.out.println("winterplants gpu day2 " + WeatherRenderer.gpuMillis() + " ms");
            break;
         case 275:
            module.setEnabled(false);
            aimAndSnap(arg, 0.0F, 12.0F, "day-zombie-off", i);
            break;
         case 290:
            WeatherRenderer.timing(false);
            command(arg, "gamerule doDaylightCycle true");
            return true;
      }

      return false;
   }

   private static void aimAndSnap(Minecraft arg, float f, float g, String string, int i) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
      pendingLabel = string;
      snapTick = i + 10;
   }

   private static Setting setting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snap(Minecraft arg, String string) {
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
