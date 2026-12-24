package jldlc.internal;

/**
 * Anti-debug / anti-tamper checks are disabled in this build.
 */
public final class AntiDebug {
   private AntiDebug() {
   }

   public static void boot() {
   }

   public static void tick() {
   }

   public static void tripFromCallerGate(String caller) {
   }
}
