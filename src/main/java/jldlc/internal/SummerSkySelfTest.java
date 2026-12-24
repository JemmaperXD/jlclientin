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

public final class SummerSkySelfTest {
   private static final int haw = 560;
   private static final String SCENE_FILTER = System.getenv("JLDLC_SUMMERSKY");
   public static final String QUALITY = System.getenv()
      .getOrDefault("JLDLC_SUMMER_QUALITY", "Medium");
   private static final MenuSceneCue[] SHOTS = new MenuSceneCue[]{
      new MenuSceneCue(0, "noon-sky", 6000L, 20.0F, -35.0F, 2, true),
      new MenuSceneCue(60, "noon-sky-off", 6000L, 20.0F, -35.0F, 2, false),
      new MenuSceneCue(120, "noon-horizon", 6000L, 20.0F, -4.0F, 2, true),
      new MenuSceneCue(150, "noon-pan", 6000L, 0.0F, -25.0F, 2, true),
      new MenuSceneCue(180, "noon-up", 6000L, 110.0F, -80.0F, 2, true),
      new MenuSceneCue(240, "morning-sun", 1000L, -90.0F, -14.0F, 2, true),
      new MenuSceneCue(300, "morning-sun-off", 1000L, -90.0F, -14.0F, 2, false),
      new MenuSceneCue(360, "morning-side", 1000L, -20.0F, -4.0F, 2, true),
      new MenuSceneCue(420, "morning-trees", 600L, -90.0F, -6.0F, 2, true),
      new MenuSceneCue(480, "sunset", 12300L, 90.0F, -8.0F, 2, true),
      new MenuSceneCue(540, "sunset-off", 12300L, 90.0F, -8.0F, 2, false),
      new MenuSceneCue(600, "sunset-back", 12300L, -90.0F, -12.0F, 2, true),
      new MenuSceneCue(660, "golden-high", 11500L, 90.0F, -2.0F, 30, true),
      new MenuSceneCue(720, "shadows-high", 6000L, 30.0F, 50.0F, 60, true),
      new MenuSceneCue(780, "night", 18000L, 20.0F, -25.0F, 2, true),
      new MenuSceneCue(840, "above-clouds", 7000L, 20.0F, 25.0F, 260, true),
      new MenuSceneCue(900, "in-clouds", 6000L, 20.0F, 0.0F, 170, true),
      new MenuSceneCue(960, "rain", 6000L, 20.0F, -20.0F, 2, true, "rain"),
      new MenuSceneCue(1080, "perf-low", 6000L, 20.0F, -30.0F, 2, true, "clear", "Low"),
      new MenuSceneCue(
         1180,
         "perf-medium",
         6000L,
         20.0F,
         -30.0F,
         2,
         true,
         "clear",
         "Medium"
      ),
      new MenuSceneCue(1280, "perf-high", 6000L, 20.0F, -30.0F, 2, true, "clear", "High"),
      new MenuSceneCue(1380, "perf-off", 6000L, 20.0F, -30.0F, 2, false, "clear", "Medium")
   };
   private static final String[] CONFLICTING_MODULES = new String[]{
      "FullBright",
      "VolumetricFog",
      "Shaders",
      "ShaderSky",
      "MotionBlur"
   };
   private static boolean[] savedEnabled;
   private static volatile BlockPos forestPos;
   private static volatile boolean located;
   private static int startTick = -1;
   private static int heightOffset = 2;

   private SummerSkySelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("Weather");
      if (i == 1) {
         savedEnabled = new boolean[CONFLICTING_MODULES.length];

         for (int i3 = 0; i3 < CONFLICTING_MODULES.length; i3++) {
            Module module2 = Jldlc.getInstance().getModuleManager().getByName(CONFLICTING_MODULES[i3]);
            savedEnabled[i3] = module2 != null && module2.isEnabled();
            if (savedEnabled[i3]) {
               module2.setEnabled(false);
            }
         }

         arg.options.hideGui = true;
         arg.options.pauseOnLostFocus = false;
         arg.options.renderDistance().set(12);
         arg.options.fov().set(70);
         runCommand(arg, "gamemode creative");
         runCommand(arg, "gamerule doDaylightCycle false");
         runCommand(arg, "gamerule doWeatherCycle false");
         runCommand(arg, "weather clear");
         GLFW.glfwSetWindowSize(arg.getWindow().handle(), 1920, 1080);
         locateForest(arg);
         return false;
      } else if (i < 10) {
         return false;
      } else if (startTick < 0) {
         if (!located) {
            return false;
         } else if (forestPos == null) {
            System.out.println("summersky: no forest found");
            return true;
         } else {
            System.out.println("summersky at " + forestPos.toShortString());
            teleportTo(arg, 2);
            runCommand(arg, "time set 6000");
            ((EnumSetting)findSetting(module, "Season")).set("Summer");
            ((EnumSetting)findSetting(module, "Quality")).set(QUALITY);
            ((NumberSetting)findSetting(module, "Particles")).set(0.6);
            ((NumberSetting)findSetting(module, "Cumulus")).set(0.5);
            ((NumberSetting)findSetting(module, "Sun rays")).set(0.7);
            ((NumberSetting)findSetting(module, "Light shafts")).set(0.6);
            ((BoolSetting)findSetting(module, "Cloud shadows")).set(true);
            ((BoolSetting)findSetting(module, "Colour grade")).set(true);
            module.setEnabled(true);
            CloudRenderer.timing(true);
            startTick = i;
            return false;
         }
      } else {
         arg.player.getAbilities().flying = true;
         if (arg.screen != null) {
            arg.setScreen(null);
         }

         int i2 = i - startTick - 560;
         if (i2 == -40) {
            CloudRenderer.gpuMillis();
         }

         if (i2 == -1) {
            System.out.println("summersky gpu " + CloudRenderer.gpuMillis() + " ms");
         }

         for (MenuSceneCue haj2 : SHOTS) {
            if (SCENE_FILTER == null || haj2.sceneName.startsWith(SCENE_FILTER)) {
               if (i2 == haj2.atTick - 50) {
                  runCommand(arg, "time set " + haj2.dayTime);
                  runCommand(arg, "weather " + haj2.weatherKind);
                  if (haj2.liftBlocks != heightOffset) {
                     teleportTo(arg, haj2.liftBlocks);
                  }

                  module.setEnabled(haj2.enabled);
                  ((EnumSetting)findSetting(module, "Quality")).set(haj2.qualityLevel);
                  look(arg, haj2.yawDeg, haj2.pitchDeg);
               } else if (i2 == haj2.atTick - 20) {
                  CloudRenderer.gpuMillis();
                  look(arg, haj2.yawDeg, haj2.pitchDeg);
               } else if (haj2.sceneName.endsWith("pan") && i2 > haj2.atTick - 25 && i2 < haj2.atTick) {
                  look(arg, haj2.yawDeg + (i2 - (haj2.atTick - 25)) * 1.6F, haj2.pitchDeg);
               } else if (i2 == haj2.atTick - 2) {
                  look(arg, haj2.yawDeg, haj2.pitchDeg);
               } else if (i2 == haj2.atTick) {
                  System.out
                     .println(
                        "summersky " + haj2.sceneName + " gpu " + CloudRenderer.gpuMillis() + " ms"
                     );
                  snapshot(arg, "summersky-" + haj2.sceneName);
               }
            }
         }

         if (i2 > SHOTS[SHOTS.length - 1].atTick + 10) {
            CloudRenderer.timing(false);
            runCommand(arg, "weather clear");
            arg.options.hideGui = false;

            for (int i4 = 0; i4 < CONFLICTING_MODULES.length; i4++) {
               Module module3 = Jldlc.getInstance().getModuleManager().getByName(CONFLICTING_MODULES[i4]);
               if (module3 != null) {
                  module3.setEnabled(savedEnabled[i4]);
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static void teleportTo(Minecraft arg, int i) {
      heightOffset = i;
      BlockPos pos = forestPos;
      runCommand(
         arg,
         "tp @s " + pos.getX() + " " + (pos.getY() + i) + " " + pos.getZ()
      );
   }

   private static void locateForest(Minecraft arg) {
      forestPos = null;
      located = false;
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      BlockPos pos = arg.player.blockPosition();
      integratedServer.execute(() -> {
         try {
            ServerLevel var2x = integratedServer.overworld();
            Pair pair = var2x.findClosestBiome3d(argxx -> argxx.is(Biomes.FOREST), pos, 6400, 32, 64);
            if (pair != null) {
               BlockPos pos2 = (BlockPos)pair.getFirst();
               BlockPos pos3 = null;
               int i = -1;

               for (byte b = -64; b <= 64; b += 4) {
                  for (byte b2 = -64; b2 <= 64; b2 += 4) {
                     int i2 = pos2.getX() + b2;
                     int i3 = pos2.getZ() + b;
                     int i4 = siteScore(var2x, i2, i3);
                     if (i4 > i) {
                        i = i4;
                        pos3 = new BlockPos(i2, heightAt(var2x, Types.MOTION_BLOCKING, i2, i3), i3);
                     }
                  }
               }

               forestPos = pos3;
            }
         } catch (Throwable throwable) {
            System.out.println("summersky locate failed: " + throwable);
         }

         located = true;
      });
   }

   private static int heightAt(ServerLevel arg, Types arg2, int i, int j) {
      arg.getChunk(i >> 4, j >> 4);
      return arg.getHeight(arg2, i, j);
   }

   private static int siteScore(ServerLevel arg, int i, int j) {
      int i2 = 0;
      int i3 = 0;

      for (byte b = -12; b <= 12; b += 2) {
         for (byte b2 = -12; b2 <= 12; b2 += 2) {
            int i4 = heightAt(arg, Types.MOTION_BLOCKING, i + b2, j + b);
            int i5 = heightAt(arg, Types.MOTION_BLOCKING_NO_LEAVES, i + b2, j + b);
            boolean flag = Math.abs((int)b2) <= 4 && Math.abs((int)b) <= 4;
            if (i4 == i5) {
               if (flag) {
                  i2++;
               }
            } else if (!flag) {
               i3++;
            }
         }
      }

      return i2 == 25 ? 100 + Math.min(i3, 60) : i2;
   }

   private static void look(Minecraft arg, float f, float g) {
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

   private static void runCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out
         .println(
            "self test "
               + string
               + " @ "
               + arg.getFps()
               + " fps"
         );
      Screenshot.grab(
         arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> System.out.println("" + argx.getString())
      );
   }
}
