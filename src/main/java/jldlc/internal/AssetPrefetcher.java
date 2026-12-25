package jldlc.internal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class AssetPrefetcher {
   private static final long TIME_BUDGET_SECONDS = 60L;
   private static final int THREADS = 6;
   private static final String[] BASE_ASSETS = new String[]{
      "menu/autumn.jpg",
      "menu/spring.jpg",
      "menu/summer.jpg",
      "menu/winter.jpg",
      "menu/waterfall.jpg",
      "menu/waterfall.png",
      "menu/furry-cherry.jpg",
      "avatars/cat.png",
      "avatars/monkey.png",
      "avatars/pug.png",
      "video/jl-dark.mp4",
      "video/jl-light.mp4",
      "video/jl-dark.jpg",
      "video/jl-light.jpg",
      "video/autumn-cats.jpg",
      "video/castle.jpg",
      "video/cherry.jpg",
      "video/elf.jpg",
      "video/farm.jpg",
      "video/flowers.jpg",
      "video/hsr-sky.jpg",
      "video/samurai.jpg",
      "video/snow.jpg",
      "video/sparkle.jpg",
      "sounds/weather/rain_heavy.ogg",
      "sounds/weather/rain_light.ogg",
      "sounds/weather/thunder_far_1.ogg",
      "sounds/weather/thunder_far_2.ogg",
      "sounds/weather/thunder_far_3.ogg",
      "sounds/weather/thunder_mid_1.ogg",
      "sounds/weather/thunder_mid_2.ogg",
      "sounds/weather/thunder_near_1.ogg",
      "sounds/weather/thunder_near_2.ogg",
      "sounds/weather/thunder_near_3.ogg",
      "sounds/weather/thunder_near_4.ogg",
      "captcha/digits.onnx",
      "wallpapers/alpine-night.jpg",
      "wallpapers/aurora.jpg",
      "wallpapers/bloom.jpg",
      "wallpapers/cats.jpg",
      "wallpapers/dunes.jpg",
      "wallpapers/dusk.jpg",
      "wallpapers/earthrise.jpg",
      "wallpapers/eclipse.jpg",
      "wallpapers/ember.jpg",
      "wallpapers/emerald-lake.jpg",
      "wallpapers/glacier-lake.jpg",
      "wallpapers/golden-sea.jpg",
      "wallpapers/hanami.jpg",
      "wallpapers/isles.jpg",
      "wallpapers/lanterns.jpg",
      "wallpapers/liquid.jpg",
      "wallpapers/milky-coast.jpg",
      "wallpapers/misty-pines.jpg",
      "wallpapers/nebula.jpg",
      "wallpapers/night-alley.jpg",
      "wallpapers/peaks.jpg",
      "wallpapers/prism.jpg",
      "wallpapers/sakura-night.jpg",
      "wallpapers/shibuya.jpg",
      "wallpapers/starfall.jpg",
      "wallpapers/starlit-lake.jpg",
      "wallpapers/tokyo-tower.jpg",
      "wallpapers/waves.jpg"
   };
   private static volatile boolean finished;
   private static final AtomicInteger loadedCount = new AtomicInteger();
   private static volatile int totalCount;

   private AssetPrefetcher() {
   }

   public static boolean done() {
      return finished;
   }

   public static String progress() {
      return loadedCount.get() + "/" + Math.max(totalCount, loadedCount.get());
   }

   public static int loaded() {
      return loadedCount.get();
   }

   public static int total() {
      return totalCount;
   }

   public static float fraction() {
      int i = totalCount;
      return finished ? 1.0F : (i <= 0 ? 0.0F : Math.min(1.0F, (float)loadedCount.get() / i));
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void run() {
      if (!finished) {
         long l = System.currentTimeMillis();
         ExecutorService executorService = Executors.newFixedThreadPool(6, runnable -> {
            Thread thread = new Thread(runnable, "jldlc prefetch");
            thread.setDaemon(true);
            return thread;
         });
         boolean flag = false /* VF: Semaphore variable */;

         label94: {
            try {
               flag = true;
               LinkedHashSet linkedHashSet = new LinkedHashSet<>(List.of(BASE_ASSETS));
               linkedHashSet.addAll(collectCosmetics(l));
               totalCount = linkedHashSet.size();
               ArrayList list = new ArrayList();

               for (String text : (Iterable<String>)(linkedHashSet)) {
                  list.add(executorService.submit(() -> {
                     try {
                        ModAssetStore.bytes(text);
                     } catch (Throwable var2x) {
                     }

                     loadedCount.incrementAndGet();
                  }));
               }

               for (Future future : (Iterable<Future>)(list)) {
                  long l2 = 60000L - (System.currentTimeMillis() - l);
                  if (l2 <= 0L) {
                     flag = false;
                     break label94;
                  }

                  try {
                     future.get(l2, TimeUnit.MILLISECONDS);
                  } catch (Throwable throwable) {
                  }
               }

               flag = false;
               break label94;
            } catch (Throwable throwable2) {
               System.out.println("[jldlc] prefetch stopped: " + throwable2);
               flag = false;
            } finally {
               if (flag) {
                  executorService.shutdownNow();
                  finished = true;
                  System.out
                     .println(
                        "[jldlc] assets ready "
                           + progress()
                           + " in "
                           + (System.currentTimeMillis() - l)
                           + " ms"
                     );
               }
            }

            executorService.shutdownNow();
            finished = true;
            System.out
               .println(
                  "[jldlc] assets ready "
                     + progress()
                     + " in "
                     + (System.currentTimeMillis() - l)
                     + " ms"
               );
            return;
         }

         executorService.shutdownNow();
         finished = true;
         System.out
            .println(
               "[jldlc] assets ready "
                  + progress()
                  + " in "
                  + (System.currentTimeMillis() - l)
                  + " ms"
            );
      }
   }

   private static Set<String> collectCosmetics(long l) {
      LinkedHashSet linkedHashSet = new LinkedHashSet();

      try {
         JsonObject json2 = fetchJson("cosmetics/index.json");
         if (json2 == null || !json2.has("items")) {
            return linkedHashSet;
         }

         linkedHashSet.add("cosmetics/index.json");

         for (JsonElement jsonElement : json2.getAsJsonArray("items")) {
            if (System.currentTimeMillis() - l > 30000L) {
               break;
            }

            String text = jsonElement.getAsString();
            linkedHashSet.add("cosmetics/" + text + ".json");
            linkedHashSet.add("cosmetics/thumbs/" + text + ".png");
            JsonObject json3 = fetchJson("cosmetics/" + text + ".json");
            if (json3 != null) {
               collectAssetPaths(json3, linkedHashSet);
               if (json3.has("video")
                  && json3.get("video").isJsonObject()
                  && json3.getAsJsonObject("video").has("name")) {
                  String text2 = json3.getAsJsonObject("video").get("name").getAsString();
                  linkedHashSet.add("video/" + text2 + ".jpg");
                  linkedHashSet.add("video/" + text2 + ".mp4");
               }
            }
         }
      } catch (Throwable throwable) {
         System.out.println("[jldlc] cosmetics list unavailable: " + throwable);
      }

      return linkedHashSet;
   }

   private static JsonObject fetchJson(String string) {
      try {
         return JsonParser.parseString(new String(ModAssetStore.bytes(string), StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (Throwable throwable) {
         return null;
      }
   }

   private static void collectAssetPaths(JsonElement jsonElement, Set<String> set) {
      if (jsonElement != null && !jsonElement.isJsonNull()) {
         if (jsonElement.isJsonObject()) {
            for (Entry entry : jsonElement.getAsJsonObject().entrySet()) {
               collectAssetPaths((JsonElement)entry.getValue(), set);
            }
         } else if (jsonElement.isJsonArray()) {
            for (JsonElement jsonElement2 : jsonElement.getAsJsonArray()) {
               collectAssetPaths(jsonElement2, set);
            }
         } else if (jsonElement.isJsonPrimitive() && jsonElement.getAsJsonPrimitive().isString()) {
            String text = jsonElement.getAsString().trim();
            String text2 = text.toLowerCase(Locale.ROOT);
            if (text2.endsWith(".png")
               || text2.endsWith(".jpg")
               || text2.endsWith(".mp4")
               || text2.endsWith(".ogg")
               || text2.endsWith(".json")
               || text2.endsWith(".webm")) {
               while (text.startsWith("/")) {
                  text = text.substring(1);
               }

               if (text.startsWith("jldlc/")) {
                  text = text.substring("jldlc/".length());
               }

               set.add(text.startsWith("cosmetics/") ? text : "cosmetics/" + text);
            }
         }
      }
   }
}
