package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class GuiThemeSearchSelfTest {
   private static final String[] themes = new String[]{
      "Cyberpunk",
      "Graphite",
      "Crimson",
      "Emerald",
      "Ocean",
      "Frost",
      "White"
   };
   private static final String[] searchQueries = new String[]{
      "аим",
      "фшь",
      "булава",
      "мейс",
      "авто",
      "есп",
      "esp",
      "звук",
      "звуки",
      "fly",
      "a",
      "ки",
      "цвет",
      "тема",
      "обводка",
      "totem",
      "тотем",
      "ночь",
      "sprint",
      "спринт",
      "hud",
      "худ",
      "друзья",
      "прыжок",
      "weather",
      "снег",
      "сундук",
      "chest",
      "blur",
      "celestial",
      "стекло",
      "glass",
      "авто булава",
      "булава авто",
      "высота",
      "фрикам",
      "free cam",
      "zoom",
      "зум",
      "клик",
      "бинд",
      "ыуфкср"
   };
   private static String savedPreset;

   private GuiThemeSearchSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      if (i == 1) {
         sendCommand(arg, "time set 6000");
         savedPreset = ThemeManager.PRESET.get();
         openGuiTab(arg, "Theme");
      }

      byte b = 24;
      byte b2 = 30;

      for (int i2 = 0; i2 < themes.length; i2++) {
         if (i == b2 + i2 * b) {
            ThemeManager.PRESET.set(themes[i2]);
         }

         if (i == b2 + i2 * b + b - 2) {
            screenshot(arg, "themes-" + themes[i2].toLowerCase(Locale.ROOT).replace(' ', '-'));
         }
      }

      int i3 = b2 + themes.length * b;
      if (i == i3) {
         ThemeManager.PRESET.set("Crimson");
         openGuiTab(arg, "Combat");
      }

      if (i == i3 + 24) {
         screenshot(arg, "themes-crimson-combat");
         arg.setScreen(null);
      }

      if (i == i3 + 50) {
         screenshot(arg, "themes-crimson-hud");
         ThemeManager.PRESET.set("Emerald");
      }

      if (i == i3 + 76) {
         screenshot(arg, "themes-emerald-hud");
         ThemeManager.PRESET.set("Frost");
      }

      if (i == i3 + 102) {
         screenshot(arg, "themes-frost-hud");
         openGuiTab(arg, "Combat");
      }

      if (i == i3 + 110) {
         ThemeManager.PRESET.set("Crimson");
         searchAll(arg);
      }

      if (i == i3 + 134) {
         screenshot(arg, "themes-search-height");
         clearSearch(arg);
      }

      if (i == i3 + 150) {
         screenshot(arg, "themes-search-cleared");
         ThemeManager.PRESET.set(savedPreset);
         arg.setScreen(null);
      }

      return i >= i3 + 154;
   }

   private static void searchAll(Minecraft arg) throws Exception {
      if (!(arg.screen instanceof ClickGuiScreen clickGuiScreen)) {
         System.out.println("search test: no menu");
      } else {
         Method method2 = ClickGuiScreen.class.getDeclaredMethod("setSearch", String.class);
         method2.setAccessible(true);
         Field field = ClickGuiScreen.class.getDeclaredField("visible");
         field.setAccessible(true);

         for (String text : searchQueries) {
            method2.invoke(clickGuiScreen, text);
            ArrayList list = new ArrayList();

            for (Object obj : (List)field.get(clickGuiScreen)) {
               Field field2 = obj.getClass().getDeclaredField("title");
               field2.setAccessible(true);
               Method method = obj.getClass().getDeclaredMethod("isCollapsed");
               method.setAccessible(true);
               Field field3 = obj.getClass().getDeclaredField("rows");
               field3.setAccessible(true);
               boolean flag = !(Boolean)method.invoke(obj) && !((List)field3.get(obj)).isEmpty();
               list.add(field2.get(obj) + (flag ? " (open)" : ""));
            }

            System.out
               .println(
                  "search '"
                     + text
                     + "' -> "
                     + list.size()
                     + ": "
                     + String.join(", ", list)
               );
         }

         method2.invoke(clickGuiScreen, "высота");
      }
   }

   private static void clearSearch(Minecraft arg) throws Exception {
      if (arg.screen instanceof ClickGuiScreen clickGuiScreen) {
         Method method = ClickGuiScreen.class.getDeclaredMethod("setSearch", String.class);
         method.setAccessible(true);
         method.invoke(clickGuiScreen, "");
      }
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

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out.println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
