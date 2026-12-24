package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.combat.NeuroAim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.lwjgl.glfw.GLFW;

public final class AuraStudioSelfTest {
   private static final String PROFILE_NAME = System.getenv()
      .getOrDefault("JLDLC_AURA_PROFILE", "AuraTest");

   private AuraStudioSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      if (i == 1) {
         GLFW.glfwSetWindowSize(arg.getWindow().handle(), 1600, 900);
      }

      if (i == 20) {
         NeuroProfile tiq2 = NeuroProfile.open(PROFILE_NAME);
         System.out
            .println(
               "aura studio test profile "
                  + PROFILE_NAME
                  + ": "
                  + (
                     tiq2 == null
                        ? "missing"
                        : tiq2.purpose() + ", aura model " + (tiq2.auraModel() != null)
                  )
            );
         NeuroAim.activate(tiq2);
         arg.setScreen(new ClickGuiScreen());
      }

      if (i == 32) {
         NeuroStudioOverlay.open();
      }

      if (i == 65) {
         System.out.println("self test aura-studio");
         Screenshot.grab(
            arg.gameDirectory, "jldlc-aura-studio.png", arg.getMainRenderTarget(), 1, argx -> System.out.println("" + argx.getString())
         );
      }

      if (i == 75) {
         arg.setScreen(null);
         return true;
      } else {
         return false;
      }
   }
}
