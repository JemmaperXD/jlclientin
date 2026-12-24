package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class HandFxRenderer {
   private static final int vhg = 96;
   public static final RenderPipeline MASK = RenderPipeline.builder(new Snippet[0])
      .withLocation(ShaderPipelineCatalog.id("pipeline/hand_mask"))
      .withVertexShader(ShaderPipelineCatalog.id("core/blur"))
      .withFragmentShader(ShaderPipelineCatalog.id("core/hand_mask"))
      .withSampler("DepthSampler")
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline FX = RenderPipeline.builder(new Snippet[0])
      .withLocation(ShaderPipelineCatalog.id("pipeline/hand_fx"))
      .withVertexShader(ShaderPipelineCatalog.id("core/blur"))
      .withFragmentShader(ShaderPipelineCatalog.id("core/hand_fx"))
      .withSampler("DepthSampler")
      .withSampler("GlowSampler")
      .withUniform("JldlcHands", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   private static HandFxState handsEffect;
   private static final GpuTexture[] glowTextures = new GpuTexture[7];
   private static final GpuTextureView[] glowViews = new GpuTextureView[7];
   @Nullable
   private static GpuBuffer uniformBuffer;
   private static int lastWidth = -1;
   private static int lastHeight = -1;
   private static boolean failed;

   private HandFxRenderer() {
   }

   public static void register(HandFxState arg) {
      handsEffect = arg;
   }

   static void afterHands(LocalPlayer arg, float f) {
      HandFxState vhe2 = handsEffect;
      if (vhe2 != null && vhe2.active() && !failed) {
         if (ShaderPipelineCatalog.ensure(MASK) && ShaderPipelineCatalog.ensure(FX) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_DOWN) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_UP)) {
            RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
            GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
            GpuTextureView gpuTextureView2 = framebuffer.getDepthTextureView();
            if (gpuTextureView != null && gpuTextureView2 != null && framebuffer.width >= 16 && framebuffer.height >= 16) {
               try {
                  GpuDevice gpuDevice = RenderSystem.getDevice();
                  ensureTargets(gpuDevice, framebuffer.width, framebuffer.height);
                  CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
                  int[] is = vhe2.colors(arg);
                  MemoryStack memoryStack = MemoryStack.stackPush();

                  try {
                     ByteBuffer byteBuffer = Std140Builder.onStack(memoryStack, 96)
                        .putVec4(framebuffer.width, framebuffer.height, 1.0F / framebuffer.width, 1.0F / framebuffer.height)
                        .putVec4(vhe2.time(), 0.0F, vhe2.fill(), vhe2.glow())
                        .putVec4((is[0] >> 16 & 0xFF) / 255.0F, (is[0] >> 8 & 0xFF) / 255.0F, (is[0] & 0xFF) / 255.0F, 1.0F)
                        .putVec4((is[1] >> 16 & 0xFF) / 255.0F, (is[1] >> 8 & 0xFF) / 255.0F, (is[1] & 0xFF) / 255.0F, 1.0F)
                        .putVec4(vhe2.rim(), 0.0F, 0.0F, 0.0F)
                        .putVec4(0.0F, 0.0F, 0.0F, 0.0F)
                        .get();
                     commandEncoder.writeToBuffer(uniformBuffer.slice(), byteBuffer);
                  } catch (Throwable throwable6) {
                     if (memoryStack != null) {
                        try {
                           memoryStack.close();
                        } catch (Throwable throwable3) {
                           throwable6.addSuppressed(throwable3);
                        }
                     }

                     throw throwable6;
                  }

                  if (memoryStack != null) {
                     memoryStack.close();
                  }

                  RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc hand mask", glowViews[0], OptionalInt.empty());

                  try {
                     renderPass.setPipeline(MASK);
                     renderPass.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                     renderPass.draw(0, 3);
                  } catch (Throwable throwable5) {
                     if (renderPass != null) {
                        try {
                           renderPass.close();
                        } catch (Throwable throwable2) {
                           throwable5.addSuppressed(throwable2);
                        }
                     }

                     throw throwable5;
                  }

                  if (renderPass != null) {
                     renderPass.close();
                  }

                  GpuTextureView gpuTextureView3 = glowViews[0];
                  if (vhe2.glow() > 0.001F) {
                     runBlurPass(commandEncoder, ShaderPipelineCatalog.BLUR_DOWN, glowViews[0], glowViews[1]);
                     runBlurPass(commandEncoder, ShaderPipelineCatalog.BLUR_DOWN, glowViews[1], glowViews[2]);
                     runBlurPass(commandEncoder, ShaderPipelineCatalog.BLUR_DOWN, glowViews[2], glowViews[3]);
                     runBlurPass(commandEncoder, ShaderPipelineCatalog.BLUR_UP, glowViews[3], glowViews[4]);
                     runBlurPass(commandEncoder, ShaderPipelineCatalog.BLUR_UP, glowViews[4], glowViews[5]);
                     runBlurPass(commandEncoder, ShaderPipelineCatalog.BLUR_UP, glowViews[5], glowViews[6]);
                     gpuTextureView3 = glowViews[6];
                  }

                  RenderPass renderPass2 = commandEncoder.createRenderPass(() -> "jldlc hand shader", gpuTextureView, OptionalInt.empty());

                  try {
                     renderPass2.setPipeline(FX);
                     renderPass2.bindTexture("DepthSampler", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                     renderPass2.bindTexture("GlowSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                     renderPass2.setUniform("JldlcHands", uniformBuffer);
                     renderPass2.draw(0, 3);
                  } catch (Throwable throwable4) {
                     if (renderPass2 != null) {
                        try {
                           renderPass2.close();
                        } catch (Throwable throwable) {
                           throwable4.addSuppressed(throwable);
                        }
                     }

                     throw throwable4;
                  }

                  if (renderPass2 != null) {
                     renderPass2.close();
                  }
               } catch (Throwable throwable7) {
                  failed = true;
                  System.out.println("hand shader failed, turned off: " + throwable7);
               }
            }
         }
      }
   }

   private static void runBlurPass(CommandEncoder commandEncoder, RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc hand glow", gpuTextureView2, OptionalInt.empty());

      try {
         renderPass.setPipeline(renderPipeline);
         renderPass.bindTexture("InSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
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

   private static void ensureTargets(GpuDevice gpuDevice, int i, int j) {
      if (uniformBuffer == null) {
         uniformBuffer = gpuDevice.createBuffer(() -> "jldlc hands", 136, 96L);
      }

      if (glowViews[0] == null || i != lastWidth || j != lastHeight) {
         for (int i2 = 0; i2 < glowTextures.length; i2++) {
            if (glowViews[i2] != null) {
               glowViews[i2].close();
               glowTextures[i2].close();
            }
         }

         int[] is = new int[]{2, 4, 8, 16, 8, 4, 2};
         byte b = 12;

         for (int i3 = 0; i3 < glowTextures.length; i3++) {
            int i4 = Math.max(1, i / is[i3]);
            int i5 = Math.max(1, j / is[i3]);
            int i6 = i3;
            glowTextures[i3] = gpuDevice.createTexture(() -> "jldlc hands " + i6, b, TextureFormat.RGBA8, i4, i5, 1, 1);
            glowViews[i3] = gpuDevice.createTextureView(glowTextures[i3]);
         }

         lastWidth = i;
         lastHeight = j;
      }
   }
}
