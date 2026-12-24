package jldlc.internal;

import jldlc.gui.screens.MainMenuScreen;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;

public final class JldlcMenuSelfTest {
   private static int step;
   private static int ticks;
   private static MainMenuScreen menuScreen;

   private JldlcMenuSelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && "jldlcmenu".equals(System.getenv("JLDLC_SELFTEST_SCENE"))) {
         ClientTickEvents.END_CLIENT_TICK.register(JldlcMenuSelfTest::onClientTick);
      }
   }

   private static void onClientTick(Minecraft arg) {
      ticks++;

      try {
         if (menuScreen == null) {
            if (arg.getOverlay() == null && arg.screen instanceof AccessibilityOnboardingScreen) {
               arg.options.onboardAccessibility = false;
               arg.setScreen(new TitleScreen());
            }

            if (arg.getOverlay() == null && arg.screen instanceof MainMenuScreen mainMenuScreen && ticks > 60) {
               menuScreen = mainMenuScreen;
               ticks = 0;
            }

            return;
         }

         if (ticks % 50 != 0) {
            return;
         }

         switch (step++) {
            case 0:
               pickBackground("video:jl-dark");
               MenuStyleSettings.POSITION.set("Left");
               MenuStyleSettings.BUTTONS.set("Glass");
               break;
            case 1:
               screenshot(arg, "jldlcmenu-black-left");
               break;
            case 2:
               MenuStyleSettings.POSITION.set("Center");
               break;
            case 3:
               screenshot(arg, "jldlcmenu-black-center");
               break;
            case 4:
               MenuStyleSettings.POSITION.set("Right");
               break;
            case 5:
               screenshot(arg, "jldlcmenu-black-right");
               break;
            case 6:
               pickBackground("video:jl-light");
               MenuStyleSettings.POSITION.set("Left");
               break;
            case 7:
               screenshot(arg, "jldlcmenu-white-left");
               break;
            case 8:
               MenuStyleSettings.POSITION.set("Center");
               setMenuField("pickerOpen", true);
               break;
            case 9:
               screenshot(arg, "jldlcmenu-white-center");
               break;
            case 10:
               pickBackground("video:jl-dark");
               MenuStyleSettings.POSITION.set("Left");
               setMenuField("pickerOpen", true);
               break;
            case 11:
               screenshot(arg, "jldlcmenu-picker");
               break;
            case 12:
               setMenuField("pickerOpen", false);
               arg.reloadResourcePacks();
               ticks = 30;
               break;
            case 13:
               screenshot(arg, "jldlcmenu-reload");
               break;
            default:
               if (arg.getOverlay() != null) {
                  step--;
                  return;
               }

               MenuStyleSettings.reset();
               System.out.println("menu test PASS");
               arg.stop();
               ticks = Integer.MIN_VALUE;
         }
      } catch (Throwable throwable) {
         System.out.println("menu test FAIL: " + throwable);
         throwable.printStackTrace();
         arg.stop();
         ticks = Integer.MIN_VALUE;
      }
   }

   private static void pickBackground(String string) throws Exception {
      Method method = MainMenuScreen.class.getDeclaredMethod("pick", MenuBackground.class);
      method.setAccessible(true);
      method.invoke(menuScreen, MenuBackground.byKey(string));
   }

   private static void setMenuField(String string, Object object) throws Exception {
      Field field = MainMenuScreen.class.getDeclaredField(string);
      field.setAccessible(true);
      field.set(menuScreen, object);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out.println("menu test " + string);
      Screenshot.grab(arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {});
   }
}
