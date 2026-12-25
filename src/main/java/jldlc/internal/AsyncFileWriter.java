package jldlc.internal;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

public final class AsyncFileWriter {
   private static final ExecutorService executor = Lifecycle.newSingleThreadExecutor("jldlc file writer", 1);

   private AsyncFileWriter() {
   }

   public static void later(String string, ThrowingRunnable arg) {
      executor.execute(() -> {
         try {
            arg.run();
         } catch (Exception exception) {
            System.out.println("can't save " + string + ": " + exception);
         }
      });
   }

   public static void flush() {
      try {
         executor.submit(() -> {}).get(2L, TimeUnit.SECONDS);
      } catch (Exception exception) {
      }
   }
}
