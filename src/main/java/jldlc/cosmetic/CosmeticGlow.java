package jldlc.cosmetic;

import jldlc.internal.JLog;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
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
import jldlc.internal.ShaderPipelineCatalog;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.renderer.texture.AbstractTexture;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class CosmeticGlow {
   static final int VERTEX = 24;
   private static final int LEVELS = 5;
   private static final int UNIFORM_SIZE = 80;
   private static final RenderPipeline MASK = RenderPipeline.builder(new Snippet[0])
      .withLocation(ShaderPipelineCatalog.id("pipeline/cos_glow"))
      .withVertexShader(ShaderPipelineCatalog.id("core/cos_glow"))
      .withFragmentShader(ShaderPipelineCatalog.id("core/cos_glow"))
      .withSampler("Sampler0")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcGlow", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.ADDITIVE)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
      .withDepthWrite(false)
      .withDepthBias(-1.0F, -4.0F)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.TRIANGLES)
      .build();
   private static final RenderPipeline DOWN = screen("fx_down", null, false, "InSampler");
   private static final RenderPipeline UP = screen("cos_up", null, false, "InSampler", "BaseSampler");
   private static final RenderPipeline COMPOSITE = screen("cos_bloom", BlendFunction.ADDITIVE, true, "InSampler");
   private static final List<CosmeticGlow.Batch> BATCHES = new ArrayList<>();
   private static ByteBuffer staging;
   private static int vertices;
   private static GpuBuffer buffer;
   private static long capacity;
   private static GpuBuffer uniforms;
   private static GpuTexture mask;
   private static GpuTextureView maskView;
   private static final GpuTexture[] DOWN_TEX = new GpuTexture[5];
   private static final GpuTextureView[] DOWN_VIEW = new GpuTextureView[5];
   private static final GpuTexture[] UP_TEX = new GpuTexture[4];
   private static final GpuTextureView[] UP_VIEW = new GpuTextureView[4];
   private static int width = -1;
   private static int height = -1;
   private static boolean failed;

   private CosmeticGlow() {
   }

   private static RenderPipeline screen(String fragment, BlendFunction blend, boolean uniform, String... samplers) {
      Builder b = RenderPipeline.builder(new Snippet[0])
         .withLocation(ShaderPipelineCatalog.id("pipeline/cos_" + fragment))
         .withVertexShader(ShaderPipelineCatalog.id("core/blur"))
         .withFragmentShader(ShaderPipelineCatalog.id("core/" + fragment))
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES);

      for (String s : samplers) {
         b.withSampler(s);
      }

      if (uniform) {
         b.withUniform("JldlcGlow", UniformType.UNIFORM_BUFFER);
      }

      if (blend != null) {
         b.withBlend(blend);
      }

      return b.build();
   }

   static boolean active() {
      return !failed && Cosmetics.GLOW.get() > 0.01;
   }

   static void begin() {
      BATCHES.clear();
      vertices = 0;
      if (staging != null) {
         staging.clear();
      }
   }

   static ByteBuffer reserve(int count) {
      int need = (vertices + count) * 24;
      if (staging == null) {
         staging = MemoryUtil.memAlloc(Math.max(need, 262144));
      } else if (staging.capacity() < need) {
         ByteBuffer grown = MemoryUtil.memRealloc(staging, Math.max(need, staging.capacity() * 2));
         grown.position(vertices * 24);
         staging = grown;
      }

      staging.limit(staging.capacity());
      staging.position(vertices * 24);
      return staging;
   }

   static void commit(Identifier texture, int count) {
      if (count > 0 && texture != null) {
         CosmeticGlow.Batch last = BATCHES.isEmpty() ? null : BATCHES.get(BATCHES.size() - 1);
         if (last != null && last.texture.equals(texture) && last.first + last.count == vertices) {
            BATCHES.set(BATCHES.size() - 1, new CosmeticGlow.Batch(texture, last.first, last.count + count));
         } else {
            BATCHES.add(new CosmeticGlow.Batch(texture, vertices, count));
         }

         vertices += count;
      }
   }

   static void add(CosmeticItem item, Matrix4f[] bones, Matrix4f pose, int argb, int frame, int part, boolean blink) {
      if (item.emissive != null) {
         ByteBuffer out = reserve(CosmeticMesh.glowVertices(item));
         commit(item.emissive, CosmeticMesh.glow(item, bones, pose, out, argb, frame, part, blink));
      }
   }

   static void flush() {
      if (!failed && vertices != 0 && !BATCHES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (!ShaderPipelineCatalog.ensure(MASK) || !ShaderPipelineCatalog.ensure(DOWN) || !ShaderPipelineCatalog.ensure(UP) || !ShaderPipelineCatalog.ensure(COMPOSITE)) {
               return;
            }

            GpuBufferSlice projection = RenderSystem.getProjectionMatrixBuffer();
            RenderTarget fb = mc.getMainRenderTarget();
            GpuTextureView color = fb.getColorTextureView();
            GpuTextureView depth = fb.getDepthTextureView();
            if (projection != null && color != null && depth != null && fb.width >= 8 && fb.height >= 8) {
               int bytes = vertices * 24;
               ByteBuffer data = staging.duplicate();
               data.position(0).limit(bytes);
               GpuDevice device = RenderSystem.getDevice();
               ensure(device, fb.width, fb.height, bytes);
               CommandEncoder encoder = device.createCommandEncoder();
               encoder.writeToBuffer(buffer.slice(0L, bytes), data);
               Camera camera = mc.gameRenderer.getMainCamera();
               Matrix4f view = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
               float strength = (float)Cosmetics.GLOW.get();
               MemoryStack stack = MemoryStack.stackPush();

               try {
                  encoder.writeToBuffer(
                     uniforms.slice(), Std140Builder.onStack(stack, 80).putMat4f(view).putVec4(strength, fb.width, fb.height, 0.0F).get()
                  );
               } catch (Throwable throwable6) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable throwable3) {
                        throwable6.addSuppressed(throwable3);
                     }
                  }

                  throw throwable6;
               }

               if (stack != null) {
                  stack.close();
               }

               RenderPass pass = encoder.createRenderPass(() -> "jldlc cosmetic glow", maskView, OptionalInt.of(0), depth, OptionalDouble.empty());

               try {
                  pass.setPipeline(MASK);
                  pass.setUniform("Projection", projection);
                  pass.setUniform("JldlcGlow", uniforms);
                  pass.setVertexBuffer(0, buffer);

                  for (CosmeticGlow.Batch b : BATCHES) {
                     GpuTextureView tex = texture(mc, b.texture);
                     if (tex != null) {
                        pass.bindTexture("Sampler0", tex, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                        pass.draw(b.first, b.count);
                     }
                  }
               } catch (Throwable throwable5) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable throwable2) {
                        throwable5.addSuppressed(throwable2);
                     }
                  }

                  throw throwable5;
               }

               if (pass != null) {
                  pass.close();
               }

               GpuTextureView last = maskView;

               for (int i = 0; i < 5; i++) {
                  blur(encoder, DOWN, last, null, DOWN_VIEW[i]);
                  last = DOWN_VIEW[i];
               }

               for (int i = 3; i >= 0; i--) {
                  blur(encoder, UP, last, DOWN_VIEW[i], UP_VIEW[i]);
                  last = UP_VIEW[i];
               }

               RenderPass passx = encoder.createRenderPass(() -> "jldlc cosmetic bloom", color, OptionalInt.empty());

               try {
                  passx.setPipeline(COMPOSITE);
                  passx.bindTexture("InSampler", last, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  passx.setUniform("JldlcGlow", uniforms);
                  passx.draw(0, 3);
               } catch (Throwable throwable4) {
                  if (passx != null) {
                     try {
                        passx.close();
                     } catch (Throwable throwable) {
                        throwable4.addSuppressed(throwable);
                     }
                  }

                  throw throwable4;
               }

               if (passx != null) {
                  passx.close();
               }

               return;
            }
         } catch (Throwable throwable7) {
            failed = true;
            JLog.out.println("cosmetic glow failed, turned off: " + throwable7);
            return;
         } finally {
            begin();
         }
      } else {
         begin();
      }
   }

   private static GpuTextureView texture(Minecraft mc, Identifier id) {
      AbstractTexture t = mc.getTextureManager().getTexture(id);
      return t == null ? null : t.getTextureView();
   }

   private static void blur(CommandEncoder encoder, RenderPipeline pipeline, GpuTextureView in, GpuTextureView base, GpuTextureView out) {
      RenderPass pass = encoder.createRenderPass(() -> "jldlc cosmetic bloom blur", out, OptionalInt.empty());

      try {
         pass.setPipeline(pipeline);
         pass.bindTexture("InSampler", in, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         if (base != null) {
            pass.bindTexture("BaseSampler", base, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         }

         pass.draw(0, 3);
      } catch (Throwable throwable2) {
         if (pass != null) {
            try {
               pass.close();
            } catch (Throwable throwable) {
               throwable2.addSuppressed(throwable);
            }
         }

         throw throwable2;
      }

      if (pass != null) {
         pass.close();
      }
   }

   private static void ensure(GpuDevice device, int w, int h, int bytes) {
      if (uniforms == null) {
         uniforms = device.createBuffer(() -> "jldlc cosmetic glow", 136, 80L);
      }

      if (buffer == null || capacity < bytes) {
         if (buffer != null) {
            buffer.close();
         }

         capacity = Math.max((long)bytes, Math.max(262144L, capacity * 2L));
         buffer = device.createBuffer(() -> "jldlc cosmetic glow vertices", 40, capacity);
      }

      if (maskView == null || w != width || h != height) {
         release();
         int usage = 12;
         mask = device.createTexture(() -> "jldlc cosmetic glow mask", usage, TextureFormat.RGBA8, w, h, 1, 1);
         maskView = device.createTextureView(mask);

         for (int i = 0; i < 5; i++) {
            int div = 2 << i;
            int level = i;
            DOWN_TEX[i] = device.createTexture(
               () -> "jldlc cosmetic glow down " + level, usage, TextureFormat.RGBA8, Math.max(1, w / div), Math.max(1, h / div), 1, 1
            );
            DOWN_VIEW[i] = device.createTextureView(DOWN_TEX[i]);
            if (i < 4) {
               UP_TEX[i] = device.createTexture(
                  () -> "jldlc cosmetic glow up " + level, usage, TextureFormat.RGBA8, Math.max(1, w / div), Math.max(1, h / div), 1, 1
               );
               UP_VIEW[i] = device.createTextureView(UP_TEX[i]);
            }
         }

         width = w;
         height = h;
      }
   }

   private static void release() {
      if (maskView != null) {
         maskView.close();
         mask.close();
         maskView = null;
         mask = null;
      }

      for (int i = 0; i < 5; i++) {
         if (DOWN_VIEW[i] != null) {
            DOWN_VIEW[i].close();
            DOWN_TEX[i].close();
            DOWN_VIEW[i] = null;
            DOWN_TEX[i] = null;
         }

         if (i < 4 && UP_VIEW[i] != null) {
            UP_VIEW[i].close();
            UP_TEX[i].close();
            UP_VIEW[i] = null;
            UP_TEX[i] = null;
         }
      }

      width = -1;
      height = -1;
   }

   private record Batch(Identifier texture, int first, int count) {
   }
}
