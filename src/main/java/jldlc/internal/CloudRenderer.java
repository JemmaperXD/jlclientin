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
import java.util.ArrayDeque;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.Consumer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class CloudRenderer {
   public static final int UNIFORM_SIZE = 368;
   private static final int uzf = 528;
   @Nullable
   private static GpuTexture noiseTexture;
   @Nullable
   private static GpuTextureView noiseView;
   @Nullable
   private static GpuTexture weatherTexture;
   @Nullable
   private static GpuTextureView weatherView;
   private static boolean baseTexturesInit;
   private static final GpuTexture[] renderTextures = new GpuTexture[4];
   private static final GpuTextureView[] renderViews = new GpuTextureView[4];
   private static int fullWidth = -1;
   private static int fullHeight = -1;
   @Nullable
   private static GpuBuffer uniformBuffer;
   private static int lowWidth = -1;
   private static int lowHeight = -1;
   private static int historyIndex = 2;
   private static boolean hasHistory;
   private static int frameCounter;
   private static boolean failed;
   private static boolean timingEnabled;
   private static final ArrayDeque<GpuQuery> pendingQueries = new ArrayDeque<>();
   private static long totalNanos;
   private static int sampleCount;

   private CloudRenderer() {
   }

   public static boolean draw(float f, float g, boolean bl, float h, float i, Consumer<Std140Builder> consumer) {
      if (!failed
         && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.CLOUD_NOISE)
         && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.CLOUD_W)
         && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.CLOUD_MARCH)
         && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.CLOUD_RESOLVE)
         && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.CLOUD_RAYS)
         && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.CLOUD_COMPOSITE)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         GpuBufferSlice gpuBufferSlice2 = RenderSystem.getShaderFog();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         GpuTextureView gpuTextureView3 = WeatherRenderer.heightView();
         if (gpuBufferSlice != null && gpuBufferSlice2 != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               int i2 = Math.max(1, Math.round(framebuffer.width * f));
               int i3 = Math.max(1, Math.round(framebuffer.height * f));
               GpuDevice gpuDevice = RenderSystem.getDevice();
               ensureTargets(gpuDevice, i2, i3, framebuffer.width, framebuffer.height);
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               if (!baseTexturesInit) {
                  RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc cloud noise", noiseView, OptionalInt.empty());

                  try {
                     renderPass.setPipeline(ShaderPipelineCatalog.CLOUD_NOISE);
                     renderPass.draw(0, 3);
                  } catch (Throwable throwable14) {
                     if (renderPass != null) {
                        try {
                           renderPass.close();
                        } catch (Throwable throwable7) {
                           throwable14.addSuppressed(throwable7);
                        }
                     }

                     throw throwable14;
                  }

                  if (renderPass != null) {
                     renderPass.close();
                  }

                  renderPass = commandEncoder.createRenderPass(() -> "jldlc cloud weather", weatherView, OptionalInt.empty());

                  try {
                     renderPass.setPipeline(ShaderPipelineCatalog.CLOUD_W);
                     renderPass.draw(0, 3);
                  } catch (Throwable throwable13) {
                     if (renderPass != null) {
                        try {
                           renderPass.close();
                        } catch (Throwable throwable6) {
                           throwable13.addSuppressed(throwable6);
                        }
                     }

                     throw throwable13;
                  }

                  if (renderPass != null) {
                     renderPass.close();
                  }

                  baseTexturesInit = true;
               }

               frameCounter = frameCounter + 1 & 1023;
               boolean flag = hasHistory && bl;
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 368)
                     .putVec4(i2, i3, framebuffer.width, framebuffer.height)
                     .putVec4(frameCounter, flag ? 1.0F : 0.0F, h, i);
                  consumer.accept(std140Builder);
                  std140Builder.putVec4(radicalInverse(frameCounter & 15, 2), radicalInverse(frameCounter & 15, 3), g, 0.0F);
                  commandEncoder.writeToBuffer(uniformBuffer.slice(), std140Builder.get());
               } catch (Throwable throwable12) {
                  if (memoryStack != null) {
                     try {
                        memoryStack.close();
                     } catch (Throwable throwable5) {
                        throwable12.addSuppressed(throwable5);
                     }
                  }

                  throw throwable12;
               }

               if (memoryStack != null) {
                  memoryStack.close();
               }

               GpuTextureView gpuTextureView6 = renderViews[0];
               GpuTextureView gpuTextureView7 = renderViews[1];
               GpuTextureView gpuTextureView4 = renderViews[historyIndex];
               GpuTextureView gpuTextureView5 = renderViews[5 - historyIndex];
               GpuQuery gpuQuery = timingEnabled ? commandEncoder.timerQueryBegin() : null;
               RenderPass renderPass2 = commandEncoder.createRenderPass(() -> "jldlc cloud march", gpuTextureView6, OptionalInt.empty());

               try {
                  renderPass2.setPipeline(ShaderPipelineCatalog.CLOUD_MARCH);
                  renderPass2.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.bindTexture("CloudNoise", noiseView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass2.bindTexture("CloudW", weatherView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass2.bindTexture("HeightSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.setUniform("Projection", gpuBufferSlice);
                  renderPass2.setUniform("Fog", gpuBufferSlice2);
                  renderPass2.setUniform("JldlcCloud", uniformBuffer);
                  renderPass2.draw(0, 3);
               } catch (Throwable throwable11) {
                  if (renderPass2 != null) {
                     try {
                        renderPass2.close();
                     } catch (Throwable throwable4) {
                        throwable11.addSuppressed(throwable4);
                     }
                  }

                  throw throwable11;
               }

               if (renderPass2 != null) {
                  renderPass2.close();
               }

               renderPass2 = commandEncoder.createRenderPass(() -> "jldlc cloud resolve", gpuTextureView5, OptionalInt.empty());

               try {
                  renderPass2.setPipeline(ShaderPipelineCatalog.CLOUD_RESOLVE);
                  renderPass2.bindTexture("RawSampler", gpuTextureView6, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.bindTexture("HistorySampler", gpuTextureView4, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass2.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.setUniform("Projection", gpuBufferSlice);
                  renderPass2.setUniform("JldlcCloud", uniformBuffer);
                  renderPass2.draw(0, 3);
               } catch (Throwable throwable10) {
                  if (renderPass2 != null) {
                     try {
                        renderPass2.close();
                     } catch (Throwable throwable3) {
                        throwable10.addSuppressed(throwable3);
                     }
                  }

                  throw throwable10;
               }

               if (renderPass2 != null) {
                  renderPass2.close();
               }

               renderPass2 = commandEncoder.createRenderPass(() -> "jldlc sun rays", gpuTextureView7, OptionalInt.empty());

               try {
                  renderPass2.setPipeline(ShaderPipelineCatalog.CLOUD_RAYS);
                  renderPass2.bindTexture("CloudSampler", gpuTextureView5, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass2.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.setUniform("Projection", gpuBufferSlice);
                  renderPass2.setUniform("JldlcCloud", uniformBuffer);
                  renderPass2.draw(0, 3);
               } catch (Throwable throwable9) {
                  if (renderPass2 != null) {
                     try {
                        renderPass2.close();
                     } catch (Throwable throwable2) {
                        throwable9.addSuppressed(throwable2);
                     }
                  }

                  throw throwable9;
               }

               if (renderPass2 != null) {
                  renderPass2.close();
               }

               renderPass2 = commandEncoder.createRenderPass(() -> "jldlc cloud composite", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass2.setPipeline(ShaderPipelineCatalog.CLOUD_COMPOSITE);
                  renderPass2.bindTexture("CloudSampler", gpuTextureView5, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.bindTexture("RaysSampler", gpuTextureView7, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass2.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.bindTexture("CloudNoise", noiseView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass2.bindTexture("CloudW", weatherView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass2.bindTexture("HeightSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass2.setUniform("Projection", gpuBufferSlice);
                  renderPass2.setUniform("JldlcCloud", uniformBuffer);
                  renderPass2.draw(0, 3);
               } catch (Throwable throwable8) {
                  if (renderPass2 != null) {
                     try {
                        renderPass2.close();
                     } catch (Throwable throwable) {
                        throwable8.addSuppressed(throwable);
                     }
                  }

                  throw throwable8;
               }

               if (renderPass2 != null) {
                  renderPass2.close();
               }

               if (gpuQuery != null) {
                  commandEncoder.timerQueryEnd(gpuQuery);
                  pendingQueries.add(gpuQuery);
               }

               historyIndex = 5 - historyIndex;
               hasHistory = true;
               collectTimings();
               return true;
            } catch (Throwable throwable15) {
               failed = true;
               System.out.println("summer sky failed: " + throwable15);
               throwable15.printStackTrace();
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
      for (int i = 0; i < renderViews.length; i++) {
         if (renderViews[i] != null) {
            renderViews[i].close();
            renderViews[i] = null;
         }

         if (renderTextures[i] != null) {
            renderTextures[i].close();
            renderTextures[i] = null;
         }
      }

      lowWidth = -1;
      lowHeight = -1;
      fullWidth = -1;
      fullHeight = -1;
      hasHistory = false;
      failed = false;
   }

   private static float radicalInverse(int i, int j) {
      float f = 1.0F;
      float f2 = 0.0F;
      int i2 = i + 1;

      while (i2 > 0) {
         f /= j;
         f2 += f * (i2 % j);
         i2 /= j;
      }

      return f2;
   }

   private static void ensureTargets(GpuDevice gpuDevice, int i, int j, int k, int l) {
      if (uniformBuffer == null) {
         uniformBuffer = gpuDevice.createBuffer(() -> "jldlc summer sky", 136, 368L);
      }

      if (noiseView == null) {
         byte b = 12;
         noiseTexture = gpuDevice.createTexture(() -> "jldlc cloud noise", b, TextureFormat.RGBA8, 528, 528, 1, 1);
         noiseView = gpuDevice.createTextureView(noiseTexture);
         weatherTexture = gpuDevice.createTexture(() -> "jldlc cloud weather", b, TextureFormat.RGBA8, 256, 256, 1, 1);
         weatherView = gpuDevice.createTextureView(weatherTexture);
         baseTexturesInit = false;
      }

      if (renderViews[0] == null || i != lowWidth || j != lowHeight || k != fullWidth || l != fullHeight) {
         release();
         byte b2 = 12;

         for (int i2 = 0; i2 < renderTextures.length; i2++) {
            int i3 = i2;
            int i4 = i2 < 2 ? i : k;
            int i5 = i2 < 2 ? j : l;
            renderTextures[i2] = gpuDevice.createTexture(() -> "jldlc summer sky " + i3, b2, TextureFormat.RGBA8, i4, i5, 1, 1);
            renderViews[i2] = gpuDevice.createTextureView(renderTextures[i2]);
         }

         lowWidth = i;
         lowHeight = j;
         fullWidth = k;
         fullHeight = l;
      }
   }
}
