package jldlc.splash;

import jldlc.internal.JLog;
import com.mojang.blaze3d.systems.RenderSystem;
import jldlc.cosmetic.CosmeticItem;
import jldlc.cosmetic.Cosmetics;
import jldlc.internal.AssetPrefetcher;
import jldlc.internal.WarmupSteps;
import jldlc.internal.FontFace;
import jldlc.internal.Localization;
import jldlc.internal.Lifecycle;
import jldlc.net.CloudStore;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.client.gui.screens.Overlay;

public final class ClientLoad implements ReloadInstance {
   private static final long FRAME_BUDGET_NS = 7000000L;
   private static final long STEP_MAX_MS = 6000L;
   private static final long WARM_MAX_MS = 25000L;
   public static final ClientLoad INSTANCE = new ClientLoad();
   private static volatile ClientLoad.Phase phase = ClientLoad.Phase.DOWNLOAD;
   private static final CompletableFuture<Void> DONE = new CompletableFuture<>();
   private static final Deque<BooleanSupplier> STEPS = new ArrayDeque<>();
   private static int stepsTotal;
   private static int stepsDone;
   private static long stepSince;
   private static long warmSince;
   private static volatile boolean started;
   private static volatile boolean shown;
   private static volatile boolean fallback;
   private static volatile String stage = "";

   private ClientLoad() {
   }

   public static synchronized void start(Runnable boot, boolean overlay) {
      if (!started) {
         started = true;
         Lifecycle.startThread("jldlc loading", () -> run(boot, overlay));
      }
   }

   private static void run(Runnable boot, boolean overlay) {
      stage = Localization.chosen() && !Localization.ru() ? "Downloading files" : "Скачиваем файлы";
      Thread files = Lifecycle.startThread("jldlc prefetch", AssetPrefetcher::run);

      while (files.isAlive() && !Lifecycle.isStopping()) {
         Minecraft mc = Minecraft.getInstance();
         if (overlay && mc != null && mc.getWindow() != null && !shown && !fallback) {
            mc.execute(() -> show(mc));
         }

         try {
            files.join(100L);
         } catch (InterruptedException interruptedException2) {
            Thread.currentThread().interrupt();
            return;
         }
      }
      if (Lifecycle.isStopping()) {
         return;
      }

      try {
         CloudStore.ensureLoaded();
      } catch (Throwable throwable2) {
      }

      try {
         Cosmetics.items();
      } catch (Throwable throwable) {
         JLog.out.println("[jldlc] cosmetics list not ready: " + throwable);
      }

      Minecraft mc = Minecraft.getInstance();

      for (int i = 0; mc == null && i < 1200; i++) {
         try {
            Thread.sleep(100L);
         } catch (InterruptedException interruptedException) {
            return;
         }

         mc = Minecraft.getInstance();
      }

      if (mc != null) {
         phase = ClientLoad.Phase.BOOT;
         stage = Localization.chosen() && !Localization.ru() ? "Starting the client" : "Запускаем клиент";
         Minecraft client = mc;
         client.execute(() -> {
            if (Lifecycle.isStopping()) {
               return;
            }
            try {
               if (overlay) {
                  show(client);
               }

               boot.run();
            } catch (Throwable var7x) {
               JLog.out.println("[jldlc] boot failed: " + var7x);
               var7x.printStackTrace();
            } finally {
               if (overlay && !shown) {
                  fallback = true;
                  Splash.requestAfterInject();
               }

               warmUp();
            }
         });
      }
   }

   private static void show(Minecraft mc) {
      if (!shown && !fallback && phase != ClientLoad.Phase.DONE) {
         Overlay current = mc.getOverlay();
         if (current == null) {
            shown = true;
            mc.setOverlay(new JldlcSplash(mc, INSTANCE, ClientLoad::ignore, true, true));
         }
      }
   }

   private static void ignore(Optional<Throwable> result) {
   }

   private static void warmUp() {
      List<BooleanSupplier> steps = new ArrayList<>();

      try {
         WarmupSteps.steps(steps);
      } catch (Throwable throwable) {
         JLog.out.println("[jldlc] menu warm-up skipped: " + throwable);
      }

      try {
         for (CosmeticItem it : Cosmetics.items()) {
            steps.add(() -> {
               Cosmetics.warm(it);
               return true;
            });
         }
      } catch (Throwable throwable2) {
         JLog.out.println("[jldlc] cosmetics warm-up skipped: " + throwable2);
      }

      STEPS.addAll(steps);
      stepsTotal = STEPS.size();
      stepsDone = 0;
      warmSince = System.currentTimeMillis();
      stepSince = warmSince;
      stage = !Localization.ru() && Localization.chosen() ? "Preparing cosmetics and menus" : "Готовим косметику и меню";
      phase = ClientLoad.Phase.WARM;
      if (STEPS.isEmpty()) {
         finish();
      }
   }

   public static void frame() {
      if (phase == ClientLoad.Phase.WARM && RenderSystem.isOnRenderThread()) {
         long start = System.nanoTime();
         long now = System.currentTimeMillis();
         if (now - warmSince > 25000L) {
            JLog.out.println("[jldlc] warm-up cut short, " + STEPS.size() + " left for first use");
            STEPS.clear();
         }

         while (!STEPS.isEmpty() && System.nanoTime() - start < 7000000L) {
            BooleanSupplier step = STEPS.peekFirst();

            boolean finished;
            try {
               finished = step.getAsBoolean();
            } catch (Throwable throwable) {
               finished = true;
            } finally {
               FontFace.setRenderScale(1.0F);
            }

            if (!finished && System.currentTimeMillis() - stepSince <= 6000L) {
               STEPS.pollFirst();
               STEPS.addLast(step);
               if (STEPS.size() == 1) {
                  break;
               }
            } else {
               STEPS.pollFirst();
               stepsDone++;
               stepSince = System.currentTimeMillis();
            }
         }

         if (STEPS.isEmpty()) {
            finish();
         }
      }
   }

   private static void finish() {
      if (phase != ClientLoad.Phase.DONE) {
         phase = ClientLoad.Phase.DONE;
         stage = "";
         JLog.out
            .println("[jldlc] client ready, " + stepsDone + "/" + stepsTotal + " things warmed up in " + (System.currentTimeMillis() - warmSince) + " ms");
         DONE.complete(null);
      }
   }

   public static boolean isLoaded() {
      return phase == ClientLoad.Phase.DONE;
   }

   public static String stage() {
      return stage;
   }

   public static float fraction() {
      return switch (phase) {
         case DOWNLOAD -> 0.7F * AssetPrefetcher.fraction();
         case BOOT -> 0.74F;
         case WARM -> 0.76F + 0.24F * (stepsTotal <= 0 ? 1.0F : (float)stepsDone / stepsTotal);
         case DONE -> 1.0F;
      };
   }

   public CompletableFuture<?> done() {
      return DONE;
   }

   public float getActualProgress() {
      return fraction();
   }

   private static enum Phase {
      DOWNLOAD,
      BOOT,
      WARM,
      DONE;
   }
}
