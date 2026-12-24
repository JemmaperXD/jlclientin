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
import java.util.Arrays;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.Consumer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class StormRenderer {
   public static final int UNIFORM_SIZE = 4288;
   public static final int BOLT_SEGMENTS = 80;
   public static final int DROPS = 16;
   private static final int PROBE_WIDTH = 512;
   private static final int PROBE_HEIGHT = 128;
   @Nullable
   private static GpuBuffer uniformBuffer;
   @Nullable
   private static GpuTexture sceneTexture;
   @Nullable
   private static GpuTextureView sceneView;
   @Nullable
   private static GpuTexture probeTexture;
   @Nullable
   private static GpuTextureView probeView;
   @Nullable
   private static GpuTexture probeBlurTexture;
   @Nullable
   private static GpuTextureView probeBlurView;
   @Nullable
   private static GpuTexture skyHalfTexture;
   @Nullable
   private static GpuTextureView skyHalfView;
   private static int targetWidth = -1;
   private static int targetHeight = -1;
   private static boolean uploaded;
   private static boolean failed;
   private static boolean timingEnabled;
   private static final String[] PASS_NAMES = new String[]{"sky", "wet", "rain", "grade", "drops"};
   private static final ArrayDeque<GpuQuery> openQueries = new ArrayDeque<>();
   private static final ArrayDeque<Integer> queryPasses = new ArrayDeque<>();
   private static final long[] passNanos = new long[PASS_NAMES.length];
   private static long totalNanos;
   private static int frameCount;

   private StormRenderer() {
   }

   public static boolean upload(Consumer<Std140Builder> consumer) {
      uploaded = false;
      if (failed) {
         return false;
      } else {
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         if (framebuffer.getColorTextureView() != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               ensureTargets(gpuDevice, framebuffer.width, framebuffer.height);
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 4288)
                     .putVec4(framebuffer.width, framebuffer.height, 1.0F / framebuffer.width, 1.0F / framebuffer.height);
                  consumer.accept(std140Builder);
                  gpuDevice.createCommandEncoder().writeToBuffer(uniformBuffer.slice(), std140Builder.get());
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

               uploaded = true;
               if (timingEnabled) {
                  frameCount++;
               }

               return true;
            } catch (Throwable throwable3) {
               fail("upload", throwable3);
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static void sky(int i) {
      if (uploaded && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.STORM_PROBE) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.STORM_PROBE_BLUR) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.STORM_SKY) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.STORM_SKY_COMPOSITE)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         if (gpuBufferSlice != null && gpuTextureView != null && gpuTextureView2 != null && skyHalfView != null && framebuffer.width == targetWidth && framebuffer.height == targetHeight) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               GpuTextureView gpuTextureView3 = WeatherRenderer.noiseView(gpuDevice);
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               GpuQuery gpuQuery = beginTimerQuery(commandEncoder);
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc storm probe", probeView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.STORM_PROBE);
                  renderPass.bindTexture("NoiseSampler", gpuTextureView3, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable10) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable5) {
                        throwable10.addSuppressed(throwable5);
                     }
                  }

                  throw throwable10;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc storm probe blur", probeBlurView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.STORM_PROBE_BLUR);
                  renderPass.bindTexture("ProbeSampler", probeView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable9) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable4) {
                        throwable9.addSuppressed(throwable4);
                     }
                  }

                  throw throwable9;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc storm sky", skyHalfView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.STORM_SKY);
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("NoiseSampler", gpuTextureView3, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable8) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable3) {
                        throwable8.addSuppressed(throwable3);
                     }
                  }

                  throw throwable8;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               renderPass = commandEncoder.createRenderPass(() -> "jldlc storm sky composite", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.STORM_SKY_COMPOSITE);
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("HalfSampler", skyHalfView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
                  renderPass.draw(0, 3);
               } catch (Throwable throwable7) {
                  if (renderPass != null) {
                     try {
                        renderPass.close();
                     } catch (Throwable throwable2) {
                        throwable7.addSuppressed(throwable2);
                     }
                  }

                  throw throwable7;
               }

               if (renderPass != null) {
                  renderPass.close();
               }

               if (i > 0 && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.STORM_BOLT)) {
                  renderPass = commandEncoder.createRenderPass(() -> "jldlc storm bolt", gpuTextureView, OptionalInt.empty());

                  try {
                     renderPass.setPipeline(ShaderPipelineCatalog.STORM_BOLT);
                     renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                     renderPass.setUniform("Projection", gpuBufferSlice);
                     renderPass.setUniform("JldlcStorm", uniformBuffer);
                     renderPass.draw(0, 6);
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
               }

               endTimerQuery(commandEncoder, gpuQuery, 0);
            } catch (Throwable throwable11) {
               fail("sky", throwable11);
            }
         }
      }
   }

   public static void wet(boolean bl) {
      if (uploaded && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.STORM_WET) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         GpuBufferSlice gpuBufferSlice2 = RenderSystem.getShaderFog();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         GpuTextureView gpuTextureView3 = WeatherRenderer.heightView();
         if (gpuBufferSlice != null && gpuBufferSlice2 != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && framebuffer.width == targetWidth && framebuffer.height == targetHeight) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               GpuQuery gpuQuery = beginTimerQuery(commandEncoder);
               copyScene(commandEncoder, gpuTextureView);
               GpuTextureView gpuTextureView4 = bl ? WeatherRenderer.terrainDepthView() : null;
               GpuTextureView gpuTextureView5 = bl ? WeatherRenderer.entityDepthView() : null;
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc storm wet", gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.STORM_WET);
                  renderPass.bindTexture("SceneSampler", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("NoiseSampler", WeatherRenderer.noiseView(gpuDevice), RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.bindTexture("HeightSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("ProbeSampler", probeView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.bindTexture("ProbeBlurSampler", probeBlurView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
                  renderPass.bindTexture("TerrainDepthSampler", gpuTextureView4 != null ? gpuTextureView4 : gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.bindTexture("EntityDepthSampler", gpuTextureView5 != null ? gpuTextureView5 : gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("Fog", gpuBufferSlice2);
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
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

               WeatherRenderer.maskUsed();
               endTimerQuery(commandEncoder, gpuQuery, 1);
            } catch (Throwable throwable3) {
               fail("wet", throwable3);
            }
         }
      }
   }

   public static void rain(int i) {
      if (uploaded && i > 0 && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.RAIN)) {
         GpuBufferSlice gpuBufferSlice = RenderSystem.getProjectionMatrixBuffer();
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
         GpuTextureView gpuTextureView3 = WeatherRenderer.heightView();
         if (gpuBufferSlice != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null) {
            try {
               CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
               GpuQuery gpuQuery = beginTimerQuery(commandEncoder);
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc rain", gpuTextureView, OptionalInt.empty(), gpuTextureView2, OptionalDouble.empty());

               try {
                  renderPass.setPipeline(ShaderPipelineCatalog.RAIN);
                  renderPass.bindTexture("HeightSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  renderPass.setUniform("Projection", gpuBufferSlice);
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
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

               endTimerQuery(commandEncoder, gpuQuery, 2);
            } catch (Throwable throwable3) {
               fail("rain", throwable3);
            }
         }
      }
   }

   public static void grade() {
      runPass(ShaderPipelineCatalog.STORM_GRADE, "grade", 3);
   }

   public static void drops() {
      runPass(ShaderPipelineCatalog.STORM_DROPS, "drops", 4);
   }

   private static void runPass(RenderPipeline renderPipeline, String string, int i) {
      if (uploaded && ShaderPipelineCatalog.ensure(renderPipeline) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY)) {
         RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
         GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
         if (gpuTextureView != null && framebuffer.width == targetWidth && framebuffer.height == targetHeight) {
            try {
               CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
               GpuQuery gpuQuery = beginTimerQuery(commandEncoder);
               copyScene(commandEncoder, gpuTextureView);
               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc storm " + string, gpuTextureView, OptionalInt.empty());

               try {
                  renderPass.setPipeline(renderPipeline);
                  renderPass.bindTexture("SceneSampler", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.setUniform("JldlcStorm", uniformBuffer);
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

               endTimerQuery(commandEncoder, gpuQuery, i);
            } catch (Throwable throwable3) {
               fail(string, throwable3);
            }
         }
      }
   }

   private static void copyScene(CommandEncoder commandEncoder, GpuTextureView gpuTextureView) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc storm scene copy", sceneView, OptionalInt.empty());

      try {
         renderPass.setPipeline(ShaderPipelineCatalog.BLUR_COPY);
         renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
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

   @Nullable
   private static GpuQuery beginTimerQuery(CommandEncoder commandEncoder) {
      return timingEnabled ? commandEncoder.timerQueryBegin() : null;
   }

   private static void endTimerQuery(CommandEncoder commandEncoder, @Nullable GpuQuery gpuQuery, int i) {
      if (gpuQuery != null) {
         commandEncoder.timerQueryEnd(gpuQuery);
         openQueries.add(gpuQuery);
         queryPasses.add(i);
      }

      pollQueries();
   }

   private static void fail(String string, Throwable throwable) {
      failed = true;
      uploaded = false;
      System.out.println("storm " + string + " failed: " + throwable);
      throwable.printStackTrace();
   }

   public static void timing(boolean bl) {
      timingEnabled = bl;
      totalNanos = 0L;
      frameCount = 0;
      Arrays.fill(passNanos, 0L);
   }

   public static String gpuReport() {
      pollQueries();
      StringBuilder stringBuilder = new StringBuilder();
      int i = Math.max(1, frameCount);
      stringBuilder.append(String.format(Locale.ROOT, "%.2f ms/frame", totalNanos / 1000000.0 / i));

      for (int i2 = 0; i2 < PASS_NAMES.length; i2++) {
         stringBuilder.append(String.format(Locale.ROOT, " %s %.2f", PASS_NAMES[i2], passNanos[i2] / 1000000.0 / i));
      }

      totalNanos = 0L;
      frameCount = 0;
      Arrays.fill(passNanos, 0L);
      return stringBuilder.toString();
   }

   public static double gpuMillis() {
      pollQueries();
      double d = frameCount == 0 ? -1.0 : totalNanos / 1000000.0 / frameCount;
      totalNanos = 0L;
      frameCount = 0;
      Arrays.fill(passNanos, 0L);
      return d;
   }

   private static void pollQueries() {
      while (!openQueries.isEmpty()) {
         OptionalLong optionalLong = openQueries.peek().getValue();
         if (optionalLong.isEmpty()) {
            if (openQueries.size() < 32) {
               return;
            }

            openQueries.poll().close();
            queryPasses.poll();
         } else {
            openQueries.poll().close();
            int i = queryPasses.poll();
            totalNanos = totalNanos + optionalLong.getAsLong();
            passNanos[i] = passNanos[i] + optionalLong.getAsLong();
         }
      }
   }

   public static void release() {
      if (sceneView != null) {
         sceneView.close();
         sceneTexture.close();
         sceneView = null;
         sceneTexture = null;
      }

      if (probeView != null) {
         probeView.close();
         probeTexture.close();
         probeView = null;
         probeTexture = null;
      }

      if (probeBlurView != null) {
         probeBlurView.close();
         probeBlurTexture.close();
         probeBlurView = null;
         probeBlurTexture = null;
      }

      releaseSkyHalf();
      targetWidth = -1;
      targetHeight = -1;
      uploaded = false;
      failed = false;
   }

   private static void ensureTargets(GpuDevice gpuDevice, int i, int j) {
      if (uniformBuffer == null) {
         uniformBuffer = gpuDevice.createBuffer(() -> "jldlc storm", 136, 4288L);
      }

      byte b = 12;
      if (probeView == null) {
         probeTexture = gpuDevice.createTexture(() -> "jldlc storm probe", b, TextureFormat.RGBA8, 512, 128, 1, 1);
         probeView = gpuDevice.createTextureView(probeTexture);
         probeBlurTexture = gpuDevice.createTexture(() -> "jldlc storm probe blur", b, TextureFormat.RGBA8, 128, 32, 1, 1);
         probeBlurView = gpuDevice.createTextureView(probeBlurTexture);
      }

      if (sceneView == null || i != targetWidth || j != targetHeight) {
         if (sceneView != null) {
            sceneView.close();
            sceneTexture.close();
         }

         releaseSkyHalf();
         sceneTexture = gpuDevice.createTexture(() -> "jldlc storm scene", b, TextureFormat.RGBA8, i, j, 1, 1);
         sceneView = gpuDevice.createTextureView(sceneTexture);
         skyHalfTexture = gpuDevice.createTexture(() -> "jldlc storm sky half", b, TextureFormat.RGBA8, (i + 1) / 2, (j + 1) / 2, 1, 1);
         skyHalfView = gpuDevice.createTextureView(skyHalfTexture);
         targetWidth = i;
         targetHeight = j;
      }
   }

   private static void releaseSkyHalf() {
      if (skyHalfView != null) {
         skyHalfView.close();
         skyHalfTexture.close();
         skyHalfView = null;
         skyHalfTexture = null;
      }
   }
}
