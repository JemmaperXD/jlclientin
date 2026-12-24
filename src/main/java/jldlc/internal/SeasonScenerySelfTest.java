package jldlc.internal;

import com.mojang.datafixers.util.Pair;
import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.lwjgl.glfw.GLFW;

public final class SeasonScenerySelfTest {
   private static final SeasonScenePreset[] seasons = new SeasonScenePreset[]{
      new SeasonScenePreset(
         "winter",
         Biomes.GROVE,
         "Winter",
         "Sunset",
         23200L,
         22,
         12.0F
      ),
      new SeasonScenePreset(
         "spring",
         Biomes.CHERRY_GROVE,
         "Spring",
         "Clouds",
         2500L,
         24,
         18.0F
      ),
      new SeasonScenePreset(
         "summer", Biomes.SUNFLOWER_PLAINS, "Summer", "Sunset", 11900L, 14, 12.0F
      ),
      new SeasonScenePreset("autumn", Biomes.BIRCH_FOREST, "Autumn", "Sunset", 11400L, 12, 14.0F)
   };
   private static final float[] yaws = new float[]{0.0F, 45.0F, 90.0F, 135.0F, 180.0F, 225.0F, 270.0F, 315.0F};
   private static final int gtc = 760;
   private static final int gtd = 30;
   private static int seasonIndex = -1;
   private static int startTick;
   private static volatile BlockPos biomePos;
   private static volatile boolean searchDone;

   private SeasonScenerySelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      if (i == 1) {
         arg.options.hideGui = true;
         arg.options.renderDistance().set(14);
         arg.options.fov().set(80);
         sendCommand(arg, "gamemode spectator");
         sendCommand(arg, "gamerule doDaylightCycle false");
         sendCommand(arg, "gamerule doWeatherCycle false");
         sendCommand(arg, "weather clear");
         GLFW.glfwSetWindowSize(arg.getWindow().handle(), 2560, 1440);
         return false;
      } else if (i < 30) {
         return false;
      } else if (seasonIndex >= 0 && i - startTick <= 760 + 30 * (yaws.length + 1)) {
         SeasonScenePreset gsp2 = seasons[seasonIndex];
         int i2 = i - startTick;
         if (i2 == 1 && !searchDone) {
            startTick++;
            return false;
         } else {
            if (i2 == 2) {
               BlockPos pos = biomePos;
               if (pos == null) {
                  System.out.println("scenery: no " + gsp2.name + " biome found");
                  startTick = startTick - (760 + 30 * (yaws.length + 2));
                  return false;
               }

               System.out.println("scenery " + gsp2.name + " at " + pos.toShortString());
               sendCommand(
                  arg,
                  "tp @s "
                     + pos.getX()
                     + " "
                     + (pos.getY() + gsp2.lift)
                     + " "
                     + pos.getZ()
               );
               sendCommand(arg, "time set " + gsp2.time);
               Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
               ((EnumSetting)findSetting(module, "Season")).set(gsp2.season);
               ((NumberSetting)findSetting(module, "Particles")).set(0.0);
               module.setEnabled(true);
               Module module2 = Jldlc.getInstance().getModuleManager().getByName("ShaderSky");
               ((EnumSetting)findSetting(module2, "Sky")).set(gsp2.sky);
               module2.setEnabled(true);
               setLook(arg, yaws[0], gsp2.pitch);
            }

            String text = System.getenv("JLDLC_SCENERY_YAW");

            for (int i3 = 0; i3 < yaws.length; i3++) {
               if (text == null || text.equals(String.valueOf((int)yaws[i3]))) {
                  if (i2 == 760 + 30 * i3 - 12) {
                     setLook(arg, yaws[i3], gsp2.pitch);
                  } else if (i2 == 760 + 30 * i3) {
                     screenshot(arg, "scenery-" + gsp2.name + "-" + (int)yaws[i3]);
                  }
               }
            }

            return false;
         }
      } else {
         seasonIndex = nextSeason(seasonIndex);
         if (seasonIndex >= seasons.length) {
            arg.options.hideGui = false;
            return true;
         } else {
            startTick = i;
            locateBiome(arg, seasons[seasonIndex]);
            return false;
         }
      }
   }

   private static int nextSeason(int i) {
      String text = System.getenv("JLDLC_SCENERY");

      for (int i2 = i + 1; i2 < seasons.length; i2++) {
         if (text == null || text.contains(seasons[i2].name)) {
            return i2;
         }
      }

      return seasons.length;
   }

   private static void locateBiome(Minecraft arg, SeasonScenePreset arg2) {
      biomePos = null;
      searchDone = false;
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      BlockPos pos = arg.player.blockPosition();
      integratedServer.execute(() -> {
         try {
            ServerLevel var3x = integratedServer.overworld();
            Pair pair = var3x.findClosestBiome3d(arg2xx -> arg2xx.is(arg2.biome), pos, 6400, 32, 64);
            if (pair != null) {
               BlockPos pos2 = (BlockPos)pair.getFirst();
               var3x.getChunkAt(pos2);
               int i = var3x.getHeight(Types.MOTION_BLOCKING, pos2.getX(), pos2.getZ());
               biomePos = new BlockPos(pos2.getX(), i, pos2.getZ());
            }
         } catch (Throwable throwable) {
            System.out.println("scenery locate failed: " + throwable);
         }

         searchDone = true;
      });
   }

   private static void setLook(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out
         .println(
            "scenery "
               + string
               + " "
               + arg.getWindow().getWidth()
               + "x"
               + arg.getWindow().getHeight()
         );
      Screenshot.grab(
         arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {}
      );
   }
}
