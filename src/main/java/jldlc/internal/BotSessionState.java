package jldlc.internal;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public final class BotSessionState {
   static final ReentrantLock LOCK = new ReentrantLock(true);
   static volatile BotClient active;
   static volatile boolean any;

   private BotSessionState() {
   }

   public static boolean isActive() {
      return active != null;
   }

   public static BotClient current() {
      return active;
   }

   public static boolean anyBots() {
      return any;
   }

   public static boolean lockMain() {
      if (!any) {
         return false;
      } else {
         try {
            return LOCK.tryLock(40L, TimeUnit.MILLISECONDS);
         } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            return false;
         }
      }
   }

   public static void unlockMain() {
      LOCK.unlock();
   }
}
