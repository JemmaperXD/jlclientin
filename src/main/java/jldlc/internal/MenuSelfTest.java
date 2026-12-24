package jldlc.internal;

import jldlc.gui.screens.AltManagerScreen;
import jldlc.gui.screens.MainMenuScreen;
import jldlc.gui.screens.WelcomeScreen;
import jldlc.splash.JldlcSplash;
import jldlc.splash.Splash;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import org.lwjgl.glfw.GLFW;

public final class MenuSelfTest {
   private static final float[] introShotTimes = new float[]{0.5F, 1.5F, 2.9F, 3.5F, 3.8F, 4.2F, 4.8F, 5.5F, 6.5F, 7.5F, 8.5F, 9.5F};
   private static int step;
   private static long startTime;
   private static int subStep;
   private static int tickCount;
   private static MainMenuScreen menuScreen;

   private MenuSelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && "menu".equals(System.getenv("JLDLC_SELFTEST_SCENE"))) {
         ClientTickEvents.END_CLIENT_TICK.register(MenuSelfTest::onTick);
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
         System.out.println("menu test FAIL: " + throwable);
         throwable.printStackTrace();
         step = 99;
         arg.stop();
      }
   }

   private static void runStep(Minecraft arg) throws Exception {
      switch (step) {
         case 0:
            if (tickCount % 100 == 0) {
               System.out
                  .println(
                     "menu test waiting: overlay "
                        + arg.getOverlay()
                        + ", screen "
                        + arg.screen
                  );
            }

            if (arg.getOverlay() == null && arg.screen instanceof AccessibilityOnboardingScreen) {
               arg.options.onboardAccessibility = false;
               arg.setScreen(new TitleScreen());
            }

            if (arg.getOverlay() == null && arg.screen instanceof MainMenuScreen && tickCount > 60) {
               Splash.preview(arg, 3.0F, true);
               resetTimer();
               step = 1;
            }
            break;
         case 1:
            if (subStep < introShotTimes.length && elapsed() >= introShotTimes[subStep]) {
               capture(arg, "menu-01-intro-" + subStep);
               subStep++;
            }

            if (arg.getOverlay() == null && arg.screen instanceof WelcomeScreen) {
               System.out.println("menu test intro over after " + elapsed() + " s");
               resetTimer();
               step = 2;
            } else if (elapsed() > 15.0F) {
               throw new IllegalStateException("intro still up: " + arg.getOverlay() + " " + arg.screen);
            }
            break;
         case 2:
            float f4 = elapsed();
            if (subStep == 0 && f4 > 0.25F) {
               capture(arg, "menu-02-welcome-in");
               subStep++;
            } else if (subStep == 1 && f4 > 1.2F) {
               moveCursor(arg, 0.37F, 0.5F);
               subStep++;
            } else if (subStep == 2 && f4 > 1.7F) {
               capture(arg, "menu-03-welcome-hover");
               subStep++;
            } else if (subStep == 3 && f4 > 1.8F) {
               invokeMethod(arg.screen, "pick", new Class[]{int.class}, 0);
               subStep++;
            } else if (subStep == 4 && f4 > 2.0F) {
               capture(arg, "menu-04-welcome-picked");
               subStep++;
            } else if (subStep == 5 && arg.screen instanceof MainMenuScreen mainMenuScreen) {
               menuScreen = mainMenuScreen;
               moveCursor(arg, 0.1F, 0.9F);
               resetTimer();
               step = 3;
            } else if (f4 > 8.0F) {
               throw new IllegalStateException("no menu after the pick: " + arg.screen);
            }
            break;
         case 3:
            float f3 = elapsed();
            float[] fs2 = new float[]{0.3F, 0.7F, 1.2F, 2.0F, 3.5F};
            if (subStep < fs2.length && f3 >= fs2[subStep]) {
               capture(arg, "menu-05-open-" + subStep);
               subStep++;
            } else if (subStep == fs2.length && f3 > 3.7F) {
               float f8 = MenuFitScale.scale(menuScreen.width, menuScreen.height);
               moveCursor(arg, 0.5F, (menuScreen.height * 0.5F + -13.1F * f8) / menuScreen.height);
               subStep++;
            } else if (subStep == fs2.length + 1 && f3 > 4.3F) {
               capture(arg, "menu-06-hover-single");
               float f7 = MenuFitScale.scale(menuScreen.width, menuScreen.height);
               moveCursor(arg, 1.0F - 49.5F * f7 / menuScreen.width, 22.5F * f7 / menuScreen.height);
               subStep++;
            } else if (subStep == fs2.length + 2 && f3 > 4.9F) {
               capture(arg, "menu-07-hover-bg");
               setField(menuScreen, "pickerOpen", true);
               subStep++;
            } else if (subStep == fs2.length + 3 && f3 > 5.6F) {
               capture(arg, "menu-08-picker");
               setField(menuScreen, "scrollTarget", 240.0F);
               subStep++;
            } else if (subStep == fs2.length + 4 && f3 > 6.6F) {
               capture(arg, "menu-08b-picker-walls");
               setField(menuScreen, "scrollTarget", 0.0F);
               resetTimer();
               step = 4;
            }
            break;
         case 4:
            MenuBackground[] kbs2 = new MenuBackground[]{
               MenuBackground.byKey("video:sparkle"),
               MenuBackground.byKey("video:castle"),
               MenuBackground.byKey("video:cherry"),
               MenuBackground.byKey("video:farm")
            };
            int i = subStep / 2;
            if (i >= kbs2.length) {
               setField(menuScreen, "pickerOpen", false);
               arg.setScreen(new OptionsScreen(menuScreen, arg.options));
               resetTimer();
               step = 5;
               return;
            }

            if (subStep % 2 == 0 && elapsed() > 0.2F) {
               invokeMethod(menuScreen, "pick", new Class[]{MenuBackground.class}, kbs2[(i + 1) % kbs2.length]);
               subStep++;
            } else if (subStep % 2 == 1 && elapsed() > 1.6F) {
               setField(menuScreen, "pickerOpen", false);
               capture(arg, "menu-09-season-" + kbs2[(i + 1) % kbs2.length].key.replace(':', '-'));
               subStep++;
               resetTimer();
               subStep = i * 2 + 2;
            }
            break;
         case 5:
            float f2 = elapsed();
            if (subStep == 0 && f2 > 0.15F) {
               capture(arg, "menu-10a-options-in");
               subStep++;
            } else if (subStep == 1 && f2 > 0.9F) {
               moveCursor(arg, 0.32999998F, 0.4F);
               subStep++;
            } else if (subStep == 2 && f2 > 1.5F) {
               capture(arg, "menu-10b-options");
               arg.setScreen(new JoinMultiplayerScreen(menuScreen));
               subStep++;
            } else if (subStep == 3 && f2 > 2.6F) {
               capture(arg, "menu-10c-multiplayer");
               arg.setScreen(new VideoSettingsScreen(menuScreen, arg, arg.options));
               subStep++;
            } else if (subStep == 4 && f2 > 3.6F) {
               capture(arg, "menu-10d-video");
               arg.setScreen(menuScreen);
               subStep++;
            } else if (subStep == 5 && f2 > 4.0F) {
               capture(arg, "menu-10-back");
               subStep++;
            } else if (subStep == 6 && f2 > 5.2F) {
               float f5 = MenuFitScale.scale(menuScreen.width, menuScreen.height);
               float f6 = (menuScreen.width / f5 - 138.0F) * 0.5F + 40.0F;
               float f9 = menuScreen.height / f5 * 0.5F - 25.6F + 64.0F + 12.5F;
               menuScreen.mouseClicked(new MouseButtonEvent(f6 * f5, f9 * f5, new MouseButtonInfo(0, 0)), false);
               resetTimer();
               step = 7;
            }
            break;
         case 6:
            float[] fs = new float[]{0.15F, 0.6F, 1.4F, 2.2F};
            if (subStep < fs.length && elapsed() >= fs[subStep]) {
               capture(arg, "menu-11-reload-" + subStep);
               subStep++;
            }

            if (subStep >= fs.length && !(arg.getOverlay() instanceof JldlcSplash)) {
               System.out.println("menu test PASS, reload gone after " + elapsed() + " s");
               step = 99;
               arg.stop();
            } else if (elapsed() > 12.0F) {
               throw new IllegalStateException("reload still up");
            }
            break;
         case 7:
            float f = elapsed();
            if (subStep == 0 && f > 0.08F) {
               capture(arg, "menu-12-alt-press");
               subStep++;
            } else if (subStep == 1 && f > 0.9F) {
               capture(arg, "menu-13-alt");
               subStep++;
            } else if (subStep == 2 && f > 1.1F) {
               if (arg.screen instanceof AltManagerScreen altManagerScreen) {
                  for (char ch : "JldlcTester".toCharArray()) {
                     altManagerScreen.charTyped(new CharacterEvent(ch, 0));
                  }

                  altManagerScreen.keyPressed(new KeyEvent(257, 0, 0));
               }

               subStep++;
            } else if (subStep == 3 && f > 1.8F) {
               capture(arg, "menu-14-alt-added");
               clickAltRow(arg, 60.0F);
               subStep++;
            } else if (subStep == 4 && f > 3.0F) {
               capture(arg, "menu-15-alt-login");
               clickAltRow(arg, 242.0F);
               subStep++;
            } else if (subStep == 5 && f > 3.3F) {
               capture(arg, "menu-16-alt-confirm");
               clickAltRow(arg, 242.0F);
               subStep++;
            } else if (subStep == 6 && f > 3.8F) {
               capture(arg, "menu-17-alt-removed");
               arg.setScreen(menuScreen);
               setField(menuScreen, "noticeOpen", false);
               subStep++;
            } else if (subStep == 7 && f > 5.0F) {
               Splash.preview(arg, 2.0F, false);
               resetTimer();
               step = 6;
            }
      }
   }

   private static void clickAltRow(Minecraft arg, float f) {
      if (arg.screen instanceof AltManagerScreen altManagerScreen) {
         float f4 = MenuFitScale.scale(altManagerScreen.width, altManagerScreen.height);
         float f2 = (altManagerScreen.width / f4 - 268.0F) * 0.5F;
         float f3 = (altManagerScreen.height / f4 - 218.0F) * 0.5F + 4.0F;
         altManagerScreen.mouseClicked(new MouseButtonEvent((f2 + f) * f4, (f3 + 52.0F + 14.0F) * f4, new MouseButtonInfo(0, 0)), false);
      }
   }

   private static void moveCursor(Minecraft arg, float f, float g) {
      int[] is = new int[1];
      int[] is2 = new int[1];
      GLFW.glfwGetWindowSize(arg.getWindow().handle(), is, is2);
      GLFW.glfwSetCursorPos(arg.getWindow().handle(), f * is[0], g * is2[0]);
   }

   private static void invokeMethod(Object object, String string, Class<?>[] classs, Object... objects) throws Exception {
      Method method = object.getClass().getDeclaredMethod(string, classs);
      method.setAccessible(true);
      method.invoke(object, objects);
   }

   private static void setField(Object object, String string, Object object2) throws Exception {
      Field field = object.getClass().getDeclaredField(string);
      field.setAccessible(true);
      field.set(object, object2);
   }

   private static void capture(Minecraft arg, String string) {
      System.out
         .println("menu test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {});
   }
}
