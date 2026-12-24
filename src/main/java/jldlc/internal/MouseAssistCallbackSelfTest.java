package jldlc.internal;

import jldlc.Jldlc;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public final class MouseAssistCallbackSelfTest {
   private static final int gjw = 2;
   private static final int gjx = 3;
   private static final int gjy = 6;
   private static final String[] scenarios = new String[]{
      "off-right",
      "off-left",
      "on-right(away)",
      "on-left(toward)",
      "on-left-fast"
   };
   private static Field mouseActiveField;
   private static Field windowActiveField;
   private static double cursorX = 1000.0;
   private static float startYaw;

   private MouseAssistCallbackSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      Module module = Jldlc.getInstance().getModuleManager().getByName("MouseAssist");
      if (i == 1) {
         arg.options.pauseOnLostFocus = false;
         mouseActiveField = MappedFieldAccess.find(
            MouseHandler.class, "net.minecraft.class_312", "field_1783", "Z"
         );
         windowActiveField = MappedFieldAccess.find(
            Minecraft.class,
            "net.minecraft.class_310",
            "field_1695",
            "Z"
         );
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "time set noon");
         sendCommand(arg, "effect give @s resistance infinite 255 true");
         sendCommand(arg, "fill ~-6 ~-1 ~-6 ~6 ~-1 ~6 minecraft:smooth_stone");
         sendCommand(arg, "fill ~-6 ~ ~-6 ~6 ~4 ~6 minecraft:air");
         sendCommand(
            arg,
            "summon minecraft:zombie ~1.5 ~ ~3 {NoAI:1b,Silent:1b,PersistenceRequired:1b}"
         );
         System.out.println("mouse sens " + arg.options.sensitivity().get());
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
               module.setEnabled(false);
               return true;
            } else {
               if (i3 == 0) {
                  module.setEnabled(i2 >= 2);
                  arg.player.setYRot(0.0F);
                  arg.player.setXRot(0.0F);
                  arg.player.yRotO = 0.0F;
               } else if (i3 == 10) {
                  startYaw = arg.player.getYRot();
               } else if (i3 > 10 && i3 <= 16) {
                  int i5 = scenarios[i2].contains("right") ? 1 : -1;
                  int i6 = scenarios[i2].contains("fast") ? 8 : 1;
                  GLFWCursorPosCallback gLFWCursorPosCallback = getCursorCallback(arg);
                  long l = arg.getWindow().handle();

                  for (int i7 = 0; i7 < 3 * i6; i7++) {
                     cursorX += i5 * 2;
                     gLFWCursorPosCallback.invoke(l, cursorX, 500.0);
                  }
               } else if (i3 == 24) {
                  int i4 = scenarios[i2].contains("fast") ? 8 : 1;
                  double d = 36 * i4;
                  double d2 = (Double)arg.options.sensitivity().get() * 0.6 + 0.2;
                  double d3 = d * d2 * d2 * d2 * 8.0 * 0.15;
                  float f = arg.player.getYRot() - startYaw;
                  System.out
                     .printf(
                        "mouse %s: turned %.3f deg, vanilla %.3f deg, ratio %.3f%n",
                        scenarios[i2],
                        f,
                        d3,
                        Math.abs(f) / d3
                     );
               }

               return false;
            }
         }
      }
   }

   private static GLFWCursorPosCallback getCursorCallback(Minecraft arg) {
      long l = arg.getWindow().handle();
      GLFWCursorPosCallback gLFWCursorPosCallback = GLFW.glfwSetCursorPosCallback(l, null);
      GLFW.glfwSetCursorPosCallback(l, gLFWCursorPosCallback);
      return gLFWCursorPosCallback;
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
