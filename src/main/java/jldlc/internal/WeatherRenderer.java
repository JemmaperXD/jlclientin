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
import java.util.OptionalDouble;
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

public final class WeatherRenderer {
   public static final int UNIFORM_SIZE = 1328;
   public static final int SEASON_UNIFORM_SIZE = 1408;
   public static final int HEIGHT_SIZE = 128;
   @Nullable
   private static GpuTexture sceneTexture;
   @Nullable
   private static GpuTextureView sceneView;
   @Nullable
   private static GpuTexture noiseTexture;
   @Nullable
   private static GpuTextureView noiseView;
   @Nullable
   private static GpuTexture heightTexture;
   @Nullable
   private static GpuTextureView heightView;
   @Nullable
   private static GpuBuffer wetBuffer;
   @Nullable
   private static GpuBuffer seasonBuffer;
   @Nullable
   private static GpuTexture terrainDepthTexture;
   @Nullable
   private static GpuTextureView terrainDepthView;
   @Nullable
   private static GpuTexture entityDepthTexture;
   @Nullable
   private static GpuTextureView entityDepthView;
   private static int sceneWidth = -1;
   private static int sceneHeight = -1;
   private static int depthWidth = -1;
   private static int depthHeight = -1;
   private static boolean entityMaskWanted;
   private static boolean terrainMaskReady;
   private static boolean entityMaskReady;
   private static boolean failed;
   private static boolean timingEnabled;
   private static final ArrayDeque<GpuQuery> pendingQueries = new ArrayDeque<>();
   private static long totalNanos;
   private static int queryCount;

   private WeatherRenderer() {
   }

   public static boolean draw(Consumer<Std140Builder> consumer) {
      return drawPass(ShaderPipelineCatalog.WET, false, 1328, "JldlcWet", consumer);
   }

   public static boolean drawSeason(Consumer<Std140Builder> consumer) {
      return drawPass(ShaderPipelineCatalog.SEASON, true, 1408, "JldlcSeason", consumer);
   }

   @Nullable
   public static GpuTextureView heightView() {
      return heightView;
   }

   public static GpuTextureView noiseView(GpuDevice gpuDevice) {
      if (noiseView == null) {
         createNoiseTexture(gpuDevice);
      }

      return noiseView;
   }

   @Nullable
   public static GpuTextureView terrainDepthView() {
      return terrainDepthView;
   }

   @Nullable
   public static GpuTextureView entityDepthView() {
      return entityDepthView;
   }

   public static void maskUsed() {
      terrainMaskReady = false;
      entityMaskReady = false;
   }

   public static void wantEntityMask(boolean bl) {
      entityMaskWanted = bl;
      if (!bl) {
         terrainMaskReady = false;
         entityMaskReady = false;
      }
   }

   public static boolean entityMask() {
      RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
      return terrainMaskReady && entityMaskReady && entityDepthView != null && depthWidth == framebuffer.width && depthHeight == framebuffer.height;
   }

   public static void captureDepth(boolean bl) {
      if (entityMaskWanted && !failed) {
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTexture gpuTexture = framebuffer.getDepthTexture();
         if (gpuTexture != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               ensureDepthMasks(gpuDevice, framebuffer.width, framebuffer.height);
               gpuDevice.createCommandEncoder().copyTextureToTexture(gpuTexture, bl ? entityDepthTexture : terrainDepthTexture, 0, 0, 0, 0, 0, framebuffer.width, framebuffer.height);
               if (bl) {
                  entityMaskReady = terrainMaskReady;
               } else {
                  terrainMaskReady = true;
                  entityMaskReady = false;
               }
            } catch (Throwable throwable) {
               entityMaskWanted = false;
               terrainMaskReady = false;
               entityMaskReady = false;
               System.out.println("weather entity mask failed: " + throwable);
            }
         }
      }
   }

   public static void drawParticles(int i) {
      if (!failed && i > 0 && seasonBuffer != null && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.SEASON_PARTICLES)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuTextureView != null && gpuTextureView2 != null && heightView != null) {
            try {
               CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
               GpuQuery gpuQuery = timingEnabled ? commandEncoder.timerQueryBegin() : null;
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc season particles", gpuTextureView, OptionalInt.empty(), gpuTextureView2, OptionalDouble.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.SEASON_PARTICLES);
                  renderPass.bindTexture("HeightSampler", heightView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcSeason", seasonBuffer);
                  renderPass.draw(0, i * 6);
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

               if (gpuQuery != null) {
                  commandEncoder.timerQueryEnd(gpuQuery);
                  pendingQueries.add(gpuQuery);
               }
            } catch (Throwable throwable3) {
               failed = true;
               System.out.println("season particles failed: " + throwable3);
               throwable3.printStackTrace();
            }
         }
      }
   }

   public static void gradeSeason() {
      if (!failed && seasonBuffer != null && sceneView != null && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.SEASON_GRADE) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         if (gpuBufferSlice != null && gpuTextureView != null && framebuffer.width == sceneWidth && framebuffer.height == sceneHeight) {
            try {
               CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
               GpuQuery gpuQuery = timingEnabled ? commandEncoder.timerQueryBegin() : null;
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc season grade copy", sceneView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.BLUR_COPY);
                  renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.draw(0, 3);
               } catch (Throwable throwable4) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable2) {
                        throwable4.addSuppressed(throwable2);
                     }
                  }

                  throw throwable4;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc season grade", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.SEASON_GRADE);
                  renderPass.bindTexture("SceneSampler", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcSeason", seasonBuffer);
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
                  pendingQueries.add(gpuQuery);
               }
            } catch (Throwable throwable5) {
               failed = true;
               System.out.println("season grade failed: " + throwable5);
               throwable5.printStackTrace();
            }
         }
      }
   }

   private static boolean drawPass(RenderPipeline renderPipeline, boolean bl, int i, String string, Consumer<Std140Builder> consumer) {
      if (!failed && ShaderPipelineCatalog.ensure(renderPipeline) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         GpuBufferSlice gpuBufferSlice2 = RenderSystem.getShaderFog();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuBufferSlice2 != null && gpuTextureView != null && gpuTextureView2 != null && framebuffer.getColorTexture() != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               ensureResources(gpuDevice, framebuffer.width, framebuffer.height);
               GpuBuffer gpuBuffer = bl ? seasonBuffer : wetBuffer;
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  Std140Builder std140Builder = Std140Builder.onStack(memoryStack, i)
                     .putVec4(framebuffer.width, framebuffer.height, 1.0F / framebuffer.width, 1.0F / framebuffer.height);
                  consumer.accept(std140Builder);
                  commandEncoder.writeToBuffer(gpuBuffer.slice(), std140Builder.get());
               } catch (Throwable throwable5) {
                  if (memoryStack != null) {
                     try {
                        memoryStack.close();
                     } catch (Throwable throwable3) {
                        throwable5.addSuppressed(throwable3);
                     }
                  }

                  throw throwable5;
               }

               if (memoryStack != null) {
                  memoryStack.close();
               }

               GpuQuery gpuQuery = timingEnabled ? commandEncoder.timerQueryBegin() : null;
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc weather scene copy", sceneView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.BLUR_COPY);
                  renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.draw(0, 3);
               } catch (Throwable throwable4) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable2) {
                        throwable4.addSuppressed(throwable2);
                     }
                  }

                  throw throwable4;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc weather", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(renderPipeline);
                  renderPass.bindTexture("SceneSampler", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("NoiseSampler", noiseView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.bindTexture("HeightSampler", heightView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  if (bl) {
                     boolean flag = entityMask();
                     renderPass.bindTexture("TerrainDepthSampler", flag ? terrainDepthView : gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                     renderPass.bindTexture("EntityDepthSampler", flag ? entityDepthView : gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  }

                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("Fog", gpuBufferSlice2);
                  renderPass.setUniform(string, gpuBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable6) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable) {
                        throwable6.addSuppressed(throwable);
                     }
                  }

                  throw throwable6;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               if (bl) {
                  terrainMaskReady = false;
                  entityMaskReady = false;
               }

               if (gpuQuery != null) {
                  commandEncoder.timerQueryEnd(gpuQuery);
                  pendingQueries.add(gpuQuery);
               }

               collectQueries();
               return true;
            } catch (Throwable throwable7) {
               failed = true;
               System.out.println("weather pass failed: " + throwable7);
               throwable7.printStackTrace();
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
      collectQueries();
      double d = queryCount == 0 ? -1.0 : totalNanos / 1000000.0 / queryCount;
      totalNanos = 0L;
      queryCount = 0;
      return d;
   }

   private static void collectQueries() {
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

   public static void uploadHeights(int[] is) {
      if (!failed) {
         try {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            ensureHeightTexture(gpuDevice);
            NativeImage nativeImage = new NativeImage(Format.RGBA, 128, 128, false);

            try {
               for (int i = 0; i < 128; i++) {
                  for (int i2 = 0; i2 < 128; i2++) {
                     nativeImage.setPixel(i2, i, is[i * 128 + i2]);
                  }
               }

               gpuDevice.createCommandEncoder().writeToTexture(heightTexture, nativeImage);
            } catch (Throwable throwable2) {
               try {
                  nativeImage.close();
               } catch (Throwable throwable) {
                  throwable2.addSuppressed(throwable);
               }

               throw throwable2;
            }

            nativeImage.close();
         } catch (Throwable throwable3) {
            failed = true;
            System.out.println("weather heights failed: " + throwable3);
         }
      }
   }

   public static void release() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }

      if (sceneTexture != null) {
         sceneTexture.close();
         sceneTexture = null;
      }

      releaseDepthMasks();
      sceneWidth = -1;
      sceneHeight = -1;
      entityMaskWanted = false;
      terrainMaskReady = false;
      entityMaskReady = false;
      failed = false;
   }

   private static void releaseDepthMasks() {
      if (terrainDepthView != null) {
         terrainDepthView.close();
         terrainDepthTexture.close();
         terrainDepthView = null;
         terrainDepthTexture = null;
      }

      if (entityDepthView != null) {
         entityDepthView.close();
         entityDepthTexture.close();
         entityDepthView = null;
         entityDepthTexture = null;
      }

      depthWidth = -1;
      depthHeight = -1;
   }

   private static void ensureDepthMasks(GpuDevice gpuDevice, int i, int j) {
      if (terrainDepthView == null || i != depthWidth || j != depthHeight) {
         releaseDepthMasks();
         byte b = 5;
         terrainDepthTexture = gpuDevice.createTexture(() -> "jldlc weather terrain depth", b, TextureFormat.DEPTH32, i, j, 1, 1);
         terrainDepthView = gpuDevice.createTextureView(terrainDepthTexture);
         entityDepthTexture = gpuDevice.createTexture(() -> "jldlc weather entity depth", b, TextureFormat.DEPTH32, i, j, 1, 1);
         entityDepthView = gpuDevice.createTextureView(entityDepthTexture);
         depthWidth = i;
         depthHeight = j;
      }
   }

   private static void ensureResources(GpuDevice gpuDevice, int i, int j) {
      if (wetBuffer == null) {
         wetBuffer = gpuDevice.createBuffer(() -> "jldlc wet", 136, 1328L);
      }

      if (seasonBuffer == null) {
         seasonBuffer = gpuDevice.createBuffer(() -> "jldlc season", 136, 1408L);
      }

      if (noiseView == null) {
         createNoiseTexture(gpuDevice);
      }

      ensureHeightTexture(gpuDevice);
      if (sceneView == null || i != sceneWidth || j != sceneHeight) {
         if (sceneView != null) {
            sceneView.close();
            sceneTexture.close();
         }

         byte b = 12;
         sceneTexture = gpuDevice.createTexture(() -> "jldlc weather scene", b, TextureFormat.RGBA8, i, j, 1, 1);
         sceneView = gpuDevice.createTextureView(sceneTexture);
         sceneWidth = i;
         sceneHeight = j;
      }
   }

   private static void ensureHeightTexture(GpuDevice gpuDevice) {
      if (heightView == null) {
         byte b = 5;
         heightTexture = gpuDevice.createTexture(() -> "jldlc weather heights", b, TextureFormat.RGBA8, 128, 128, 1, 1);
         heightView = gpuDevice.createTextureView(heightTexture);
      }
   }

   private static void createNoiseTexture(GpuDevice gpuDevice) {
      Random random = new Random(65532160L);
      NativeImage nativeImage = new NativeImage(Format.RGBA, 256, 256, false);

      try {
         for (int i = 0; i < 256; i++) {
            for (int i2 = 0; i2 < 256; i2++) {
               nativeImage.setPixel(i2, i, random.nextInt());
            }
         }

         byte b = 5;
         noiseTexture = gpuDevice.createTexture(() -> "jldlc weather noise", b, TextureFormat.RGBA8, 256, 256, 1, 1);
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
