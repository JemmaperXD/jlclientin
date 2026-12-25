package jldlc.splash;

import jldlc.internal.JLog;
import jldlc.gui.screens.MainMenuScreen;
import jldlc.internal.MenuBackdropRenderer;
import jldlc.internal.MenuArtCache;
import jldlc.internal.MenuSceneRenderer;
import jldlc.internal.MenuBackground;
import jldlc.internal.WordmarkRenderer;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.VideoWallpaper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.TitleScreen;

public final class Splash {
   private static final boolean ENABLED = !"false".equalsIgnoreCase(System.getProperty("jldlc.splash"));
   public static final boolean MENU = !"false".equalsIgnoreCase(System.getProperty("jldlc.menu"));
   private static volatile boolean pending;
   private static boolean requested;
   private static boolean lookedUp;
   private static Field reloadField;
   private static Field handlerField;
   private static Field reloadingField;
   private static Field completeField;
   private static int idle;
   private static int artWait;
   private static boolean failed;

   private Splash() {
   }

   public static synchronized void requestAfterInject() {
      if (!requested) {
         requested = true;
         pending = true;
      }
   }

   public static boolean pending() {
      return pending;
   }

   public static void preview(Minecraft mc, float seconds, boolean injected) {
      final long start = System.nanoTime();
      final CompletableFuture<Void> done = new CompletableFuture<>();
      ReloadInstance fake = new ReloadInstance() {
         public CompletableFuture<?> done() {
            if (!done.isDone() && this.getActualProgress() >= 1.0F) {
               done.complete(null);
            }

            return done;
         }

         public float getActualProgress() {
            return Math.min(1.0F, (float)(System.nanoTime() - start) / 1.0E9F / seconds);
         }
      };
      mc.setOverlay(new JldlcSplash(mc, fake, result -> {}, true, injected));
   }

   public static void tick(Minecraft mc) {
      if (ENABLED && !failed) {
         try {
            Overlay overlay = mc.getOverlay();
            boolean artReady = !pending || MenuArtCache.decoded(MenuBackground.selected().key) || ++artWait > 40;
            if (pending && artReady) {
               artWait = 0;
               if (overlay == null) {
                  pending = false;
                  mc.reloadResourcePacks();
                  adopt(mc, true);
               } else if (overlay instanceof JldlcSplash splash) {
                  pending = false;
                  splash.markInjected();
               } else if (overlay instanceof LoadingOverlay) {
                  pending = false;
                  adopt(mc, true);
               }
            } else if (overlay instanceof LoadingOverlay && !(overlay instanceof JldlcSplash)) {
               adopt(mc, false);
            }

            if (mc.getOverlay() instanceof JldlcSplash) {
               idle = 0;
            } else {
               ClientLoad.frame();
               if (idle < 100 && ++idle == 4) {
                  JldlcSplash.release();
               }
            }

            JldlcSplash.collectReleased();
            MenuSceneRenderer.collect();
            VideoWallpaper.tick();
            WordmarkRenderer.collectClosed();
            if (MENU) {
               MenuBackdropRenderer.tick(mc);
            }

            if (mc.getOverlay() == null && mc.screen instanceof TitleScreen && MENU && !pending) {
               mc.setScreen(new MainMenuScreen());
            }
         } catch (Throwable throwable) {
            failed = true;
            JLog.out.println("splash disabled: " + throwable);
         }
      } else {
         ClientLoad.frame();
      }
   }

   private static void adopt(Minecraft mc, boolean injected) throws IllegalAccessException {
      if (mc.getOverlay() instanceof LoadingOverlay vanilla && !(vanilla instanceof JldlcSplash)) {
         lookup();
         if (reloadField != null && handlerField != null) {
            if (completeField == null || completeField.getLong(vanilla) == -1L) {
               ReloadInstance reload = (ReloadInstance)reloadField.get(vanilla);
               Consumer<Optional<Throwable>> handler = (Consumer<Optional<Throwable>>)handlerField.get(vanilla);
               boolean reloading = reloadingField == null || reloadingField.getBoolean(vanilla);
               if (reload != null && handler != null) {
                  mc.setOverlay(new JldlcSplash(mc, reload, handler, reloading, injected));
               }
            }
         }
      }
   }

   private static void lookup() {
      if (!lookedUp) {
         lookedUp = true;

         for (Field f : LoadingOverlay.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers())) {
               Class<?> type = f.getType();
               if (type == ReloadInstance.class) {
                  reloadField = f;
               } else if (type == Consumer.class) {
                  handlerField = f;
               } else {
                  if (type != boolean.class) {
                     continue;
                  }

                  reloadingField = f;
               }

               f.setAccessible(true);
            }
         }

         completeField = MappedFieldAccess.find(LoadingOverlay.class, "net.minecraft.class_425", "field_17771", "J");
      }
   }
}
