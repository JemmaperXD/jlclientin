package jldlc.internal;

import com.sun.management.OperatingSystemMXBean;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.MainMenuScreen;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import org.lwjgl.glfw.GLFW;

public final class VideoSelfTest {
   private static final float[] menuShotTimes = new float[]{0.4F, 1.2F, 1.45F, 2.5F, 4.0F, 5.9F, 6.6F, 8.0F};
   private static final float[] guiShotTimes = new float[]{1.0F, 1.6F, 3.0F};
   private static int step;
   private static long startTime;
   private static int subStep;
   private static int tickCount;
   private static MainMenuScreen menuScreen;
   private static MenuBackground originalSeason;
   private static String savedTab;
   private static int quietSecond = -1;
   private static long lastCpuNanos;
   private static long lastSampleNanos;

   private VideoSelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && "video".equals(System.getenv("JLDLC_SELFTEST_SCENE"))) {
         ClientTickEvents.END_CLIENT_TICK.register(VideoSelfTest::onTick);
      }
   }

   private static float elapsed() {
      return (float)(System.nanoTime() - startTime) / 1.0E9F;
   }

   private static void resetTimer() {
      startTime = System.nanoTime();
      subStep = 0;
   }

   private static void onTick(Minecraft arg) {
      tickCount++;

      try {
         runStep(arg);
      } catch (Throwable throwable) {
         System.out.println("video test FAIL: " + throwable);
         throwable.printStackTrace();
         step = 99;
         arg.stop();
      }
   }

   private static void runStep(Minecraft arg) throws Exception {
      switch (step) {
         case 0:
            if (arg.getOverlay() == null && arg.screen instanceof AccessibilityOnboardingScreen) {
               arg.options.onboardAccessibility = false;
               arg.setScreen(new TitleScreen());
            }

            if (arg.getOverlay() == null && arg.screen instanceof MainMenuScreen mainMenuScreen && tickCount > 60) {
               menuScreen = mainMenuScreen;
               originalSeason = MenuBackground.selected();
               pickSeason(MenuBackground.byKey("video:sparkle"));
               resetTimer();
               step = 1;
            }
            break;
         case 1:
            if (subStep < menuShotTimes.length && elapsed() >= menuShotTimes[subStep]) {
               capture(arg, "video-menu-" + subStep);
               subStep++;
            } else if (subStep == menuShotTimes.length && quietSeconds(arg, "menu", 9.0F, 4)) {
               resetTimer();
               step = 10;
            }
            break;
         case 2:
            if (arg.screen instanceof CreateWorldScreen createWorldScreen) {
               Method method = CreateWorldScreen.class.getDeclaredMethod("createLevel");
               method.setAccessible(true);
               method.invoke(createWorldScreen);
               tickCount = 0;
               step = 3;
            }
            break;
         case 3:
            if (arg.level != null && arg.player != null && arg.screen == null && tickCount > 500) {
               savedTab = WallpaperManager.selected();
               WallpaperManager.select("builtin:cats");
               arg.setScreen(new ClickGuiScreen());
               resetTimer();
               step = 30;
            }
            break;
         case 4:
            if (subStep < guiShotTimes.length && elapsed() >= guiShotTimes[subStep]) {
               capture(arg, "video-gui-" + subStep);
               subStep++;
            } else if (subStep == guiShotTimes.length && quietSeconds(arg, "gui video", 4.0F, 6)) {
               WallpaperManager.select("builtin:cats");
               resetTimer();
               step = 5;
            }
            break;
         case 5:
            if (subStep == 0 && elapsed() > 1.5F) {
               capture(arg, "video-gui-photo");
               subStep++;
            } else if (subStep == 1 && quietSeconds(arg, "gui photo", 2.0F, 4)) {
               WallpaperManager.select(savedTab);
               arg.setScreen(null);
               System.out.println("video test PASS");
               step = 99;
               arg.stop();
            }
         case 6:
         case 7:
         case 8:
         case 9:
         case 12:
         case 13:
         case 14:
         case 15:
         case 16:
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 22:
         case 23:
         case 24:
         case 25:
         case 26:
         case 27:
         case 28:
         case 29:
         default:
            break;
         case 10:
            String[] texts = new String[]{
               "video:cherry",
               "video:autumn-cats",
               "video:castle",
               "video:snow"
            };
            int i = subStep / 2;
            if (i >= texts.length) {
               float f = MenuFitScale.scale(menuScreen.width, menuScreen.height);
               int[] is = new int[1];
               int[] is2 = new int[1];
               GLFW.glfwGetWindowSize(arg.getWindow().handle(), is, is2);
               float f2 = (menuScreen.height * 0.5F + -13.1F * f) / menuScreen.height;
               GLFW.glfwSetCursorPos(arg.getWindow().handle(), 0.5F * is[0], f2 * is2[0]);
               resetTimer();
               step = 11;
            } else if (subStep % 2 == 0) {
               pickSeason(MenuBackground.byKey(texts[i]));
               subStep++;
            } else if (elapsed() > 3.0F * (i + 1)) {
               capture(arg, "video-menu-" + texts[i].substring(6));
               subStep++;
            }
            break;
         case 11:
            if (elapsed() > 1.0F) {
               capture(arg, "video-menu-hover");
               pickSeason(originalSeason);
               CreateWorldScreen.testWorld(arg, () -> arg.setScreen(new TitleScreen()));
               step = 2;
            }
            break;
         case 30:
            if (quietSeconds(arg, "gui photo before", 2.0F, 5)) {
               WallpaperManager.select("video:sparkle");
               resetTimer();
               step = 4;
            }
      }
   }

   private static boolean quietSeconds(Minecraft arg, String string, float f, int i) {
      int i2 = (int)Math.floor(elapsed() - f);
      if (i2 >= 0 && i2 != quietSecond) {
         quietSecond = i2;
         if (i2 > 0) {
            OperatingSystemMXBean operatingSystemMXBean = (OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();
            long l = operatingSystemMXBean.getProcessCpuTime();
            long l2 = System.nanoTime();
            if (lastCpuNanos > 0L) {
               System.out
                  .println(
                     "video test quiet "
                        + string
                        + " second "
                        + i2
                        + ": "
                        + arg.getFps()
                        + " fps, process cpu "
                        + Math.round((l - lastCpuNanos) * 1000.0 / (l2 - lastSampleNanos)) / 10.0
                        + "% of one core"
                  );
            }

            lastCpuNanos = l;
            lastSampleNanos = l2;
         }

         if (i2 >= i) {
            quietSecond = -1;
            lastCpuNanos = 0L;
            subStep++;
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void pickSeason(MenuBackground arg) throws Exception {
      Method method = MainMenuScreen.class.getDeclaredMethod("pick", MenuBackground.class);
      method.setAccessible(true);
      method.invoke(menuScreen, arg);
   }

   private static void capture(Minecraft arg, String string) {
      System.out
         .println(
            "video test "
               + string
               + " @ "
               + arg.getFps()
               + " fps"
         );
      Screenshot.grab(arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {});
   }
}
