package jldlc.internal;

import jldlc.splash.JldlcSplash;
import jldlc.splash.Splash;
import java.lang.reflect.Field;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class SplashSelfTest {
   private static final boolean withWelcome = System.getenv("JLDLC_SPLASH_WELCOME") != null;
   private static final float[] shotTimes = withWelcome
      ? new float[]{0.6F, 2.5F, 5.3F, 5.9F, 6.5F, 7.2F, 8.2F, 9.2F, 10.0F, 10.6F}
      : new float[]{0.15F, 0.35F, 0.6F, 0.9F, 1.2F, 1.55F, 1.95F, 2.35F, 2.8F, 3.6F, 4.6F, 5.35F, 5.75F, 6.05F, 6.35F};
   private static int step;
   private static long startTime;
   private static int shotIndex;
   private static int settleTicks;

   private SplashSelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && "splash".equals(System.getenv("JLDLC_SELFTEST_SCENE"))) {
         ClientTickEvents.END_CLIENT_TICK.register(SplashSelfTest::onTick);
      }
   }

   private static float elapsed() {
      return (float)(System.nanoTime() - startTime) / 1.0E9F;
   }

   private static void onTick(Minecraft arg) {
      switch (step) {
         case 0:
            if (arg.getOverlay() instanceof JldlcSplash) {
               startTime = System.nanoTime();
               step = 1;
            }
            break;
         case 1:
            if (arg.getOverlay() == null) {
               System.out.println("splash test boot overlay gone after " + elapsed() + " s");
               step = 2;
               settleTicks = 0;
            }
            break;
         case 2:
            if (arg.level != null && arg.player != null && arg.screen == null && arg.getOverlay() == null) {
               if (++settleTicks == 1) {
                  parkSelfTest();
               }

               if (settleTicks > 60) {
                  if (withWelcome) {
                     setLanguageChosen(false);
                  }

                  Splash.preview(arg, 5.0F, true);
                  startTime = System.nanoTime();
                  shotIndex = 0;
                  step = 3;
               }
            }
            break;
         case 3:
            float f2 = elapsed();
            if (shotIndex < shotTimes.length && f2 >= shotTimes[shotIndex]) {
               capture(arg, "splash-" + shotIndex, f2);
               shotIndex++;
            }

            if (shotIndex >= shotTimes.length && arg.getOverlay() == null) {
               System.out.println("splash test preview gone after " + f2 + " s");
               if (withWelcome) {
                  capture(arg, "splash-welcome-screen", f2);
                  setLanguageChosen(true);
                  arg.setScreen(null);
               }

               step = 4;
               settleTicks = 0;
            } else if (f2 > 20.0F) {
               System.out.println("splash test FAIL, preview still up after 20 s");
               step = 9;
               arg.stop();
            }
            break;
         case 4:
            if (++settleTicks > 30) {
               Splash.requestAfterInject();
               startTime = System.nanoTime();
               step = 5;
            }
            break;
         case 5:
            float f = elapsed();
            if (arg.getOverlay() instanceof JldlcSplash && settleTicks > 0) {
               settleTicks = -1;
               System.out.println("splash test real reload adopted");
            }

            if (settleTicks < 0 && arg.getOverlay() == null) {
               System.out
                  .println(
                     "splash test PASS, real reload overlay gone after "
                        + f
                        + " s"
                  );
               step = 9;
               arg.stop();
            } else if (f > 40.0F) {
               System.out.println("splash test FAIL, real reload: " + arg.getOverlay());
               step = 9;
               arg.stop();
            }
      }
   }

   private static void setLanguageChosen(boolean bl) {
      try {
         Field field = Localization.class.getDeclaredField("chosen");
         field.setAccessible(true);
         field.setBoolean(null, bl);
      } catch (ReflectiveOperationException reflectiveOperationException) {
         System.out.println("splash test can't set the language state: " + reflectiveOperationException);
      }
   }

   private static void parkSelfTest() {
      try {
         Field field = GameplaySelfTest.class.getDeclaredField("state");
         field.setAccessible(true);
         field.setInt(null, 99);
      } catch (ReflectiveOperationException reflectiveOperationException) {
         System.out.println("splash test can't park the self test: " + reflectiveOperationException);
      }
   }

   private static void capture(Minecraft arg, String string, float f) {
      System.out
         .println(
            "splash test "
               + string
               + " t="
               + f
               + " @ "
               + arg.getFps()
               + " fps"
         );
      Screenshot.grab(
         arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {}
      );
   }
}
