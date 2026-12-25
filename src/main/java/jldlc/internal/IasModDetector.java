package jldlc.internal;

public final class IasModDetector {
   public static final String DOWNLOAD = "https://modrinth.com/mod/in-game-account-switcher/versions?g=1.21.11&l=fabric";
   private static Boolean cached;

   private IasModDetector() {
   }

   public static boolean available() {
      if (cached == null) {
         boolean flag;
         try {
            Class<?> fabric = Class.forName("net.fabricmc.loader.api.FabricLoader");
            Object instance = fabric.getMethod("getInstance").invoke(null);
            flag = (Boolean)fabric.getMethod("isModLoaded", String.class).invoke(instance, "ias");
            if (flag) {
               Class.forName("ru.vidtu.ias.config.IASStorage", false, IasModDetector.class.getClassLoader());
            }
         } catch (Throwable throwable) {
            flag = false;
         }

         cached = flag;
      }

      return cached;
   }
}
