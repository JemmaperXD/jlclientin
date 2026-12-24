package jldlc.internal;

public final class RouteStatus {
   private static final long TTL_MS = 160L;
   private static volatile WalkTrackBuilder activeRoute;
   private static volatile int index;
   private static volatile boolean guiding;
   private static volatile boolean working;
   private static volatile boolean showRoute;
   private static volatile String moduleName = "";
   private static volatile long publishedAt;

   private RouteStatus() {
   }

   public static void publish(WalkTrackBuilder arg, int i, boolean bl, boolean bl2, boolean bl3, String string) {
      activeRoute = arg;
      index = i;
      guiding = bl;
      working = bl2;
      showRoute = bl3;
      moduleName = string;
      publishedAt = System.currentTimeMillis();
   }

   public static void clear() {
      activeRoute = null;
      guiding = false;
      working = false;
      showRoute = false;
      publishedAt = 0L;
   }

   private static boolean isFresh() {
      return System.currentTimeMillis() - publishedAt < 160L;
   }

   public static WalkTrackBuilder route() {
      return isFresh() ? activeRoute : null;
   }

   public static int at() {
      return index;
   }

   public static boolean guiding() {
      return isFresh() && guiding;
   }

   public static boolean working() {
      return isFresh() && working;
   }

   public static boolean visible() {
      return isFresh() && activeRoute != null && (guiding || showRoute);
   }

   public static String module() {
      return isFresh() ? moduleName : "";
   }
}
