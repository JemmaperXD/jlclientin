package jldlc.internal;

public final class PcmAudio {
   private final short[] samples;
   private final int channelCount;
   private final int sampleRate;

   PcmAudio(short[] data, int channels, int rate) {
      this.samples = data;
      this.channelCount = channels;
      this.sampleRate = rate;
   }

   public short[] data() {
      return this.samples;
   }

   public int channels() {
      return this.channelCount;
   }

   public int rate() {
      return this.sampleRate;
   }
}
