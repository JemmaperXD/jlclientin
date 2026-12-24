package jldlc.cosmetic;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.internal.GpuImage;
import jldlc.internal.VideoWallpaper;
import net.minecraft.client.renderer.texture.AbstractTexture;

public final class VideoTexture extends AbstractTexture {
   private final String name;
   private final int width;
   private final int height;
   private final AbstractTexture fallback;
   private GpuImage frame;
   private boolean live;

   VideoTexture(String name, int width, int height, AbstractTexture fallback) {
      this.name = name;
      this.width = width;
      this.height = height;
      this.fallback = fallback;
      this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
   }

   void refresh() {
      try {
         this.frame = VideoWallpaper.get(this.name).fittedImage(this.width, this.height);
      } catch (Throwable throwable) {
         this.frame = null;
      }

      this.live = this.frame != null;
   }

   boolean live() {
      return this.live && this.frame != null;
   }

   public GpuTexture getTexture() {
      return this.live() ? this.frame.gpuTexture() : this.fallback.getTexture();
   }

   public GpuTextureView getTextureView() {
      return this.live() ? this.frame.view : this.fallback.getTextureView();
   }

   public void close() {
   }
}
