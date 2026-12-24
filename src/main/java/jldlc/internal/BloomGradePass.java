package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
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
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class BloomGradePass {
   private static final int uns = 3;
   private static final int unt = 48;
   @Nullable
   private static GpuTexture colorTexture;
   @Nullable
   private static GpuTextureView colorView;
   private static final GpuTexture[] bloomTextures = new GpuTexture[3];
   private static final GpuTextureView[] bloomViews = new GpuTextureView[3];
   @Nullable
   private static GpuBuffer uniforms;
   private static int width = -1;
   private static int height = -1;
   private static boolean failed;

   private BloomGradePass() {
   }

   public static void apply(float f, float g, float h, float i, float j, float k, float l) {
      if (!failed && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.GRADE) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY) && (!(k > 0.0F) || ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_DOWN) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_UP))) {
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         if (gpuTextureView != null && framebuffer.width >= 8 && framebuffer.height >= 8) {
            try {
               ensureTargets(framebuffer.width, framebuffer.height);
               GpuDevice gpuDevice = RenderSystem.getDevice();
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, 48)
                     .putVec4(f, g, h, i)
                     .putVec4(j, k, 1.0F / framebuffer.width, 1.0F / framebuffer.height)
                     .putVec4(l, 0.62F, 0.0F, 0.0F)
                     .get();
                  commandEncoder.writeToBuffer(uniforms.slice(), byteBuffer);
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

               GpuTextureView gpuTextureView2 = gpuTextureView;
               if (k > 0.0F) {
                  GpuTextureView gpuTextureView3 = gpuTextureView;

                  for (int i2 = 0; i2 < 3; i2++) {
                     runPass(commandEncoder, ShaderPipelineCatalog.BLUR_DOWN, gpuTextureView3, bloomViews[i2], gpuSampler);
                     gpuTextureView3 = bloomViews[i2];
                  }

                  for (int i3 = 2; i3 > 0; i3--) {
                     runPass(commandEncoder, ShaderPipelineCatalog.BLUR_UP, bloomViews[i3], bloomViews[i3 - 1], gpuSampler);
                  }

                  gpuTextureView2 = bloomViews[0];
               }

               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc grade", colorView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.GRADE);
                  renderPass.bindTexture("InSampler", gpuTextureView, gpuSampler);
                  renderPass.bindTexture("BloomSampler", gpuTextureView2, gpuSampler);
                  renderPass.setUniform("JldlcGrade", uniforms);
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

               runPass(commandEncoder, ShaderPipelineCatalog.BLUR_COPY, colorView, gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            } catch (Throwable throwable5) {
               failed = true;
               System.out.println("grading failed: " + throwable5);
            }
         }
      }
   }

   private static void runPass(
      CommandEncoder commandEncoder, RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler arg
   ) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc grade glow", gpuTextureView2, OptionalInt.empty());

      try {
         renderPass.setPipeline(renderPipeline);
         renderPass.bindTexture("InSampler", gpuTextureView, arg);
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

   public static void release() {
      if (colorView != null) {
         colorView.close();
         colorTexture.close();
         colorView = null;
         colorTexture = null;
      }

      for (int i = 0; i < 3; i++) {
         if (bloomViews[i] != null) {
            bloomViews[i].close();
            bloomTextures[i].close();
            bloomViews[i] = null;
            bloomTextures[i] = null;
         }
      }

      width = -1;
      height = -1;
      failed = false;
   }

   private static void ensureTargets(int i, int j) {
      GpuDevice gpuDevice = RenderSystem.getDevice();
      if (uniforms == null) {
         uniforms = gpuDevice.createBuffer(() -> "jldlc grade", 136, 48L);
      }

      if (colorView == null || i != width || j != height) {
         release();
         byte b = 12;
         colorTexture = gpuDevice.createTexture(() -> "jldlc graded", b, TextureFormat.RGBA8, i, j, 1, 1);
         colorView = gpuDevice.createTextureView(colorTexture);

         for (int i2 = 0; i2 < 3; i2++) {
            int i3 = Math.max(1, i >> i2 + 2);
            int i4 = Math.max(1, j >> i2 + 2);
            int i5 = i2;
            bloomTextures[i2] = gpuDevice.createTexture(() -> "jldlc grade glow " + i5, b, TextureFormat.RGBA8, i3, i4, 1, 1);
            bloomViews[i2] = gpuDevice.createTextureView(bloomTextures[i2]);
         }

         width = i;
         height = j;
      }
   }
}
