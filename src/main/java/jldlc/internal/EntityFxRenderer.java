package jldlc.internal;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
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
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.ShaderManager;
import com.mojang.blaze3d.shaders.UniformType;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.CameraRenderState;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

public final class EntityFxRenderer {
   public static final int ESP = 0;
   public static final int FRIENDS = 1;
   public static final int PLAIN = 2;
   public static final int VANILLA = 3;
   public static final int MOBS = 4;
   private static final int ukm = 5;
   private static final int ukn = 128;
   private static final int uko = 4144;
   private static final int ukp = 5;
   private static final RenderPipeline maskPipeline = buildPipeline("fx_mask", null, "OutlineSampler");
   private static final RenderPipeline downPipeline = buildPipeline("fx_down", null, "InSampler");
   private static final RenderPipeline upPipeline = buildPipeline("fx_up", null, "InSampler");
   private static final RenderPipeline compositePipeline = buildPipeline("fx_composite", BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA, "OutlineSampler", "GlowSampler");
   private static final RenderPipeline fadePipeline = buildPipeline("fx_fade", BlendFunction.TRANSLUCENT, "OutlineSampler", "OutlineDepthSampler", "DepthSampler", "BackSampler");
   private static final TargetGlowStyle[] styles = new TargetGlowStyle[5];
   private static final EntityRenderState[] trackedStates = new EntityRenderState[128];
   private static final int[] paintMode = new int[128];
   private static final int[] paintColorA = new int[128];
   private static final int[] paintColorB = new int[128];
   private static final float[] fades = new float[128];
   private static final List<EntityRenderState> requeued = new ArrayList<>();
   private static int trackedCount;
   private static int lastCount;
   private static boolean hasVanillaGlow;
   @Nullable
   private static CameraRenderState cameraState;
   private static boolean ulg;
   private static boolean disabled;
   private static final float[] trackedBounds = new float[4];
   private static final float[] requeuedBounds = new float[4];
   private static boolean trackedScissor = true;
   private static boolean requeuedScissor = true;
   private static final float[] ulm = new float[2];
   public static boolean noScissor;
   public static int devMode;
   private static final Identifier uln = Identifier.withDefaultNamespace("entity_outline");
   @Nullable
   private static Map<Object, Object> postChains;
   @Nullable
   private static Object originalOutlineChain;
   private static boolean outlineSkipped;
   private static boolean skipFailed;
   private static final GpuBuffer[] uniformBuffers = new GpuBuffer[5];
   private static final GpuTexture[] downTextures = new GpuTexture[5];
   private static final GpuTextureView[] downViews = new GpuTextureView[5];
   private static final GpuTexture[] upTextures = new GpuTexture[4];
   private static final GpuTextureView[] upViews = new GpuTextureView[4];
   @Nullable
   private static GpuTexture backTexture;
   @Nullable
   private static GpuTextureView backView;
   private static int lastWidth = -1;
   private static int lastHeight = -1;
   private static Field[] umb;
   private static boolean umc;
   private static boolean umd;
   private static Field ume;
   private static Field umf;

   private EntityFxRenderer() {
   }

   public static boolean canFade() {
      return ulg && !umd && !disabled;
   }

   public static void fadeHookReady() {
      ulg = true;
   }

   public static TargetGlowStyle style(int i) {
      TargetGlowStyle uki2 = styles[i];
      uki2.on = true;
      return uki2;
   }

   public static void paint(EntityRenderState arg, int i, int j, int k) {
      int i2 = slotOf(arg);
      if (i2 >= 0) {
         paintMode[i2] = i;
         paintColorA[i2] = j;
         paintColorB[i2] = k;
      }
   }

   public static void fade(EntityRenderState arg, float f) {
      int i = slotOf(arg);
      if (i >= 0) {
         fades[i] = Math.min(fades[i], Math.max(0.0F, Math.min(1.0F, f)));
      }
   }

   private static int slotOf(EntityRenderState arg) {
      for (int i = 0; i < trackedCount; i++) {
         if (trackedStates[i] == arg) {
            return i;
         }
      }

      if (trackedCount >= 128) {
         return -1;
      } else {
         int i2 = trackedCount++;
         trackedStates[i2] = arg;
         paintMode[i2] = 2;
         paintColorA[i2] = -1;
         paintColorB[i2] = -1;
         fades[i2] = 1.0F;
         return i2;
      }
   }

   public static void afterExtraction(LevelRenderState arg) {
      lastCount = 0;
      requeued.clear();
      cameraState = null;
      Minecraft client = Minecraft.getInstance();
      boolean flag = !disabled && client.levelRenderer != null && outlineTarget(client.levelRenderer) != null;
      if (trackedCount != 0 && flag) {
         skipVanillaOutline(devMode == 0);
         hasVanillaGlow = false;

         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            if (entityRenderState.outlineColor != 0 && indexOf(entityRenderState) < 0) {
               hasVanillaGlow = true;
               break;
            }
         }

         boolean flag2 = ulg && setOutlineDepth(true);

         for (int i = 0; i < trackedCount; i++) {
            EntityRenderState entityRenderState2 = trackedStates[i];
            entityRenderState2.outlineColor = outlineColor(i);
            if (flag2 && fades[i] < 0.995F && arg.entityRenderStates.remove(entityRenderState2)) {
               requeued.add(entityRenderState2);
            } else {
               fades[i] = 1.0F;
            }
         }

         CameraProjection usn2 = null;

         try {
            RenderTarget framebuffer = client.getMainRenderTarget();
            usn2 = CameraProjection.fresh(client.getDeltaTracker().getGameTimeDeltaPartialTick(true), framebuffer.width, framebuffer.height);
         } catch (Throwable throwable) {
         }

         trackedScissor = noScissor || hasVanillaGlow || usn2 == null || !projectBounds(usn2, Arrays.asList(trackedStates).subList(0, trackedCount), trackedBounds);
         requeuedScissor = noScissor || usn2 == null || !projectBounds(usn2, requeued, requeuedBounds);
         if (!flag2) {
            setOutlineDepth(false);
         }

         arg.haveGlowingEntities = true;
         cameraState = arg.cameraRenderState;

         for (TargetGlowStyle uki2 : styles) {
            uki2.shown = uki2.on;
         }

         lastCount = trackedCount;
         resetFrame();
      } else {
         resetFrame();
         setOutlineDepth(false);
         skipVanillaOutline(false);
      }
   }

   private static void resetFrame() {
      for (int i = 0; i < trackedCount; i++) {
         trackedStates[i] = null;
      }

      trackedCount = 0;

      for (TargetGlowStyle uki2 : styles) {
         uki2.on = false;
      }

      styles[3].on = true;
   }

   private static boolean projectBounds(CameraProjection arg, List<EntityRenderState> list, float[] fs) {
      float f = Float.MAX_VALUE;
      float f2 = Float.MAX_VALUE;
      float f3 = -Float.MAX_VALUE;
      float f4 = -Float.MAX_VALUE;

      for (EntityRenderState entityRenderState : list) {
         double d = entityRenderState.boundingBoxWidth * 0.5 + 0.6;

         for (int i = 0; i < 8; i++) {
            double d2 = (i & 1) == 0 ? entityRenderState.x - d : entityRenderState.x + d;
            double d3 = (i & 2) == 0 ? entityRenderState.y - 0.2 : entityRenderState.y + entityRenderState.boundingBoxHeight + 0.4;
            double d4 = (i & 4) == 0 ? entityRenderState.z - d : entityRenderState.z + d;
            if (arg.depth(d2, d3, d4) <= 0.05F || !arg.project(d2, d3, d4, ulm)) {
               return false;
            }

            f = Math.min(f, ulm[0]);
            f2 = Math.min(f2, ulm[1]);
            f3 = Math.max(f3, ulm[0]);
            f4 = Math.max(f4, ulm[1]);
         }
      }

      fs[0] = f;
      fs[1] = f2;
      fs[2] = f3;
      fs[3] = f4;
      return true;
   }

   private static void applyScissor(RenderPass renderPass, float[] fs, float f, float g, int i, int j) {
      int i2 = Math.max(0, (int)Math.floor((fs[0] - f) * g));
      int i3 = Math.min(i, (int)Math.ceil((fs[2] + f) * g));
      int i4 = (int)Math.floor((fs[1] - f) * g);
      int i5 = (int)Math.ceil((fs[3] + f) * g);
      int i6 = Math.max(0, j - i5);
      int i7 = Math.min(j, j - i4);
      renderPass.enableScissor(i2, i6, Math.max(0, i3 - i2), Math.max(0, i7 - i6));
   }

   public static void restoreVanilla() {
      skipVanillaOutline(false);
      setOutlineDepth(false);
   }

   private static void skipVanillaOutline(boolean bl) {
      if (!skipFailed && bl != outlineSkipped) {
         try {
            if (bl) {
               Map map = findPostChainMap();
               if (map == null) {
                  skipFailed = true;
                  return;
               }

               originalOutlineChain = map.get(uln);
               map.put(uln, Optional.empty());
               postChains = map;
            } else if (postChains != null) {
               if (postChains.get(uln) instanceof Optional opt && opt.isEmpty()) {
                  if (originalOutlineChain != null) {
                     postChains.put(uln, originalOutlineChain);
                  } else {
                     postChains.remove(uln);
                  }
               }

               postChains = null;
               originalOutlineChain = null;
            }

            outlineSkipped = bl;
         } catch (Throwable throwable) {
            skipFailed = true;
            System.out.println("vanilla outline pass can't be skipped: " + throwable);
         }
      }
   }

   @Nullable
   private static Map<Object, Object> findPostChainMap() throws IllegalAccessException {
      ShaderManager shaderLoader = Minecraft.getInstance().getShaderManager();

      for (Field field : shaderLoader.getClass().getDeclaredFields()) {
         if (!Modifier.isStatic(field.getModifiers()) && field.getType().getDeclaringClass() == ShaderManager.class) {
            field.setAccessible(true);
            Object obj = field.get(shaderLoader);
            if (obj != null) {
               for (Field field2 : obj.getClass().getDeclaredFields()) {
                  if (!Modifier.isStatic(field2.getModifiers()) && Map.class.isAssignableFrom(field2.getType())) {
                     field2.setAccessible(true);
                     return (Map<Object, Object>)field2.get(obj);
                  }
               }
            }
         }
      }

      return null;
   }

   private static int indexOf(EntityRenderState arg) {
      for (int i = 0; i < trackedCount; i++) {
         if (trackedStates[i] == arg) {
            return i;
         }
      }

      return -1;
   }

   private static int outlineColor(int i) {
      return -16318464 | i << 8 | 179;
   }

   public static boolean invisible(EntityRenderState arg) {
      return arg instanceof LivingEntityRenderState livingEntityRenderState && livingEntityRenderState.isInvisibleToPlayer;
   }

   public static void afterEntities() {
      if (!requeued.isEmpty() && cameraState != null && !disabled) {
         Minecraft client = Minecraft.getInstance();
         ArrayList list = new ArrayList<>(requeued);
         requeued.clear();

         try {
            RenderTarget framebuffer = client.getMainRenderTarget();
            RenderTarget framebuffer2 = outlineTarget(client.levelRenderer);
            FeatureRenderDispatcher renderDispatcher = featureDispatcher(client.levelRenderer);
            if (framebuffer2 == null
               || renderDispatcher == null
               || !ShaderPipelineCatalog.ensure(fadePipeline)
               || !ShaderPipelineCatalog.ensure(ShaderPipelineCatalog.BLUR_COPY)
               || framebuffer.getColorTextureView() == null
               || framebuffer.getDepthTextureView() == null
               || framebuffer2.getColorTextureView() == null
               || framebuffer2.getDepthTextureView() == null) {
               renderRequeued(client, list, renderDispatcher);
               return;
            }

            client.renderBuffers().bufferSource().endBatch();
            GpuDevice gpuDevice = RenderSystem.getDevice();
            ensureTargets(gpuDevice, framebuffer.width, framebuffer.height);
            CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
            RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc fx back", backView, OptionalInt.empty());

            try {
               if (!requeuedScissor) {
                  applyScissor(renderPass, requeuedBounds, 4.0F, 1.0F, framebuffer.width, framebuffer.height);
               }

               renderPass.setPipeline(ShaderPipelineCatalog.BLUR_COPY);
               renderPass.bindTexture("InSampler", framebuffer.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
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

            renderRequeued(client, list, renderDispatcher);
            writeUniforms(commandEncoder, 0, framebuffer.width, framebuffer.height, 0.0F);
            renderPass = commandEncoder.createRenderPass(() -> "jldlc fx fade", framebuffer.getColorTextureView(), OptionalInt.empty());

            try {
               if (!requeuedScissor) {
                  applyScissor(renderPass, requeuedBounds, 4.0F, 1.0F, framebuffer.width, framebuffer.height);
               }

               renderPass.setPipeline(fadePipeline);
               renderPass.bindTexture("OutlineSampler", framebuffer2.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
               renderPass.bindTexture("OutlineDepthSampler", framebuffer2.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
               renderPass.bindTexture("DepthSampler", framebuffer.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
               renderPass.bindTexture("BackSampler", backView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
               renderPass.setUniform("JldlcFx", uniformBuffers[0]);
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
            disabled = true;
            System.out.println("entity fx fade failed, turned off: " + throwable5);
         }
      }
   }

   private static void renderRequeued(Minecraft arg, List<EntityRenderState> list, @Nullable FeatureRenderDispatcher arg2) {
      if (arg2 != null) {
         CameraRenderState cameraRenderState = cameraState;
         PoseStack matrixStack = new PoseStack();

         for (EntityRenderState entityRenderState : list) {
            arg.getEntityRenderDispatcher()
               .submit(
                  entityRenderState,
                  cameraRenderState,
                  entityRenderState.x - cameraRenderState.pos.x,
                  entityRenderState.y - cameraRenderState.pos.y,
                  entityRenderState.z - cameraRenderState.pos.z,
                  matrixStack,
                  arg2.getSubmitNodeStorage()
               );
         }

         arg2.renderAllFeatures();
         arg.renderBuffers().bufferSource().endBatch();
         arg.renderBuffers().outlineBufferSource().endOutlineBatch();
      }
   }

   public static void endMain() {
      if (lastCount != 0 && !disabled) {
         Minecraft client = Minecraft.getInstance();
         RenderTarget framebuffer = client.getMainRenderTarget();
         RenderTarget framebuffer2 = client.levelRenderer == null ? null : outlineTarget(client.levelRenderer);
         if (framebuffer2 != null && framebuffer2.getColorTexture() != null && framebuffer.getColorTextureView() != null) {
            try {
               GpuDevice gpuDevice = RenderSystem.getDevice();
               CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
               if (devMode != 1 && ShaderPipelineCatalog.ensure(maskPipeline) && ShaderPipelineCatalog.ensure(downPipeline) && ShaderPipelineCatalog.ensure(upPipeline) && ShaderPipelineCatalog.ensure(compositePipeline)) {
                  ensureTargets(gpuDevice, framebuffer.width, framebuffer.height);
                  float f = (float)(System.nanoTime() / 1000000L % 3600000L) / 1000.0F;

                  for (int i = 0; i < 5; i++) {
                     TargetGlowStyle uki2 = styles[i];
                     if (uki2.visible() && (i != 3 || hasVanillaGlow)) {
                        writeUniforms(commandEncoder, i, framebuffer.width, framebuffer.height, f);
                        renderStyle(commandEncoder, i, uki2, framebuffer2.getColorTextureView(), framebuffer.getColorTextureView(), framebuffer.width, framebuffer.height);
                     }
                  }
               }

               commandEncoder.clearColorTexture(framebuffer2.getColorTexture(), 0);
            } catch (Throwable throwable) {
               disabled = true;
               System.out.println("entity fx failed, turned off: " + throwable);
            } finally {
               lastCount = 0;
            }
         }
      }
   }

   private static void renderStyle(CommandEncoder commandEncoder, int i, TargetGlowStyle arg, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, int j, int k) {
      int i2 = Math.max(2, Math.min(4, 2 + Math.round(arg.spread * 2.0F)));
      float f = (4 << i2) + Math.min(arg.width * Math.max(1.0F, k / 1080.0F), 6.0F) + 4.0F;
      if (!trackedScissor) {
         commandEncoder.clearColorTexture(downTextures[0], 0);
      }

      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc fx mask", downViews[0], OptionalInt.empty());

      try {
         if (!trackedScissor) {
            applyScissor(renderPass, trackedBounds, f, 0.5F, Math.max(1, j / 2), Math.max(1, k / 2));
         }

         renderPass.setPipeline(maskPipeline);
         renderPass.bindTexture("OutlineSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         renderPass.setUniform("JldlcFx", uniformBuffers[i]);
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

      for (int i4 = 1; i4 <= i2; i4++) {
         blurPass(commandEncoder, downPipeline, downViews[i4 - 1], downViews[i4]);
      }

      GpuTextureView gpuTextureView3 = downViews[i2];

      for (int i3 = i2 - 1; i3 >= 0; i3--) {
         blurPass(commandEncoder, upPipeline, gpuTextureView3, upViews[i3]);
         gpuTextureView3 = upViews[i3];
      }

      RenderPass renderPass2 = commandEncoder.createRenderPass(() -> "jldlc fx composite", gpuTextureView2, OptionalInt.empty());

      try {
         if (!trackedScissor) {
            applyScissor(renderPass2, trackedBounds, f, 1.0F, j, k);
         }

         renderPass2.setPipeline(compositePipeline);
         renderPass2.bindTexture("OutlineSampler", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         renderPass2.bindTexture("GlowSampler", gpuTextureView3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         renderPass2.setUniform("JldlcFx", uniformBuffers[i]);
         renderPass2.draw(0, 3);
      } catch (Throwable throwable3) {
         if (renderPass2 != null) {
            try {
               renderPass2.close();
            } catch (Throwable throwable) {
               throwable3.addSuppressed(throwable);
            }
         }

         throw throwable3;
      }

      if (renderPass2 != null) {
         renderPass2.close();
      }
   }

   private static void blurPass(CommandEncoder commandEncoder, RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2) {
      RenderPass renderPass = commandEncoder.createRenderPass(() -> "jldlc fx glow", gpuTextureView2, OptionalInt.empty());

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

   private static void writeUniforms(CommandEncoder commandEncoder, int i, int j, int k, float f) {
      TargetGlowStyle uki2 = styles[i];
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 4144)
            .putVec4(j, k, 1.0F / j, 1.0F / k)
            .putVec4(uki2.fill, uki2.line, uki2.width * Math.max(1.0F, k / 1080.0F), uki2.glow)
            .putVec4(uki2.spread, f * uki2.speed, i, 3.0F);

         for (int i2 = 0; i2 < 128; i2++) {
            int i3 = i2 < lastCount ? paintColorA[i2] : 0;
            int i4 = i2 < lastCount ? paintColorB[i2] : 0;
            std140Builder.putVec4(redOf(i3), greenOf(i3), blueOf(i3), i2 < lastCount ? fades[i2] : 1.0F);
            std140Builder.putVec4(redOf(i4), greenOf(i4), blueOf(i4), i2 < lastCount ? paintMode[i2] : 2.0F);
         }

         ByteBuffer byteBuffer = std140Builder.get();
         commandEncoder.writeToBuffer(uniformBuffers[i].slice(), byteBuffer);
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
   }

   private static float redOf(int i) {
      return (i >> 16 & 0xFF) / 255.0F;
   }

   private static float greenOf(int i) {
      return (i >> 8 & 0xFF) / 255.0F;
   }

   private static float blueOf(int i) {
      return (i & 0xFF) / 255.0F;
   }

   private static void ensureTargets(GpuDevice gpuDevice, int i, int j) {
      for (int i2 = 0; i2 < 5; i2++) {
         if (uniformBuffers[i2] == null) {
            int index = i2;
            uniformBuffers[i2] = gpuDevice.createBuffer(() -> "jldlc fx " + index, 136, 4144L);
         }
      }

      if (backView == null || i != lastWidth || j != lastHeight) {
         closeTargets();
         byte b = 12;
         backTexture = gpuDevice.createTexture(() -> "jldlc fx back", b, TextureFormat.RGBA8, i, j, 1, 1);
         backView = gpuDevice.createTextureView(backTexture);

         for (int i3 = 0; i3 < 5; i3++) {
            int i4 = 2 << i3;
            int i5 = i3;
            downTextures[i3] = gpuDevice.createTexture(() -> "jldlc fx down " + i5, b, TextureFormat.RGBA8, Math.max(1, i / i4), Math.max(1, j / i4), 1, 1);
            downViews[i3] = gpuDevice.createTextureView(downTextures[i3]);
            if (i3 < 4) {
               upTextures[i3] = gpuDevice.createTexture(() -> "jldlc fx up " + i5, b, TextureFormat.RGBA8, Math.max(1, i / i4), Math.max(1, j / i4), 1, 1);
               upViews[i3] = gpuDevice.createTextureView(upTextures[i3]);
            }
         }

         lastWidth = i;
         lastHeight = j;
      }
   }

   private static void closeTargets() {
      if (backView != null) {
         backView.close();
         backTexture.close();
         backView = null;
         backTexture = null;
      }

      for (int i = 0; i < 5; i++) {
         if (downViews[i] != null) {
            downViews[i].close();
            downTextures[i].close();
            downViews[i] = null;
            downTextures[i] = null;
         }

         if (i < 4 && upViews[i] != null) {
            upViews[i].close();
            upTextures[i].close();
            upViews[i] = null;
            upTextures[i] = null;
         }
      }

      lastWidth = -1;
      lastHeight = -1;
   }

   @Nullable
   private static RenderTarget outlineTarget(LevelRenderer arg) {
      try {
         if (umf == null) {
            for (Field field : LevelRenderer.class.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers()) && field.getType() == RenderTarget.class) {
                  field.setAccessible(true);
                  umf = field;
                  break;
               }
            }

            if (umf == null) {
               disabled = true;
               return null;
            }
         }

         return (RenderTarget)umf.get(arg);
      } catch (Throwable throwable) {
         disabled = true;
         return null;
      }
   }

   @Nullable
   private static FeatureRenderDispatcher featureDispatcher(LevelRenderer arg) throws IllegalAccessException {
      if (ume == null) {
         for (Field field : LevelRenderer.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && field.getType() == FeatureRenderDispatcher.class) {
               field.setAccessible(true);
               ume = field;
               break;
            }
         }

         if (ume == null) {
            return null;
         }
      }

      return (FeatureRenderDispatcher)ume.get(arg);
   }

   private static boolean setOutlineDepth(boolean bl) {
      if (!umd && bl != umc) {
         try {
            if (umb == null) {
               umb = findPipelineFields();
            }

            for (RenderPipeline renderPipeline : new RenderPipeline[]{RenderPipelines.OUTLINE_CULL, RenderPipelines.OUTLINE_NO_CULL}) {
               umb[0].set(renderPipeline, bl ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST);
               umb[1].setBoolean(renderPipeline, bl);
            }

            umc = bl;
            return bl;
         } catch (Throwable throwable) {
            umd = true;
            System.out.println("outline depth unavailable, transparency off: " + throwable);
            return false;
         }
      } else {
         return !umd && umc;
      }
   }

   private static Field[] findPipelineFields() throws ReflectiveOperationException {
      RenderPipeline renderPipeline = und(false);
      RenderPipeline renderPipeline2 = und(true);
      Field field = null;
      Field field2 = null;

      for (Field field3 : RenderPipeline.class.getDeclaredFields()) {
         if (!Modifier.isStatic(field3.getModifiers())) {
            field3.setAccessible(true);
            if (field3.getType() == DepthTestFunction.class) {
               field = field3;
            } else if (field3.getType() == boolean.class && field3.getBoolean(renderPipeline) != field3.getBoolean(renderPipeline2)) {
               field2 = field3;
            }
         }
      }

      if (field != null && field2 != null) {
         return new Field[]{field, field2};
      } else {
         throw new IllegalStateException("render pipeline layout");
      }
   }

   private static RenderPipeline und(boolean bl) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(ShaderPipelineCatalog.id("pipeline/probe_" + bl))
         .withVertexShader(ShaderPipelineCatalog.id("core/blur"))
         .withFragmentShader(ShaderPipelineCatalog.id("core/blur_copy"))
         .withDepthWrite(bl)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
         .build();
   }

   private static RenderPipeline buildPipeline(String string, @Nullable BlendFunction blendFunction, String... strings) {
      Builder builder2 = RenderPipeline.builder(new Snippet[0])
         .withLocation(ShaderPipelineCatalog.id("pipeline/" + string))
         .withVertexShader(ShaderPipelineCatalog.id("core/blur"))
         .withFragmentShader(ShaderPipelineCatalog.id("core/" + string))
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES);

      for (String text : strings) {
         builder2.withSampler(text);
      }

      if (!string.equals("fx_down") && !string.equals("fx_up")) {
         builder2.withUniform("JldlcFx", UniformType.UNIFORM_BUFFER);
      }

      if (blendFunction != null) {
         builder2.withBlend(blendFunction);
      }

      return builder2.build();
   }

   static {
      for (int i = 0; i < 5; i++) {
         styles[i] = new TargetGlowStyle();
      }

      styles[3].set(0.0F, 1.0F, 1.5F, 0.0F, 0.3F, 0.0F);
   }
}
