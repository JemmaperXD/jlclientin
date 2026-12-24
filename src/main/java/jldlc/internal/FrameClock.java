package jldlc.internal;

import net.minecraft.client.gui.GuiGraphics;

public final class FrameClock {
   private static Object lastGui;
   private static long frameCount;
   private static long lastNanoTime;
   private static float deltaSeconds = 0.016666668F;

   private FrameClock() {
   }

   public static void observe(GuiGraphics arg) {
      if (arg != lastGui) {
         lastGui = arg;
         frameCount++;
         long l = System.nanoTime();
         if (lastNanoTime != 0L) {
            deltaSeconds = Math.max(0.0F, Math.min(0.2F, (float)(l - lastNanoTime) / 1.0E9F));
         }

         lastNanoTime = l;
      }
   }

   public static long frame() {
      return frameCount;
   }

   public static float delta() {
      return deltaSeconds;
   }
}
