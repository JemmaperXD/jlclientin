package jldlc.internal;

public final class BackdropArt {
   private final GpuImage sharpTex;
   private final GpuImage blurTex;
   private final boolean isVideo;
   private final int fillColor;

   public BackdropArt(GpuImage arg, GpuImage arg2) {
      this(arg, arg2, false, -1);
   }

   public BackdropArt(GpuImage sharp, GpuImage blur, boolean video, int fill) {
      this.sharpTex = sharp;
      this.blurTex = blur;
      this.isVideo = video;
      this.fillColor = fill;
   }

   public float aspect() {
      return (float)this.sharpTex.width / this.sharpTex.height;
   }

   public boolean logo() {
      return this.fillColor >= 0;
   }

   public GpuImage sharp() {
      return this.sharpTex;
   }

   public GpuImage blur() {
      return this.blurTex;
   }

   public boolean video() {
      return this.isVideo;
   }

   public int fill() {
      return this.fillColor;
   }
}
