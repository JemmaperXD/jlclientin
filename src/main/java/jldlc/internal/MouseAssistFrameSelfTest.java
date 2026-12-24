package jldlc.internal;

import jldlc.Jldlc;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.EndMain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public final class MouseAssistFrameSelfTest {
   private static final String[] scenarios = new String[]{
      "off-left-1",
      "toward-1",
      "away-1",
      "toward-2",
      "away-2",
      "toward-3",
      "away-3",
      "off-right-2",
      "toward-fast-40"
   };
   private static final int giy = 10;
   private static Field mouseActiveField;
   private static Field windowActiveField;
   private static boolean hookRegistered;
   private static volatile int frameDx;
   private static double cursorX = 1000.0;
   private static long movedPixels;
   private static float startYaw;

   private MouseAssistFrameSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      Module module = Jldlc.getInstance().getModuleManager().getByName("MouseAssist");
      if (i == 1) {
         arg.options.pauseOnLostFocus = false;
         mouseActiveField = MappedFieldAccess.find(
            MouseHandler.class, "net.minecraft.class_312", "field_1783", "Z"
         );
         windowActiveField = MappedFieldAccess.find(
            Minecraft.class, "net.minecraft.class_310", "field_1695", "Z"
         );
         if (!hookRegistered) {
            hookRegistered = true;
            WorldRenderEvents.END_MAIN.register((EndMain)worldRenderContext -> injectMouseMove());
         }

         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "time set noon");
         sendCommand(arg, "effect give @s resistance infinite 255 true");
         sendCommand(arg, "fill ~-6 ~-1 ~-6 ~6 ~-1 ~6 minecraft:smooth_stone");
         sendCommand(arg, "fill ~-6 ~ ~-6 ~6 ~4 ~6 minecraft:air");
         sendCommand(
            arg,
            "summon minecraft:zombie ~1.5 ~ ~3 {NoAI:1b,Silent:1b,PersistenceRequired:1b}"
         );
         return false;
      } else {
         forceActive(arg);
         if (i < 40) {
            return false;
         } else {
            byte b = 26;
            int i2 = (i - 40) / b;
            int i3 = (i - 40) % b;
            if (i2 >= scenarios.length) {
               frameDx = 0;
               module.setEnabled(false);
               return true;
            } else {
               String text = scenarios[i2];
               if (i3 == 0) {
                  module.setEnabled(!text.startsWith("off"));
                  arg.player.setYRot(0.0F);
                  arg.player.setXRot(0.0F);
               } else if (i3 == 4) {
                  startYaw = arg.player.getYRot();
                  movedPixels = 0L;
                  int i4 = Integer.parseInt(text.substring(text.lastIndexOf(45) + 1));
                  boolean flag = text.contains("right") || text.startsWith("away");
                  frameDx = flag ? i4 : -i4;
               } else if (i3 == 14) {
                  frameDx = 0;
               } else if (i3 == 22) {
                  double d2 = (Double)arg.options.sensitivity().get() * 0.6 + 0.2;
                  double d = movedPixels * d2 * d2 * d2 * 8.0 * 0.15;
                  float f = arg.player.getYRot() - startYaw;
                  System.out
                     .printf(
                        "mouseframe %s: turned %.3f deg, vanilla %.3f deg, ratio %.3f%n",
                        text,
                        f,
                        d,
                        Math.abs(f) / Math.abs(d)
                     );
               }

               return false;
            }
         }
      }
   }

   private static void injectMouseMove() {
      int i = frameDx;
      if (i != 0) {
         Minecraft client = Minecraft.getInstance();
         long l = client.getWindow().handle();
         GLFWCursorPosCallback gLFWCursorPosCallback = GLFW.glfwSetCursorPosCallback(l, null);
         GLFW.glfwSetCursorPosCallback(l, gLFWCursorPosCallback);
         cursorX += i;
         movedPixels = movedPixels + Math.abs(i);
         gLFWCursorPosCallback.invoke(l, cursorX, 500.0);
      }
   }

   private static void forceActive(Minecraft arg) throws Exception {
      if (mouseActiveField != null && arg.screen == null) {
         mouseActiveField.setBoolean(arg.mouseHandler, true);
      }

      if (windowActiveField != null) {
         windowActiveField.setBoolean(arg, true);
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
