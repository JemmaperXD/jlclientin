package jldlc.internal;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class AsyncFileWriter {
   private static final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "jldlc file writer");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });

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
