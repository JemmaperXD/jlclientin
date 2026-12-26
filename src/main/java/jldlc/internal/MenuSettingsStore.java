package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.ConfigManager;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.net.CloudStore;
import jldlc.net.PartyManager;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Map.Entry;

public final class MenuSettingsStore {
   private static final String hza = "gui.scroll.";
   private static final String hzb = "/jldlc/default-gui.properties";
   private static final int hzc = 4;
   private static final int hzd = 1;
   private static final int hze = 1;
   private static final int hzf = 1;

   private MenuSettingsStore() {
   }

   static Path gameDir() {
      return ConfigManager.gameDir();
   }

   private static List<Object[]> collectSettings() {
      ArrayList list = new ArrayList();

      for (Setting setting : ThemeManager.ALL) {
         list.add(new Object[]{"theme." + setting.getName(), setting});
      }

      for (Setting setting2 : GlassTheme.ALL) {
         list.add(new Object[]{"glass." + setting2.getName(), setting2});
      }

      for (Setting setting3 : WaypointStore.ALL) {
         list.add(new Object[]{"waypoints." + setting3.getName(), setting3});
      }

      for (Setting setting4 : FriendList.ALL) {
         list.add(new Object[]{"friends." + setting4.getName(), setting4});
      }

      for (Setting setting5 : PartyManager.ALL) {
         list.add(new Object[]{"party." + setting5.getName(), setting5});
      }

      for (Setting setting6 : Cosmetics.ALL) {
         list.add(new Object[]{"cosmetics." + setting6.getName(), setting6});
      }

      for (Setting setting7 : MenuStyleSettings.ALL) {
         list.add(new Object[]{"menu.look." + setting7.getName(), setting7});
      }

      list.add(new Object[]{"wallpaper.fit", WallpaperManager.FIT});
      list.add(new Object[]{"wallpaper.darken", WallpaperManager.DARKEN});
      list.add(new Object[]{"wallpaper.motion", WallpaperManager.MOTION});
      list.add(new Object[]{"wallpaper.particles", WallpaperManager.PARTICLES});
      list.add(new Object[]{"config.autosave", ConfigManager.AUTO_SAVE});
      list.add(new Object[]{"config.loadonstart", ConfigManager.LOAD_ON_START});

      for (Entry entry : HudManager.persisted().entrySet()) {
         list.add(new Object[]{entry.getKey(), entry.getValue()});
      }

      return list;
   }

   public static void load() {
      String text = CloudStore.get("gui");
      boolean flag = text == null || text.isBlank();
      Properties properties2 = new Properties();

      try {
         label153: {
            try (java.io.InputStream obj = flag
                  ? MenuSettingsStore.class.getResourceAsStream("/jldlc/default-gui.properties")
                  : new ByteArrayInputStream(text.getBytes(StandardCharsets.ISO_8859_1))) {
               if (obj != null) {
                  properties2.load((InputStream)obj);
                  break label153;
               }
            }

            return;
         }
      } catch (Exception exception) {
         JLog.out.println("can't read menu settings: " + exception);
         return;
      }

      for (Object[] objs : collectSettings()) {
         String text2 = properties2.getProperty((String)objs[0]);
         if (text2 != null) {
            try {
               Setting setting = (Setting)objs[1];
               if (setting instanceof BoolSetting boolSetting) {
                  boolSetting.set(Boolean.parseBoolean(text2));
               } else if (setting instanceof NumberSetting numberSetting) {
                  numberSetting.set(Double.parseDouble(text2));
               } else if (setting instanceof EnumSetting enumSetting) {
                  enumSetting.set(text2);
               }
            } catch (RuntimeException runtimeException) {
            }
         }
      }

      int i;
      try {
         i = Integer.parseInt(properties2.getProperty("design", "0").trim());
      } catch (NumberFormatException numberFormatException4) {
         i = 0;
      }

      String text3 = properties2.getProperty("wallpaper");
      if (text3 != null) {
         WallpaperManager.select(text3);
      }

      if (i < 4) {
         ThemeManager.resetLook();
         GlassTheme.ENABLED.reset();
         HudManager.BACKGROUND.reset();
         WallpaperManager.select("world");
      }

      if (!String.valueOf(1).equals(properties2.getProperty("wallpaperRev"))) {
         WallpaperManager.select(WallpaperManager.DEFAULT);
      }

      if (!String.valueOf(1).equals(properties2.getProperty("roundRev"))) {
         ThemeManager.ROUNDNESS.reset();
      }

      ThemeManager.loadColors(properties2);
      HudManager.load(properties2);
      GlobalHotkeys.load(properties2);
      Localization.load(properties2.getProperty("language"));
      MenuBackground.load(properties2.getProperty("menu.background"));
      if (!String.valueOf(1).equals(properties2.getProperty("flowRev"))) {
         ThemeManager.choose("Jldlc Black");
         MenuBackground.select(MenuBackground.DEFAULT);
      }

      VideoWallpaper.warm(MenuBackground.selected().key, WallpaperManager.selected());
      MenuAvatars.select(properties2.getProperty("avatar"));
      MenuAvatars.seenOwn(properties2.getProperty("avatar.own"));
      Cosmetics.load(properties2);
      String text4 = properties2.getProperty("config.active");
      if (text4 != null && ConfigManager.exists(text4)) {
         ConfigManager.setActive(text4);
      }

      try {
         int i2 = Integer.parseInt(properties2.getProperty("menuKey", ""));
         if (i2 > 0) {
            Jldlc.getInstance().setOpenGuiKey(i2);
         }
      } catch (NumberFormatException numberFormatException3) {
      }

      String text5 = properties2.getProperty("gui.tab");
      if (text5 != null) {
         ClickGuiScreen.setTabKey(text5);
      }

      for (String text6 : properties2.stringPropertyNames()) {
         if (text6.startsWith("gui.scroll.")) {
            try {
               ClickGuiScreen.scrolls().put(text6.substring("gui.scroll.".length()), Float.parseFloat(properties2.getProperty(text6)));
            } catch (NumberFormatException numberFormatException2) {
            }
         }
      }

      try {
         float f = Float.parseFloat(properties2.getProperty("gui.x", "NaN"));
         float f2 = Float.parseFloat(properties2.getProperty("gui.y", "NaN"));
         ClickGuiScreen.setWindowPos(f, f2);
      } catch (NumberFormatException numberFormatException) {
      }
   }

   public static void save() {
      if (!EmergencyShutdown.armed()) {
         storeToCloud(buildProperties());
      }
   }

   public static void saveLater() {
      if (!EmergencyShutdown.armed()) {
         Properties properties = buildProperties();
         AsyncFileWriter.later("menu settings", () -> storeToCloud(properties));
      }
   }

   private static Properties buildProperties() {
      Properties properties = new Properties();

      for (Object[] objs : collectSettings()) {
         Setting setting = (Setting)objs[1];
         String text;
         if (setting instanceof BoolSetting boolSetting) {
            text = String.valueOf(boolSetting.get());
         } else if (setting instanceof NumberSetting numberSetting) {
            text = String.valueOf(numberSetting.get());
         } else {
            if (!(setting instanceof EnumSetting enumSetting)) {
               continue;
            }

            text = enumSetting.get();
         }

         properties.setProperty((String)objs[0], text);
      }

      properties.setProperty("design", String.valueOf(4));
      properties.setProperty("wallpaper", WallpaperManager.selected());
      properties.setProperty("wallpaperRev", String.valueOf(1));
      properties.setProperty("flowRev", String.valueOf(1));
      properties.setProperty("roundRev", String.valueOf(1));
      ThemeManager.saveColors(properties);
      HudManager.save(properties);
      GlobalHotkeys.save(properties);
      if (Localization.chosen()) {
         properties.setProperty("language", Localization.code());
      }

      properties.setProperty("avatar", MenuAvatars.selected());
      properties.setProperty("avatar.own", MenuAvatars.seenOwn());
      Cosmetics.save(properties);
      properties.setProperty("menu.background", MenuBackground.selected().key);
      properties.setProperty("menuKey", String.valueOf(Jldlc.getInstance().getOpenGuiKey()));
      if (ConfigManager.active() != null) {
         properties.setProperty("config.active", ConfigManager.active());
      }

      if (ClickGuiScreen.tabKey() != null) {
         properties.setProperty("gui.tab", ClickGuiScreen.tabKey());
      }

      for (Entry entry : ClickGuiScreen.scrolls().entrySet()) {
         properties.setProperty("gui.scroll." + (String)entry.getKey(), String.valueOf(entry.getValue()));
      }

      if (!Float.isNaN(ClickGuiScreen.windowX())) {
         properties.setProperty("gui.x", String.valueOf(ClickGuiScreen.windowX()));
         properties.setProperty("gui.y", String.valueOf(ClickGuiScreen.windowY()));
      }

      return properties;
   }

   private static void storeToCloud(Properties properties) {
      try {
         ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
         properties.store(
            byteArrayOutputStream,
            "jldlc menu (look, config options, waypoint display, last position)"
         );
         CloudStore.put("gui", byteArrayOutputStream.toString(StandardCharsets.ISO_8859_1));
      } catch (Exception exception) {
         JLog.out.println("can't save menu settings: " + exception);
      }
   }
}
