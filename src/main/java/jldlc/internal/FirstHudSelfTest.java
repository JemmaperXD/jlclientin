package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import java.lang.reflect.Field;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

public final class FirstHudSelfTest {
   private FirstHudSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      Screen screen = arg.screen;
      switch (i) {
         case 1:
            arg.getConnection().sendCommand("time set 6000");
            break;
         case 60:
            snapshot(arg, "firsthud-world");
            break;
         case 62:
            arg.setScreen(new ChatScreen("", false));
            break;
         case 100:
            snapshot(arg, "firsthud-chat");
            break;
         case 102:
            arg.setScreen(null);
            Localization.set(AppLanguage.RU);
            openClickGui(arg);
            break;
         case 150:
            snapshot(arg, "firsthud-gui-combat");
            break;
         case 152:
            clickGui(screen, 400.0F, 23.0F, 0);

            for (char ch : "trig".toCharArray()) {
               screen.charTyped(new CharacterEvent(ch, 0));
            }
            break;
         case 170:
            clickGui(screen, 200.0F, 69.0F, 1);
            break;
         case 200:
            snapshot(arg, "firsthud-gui-triggerbot");
            break;
         case 202:
            for (int i2 = 0; i2 < 3; i2++) {
               screen.keyPressed(new KeyEvent(256, 0, 0));
            }
      }

      return i >= 215;
   }

   private static void openClickGui(Minecraft arg) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, "Combat");

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field2 = ClickGuiScreen.class.getDeclaredField(text);
         field2.setAccessible(true);
         field2.setFloat(null, Float.NaN);
      }

      arg.setScreen(new ClickGuiScreen());
   }

   private static void clickGui(Screen arg, float f, float g, int i) throws Exception {
      if (arg instanceof ClickGuiScreen) {
         float f2 = readFloatField(arg, "originX");
         float f3 = readFloatField(arg, "originY");
         float f4 = readFloatField(arg, "scale");
         arg.mouseClicked(new MouseButtonEvent(f2 + f * f4, f3 + g * f4, new MouseButtonInfo(i, 0)), false);
      }
   }

   private static float readFloatField(Object object, String string) throws Exception {
      Field field = object.getClass().getDeclaredField(string);
      field.setAccessible(true);
      return field.getFloat(object);
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out
         .println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
