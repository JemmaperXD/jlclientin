package jldlc.internal;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.BaseTSD.ULONG_PTR;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.LONG;
import com.sun.jna.platform.win32.WinDef.WORD;
import com.sun.jna.platform.win32.WinUser.INPUT;
import jldlc.Jldlc;
import jldlc.modules.Module;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeWin32;

public final class MouseAssistOsSelfTest {
   private static final String[] scenarios = new String[]{
      "off-left",
      "on-left(toward)",
      "on-right(away)",
      "off-right",
      "on-left-fast"
   };
   private static final int gjn = 6;
   private static float startYaw;

   private MouseAssistOsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("MouseAssist");
      if (i == 1) {
         arg.options.pauseOnLostFocus = false;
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
         if (!arg.isWindowActive()) {
            focusWindow(arg);
         }

         if (arg.screen == null && !arg.mouseHandler.isMouseGrabbed()) {
            arg.mouseHandler.grabMouse();
         }

         if (i < 40) {
            return false;
         } else {
            byte b = 30;
            int i2 = (i - 40) / b;
            int i3 = (i - 40) % b;
            if (i2 >= scenarios.length) {
               module.setEnabled(false);
               return true;
            } else {
               if (i3 == 0) {
                  module.setEnabled(scenarios[i2].startsWith("on"));
                  arg.player.setYRot(0.0F);
                  arg.player.setXRot(0.0F);
               } else if (i3 == 10) {
                  startYaw = arg.player.getYRot();
               } else if (i3 > 10 && i3 <= 16) {
                  int i6 = scenarios[i2].contains("right") ? 1 : -1;
                  int i4 = scenarios[i2].contains("fast") ? 60 : 8;

                  for (int i5 = 0; i5 < 4; i5++) {
                     moveMouse(i6 * i4 / 4);
                  }
               } else if (i3 == 28) {
                  float f = arg.player.getYRot() - startYaw;
                  System.out
                     .printf(
                        "mousereal %s: turned %.3f deg, focused=%s locked=%s%n",
                        scenarios[i2],
                        f,
                        arg.isWindowActive(),
                        arg.mouseHandler.isMouseGrabbed()
                     );
               }

               return false;
            }
         }
      }
   }

   private static void focusWindow(Minecraft arg) {
      HWND hWND = new HWND(new Pointer(GLFWNativeWin32.glfwGetWin32Window(arg.getWindow().handle())));
      sendKeyEvent(18, 0);
      sendKeyEvent(18, 2);
      User32.INSTANCE.ShowWindow(hWND, 9);
      User32.INSTANCE.SetForegroundWindow(hWND);
      GLFW.glfwFocusWindow(arg.getWindow().handle());
   }

   private static void sendKeyEvent(int i, int j) {
      INPUT iNPUT = new INPUT();
      iNPUT.type = new DWORD(1L);
      iNPUT.input.setType("ki");
      iNPUT.input.ki.wVk = new WORD(i);
      iNPUT.input.ki.dwFlags = new DWORD(j);
      User32.INSTANCE.SendInput(new DWORD(1L), (INPUT[])iNPUT.toArray(1), iNPUT.size());
   }

   private static void moveMouse(int i) {
      INPUT iNPUT = new INPUT();
      iNPUT.type = new DWORD(0L);
      iNPUT.input.setType("mi");
      iNPUT.input.mi.dx = new LONG(i);
      iNPUT.input.mi.dy = new LONG(0L);
      iNPUT.input.mi.dwFlags = new DWORD(1L);
      iNPUT.input.mi.time = new DWORD(0L);
      iNPUT.input.mi.dwExtraInfo = new ULONG_PTR(0L);
      User32.INSTANCE.SendInput(new DWORD(1L), (INPUT[])iNPUT.toArray(1), iNPUT.size());
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
