package jldlc.internal;

public final class RetiredTexture {
   public final GpuImage image;
   public final long retiredAtFrame;

   public RetiredTexture(GpuImage texture, long frame) {
      this.image = texture;
      this.retiredAtFrame = frame;
   }

   public GpuImage texture() {
      return this.image;
   }

   public long frame() {
      return this.retiredAtFrame;
   }
}
