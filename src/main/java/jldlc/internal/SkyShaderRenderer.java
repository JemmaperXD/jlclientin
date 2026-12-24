package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.GpuQuery;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayDeque;
import java.util.OptionalInt;
import java.util.OptionalLong;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class SkyShaderRenderer {
   private static final int uxj = 128;
   @Nullable
   private static GpuBuffer uniforms;
   private static boolean failed;
   private static boolean gpuTiming;
   private static final ArrayDeque<GpuQuery> queries = new ArrayDeque<>();
   private static long totalNanos;
   private static int samples;

   private SkyShaderRenderer() {
   }

   public static boolean draw(Matrix4f matrix4f, SkyPreset arg, float f, float g, float h, int i, int j, int k, float l) {
      if (!failed && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.SKY)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         GpuBufferSlice gpuBufferSlice2 = RenderSystem.getShaderFog();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuBufferSlice2 != null && gpuTextureView != null && gpuTextureView2 != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               if (uniforms == null) {
                  uniforms = gpuDevice.createBuffer(() -> "jldlc sky", 136, 128L);
               }

               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  commandEncoder.writeToBuffer(
                     uniforms.slice(),
                     Std140Builder.onStack(memoryStack, 128)
                        .putVec4(framebuffer.width, framebuffer.height, 1.0F / framebuffer.width, 1.0F / framebuffer.height)
                        .putMat4f(matrix4f)
                        .putVec4(arg.id(), f, g, h)
                        .putVec4(r(i), g(i), b(i), k)
                        .putVec4(r(j), g(j), b(j), l)
                        .get()
                  );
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

               GpuQuery gpuQuery = gpuTiming ? commandEncoder.timerQueryBegin() : null;
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc sky", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.SKY);
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("Fog", gpuBufferSlice2);
                  renderPass.setUniform("JldlcSky", uniforms);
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

               if (gpuQuery != null) {
                  commandEncoder.timerQueryEnd(gpuQuery);
                  queries.add(gpuQuery);
               }

               pollQueries();
               return true;
            } catch (Throwable throwable5) {
               failed = true;
               System.out.println("shader sky failed: " + throwable5);
               throwable5.printStackTrace();
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void timing(boolean bl) {
      gpuTiming = bl;
      totalNanos = 0L;
      samples = 0;
   }

   public static double gpuMillis() {
      pollQueries();
      double d = samples == 0 ? -1.0 : totalNanos / 1000000.0 / samples;
      totalNanos = 0L;
      samples = 0;
      return d;
   }

   private static void pollQueries() {
      while (!queries.isEmpty()) {
         OptionalLong optionalLong = queries.peek().getValue();
         if (optionalLong.isEmpty()) {
            if (queries.size() < 8) {
               return;
            }

            queries.poll().close();
         } else {
            queries.poll().close();
            totalNanos = totalNanos + optionalLong.getAsLong();
            samples++;
         }
      }
   }

   public static void release() {
      failed = false;
   }

   static float r(int i) {
      return (i >> 16 & 0xFF) / 255.0F;
   }

   static float g(int i) {
      return (i >> 8 & 0xFF) / 255.0F;
   }

   static float b(int i) {
      return (i & 0xFF) / 255.0F;
   }
}
