package jldlc.internal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

public final class HudProfiler {
   public static final boolean ON = Boolean.getBoolean("jldlc.prof");
   public static boolean variant;
   private static final Map<String, long[]> totalNanos = new LinkedHashMap<>();
   private static long frameCount;

   private HudProfiler() {
   }

   public static void add(String string, long l) {
      totalNanos.computeIfAbsent(string, stringx -> new long[1])[0] += l;
   }

   public static void frame() {
      frameCount++;
   }

   public static HudElement wrap(String string, HudElement hudElement) {
      return !ON ? hudElement : (arg, arg2) -> {
         long l = System.nanoTime();
         hudElement.render(arg, arg2);
         add("hud " + string, System.nanoTime() - l);
      };
   }

   public static void reset() {
      totalNanos.clear();
      frameCount = 0L;
   }

   public static void report(String string) {
      if (ON) {
         ArrayList<Map.Entry<String, long[]>> list = new ArrayList<>(totalNanos.entrySet());
         list.sort((entry, entry2) -> Long.compare(((long[])entry2.getValue())[0], ((long[])entry.getValue())[0]));
         long l = Math.max(1L, frameCount);
         double d = 0.0;
         StringBuilder stringBuilder = new StringBuilder(
            "prof " + string + " (" + frameCount + " frames, us/frame):"
         );

         for (Map.Entry<String, long[]> entry3 : list) {
            double d2 = ((long[])entry3.getValue())[0] / 1000.0 / l;
            d += d2;
            if (d2 >= 1.0) {
               stringBuilder.append(String.format(Locale.ROOT, "%n    %8.1f  %s", d2, entry3.getKey()));
            }
         }

         stringBuilder.append(String.format(Locale.ROOT, "%n    %8.1f  total", d));
         System.out.println(stringBuilder);
      }
   }
}
