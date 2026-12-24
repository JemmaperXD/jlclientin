package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.render.MotionBlur;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.EndMain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;

public final class MotionBlurSelfTest {
   private static float minTurn;
   private static float maxTurn;
   private static double turnSum;
   private static int turnSamples;
   private static int shotCount;
   private static boolean hookRegistered;
   private static boolean measuring;
   private static float startYaw;
   private static float startPitch;
   private static float yawStep;
   private static float pitchStep;
   private static long startNanos;
   private static final float gil = 0.15F;
   private static final StringBuilder csv = new StringBuilder();

   private MotionBlurSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("MotionBlur");
      LocalPlayer player = arg.player;
      if (!hookRegistered) {
         hookRegistered = true;
         WorldRenderEvents.END_MAIN.register((EndMain)worldRenderContext -> onFrame(Minecraft.getInstance()));
      }

      switch (i) {
         case 1:
            sendCommand(arg, "gamemode creative");
            sendCommand(arg, "time set 6000");
            sendCommand(arg, "weather clear");
            sendCommand(arg, "tp @s 0 ~ 0");
            sendCommand(
               arg,
               "item replace entity @s weapon.mainhand with minecraft:diamond_sword"
            );
            break;
         case 3:
            sendCommand(arg, "fill -30 ~ -30 30 ~8 30 minecraft:air");
            break;
         case 4:
            sendCommand(arg, "fill -30 ~-1 -30 30 ~-1 30 minecraft:grass_block");
            break;
         case 5:
            for (int i3 = -14; i3 <= 14; i3++) {
               String text2 = (i3 & 1) == 0 ? "black_concrete" : "white_concrete";
               sendCommand(
                  arg,
                  "fill 12 ~ " + i3 + " 12 ~7 " + i3 + " minecraft:" + text2
               );
            }
            break;
         case 6:
            for (int i2 = 0; i2 <= 7; i2++) {
               String text = (i2 & 1) == 0 ? "orange_concrete" : "blue_concrete";
               sendCommand(
                  arg,
                  "fill -10 ~"
                     + i2
                     + " -12 10 ~"
                     + i2
                     + " -12 minecraft:"
                     + text
               );
            }
            break;
         case 7:
            sendCommand(arg, "fill 6 ~ 6 6 ~5 6 minecraft:quartz_pillar");
            sendCommand(arg, "fill -6 ~ 7 -6 ~4 7 minecraft:gold_block");
            sendCommand(arg, "fill 7 ~ -5 7 ~3 -5 minecraft:red_concrete");
            sendCommand(arg, "fill -8 ~ -4 -8 ~6 -4 minecraft:oak_log");
            break;
         case 40:
            module.setEnabled(true);
            MotionBlurRenderer.timing(true);
            setLook(player, -90.0F, 0.0F);
            break;
         case 60:
            MotionBlurRenderer.gpuMillis();
            screenshot(arg, "still");
            break;
         case 62:
            MotionBlurRenderer.gpuMillis();
            break;
         case 65:
            System.out
               .println("motion still gpu " + format(MotionBlurRenderer.gpuMillis()) + " ms (pass skipped)");
      }

      measureTurn(arg, i, 70, 110, 6.0F, 0.0F, "turn-120");
      measureTurn(arg, i, 120, 160, 12.0F, 0.0F, "turn-240");
      measureTurn(arg, i, 170, 205, 36.0F, 0.0F, "flick-720");
      if (i == 215) {
         ((NumberSetting)findSetting(module, "Сила")).set(1.0);
      }

      measureTurn(arg, i, 220, 260, 12.0F, 0.0F, "turn-240-strong");
      if (i == 265) {
         ((NumberSetting)findSetting(module, "Сила")).set(0.5);
         setLook(player, 180.0F, -40.0F);
      }

      measureTurn(arg, i, 270, 286, 0.0F, 5.0F, "pitch-100");
      if (i == 295) {
         sendCommand(arg, "tp @s -12 ~ 0");
         setLook(player, -90.0F, 8.0F);
      }

      if (i == 300) {
         arg.options.keyUp.setDown(true);
         arg.options.keySprint.setDown(true);
         MotionBlurRenderer.gpuMillis();
      }

      if (i == 330) {
         System.out
            .println(
               "motion walk gpu "
                  + format(MotionBlurRenderer.gpuMillis())
                  + " ms, speed "
                  + format(player.getDeltaMovement().horizontalDistance() * 20.0)
                  + " b/s"
            );
         screenshot(arg, "walk");
      }

      if (i == 332) {
         arg.options.keyUp.setDown(false);
         arg.options.keySprint.setDown(false);
         sendCommand(arg, "tp @s 0 ~ 0");
      }

      if (i == 338) {
         ((EnumSetting)findSetting(module, "Качество")).set("Ультра");
      }

      measureTurn(arg, i, 340, 370, 12.0F, 0.0F, "ultra-240");
      if (i == 375) {
         ((EnumSetting)findSetting(module, "Качество")).set("Низкое");
      }

      measureTurn(arg, i, 378, 408, 12.0F, 0.0F, "low-240");
      if (i == 412) {
         ((EnumSetting)findSetting(module, "Качество")).set("Высокое");
         module.setEnabled(false);
      }

      measureTurn(arg, i, 415, 445, 12.0F, 0.0F, "off-240");
      if (i == 450) {
         MotionBlurRenderer.timing(false);
         return true;
      } else {
         return false;
      }
   }

   private static void measureTurn(Minecraft arg, int i, int j, int k, float f, float g, String string) {
      LocalPlayer player = arg.player;
      if (i == j) {
         startYaw = f == 0.0F ? player.getYRot() : -90.0F - f * (k - j);
         startPitch = g == 0.0F ? 0.0F : player.getXRot();
         yawStep = f * 20.0F;
         pitchStep = g * 20.0F;
         startNanos = System.nanoTime();
         setLook(player, startYaw, startPitch);
         minTurn = Float.MAX_VALUE;
         maxTurn = 0.0F;
         turnSum = 0.0;
         turnSamples = 0;
         MotionBlurRenderer.gpuMillis();
         csv.setLength(0);
         measuring = true;
      } else if (i > j && i <= k) {
         if (i > j + 12) {
            float f2 = MotionBlur.turnSpeed();
            minTurn = Math.min(minTurn, f2);
            maxTurn = Math.max(maxTurn, f2);
            turnSum += f2;
            turnSamples++;
         }

         if (i == k) {
            System.out
               .println(
                  "motion "
                     + string
                     + " gpu "
                     + format(MotionBlurRenderer.gpuMillis())
                     + " ms, blur speed "
                     + format(minTurn)
                     + ".."
                     + format(maxTurn)
                     + " avg "
                     + format(turnSum / Math.max(1, turnSamples))
                     + " deg/s (camera "
                     + format(Math.hypot(f, g) * 20.0)
                     + ")"
               );
            screenshot(arg, string);
            measuring = false;

            try {
               Files.writeString(arg.gameDirectory.toPath().resolve("jldlc-motion-" + string + ".csv"), csv);
            } catch (IOException iOException) {
               System.out.println("motion csv failed: " + iOException);
            }
         }
      }
   }

   private static void onFrame(Minecraft arg) {
      if (measuring && arg.player != null) {
         Camera camera = arg.gameRenderer.getMainCamera();
         long l = System.nanoTime();
         csv.append(l)
            .append(',')
            .append(camera.yRot())
            .append(',')
            .append(camera.xRot())
            .append(',')
            .append(MotionBlur.turnSpeed())
            .append('\n');
         float f = (float)(l - startNanos) / 1.0E9F;
         float f2 = startYaw + (float)Math.floor(yawStep * f / 0.15F) * 0.15F;
         float f3 = startPitch + (float)Math.floor(pitchStep * f / 0.15F) * 0.15F;
         setLook(arg.player, f2, f3);
      }
   }

   private static void setLook(LocalPlayer arg, float f, float g) {
      arg.setYRot(f);
      arg.setXRot(g);
      arg.yRotO = f;
      arg.xRotO = g;
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting2 : module.getSettings()) {
         if (setting2.getName().equals(string)) {
            return setting2;
         }
      }

      throw new IllegalStateException("no setting " + string);
   }

   private static void screenshot(Minecraft arg, String string) {
      shotCount++;
      String text = "jldlc-motion-" + shotCount + "-" + string + ".png";
      System.out
         .println("motion shot " + text + " @ " + arg.getFps() + " fps");
      Screenshot.grab(arg.gameDirectory, text, arg.getMainRenderTarget(), 1, argx -> System.out.println("" + argx.getString()));
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static String format(double d) {
      return String.format(Locale.ROOT, "%.2f", d);
   }
}
