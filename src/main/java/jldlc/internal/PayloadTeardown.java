package jldlc.internal;

import jldlc.Jldlc;
import jldlc.bot.BotScreen;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.screens.AltManagerScreen;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.HudEditorScreen;
import jldlc.gui.screens.LanguageScreen;
import jldlc.gui.screens.MainMenuScreen;
import jldlc.gui.screens.WelcomeScreen;
import jldlc.gui.screens.WheelScreen;
import jldlc.modules.misc.ChatTweaks;
import jldlc.modules.render.ItemPhysics;
import jldlc.modules.render.NoRender;
import jldlc.net.LyricsRepository;
import jldlc.net.PartyManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Complete payload-side Panic teardown. Runs on the render thread when
 * possible so Minecraft registries, screens and textures are mutated safely.
 */
public final class PayloadTeardown {
   private PayloadTeardown() {
   }

   public static void run(Minecraft client) {
      // Remove payload objects/classes from vanilla game fields before the
      // loader is closed. Otherwise Minecraft later calls into unloaded payload
      // classes (for example ChatTweaks' MergingChatList or hand renderer).
      runQuietly(ChatTweaks::restore);
      runQuietly(() -> MetricsRecorderHook.restore(client));
      runQuietly(() -> CustomHandRenderer.restore(client));
      runQuietly(NoRender::restoreFogRules);
      runQuietly(VanillaCloudHider::restoreAll);

      // Stop all payload-owned work first.
      runQuietly(PartyManager::leave);
      runQuietly(TrainingCoordinator::stop);
      runQuietly(() -> PacketGateManager.setActive(false));
      runQuietly(OptionOverride::releaseAll);
      runQuietly(() -> NarratorKeyInterceptor.shutdown(client));
      runQuietly(NowPlaying::shutdown);
      runQuietly(ClientSoundPlayer::shutdown);
      runQuietly(WeatherSoundEngine::shutdown);
      runQuietly(LyricsRepository::shutdown);
      runQuietly(() -> BotManager.get().shutdown());
      runQuietly(BotCameraRenderer::shutdown);
      runQuietly(MenuArtCache::shutdown);
      runQuietly(WallpaperManager::shutdown);
      runQuietly(AnimatedLogoRenderer::shutdown);
      runQuietly(ModAssetStore::shutdown);
      runQuietly(Cosmetics::clearAll);
      runQuietly(() -> HudManager.ENABLED.set(false));
      runQuietly(EntityFxRenderer::restoreVanilla);
      runQuietly(BloomGradePass::release);
      runQuietly(CloudRenderer::release);
      runQuietly(MotionBlurRenderer::release);
      runQuietly(ShatterGpuRenderer::release);
      runQuietly(SkyShaderRenderer::release);
      runQuietly(VolumetricFogRenderer::release);
      runQuietly(WeatherRenderer::release);
      runQuietly(VideoWallpaper::stopAll);
      runQuietly(() -> CameraHook.uninstall(client));
      runQuietly(() -> MenuBackdropRenderer.uninstall(client));
      if (client != null) {
         runQuietly(() -> SilentInventoryClicker.close(client));
         if (client.getOverlay() != null && client.getOverlay().getClass().getClassLoader() == Lifecycle.payloadLoader()) {
            runQuietly(() -> client.setOverlay(null));
         }
      }

      // Step 3 and 4: executors/threads, timers, tracked ThreadLocals, hooks.
      runQuietly(Lifecycle::shutdownAll);

      // Step 5: Fabric events, HUD layers, entity renderers, textures and network handlers.
      ClassLoader loader = Lifecycle.payloadLoader();
      int events = FabricCleanup.unregisterEvents(loader);
      int hud = FabricCleanup.cleanupHud(loader);
      int renderers = FabricCleanup.cleanupEntityRenderers(loader);
      runQuietly(ItemPhysics::uninstall);
      if (client != null) {
         runQuietly(() -> {
            Minecraft current = Minecraft.getInstance();
            if (current != null) {
               current.getEntityRenderDispatcher().onResourceManagerReload(current.getResourceManager());
            }
         });
         runQuietly(() -> FabricCleanup.cleanupTextures(loader));
         runQuietly(() -> FabricCleanup.cleanupNetwork(client));
         // Replace payload screens only after event listeners are gone, so the
         // fresh TitleScreen doesn't get payload renderables attached.
         if (ours(client.screen)) {
            runQuietly(() -> client.setScreen(client.level == null ? new TitleScreen() : null));
         }
      }

      runQuietly(() -> Jldlc.getInstance().teardown());
      runQuietly(JLog::flush);
      JLog.out.println(
         "[jldlc] payload disabled: events=" + events + " hud=" + hud + " renderers=" + renderers
      );
   }

   private static boolean ours(Screen screen) {
      return screen instanceof ClickGuiScreen
         || screen instanceof MainMenuScreen
         || screen instanceof HudEditorScreen
         || screen instanceof BotScreen
         || screen instanceof AltManagerScreen
         || screen instanceof WheelScreen
         || screen instanceof WelcomeScreen
         || screen instanceof LanguageScreen;
   }

   private static void runQuietly(Runnable action) {
      try {
         action.run();
      } catch (Throwable ignored) {
      }
   }
}
