package jldlc.internal;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import com.mojang.blaze3d.platform.NativeImage;

public final class IconAtlas {
   final int px;
   final int columns;
   final int width;
   final int height;
   final GpuTexture texture;
   final GpuTextureView view;

   private IconAtlas(int i, int j, int k, int l, GpuTexture gpuTexture, GpuTextureView gpuTextureView) {
      this.px = i;
      this.columns = j;
      this.width = k;
      this.height = l;
      this.texture = gpuTexture;
      this.view = gpuTextureView;
   }

   float[] uv(int i) {
      int i2 = this.px + 2;
      int i3 = i % this.columns * (i2 + 1) + 1;
      int i4 = i / this.columns * (i2 + 1) + 1;
      return new float[]{(float)i3 / this.width, (float)i4 / this.height, (float)(i3 + i2) / this.width, (float)(i4 + i2) / this.height};
   }

   static IconAtlas build(int i) {
      Icons[] vhzs = Icons.values();
      int i2 = (int)Math.ceil(Math.sqrt(vhzs.length));
      int i3 = (vhzs.length + i2 - 1) / i2;
      int i4 = i + 2;
      int i5 = nextPow2(i2 * (i4 + 1) + 1);
      int i6 = nextPow2(i3 * (i4 + 1) + 1);
      BufferedImage bufferedImage = new BufferedImage(i5, i6, 2);
      Graphics2D graphics2D = bufferedImage.createGraphics();

      for (int i7 = 0; i7 < vhzs.length; i7++) {
         int i8 = i7 % i2 * (i4 + 1) + 1 + 1;
         int i9 = i7 / i2 * (i4 + 1) + 1 + 1;
         IconPainter.paint(graphics2D, vhzs[i7], i8, i9, i, 1.8F, 1.15F);
      }

      graphics2D.dispose();
      int[] is = ((DataBufferInt)bufferedImage.getRaster().getDataBuffer()).getData();
      GpuDevice gpuDevice = RenderSystem.getDevice();
      GpuTexture gpuTexture = gpuDevice.createTexture(() -> "jldlc icons " + i, 5, TextureFormat.RGBA8, i5, i6, 1, 1);
      NativeImage nativeImage = new NativeImage(i5, i6, false);

      try {
         for (int i10 = 0; i10 < i6; i10++) {
            for (int i11 = 0; i11 < i5; i11++) {
               int i12 = is[i10 * i5 + i11] >>> 24 & 0xFF;
               nativeImage.setPixel(i11, i10, i12 << 24 | 16777215);
            }
         }

         gpuDevice.createCommandEncoder().writeToTexture(gpuTexture, nativeImage);
      } catch (Throwable throwable2) {
         try {
            nativeImage.close();
         } catch (Throwable throwable) {
            throwable2.addSuppressed(throwable);
         }

         throw throwable2;
      }

      nativeImage.close();
      return new IconAtlas(i, i2, i5, i6, gpuTexture, gpuDevice.createTextureView(gpuTexture));
   }

   void close() {
      this.view.close();
      this.texture.close();
   }

   private static int nextPow2(int i) {
      int b = 1;

      while (b < i) {
         b <<= 1;
      }

      return b;
   }
}
