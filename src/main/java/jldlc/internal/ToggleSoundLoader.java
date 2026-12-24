package jldlc.internal;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;

public final class ToggleSoundLoader {
   static final List<String> NAMES = List.of("Celestial", "Bubble", "Twinkle");

   private ToggleSoundLoader() {
   }

   static boolean has(String string) {
      return NAMES.contains(string);
   }

   static PcmAudio load(String string, boolean bl) {
      String text = "/jldlc/sounds/"
         + string.toLowerCase(Locale.ROOT)
         + (bl ? "_on" : "_off")
         + ".ogg";

      try {
         PcmAudio vpi2;
         try (InputStream inputStream = ToggleSoundLoader.class.getResourceAsStream(text)) {
            if (inputStream == null) {
               return null;
            }

            vpi2 = SoundFileStore.decode(inputStream.readAllBytes());
         }

         return vpi2;
      } catch (Exception exception) {
         System.out.println("can't play the bundled sound " + text + ": " + exception);
         return null;
      }
   }
}
