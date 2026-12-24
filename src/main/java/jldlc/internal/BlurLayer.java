package jldlc.internal;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.util.OptionalInt;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Camera;
import org.jspecify.annotations.Nullable;

public final class BlurLayer {
   public static final int MAX_ITERATIONS = 6;
   public static final BlurLayer SCENE = new BlurLayer("scene");
   public static final BlurLayer BACKDROP = new BlurLayer("backdrop");
   public static final BlurLayer HUD = new BlurLayer("hud");
   public static final BlurLayer TAGS = new BlurLayer("tags");
   private final String label;
   private final GpuTexture[] mipTextures = new GpuTexture[6];
   private final GpuTextureView[] mipViews = new GpuTextureView[6];
   @Nullable
   private GpuTexture copyTexture;
   @Nullable
   private GpuTextureView copyView;
   private int width = -1;
   private int height = -1;
   @Nullable
   private GpuTextureView resultView;
   private long frame = -1L;
   private int iterations;
   @Nullable
   private Object sourceView;
   private boolean shared;
   private boolean reused;
   private double camX;
   private double camY;
   private double camZ;
   private float camYaw;
   private float camPitch;
   private static BlurLayer[] ALL_LAYERS;

   private BlurLayer(String string) {
      this.label = string;
   }

   public boolean capture(GuiGraphics arg, int i, @Nullable GpuTextureView gpuTextureView) {
      FrameClock.observe(arg);
      i = Math.max(0, Math.min(6, i));
      long l = FrameClock.frame();
      RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
      GpuTextureView gpuTextureView2 = gpuTextureView != null ? gpuTextureView : framebuffer.getColorTextureView();
      if (this.frame == l && this.iterations == i && this.sourceView == gpuTextureView2 && this.resultView != null) {
         return true;
      } else {
         for (BlurLayer uij2 : layers()) {
            if (uij2 != this && uij2.frame == l && uij2.iterations == i && uij2.sourceView == gpuTextureView2 && uij2.resultView != null) {
               this.resultView = uij2.resultView;
               this.frame = l;
               this.iterations = i;
               this.sourceView = gpuTextureView2;
               this.shared = true;
               return true;
            }
         }

         if (gpuTextureView == null
            && this.resultView != null
            && !this.shared
            && !this.reused
            && this.frame == l - 1L
            && this.iterations == i
            && this.sourceView == gpuTextureView2
            && framebuffer.width == this.width
            && framebuffer.height == this.height
            && this.cameraUnchanged()) {
            this.frame = l;
            this.reused = true;
            return true;
         } else {
            this.reused = false;
            this.shared = false;
            this.resultView = null;
            if (gpuTextureView2 == null || framebuffer.width < 4 || framebuffer.height < 4) {
               return false;
            } else if (ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_DOWN) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_UP) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY) && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.GLASS)) {
               try {
                  this.ensureTargets(framebuffer.width, framebuffer.height);
                  CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                  GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                  if (i == 0) {
                     if (this.copyView == null) {
                        GpuDevice gpuDevice = RenderSystem.getDevice();
                        byte b = 12;
                        this.copyTexture = gpuDevice.createTexture(() -> "jldlc " + this.label + " copy", b, TextureFormat.RGBA8, this.width, this.height, 1, 1);
                        this.copyView = gpuDevice.createTextureView(this.copyTexture);
                     }

                     blit(commandEncoder, ShaderPipelineCatalog.BLUR_COPY, gpuTextureView2, this.copyView, gpuSampler);
                     this.resultView = this.copyView;
                  } else {
                     int i3 = i;

                     while (i3 > 1 && this.width >> i3 < 2) {
                        i3--;
                     }

                     GpuTextureView gpuTextureView3 = gpuTextureView2;

                     for (int i2 = 0; i2 < i3; i2++) {
                        blit(commandEncoder, ShaderPipelineCatalog.BLUR_DOWN, gpuTextureView3, this.mipViews[i2], gpuSampler);
                        gpuTextureView3 = this.mipViews[i2];
                     }

                     for (int i4 = i3 - 1; i4 > 0; i4--) {
                        blit(commandEncoder, ShaderPipelineCatalog.BLUR_UP, this.mipViews[i4], this.mipViews[i4 - 1], gpuSampler);
                     }

                     this.resultView = this.mipViews[0];
                  }

                  this.frame = l;
                  this.iterations = i;
                  this.sourceView = gpuTextureView2;
                  this.rememberCamera();
                  return true;
               } catch (Throwable throwable) {
                  System.out.println("blur (" + this.label + ") failed: " + throwable);
                  this.resultView = null;
                  return false;
               }
            } else {
               return false;
            }
         }
      }
   }

   private static BlurLayer[] layers() {
      if (ALL_LAYERS == null) {
         ALL_LAYERS = new BlurLayer[]{SCENE, BACKDROP, HUD, TAGS};
      }

      return ALL_LAYERS;
   }

   private void rememberCamera() {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      Vec3 vec = camera.position();
      this.camX = vec.x;
      this.camY = vec.y;
      this.camZ = vec.z;
      this.camYaw = camera.yRot();
      this.camPitch = camera.xRot();
   }

   private boolean cameraUnchanged() {
      Minecraft client = Minecraft.getInstance();
      if (client.gameRenderer != null && client.level != null) {
         Camera camera = client.gameRenderer.getMainCamera();
         Vec3 vec = camera.position();
         return vec.distanceToSqr(this.camX, this.camY, this.camZ) < 1.0E-6
            && Math.abs(camera.yRot() - this.camYaw) < 0.01F
            && Math.abs(camera.xRot() - this.camPitch) < 0.01F;
      } else {
         return false;
      }
   }

   @Nullable
   public GpuTextureView result(GuiGraphics arg) {
      FrameClock.observe(arg);
      return this.frame == FrameClock.frame() ? this.resultView : null;
   }

   private static void blit(
      CommandEncoder commandEncoder, RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler arg
   ) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc blur", gpuTextureView2, OptionalInt.empty());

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

   private void ensureTargets(int i, int j) {
      if (i != this.width || j != this.height || this.mipViews[0] == null) {
         this.releaseTargets();
         GpuDevice gpuDevice = RenderSystem.getDevice();
         byte b = 12;

         for (int i2 = 0; i2 < 6; i2++) {
            int i3 = Math.max(1, i >> i2 + 1);
            int i4 = Math.max(1, j >> i2 + 1);
            int i5 = i2;
            this.mipTextures[i2] = gpuDevice.createTexture(() -> "jldlc " + this.label + " blur " + i5, b, TextureFormat.RGBA8, i3, i4, 1, 1);
            this.mipViews[i2] = gpuDevice.createTextureView(this.mipTextures[i2]);
         }

         this.width = i;
         this.height = j;
      }
   }

   private void releaseTargets() {
      if (this.copyView != null) {
         this.copyView.close();
         this.copyView = null;
      }

      if (this.copyTexture != null) {
         this.copyTexture.close();
         this.copyTexture = null;
      }

      for (int i = 0; i < 6; i++) {
         if (this.mipViews[i] != null) {
            this.mipViews[i].close();
            this.mipViews[i] = null;
         }

         if (this.mipTextures[i] != null) {
            this.mipTextures[i].close();
            this.mipTextures[i] = null;
         }
      }

      this.resultView = null;
      this.width = -1;
      this.height = -1;
   }
}
