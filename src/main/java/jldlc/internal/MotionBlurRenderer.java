package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.GpuQuery;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.util.ArrayDeque;
import java.util.OptionalInt;
import java.util.OptionalLong;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class MotionBlurRenderer {
   private static final int urd = 176;
   @Nullable
   private static GpuTexture blurTexture;
   @Nullable
   private static GpuTextureView blurView;
   @Nullable
   private static GpuBuffer uniformBuffer;
   private static int textureWidth = -1;
   private static int textureHeight = -1;
   private static boolean failed;
   private static boolean timingEnabled;
   private static final ArrayDeque<GpuQuery> pendingQueries = new ArrayDeque<>();
   private static long totalNanos;
   private static int sampleCount;

   private MotionBlurRenderer() {
   }

   public static boolean draw(Matrix4f matrix4f, Matrix4f matrix4f2, float f, float g, float h, float i, int j, float k) {
      if (!failed && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.MOTION) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.MOTION_FINE)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuTextureView != null && gpuTextureView2 != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               ensureTargets(gpuDevice, framebuffer.width, framebuffer.height);
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  commandEncoder.writeToBuffer(
                     uniformBuffer.slice(),
                     Std140Builder.onStack(memoryStack, 176)
                        .putVec4(framebuffer.width, framebuffer.height, 1.0F / framebuffer.width, 1.0F / framebuffer.height)
                        .putMat4f(matrix4f)
                        .putMat4f(matrix4f2)
                        .putVec4(f, g, h, 0.0F)
                        .putVec4(i * framebuffer.width, j, k, 0.0F)
                        .get()
                  );
               } catch (Throwable throwable2) {
                  if (memoryStack != null) {
                     try {
                        memoryStack.close();
                     } catch (Throwable throwable) {
                        throwable2.addSuppressed(throwable);
                     }
                  }

                  throw throwable2;
               }

               if (memoryStack != null) {
                  memoryStack.close();
               }

               GpuQuery gpuQuery = timingEnabled ? commandEncoder.timerQueryBegin() : null;
               runPass(commandEncoder, ShaderPipelineCatalog.MOTION, gpuTextureView, blurView, gpuTextureView2, gpuBufferSlice);
               runPass(commandEncoder, ShaderPipelineCatalog.MOTION_FINE, blurView, gpuTextureView, gpuTextureView2, gpuBufferSlice);
               if (gpuQuery != null) {
                  commandEncoder.timerQueryEnd(gpuQuery);
                  pendingQueries.add(gpuQuery);
               }

               collectTimings();
               return true;
            } catch (Throwable throwable3) {
               failed = true;
               System.out.println("motion blur failed: " + throwable3);
               throwable3.printStackTrace();
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void runPass(
      CommandEncoder commandEncoder,
      RenderPipeline renderPipeline,
      GpuTextureView gpuTextureView,
      GpuTextureView gpuTextureView2,
      GpuTextureView gpuTextureView3,
      GpuBufferSlice gpuBufferSlice
   ) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc motion blur", gpuTextureView2, OptionalInt.empty());

      try {
         renderPass.setPipeline(renderPipeline);
         renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         renderPass.bindTexture("DepthSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         renderPass.setUniform("Projection", gpuBufferSlice);
         renderPass.setUniform("JldlcMotion", uniformBuffer);
         renderPass.draw(0, 3);
      } catch (Throwable throwable2) {
         if (renderPass != null) {
            try {
               renderPass.close();
            } catch (Throwable throwable) {
               throwable2.addSuppressed(throwable);
            }
         }

         throw throwable2;
      }

      if (renderPass != null) {
         renderPass.close();
      }
   }

   public static void timing(boolean bl) {
      timingEnabled = bl;
      totalNanos = 0L;
      sampleCount = 0;
   }

   public static double gpuMillis() {
      collectTimings();
      double d = sampleCount == 0 ? -1.0 : totalNanos / 1000000.0 / sampleCount;
      totalNanos = 0L;
      sampleCount = 0;
      return d;
   }

   private static void collectTimings() {
      while (!pendingQueries.isEmpty()) {
         OptionalLong optionalLong = pendingQueries.peek().getValue();
         if (optionalLong.isEmpty()) {
            if (pendingQueries.size() < 8) {
               return;
            }

            pendingQueries.poll().close();
         } else {
            pendingQueries.poll().close();
            totalNanos = totalNanos + optionalLong.getAsLong();
            sampleCount++;
         }
      }
   }

   public static void release() {
      if (blurView != null) {
         blurView.close();
         blurView = null;
      }

      if (blurTexture != null) {
         blurTexture.close();
         blurTexture = null;
      }

      textureWidth = -1;
      textureHeight = -1;
      failed = false;
   }

   private static void ensureTargets(GpuDevice gpuDevice, int i, int j) {
      if (uniformBuffer == null) {
         uniformBuffer = gpuDevice.createBuffer(() -> "jldlc motion blur", 136, 176L);
      }

      if (blurView == null || i != textureWidth || j != textureHeight) {
         release();
         byte b = 12;
         blurTexture = gpuDevice.createTexture(() -> "jldlc motion blur", b, TextureFormat.RGBA8, i, j, 1, 1);
         blurView = gpuDevice.createTextureView(blurTexture);
         textureWidth = i;
         textureHeight = j;
      }
   }
}
