package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class MenuSceneRenderer {
   private static final int kaq = 144;
   private static final float kar = 0.3F;
   private static final long START_NANOS = System.nanoTime();
   public static final float F_HEIGHT = 0.435F;
   private static final float kat = 0.016F;
   private static final float kau = -0.011F;
   @Nullable
   private GpuImage sceneTarget;
   @Nullable
   private GpuImage frostTarget;
   @Nullable
   private GpuImage retiredScene;
   @Nullable
   private GpuImage retiredFrost;
   private long retiredFrame;
   @Nullable
   private GpuBuffer sceneUniforms;
   @Nullable
   private GpuBuffer frostUniforms;
   private boolean failed;
   private static final float[] DEFAULT_VEC4 = new float[]{1.0F, 1.0F, 0.0F, 0.0F};
   private static final List<GpuImage> toClose = new ArrayList<>();
   private static final List<Long> toCloseFrames = new ArrayList<>();

   public static float clock() {
      return (float)((System.nanoTime() - START_NANOS) / 1.0E9 % 3000.0);
   }

   public boolean draw(GuiGraphics arg, BackdropArt arg2, BackdropLook arg3, float f, float g, float h, boolean bl) {
      if (!this.prepare(arg2, arg3, bl)) {
         return false;
      } else {
         Draw2D.image(arg, this.sceneTarget.view, 0.0F, 0.0F, f, g, 0.0F, whiteAlpha(h));
         return true;
      }
   }

   @Nullable
   public GpuTextureView frost() {
      return this.frostTarget != null && !this.failed ? this.frostTarget.view : null;
   }

   public void frosted(GuiGraphics arg, float f, float g, float h, float i, float j, float k, float l, int m) {
      GpuTextureView gpuTextureView = this.frost();
      if (gpuTextureView != null) {
         this.frosted(arg, f, g, h, i, j, f, g, k, l, m);
      }
   }

   public void frosted(GuiGraphics arg, float f, float g, float h, float i, float j, float k, float l, float m, float n, int o) {
      GpuTextureView gpuTextureView = this.frost();
      if (gpuTextureView != null) {
         Draw2D.imageRegion(arg, gpuTextureView, f, g, h, i, j, k / m, l / n, (k + h) / m, (l + i) / n, o, false);
      }
   }

   private boolean prepare(BackdropArt arg, BackdropLook arg2, boolean bl) {
      collect();
      if (!this.failed && ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.MENU_SCENE)) {
         Minecraft client = Minecraft.getInstance();
         int i = Math.max(4, client.getWindow().getWidth());
         int i2 = Math.max(4, client.getWindow().getHeight());

         try {
            this.ensureTargets(i, i2);
            GpuDevice gpuDevice = RenderSystem.getDevice();
            if (this.sceneUniforms == null) {
               this.sceneUniforms = gpuDevice.createBuffer(() -> "jldlc menu scene", 136, 144L);
               this.frostUniforms = gpuDevice.createBuffer(() -> "jldlc menu frost", 136, 144L);
            }

            CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
            drawScene(commandEncoder, this.sceneUniforms, this.sceneTarget, arg, arg2, arg2.blur, arg2.dim, arg2.motion);
            if (bl) {
               drawScene(commandEncoder, this.frostUniforms, this.frostTarget, arg, arg2, 1.0F, arg2.dim, 0.35F * arg2.motion);
            }

            return true;
         } catch (Throwable throwable) {
            this.failed = true;
            System.out.println("menu background failed: " + throwable);
            throwable.printStackTrace();
            return false;
         }
      } else {
         return false;
      }
   }

   private static void drawScene(CommandEncoder commandEncoder, GpuBuffer gpuBuffer, GpuImage arg, BackdropArt arg2, BackdropLook arg3, float f, float g, float h) {
      float[] fs = arg3.fall != null ? arg3.fall : DEFAULT_VEC4;
      float[] fs2 = arg3.pool != null ? arg3.pool : DEFAULT_VEC4;
      float[] fs3 = arg3.shape != null ? arg3.shape : DEFAULT_VEC4;
      if (arg2.video()) {
         h *= 0.3F;
      }

      boolean flag = arg2.logo();
      float f2 = arg3.logoSize > 0.0F ? arg3.logoSize : 0.92F;
      float f3 = arg3.logoSize > 0.0F ? arg3.logoX : 0.5F - 0.016F * f2 * arg.height / arg.width - arg3.panX * 1.5F;
      float f4 = arg3.logoSize > 0.0F ? arg3.logoY : 0.5F - -0.011F * f2 - arg3.panY * 1.5F;
      int i = flag ? arg2.fill() : 0;
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         commandEncoder.writeToBuffer(
            gpuBuffer.slice(),
            Std140Builder.onStack(memoryStack, 144)
               .putVec4(arg.width, arg.height, (float)arg.width / arg.height, arg2.aspect())
               .putVec4(arg3.zoom, arg3.panX, arg3.panY, f)
               .putVec4(arg3.time, h, g, arg3.grain)
               .putVec4(fs[0], fs[1], fs[2], fs[3])
               .putVec4(fs2[0], fs2[1], fs2[2], fs2[3])
               .putVec4((arg3.tint >> 16 & 0xFF) / 255.0F, (arg3.tint >> 8 & 0xFF) / 255.0F, (arg3.tint & 0xFF) / 255.0F, arg3.tintAmount)
               .putVec4(fs3[0], fs3[1], fs3[2], fs3[3])
               .putVec4(f3, f4, f2, 0.3F)
               .putVec4((i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F, flag ? 1.0F : 0.0F)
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

      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc menu scene", arg.view, OptionalInt.empty());

      try {
         renderPass.setPipeline(ShaderPipelineCatalog.MENU_SCENE);
         GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
         renderPass.bindTexture("InSampler", arg2.sharp().view, gpuSampler);
         renderPass.bindTexture("BlurSampler", arg2.blur().view, gpuSampler);
         renderPass.setUniform("JldlcScene", gpuBuffer);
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
   }

   private void ensureTargets(int i, int j) {
      long l = FrameClock.frame();
      if (this.retiredScene != null && l - this.retiredFrame > 2L) {
         this.retiredScene.close();
         this.retiredFrost.close();
         this.retiredScene = null;
         this.retiredFrost = null;
      }

      if (this.sceneTarget == null || this.sceneTarget.width != i || this.sceneTarget.height != j) {
         if (this.sceneTarget != null) {
            if (this.retiredScene != null) {
               this.retiredScene.close();
               this.retiredFrost.close();
            }

            this.retiredScene = this.sceneTarget;
            this.retiredFrost = this.frostTarget;
            this.retiredFrame = l;
         }

         this.sceneTarget = GpuImage.target("menu scene", i, j);
         this.frostTarget = GpuImage.target("menu frost", Math.max(4, i / 4), Math.max(4, j / 4));
      }
   }

   public void close() {
      for (GpuImage uok2 : new GpuImage[]{this.sceneTarget, this.frostTarget, this.retiredScene, this.retiredFrost}) {
         if (uok2 != null) {
            toClose.add(uok2);
            toCloseFrames.add(FrameClock.frame());
         }
      }

      this.sceneTarget = this.frostTarget = this.retiredScene = this.retiredFrost = null;

      for (GpuBuffer gpuBuffer : new GpuBuffer[]{this.sceneUniforms, this.frostUniforms}) {
         if (gpuBuffer != null) {
            gpuBuffer.close();
         }
      }

      this.sceneUniforms = this.frostUniforms = null;
   }

   public static void collect() {
      long l = FrameClock.frame();

      for (int i = toClose.size() - 1; i >= 0; i--) {
         if (l - toCloseFrames.get(i) > 3L) {
            toClose.remove(i).close();
            toCloseFrames.remove(i);
         }
      }
   }

   private static int whiteAlpha(float f) {
      int i = Math.max(0, Math.min(255, Math.round(f * 255.0F)));
      return i << 24 | 16777215;
   }
}
