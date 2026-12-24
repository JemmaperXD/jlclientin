package jldlc.internal;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.awt.image.BufferedImage;
import com.mojang.blaze3d.platform.NativeImage;

public final class GpuImage implements AutoCloseable {
   public final int width;
   public final int height;
   public final GpuTextureView view;
   private final GpuTexture texture;

   private GpuImage(int i, int j, GpuTexture gpuTexture, GpuTextureView gpuTextureView) {
      this.width = i;
      this.height = j;
      this.texture = gpuTexture;
      this.view = gpuTextureView;
   }

   public static GpuImage upload(String string, BufferedImage bufferedImage, boolean bl) {
      return upload(string, bufferedImage, bl, false);
   }

   public static GpuImage upload(String string, BufferedImage bufferedImage, boolean bl, boolean bl2) {
      int i = bufferedImage.getWidth();
      int i2 = bufferedImage.getHeight();
      int[] is = bufferedImage.getRGB(0, 0, i, i2, null, 0, i);
      int i3 = bl2 ? 0 : -16777216;
      GpuDevice gpuDevice = RenderSystem.getDevice();
      GpuTexture gpuTexture = gpuDevice.createTexture(() -> "jldlc " + string, 5, TextureFormat.RGBA8, i, i2, 1, 1);
      NativeImage nativeImage = new NativeImage(i, i2, false);

      try {
         for (int i4 = 0; i4 < i2; i4++) {
            int i5 = (bl ? i2 - 1 - i4 : i4) * i;

            for (int i6 = 0; i6 < i; i6++) {
               nativeImage.setPixel(i6, i4, is[i5 + i6] | i3);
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
      return new GpuImage(i, i2, gpuTexture, gpuDevice.createTextureView(gpuTexture));
   }

   public static GpuImage target(String string, int i, int j) {
      GpuDevice gpuDevice = RenderSystem.getDevice();
      GpuTexture gpuTexture = gpuDevice.createTexture(() -> "jldlc " + string, 12, TextureFormat.RGBA8, i, j, 1, 1);
      return new GpuImage(i, j, gpuTexture, gpuDevice.createTextureView(gpuTexture));
   }

   public GpuTexture gpuTexture() {
      return this.texture;
   }

   @Override
   public void close() {
      this.view.close();
      this.texture.close();
   }
}
