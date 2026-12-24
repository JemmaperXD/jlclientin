package jldlc.internal;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.shaders.ShaderSource;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;

public final class ShaderPipelineCatalog {
   public static final String NAMESPACE = "jldlc";
   public static final VertexFormat RECT_FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Color", VertexFormatElement.COLOR)
      .add("UV0", VertexFormatElement.UV0)
      .add("UV1", VertexFormatElement.UV1)
      .add("UV2", VertexFormatElement.UV2)
      .add("LineWidth", VertexFormatElement.LINE_WIDTH)
      .build();
   public static final RenderPipeline RECT = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/rect"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/rect"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline ARC = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/arc"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/arc"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline GLASS = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/glass"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/glass"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Globals", UniformType.UNIFORM_BUFFER)
      .withSampler("Sampler0")
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline LIQUID = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/liquid"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/liquid"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Globals", UniformType.UNIFORM_BUFFER)
      .withSampler("Sampler0")
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline IMAGE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/image"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/image"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withSampler("Sampler0")
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline RECT_ADD = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/rect_add"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/rect"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.LIGHTNING)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline IMAGE_ADD = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/image_add"))
      .withVertexShader(id("core/rect"))
      .withFragmentShader(id("core/image"))
      .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withSampler("Sampler0")
      .withBlend(BlendFunction.LIGHTNING)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(RECT_FORMAT, Mode.QUADS)
      .build();
   public static final RenderPipeline PATTERN = patternPipeline("pattern", BlendFunction.TRANSLUCENT);
   public static final RenderPipeline PATTERN_ADD = patternPipeline("pattern_add", BlendFunction.LIGHTNING);
   public static final RenderPipeline QUAD = quadPipeline("quad", BlendFunction.TRANSLUCENT);
   public static final RenderPipeline QUAD_ADD = quadPipeline("quad_add", BlendFunction.LIGHTNING);
   public static final RenderPipeline GRADE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/grade"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/grade"))
      .withSampler("InSampler")
      .withSampler("BloomSampler")
      .withUniform("JldlcGrade", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline BLUR_DOWN = blurPipeline("blur_down");
   public static final RenderPipeline BLUR_UP = blurPipeline("blur_up");
   public static final RenderPipeline BLUR_COPY = blurPipeline("blur_copy");
   public static final RenderPipeline COMPOSITE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/composite"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/composite"))
      .withSampler("InSampler")
      .withSampler("WallSampler")
      .withUniform("JldlcComposite", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline FOG_MARCH = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/fog_march"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/fog_march"))
      .withSampler("DepthSampler")
      .withSampler("NoiseSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Fog", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcFog", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline FOG_RESOLVE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/fog_resolve"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/fog_resolve"))
      .withSampler("RawSampler")
      .withSampler("HistorySampler")
      .withSampler("DepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcFog", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline FOG_COMPOSITE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/fog_composite"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/fog_composite"))
      .withSampler("FogSampler")
      .withSampler("DepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcFog", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline WET = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/wet"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/wet"))
      .withSampler("SceneSampler")
      .withSampler("DepthSampler")
      .withSampler("NoiseSampler")
      .withSampler("HeightSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Fog", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcWet", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline SEASON = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/season"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/season"))
      .withSampler("SceneSampler")
      .withSampler("DepthSampler")
      .withSampler("NoiseSampler")
      .withSampler("HeightSampler")
      .withSampler("TerrainDepthSampler")
      .withSampler("EntityDepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Fog", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcSeason", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline SEASON_PARTICLES = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/season_particles"))
      .withVertexShader(id("core/season_particles"))
      .withFragmentShader(id("core/season_particles"))
      .withSampler("HeightSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcSeason", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline SEASON_GRADE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/season_grade"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/season_grade"))
      .withSampler("SceneSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcSeason", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline STORM_SKY = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/storm_sky"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/storm_sky"))
      .withSampler("DepthSampler")
      .withSampler("NoiseSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline STORM_SKY_COMPOSITE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/storm_sky_composite"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/storm_sky"))
      .withShaderDefine("COMPOSITE")
      .withSampler("DepthSampler")
      .withSampler("HalfSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline STORM_PROBE = stormProbePipeline(false);
   public static final RenderPipeline STORM_PROBE_BLUR = stormProbePipeline(true);
   public static final RenderPipeline STORM_BOLT = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/storm_bolt"))
      .withVertexShader(id("core/storm_bolt"))
      .withFragmentShader(id("core/storm_bolt"))
      .withSampler("DepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline STORM_WET = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/storm_wet"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/storm_wet"))
      .withSampler("SceneSampler")
      .withSampler("DepthSampler")
      .withSampler("NoiseSampler")
      .withSampler("HeightSampler")
      .withSampler("ProbeSampler")
      .withSampler("ProbeBlurSampler")
      .withSampler("TerrainDepthSampler")
      .withSampler("EntityDepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Fog", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline RAIN = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/rain"))
      .withVertexShader(id("core/rain"))
      .withFragmentShader(id("core/rain"))
      .withSampler("HeightSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline STORM_GRADE = stormScenePipeline("storm_grade");
   public static final RenderPipeline STORM_DROPS = stormScenePipeline("storm_drops");
   public static final RenderPipeline CLOUD_NOISE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/cloud_noise"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/cloud_noise"))
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline CLOUD_W = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/cloud_w"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/cloud_noise"))
      .withShaderDefine("WEATHER")
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline CLOUD_MARCH = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/cloud_march"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/cloud_march"))
      .withSampler("DepthSampler")
      .withSampler("CloudNoise")
      .withSampler("CloudW")
      .withSampler("HeightSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Fog", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcCloud", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline CLOUD_RESOLVE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/cloud_resolve"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/cloud_resolve"))
      .withSampler("RawSampler")
      .withSampler("HistorySampler")
      .withSampler("DepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcCloud", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline CLOUD_RAYS = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/cloud_rays"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/cloud_rays"))
      .withSampler("CloudSampler")
      .withSampler("DepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcCloud", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline CLOUD_COMPOSITE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/cloud_composite"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/cloud_composite"))
      .withSampler("CloudSampler")
      .withSampler("RaysSampler")
      .withSampler("DepthSampler")
      .withSampler("CloudNoise")
      .withSampler("CloudW")
      .withSampler("HeightSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcCloud", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline SKY = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/sky"))
      .withVertexShader(id("core/fog"))
      .withFragmentShader(id("core/sky"))
      .withSampler("DepthSampler")
      .withUniform("Projection", UniformType.UNIFORM_BUFFER)
      .withUniform("Fog", UniformType.UNIFORM_BUFFER)
      .withUniform("JldlcSky", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline WALL_SKY = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/wall_sky"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/wall_sky"))
      .withUniform("JldlcWall", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline WALL_PHOTO = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/wall_photo"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/wall_photo"))
      .withSampler("InSampler")
      .withUniform("JldlcWall", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline VIDEO = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/video"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/video"))
      .withSampler("YSampler")
      .withSampler("UVSampler")
      .withUniform("JldlcVideo", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline MENU_SCENE = RenderPipeline.builder(new Snippet[0])
      .withLocation(id("pipeline/menu_scene"))
      .withVertexShader(id("core/blur"))
      .withFragmentShader(id("core/menu_scene"))
      .withSampler("InSampler")
      .withSampler("BlurSampler")
      .withUniform("JldlcScene", UniformType.UNIFORM_BUFFER)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .withCull(false)
      .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
      .build();
   public static final RenderPipeline MOTION = motionPipeline("motion", false);
   public static final RenderPipeline MOTION_FINE = motionPipeline("motion_fine", true);
   public static final VertexFormat SHATTER_FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Color", VertexFormatElement.COLOR)
      .add("UV0", VertexFormatElement.UV0)
      .add("Normal", VertexFormatElement.NORMAL)
      .padding(1)
      .build();
   public static final RenderPipeline SHATTER_BACK = shatterPipeline("shatter_back", true);
   public static final RenderPipeline SHATTER_FRONT = shatterPipeline("shatter_front", false);
   private static final Map<String, String> SOURCE_CACHE = new HashMap<>();
   private static final Map<RenderPipeline, Boolean> REPORTED_FAILURES = new IdentityHashMap<>();
   private static final ShaderSource JLDLC_SHADER_SOURCE = (arg, shaderType) -> {
      if (!"jldlc".equals(arg.getNamespace())) {
         return null;
      } else {
         String text = "/jldlc/shaders/" + arg.getPath() + (shaderType == ShaderType.VERTEX ? ".vsh" : ".fsh");
         return SOURCE_CACHE.computeIfAbsent(text, ShaderPipelineCatalog::expandIncludes);
      }
   };
   private static final String INCLUDE_DIRECTIVE = "#jldlc_include";

   private ShaderPipelineCatalog() {
   }

   private static RenderPipeline quadPipeline(String string, BlendFunction blendFunction) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(id("pipeline/" + string))
         .withVertexShader(id("core/quad"))
         .withFragmentShader(id("core/quad"))
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withBlend(blendFunction)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.QUADS)
         .build();
   }

   private static RenderPipeline patternPipeline(String string, BlendFunction blendFunction) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(id("pipeline/" + string))
         .withVertexShader(id("core/pattern"))
         .withFragmentShader(id("core/pattern"))
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withBlend(blendFunction)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withCull(false)
         .withVertexFormat(RECT_FORMAT, Mode.QUADS)
         .build();
   }

   private static RenderPipeline blurPipeline(String string) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(id("pipeline/" + string))
         .withVertexShader(id("core/blur"))
         .withFragmentShader(id("core/" + string))
         .withSampler("InSampler")
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
         .build();
   }

   private static RenderPipeline stormProbePipeline(boolean bl) {
      Builder builder2 = RenderPipeline.builder(new Snippet[0])
         .withLocation(id(bl ? "pipeline/storm_probe_blur" : "pipeline/storm_probe"))
         .withVertexShader(id("core/blur"))
         .withFragmentShader(id("core/storm_probe"))
         .withSampler(bl ? "ProbeSampler" : "NoiseSampler")
         .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES);
      if (bl) {
         builder2.withShaderDefine("BLUR");
      }

      return builder2.build();
   }

   private static RenderPipeline stormScenePipeline(String string) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(id("pipeline/" + string))
         .withVertexShader(id("core/blur"))
         .withFragmentShader(id("core/" + string))
         .withSampler("SceneSampler")
         .withUniform("JldlcStorm", UniformType.UNIFORM_BUFFER)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
         .build();
   }

   private static RenderPipeline motionPipeline(String string, boolean bl) {
      Builder builder2 = RenderPipeline.builder(new Snippet[0])
         .withLocation(id("pipeline/" + string))
         .withVertexShader(id("core/fog"))
         .withFragmentShader(id("core/motion"))
         .withSampler("InSampler")
         .withSampler("DepthSampler")
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("JldlcMotion", UniformType.UNIFORM_BUFFER)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES);
      if (bl) {
         builder2.withShaderDefine("FINE");
      }

      return builder2.build();
   }

   private static RenderPipeline shatterPipeline(String string, boolean bl) {
      Builder builder2 = RenderPipeline.builder(new Snippet[0])
         .withLocation(id("pipeline/" + string))
         .withVertexShader(id("core/shatter"))
         .withFragmentShader(id("core/shatter"))
         .withSampler("SceneSampler")
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("JldlcShatter", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
         .withDepthWrite(!bl)
         .withDepthBias(-1.0F, -2.0F)
         .withCull(false)
         .withVertexFormat(SHATTER_FORMAT, Mode.TRIANGLES);
      if (bl) {
         builder2.withShaderDefine("BACK");
      }

      return builder2.build();
   }

   public static Identifier id(String string) {
      return Identifier.fromNamespaceAndPath("jldlc", string);
   }

   public static boolean ensure(RenderPipeline renderPipeline) {
      try {
         CompiledRenderPipeline compiledRenderPipeline = RenderSystem.getDevice().precompilePipeline(renderPipeline, JLDLC_SHADER_SOURCE);
         boolean flag = compiledRenderPipeline.isValid();
         if (!flag && REPORTED_FAILURES.put(renderPipeline, Boolean.TRUE) == null) {
            System.out.println("pipeline " + renderPipeline.getLocation() + " failed to compile, using fallback");
         }

         return flag;
      } catch (Throwable throwable) {
         if (REPORTED_FAILURES.put(renderPipeline, Boolean.TRUE) == null) {
            System.out.println("pipeline " + renderPipeline.getLocation() + " unavailable: " + throwable);
         }

         return false;
      }
   }

   private static String expandIncludes(String string) {
      String text = readShaderResource(string);
      if (text != null && text.contains("#jldlc_include")) {
         StringBuilder stringBuilder = new StringBuilder(text.length() + 8192);

         for (String text2 : text.split("\n", -1)) {
            String text3 = text2.trim();
            if (text3.startsWith("#jldlc_include")) {
               int i = text3.indexOf(34);
               int i2 = text3.lastIndexOf(34);
               String text4 = i2 > i ? readShaderResource("/jldlc/shaders/core/" + text3.substring(i + 1, i2)) : null;
               if (text4 == null) {
                  return null;
               }

               stringBuilder.append(text4).append('\n');
            } else {
               stringBuilder.append(text2).append('\n');
            }
         }

         return stringBuilder.toString();
      } else {
         return text;
      }
   }

   private static String readShaderResource(String string) {
      try {
         String text;
         try (InputStream inputStream = ShaderPipelineCatalog.class.getResourceAsStream(string)) {
            if (inputStream == null) {
               System.out.println("missing shader " + string);
               return null;
            }

            text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
         }

         return text;
      } catch (IOException iOException) {
         System.out.println("can't read shader " + string + ": " + iOException);
         return null;
      }
   }
}
