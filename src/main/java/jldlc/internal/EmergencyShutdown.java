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
import jldlc.payload.PayloadMain;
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
         // 1. Stop the injected tick bridge immediately.
         runQuietly(PayloadMain::clearBridge);

         // Flush settings before the module graph is disabled.
         runQuietly(ConfigManager::autoSaveLater);
         runQuietly(MenuSettingsStore::saveLater);
         runQuietly(AsyncFileWriter::flush);

         triggered = true;
         triggeredAt = System.currentTimeMillis();

         // 2. Disable every module (calls each module's onDisable()).
         runQuietly(() -> {
            ModuleManager manager = Jldlc.getInstance().getModuleManager();
            if (manager != null) {
               for (Module module : manager.getModules()) {
                  runQuietly(() -> module.setEnabledSilently(false));
               }
            }
         });

         // 3-5. Executors, threads, ThreadLocals, events and registries.
         Minecraft client = Minecraft.getInstance();
         if (client != null && !client.isSameThread()) {
            java.util.concurrent.CompletableFuture<Void> done = new java.util.concurrent.CompletableFuture<>();
            runQuietly(() -> client.execute(() -> {
               try {
                  PayloadTeardown.run(client);
               } finally {
                  done.complete(null);
               }
            }));
            try {
               done.get(4L, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Throwable ignored) {
               PayloadTeardown.run(client);
            }
         } else {
            PayloadTeardown.run(client);
         }

         // 6-8. Ask the agent to remove the transformer, restore bytecode and close the loader.
         runQuietly(PayloadMain::requestUnhook);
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
