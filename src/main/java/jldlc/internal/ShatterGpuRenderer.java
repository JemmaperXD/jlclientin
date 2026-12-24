package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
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
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ShatterGpuRenderer {
   public static final int VERTEX_SIZE = 28;
   public static final int MAX_BATCHES = 8;
   private static final int UNIFORM_BYTES = 128;
   private static final GpuBuffer[] batchUniforms = new GpuBuffer[8];
   @Nullable
   private static GpuBuffer vertexBuffer;
   private static long vertexCapacity;
   @Nullable
   private static ByteBuffer stagingBuffer;
   @Nullable
   private static GpuTexture sceneTexture;
   @Nullable
   private static GpuTextureView sceneView;
   private static int sceneWidth = -1;
   private static int sceneHeight = -1;
   private static boolean failed;

   private ShatterGpuRenderer() {
   }

   public static ByteBuffer staging(int i) {
      int i2 = Math.max(1, i) * 28;
      if (stagingBuffer == null) {
         stagingBuffer = MemoryUtil.memAlloc(Math.max(i2, 65536));
      } else if (stagingBuffer.capacity() < i2) {
         stagingBuffer = MemoryUtil.memRealloc(stagingBuffer, Math.max(i2, stagingBuffer.capacity() * 2));
      }

      stagingBuffer.clear();
      return stagingBuffer;
   }

   public static boolean draw(Matrix4f matrix4f, float f, float g, float h, float i, List<SoulBatch> list, ByteBuffer byteBuffer) {
      if (!failed && !list.isEmpty() && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.SHATTER_BACK) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.SHATTER_FRONT) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuTextureView != null && gpuTextureView2 != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            int i2 = byteBuffer.position();
            if (i2 <= 0) {
               return false;
            } else {
               byteBuffer.flip();

               try {
                  GpuDevice gpuDevice = RenderSystem.getDevice();
                  ensureResources(gpuDevice, framebuffer.width, framebuffer.height, i2);
                  CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
                  commandEncoder.writeToBuffer(vertexBuffer.slice(0L, i2), byteBuffer);
                  int i3 = Math.min(list.size(), 8);
                  float f2 = framebuffer.width;
                  float f3 = framebuffer.height;
                  MemoryStack memoryStack = MemoryStack.stackPush();

                  try {
                     for (int i4 = 0; i4 < i3; i4++) {
                        SoulBatch uwg2 = (SoulBatch)list.get(i4);
                        commandEncoder.writeToBuffer(
                           batchUniforms[i4].slice(),
                           Std140Builder.onStack(memoryStack, 128)
                              .putMat4f(matrix4f)
                              .putVec4(f2, f3, 1.0F / f2, 1.0F / f3)
                              .putVec4(uwg2.r(), uwg2.g(), uwg2.b(), uwg2.a())
                              .putVec4(f, g, h, i)
                              .putVec4(uwg2.scan(), uwg2.sweep(), uwg2.flash(), uwg2.broken())
                              .get()
                        );
                     }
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

                  RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc shatter scene copy", sceneView, OptionalInt.empty());

                  try {
                     renderPass.setPipeline(ShaderPipelineCatalog.BLUR_COPY);
                     renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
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

                  drawShatterPass(commandEncoder, ShaderPipelineCatalog.SHATTER_BACK, gpuTextureView, gpuTextureView2, gpuBufferSlice, list, i3);
                  drawShatterPass(commandEncoder, ShaderPipelineCatalog.SHATTER_FRONT, gpuTextureView, gpuTextureView2, gpuBufferSlice, list, i3);
                  return true;
               } catch (Throwable throwable5) {
                  failed = true;
                  System.out.println("shatter pass failed: " + throwable5);
                  throwable5.printStackTrace();
                  return false;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void drawShatterPass(
      CommandEncoder commandEncoder,
      RenderPipeline renderPipeline,
      GpuTextureView gpuTextureView,
      GpuTextureView gpuTextureView2,
      GpuBufferSlice gpuBufferSlice,
      List<SoulBatch> list,
      int i
   ) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc shatter", gpuTextureView, OptionalInt.empty(), gpuTextureView2, OptionalDouble.empty());

      try {
         renderPass.setPipeline(renderPipeline);
         renderPass.bindTexture("SceneSampler", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         renderPass.setUniform("Projection", gpuBufferSlice);
         renderPass.setVertexBuffer(0, vertexBuffer);

         for (int i2 = 0; i2 < i; i2++) {
            SoulBatch uwg2 = (SoulBatch)list.get(i2);
            if (uwg2.count() > 0) {
               renderPass.setUniform("JldlcShatter", batchUniforms[i2]);
               renderPass.draw(uwg2.first(), uwg2.count());
            }
         }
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

   private static void ensureResources(GpuDevice gpuDevice, int i, int j, int k) {
      for (int i2 = 0; i2 < 8; i2++) {
         if (batchUniforms[i2] == null) {
            int i3 = i2;
            batchUniforms[i2] = gpuDevice.createBuffer(() -> "jldlc shatter " + i3, 136, 128L);
         }
      }

      if (vertexBuffer == null || vertexCapacity < k) {
         if (vertexBuffer != null) {
            vertexBuffer.close();
         }

         vertexCapacity = Math.max((long)k, Math.max(262144L, vertexCapacity * 2L));
         vertexBuffer = gpuDevice.createBuffer(() -> "jldlc shatter vertices", 40, vertexCapacity);
      }

      if (sceneView == null || i != sceneWidth || j != sceneHeight) {
         if (sceneView != null) {
            sceneView.close();
            sceneTexture.close();
         }

         byte b = 12;
         sceneTexture = gpuDevice.createTexture(() -> "jldlc shatter scene", b, TextureFormat.RGBA8, i, j, 1, 1);
         sceneView = gpuDevice.createTextureView(sceneTexture);
         sceneWidth = i;
         sceneHeight = j;
      }
   }

   public static void release() {
      if (sceneView != null) {
         sceneView.close();
         sceneTexture.close();
         sceneView = null;
         sceneTexture = null;
      }

      if (vertexBuffer != null) {
         vertexBuffer.close();
         vertexBuffer = null;
         vertexCapacity = 0L;
      }

      for (int i = 0; i < 8; i++) {
         if (batchUniforms[i] != null) {
            batchUniforms[i].close();
            batchUniforms[i] = null;
         }
      }

      if (stagingBuffer != null) {
         MemoryUtil.memFree(stagingBuffer);
         stagingBuffer = null;
      }

      sceneWidth = -1;
      sceneHeight = -1;
      failed = false;
   }
}
