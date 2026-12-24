package jldlc.internal;

import net.fabricmc.loader.api.FabricLoader;

public final class IasModDetector {
   public static final String DOWNLOAD = "https://modrinth.com/mod/in-game-account-switcher/versions?g=1.21.11&l=fabric";
   private static Boolean cached;

   private IasModDetector() {
   }

   public static boolean available() {
      if (cached == null) {
         boolean flag;
         try {
            flag = FabricLoader.getInstance().isModLoaded("ias");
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
