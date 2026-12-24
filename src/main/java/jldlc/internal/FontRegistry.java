package jldlc.internal;

import java.awt.Font;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FontRegistry {
   private static final Map<FontWeight, Font> loadedFonts = new EnumMap<>(FontWeight.class);
   private static final Map<FontWeight, Boolean> failedLoads = new EnumMap<>(FontWeight.class);
   private static final Map<Long, FontFace> faceCache = new HashMap<>();

   private FontRegistry() {
   }

   public static FontFace get(FontWeight arg, float f) {
      long l = (long)arg.ordinal() << 32 | Float.floatToIntBits(f) & 4294967295L;
      return faceCache.computeIfAbsent(l, long_ -> new FontFace(arg.name().toLowerCase() + " " + f, () -> loadFont(arg), f, GlyphAtlas.TEXT_CHARSET, false));
   }

   public static List<FontFace> all() {
      return new ArrayList<>(faceCache.values());
   }

   public static FontFace regular(float f) {
      return get(FontWeight.REGULAR, f);
   }

   public static FontFace medium(float f) {
      return get(FontWeight.MEDIUM, f);
   }

   public static FontFace semibold(float f) {
      return get(FontWeight.SEMIBOLD, f);
   }

   public static FontFace bold(float f) {
      return get(FontWeight.BOLD, f);
   }

   private static synchronized Font loadFont(FontWeight arg) {
      Font font2 = loadedFonts.get(arg);
      if (font2 == null && !failedLoads.containsKey(arg)) {
         try (InputStream inputStream = FontRegistry.class.getResourceAsStream(arg.ttfPath)) {
            if (inputStream == null) {
               throw new IllegalStateException("missing " + arg.ttfPath);
            }

            font2 = Font.createFont(0, inputStream);
         } catch (Throwable throwable) {
            System.out.println("can't load font " + arg + ": " + throwable);
            font2 = null;
         }

         if (font2 == null) {
            failedLoads.put(arg, Boolean.TRUE);
         } else {
            loadedFonts.put(arg, font2);
         }

         return font2;
      } else {
         return font2;
      }
   }
}
