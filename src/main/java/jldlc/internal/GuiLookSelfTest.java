package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class GuiLookSelfTest {
   private static String savedPreset;
   private static String savedBackground;

   private GuiLookSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      switch (i) {
         case 1:
            arg.getConnection().sendCommand("time set 6000");
            savedPreset = ThemeManager.PRESET.get();
            savedBackground = WallpaperManager.selected();
            applyTheme("Jldlc Black", "video:jl-dark");
            openGuiTab(arg, "Combat");
            break;
         case 70:
            screenshot(arg, "flowlook-black-combat");
            break;
         case 72:
            openGuiTab(arg, "Render");
            break;
         case 110:
            screenshot(arg, "flowlook-black-render");
            break;
         case 112:
            openGuiTab(arg, "Theme");
            break;
         case 150:
            screenshot(arg, "flowlook-black-theme");
            break;
         case 152:
            applyTheme("Jldlc White", "video:jl-light");
            openGuiTab(arg, "Combat");
            break;
         case 210:
            screenshot(arg, "flowlook-white-combat");
            break;
         case 212:
            applyTheme("Jldlc Black", "video:jl-dark");
            arg.setScreen(null);
            break;
         case 250:
            screenshot(arg, "flowlook-hud-black");
            break;
         case 252:
            applyTheme("Jldlc White", "video:jl-light");
            break;
         case 290:
            screenshot(arg, "flowlook-hud-white");
            break;
         case 292:
            ThemeManager.PRESET.set(savedPreset);
            WallpaperManager.select(savedBackground);
      }

      return i >= 300;
   }

   private static void applyTheme(String string, String string2) {
      ThemeManager.PRESET.set(string);
      ThemeManager.ACCENT.set("Auto");
      WallpaperManager.select(string2);
   }

   private static void openGuiTab(Minecraft arg, String string) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, string);

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field2 = ClickGuiScreen.class.getDeclaredField(text);
         field2.setAccessible(true);
         field2.setFloat(null, Float.NaN);
      }

      Field field3 = ClickGuiScreen.class.getDeclaredField("SCROLLS");
      field3.setAccessible(true);
      ((Map)field3.get(null)).clear();
      arg.setScreen(new ClickGuiScreen());
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out
         .println(
            "self test " + string + " @ " + arg.getFps() + " fps"
         );
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
