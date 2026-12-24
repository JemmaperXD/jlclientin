package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public final class AnimationsSelfTest {
   private AnimationsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      switch (i) {
         case 1:
            runCommand(arg, "time set 6000");
            runCommand(arg, "scoreboard objectives add flowhp health");
            runCommand(arg, "scoreboard objectives setdisplay list flowhp");
            Module module = Jldlc.getInstance().getModuleManager().getByName("Animations");

            for (Setting setting : module.getSettings()) {
               if (setting instanceof NumberSetting numberSetting && "Speed".equals(numberSetting.getName())) {
                  numberSetting.set(0.5);
               }
            }

            System.out.println("anim test: Animations on = " + module.isEnabled());
            break;
         case 20:
            arg.options.keyPlayerList.setDown(true);
            break;
         case 22:
            snapshot(arg, "anim-01-tab-opening");
            break;
         case 34:
            snapshot(arg, "anim-02-tab-open");
            break;
         case 35:
            arg.options.keyPlayerList.setDown(false);
            break;
         case 37:
            snapshot(arg, "anim-03-tab-closing");
            break;
         case 50:
            arg.gui.getChat().addMessage(Component.literal("Hello from Jldlc, line one"));
            break;
         case 56:
            arg.gui
               .getChat()
               .addMessage(Component.literal("A second line slides the chat up"));
            break;
         case 57:
            snapshot(arg, "anim-04-chat-sliding");
            break;
         case 70:
            snapshot(arg, "anim-05-chat-settled");
            break;
         case 80:
            arg.setScreen(new ChatScreen("", false));
            break;
         case 82:
            snapshot(arg, "anim-06-chat-open-rising");
            break;
         case 95:
            snapshot(arg, "anim-07-chat-open");
            arg.setScreen(null);
            break;
         case 110:
            arg.setScreen(new InventoryScreen(arg.player));
            break;
         case 112:
            snapshot(arg, "anim-08-inventory-opening");
            break;
         case 130:
            snapshot(arg, "anim-09-inventory-open");
            arg.setScreen(null);
            break;
         case 140:
            arg.setScreen(new PauseScreen(true));
            break;
         case 142:
            snapshot(arg, "anim-10-pause-rising");
            break;
         case 160:
            snapshot(arg, "anim-11-pause");
            break;
         case 170:
            arg.setScreen(null);
            System.out.println("anim test PASS");
            return true;
      }

      return false;
   }

   private static void runCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out
         .println(
            "self test "
               + string
               + " @ "
               + arg.getFps()
               + " fps"
         );
      Screenshot.grab(
         arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {}
      );
   }
}
