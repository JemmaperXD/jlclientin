package jldlc.internal;

import java.io.IOException;
import java.io.InputStream;

public final class ModResourceOpener {
   private static final String[] EMBEDDED_PREFIXES = new String[]{
      "/jldlc/video/",
      "/jldlc/cosmetics/",
      "/jldlc/wallpapers/",
      "/jldlc/menu/",
      "/jldlc/avatars/",
      "/jldlc/captcha/",
      "/jldlc/sounds/weather/"
   };

   private ModResourceOpener() {
   }

   private static boolean isSafePath(String string) {
      return string != null
         && string.length() <= 512
         && !string.contains("..")
         && !string.contains("\\")
         && !string.contains("//");
   }

   public static InputStream open(String string) throws IOException {
      for (String text : EMBEDDED_PREFIXES) {
         if (string.startsWith(text)) {
            return ModAssetStore.open(string);
         }
      }

      if (!isSafePath(string)) {
         throw new IOException("bad resource path");
      } else {
         InputStream inputStream = ModResourceOpener.class.getResourceAsStream(string);
         if (inputStream == null) {
            throw new IOException("missing " + string);
         } else {
            return inputStream;
         }
      }
   }

   public static byte[] bytes(String string) throws IOException {
      for (String text : EMBEDDED_PREFIXES) {
         if (string.startsWith(text)) {
            return ModAssetStore.bytes(string);
         }
      }

      if (!isSafePath(string)) {
         throw new IOException("bad resource path");
      } else {
         byte[] bs;
         try (InputStream inputStream = ModResourceOpener.class.getResourceAsStream(string)) {
            if (inputStream == null) {
               throw new IOException("missing " + string);
            }

            bs = inputStream.readAllBytes();
         }

         return bs;
      }
   }
}
