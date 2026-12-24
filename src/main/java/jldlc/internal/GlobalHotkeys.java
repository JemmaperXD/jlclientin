package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.net.PartyManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import net.minecraft.client.Minecraft;

public final class GlobalHotkeys {
   public static final List<CommandBinding> ALL = List.of(
      new CommandBinding("hud", "Show HUD", () -> toggleSetting("HUD", HudManager.ENABLED)),
      new CommandBinding("waypoints", "Show waypoints", () -> toggleSetting(Localization.t("Waypoints"), WaypointStore.ENABLED)),
      new CommandBinding("waypoint.here", "Waypoint here", GlobalHotkeys::addWaypointHere),
      new CommandBinding("theme.light", "Light / dark theme", () -> {
         ThemeManager.toggleLight();
         hudNotify(Localization.t("Theme") + "  " + ThemeManager.shownName(ThemeManager.presetName()));
      }),
      new CommandBinding("theme.next", "Next theme", () -> {
         ThemeManager.cycle(1);
         hudNotify(Localization.t("Theme") + "  " + ThemeManager.shownName(ThemeManager.presetName()));
      }),
      new CommandBinding(
         "wallpaper.next",
         "Next wallpaper",
         () -> hudNotify(Localization.t("Wallpaper") + "  " + WallpaperManager.next())
      ),
      new CommandBinding(
         "music.toggle",
         "Play / pause music",
         () -> NowPlaying.command("toggle")
      ),
      new CommandBinding("music.next", "Next track", () -> NowPlaying.command("next")),
      new CommandBinding("friend", "Add / remove friend", KeyCodes.mouse(2), FriendList::toggleAimed),
      new CommandBinding("party.mark", "Party mark", KeyCodes.mouse(3), PartyManager::markKey)
   );

   public static CommandBinding friendKey() {
      for (CommandBinding hzq2 : ALL) {
         if (hzq2.id.equals("friend")) {
            return hzq2;
         }
      }

      throw new IllegalStateException("no friend hotkey");
   }

   public static CommandBinding partyMarkKey() {
      for (CommandBinding hzq2 : ALL) {
         if (hzq2.id.equals("party.mark")) {
            return hzq2;
         }
      }

      throw new IllegalStateException("no party mark hotkey");
   }

   private GlobalHotkeys() {
   }

   public static void run(int i) {
      for (CommandBinding hzq2 : ALL) {
         if (hzq2.key == i) {
            try {
               hzq2.action.run();
            } catch (RuntimeException runtimeException) {
               System.out.println("hotkey " + hzq2.name + " failed: " + runtimeException);
            }
         }
      }
   }

   public static List<String> boundTo(int i, String string) {
      ArrayList list = new ArrayList();
      if (i == -1) {
         return list;
      } else {
         for (Module module : Jldlc.getInstance().getModuleManager().getModules()) {
            if (module.getKey() == i && !module.getName().equals(string) && !module.getDisplayName().equals(string)) {
               list.add(module.getDisplayName());
            }

            for (Setting setting : module.getSettings()) {
               if (setting instanceof KeybindSetting keybindSetting && keybindSetting.get() == i && !keybindSetting.getName().equals(string)) {
                  list.add(module.getDisplayName() + " " + Localization.t(keybindSetting.getName()));
               }
            }
         }

         for (CommandBinding hzq2 : ALL) {
            if (hzq2.key == i && !hzq2.name.equals(string)) {
               list.add(Localization.t(hzq2.name));
            }
         }

         return list;
      }
   }

   private static void addWaypointHere() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null) {
         int i = WaypointStore.inWorld().size();
         String text = Localization.s("Waypoint ", "Метка ") + (i + 1);
         WaypointStore.add(text, client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ(), WaypointStore.COLORS[i % WaypointStore.COLORS.length]);
         hudNotify(
            Localization.s("Added ", "Добавлена ")
               + text
               + "  "
               + client.player.getBlockX()
               + " "
               + client.player.getBlockY()
               + " "
               + client.player.getBlockZ()
         );
      }
   }

   private static void toggleSetting(String string, BoolSetting boolSetting) {
      boolSetting.toggle();
      hudNotify(string + "  " + Localization.value(boolSetting.get() ? "On" : "Off").toLowerCase(Locale.ROOT));
   }

   private static void hudNotify(String string) {
      HudManager.notify("Jldlc", string);
   }

   static void load(Properties properties) {
      for (CommandBinding hzq2 : ALL) {
         try {
            hzq2.key = Integer.parseInt(properties.getProperty("hotkey." + hzq2.id, String.valueOf(hzq2.defaultKey)).trim());
         } catch (NumberFormatException numberFormatException) {
            hzq2.key = hzq2.defaultKey;
         }
      }
   }

   static void save(Properties properties) {
      for (CommandBinding hzq2 : ALL) {
         properties.setProperty("hotkey." + hzq2.id, String.valueOf(hzq2.key));
      }
   }
}
