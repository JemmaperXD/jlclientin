package jldlc.net;

import jldlc.internal.CloudFileEntry;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Cloud storage (neuro) is disabled in this build: no network access is performed.
 */
public final class CloudFiles {
   private CloudFiles() {
   }

   public static boolean online() {
      return false;
   }

   public static CompletableFuture<List<CloudFileEntry>> list(String prefix) {
      return CompletableFuture.completedFuture(List.of());
   }

   public static CompletableFuture<byte[]> get(String key) {
      return CompletableFuture.completedFuture(null);
   }

   public static CompletableFuture<Boolean> put(String key, byte[] data, Map<String, String> meta) {
      return CompletableFuture.completedFuture(false);
   }

   public static CompletableFuture<Boolean> delete(Collection<String> keys, String prefix) {
      return CompletableFuture.completedFuture(false);
   }

   public static String meta(Map<String, String> meta) {
      if (meta == null || meta.isEmpty()) {
         return "";
      }
      StringBuilder sb = new StringBuilder();
      for (Map.Entry<String, String> e : meta.entrySet()) {
         if (sb.length() > 0) {
            sb.append(';');
         }
         sb.append(e.getKey()).append('=').append(e.getValue());
      }
      return sb.toString();
   }

   public static Map<String, String> parseMeta(String raw) {
      if (raw == null || raw.isEmpty()) {
         return Collections.emptyMap();
      }
      Map<String, String> out = new java.util.LinkedHashMap<>();
      for (String part : raw.split(";")) {
         int eq = part.indexOf('=');
         if (eq > 0) {
            out.put(part.substring(0, eq), part.substring(eq + 1));
         }
      }
      return out;
   }
}
