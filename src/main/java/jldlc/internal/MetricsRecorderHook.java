package jldlc.internal;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.profiling.metrics.profiling.MetricsRecorder;

public final class MetricsRecorderHook implements MetricsRecorder {
   private static final Field recorderField = MappedFieldAccess.find(
      Minecraft.class,
      "net.minecraft.class_310",
      "field_29569",
      "Lnet/minecraft/class_5962;"
   );
   private final MetricsRecorder delegate;

   private MetricsRecorderHook(MetricsRecorder arg) {
      this.delegate = arg;
   }

   public static void ensure(Minecraft arg) {
      if (recorderField != null && arg != null) {
         try {
            Object obj = recorderField.get(arg);
            if (obj instanceof MetricsRecorderHook || !(obj instanceof MetricsRecorder recorder)) {
               return;
            }

            recorderField.set(arg, new MetricsRecorderHook(recorder));
         } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
         }
      }
   }

   public void end() {
      this.delegate.end();
   }

   public void cancel() {
      this.delegate.cancel();
   }

   public void startTick() {
      this.delegate.startTick();
   }

   public boolean isRecording() {
      return this.delegate.isRecording();
   }

   public ProfilerFiller getProfiler() {
      return this.delegate.getProfiler();
   }

   public void endTick() {
      this.delegate.endTick();
      if (!BotSessionState.isActive()) {
         try {
            AutoWarden.onFrame();
         } catch (Throwable throwable2) {
         }

         try {
            BotManager.onFrame();
         } catch (Throwable throwable) {
         }
      }
   }

   public static void restore(Minecraft arg) {
      try {
         if (recorderField != null && arg != null) {
            Object current = recorderField.get(arg);
            if (current instanceof MetricsRecorderHook hook) {
               recorderField.set(arg, hook.delegate);
            }
         }
      } catch (Throwable ignored) {
      }
   }
}
