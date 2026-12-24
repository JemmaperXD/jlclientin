package jldlc.internal;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWKeyCallbackI;

public final class NarratorKeyInterceptor {
   private static GLFWKeyCallback callback;
   private static GLFWKeyCallbackI previousCallback;
   private static long windowHandle;
   private static Boolean originalPauseOnLostFocus;

   private NarratorKeyInterceptor() {
   }

   public static void tick(Minecraft arg) {
      hookWindow(arg);
      if (arg.options != null) {
         if (originalPauseOnLostFocus == null) {
            originalPauseOnLostFocus = arg.options.pauseOnLostFocus;
         }

         arg.options.pauseOnLostFocus = false;
      }
   }

   public static void shutdown(Minecraft arg) {
      if (originalPauseOnLostFocus != null && arg.options != null && originalPauseOnLostFocus != arg.options.pauseOnLostFocus) {
         arg.options.pauseOnLostFocus = originalPauseOnLostFocus;

         try {
            arg.options.save();
         } catch (Throwable throwable) {
            System.out.println("can't give options.txt its pause-on-focus back: " + throwable);
         }
      }
   }

   private static void hookWindow(Minecraft arg) {
      if (arg.getWindow() != null) {
         long l = arg.getWindow().handle();
         if (l != 0L && windowHandle != l) {
            windowHandle = l;

            try {
               if (callback == null) {
                  callback = GLFWKeyCallback.create(NarratorKeyInterceptor::onKey);
               }

               previousCallback = GLFW.glfwSetKeyCallback(l, callback);
            } catch (Throwable throwable) {
               System.out.println("can't take Ctrl+B from the narrator: " + throwable);
            }
         }
      }
   }

   private static void onKey(long l, int i, int j, int k, int m) {
      if (i == 66) {
         m &= -11;
      }

      if (previousCallback != null) {
         previousCallback.invoke(l, i, j, k, m);
      }
   }
}
