package jldlc.internal;

import java.nio.ShortBuffer;

public final class PcmAudioBuffer {
   private final ShortBuffer data;
   private final int channels;
   private final int rate;

   public PcmAudioBuffer(ShortBuffer data, int channels, int rate) {
      this.data = data;
      this.channels = channels;
      this.rate = rate;
   }

   public ShortBuffer data() {
      return this.data;
   }

   public int channels() {
      return this.channels;
   }

   public int rate() {
      return this.rate;
   }
}
