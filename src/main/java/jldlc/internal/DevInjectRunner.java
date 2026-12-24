package jldlc.internal;

import jldlc.Jldlc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class DevInjectRunner {
   private static final String delayEnv = System.getenv("JLDLC_DEV_INJECT");

   private DevInjectRunner() {
   }

   public static boolean intercept(Jldlc mod) {
      if (delayEnv != null && !delayEnv.isBlank()) {
         long l;
         int i;
         try {
            l = Long.parseLong(delayEnv.trim());
            i = Integer.parseInt(
               System.getenv().getOrDefault("JLDLC_DEV_INJECT_SHOTS", "30").trim()
            );
         } catch (NumberFormatException numberFormatException) {
            return false;
         }

         Thread thread2 = new Thread(
            () -> {
               sleep(l);
               long var4x = System.currentTimeMillis();
               System.out.println("dev inject: start() off the game's thread");
               mod.start();
               mod.injected();
               System.out
                  .println(
                     "dev inject: start() + injected() returned after "
                        + (System.currentTimeMillis() - var4x)
                        + " ms (the loader is done now)"
                  );
               Minecraft client = Minecraft.getInstance();

               for (int i2 = 0; i2 < i; i2++) {
                  sleep(1000L);
                  int i3 = i2;
                  client.execute(
                     () -> Screenshot.grab(
                        client.gameDirectory,
                        "jldlc-inject-" + i3 + ".png",
                        client.getMainRenderTarget(),
                        1,
                        argx -> {}
                     )
                  );
               }
            },
            "dev inject"
         );
         thread2.setDaemon(true);
         thread2.start();
         return true;
      } else {
         return false;
      }
   }

   private static void sleep(long l) {
      try {
         Thread.sleep(l);
      } catch (InterruptedException interruptedException) {
         Thread.currentThread().interrupt();
      }
   }
}
