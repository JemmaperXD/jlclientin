package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.NativeImage.Format;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class VideoWallpaper {
   public static final String PREFIX = "video:";
   private static final int whm = 4;
   private static final int whn = 64;
   private static final boolean who = false;
   private static final long whp = 2000000000L;
   private static final long whq = 4000000000L;
   private static final long whr = 250000000L;
   private static final long whs = 1000000000L;
   private static final Map<String, VideoWallpaper> instances = new HashMap<>();
   private static final List<GpuImage> retiredTargets = new ArrayList<>();
   private static final List<Long> retiredFrames = new ArrayList<>();
   private static boolean whw;
   public final String name;
   public volatile long lastUsedNanos;
   public volatile boolean failed;
   private long wib;
   @Nullable
   private GpuTexture lumaTexture;
   @Nullable
   private GpuTexture chromaTexture;
   @Nullable
   private GpuTextureView lumaView;
   @Nullable
   private GpuTextureView chromaView;
   private int videoWidth;
   private int videoHeight;
   private long frameVersion;
   @Nullable
   private GpuImage frameTarget;
   private long frameRenderedVersion = -1L;
   @Nullable
   private GpuImage fittedTarget;
   private long fittedRenderedVersion = -1L;
   @Nullable
   private GpuImage placedTarget;
   private long placedRenderedVersion = -1L;
   private long placedArgsHash;
   private final float[] placedParams = new float[4];
   private int placedTint;
   @Nullable
   private GpuBuffer uniformBuffer;
   public boolean wiv;

   private VideoWallpaper(String string) {
      this.name = string;
   }

   public static VideoWallpaper get(String string) {
      return instances.computeIfAbsent(string, VideoWallpaper::new);
   }

   public static boolean is(String string) {
      return string != null && string.startsWith("video:");
   }

   public static String poster(String string) {
      return "/jldlc/video/" + string + ".jpg";
   }

   public static void warm(String... strings) {
   }

   @Nullable
   public GpuImage frame() {
      if (!this.wiz()) {
         return null;
      } else {
         if (this.frameTarget == null || this.frameTarget.width != this.videoWidth || this.frameTarget.height != this.videoHeight) {
            retireLater(this.frameTarget);
            this.frameTarget = GpuImage.target("video " + this.name, this.videoWidth, this.videoHeight);
            this.frameRenderedVersion = -1L;
         }

         if (this.frameRenderedVersion != this.frameVersion) {
            if (!this.renderInto(this.frameTarget, 0.0F, 0.0F, 1.0F, 1.0F)) {
               return null;
            }

            this.frameRenderedVersion = this.frameVersion;
         }

         return this.frameTarget;
      }
   }

   @Nullable
   public GpuTextureView fitted(int i, int j) {
      GpuImage uok2 = this.fittedImage(i, j);
      return uok2 == null ? null : uok2.view;
   }

   @Nullable
   public GpuImage fittedImage(int i, int j) {
      if (i >= 4 && j >= 4 && this.wiz()) {
         if (this.fittedTarget == null || this.fittedTarget.width != i || this.fittedTarget.height != j) {
            retireLater(this.fittedTarget);
            this.fittedTarget = GpuImage.target("video fit " + this.name, i, j);
            this.fittedRenderedVersion = -1L;
         }

         if (this.fittedRenderedVersion != this.frameVersion) {
            float f = (float)this.videoWidth / this.videoHeight;
            float f2 = (float)i / j;
            float f3 = f2 < f ? (1.0F - f2 / f) * 0.5F : 0.0F;
            float f4 = f2 < f ? 0.0F : (1.0F - f / f2) * 0.5F;
            if (!this.renderInto(this.fittedTarget, f3, f4, 1.0F - f3, 1.0F - f4)) {
               return null;
            }

            this.fittedRenderedVersion = this.frameVersion;
         }

         return this.fittedTarget;
      } else {
         return null;
      }
   }

   @Nullable
   public GpuTextureView placed(int i, int j, float f, float g, float h, int k) {
      if (i >= 4 && j >= 4 && this.wiz()) {
         if (this.placedTarget == null || this.placedTarget.width != i || this.placedTarget.height != j) {
            retireLater(this.placedTarget);
            this.placedTarget = GpuImage.target("video placed " + this.name, i, j);
            this.placedRenderedVersion = -1L;
         }

         long l = Float.floatToIntBits(f) * 31L + Float.floatToIntBits(g) * 17L + Float.floatToIntBits(h) + k + i * 7919L + j * 104729L;
         if (this.placedRenderedVersion != this.frameVersion || this.placedArgsHash != l) {
            this.placedParams[0] = f;
            this.placedParams[1] = g;
            this.placedParams[2] = h;
            this.placedParams[3] = 0.3F;
            this.placedTint = k;
            float f2 = h * j;
            float f3 = f2 * ((float)this.videoWidth / Math.max(1, this.videoHeight));
            float f4 = f * i - f3 * 0.5F;
            float f5 = g * j - f2 * 0.5F;
            boolean flag = this.renderInto(this.placedTarget, -f4 / f3, -f5 / f2, (i - f4) / f3, (j - f5) / f2);
            this.placedParams[2] = 0.0F;
            if (!flag) {
               return null;
            }

            this.placedRenderedVersion = this.frameVersion;
            this.placedArgsHash = l;
         }

         return this.placedTarget.view;
      } else {
         return null;
      }
   }

   public static void tick() {
      long l = System.nanoTime();
      Minecraft client = Minecraft.getInstance();
      boolean flag = client != null && !client.isWindowActive();

      for (VideoWallpaper whl2 : instances.values()) {
         if (l - whl2.lastUsedNanos > 4000000000L) {
            whl2.releaseResources();
         }
      }

      long l2 = FrameClock.frame();

      for (int i = retiredTargets.size() - 1; i >= 0; i--) {
         if (l2 - retiredFrames.get(i) > 3L) {
            retiredTargets.remove(i).close();
            retiredFrames.remove(i);
         }
      }
   }

   public static void stopAll() {
      for (VideoWallpaper whl2 : instances.values()) {
         whl2.failed = true;

         try {
            whl2.releaseResources();
         } catch (Throwable throwable2) {
         }
      }

      for (GpuImage uok2 : retiredTargets) {
         try {
            uok2.close();
         } catch (Throwable throwable) {
         }
      }

      retiredTargets.clear();
      retiredFrames.clear();
      instances.clear();
   }

   private boolean wiz() {
      return false;
   }

   private boolean renderInto(GpuImage arg, float f, float g, float h, float i) {
      try {
         GpuDevice gpuDevice = RenderSystem.getDevice();
         if (this.uniformBuffer == null) {
            this.uniformBuffer = gpuDevice.createBuffer(() -> "jldlc video", 136, 64L);
         }

         CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
         MemoryStack memoryStack = MemoryStack.stackPush();

         try {
            commandEncoder.writeToBuffer(
               this.uniformBuffer.slice(),
               Std140Builder.onStack(memoryStack, 64)
                  .putVec4(this.videoWidth, this.videoHeight, arg.width, arg.height)
                  .putVec4(f, g, h, i)
                  .putVec4(this.placedParams[0], this.placedParams[1], Math.max(0.01F, this.placedParams[2]), this.placedParams[3])
                  .putVec4((this.placedTint >> 16 & 0xFF) / 255.0F, (this.placedTint >> 8 & 0xFF) / 255.0F, (this.placedTint & 0xFF) / 255.0F, this.placedParams[2] > 0.0F ? 1.0F : 0.0F)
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

         RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc video", arg.view, OptionalInt.empty());

         try {
            renderPass.setPipeline(ShaderPipelineCatalog.VIDEO);
            renderPass.bindTexture("YSampler", this.lumaView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            renderPass.bindTexture("UVSampler", this.chromaView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            renderPass.setUniform("JldlcVideo", this.uniformBuffer);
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

         return true;
      } catch (Throwable throwable5) {
         this.failed = true;
         System.out.println("video " + this.name + " can't be drawn: " + throwable5);
         return false;
      }
   }

   private void releaseResources() {
      if (this.lumaTexture != null || this.frameTarget != null || this.fittedTarget != null || this.placedTarget != null || this.uniformBuffer != null) {
         this.closeTextures();
         if (this.frameTarget != null) {
            this.frameTarget.close();
            this.frameTarget = null;
         }

         if (this.fittedTarget != null) {
            this.fittedTarget.close();
            this.fittedTarget = null;
         }

         if (this.placedTarget != null) {
            this.placedTarget.close();
            this.placedTarget = null;
         }

         this.placedRenderedVersion = -1L;
         if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
            this.uniformBuffer = null;
         }

         this.frameRenderedVersion = this.fittedRenderedVersion = -1L;
      }
   }

   private void closeTextures() {
      if (this.lumaView != null) {
         this.lumaView.close();
         this.chromaView.close();
         this.lumaTexture.close();
         this.chromaTexture.close();
      }

      this.lumaView = this.chromaView = null;
      this.lumaTexture = this.chromaTexture = null;
   }

   private static void retireLater(@Nullable GpuImage arg) {
      if (arg != null) {
         retiredTargets.add(arg);
         retiredFrames.add(FrameClock.frame());
      }
   }

}
