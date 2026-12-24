package jldlc.net;

import jldlc.internal.CloudConfig;
import jldlc.internal.ApiResponse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jldlc.offline.LocalState;
import jldlc.util.LoaderInfo;
import java.io.IOException;
import java.util.Base64;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class CloudStore {
   private static final long ewm = 5000L;
   private static final long ewn = 1500L;
   private static final Map<String, String> slots = new ConcurrentHashMap<>();
   private static final Map<String, CloudConfig> configMap = new ConcurrentHashMap<>();
   private static final Set<String> dirtySlots = new HashSet<>();
   private static final Set<String> dirtyConfigs = new HashSet<>();
   private static final Set<String> deletedConfigs = new HashSet<>();
   private static final Object lock = new Object();
   private static volatile boolean initialized;
   private static volatile boolean onlineMode;
   private static final CountDownLatch initLatch = new CountDownLatch(1);

   private CloudStore() {
   }

   public static synchronized void init() {
      if (!initialized) {
         initialized = true;
         onlineMode = false;
         initLatch.countDown();
         LocalState.init();
      } else {
         LocalState.init();
      }
   }

   public static boolean online() {
      return onlineMode;
   }

   public static Map<String, String> localSlots() {
      return slots;
   }

   public static Map<String, CloudConfig> localConfigs() {
      return configMap;
   }

   public static void ensureLoaded() {
      if (!initialized) {
         init();
      }

      try {
         initLatch.await(5000L, TimeUnit.MILLISECONDS);
      } catch (InterruptedException interruptedException) {
         Thread.currentThread().interrupt();
      }
   }

   private static void exf() {
   }

   private static boolean isSlotDirty(String text) {
      synchronized (lock) {
         return dirtySlots.contains(text);
      }
   }

   private static boolean isConfigDirty(String text) {
      synchronized (lock) {
         return dirtyConfigs.contains(text) || deletedConfigs.contains(text);
      }
   }

   public static String get(String text) {
      ensureLoaded();
      return slots.get(text);
   }

   public static void put(String text, String text2) {
      slots.put(text, text2);
      if (!onlineMode) {
         LocalState.save();
      } else {
         synchronized (lock) {
            dirtySlots.add(text);
            exi();
         }

         LocalState.save();
      }
   }

   public static void putAlone(String text, String text2) {
      slots.put(text, text2);
      LocalState.save();
   }

   public static long sizeOf(String text) {
      ensureLoaded();
      long l = 0L;

      for (Entry entry : slots.entrySet()) {
         if (((String)entry.getKey()).startsWith(text)) {
            l += ((String)entry.getValue()).length();
         }
      }

      return l;
   }

   public static byte[] getBytes(String text) {
      String text2 = get(text);
      if (text2 == null) {
         return null;
      } else {
         try {
            return Base64.getDecoder().decode(text2.trim());
         } catch (RuntimeException runtimeException) {
            return null;
         }
      }
   }

   public static void putBytes(String text, byte[] bs) {
      put(text, Base64.getEncoder().encodeToString(bs));
   }

   public static Set<String> configNames() {
      ensureLoaded();
      return new TreeSet<>(configMap.keySet());
   }

   public static Map<String, CloudConfig> configs() {
      ensureLoaded();
      return Map.copyOf(configMap);
   }

   public static boolean hasConfig(String text) {
      ensureLoaded();
      return text != null && configMap.containsKey(text);
   }

   public static String getConfig(String text) {
      ensureLoaded();
      CloudConfig evy2 = configMap.get(text);
      return evy2 == null ? null : evy2.data();
   }

   public static void putConfig(String text, String text2, int i, int i2) {
      configMap.put(text, new CloudConfig(text2, i, i2, System.currentTimeMillis() / 1000L));
      if (!onlineMode) {
         LocalState.save();
      } else {
         synchronized (lock) {
            dirtyConfigs.add(text);
            deletedConfigs.remove(text);
            exi();
         }

         LocalState.save();
      }
   }

   public static void deleteConfig(String text) {
      configMap.remove(text);
      if (!onlineMode) {
         LocalState.save();
      } else {
         synchronized (lock) {
            dirtyConfigs.remove(text);
            deletedConfigs.add(text);
            exi();
         }

         LocalState.save();
      }
   }

   public static void renameConfig(String text, String text2) {
      CloudConfig evy2 = configMap.remove(text);
      if (evy2 == null) {
         LocalState.save();
      } else {
         configMap.put(text2, new CloudConfig(evy2.data(), evy2.enabled(), evy2.modules(), System.currentTimeMillis() / 1000L));
         if (!onlineMode) {
            LocalState.save();
         } else {
            synchronized (lock) {
               dirtyConfigs.add(text2);
               dirtyConfigs.remove(text);
               deletedConfigs.add(text);
               deletedConfigs.remove(text2);
               exi();
            }

            LocalState.save();
         }
      }
   }

   private static void exi() {
   }

   private static void exj() {
   }

   public static CompletableFuture<ApiResponse> call(String text, JsonObject json) {
      return CompletableFuture.failedFuture(new IOException("offline"));
   }

   public static void flushNow() {
      LocalState.save();
   }
}
