package jldlc.payload;

import jldlc.internal.JLog;
import jldlc.Jldlc;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Entry point instantiated reflectively by the external agent inside the
 * isolated payload class loader. The same instance is stored in the
 * Minecraft bridge {@link AtomicReference} and receives one {@link #run()}
 * call from the injected game tick hook.
 */
public final class PayloadMain implements Runnable {
   private static volatile AtomicReference<Runnable> BRIDGE;
   private static volatile AtomicReference<Runnable> FRAME_BRIDGE;
   private static volatile Runnable UNHOOK;
   private static volatile PayloadMain INSTANCE;
   private final Jldlc client;

   /**
    * Constructor signature is part of the agent contract: JDK types only so
    * the agent never needs a compile-time dependency on payload classes.
    */
   public PayloadMain(AtomicReference<Runnable> bridge, Runnable unhook) {
      BRIDGE = bridge;
      UNHOOK = unhook;
      INSTANCE = this;
      this.client = Jldlc.getInstance();
      this.client.start();
      Object frame = System.getProperties().get("jldlc.frame");
      if (frame instanceof AtomicReference<?> ref) {
         FRAME_BRIDGE = (AtomicReference<Runnable>)ref;
         FRAME_BRIDGE.set(new Runnable() {
            @Override
            public void run() {
               PayloadMain.this.client.onInjectedFrame();
            }
         });
      }
   }

   public static PayloadMain getInstance() {
      return INSTANCE;
   }

   /** Step 1 of Panic: stop the injected tick hook immediately. */
   public static void clearBridge() {
      AtomicReference<Runnable> bridge = BRIDGE;
      if (bridge != null) {
         bridge.set(null);
      }

      AtomicReference<Runnable> frame = FRAME_BRIDGE;
      if (frame != null) {
         frame.set(null);
      }
   }

   /** Last step of Panic: ask the agent to remove the transformer and close the loader. */
   public static void requestUnhook() {
      Runnable unhook = UNHOOK;
      UNHOOK = null;
      if (unhook != null) {
         try {
            unhook.run();
         } catch (Throwable throwable) {
            JLog.out.println("[jldlc] unhook failed: " + throwable);
         }
      }
   }

   @Override
   public void run() {
      this.client.onInjectedTick();
   }
}
