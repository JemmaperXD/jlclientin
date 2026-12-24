package jldlc.internal;

import com.mojang.datafixers.util.Pair;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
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

public final class SnowSkySelfTest {
   private static final int gyg = 520;
   private static final String shotFilter = System.getenv("JLDLC_SNOWSKY");
   private static final SnowSkyCameraShot[] shots = new SnowSkyCameraShot[]{
      new SnowSkyCameraShot(0, "noon-horizon", 6000L, 20.0F, -6.0F, true),
      new SnowSkyCameraShot(50, "noon-horizon-off", 6000L, 20.0F, -6.0F, false),
      new SnowSkyCameraShot(100, "noon-sky", 6000L, 20.0F, -40.0F, true),
      new SnowSkyCameraShot(150, "noon-sky-off", 6000L, 20.0F, -40.0F, false),
      new SnowSkyCameraShot(200, "noon-ground", 6000L, 200.0F, 24.0F, true),
      new SnowSkyCameraShot(250, "noon-up", 6000L, 110.0F, -80.0F, true),
      new SnowSkyCameraShot(300, "sunset", 12600L, 90.0F, -8.0F, true),
      new SnowSkyCameraShot(350, "sunset-off", 12600L, 90.0F, -8.0F, false),
      new SnowSkyCameraShot(400, "sunset-back", 12600L, -90.0F, -8.0F, true),
      new SnowSkyCameraShot(450, "night", 18000L, 20.0F, -10.0F, true),
      new SnowSkyCameraShot(500, "night-off", 18000L, 20.0F, -10.0F, false),
      new SnowSkyCameraShot(550, "dawn", 23300L, -90.0F, -8.0F, true),
      new SnowSkyCameraShot(600, "shaders-noon", 6000L, 20.0F, -6.0F, true, "Shaders"),
      new SnowSkyCameraShot(650, "fog-sunset", 12600L, 90.0F, -8.0F, true, "VolumetricFog"),
      new SnowSkyCameraShot(700, "fog-noon", 6000L, 20.0F, -6.0F, true, "VolumetricFog")
   };
   private static final String[] modules = new String[]{
      "FullBright",
      "VolumetricFog",
      "Shaders",
      "ShaderSky",
      "MotionBlur"
   };
   private static boolean[] savedEnabled;
   private static volatile BlockPos biomePos;
   private static volatile boolean searchDone;
   private static int startTick = -1;

   private SnowSkySelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
      if (i == 1) {
         savedEnabled = new boolean[modules.length];

         for (int i3 = 0; i3 < modules.length; i3++) {
            Module module3 = Jldlc.getInstance().getModuleManager().getByName(modules[i3]);
            savedEnabled[i3] = module3 != null && module3.isEnabled();
            if (savedEnabled[i3]) {
               module3.setEnabled(false);
            }
         }

         arg.options.hideGui = true;
         arg.options.pauseOnLostFocus = false;
         arg.options.renderDistance().set(12);
         arg.options.fov().set(70);
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "gamerule doDaylightCycle false");
         sendCommand(arg, "gamerule doWeatherCycle false");
         sendCommand(arg, "weather clear");
         GLFW.glfwSetWindowSize(arg.getWindow().handle(), 1920, 1080);
         locateBiome(arg);
         return false;
      } else if (i < 10) {
         return false;
      } else if (startTick < 0) {
         if (!searchDone) {
            return false;
         } else {
            BlockPos pos = biomePos;
            if (pos == null) {
               System.out.println("snowsky: no snowy biome found");
               return true;
            } else {
               System.out.println("snowsky at " + pos.toShortString());
               sendCommand(
                  arg,
                  "tp @s "
                     + pos.getX()
                     + " "
                     + (pos.getY() + 7)
                     + " "
                     + pos.getZ()
               );
               sendCommand(arg, "time set 6000");
               ((EnumSetting)findSetting(module, "Season")).set("Winter");
               ((NumberSetting)findSetting(module, "Particles")).set(0.6);
               ((NumberSetting)findSetting(module, "Clouds")).set(0.9);
               ((NumberSetting)findSetting(module, "Cold")).set(0.7);
               ((BoolSetting)findSetting(module, "Colour grade")).set(true);
               module.setEnabled(true);
               WeatherRenderer.timing(true);
               startTick = i;
               return false;
            }
         }
      } else {
         arg.player.getAbilities().flying = true;
         if (arg.screen != null) {
            arg.setScreen(null);
         }

         int i2 = i - startTick - 520;
         if (i2 == -40) {
            WeatherRenderer.gpuMillis();
         }

         if (i2 == -1) {
            System.out.println("snowsky gpu " + WeatherRenderer.gpuMillis() + " ms");
         }

         for (SnowSkyCameraShot gxv2 : shots) {
            if (shotFilter == null || gxv2.name.startsWith(shotFilter)) {
               if (i2 != gxv2.at - 40) {
                  if (i2 == gxv2.at - 2) {
                     setLook(arg, gxv2.yaw, gxv2.pitch);
                  } else if (i2 == gxv2.at) {
                     screenshot(arg, "snowsky-" + gxv2.name);
                  }
               } else {
                  sendCommand(arg, "time set " + gxv2.time);
                  module.setEnabled(gxv2.on);

                  for (String text : modules) {
                     Module module2 = Jldlc.getInstance().getModuleManager().getByName(text);
                     if (module2 != null) {
                        module2.setEnabled(text.equals(gxv2.extra));
                     }
                  }

                  setLook(arg, gxv2.yaw, gxv2.pitch);
               }
            }
         }

         if (i2 > shots[shots.length - 1].at + 10) {
            WeatherRenderer.timing(false);
            arg.options.hideGui = false;

            for (int i4 = 0; i4 < modules.length; i4++) {
               Module module4 = Jldlc.getInstance().getModuleManager().getByName(modules[i4]);
               if (module4 != null) {
                  module4.setEnabled(savedEnabled[i4]);
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static void locateBiome(Minecraft arg) {
      biomePos = null;
      searchDone = false;
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      BlockPos pos = arg.player.blockPosition();
      integratedServer.execute(() -> {
         try {
            ServerLevel var2x = integratedServer.overworld();
            Pair pair = var2x.findClosestBiome3d(argxx -> argxx.is(Biomes.SNOWY_PLAINS), pos, 6400, 32, 64);
            if (pair != null) {
               BlockPos pos2 = (BlockPos)pair.getFirst();
               var2x.getChunkAt(pos2);
               int i = var2x.getHeight(Types.MOTION_BLOCKING, pos2.getX(), pos2.getZ());
               biomePos = new BlockPos(pos2.getX(), i, pos2.getZ());
            }
         } catch (Throwable throwable) {
            System.out.println("snowsky locate failed: " + throwable);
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
