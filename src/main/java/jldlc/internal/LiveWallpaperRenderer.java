package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class LiveWallpaperRenderer {
   private static final int UNIFORM_SIZE = 64;
   @Nullable
   private static GpuImage liveTarget;
   @Nullable
   private static GpuImage retiredTarget;
   private static long retiredFrame;
   @Nullable
   private static GpuBuffer uniformBuffer;
   private static boolean failed;

   private LiveWallpaperRenderer() {
   }

   @Nullable
   public static GpuTextureView sky(SkyPreset arg, int i, int j, float f) {
      GpuImage uok2 = acquireTarget(i, j);
      return uok2 != null && renderInto(uok2, arg, null, f, 0.0F, false, arg.color1) ? uok2.view : null;
   }

   @Nullable
   public static GpuTextureView photo(GpuImage arg, float f, float g, boolean bl, int i) {
      GpuImage uok2 = acquireTarget(arg.width, arg.height);
      return uok2 != null && renderInto(uok2, null, arg.view, f, g, bl, i) ? uok2.view : null;
   }

   @Nullable
   public static GpuImage still(SkyPreset arg, int i, int j, float f) {
      if (failed) {
         return null;
      } else {
         GpuImage uok2 = GpuImage.target("sky thumb", i, j);
         if (renderInto(uok2, arg, null, f, 0.0F, false, arg.color1)) {
            return uok2;
         } else {
            uok2.close();
            return null;
         }
      }
   }

   @Nullable
   private static GpuImage acquireTarget(int i, int j) {
      if (!failed && i >= 4 && j >= 4) {
         long l = FrameClock.frame();
         if (retiredTarget != null && l - retiredFrame > 2L) {
            retiredTarget.close();
            retiredTarget = null;
         }

         if (liveTarget == null || liveTarget.width != i || liveTarget.height != j) {
            if (liveTarget != null) {
               if (retiredTarget != null) {
                  retiredTarget.close();
               }

               retiredTarget = liveTarget;
               retiredFrame = l;
            }

            liveTarget = GpuImage.target("live wallpaper", i, j);
         }

         return liveTarget;
      } else {
         return null;
      }
   }

   private static boolean renderInto(GpuImage arg, @Nullable SkyPreset arg2, @Nullable GpuTextureView gpuTextureView, float f, float g, boolean bl, int i) {
      RenderPipeline renderPipeline = arg2 != null ? ShaderPipelineCatalog.WALL_SKY : ShaderPipelineCatalog.WALL_PHOTO;
      if (!ShaderPipelineCatalog.ensure(renderPipeline)) {
         return false;
      } else {
         try {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            if (uniformBuffer == null) {
               uniformBuffer = gpuDevice.createBuffer(() -> "jldlc live wallpaper", 136, 64L);
            }

            CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
            int i2 = arg2 != null ? arg2.color1 : i;
            int i3 = arg2 != null ? arg2.color2 : i;
            MemoryStack memoryStack = MemoryStack.stackPush();

            try {
               commandEncoder.writeToBuffer(
                  uniformBuffer.slice(),
                  Std140Builder.onStack(memoryStack, 64)
                     .putVec4(arg.width, arg.height, (float)arg.width / arg.height, 0.0F)
                     .putVec4(arg2 != null ? arg2.id() : 0.0F, f, g, bl ? 1.0F : 0.0F)
                     .putVec4(SkyShaderRenderer.r(i2), SkyShaderRenderer.g(i2), SkyShaderRenderer.b(i2), 4.0F)
                     .putVec4(SkyShaderRenderer.r(i3), SkyShaderRenderer.g(i3), SkyShaderRenderer.b(i3), arg2 != null ? arg2.stars : 0.0F)
                     .get()
               );
            } catch (Throwable throwable3) {
               if (memoryStack != null) {
                  try {
                     memoryStack.close();
                  } catch (Throwable throwable2) {
                     throwable3.addSuppressed(throwable2);
                  }
               }

               throw throwable3;
            }

            if (memoryStack != null) {
               memoryStack.close();
            }

            RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc live wallpaper", arg.view, OptionalInt.empty());

            try {
               renderPass.setPipeline(renderPipeline);
               if (gpuTextureView != null) {
                  renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               }

               renderPass.setUniform("JldlcWall", uniformBuffer);
               renderPass.draw(0, 3);
            } catch (Throwable throwable4) {
               if (renderPass != null) {
                  try {
                     renderPass.close();
                  } catch (Throwable throwable) {
                     throwable4.addSuppressed(throwable);
                  }
               }

               throw throwable4;
            }

            if (renderPass != null) {
               renderPass.close();
            }

            return true;
         } catch (Throwable throwable5) {
            failed = true;
            System.out.println("live wallpaper failed: " + throwable5);
            throwable5.printStackTrace();
            return false;
         }
      }
   }
}
