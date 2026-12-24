package jldlc.util;

/**
 * Local-only loader info stub: this build performs no auth, reads no launcher
 * files and stores no credentials.
 */
public final class LoaderInfo {
   private LoaderInfo() {
   }

   public static void boot() {
   }

   public static String login() {
      return "ProgrammData";
   }

   public static long uid() {
      return 0L;
   }

   public static String token() {
      return "";
   }

   public static String api() {
      return "";
   }

   public static String combo() {
      return null;
   }

   public static byte[] encKey() {
      return null;
   }
}
