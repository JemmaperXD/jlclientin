package jldlc.internal;

import jldlc.gui.screens.MainMenuScreen;
import java.lang.reflect.Field;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;

public final class LookSelfTest {
   private static int sceneStep;
   private static int tickCounter;
   private static MainMenuScreen menu;

   private LookSelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && "look".equals(System.getenv("JLDLC_SELFTEST_SCENE"))) {
         ClientTickEvents.END_CLIENT_TICK.register(LookSelfTest::onTick);
      }
   }

   private static void onTick(Minecraft arg) {
      tickCounter++;

      try {
         if (menu == null) {
            if (arg.getOverlay() == null && arg.screen instanceof AccessibilityOnboardingScreen) {
               arg.options.onboardAccessibility = false;
               arg.setScreen(new TitleScreen());
            }

            if (arg.getOverlay() == null && arg.screen instanceof MainMenuScreen mainMenuScreen && tickCounter > 60) {
               menu = mainMenuScreen;
               tickCounter = 0;
            }

            return;
         }

         if (tickCounter % 40 != 0) {
            return;
         }

         switch (sceneStep++) {
            case 0:
               setField("pickerOpen", true);
               setField("scrollTarget", 10000.0F);
               break;
            case 1:
               grabShot(arg, "look-0-picker");
               break;
            case 2:
               setField("pickerOpen", false);
               MenuStyleSettings.POSITION.set("Left");
               MenuStyleSettings.BUTTONS.set("Outline");
               MenuStyleSettings.TITLE.set(false);
               MenuStyleSettings.BLUR.set(0.0);
               break;
            case 3:
               grabShot(arg, "look-1-left-outline-notitle");
               break;
            case 4:
               MenuStyleSettings.POSITION.set("Right");
               MenuStyleSettings.BUTTONS.set("Dark");
               MenuStyleSettings.TITLE.set(true);
               MenuStyleSettings.ROUND.set(0.3);
               MenuStyleSettings.DIM.set(0.3);
               break;
            case 5:
               grabShot(arg, "look-2-right-dark");
               break;
            case 6:
               MenuStyleSettings.POSITION.set("Center");
               MenuStyleSettings.BUTTONS.set("Light");
               MenuStyleSettings.ROUND.set(1.0);
               MenuStyleSettings.DIM.set(0.0);
               MenuStyleSettings.BLUR.set(0.5);
               setField("pickerOpen", true);
               break;
            case 7:
               grabShot(arg, "look-3-light-picker");
               break;
            default:
               MenuStyleSettings.reset();
               setField("pickerOpen", false);
               System.out.println("look test PASS");
               arg.stop();
               tickCounter = Integer.MIN_VALUE;
         }
      } catch (Throwable throwable) {
         System.out.println("look test FAIL: " + throwable);
         throwable.printStackTrace();
         arg.stop();
         tickCounter = Integer.MIN_VALUE;
      }
   }

   private static void setField(String string, Object object) throws Exception {
      Field field = MainMenuScreen.class.getDeclaredField(string);
      field.setAccessible(true);
      field.set(menu, object);
   }

   private static void grabShot(Minecraft arg, String string) {
      System.out.println("look test " + string);
      Screenshot.grab(arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {});
   }
}
