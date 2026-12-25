package jldlc.internal;

import jldlc.offline.LocalAssets;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public final class ModAssetStore {
   private static final long MAX_CACHE_BYTES = 314572800L;
   private static final long euo = 50331648L;
   private static final int eup = 4;
   private static final Pattern PATH_PATTERN = Pattern.compile(
      "^[A-Za-z0-9][A-Za-z0-9._/-]{0,255}$"
   );
   private static final Map<String, byte[]> cache = new LinkedHashMap<>(32, 0.75F, true);
   private static long cacheBytes;
   private static final ConcurrentHashMap<String, Future<byte[]>> eut = new ConcurrentHashMap<>();

   private ModAssetStore() {
   }

   public static String base() {
      return "";
   }

   private static String sanitizePath(String text) {
      if (text == null) {
         return "";
      } else {
         String text2 = text.replace('\\', '/').trim();

         while (text2.startsWith("/")) {
            text2 = text2.substring(1);
         }

         if (text2.startsWith("jldlc/")) {
            text2 = text2.substring("jldlc/".length());
         }

         if (!PATH_PATTERN.matcher(text2).matches()) {
            return "";
         } else {
            for (String text3 : text2.split("/")) {
               if (text3.isEmpty() || text3.equals(".") || text3.equals("..")) {
                  return "";
               }
            }

            return text2;
         }
      }
   }

   private static byte[] getCached(String text) {
      synchronized (cache) {
         return cache.get(text);
      }
   }

   private static void store(String text, byte[] bs) {
      synchronized (cache) {
         byte[] bs2 = cache.put(text, bs);
         if (bs2 != null) {
            cacheBytes -= bs2.length;
         }

         cacheBytes += bs.length;

         while (cacheBytes > 314572800L && cache.size() > 1) {
            Entry entry = cache.entrySet().iterator().next();
            cache.remove(entry.getKey());
            cacheBytes = cacheBytes - ((byte[])entry.getValue()).length;
         }
      }
   }

   public static byte[] bytes(String text) throws IOException {
      return LocalAssets.bytes(text);
   }

   public static void preload(String text, Consumer<byte[]> consumer) {
      try {
         byte[] data = bytes(sanitizePath(text));
         if (consumer != null) {
            consumer.accept(data);
         }
      } catch (IOException iOException) {
      }
   }

   public static InputStream open(String text) throws IOException {
      return new ByteArrayInputStream(bytes(text));
   }

   public static void shutdown() {
      synchronized (cache) {
         cache.clear();
         cacheBytes = 0L;
      }
      for (Future<byte[]> future : eut.values()) {
         try {
            future.cancel(true);
         } catch (Throwable ignored) {
         }
      }
      eut.clear();
   }
}
