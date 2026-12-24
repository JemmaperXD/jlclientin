package jldlc.internal;

import com.mojang.datafixers.util.Pair;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.render.Weather;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.lwjgl.glfw.GLFW;

public final class StormSelfTest {
   private static final int START_DELAY_TICKS = 520;
   private static final String FILTER_ENV = System.getenv("JLDLC_STORM");
   private static final StormCameraShot[] shots = new StormCameraShot[]{
      new StormCameraShot(0, "day-horizon", 6000L, 20.0F, -5.0F, true),
      new StormCameraShot(40, "day-horizon-off", 6000L, 20.0F, -5.0F, false),
      new StormCameraShot(80, "day-sky", 6000L, 20.0F, -45.0F, true),
      new StormCameraShot(120, "day-up", 6000L, 110.0F, -80.0F, true),
      new StormCameraShot(160, "day-ground", 6000L, 0.0F, 35.0F, true),
      new StormCameraShot(200, "day-wall", 6000L, -90.0F, 8.0F, true),
      new StormCameraShot(240, "day-path", 6000L, 180.0F, 30.0F, true),
      new StormCameraShot(280, "sunset", 12600L, 90.0F, -6.0F, true),
      new StormCameraShot(320, "sunset-off", 12600L, 90.0F, -6.0F, false),
      new StormCameraShot(360, "dusk-ground", 13000L, 0.0F, 30.0F, true),
      new StormCameraShot(400, "night", 18000L, 20.0F, -20.0F, true),
      new StormCameraShot(440, "night-ground", 18000L, 0.0F, 30.0F, true),
      new StormCameraShot(480, "night-bolt", 18000L, 30.0F, -8.0F, true, "bolt:900"),
      new StormCameraShot(520, "day-bolt", 6000L, 30.0F, -8.0F, true, "bolt:650"),
      new StormCameraShot(560, "night-flash", 18000L, 20.0F, -25.0F, true, "flash:600"),
      new StormCameraShot(600, "rain-close", 6000L, 60.0F, 0.0F, true),
      new StormCameraShot(700, "lens", 6000L, 20.0F, -50.0F, true, "hud"),
      new StormCameraShot(800, "perf-low", 6000L, 20.0F, -20.0F, true, "Low"),
      new StormCameraShot(880, "perf-medium", 6000L, 20.0F, -20.0F, true, "Medium"),
      new StormCameraShot(960, "perf-high", 6000L, 20.0F, -20.0F, true, "High"),
      new StormCameraShot(1140, "server-rain", 6000L, 20.0F, -5.0F, true, "rain"),
      new StormCameraShot(1190, "wall-far", 6000L, -140.0F, -4.0F, true),
      new StormCameraShot(1230, "wall-graze", 6000L, -45.0F, 4.0F, true),
      new StormCameraShot(1270, "wall-far-off", 6000L, -140.0F, -4.0F, false)
   };
   private static final String[] modulesToDisable = new String[]{
      "FullBright",
      "VolumetricFog",
      "Shaders",
      "ShaderSky",
      "MotionBlur"
   };
   private static boolean[] savedStates;
   private static volatile BlockPos stormSite;
   private static volatile boolean siteFound;
   private static int startedTick = -1;

   private StormSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
      if (i == 1) {
         savedStates = new boolean[modulesToDisable.length];

         for (int i4 = 0; i4 < modulesToDisable.length; i4++) {
            Module module2 = Jldlc.getInstance().getModuleManager().getByName(modulesToDisable[i4]);
            savedStates[i4] = module2 != null && module2.isEnabled();
            if (savedStates[i4]) {
               module2.setEnabled(false);
            }
         }

         arg.options.hideGui = true;
         arg.options.pauseOnLostFocus = false;
         arg.options.renderDistance().set(12);
         arg.options.fov().set(70);
         command(arg, "gamemode creative");
         command(arg, "gamerule doDaylightCycle false");
         command(arg, "gamerule doWeatherCycle false");
         command(arg, "weather clear");
         GLFW.glfwSetWindowSize(arg.getWindow().handle(), 1920, 1080);
         locatePlains(arg);
         return false;
      } else if (i < 10) {
         return false;
      } else if (startedTick < 0) {
         if (!siteFound) {
            return false;
         } else {
            BlockPos pos = stormSite;
            if (pos == null) {
               System.out.println("storm: no plains found");
               return true;
            } else {
               System.out.println("storm at " + pos.toShortString());
               command(
                  arg,
                  "tp @s "
                     + pos.getX()
                     + " "
                     + pos.getY()
                     + " "
                     + pos.getZ()
                     + " 0 0"
               );
               command(arg, "time set 6000");
               ((EnumSetting)findSetting(module, "Season")).set("Rain");
               ((NumberSetting)findSetting(module, "Rainfall")).set(0.7);
               ((NumberSetting)findSetting(module, "Lightning")).set(0.0);
               ((NumberSetting)findSetting(module, "Clouds")).set(0.9);
               ((NumberSetting)findSetting(module, "Gloom")).set(0.6);
               ((NumberSetting)findSetting(module, "Sounds"))
                  .set(
                     Double.parseDouble(System.getenv().getOrDefault("JLDLC_STORM_SOUND", "0.25"))
                  );
               ((BoolSetting)findSetting(module, "Colour grade")).set(true);
               ((BoolSetting)findSetting(module, "Lens drops")).set(true);
               ((EnumSetting)findSetting(module, "Quality")).set("High");
               module.setEnabled(true);
               startedTick = i;
               return false;
            }
         }
      } else {
         int i2 = i - startedTick - 520;
         if (i2 == -500) {
            command(arg, "fill ~-12 ~ ~-12 ~12 ~8 ~12 air");
            command(arg, "fill ~-12 ~-1 ~-12 ~12 ~-1 ~12 grass_block");
            command(arg, "fill ~-2 ~-1 ~3 ~2 ~-1 ~6 water");
            command(arg, "fill ~4 ~ ~-4 ~4 ~3 ~4 stone_bricks");
            command(arg, "fill ~-1 ~-1 ~-12 ~1 ~-1 ~-3 cobblestone");
            command(arg, "fill ~-6 ~ ~-6 ~-6 ~2 ~-6 oak_log");
            command(arg, "fill ~20 ~ ~-40 ~45 ~12 ~-38 stone_bricks");
            command(arg, "fill ~20 ~-1 ~-37 ~45 ~-1 ~-30 grass_block");
         }

         if (i2 == -480) {
            arg.player.getAbilities().flying = false;
         }

         if (arg.screen != null) {
            arg.setScreen(null);
         }

         if (i2 == -40) {
            StormRenderer.timing(true);
            StormRenderer.gpuMillis();
         }

         if (i2 == -1) {
            System.out.println("storm gpu " + StormRenderer.gpuReport());
         }

         for (StormCameraShot gzj2 : shots) {
            if (FILTER_ENV == null || gzj2.name.startsWith(FILTER_ENV)) {
               int i3 = gzj2.extra.equals("hud") ? 90 : (gzj2.extra.equals("rain") ? 130 : 36);
               if (i2 == gzj2.at - i3) {
                  command(arg, "time set " + gzj2.time);
                  module.setEnabled(gzj2.on);
                  arg.options.hideGui = !gzj2.extra.equals("hud");
                  if (gzj2.extra.equals("Low")
                     || gzj2.extra.equals("Medium")
                     || gzj2.extra.equals("High")) {
                     ((EnumSetting)findSetting(module, "Quality")).set(gzj2.extra);
                  }

                  setCameraAngles(arg, gzj2.yaw, gzj2.pitch);
                  if (gzj2.extra.equals("rain")) {
                     command(arg, "weather rain");
                  }
               } else if (i2 != gzj2.at - 30
                  || !gzj2.extra.equals("Low")
                     && !gzj2.extra.equals("Medium")
                     && !gzj2.extra.equals("High")) {
                  if (i2 != gzj2.at - 3 || !gzj2.extra.startsWith("bolt:") && !gzj2.extra.startsWith("flash:")) {
                     if (i2 == gzj2.at - 2) {
                        setCameraAngles(arg, gzj2.yaw, gzj2.pitch);
                     } else if (i2 == gzj2.at) {
                        if (gzj2.extra.equals("Low")
                           || gzj2.extra.equals("Medium")
                           || gzj2.extra.equals("High")) {
                           System.out
                              .println(
                                 "storm "
                                    + gzj2.name
                                    + " gpu "
                                    + StormRenderer.gpuReport()
                                    + " @ "
                                    + arg.getFps()
                                    + " fps"
                              );
                        }

                        grabScreenshot(arg, "storm-" + gzj2.name);
                        System.out.println("storm audio " + WeatherSoundEngine.report());
                     } else if (i2 == gzj2.at + 2 && gzj2.extra.equals("rain")) {
                        System.out
                           .println(
                              "storm server rain gradient "
                                 + arg.level.getRainLevel(1.0F)
                                 + " raining "
                                 + arg.level.isRaining()
                           );
                        command(arg, "weather clear");
                     } else if (i2 == gzj2.at + 4
                        && (gzj2.extra.startsWith("bolt:") || gzj2.extra.startsWith("flash:"))) {
                        ((Weather)module).testStrike(100000.0F, false, 0.0, 10.0);
                     }
                  } else {
                     float f = Float.parseFloat(gzj2.extra.substring(gzj2.extra.indexOf(58) + 1));
                     float f2 = gzj2.yaw * (float) (Math.PI / 180.0);
                     double d = Math.atan2(Math.cos(f2), -Math.sin(f2));
                     ((Weather)module).testStrike(f, gzj2.extra.startsWith("bolt:"), d, 0.03);
                  }
               } else {
                  StormRenderer.gpuMillis();
               }
            }
         }

         if (i2 > shots[shots.length - 1].at + 10) {
            StormRenderer.timing(false);
            arg.options.hideGui = false;

            for (int i5 = 0; i5 < modulesToDisable.length; i5++) {
               Module module3 = Jldlc.getInstance().getModuleManager().getByName(modulesToDisable[i5]);
               if (module3 != null) {
                  module3.setEnabled(savedStates[i5]);
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static void locatePlains(Minecraft arg) {
      stormSite = null;
      siteFound = false;
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      BlockPos pos = arg.player.blockPosition();
      integratedServer.execute(() -> {
         try {
            ServerLevel var2x = integratedServer.overworld();
            Pair pair = var2x.findClosestBiome3d(argxx -> argxx.is(Biomes.PLAINS), pos, 6400, 32, 64);
            if (pair != null) {
               BlockPos pos2 = (BlockPos)pair.getFirst();
               var2x.getChunkAt(pos2);
               int i = var2x.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, pos2.getX(), pos2.getZ());
               stormSite = new BlockPos(pos2.getX(), i, pos2.getZ());
            }
         } catch (Throwable throwable) {
            System.out.println("storm locate failed: " + throwable);
         }

         siteFound = true;
      });
   }

   private static void setCameraAngles(Minecraft arg, float f, float g) {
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

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void grabScreenshot(Minecraft arg, String string) {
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
