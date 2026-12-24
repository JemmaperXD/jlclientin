package jldlc.internal;

import java.util.List;
import java.util.Map;

public final class SoundScanState {
   private final String folderSignature;
   private final Map<String, SoundFileVariants> soundMap;
   private final List<String> extraNames;

   public SoundScanState(String signature, Map<String, SoundFileVariants> sounds, List<String> extras) {
      this.folderSignature = signature;
      this.soundMap = sounds;
      this.extraNames = extras;
   }

   public String signature() {
      return this.folderSignature;
   }

   public Map<String, SoundFileVariants> sounds() {
      return this.soundMap;
   }

   public List<String> extras() {
      return this.extraNames;
   }
}
