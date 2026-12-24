package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class WallCompositePass {
   @Nullable
   private static GpuTexture targetTexture;
   @Nullable
   private static GpuTextureView targetView;
   @Nullable
   private static GpuBuffer uniformBuffer;
   private static int targetWidth = -1;
   private static int targetHeight = -1;

   private WallCompositePass() {
   }

   @Nullable
   public static GpuTextureView worldWith(GpuTextureView gpuTextureView, float f, float g, float h, float i, float j, int k) {
      if (!ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.COMPOSITE)) {
         return null;
      } else {
         try {
            RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
            GpuTextureView gpuTextureView2 = framebuffer.getColorTextureView();
            if (gpuTextureView2 != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
               ensureTarget(framebuffer.width, framebuffer.height);
               GpuDevice gpuDevice = RenderSystem.getDevice();
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               float f2 = framebuffer.width;
               float f3 = framebuffer.height;
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, 32)
                     .putVec4(f / f2, 1.0F - i / f3, h / f2, 1.0F - g / f3)
                     .putVec4(j, (k >> 16 & 0xFF) / 255.0F, (k >> 8 & 0xFF) / 255.0F, (k & 0xFF) / 255.0F)
                     .get();
                  commandEncoder.writeToBuffer(uniformBuffer.slice(), byteBuffer);
               } catch (Throwable throwable4) {
                  if (memoryStack != null) {
                     try {
                        memoryStack.close();
                     } catch (Throwable throwable2) {
                        throwable4.addSuppressed(throwable2);
                     }
                  }

                  throw throwable4;
               }

               if (memoryStack != null) {
                  memoryStack.close();
               }

               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc composite", targetView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.COMPOSITE);
                  renderPass.bindTexture("InSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.bindTexture("WallSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.setUniform("JldlcComposite", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable3) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable) {
                        throwable3.addSuppressed(throwable);
                     }
                  }

                  throw throwable3;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               return targetView;
            } else {
               return null;
            }
         } catch (Throwable throwable5) {
            System.out.println("composite failed: " + throwable5);
            return null;
         }
      }
   }

   private static void ensureTarget(int i, int j) {
      GpuDevice gpuDevice = RenderSystem.getDevice();
      if (uniformBuffer == null) {
         uniformBuffer = gpuDevice.createBuffer(() -> "jldlc composite", 136, 32L);
      }

      if (targetView == null || i != targetWidth || j != targetHeight) {
         if (targetView != null) {
            targetView.close();
            targetTexture.close();
         }

         byte b = 12;
         targetTexture = gpuDevice.createTexture(() -> "jldlc composite", b, TextureFormat.RGBA8, i, j, 1, 1);
         targetView = gpuDevice.createTextureView(targetTexture);
         targetWidth = i;
         targetHeight = j;
      }
   }
}
