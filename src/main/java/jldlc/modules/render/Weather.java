package jldlc.modules.render;

import jldlc.internal.JLog;
import com.mojang.blaze3d.buffers.Std140Builder;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.internal.FootprintRecord;
import jldlc.internal.FootstepTracker;
import jldlc.internal.LensDrops;
import jldlc.internal.ThunderStrike;
import jldlc.internal.LightningStrikeState;
import jldlc.internal.AmbientLightProbe;
import jldlc.internal.VanillaCloudHider;
import jldlc.internal.StormRenderer;
import jldlc.internal.CloudRenderer;
import jldlc.internal.WeatherRenderer;
import jldlc.internal.WeatherSoundEngine;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.WaterDropParticle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class Weather extends Module {
   private static final int MAX_FOOTPRINTS = 32;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private final EnumSetting seasonSetting = this.add(new EnumSetting("Season", "Winter", "Winter", "Spring", "Summer", "Autumn", "Rain"));
   private final NumberSetting rainfallSetting = this.add(new NumberSetting("Rainfall", 0.7, 0.0, 1.0, 0.05).percent());
   private final NumberSetting lightningSetting = this.add(new NumberSetting("Lightning", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting gloomSetting = this.add(new NumberSetting("Gloom", 0.6, 0.0, 1.0, 0.05).percent());
   private final NumberSetting soundsSetting = this.add(new NumberSetting("Sounds", 0.8, 0.0, 1.0, 0.05).percent());
   private final BoolSetting lensDropsSetting = this.add(new BoolSetting("Lens drops", true));
   private final NumberSetting particlesSetting = this.add(new NumberSetting("Particles", 0.6, 0.0, 1.0, 0.05).percent());
   private final NumberSetting groundCoverSetting = this.add(new NumberSetting("Ground cover", 0.7, 0.0, 1.0, 0.05).percent());
   private final NumberSetting cloudsSetting = this.add(new NumberSetting("Clouds", 0.9, 0.0, 1.0, 0.05).percent());
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 1.0, 0.3, 2.0, 0.1).unit("x"));
   private final BoolSetting colourGradeSetting = this.add(new BoolSetting("Colour grade", true));
   private final NumberSetting coldSetting = this.add(new NumberSetting("Cold", 0.7, 0.0, 1.0, 0.05).percent());
   private final NumberSetting cumulusSetting = this.add(new NumberSetting("Cumulus", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting sunRaysSetting = this.add(new NumberSetting("Sun rays", 0.7, 0.0, 1.0, 0.05).percent());
   private final NumberSetting lightShaftsSetting = this.add(new NumberSetting("Light shafts", 0.6, 0.0, 1.0, 0.05).percent());
   private final BoolSetting cloudShadowsSetting = this.add(new BoolSetting("Cloud shadows", true));
   private final NumberSetting wetnessSetting = this.add(new NumberSetting("Wetness", 0.7, 0.0, 1.0, 0.01).percent());
   private final NumberSetting puddlesSetting = this.add(new NumberSetting("Puddles", 0.5, 0.0, 1.0, 0.01).percent());
   private final NumberSetting reflectionsSetting = this.add(new NumberSetting("Reflections", 1.0, 0.0, 1.0, 0.05).percent());
   private final NumberSetting darkenSetting = this.add(new NumberSetting("Darken", 0.55, 0.0, 1.0, 0.05).percent());
   private final BoolSetting footprintsSetting = this.add(new BoolSetting("Footprints", true));
   private final NumberSetting footprintTimeSetting = this.add(new NumberSetting("Footprint time", 20.0, 5.0, 60.0, 1.0).suffix("s"));
   private final EnumSetting qualitySetting = this.add(new EnumSetting("Quality", "Medium", "Low", "Medium", "High"));
   private final BoolSetting onlyUnderSkySetting = this.add(new BoolSetting("Only under the sky", true));
   private final ArrayDeque<FootprintRecord> footprints = new ArrayDeque<>();
   private final Map<UUID, FootstepTracker> footstepTrackers = new HashMap<>();
   private final Set<UUID> nearbyPlayers = new HashSet<>();
   private final List<FootprintRecord> uploadFootprints = new ArrayList<>();
   private final int[] heightmapData = new int[16384];
   private final MutableBlockPos scratchPos = new MutableBlockPos();
   private final Matrix4f cameraRotation = new Matrix4f();
   private final Matrix4f inverseRotation = new Matrix4f();
   private final Matrix4f prevRotation = new Matrix4f();
   private final Quaternionf scratchQuaternion = new Quaternionf();
   private final Quaternionf prevCameraRot = new Quaternionf();
   private Vec3 prevCameraPos;
   private boolean cloudsActive;
   private double cloudDriftX;
   private double cloudDriftZ;
   private double cloudPhase;
   private boolean heightmapReady;
   private boolean seasonGradePending;
   private int seasonParticles;
   private int heightOriginX;
   private int heightOriginZ;
   private int ticksSinceSample;
   private long lastFrameNano;
   private float animSeconds;
   private float smoothSkyLight = -1.0F;
   private float frameDelta;
   private float cloudHeight = 192.33F;
   private float rainLevel;
   private boolean inOverworld;
   private double timeSeconds;
   private double seasonDriftX;
   private double seasonDriftZ;
   private double windX;
   private double windZ;
   private double crossWindX;
   private double crossWindZ;
   private double sea;
   private double seb;
   private static Weather INSTANCE;
   private final LightningStrikeState lightning = new LightningStrikeState();
   private final LensDrops lensDrops = new LensDrops();
   private final int[] surfaceHeights = new int[16384];
   private boolean stormActive;
   private boolean stormRendered;
   private int stormParticles;
   private boolean stormGradePending;
   private boolean lensDropsActive;
   private double stormDriftX;
   private double stormDriftZ;
   private double sen;
   private double seo;
   private double sep;
   private float smoothDaylight = -1.0F;
   private float smoothSkyExposure = -1.0F;
   private final float[] skyOpenness = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   private double stormScrollX;
   private double stormScrollZ;
   private boolean vanillaRainSuppressed;
   private final List<Field> particleMapFields = new ArrayList<>();
   private boolean splashRemovalFailed;
   private final float[] boltSegmentsA = new float[320];
   private final float[] boltSegmentsB = new float[320];
   private final Vector3f scratchVector = new Vector3f();

   public Weather() {
      super("Weather", "Seasons and weather effects", Category.RENDER);
      INSTANCE = this;

      for (NumberSetting numberSetting : List.of(this.particlesSetting, this.speedSetting)) {
         numberSetting.visibleWhen(() -> !this.isRainSeason());
      }

      this.groundCoverSetting.visibleWhen(() -> !this.isRainSeason() && !this.seasonSetting.is("Summer"));
      this.cloudsSetting.visibleWhen(() -> this.seasonSetting.is("Winter") || this.isRainSeason());
      this.coldSetting.visibleWhen(() -> this.seasonSetting.is("Winter") && this.colourGradeSetting.get());

      for (Setting setting : List.of(this.cumulusSetting, this.sunRaysSetting, this.lightShaftsSetting, this.cloudShadowsSetting)) {
         setting.visibleWhen(() -> this.seasonSetting.is("Summer"));
      }

      for (Setting setting2 : List.of(this.rainfallSetting, this.lightningSetting, this.gloomSetting, this.soundsSetting, this.lensDropsSetting, this.wetnessSetting, this.puddlesSetting, this.reflectionsSetting, this.darkenSetting)) {
         setting2.visibleWhen(this::isRainSeason);
      }

      this.footprintsSetting.visibleWhen(this::isFootprintSeason);
      this.qualitySetting.visibleWhen(() -> this.isRainSeason() || this.seasonSetting.is("Summer"));
      this.footprintTimeSetting.visibleWhen(() -> this.isFootprintSeason() && this.footprintsSetting.get());
   }

   private boolean isRainSeason() {
      return this.seasonSetting.is("Rain");
   }

   private boolean isFootprintSeason() {
      return this.isRainSeason() || this.seasonSetting.is("Winter");
   }

   @Override
   protected void onEnable() {
      this.heightmapReady = false;
      this.ticksSinceSample = 0;
      this.lastFrameNano = 0L;
      this.smoothSkyLight = -1.0F;
      this.prevCameraPos = null;
      this.footprints.clear();
      this.footstepTrackers.clear();
      this.lightning.reset();
      this.lensDrops.clear();
      this.smoothDaylight = -1.0F;
      this.smoothSkyExposure = -1.0F;
   }

   @Override
   protected void onDisable() {
      VanillaCloudHider.hide(this, false);
      WeatherRenderer.release();
      CloudRenderer.release();
      StormRenderer.release();
      this.cloudsActive = false;
      this.stormActive = false;
      this.stormRendered = false;
      this.lensDropsActive = false;
      this.prevCameraPos = null;
      this.footprints.clear();
      this.footstepTrackers.clear();
      this.lensDrops.clear();
      this.lightning.reset();
      this.vanillaRainSuppressed = false;
   }

   public static void hud(GuiGraphics arg, DeltaTracker arg2) {
      Weather weather = INSTANCE;
      if (weather != null && weather.isEnabled() && weather.stormRendered && weather.lensDropsActive) {
         StormRenderer.drops();
      }
   }

   private void hideVanillaRain(Minecraft arg) {
      arg.getSoundManager().stop(SoundEvents.WEATHER_RAIN.location(), SoundSource.WEATHER);
      arg.getSoundManager().stop(SoundEvents.WEATHER_RAIN_ABOVE.location(), SoundSource.WEATHER);
      if (!this.splashRemovalFailed) {
         try {
            if (this.particleMapFields.isEmpty()) {
               for (Field field : ParticleEngine.class.getDeclaredFields()) {
                  if (Map.class.isAssignableFrom(field.getType())) {
                     field.setAccessible(true);
                     this.particleMapFields.add(field);
                  }
               }
            }

            for (Field field2 : this.particleMapFields) {
               if (field2.get(arg.particleEngine) instanceof Map map) {
                  for (Object obj : map.values()) {
                     if (obj instanceof ParticleGroup particleRenderer) {
                        particleRenderer.getAll().removeIf(argx -> argx.getClass() == WaterDropParticle.class);
                     }
                  }
               }
            }
         } catch (Throwable throwable) {
            this.splashRemovalFailed = true;
            JLog.out.println("can't hide vanilla rain splashes: " + throwable);
         }
      }
   }

   public static void afterExtraction(LevelRenderState arg) {
      Weather weather = INSTANCE;
      if (weather != null && weather.isEnabled() && weather.vanillaRainSuppressed && arg != null) {
         arg.weatherRenderState.rainColumns.clear();
         arg.weatherRenderState.snowColumns.clear();
         arg.weatherRenderState.intensity = 0.0F;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.ticksSinceSample++;
      ClientLevel world = arg.level;
      if (world != null && arg.player != null) {
         if (this.vanillaRainSuppressed && world.getRainLevel(1.0F) > 0.0F) {
            this.hideVanillaRain(arg);
         }

         long l = System.nanoTime();
         long l2 = (long)(this.footprintTimeSetting.get() * 1.0E9);

         while (!this.footprints.isEmpty() && l - this.footprints.peekFirst().sbd > l2) {
            this.footprints.pollFirst();
         }

         if (this.isFootprintSeason() && this.footprintsSetting.get()) {
            this.nearbyPlayers.clear();

            for (Player player : world.players()) {
               if (!player.isSpectator() && !(player.distanceToSqr(arg.player) > 2304.0)) {
                  this.nearbyPlayers.add(player.getUUID());
                  this.trackFootsteps(player, l, player == arg.player ? 1.0F : 0.8F);
               }
            }

            this.footstepTrackers.keySet().removeIf(uUID -> !this.nearbyPlayers.contains(uUID));
         } else {
            this.footprints.clear();
            this.footstepTrackers.clear();
         }
      }
   }

   private void trackFootsteps(Player arg, long l, float f) {
      FootstepTracker sbh2 = this.footstepTrackers.computeIfAbsent(arg.getUUID(), uUID -> new FootstepTracker());
      double d = arg.getX();
      double d2 = arg.getZ();
      boolean flag = arg.onGround();
      if (!sbh2.initialized) {
         sbh2.initialized = true;
         sbh2.lastX = d;
         sbh2.lastZ = d2;
         sbh2.wasOnGround = flag;
      } else {
         double d3 = d - sbh2.lastX;
         double d4 = d2 - sbh2.lastZ;
         double d5 = Math.sqrt(d3 * d3 + d4 * d4);
         if (d5 > 6.0) {
            sbh2.lastX = d;
            sbh2.lastZ = d2;
            sbh2.wasOnGround = flag;
         } else {
            if (flag && !sbh2.wasOnGround) {
               float f5 = arg.getYRot() * (float) (Math.PI / 180.0);
               float f2 = (float)(-Math.sin(f5));
               float f6 = (float)Math.cos(f5);
               this.addFootprint(d, arg.getY(), d2, f2, f6, 1.0F, l, f);
               this.addFootprint(d, arg.getY(), d2, f2, f6, -1.0F, l, f);
               sbh2.lastX = d;
               sbh2.lastZ = d2;
            } else if (flag) {
               double d6 = arg.isShiftKeyDown() ? 0.42 : (arg.isSprinting() ? 0.85 : 0.62);
               if (d5 >= d6) {
                  float f3 = (float)(d3 / d5);
                  float f4 = (float)(d4 / d5);
                  sbh2.footSide = -sbh2.footSide;
                  this.addFootprint(d, arg.getY(), d2, f3, f4, sbh2.footSide, l, f);
                  sbh2.lastX = d;
                  sbh2.lastZ = d2;
               }
            } else {
               sbh2.lastX = d;
               sbh2.lastZ = d2;
            }

            sbh2.wasOnGround = flag;
         }
      }
   }

   private void addFootprint(double d, double e, double f, float g, float h, float i, long l, float j) {
      double d2 = -h * i * 0.14;
      double d3 = g * i * 0.14;
      this.footprints.addLast(new FootprintRecord(d + d2, e, f + d3, g, h, i, l, j));

      while (this.footprints.size() > 32) {
         this.footprints.pollFirst();
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      this.stormRendered = false;
      this.lensDropsActive = false;
      this.stormParticles = 0;
      this.stormGradePending = false;
      ClientLevel world = arg.level;
      Camera camera = arg.gameRenderer.getMainCamera();
      this.inOverworld = world != null && world.dimensionType().skybox() == Skybox.OVERWORLD;
      this.vanillaRainSuppressed = false;
      WeatherRenderer.wantEntityMask(!this.isRainSeason() || this.inOverworld);
      boolean flag = this.inOverworld && this.seasonSetting.is("Summer");
      VanillaCloudHider.hide(this, this.inOverworld && (this.seasonSetting.is("Winter") && this.cloudsSetting.get() > 0.01 || flag && this.cumulusSetting.get() > 0.01 || this.isRainSeason()));
      if (!flag && this.cloudsActive) {
         CloudRenderer.release();
         this.cloudsActive = false;
         this.prevCameraPos = null;
      }

      if (!this.isRainSeason() && this.stormActive) {
         StormRenderer.release();
         this.stormActive = false;
         this.lensDrops.clear();
         this.lightning.reset();
      }

      if (world != null && arg.player != null && camera.isInitialized() && camera.getFluidInCamera() == FogType.NONE) {
         long l = System.nanoTime();
         float f = this.lastFrameNano == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastFrameNano) / 1.0E9F);
         this.lastFrameNano = l;
         this.animSeconds = (this.animSeconds + f) % 3600.0F;
         this.frameDelta = f;
         this.timeSeconds += f;
         float f2 = arg.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         Vec3 vec = camera.position();
         int i = (int)Math.floor(vec.x);
         int i2 = (int)Math.floor(vec.y);
         int i3 = (int)Math.floor(vec.z);
         byte b = 64;
         if (!this.heightmapReady || Math.abs(i - (this.heightOriginX + b)) > 24 || Math.abs(i3 - (this.heightOriginZ + b)) > 24 || this.ticksSinceSample >= 40) {
            this.sampleHeights(world, i - b, i3 - b);
         }

         this.cameraRotation.rotation(camera.rotation());
         EnvironmentAttributeProbe environmentAttributeInterpolator = camera.attributeProbe();
         float f3 = world.getRainLevel(f2);
         this.rainLevel = f3;
         if (this.inOverworld) {
            Float num = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.CLOUD_HEIGHT, f2);
            this.cloudHeight = num != null && !num.isNaN() ? num : 192.33F;
         }

         float[] fs3 = new float[]{0.0F, 1.0F, 0.0F, 0.0F};
         float[] fs = new float[]{1.0F, 1.0F, 1.0F};
         float[] fs2 = new float[]{0.5F, 0.65F, 0.9F};
         if (this.inOverworld) {
            float f4 = Math.max(0.0F, 1.0F - 0.85F * f3);
            float f5 = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.SUN_ANGLE, f2) * (float) (Math.PI / 180.0);
            float f6 = (Float)environmentAttributeInterpolator.getValue(EnvironmentAttributes.MOON_ANGLE, f2) * (float) (Math.PI / 180.0);
            float f7 = (float)Math.cos(f5);
            float f8 = (float)Math.cos(f6);
            if (f7 > -0.05F) {
               float f9 = smoothstep(0.0F, 0.4F, f7);
               fs3 = new float[]{(float)(-Math.sin(f5)), f7, 0.0F, smoothstep(-0.05F, 0.12F, f7) * f4};
               fs = new float[]{1.0F, 0.62F + 0.35F * f9, 0.38F + 0.52F * f9};
            } else {
               fs3 = new float[]{(float)(-Math.sin(f6)), f8, 0.0F, smoothstep(-0.05F, 0.15F, f8) * f4 * 0.35F};
               fs = new float[]{0.6F, 0.7F, 1.0F};
            }

            int i4 = (Integer)environmentAttributeInterpolator.getValue(EnvironmentAttributes.SKY_COLOR, f2);
            fs2 = new float[]{(i4 >> 16 & 0xFF) / 255.0F, (i4 >> 8 & 0xFF) / 255.0F, (i4 & 0xFF) / 255.0F};
         }

         float f10 = this.inOverworld ? AmbientLightProbe.daylight(arg) : 0.6F;
         float f11 = AmbientLightProbe.boost(arg);
         float f12 = AmbientLightProbe.light(arg);
         float f13 = world.getBrightness(LightLayer.SKY, camera.blockPosition()) / 15.0F;
         this.smoothSkyLight = this.smoothSkyLight < 0.0F ? f13 : this.smoothSkyLight + (f13 - this.smoothSkyLight) * Math.min(1.0F, f * 2.0F);
         float f14 = Math.min(arg.options.getEffectiveRenderDistance() * 16.0F, 200.0F);
         if (this.isRainSeason()) {
            this.renderStorm(arg, world, camera, vec, i, i2, i3, l, f, fs3, fs, f11, f10, f14);
         } else {
            this.renderSeason(arg, vec, i, i2, i3, l, fs3, fs, fs2, f12, f10, f11, f14);
         }

         if (flag) {
            this.renderClouds(camera, vec, i, i2, i3, f, fs3, fs, fs2, f10, f11, f3);
         }
      } else {
         this.lastFrameNano = 0L;
         this.prevCameraPos = null;
      }
   }

   private void renderClouds(Camera arg, Vec3 arg2, int i, int j, int k, float f, float[] fs, float[] gs, float[] hs, float g, float h, float l) {
      this.cloudsActive = true;
      float f2 = (float)this.speedSetting.get();
      double d = 0.88;
      double d2 = 0.47;
      double d3 = 3.2 * f2 * f;
      this.cloudDriftX = (this.cloudDriftX + d * d3) % 65536.0;
      this.cloudDriftZ = (this.cloudDriftZ + d2 * d3) % 65536.0;
      this.cloudPhase = (this.cloudPhase + 0.012 * f2 * f) % 64.0;
      boolean flag = this.prevCameraPos != null && this.prevCameraPos.distanceToSqr(arg2) < 64.0;
      if (this.prevCameraPos == null) {
         this.prevCameraRot.set(arg.rotation());
         this.prevCameraPos = arg2;
      }

      this.prevRotation.rotation(this.prevCameraRot.conjugate(new Quaternionf()));
      float f3 = (float)(arg2.x - this.prevCameraPos.x);
      float f4 = (float)(arg2.y - this.prevCameraPos.y);
      float f5 = (float)(arg2.z - this.prevCameraPos.z);
      this.prevCameraRot.set(arg.rotation());
      this.prevCameraPos = arg2;
      String text = this.qualitySetting.get();
      float f6;
      float f7;
      byte b;
      byte b2;
      byte b3;
      byte b4;
      float f8;
      float f9;
      switch (text) {
         case "Low":
            f6 = 0.34F;
            f7 = 0.03F;
            b = 40;
            b2 = 4;
            b3 = 10;
            b4 = 24;
            f8 = 96.0F;
            f9 = 1200.0F;
            break;
         case "High":
            f6 = 0.5F;
            f7 = 0.015F;
            b = 80;
            b2 = 6;
            b3 = 20;
            b4 = 48;
            f8 = 160.0F;
            f9 = 3000.0F;
            break;
         default:
            f6 = 0.42F;
            f7 = 0.022F;
            b = 48;
            b2 = 5;
            b3 = 12;
            b4 = 28;
            f8 = 128.0F;
            f9 = 2000.0F;
      }

      float f17 = this.cloudHeight;
      float f18 = (float)this.cumulusSetting.get() * 0.85F;
      float f10 = floorMod(arg2.x - this.cloudDriftX, 8192.0);
      float f11 = floorMod(arg2.z - this.cloudDriftZ, 8192.0);
      float f12 = (float)(d * d3);
      float f13 = (float)(d2 * d3);
      boolean flag2 = gs[2] > gs[0];
      float f14 = (float)this.lightShaftsSetting.get();
      float f15 = (float)this.sunRaysSetting.get();
      float f16 = this.cloudShadowsSetting.get() ? 0.38F : 0.0F;
      boolean flag3 = this.heightmapReady;
      int i2 = this.heightOriginX - i;
      int i3 = this.heightOriginZ - k;
      CloudRenderer.draw(f6, f7, flag, (float)this.cloudPhase, g, std140Builder -> {
         std140Builder.putMat4f(this.cameraRotation);
         std140Builder.putMat4f(this.prevRotation);
         std140Builder.putVec4(f3, f4, f5, 0.0F);
         std140Builder.putVec4(f10, (float)arg2.y, f11, l);
         std140Builder.putVec4(fs[0], fs[1], fs[2], fs[3]);
         std140Builder.putVec4(gs[0], gs[1], gs[2], flag2 ? 1.0F : 0.0F);
         std140Builder.putVec4(hs[0], hs[1], hs[2], h);
         std140Builder.putVec4(f17, f17 + 150.0F, f18, 1.5F + 0.5F * l);
         std140Builder.putVec4(f12, f13, (float)d, (float)d2);
         std140Builder.putVec4(f14 * (1.0F - 0.6F * l), f8, 0.0016F, f15 * (1.0F - 0.7F * l));
         std140Builder.putVec4(f16, 7000.0F, f9, 0.0F);
         std140Builder.putVec4(i2, i3, 128.0F, flag3 ? 1.0F : 0.0F);
         std140Builder.putVec4((float)(arg2.x - i), (float)(arg2.y - j), (float)(arg2.z - k), j);
         std140Builder.putVec4(b, b2, b3, b4);
      });
   }

   private void renderSeason(Minecraft arg, Vec3 arg2, int i, int j, int k, long l, float[] fs, float[] gs, float[] hs, float f, float g, float h, float m) {
      int i2 = this.seasonSetting.index();
      float f2 = 1.0F - smoothstep(0.25F, 0.6F, g);
      float f3;
      float f4;
      switch (i2) {
         case 1:
            f3 = 0.55F + 0.25F * (float)Math.sin(this.timeSeconds * 0.35);
            f4 = 0.3F;
            break;
         case 2:
            f3 = 0.08F;
            f4 = 0.05F;
            break;
         case 3:
            f3 = 0.35F + 0.2F * (float)Math.sin(this.timeSeconds * 0.27);
            f4 = 0.18F;
            break;
         default:
            float f5 = 1.0F + 0.45F * (float)Math.sin(this.timeSeconds * 0.23) + 0.25F * (float)Math.sin(this.timeSeconds * 0.61 + 1.3);
            f3 = 0.34F * f5;
            f4 = 0.14F * f5;
      }

      boolean flag4 = this.heightmapReady;
      int i3 = this.heightOriginX - i;
      int i4 = this.heightOriginZ - k;
      float f6 = (float)this.particlesSetting.get();
      float f7 = (float)this.groundCoverSetting.get();
      float f8 = (float)this.speedSetting.get();
      boolean flag = this.colourGradeSetting.get();
      boolean flag2 = this.onlyUnderSkySetting.get();
      float f9 = f3 * f8;
      float f10 = f4 * f8;
      this.seasonDriftX = (this.seasonDriftX + f9 * this.frameDelta) % 65536.0;
      this.seasonDriftZ = (this.seasonDriftZ + f10 * this.frameDelta) % 65536.0;
      double d = Math.max(1.0E-4, Math.hypot(f3, f4));
      double d2 = f3 / d;
      double d3 = f4 / d;
      double d4 = 2.2 * (0.5 + 0.5 * f8) * this.frameDelta;
      this.windX += d2 * d4;
      this.windZ += d3 * d4;
      this.crossWindX += (d2 * 0.94 - d3 * 0.34) * d4 * 2.4;
      this.crossWindZ += (d3 * 0.94 + d2 * 0.34) * d4 * 2.4;
      float f11 = i2 == 0 && this.inOverworld ? (float)this.cloudsSetting.get() : 0.0F;
      float f12 = i2 == 0 && flag ? (float)this.coldSetting.get() : 0.0F;
      float f13 = Math.max(this.cloudHeight - (float)arg2.y, 40.0F);
      float f14 = !this.inOverworld ? -1.0F : (0.0012F + 0.0068F * f6) * (0.55F + 0.45F * f11) * (1.0F + 0.5F * this.rainLevel);
      float f15 = floorMod((arg2.x - this.windX) / 80.0, 256.0);
      float f16 = floorMod((arg2.z - this.windZ) / 80.0, 256.0);
      float f17 = floorMod((arg2.x - this.windX) / 640.0, 256.0);
      float f18 = floorMod((arg2.z - this.windZ) / 640.0, 256.0);
      float f19 = floorMod((arg2.x - this.crossWindX) / 28.0, 256.0);
      float f20 = floorMod((arg2.z - this.crossWindZ) / 28.0, 256.0);
      this.sea = (this.sea + 0.55 * f8 * this.frameDelta) % 256.0;
      this.seb = (this.seb + 0.9 * f8 * this.frameDelta) % 256.0;
      float f21 = (float)this.sea;
      float f22 = (float)this.seb;
      float f23 = floorMod(this.timeSeconds * 0.035, Math.PI * 2);
      float f24 = floorMod(this.timeSeconds * 0.052, Math.PI * 2);

      int[] is = switch (i2) {
         case 0 -> new int[]{28000, 30000};
         case 1 -> new int[]{1600, 2600};
         case 2 -> new int[]{700, 1100};
         default -> new int[]{1300, 2100};
      };
      int i5 = Math.round(is[0] * f6);
      int i6 = Math.round(is[1] * f6);
      this.inverseRotation.rotation(arg.gameRenderer.getMainCamera().rotation().conjugate(this.scratchQuaternion));
      this.uploadFootprints.clear();
      if (i2 == 0) {
         this.uploadFootprints.addAll(this.footprints);
      }

      float f25 = (float)this.footprintTimeSetting.get();
      boolean flag3 = WeatherRenderer.drawSeason(std140Builder -> {
         std140Builder.putMat4f(this.cameraRotation);
         std140Builder.putMat4f(this.inverseRotation);
         std140Builder.putVec4(Math.floorMod(i, 4096), j, Math.floorMod(k, 4096), this.animSeconds);
         std140Builder.putVec4((float)(arg2.x - i), (float)(arg2.y - j), (float)(arg2.z - k), i2);
         std140Builder.putVec4(f6, f7, flag ? 1.0F : 0.0F, f8);
         std140Builder.putVec4(f, g, f2, this.smoothSkyLight);
         std140Builder.putVec4(fs[0], fs[1], fs[2], fs[3]);
         std140Builder.putVec4(gs[0], gs[1], gs[2], h);
         std140Builder.putVec4(i3, i4, 128.0F, flag4 ? 1.0F : 0.0F);
         std140Builder.putVec4((float)this.seasonDriftX, f25, (float)this.seasonDriftZ, m);
         std140Builder.putVec4(hs[0], hs[1], hs[2], flag2 ? 1.0F : 0.0F);
         std140Builder.putVec4(i5, i6, WeatherRenderer.entityMask() ? 1.0F : 0.0F, 0.0F);
         std140Builder.putVec4(f11, f12, f13, f14);
         std140Builder.putVec4(f15, f16, f17, f18);
         std140Builder.putVec4(f19, f20, f21, f22);
         std140Builder.putVec4(f9, f10, f23, f24);
         this.writeFootprints(std140Builder, this.uploadFootprints, arg2, l);
      });
      this.seasonParticles = flag3 ? i5 + i6 : 0;
      this.seasonGradePending = flag3 && f12 > 0.0F;
   }

   @Override
   public void onWorldRenderLate(Minecraft arg) {
      if (this.seasonParticles > 0) {
         WeatherRenderer.drawParticles(this.seasonParticles);
         this.seasonParticles = 0;
      }

      if (this.stormParticles > 0 && this.stormRendered) {
         StormRenderer.rain(this.stormParticles);
         this.stormParticles = 0;
      }
   }

   @Override
   public void onWorldRenderFinal(Minecraft arg) {
      if (this.seasonGradePending) {
         WeatherRenderer.gradeSeason();
         this.seasonGradePending = false;
      }

      if (this.stormGradePending && this.stormRendered) {
         StormRenderer.grade();
         this.stormGradePending = false;
      }
   }

   private void renderStorm(
      Minecraft arg, ClientLevel arg2, Camera arg3, Vec3 arg4, int i, int j, int k, long l, float f, float[] fs, float[] gs, float g, float h, float m
   ) {
      if (this.inOverworld) {
         this.stormActive = true;
         float f2 = (float)this.rainfallSetting.get();
         float f3 = (float)this.cloudsSetting.get();
         float f4 = (float)this.gloomSetting.get();
         int i2 = this.qualitySetting.index();
         this.smoothDaylight = this.smoothDaylight < 0.0F ? h : this.smoothDaylight + (h - this.smoothDaylight) * Math.min(1.0F, f * 0.7F);
         float f5 = this.smoothDaylight;
         float f6 = 1.0F - smoothstep(0.2F, 0.7F, f5);
         float f7 = this.skyExposureAt(arg4);
         this.smoothSkyExposure = this.smoothSkyExposure < 0.0F ? f7 : this.smoothSkyExposure + (f7 - this.smoothSkyExposure) * Math.min(1.0F, f * 4.0F);
         double d = 0.55 + 0.35 * Math.sin(this.timeSeconds * 0.011);
         double d2 = Math.cos(d);
         double d3 = Math.sin(d);
         double d4 = (4.0 + 5.0 * f3) * f;
         this.stormDriftX = (this.stormDriftX + d2 * d4) % 491520.0;
         this.stormDriftZ = (this.stormDriftZ + d3 * d4) % 491520.0;
         this.sen = (this.sen + d2 * d4 * 2.4) % 1000000.0;
         this.seo = (this.seo + d3 * d4 * 2.4) % 1000000.0;
         float f8 = Math.max(80.0F, Math.min(600.0F, this.cloudHeight - (float)arg4.y + 60.0F));
         float f9 = floorMod((arg4.x - this.stormDriftX) / 240.0, 2048.0);
         float f10 = floorMod((arg4.z - this.stormDriftZ) / 240.0, 2048.0);
         float f11 = floorMod((arg4.x - this.sen) * 0.0042307692307692315, 256.0);
         float f12 = floorMod((arg4.z - this.seo) * 0.0042307692307692315, 256.0);
         float f13 = 1.0F + 0.35F * (float)Math.sin(this.timeSeconds * 0.31) + 0.2F * (float)Math.sin(this.timeSeconds * 0.83 + 1.1);
         float f14 = (1.0F + 1.4F * f13) * (0.4F + 0.6F * f2);
         float f15 = (float)d2 * f14;
         float f16 = (float)d3 * f14;
         float f17 = 8.5F;
         float f18 = arg.isPaused() ? 0.0F : f;
         this.sep = (this.sep + f17 * f18) % 54912.0;
         this.stormScrollX = (this.stormScrollX + f15 * f18) % 6864.0;
         this.stormScrollZ = (this.stormScrollZ + f16 * f18) % 6864.0;
         float f19 = floorMod(this.stormScrollX, 6864.0);
         float f20 = floorMod(this.stormScrollZ, 6864.0);
         float f21 = floorMod(arg4.x, 6864.0);
         float f22 = floorMod(arg4.z, 6864.0);
         this.lightning.update(f18, (float)this.lightningSetting.get() * (0.35F + 0.65F * f3), arg4, f8, Math.min((double)arg2.getSeaLevel(), arg4.y - 40.0));
         boolean flag = (Boolean)arg.options.hideLightningFlash().get();
         float f23 = this.lightning.brightness() * (flag ? 0.15F : 1.0F);
         float f24 = Math.max(1.0F, this.lightning.distance());
         float f25 = f23 * clamp(1.25F - f24 / 2600.0F, 0.25F, 1.0F) * 0.5F * (0.1F + 0.9F * this.smoothSkyExposure);
         float f26 = this.lightning.boltBrightness() * (flag ? 0.4F : 1.6F);
         float f27 = f23 * clamp(1.3F - f24 / 2000.0F, 0.15F, 1.0F) * (0.2F + 0.8F * f6) * 0.7F;
         float f28 = arg.gameRenderer.getDepthFar();
         float f29 = this.maxStrikeDistance(arg4);
         float f30 = Math.min(1.0F, f28 * 0.8F / Math.max(1.0F, f29));
         if (!flag && f23 > 0.5F && f24 < 1500.0F) {
            arg2.setSkyFlashTime(1);
         }

         float f31 = arg.options.getFinalSoundSourceVolume(SoundSource.MASTER) * arg.options.getFinalSoundSourceVolume(SoundSource.WEATHER);
         float f32 = arg.isPaused() ? 0.0F : (float)this.soundsSetting.get() * f31;

         ThunderStrike sti2;
         while ((sti2 = this.lightning.nextThunder()) != null) {
            this.playThunder(arg3, arg4, sti2, f32);
         }

         float f33 = this.smoothSkyExposure + (1.0F - this.smoothSkyExposure) * 0.7F * Math.max(this.smoothSkyLight, 0.0F);
         float f34 = smoothstep(0.35F, 1.0F, f2);
         WeatherSoundEngine.listener(arg3.yRot());
         WeatherSoundEngine.rain(f32 * f33 * f34 * 0.9F, f32 * f33 * Math.min(1.0F, f2 * 2.2F) * (1.0F - 0.55F * f34) * 1.5F, 1.0F - this.smoothSkyExposure, this.sampleSkyOpenness(arg4));
         float f35 = clamp((-arg3.xRot() + 15.0F) / 55.0F, 0.0F, 1.0F);
         this.lensDrops.update(f18, this.lensDropsSetting.get() ? f2 * this.smoothSkyExposure * f35 * 2.6F : 0.0F, 1.0F - this.smoothSkyExposure);
         float f36 = i2 == 0 ? 0.45F : (i2 == 1 ? 0.75F : 1.0F);
         int i3 = Math.round(10000.0F * f2 * f36);
         int i4 = Math.round(8000.0F * f2 * f36);
         int i5 = Math.round(1400.0F * f2 * f36);
         int i6 = i2 == 0 ? 16 : (i2 == 1 ? 28 : 40);
         boolean flag2 = gs[2] > gs[0];
         float f37 = flag2 ? 0.12F : 0.38F;
         float f38 = smoothstep(-0.05F, 0.12F, fs[1]) * f37 * (1.0F - 0.5F * f3);
         float f39 = smoothstep(-0.12F, 0.05F, fs[1]) * (1.0F - smoothstep(0.25F, 0.5F, fs[1])) * (1.1F - 0.4F * f3) * (flag2 ? 0.15F : 1.0F);
         float f40 = (0.0018F + 0.0045F * f2) * (0.7F + 0.6F * f4);
         float f41 = 1.0F - f5;
         float f42 = (0.07F + 0.36F * g) * (0.4F + 0.6F * f41);
         float f43 = (0.09F + 0.42F * g) * (0.4F + 0.6F * f41);
         float f44 = (0.15F + 0.5F * g) * (0.4F + 0.6F * f41);
         boolean flag3 = WeatherRenderer.entityMask();
         boolean flag4 = this.colourGradeSetting.get();
         float f45 = flag4 ? 0.55F + 0.45F * f4 : 0.0F;
         boolean flag5 = this.lensDropsSetting.get() && this.lensDrops.any();
         this.inverseRotation.rotation(arg3.rotation().conjugate(this.scratchQuaternion));
         this.uploadFootprints.clear();
         this.uploadFootprints.addAll(this.footprints);
         float f46 = (float)this.footprintTimeSetting.get();
         boolean flag6 = this.onlyUnderSkySetting.get();
         boolean flag7 = this.heightmapReady;
         int i7 = this.heightOriginX - i;
         int i8 = this.heightOriginZ - k;
         float f47 = (float)(this.lightning.x() - arg4.x);
         float f48 = (float)(this.lightning.y() - arg4.y);
         float f49 = (float)(this.lightning.z() - arg4.z);
         int i9 = this.lightning.segments();
         float[] fs2 = this.lightning.segA();
         float[] fs3 = this.lightning.segB();
         float[] fs4 = this.transformSegments(fs2, i9, f47, f48, f49);
         float[] fs5 = this.transformSegments(fs3, i9, f47, f48, f49);
         float f50 = flag3 ? 1.0F : 0.0F;
         float f51 = 30.0F * arg.getMainRenderTarget().height / 1080.0F;
         float f52 = this.smoothSkyExposure;
         float f53 = this.animSeconds;
         boolean flag8 = StormRenderer.upload(std140Builder -> {
            std140Builder.putMat4f(this.cameraRotation);
            std140Builder.putMat4f(this.inverseRotation);
            std140Builder.putVec4(Math.floorMod(i, 4096), j, Math.floorMod(k, 4096), f53);
            std140Builder.putVec4((float)(arg4.x - i), (float)(arg4.y - j), (float)(arg4.z - k), f2);
            std140Builder.putVec4(fs[0], fs[1], fs[2], f38);
            std140Builder.putVec4(gs[0], gs[1], gs[2], f39);
            std140Builder.putVec4(f5, g, f52, f50);
            std140Builder.putVec4(f8, f3, f4, f40);
            std140Builder.putVec4(f9, f10, f11, f12);
            std140Builder.putVec4((float)this.sep, f17, f15, f16);
            std140Builder.putVec4(f47, f48, f49, f23);
            std140Builder.putVec4(f25, f26, f27, f30);
            std140Builder.putVec4(i7, i8, 128.0F, flag7 ? 1.0F : 0.0F);
            std140Builder.putVec4((float)this.wetnessSetting.get(), (float)this.puddlesSetting.get(), (float)this.reflectionsSetting.get(), (float)this.darkenSetting.get());
            std140Builder.putVec4(i3, i4, i5, i2);
            std140Builder.putVec4(flag4 ? 1.0F : 0.0F, f45, flag5 ? 16.0F : 0.0F, flag4 ? 0.18F + 0.14F * f4 : 0.0F);
            std140Builder.putVec4(this.uploadFootprints.size(), f46, m, flag6 ? 1.0F : 0.0F);
            std140Builder.putVec4(f42, f43, f44, i6);
            std140Builder.putVec4(f19, f21, f20, f22);
            std140Builder.putVec4(i9, f51, 0.0F, 0.0F);
            this.writeFootprints(std140Builder, this.uploadFootprints, arg4, l);

            for (int var64x = 0; var64x < 80; var64x++) {
               if (var64x < i9) {
                  std140Builder.putVec4(fs4[var64x * 4], fs4[var64x * 4 + 1], fs4[var64x * 4 + 2], fs2[var64x * 4 + 3]);
               } else {
                  std140Builder.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
               }
            }

            for (int var65x = 0; var65x < 80; var65x++) {
               if (var65x < i9) {
                  std140Builder.putVec4(fs5[var65x * 4], fs5[var65x * 4 + 1], fs5[var65x * 4 + 2], fs3[var65x * 4 + 3]);
               } else {
                  std140Builder.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
               }
            }

            this.lensDrops.write(std140Builder);
         });
         if (flag8) {
            this.stormRendered = true;
            this.vanillaRainSuppressed = true;
            StormRenderer.sky(i9);
            StormRenderer.wet(flag3);
            this.stormParticles = i3 + i4 + i5;
            this.stormGradePending = flag4 || f25 > 0.005F;
            this.lensDropsActive = flag5;
         }
      }
   }

   public void testStrike(float f, boolean bl, double d, double e) {
      Minecraft client = Minecraft.getInstance();
      Vec3 vec = client.gameRenderer.getMainCamera().position();
      float f2 = Math.max(80.0F, Math.min(600.0F, this.cloudHeight - (float)vec.y + 60.0F));
      this.lightning.strike(vec, f2, Math.min((double)client.level.getSeaLevel(), vec.y - 40.0), f, bl, d);
      this.lightning.freeze(e);
   }

   private float[] transformSegments(float[] fs, int i, float f, float g, float h) {
      float[] fs2 = fs == this.lightning.segA() ? this.boltSegmentsA : this.boltSegmentsB;

      for (int i2 = 0; i2 < i; i2++) {
         this.scratchVector.set(f + fs[i2 * 4], g + fs[i2 * 4 + 1], h + fs[i2 * 4 + 2]);
         this.inverseRotation.transformDirection(this.scratchVector);
         fs2[i2 * 4] = this.scratchVector.x;
         fs2[i2 * 4 + 1] = this.scratchVector.y;
         fs2[i2 * 4 + 2] = this.scratchVector.z;
      }

      return fs2;
   }

   private float maxStrikeDistance(Vec3 arg) {
      float f = Math.max(1.0F, this.lightning.distance());
      int i = this.lightning.segments();
      if (i == 0) {
         return f;
      } else {
         float[] fs = this.lightning.segA();
         float[] fs2 = this.lightning.segB();
         double d = this.lightning.x() - arg.x;
         double d2 = this.lightning.y() - arg.y;
         double d3 = this.lightning.z() - arg.z;

         for (int i2 = 0; i2 < i; i2++) {
            f = Math.max(f, (float)Math.sqrt(sq(d + fs[i2 * 4]) + sq(d2 + fs[i2 * 4 + 1]) + sq(d3 + fs[i2 * 4 + 2])));
            f = Math.max(f, (float)Math.sqrt(sq(d + fs2[i2 * 4]) + sq(d2 + fs2[i2 * 4 + 1]) + sq(d3 + fs2[i2 * 4 + 2])));
         }

         return f;
      }
   }

   private static double sq(double d) {
      return d * d;
   }

   private void playThunder(Camera arg, Vec3 arg2, ThunderStrike arg3, float f) {
      WeatherSoundEngine.listener(arg.yRot());
      WeatherSoundEngine.thunder(arg3.distance(), arg3.bolt(), (float)(arg3.x() - arg2.x), (float)(arg3.z() - arg2.z), f);
   }

   private float[] sampleSkyOpenness(Vec3 arg) {
      float[] fs = this.skyOpenness;
      if (!this.heightmapReady) {
         Arrays.fill(fs, 1.0F);
         return fs;
      } else {
         short s = 128;
         double d = arg.y + 0.6;
         double d2 = arg.y + 2.0;

         for (int i = 0; i < 4; i++) {
            double d3 = i != 0 && i != 3 ? -0.7071 : 0.7071;
            double d4 = i < 2 ? 0.7071 : -0.7071;
            float f = 0.0F;
            float f2 = 0.0F;

            for (int i2 = -1; i2 <= 1; i2++) {
               double d5 = i2 * 0.45;
               double d6 = d3 * Math.cos(d5) - d4 * Math.sin(d5);
               double d7 = d3 * Math.sin(d5) + d4 * Math.cos(d5);
               float f3 = 1.0F;

               for (int i3 = 1; i3 <= 8; i3++) {
                  float f4 = 1.0F / (1.0F + 0.2F * i3);
                  f2 += f4;
                  int i4 = (int)Math.floor(arg.x + d6 * i3) - this.heightOriginX;
                  int i5 = (int)Math.floor(arg.z + d7 * i3) - this.heightOriginZ;
                  if (i4 >= 0 && i5 >= 0 && i4 < s && i5 < s) {
                     int i6 = this.surfaceHeights[i5 * s + i4];
                     if (i6 <= d) {
                        f += f3 * f4;
                     } else if (i6 > d2) {
                        f3 *= 0.45F;
                     }
                  } else {
                     f += f3 * f4;
                  }
               }
            }

            fs[i] = f2 <= 0.0F ? 1.0F : f / f2;
         }

         return fs;
      }
   }

   private float skyExposureAt(Vec3 arg) {
      if (!this.heightmapReady) {
         return 1.0F;
      } else {
         short s = 128;
         int i = (int)Math.floor(arg.x) - this.heightOriginX;
         int i2 = (int)Math.floor(arg.z) - this.heightOriginZ;
         float f = 0.0F;
         float f2 = 0.0F;

         for (int i3 = -4; i3 <= 4; i3++) {
            for (int i4 = -4; i4 <= 4; i4++) {
               int i5 = i + i4;
               int i6 = i2 + i3;
               if (i5 >= 0 && i6 >= 0 && i5 < s && i6 < s) {
                  float f3 = i4 == 0 && i3 == 0 ? 6.0F : 1.0F / (1.0F + 0.35F * (i4 * i4 + i3 * i3));
                  f2 += f3;
                  if (this.surfaceHeights[i6 * s + i5] <= arg.y + 0.6) {
                     f += f3;
                  }
               }
            }
         }

         return f2 <= 0.0F ? 1.0F : f / f2;
      }
   }

   private void writeFootprints(Std140Builder std140Builder, List<FootprintRecord> list, Vec3 arg, long l) {
      float f = 0.0F;
      float f2 = 0.0F;
      float f3 = 0.0F;

      for (FootprintRecord saw2 : list) {
         f += (float)(saw2.sax - arg.x);
         f2 += (float)(saw2.say - arg.y);
         f3 += (float)(saw2.saz - arg.z);
      }

      int i = Math.max(1, list.size());
      f /= i;
      f2 /= i;
      f3 /= i;
      float f7 = 0.0F;

      for (FootprintRecord saw3 : list) {
         float f4 = (float)(saw3.sax - arg.x) - f;
         float f5 = (float)(saw3.say - arg.y) - f2;
         float f6 = (float)(saw3.saz - arg.z) - f3;
         f7 = Math.max(f7, (float)Math.sqrt(f4 * f4 + f5 * f5 + f6 * f6));
      }

      std140Builder.putVec4(f, f2, f3, list.isEmpty() ? 0.0F : f7 + 2.5F);

      for (int i2 = 0; i2 < 32; i2++) {
         if (i2 < list.size()) {
            FootprintRecord saw4 = (FootprintRecord)list.get(list.size() - 1 - i2);
            std140Builder.putVec4(
               (float)(saw4.sax - arg.x), (float)(saw4.say - arg.y), (float)(saw4.saz - arg.z), (float)(l - saw4.sbd) / 1.0E9F
            );
         } else {
            std140Builder.putVec4(0.0F, -1000.0F, 0.0F, 1000.0F);
         }
      }

      for (int i3 = 0; i3 < 32; i3++) {
         if (i3 < list.size()) {
            FootprintRecord saw5 = (FootprintRecord)list.get(list.size() - 1 - i3);
            std140Builder.putVec4(saw5.sba, saw5.sbb, saw5.sbc, saw5.sbe);
         } else {
            std140Builder.putVec4(0.0F, 1.0F, 1.0F, 0.0F);
         }
      }
   }

   private void sampleHeights(ClientLevel arg, int i, int j) {
      short s = 128;
      int i2 = arg.getMinY();
      boolean flag = false;

      for (int i3 = 0; i3 < s; i3++) {
         for (int i4 = 0; i4 < s; i4++) {
            int i5 = arg.getHeight(Types.MOTION_BLOCKING, i + i4, j + i3);
            if (i5 <= i2 && !flag) {
               flag = !arg.getChunkSource().hasChunk(i + i4 >> 4, j + i3 >> 4);
            }

            BlockState state = arg.getBlockState(this.scratchPos.set(i + i4, i5 - 1, j + i3));

            for (int i6 = 0; i6 < 96 && i5 > i2 && !isSolidSurface(state); i6++) {
               i5--;
               state = arg.getBlockState(this.scratchPos.set(i + i4, i5 - 1, j + i3));
            }

            boolean flag3 = !state.getFluidState().isEmpty();
            if (!flag3 && isLowSurface(arg, state, this.scratchPos)) {
               i5--;
            }

            int i7 = Math.max(0, Math.min(65535, i5 + 64));
            boolean flag2 = state.is(BlockTags.LEAVES);
            int i8 = arg.getBrightness(LightLayer.BLOCK, this.scratchPos.set(i + i4, i5, j + i3)) * 17;
            int i9 = 0;

            while (i9 < 15 && isVegetation(arg.getBlockState(this.scratchPos.set(i + i4, i5 + i9, j + i3)))) {
               i9++;
            }

            this.heightmapData[i3 * s + i4] = i8 << 24 | (i7 & 0xFF) << 16 | (i7 >> 8 & 0xFF) << 8 | (flag3 ? 128 : 0) | (flag2 ? 64 : 0) | i9;
            this.surfaceHeights[i3 * s + i4] = i5;
         }
      }

      WeatherRenderer.uploadHeights(this.heightmapData);
      this.heightOriginX = i;
      this.heightOriginZ = j;
      this.ticksSinceSample = flag ? 32 : 0;
      this.heightmapReady = true;
   }

   private static boolean isSolidSurface(BlockState arg) {
      return !arg.getFluidState().isEmpty() ? true : arg.blocksMotion() && arg.getRenderShape() != RenderShape.INVISIBLE;
   }

   private static boolean isLowSurface(ClientLevel arg, BlockState arg2, BlockPos arg3) {
      if (arg2.is(BlockTags.LEAVES)) {
         return false;
      } else {
         try {
            VoxelShape voxelShape = arg2.getCollisionShape(arg, arg3);
            return !voxelShape.isEmpty() && voxelShape.max(Axis.Y) <= 0.55;
         } catch (Throwable throwable) {
            return false;
         }
      }
   }

   private static boolean isVegetation(BlockState arg) {
      Block block = arg.getBlock();
      return block instanceof VegetationBlock || block instanceof SugarCaneBlock;
   }

   private static float floorMod(double d, double e) {
      double d2 = d % e;
      return (float)(d2 < 0.0 ? d2 + e : d2);
   }

   private static float clamp(float f, float g, float h) {
      return Math.max(g, Math.min(h, f));
   }

   private static float smoothstep(float f, float g, float h) {
      float f2 = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
      return f2 * f2 * (3.0F - 2.0F * f2);
   }
}
