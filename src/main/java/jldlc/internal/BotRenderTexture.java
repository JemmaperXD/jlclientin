package jldlc.internal;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.platform.NativeImage;

public final class BotRenderTexture implements AutoCloseable {
   public final int width;
   public final int height;
   private final NativeImage image;
   private final GpuTexture texture;
   private final GpuTextureView textureView;

   BotRenderTexture(String string, int i, int j) {
      this.width = i;
      this.height = j;
      GpuDevice gpuDevice = RenderSystem.getDevice();
      this.texture = gpuDevice.createTexture(() -> "jldlc bot " + string, 5, TextureFormat.RGBA8, i, j, 1, 1);
      this.textureView = gpuDevice.createTextureView(this.texture);
      this.image = new NativeImage(i, j, false);
   }

   void set(int i, int j, int k) {
      this.image.setPixel(i, j, k);
   }

   void upload() {
      RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, this.image);
   }

   public GpuTextureView view() {
      return this.textureView;
   }

   @Override
   public void close() {
      this.image.close();
      this.textureView.close();
      this.texture.close();
   }
}
