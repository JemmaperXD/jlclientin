package jldlc.net;

import java.awt.image.BufferedImage;

/**
 * Remote avatar download is disabled in this build: no network access is performed.
 */
public final class AvatarCache {
   private static volatile BufferedImage image;
   private static volatile String etag = "";
   private static volatile boolean known;
   private static volatile int version;

   private AvatarCache() {
   }

   public static BufferedImage image() {
      return image;
   }

   public static String etag() {
      return etag;
   }

   public static boolean known() {
      return known;
   }

   public static int version() {
      return version;
   }

   public static void boot() {
   }

   public static void refresh() {
   }
}
