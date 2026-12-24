package jldlc.internal;

import jldlc.Jldlc;
import jldlc.bot.BotScreen;
import jldlc.config.ConfigManager;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.screens.AltManagerScreen;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.HudEditorScreen;
import jldlc.gui.screens.LanguageScreen;
import jldlc.gui.screens.MainMenuScreen;
import jldlc.gui.screens.WelcomeScreen;
import jldlc.gui.screens.WheelScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.net.PartyManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class EmergencyShutdown {
   private static volatile boolean triggered;
   private static volatile long triggeredAt;

   private EmergencyShutdown() {
   }

   public static boolean armed() {
      return triggered;
   }

   public static long since() {
      return triggeredAt;
   }

   public static synchronized void trigger() {
      if (!triggered) {
         runQuietly(ConfigManager::autoSaveLater);
         runQuietly(MenuSettingsStore::saveLater);
         triggered = true;
         triggeredAt = System.currentTimeMillis();
         Minecraft client = Minecraft.getInstance();
         runQuietly(() -> {
            ModuleManager var0x = Jldlc.getInstance().getModuleManager();
            if (var0x != null) {
               for (Module module : var0x.getModules()) {
                  runQuietly(() -> module.setEnabledSilently(false));
               }
            }
         });
         runQuietly(() -> HudManager.ENABLED.set(false));
         runQuietly(Cosmetics::clearAll);
         runQuietly(PartyManager::leave);
         runQuietly(TrainingCoordinator::stop);
         runQuietly(() -> PacketGateManager.setActive(false));
         runQuietly(OptionOverride::releaseAll);
         runQuietly(() -> NarratorKeyInterceptor.shutdown(client));
         runQuietly(NowPlaying::shutdown);
         runQuietly(ClientSoundPlayer::shutdown);
         runQuietly(WeatherSoundEngine::shutdown);
         if (client != null) {
            client.execute(() -> {
               runQuietly(() -> MenuBackdropRenderer.uninstall(client));
               runQuietly(() -> CameraHook.uninstall(client));
               runQuietly(EntityFxRenderer::restoreVanilla);
               runQuietly(VideoWallpaper::stopAll);
               runQuietly(() -> {
                  if (ours(client.screen)) {
                     client.setScreen(client.level == null ? new TitleScreen() : null);
                  }
               });
            });
         }
      }
   }

   public static boolean ours(Screen arg) {
      return arg instanceof ClickGuiScreen
         || arg instanceof MainMenuScreen
         || arg instanceof HudEditorScreen
         || arg instanceof BotScreen
         || arg instanceof AltManagerScreen
         || arg instanceof WheelScreen
         || arg instanceof WelcomeScreen
         || arg instanceof LanguageScreen;
   }

   public static void shut(Minecraft arg, Screen arg2) {
      arg.schedule(() -> {
         if (arg.screen == arg2) {
            arg.setScreen(arg.level == null ? new TitleScreen() : null);
         }
      });
   }

   private static void runQuietly(Runnable runnable) {
      try {
         runnable.run();
      } catch (Throwable throwable) {
      }
   }
}
