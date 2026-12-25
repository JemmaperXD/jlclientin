package jldlc.modules.render;

import jldlc.internal.JLog;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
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
import jldlc.config.settings.NumberSetting;
import jldlc.internal.EmergencyShutdown;
import jldlc.internal.ShaderPipelineCatalog;
import jldlc.internal.TextFormat;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.OptionalInt;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import org.lwjgl.system.MemoryStack;

public class AspectRatio extends Module {
   private static AspectRatio instance;
   private final NumberSetting ratio = this.add(new NumberSetting("Ratio", 1.33, 0.5, 3.0, 0.01).format(d -> TextFormat.fixed(d, 2) + " : 1"));
   private static final RenderPipeline STRETCH_PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withLocation(Identifier.fromNamespaceAndPath("jldlc", "pipeline/stretch"))
      .withVertexShader(Identifier.fromNamespaceAndPath("jldlc", "core/blur"))
      .withFragmentShader(Identifier.fromNamespaceAndPath("jldlc", "core/stretch"))
      .withSampler("InSampler")
      .withUniform("JldlcStretch", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   private GpuTexture copyTexture;
   private GpuTextureView textureView;
   private GpuBuffer uniformBuffer;
   private int textureWidth = -1;
   private int textureHeight = -1;
   private boolean failed;

   public AspectRatio() {
      super("AspectRatio", "Stretched resolution: change the screen's width with a slider", Category.RENDER);
      instance = this;
   }

   @Override
   protected void onDisable() {
      this.releaseTargets();
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      AspectRatio aspectRatio = instance;
      if (aspectRatio != null && aspectRatio.isEnabled() && !aspectRatio.failed && !EmergencyShutdown.armed()) {
         aspectRatio.applyStretch();
      }
   }

   private void applyStretch() {
      Minecraft client = Minecraft.getInstance();
      RenderTarget framebuffer = client.getMainRenderTarget();
      if (client.level != null && framebuffer != null && framebuffer.getColorTexture() != null && framebuffer.width >= 4 && framebuffer.height >= 4) {
         float f = (float)framebuffer.width / framebuffer.height;
         float f2 = (float)this.ratio.get();
         if (!(Math.abs(f2 - f) < 0.005F) && ShaderPipelineCatalog.ensure(STRETCH_PIPELINE)) {
            float f3 = Math.min(1.0F, f2 / f);
            float f4 = Math.min(1.0F, f / f2);

            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               this.ensureTargets(gpuDevice, framebuffer.width, framebuffer.height);
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               commandEncoder.copyTextureToTexture(framebuffer.getColorTexture(), this.copyTexture, 0, 0, 0, 0, 0, framebuffer.width, framebuffer.height);
               MemoryStack memoryStack = MemoryStack.stackPush();

               try {
                  commandEncoder.writeToBuffer(this.uniformBuffer.slice(), Std140Builder.onStack(memoryStack, 16).putVec4((1.0F - f3) * 0.5F, (1.0F - f4) * 0.5F, f3, f4).get());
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

               RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc aspect ratio", framebuffer.getColorTextureView(), OptionalInt.empty());

               try {
                  renderPass.setPipeline(STRETCH_PIPELINE);
                  renderPass.bindTexture("InSampler", this.textureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  renderPass.setUniform("JldlcStretch", this.uniformBuffer);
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
            } catch (Throwable throwable5) {
               this.failed = true;
               JLog.out.println("[jldlc] aspect ratio unavailable: " + throwable5);
            }
         }
      }
   }

   private void ensureTargets(GpuDevice gpuDevice, int i, int j) {
      if (this.uniformBuffer == null) {
         this.uniformBuffer = gpuDevice.createBuffer(() -> "jldlc aspect ratio", 136, 16L);
      }

      if (this.textureView == null || i != this.textureWidth || j != this.textureHeight) {
         this.releaseTargets();
         byte b = 5;
         this.copyTexture = gpuDevice.createTexture(() -> "jldlc aspect ratio", b, TextureFormat.RGBA8, i, j, 1, 1);
         this.textureView = gpuDevice.createTextureView(this.copyTexture);
         this.textureWidth = i;
         this.textureHeight = j;
      }
   }

   private void releaseTargets() {
      if (this.textureView != null) {
         this.textureView.close();
         this.textureView = null;
      }

      if (this.copyTexture != null) {
         this.copyTexture.close();
         this.copyTexture = null;
      }

      this.textureWidth = -1;
      this.textureHeight = -1;
   }
}
