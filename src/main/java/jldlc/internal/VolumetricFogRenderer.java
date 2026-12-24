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
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Random;
import java.util.function.Consumer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.NativeImage.Format;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class VolumetricFogRenderer {
   public static final int UNIFORM_SIZE = 624;
   private static final int vag = 256;
   @Nullable
   private static GpuTexture noiseTexture;
   @Nullable
   private static GpuTextureView noiseView;
   private static final GpuTexture[] fogTextures = new GpuTexture[3];
   private static final GpuTextureView[] fogViews = new GpuTextureView[3];
   @Nullable
   private static GpuBuffer uniformBuffer;
   private static int texWidth = -1;
   private static int texHeight = -1;
   private static int historyIndex = 1;
   private static boolean hasHistory;
   private static int frameCounter;
   private static boolean failed;
   private static boolean timingEnabled;
   private static final ArrayDeque<GpuQuery> pendingQueries = new ArrayDeque<>();
   private static long totalNanos;
   private static int queryCount;

   private VolumetricFogRenderer() {
   }

   public static boolean draw(float f, boolean bl, Consumer<Std140Builder> consumer) {
      if (!failed && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.FOG_MARCH) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.FOG_RESOLVE) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.FOG_COMPOSITE)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         GpuBufferSlice gpuBufferSlice2 = RenderSystem.getShaderFog();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuBufferSlice2 != null && gpuTextureView != null && gpuTextureView2 != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               int i = Math.max(1, Math.round(framebuffer.width * f));
               int i2 = Math.max(1, Math.round(framebuffer.height * f));
               ensureTargets(i, i2);
               GpuDevice gpuDevice = RenderSystem.getDevice();
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               frameCounter = frameCounter + 1 & 1023;
               boolean flag = hasHistory && bl;
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 624)
                     .putVec4(i, i2, framebuffer.width, framebuffer.height)
                     .putVec4(frameCounter, flag ? 1.0F : 0.0F, 0.0F, 0.0F);
                  consumer.accept(std140Builder);
                  ByteBuffer byteBuffer = std140Builder.get();
                  commandEncoder.writeToBuffer(uniformBuffer.slice(), byteBuffer);
               } catch (Throwable throwable8) {
                  if (memoryStack != null) {
                     try {
                        memoryStack.close();
                     } catch (Throwable throwable4) {
                        throwable8.addSuppressed(throwable4);
                     }
                  }

                  throw throwable8;
               }

               if (memoryStack != null) {
                  memoryStack.close();
               }

               GpuTextureView gpuTextureView3 = fogViews[0];
               GpuTextureView gpuTextureView4 = fogViews[historyIndex];
               GpuTextureView gpuTextureView5 = fogViews[3 - historyIndex];
               GpuQuery gpuQuery = timingEnabled ? commandEncoder.timerQueryBegin() : null;
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc fog march", gpuTextureView3, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.FOG_MARCH);
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("NoiseSampler", noiseView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("Fog", gpuBufferSlice2);
                  renderPass.setUniform("JldlcFog", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable7) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable3) {
                        throwable7.addSuppressed(throwable3);
                     }
                  }

                  throw throwable7;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc fog resolve", gpuTextureView5, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.FOG_RESOLVE);
                  renderPass.bindTexture("RawSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("HistorySampler", gpuTextureView4, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcFog", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable6) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable2) {
                        throwable6.addSuppressed(throwable2);
                     }
                  }

                  throw throwable6;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc fog composite", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.FOG_COMPOSITE);
                  renderPass.bindTexture("FogSampler", gpuTextureView5, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcFog", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable5) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable) {
                        throwable5.addSuppressed(throwable);
                     }
                  }

                  throw throwable5;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               if (gpuQuery != null) {
                  commandEncoder.timerQueryEnd(gpuQuery);
                  pendingQueries.add(gpuQuery);
               }

               historyIndex = 3 - historyIndex;
               hasHistory = true;
               pollQueries();
               return true;
            } catch (Throwable throwable9) {
               failed = true;
               System.out.println("volumetric fog failed: " + throwable9);
               throwable9.printStackTrace();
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
      timingEnabled = bl;
      totalNanos = 0L;
      queryCount = 0;
   }

   public static double gpuMillis() {
      pollQueries();
      double d = queryCount == 0 ? -1.0 : totalNanos / 1000000.0 / queryCount;
      totalNanos = 0L;
      queryCount = 0;
      return d;
   }

   private static void pollQueries() {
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
            queryCount++;
         }
      }
   }

   public static void release() {
      for (int i = 0; i < fogViews.length; i++) {
         if (fogViews[i] != null) {
            fogViews[i].close();
            fogViews[i] = null;
         }

         if (fogTextures[i] != null) {
            fogTextures[i].close();
            fogTextures[i] = null;
         }
      }

      texWidth = -1;
      texHeight = -1;
      hasHistory = false;
      failed = false;
   }

   private static void ensureTargets(int i, int j) {
      GpuDevice gpuDevice = RenderSystem.getDevice();
      if (uniformBuffer == null) {
         uniformBuffer = gpuDevice.createBuffer(() -> "jldlc fog", 136, 624L);
      }

      if (noiseView == null) {
         createNoiseTexture(gpuDevice);
      }

      if (fogViews[0] == null || i != texWidth || j != texHeight) {
         release();
         byte b = 12;

         for (int i2 = 0; i2 < fogTextures.length; i2++) {
            int i3 = i2;
            fogTextures[i2] = gpuDevice.createTexture(() -> "jldlc fog " + i3, b, TextureFormat.RGBA8, i, j, 1, 1);
            fogViews[i2] = gpuDevice.createTextureView(fogTextures[i2]);
         }

         texWidth = i;
         texHeight = j;
      }
   }

   private static void createNoiseTexture(GpuDevice gpuDevice) {
      Random random = new Random(99540742L);
      int[] is = new int[65536];
      int[] is2 = new int[65536];

      for (int i = 0; i < is.length; i++) {
         is[i] = random.nextInt(256);
         is2[i] = random.nextInt(256);
      }

      NativeImage nativeImage = new NativeImage(Format.RGBA, 256, 256, false);

      try {
         for (int i2 = 0; i2 < 256; i2++) {
            for (int i3 = 0; i3 < 256; i3++) {
               int i4 = (i2 + 17 & 0xFF) * 256 + (i3 + 37 & 0xFF);
               int i5 = i2 * 256 + i3;
               nativeImage.setPixel(i3, i2, is2[i5] << 24 | is[i4] << 16 | is[i5] << 8 | is2[i4]);
            }
         }

         byte b = 5;
         noiseTexture = gpuDevice.createTexture(() -> "jldlc fog noise", b, TextureFormat.RGBA8, 256, 256, 1, 1);
         noiseView = gpuDevice.createTextureView(noiseTexture);
         gpuDevice.createCommandEncoder().writeToTexture(noiseTexture, nativeImage);
      } catch (Throwable throwable2) {
         try {
            nativeImage.close();
         } catch (Throwable throwable) {
            throwable2.addSuppressed(throwable);
         }

         throw throwable2;
      }

      nativeImage.close();
   }
}
