package jldlc.internal;

import jldlc.gui.screens.MainMenuScreen;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;

public final class LockScreenSelfTest {
   private static int stage;
   private static int ticks;
   private static long stageStartNanos;
   private static int stepIndex;
   private static MainMenuScreen menuScreen;

   private LockScreenSelfTest() {
   }

   public static void install() {
      if (Boolean.getBoolean("jldlc.selftest")
         && "lock".equals(System.getenv("JLDLC_SELFTEST_SCENE"))) {
         ClientTickEvents.END_CLIENT_TICK.register(LockScreenSelfTest::onClientTick);
      }
   }

   public static void skip() {
      try {
         Field field = MainMenuScreen.class.getDeclaredField("unlockedOnce");
         field.setAccessible(true);
         field.set(null, true);
      } catch (Exception exception) {
         System.out.println("can't skip the lock screen: " + exception);
      }
   }

   private static float elapsedSeconds() {
      return (float)(System.nanoTime() - stageStartNanos) / 1.0E9F;
   }

   private static void restartTimer() {
      stageStartNanos = System.nanoTime();
      stepIndex = 0;
   }

   private static void onClientTick(Minecraft arg) {
      ticks++;

      try {
         runStage(arg);
      } catch (Throwable throwable) {
         System.out.println("lock test FAIL: " + throwable);
         throwable.printStackTrace();
         stage = 99;
         arg.stop();
      }
   }

   private static void runStage(Minecraft arg) throws Exception {
      switch (stage) {
         case 0:
            if (arg.getOverlay() == null && arg.screen instanceof AccessibilityOnboardingScreen) {
               arg.options.onboardAccessibility = false;
               arg.setScreen(new TitleScreen());
            }

            if (arg.getOverlay() == null && arg.screen instanceof MainMenuScreen mainMenuScreen && ticks > 20) {
               menuScreen = mainMenuScreen;
               if (!isLocked()) {
                  throw new IllegalStateException("the menu opened unlocked");
               }

               restartTimer();
               stage = 1;
            }
            break;
         case 1:
            float[] fs3 = new float[]{0.15F, 0.5F, 1.2F, 2.6F};
            if (stepIndex < fs3.length && elapsedSeconds() >= fs3[stepIndex]) {
               snapshot(arg, "lock-0" + stepIndex + "-in");
               stepIndex++;
            } else if (stepIndex == fs3.length) {
               click(menuScreen.width * 0.5F, menuScreen.height - 10.0F);
               restartTimer();
               stage = 2;
            }
            break;
         case 2:
            float f2 = menuScreen.height - 10.0F - Math.min(1.0F, elapsedSeconds() / 0.4F) * menuScreen.height * 0.12F;
            drag(menuScreen.width * 0.5F, f2);
            if (elapsedSeconds() > 0.45F && stepIndex == 0) {
               snapshot(arg, "lock-10-swipe-small");
               release(menuScreen.width * 0.5F, f2);
               stepIndex++;
            } else if (stepIndex == 1 && elapsedSeconds() > 1.1F) {
               snapshot(arg, "lock-11-sprang-back");
               if (!isLocked()) {
                  throw new IllegalStateException("a short swipe unlocked");
               }

               menuScreen.keyPressed(new KeyEvent(32, 0, 0));
               restartTimer();
               stage = 3;
            }
            break;
         case 3:
            float[] fs2 = new float[]{0.08F, 0.2F, 0.35F, 0.55F, 0.9F, 1.6F};
            if (stepIndex < fs2.length && elapsedSeconds() >= fs2[stepIndex]) {
               snapshot(arg, "lock-2" + stepIndex + "-unlock");
               stepIndex++;
            } else if (stepIndex == fs2.length && elapsedSeconds() > 2.2F) {
               if (isLocked()) {
                  throw new IllegalStateException("space didn't unlock");
               }

               Method method = MainMenuScreen.class.getDeclaredMethod("lockNow");
               method.setAccessible(true);
               method.invoke(menuScreen);
               restartTimer();
               stage = 4;
            }
            break;
         case 4:
            float[] fs = new float[]{0.2F, 0.6F, 1.6F};
            if (stepIndex < fs.length && elapsedSeconds() >= fs[stepIndex]) {
               snapshot(arg, "lock-3" + stepIndex + "-relock");
               stepIndex++;
            } else if (stepIndex == fs.length) {
               if (!isLocked()) {
                  throw new IllegalStateException("lockNow didn't lock");
               }

               click(menuScreen.width * 0.5F, menuScreen.height * 0.7F);
               restartTimer();
               stage = 5;
            }
            break;
         case 5:
            float f = menuScreen.height * 0.7F - Math.min(1.0F, elapsedSeconds() / 0.3F) * menuScreen.height * 0.4F;
            drag(menuScreen.width * 0.5F, f);
            if (stepIndex == 0 && elapsedSeconds() > 0.18F) {
               snapshot(arg, "lock-40-swipe-mid");
               stepIndex++;
            } else if (stepIndex == 1 && elapsedSeconds() > 0.32F) {
               release(menuScreen.width * 0.5F, f);
               stepIndex++;
               restartTimer();
               stepIndex = 2;
               stage = 6;
            }
            break;
         case 6:
            if (stepIndex == 2 && elapsedSeconds() > 0.25F) {
               snapshot(arg, "lock-41-swipe-unlocking");
               stepIndex++;
            } else if (stepIndex == 3 && elapsedSeconds() > 1.8F) {
               snapshot(arg, "lock-42-menu");
               if (isLocked()) {
                  throw new IllegalStateException("a long swipe didn't unlock");
               }

               System.out.println("lock test PASS");
               stage = 99;
               arg.stop();
            }
      }
   }

   private static boolean isLocked() throws Exception {
      Field field = MainMenuScreen.class.getDeclaredField("locked");
      field.setAccessible(true);
      return field.getBoolean(menuScreen);
   }

   private static void click(float f, float g) {
      menuScreen.mouseClicked(new MouseButtonEvent(f, g, new MouseButtonInfo(0, 0)), false);
   }

   private static void drag(float f, float g) {
      menuScreen.mouseDragged(new MouseButtonEvent(f, g, new MouseButtonInfo(0, 0)), 0.0, 0.0);
   }

   private static void release(float f, float g) {
      menuScreen.mouseReleased(new MouseButtonEvent(f, g, new MouseButtonInfo(0, 0)));
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out.println("lock test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {});
   }
}
