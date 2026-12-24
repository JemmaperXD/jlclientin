package jldlc.modules.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.FriendList;
import jldlc.internal.TargetEspPalette;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

public class TargetESP extends Module {
   private static TargetESP instance;
   public final EnumSetting mode = this.add(new EnumSetting("Mode", "Ghosts", "Ghosts", "Sparkles", "Ring", "Comets", "Lightning"));
   public final ThemeSetting color = this.add(new ThemeSetting("Color", "Theme"));
   public final ThemeSetting hitColor = this.add(new ThemeSetting("Hit color", "Crimson"));
   public final NumberSetting size = this.add(new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05).percent());
   public final NumberSetting speed = this.add(new NumberSetting("Speed", 1.0, 0.4, 2.0, 0.1).unit("x"));
   public final NumberSetting brightness = this.add(new NumberSetting("Brightness", 0.8, 0.3, 1.0, 0.05).percent());
   public final BoolSetting mobs = this.add(new BoolSetting("Mobs", false));
   private static final long TARGET_MEMORY_MS = 3500L;
   private static final double RANGE = 48.0;
   private static final float TAU = (float) (Math.PI * 2);
   private static LivingEntity lastTarget;
   private static long lastAttackTime;
   private static LivingEntity target;
   private static final SmoothDamp fadeDamp = new SmoothDamp(7.0F);
   private static final SmoothDamp hitDamp = new SmoothDamp(3.2F);
   private static int lastHurtTime;
   private static float animTime;
   private static long lastFrame = -1L;
   private static final float[] rvi = new float[2];
   private static final float[] rvj = new float[2];
   private static final float[] rvk = new float[2];
   private static final float[] rvl = new float[2];
   private static final Random random = new Random();
   private static final int SPARKLE_COUNT = 60;
   private static final float[][] sparkles = new float[60][7];
   private static final int BOLT_COUNT = 4;
   private static final int BOLT_SEGMENTS = 11;
   private static final int SPARK_COUNT = 4;
   private static final int SPARK_POINTS = 4;
   private static final double[][] bolts = new double[4][33];
   private static final double[][] sparks = new double[4][12];
   private static float boltTimer;
   private static long renderNanos;
   private static int renderCount;

   public TargetESP() {
      super("TargetESP", "An effect on your current target", Category.RENDER);
      instance = this;
      seedSparkles();
   }

   public static void onAttack(Entity arg) {
      if (arg instanceof LivingEntity living) {
         lastTarget = living;
         lastAttackTime = System.currentTimeMillis();
      }
   }

   private boolean isValidTarget(Minecraft arg, Entity arg2) {
      if (!(
         arg2 instanceof LivingEntity living
            && arg2 != arg.player
            && living.isAlive()
            && !arg2.isRemoved()
            && !(arg2 instanceof ArmorStand)
            && arg.level.getEntity(arg2.getId()) == arg2
            && !arg2.isSpectator()
      )) {
         return false;
      } else if (!(arg2 instanceof Player) && !this.mobs.get()) {
         return false;
      } else {
         return arg2 instanceof Player && FriendList.isFriend(arg2) ? false : arg.player.distanceToSqr(arg2) < 2304.0;
      }
   }

   private LivingEntity findTarget(Minecraft arg) {
      if (lastTarget != null && System.currentTimeMillis() - lastAttackTime < 3500L && this.isValidTarget(arg, lastTarget)) {
         return lastTarget;
      } else {
         Entity entity = arg.crosshairPickEntity;
         return entity != null && this.isValidTarget(arg, entity) ? (LivingEntity)entity : null;
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      TargetESP targetESP = instance;
      Minecraft client = Minecraft.getInstance();
      if (targetESP != null && client.level != null && client.player != null) {
         if (!targetESP.isEnabled()) {
            target = null;
            fadeDamp.set(0.0F);
         } else if (!client.options.hideGui && !(client.screen instanceof ClickGuiScreen)) {
            FrameClock.observe(arg);
            if (FrameClock.frame() != lastFrame) {
               lastFrame = FrameClock.frame();
               float f = FrameClock.delta();
               LivingEntity living = targetESP.findTarget(client);
               if (living != null && living != target) {
                  target = living;
                  fadeDamp.set(0.0F);
                  hitDamp.set(0.0F);
                  lastHurtTime = living.hurtTime;
                  boltTimer = 0.0F;
               }

               LivingEntity living2 = target;
               if (living2 != null) {
                  float f2 = fadeDamp.step(living != null && targetESP.isValidTarget(client, living2), f);
                  if (f2 <= 0.004F) {
                     if (living == null) {
                        target = null;
                     }
                  } else {
                     boolean flag = living2.hurtTime > lastHurtTime;
                     if (flag) {
                        hitDamp.set(1.0F);
                        boltTimer = 0.0F;
                     }

                     lastHurtTime = living2.hurtTime;
                     hitDamp.step(0.0F, f);
                     float f3 = (float)targetESP.speed.get();
                     animTime += f * f3;

                     CameraProjection usn2;
                     try {
                        usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
                     } catch (Throwable throwable) {
                        return;
                     }

                     Vec3 vec = living2.getPosition(arg2.getGameTimeDeltaPartialTick(true));
                     TargetEspPalette rus2 = new TargetEspPalette(targetESP, EasingFunctions.outCubic(f2), EasingFunctions.outCubic(hitDamp.get()));
                     Draw2D.beginFrame();
                     Draw2D.pushAlpha(rus2.vis * (float)targetESP.brightness.get());
                     long l = System.nanoTime();
                     Draw2D.beginBatch();

                     try {
                        String text = targetESP.mode.get();
                        switch (text) {
                           case "Sparkles":
                              renderSparkles(arg, usn2, living2, vec, rus2, f * f3);
                              break;
                           case "Ring":
                              renderRing(arg, usn2, living2, vec, rus2);
                              break;
                           case "Comets":
                              renderComets(arg, usn2, living2, vec, rus2);
                              break;
                           case "Lightning":
                              renderLightning(arg, usn2, living2, vec, rus2, f * f3);
                              break;
                           default:
                              renderGhosts(arg, usn2, living2, vec, rus2);
                        }
                     } finally {
                        Draw2D.endBatch();
                        Draw2D.additive(false);
                        Draw2D.popAlpha();
                        renderNanos = renderNanos + (System.nanoTime() - l);
                        renderCount++;
                     }
                  }
               }
            }
         }
      }
   }

   public static double cpuMicros() {
      double d = renderCount == 0 ? 0.0 : renderNanos / 1000.0 / renderCount;
      renderNanos = 0L;
      renderCount = 0;
      return d;
   }

   private static void drawGlow(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, int i) {
      if (gpuTextureView != null) {
         Draw2D.sprite(arg, gpuTextureView, f, g, h, i);
      } else {
         float f2 = h * 0.18F;
         Draw2D.shadow(arg, f - f2, g - f2, f2 * 2.0F, f2 * 2.0F, f2, h * 0.3F, i);
      }
   }

   private static float wave(float f) {
      return 0.5F - 0.5F * (float)Math.cos(f);
   }

   private static void renderGhosts(GuiGraphics arg, CameraProjection arg2, LivingEntity arg3, Vec3 arg4, TargetEspPalette arg5) {
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      float f = arg3.getBbHeight();
      double d = (arg3.getBbWidth() * 0.55 + 0.35) * arg5.size;
      double d2 = arg4.y + f * 0.5;
      float f2 = arg2.depth(arg4.x, d2, arg4.z);
      float f3 = arg2.unitsPerBlock(arg4.x, d2, arg4.z);
      if (!(f3 <= 0.0F)) {
         Draw2D.additive(true);
         byte b = 3;
         byte b2 = 22;

         for (int i = 0; i < b; i++) {
            float f4 = (float) (Math.PI * 2) * i / b;

            for (int i2 = b2 - 1; i2 >= 0; i2--) {
               float f5 = animTime * 2.3F - i2 * 0.055F;
               float f6 = f5 + f4;
               double d3 = arg4.x + Math.cos(f6) * d;
               double d4 = arg4.z + Math.sin(f6) * d;
               double d5 = d2 + Math.sin(f5 * 1.25F + f4 * 1.7F) * f * 0.36;
               if (arg2.project(d3, d5, d4, rvi)) {
                  float f7 = 1.0F - (float)i2 / b2;
                  boolean flag = arg2.depth(d3, d5, d4) < f2;
                  float f8 = Math.min(40.0F, f3 * 0.3F * arg5.size * (0.25F + 0.75F * f7));
                  float f9 = (float)Math.pow(f7, 1.5) * (flag ? 1.0F : 0.5F);
                  drawGlow(arg, gpuTextureView, rvi[0], rvi[1], f8, Colors.withAlpha(arg5.at((float)i2 / b2), Math.round(165.0F * f9)));
                  if (i2 == 0) {
                     drawGlow(arg, gpuTextureView, rvi[0], rvi[1], f8 * 0.34F, Colors.withAlpha(arg5.core(0.55F), Math.round(200.0F * (flag ? 1.0F : 0.55F))));
                  }
               }
            }
         }

         Draw2D.additive(false);
      }
   }

   private static void seedSparkles() {
      Random random = new Random(23057L);

      for (float[] fs : sparkles) {
         fs[0] = random.nextFloat() * (float) (Math.PI * 2);
         fs[1] = 0.55F + random.nextFloat() * 0.45F;
         fs[2] = random.nextFloat();
         fs[3] = 0.08F + random.nextFloat() * 0.14F;
         fs[4] = random.nextFloat() * (float) (Math.PI * 2);
         fs[5] = 2.2F + random.nextFloat() * 3.5F;
         fs[6] = 0.55F + random.nextFloat() * 0.45F;
      }
   }

   private static void renderSparkles(GuiGraphics arg, CameraProjection arg2, LivingEntity arg3, Vec3 arg4, TargetEspPalette arg5, float f) {
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      float f2 = arg3.getBbHeight();
      double d = (arg3.getBbWidth() * 0.6 + 0.3) * arg5.size;
      float f3 = arg2.depth(arg4.x, arg4.y + f2 * 0.5, arg4.z);
      float f4 = arg2.unitsPerBlock(arg4.x, arg4.y + f2 * 0.5, arg4.z);
      if (!(f4 <= 0.0F)) {
         float f5 = Math.min(12.0F, Math.max(3.0F, f4 * 0.1F)) * arg5.size;
         Draw2D.additive(true);

         for (float[] fs : sparkles) {
            fs[2] += fs[3] * f * (1.0F + arg5.hit * 2.0F);
            fs[0] += f * 0.35F;
            if (fs[2] > 1.0F) {
               fs[2]--;
               fs[0] = random.nextFloat() * (float) (Math.PI * 2);
            }

            double d2 = d * fs[1];
            double d3 = arg4.x + Math.cos(fs[0]) * d2;
            double d4 = arg4.z + Math.sin(fs[0]) * d2;
            double d5 = arg4.y + (fs[2] * 1.1 - 0.05) * f2;
            if (arg2.project(d3, d5, d4, rvi)) {
               float f6 = Math.min(1.0F, Math.min(fs[2] / 0.15F, (1.0F - fs[2]) / 0.2F));
               float f7 = 0.5F + 0.5F * (float)Math.sin(animTime * fs[5] + fs[4]);
               f7 *= f7;
               boolean flag = arg2.depth(d3, d5, d4) < f3;
               float f8 = f6 * (0.25F + 0.75F * f7) * (flag ? 1.0F : 0.45F);
               if (!(f8 <= 0.02F)) {
                  float f9 = f5 * fs[6];
                  drawGlow(arg, gpuTextureView, rvi[0], rvi[1], f9 * 3.6F, Colors.withAlpha(arg5.at(fs[6]), Math.round(80.0F * f8)));
                  drawGlow(arg, gpuTextureView, rvi[0], rvi[1], f9 * 1.3F, Colors.withAlpha(arg5.core(0.75F), Math.round(255.0F * f8)));
               }
            }
         }

         Draw2D.additive(false);
      }
   }

   private static void renderRing(GuiGraphics arg, CameraProjection arg2, LivingEntity arg3, Vec3 arg4, TargetEspPalette arg5) {
      float f = arg3.getBbHeight();
      double d = (arg3.getBbWidth() * 0.5 + 0.2) * arg5.size;
      float f2 = animTime * 1.6F;
      double d2 = arg4.y + 0.05 + wave(f2) * (f - 0.1);
      boolean flag = Math.sin(f2) > 0.0;
      double d3 = 0.04 * arg5.size;
      double d4 = 0.2 * arg5.size * Math.min(1.0, Math.abs(Math.sin(f2)) * 1.6 + 0.25);
      drawRingWalls(arg, arg2, arg4.x, d2, arg4.z, d, flag ? d4 : d3 * 1.4, flag ? d3 * 1.4 : d4, arg5, 1.0F, 44);
      drawRingLine(arg, arg2, arg4.x, d2, arg4.z, d, 44, arg5, 0.9F);
   }

   private static void drawRingWalls(GuiGraphics arg, CameraProjection arg2, double d, double e, double f, double g, double h, double i, TargetEspPalette arg3, float j, int k) {
      float f2 = arg2.depth(d, e, f);
      Draw2D.additive(true);

      for (int i2 = 0; i2 < k; i2++) {
         double d2 = (float) (Math.PI * 2) * i2 / k;
         double d3 = (float) (Math.PI * 2) * (i2 + 1) / k;
         double d4 = Math.cos(d2) * g;
         double d5 = Math.sin(d2) * g;
         double d6 = Math.cos(d3) * g;
         double d7 = Math.sin(d3) * g;
         double d8 = (d2 + d3) * 0.5;
         boolean flag = arg2.depth(d + Math.cos(d8) * g, e, f + Math.sin(d8) * g) < f2;
         float f3 = j * (flag ? 1.0F : 0.35F);
         int i3 = arg3.at(0.5F + 0.5F * (float)Math.sin(d8 + animTime));
         int i4 = Colors.withAlpha(Colors.lerp(i3, -1, 0.35F), Math.round(120.0F * f3));
         int i5 = Colors.withAlpha(i3, 0);
         if (arg2.project(d + d4, e, f + d5, rvi) && arg2.project(d + d6, e, f + d7, rvj)) {
            if (arg2.project(d + d6, e - h, f + d7, rvk) && arg2.project(d + d4, e - h, f + d5, rvl)) {
               Draw2D.quad(arg, rvi[0], rvi[1], i4, rvj[0], rvj[1], i4, rvk[0], rvk[1], i5, rvl[0], rvl[1], i5);
            }

            if (arg2.project(d + d6, e + i, f + d7, rvk) && arg2.project(d + d4, e + i, f + d5, rvl)) {
               Draw2D.quad(arg, rvi[0], rvi[1], i4, rvj[0], rvj[1], i4, rvk[0], rvk[1], i5, rvl[0], rvl[1], i5);
            }
         }
      }

      Draw2D.additive(false);
   }

   private static void drawRingLine(GuiGraphics arg, CameraProjection arg2, double d, double e, double f, double g, int i, TargetEspPalette arg3, float h) {
      float f2 = arg2.depth(d, e, f);
      float f3 = arg2.unitsPerBlock(d, e, f);
      float f4 = Math.max(0.7F, Math.min(1.8F, f3 * 0.014F));
      boolean flag = arg2.project(d + g, e, f, rvi);

      for (int i2 = 1; i2 <= i; i2++) {
         double d2 = (float) (Math.PI * 2) * i2 / i;
         boolean flag2 = arg2.project(d + Math.cos(d2) * g, e, f + Math.sin(d2) * g, rvj);
         if (flag && flag2) {
            double d3 = d2 - Math.PI / i;
            boolean flag3 = arg2.depth(d + Math.cos(d3) * g, e, f + Math.sin(d3) * g) < f2;
            Draw2D.line(arg, rvi[0], rvi[1], rvj[0], rvj[1], f4, Colors.withAlpha(arg3.core(0.6F), Math.round(235.0F * h * (flag3 ? 1.0F : 0.3F))));
         }

         rvi[0] = rvj[0];
         rvi[1] = rvj[1];
         flag = flag2;
      }
   }

   private static void renderComets(GuiGraphics arg, CameraProjection arg2, LivingEntity arg3, Vec3 arg4, TargetEspPalette arg5) {
      float f = arg3.getBbHeight();
      double d = (arg3.getBbWidth() * 0.5 + 0.28) * arg5.size;
      float f2 = arg2.depth(arg4.x, arg4.y + f * 0.5, arg4.z);
      float f3 = arg2.unitsPerBlock(arg4.x, arg4.y + f * 0.5, arg4.z);
      if (!(f3 <= 0.0F)) {
         GpuTextureView gpuTextureView = GlowSpriteCache.view();
         byte b = 18;
         double d2 = 0.12 * arg5.size;
         Draw2D.additive(true);

         for (int i = 0; i < 2; i++) {
            float f4 = i * (float) Math.PI;

            for (int i2 = b - 1; i2 > 0; i2--) {
               float f5 = animTime * 3.1F - i2 * 0.075F;
               float f6 = animTime * 3.1F - (i2 - 1) * 0.075F;
               double d3 = f5 + f4;
               double d5 = f6 + f4;
               double d7 = arg4.y + 0.1 + wave(f5 * 0.42F + f4) * (f - 0.2);
               double d8 = arg4.y + 0.1 + wave(f6 * 0.42F + f4) * (f - 0.2);
               double d9 = arg4.x + Math.cos(d3) * d;
               double d10 = arg4.z + Math.sin(d3) * d;
               double d11 = arg4.x + Math.cos(d5) * d;
               double d12 = arg4.z + Math.sin(d5) * d;
               float f7 = 1.0F - (float)i2 / b;
               float f8 = 1.0F - (float)(i2 - 1) / b;
               double d13 = d2 * f7;
               double d14 = d2 * f8;
               boolean flag2 = arg2.depth(d11, d8, d12) < f2;
               float f9 = flag2 ? 1.0F : 0.4F;
               int i3 = Colors.withAlpha(arg5.core(0.5F * f7), Math.round(230.0F * f7 * f9));
               int i4 = Colors.withAlpha(arg5.core(0.5F * f8), Math.round(230.0F * f8 * f9));
               if (arg2.project(d9, d7 + d13, d10, rvi)
                  && arg2.project(d11, d8 + d14, d12, rvj)
                  && arg2.project(d11, d8 - d14, d12, rvk)
                  && arg2.project(d9, d7 - d13, d10, rvl)) {
                  Draw2D.quad(arg, rvi[0], rvi[1], i3, rvj[0], rvj[1], i4, rvk[0], rvk[1], i4, rvl[0], rvl[1], i3);
               }
            }

            double d15 = animTime * 3.1F + f4;
            double d16 = arg4.x + Math.cos(d15) * d;
            double d4 = arg4.z + Math.sin(d15) * d;
            double d6 = arg4.y + 0.1 + wave(animTime * 3.1F * 0.42F + f4) * (f - 0.2);
            if (arg2.project(d16, d6, d4, rvi)) {
               boolean flag = arg2.depth(d16, d6, d4) < f2;
               float f10 = Math.min(44.0F, f3 * 0.45F * arg5.size);
               drawGlow(arg, gpuTextureView, rvi[0], rvi[1], f10, Colors.withAlpha(arg5.at(0.3F), Math.round(120.0F * (flag ? 1.0F : 0.4F))));
               drawGlow(arg, gpuTextureView, rvi[0], rvi[1], f10 * 0.32F, Colors.withAlpha(arg5.core(0.8F), Math.round(230.0F * (flag ? 1.0F : 0.4F))));
            }
         }

         Draw2D.additive(false);
      }
   }

   private static void renderLightning(GuiGraphics arg, CameraProjection arg2, LivingEntity arg3, Vec3 arg4, TargetEspPalette arg5, float f) {
      float f2 = arg3.getBbHeight();
      float f3 = arg2.unitsPerBlock(arg4.x, arg4.y + f2 * 0.5, arg4.z);
      if (!(f3 <= 0.0F)) {
         double d = (arg3.getBbWidth() * 0.5 + 0.16) * arg5.size;
         double d2 = arg4.y + 0.1 + wave(animTime * 1.3F) * (f2 - 0.2);
         boltTimer -= f;
         if (boltTimer <= 0.0F) {
            boltTimer = 0.07F;
            regenerateBolts(d, arg5.size, arg5.hit);
         }

         float f4 = Math.max(0.9F, Math.min(2.4F, f3 * 0.022F));
         float f5 = Math.min(8.0F, f3 * 0.09F);
         float f6 = arg2.depth(arg4.x, d2, arg4.z);
         float f7 = 0.75F + 0.25F * (float)Math.sin(animTime * 40.0F);

         for (int i = 0; i < 4; i++) {
            drawBolt(
               arg,
               arg2,
               arg4.x,
               d2,
               arg4.z,
               bolts[i],
               11,
               f4,
               f5,
               arg5.at(i / 3.0F),
               f7 * (0.85F + 0.15F * arg5.hit),
               f6
            );
         }

         for (int i2 = 0; i2 < 4; i2++) {
            drawBolt(arg, arg2, arg4.x, d2, arg4.z, sparks[i2], 4, f4 * 0.7F, f5 * 0.7F, arg5.toColor, f7 * 0.7F, f6);
         }
      }
   }

   private static void drawBolt(GuiGraphics arg, CameraProjection arg2, double d, double e, double f, double[] ds, int i, float g, float h, int j, float k, float l) {
      Draw2D.additive(true);
      boolean flag = arg2.project(d + ds[0], e + ds[1], f + ds[2], rvi);

      for (int i2 = 1; i2 < i; i2++) {
         double d2 = d + ds[i2 * 3];
         double d3 = e + ds[i2 * 3 + 1];
         double d4 = f + ds[i2 * 3 + 2];
         boolean flag2 = arg2.project(d2, d3, d4, rvj);
         if (flag && flag2) {
            float f2 = k * (arg2.depth(d2, d3, d4) < l ? 1.0F : 0.35F);
            Draw2D.softLine(arg, rvi[0], rvi[1], rvj[0], rvj[1], h * 0.5F, h, Colors.withAlpha(j, Math.round(95.0F * f2)));
            Draw2D.line(arg, rvi[0], rvi[1], rvj[0], rvj[1], g, Colors.withAlpha(Colors.lerp(j, -1, 0.7F), Math.round(245.0F * f2)));
         }

         rvi[0] = rvj[0];
         rvi[1] = rvj[1];
         flag = flag2;
      }

      Draw2D.additive(false);
   }

   private static void regenerateBolts(double d, float f, float g) {
      double d2 = (0.07 + 0.05 * g) * f;

      for (int i = 0; i < 4; i++) {
         double[] ds = bolts[i];
         double d3 = (float) (Math.PI * 2) * i / 4.0F + random.nextDouble() * 1.4;
         double d5 = 1.8 + random.nextDouble() * 1.3;

         for (int i2 = 0; i2 < 11; i2++) {
            double d7 = i2 / 10.0;
            double d8 = d3 + d5 * d7;
            double d9 = d + (random.nextDouble() - 0.4) * d2 * 1.4;
            ds[i2 * 3] = Math.cos(d8) * d9;
            ds[i2 * 3 + 1] = (random.nextDouble() - 0.5) * d2 * 2.6;
            ds[i2 * 3 + 2] = Math.sin(d8) * d9;
         }
      }

      for (int i4 = 0; i4 < 4; i4++) {
         double[] ds3 = bolts[random.nextInt(4)];
         int i5 = 1 + random.nextInt(9);
         double d4 = ds3[i5 * 3];
         double d6 = ds3[i5 * 3 + 1];
         double d12 = ds3[i5 * 3 + 2];
         double d13 = random.nextBoolean() ? 1.0 : -1.0;
         double d14 = 1.0 + 0.15 * f;
         double[] ds2 = sparks[i4];

         for (int i3 = 0; i3 < 4; i3++) {
            double d10 = i3 / 3.0;
            double d11 = 1.0 + (d14 - 1.0) * d10;
            ds2[i3 * 3] = d4 * d11 + (random.nextDouble() - 0.5) * d2 * d10;
            ds2[i3 * 3 + 1] = d6 + d13 * d10 * (0.18 + random.nextDouble() * 0.12) * f;
            ds2[i3 * 3 + 2] = d12 * d11 + (random.nextDouble() - 0.5) * d2 * d10;
         }
      }
   }
}
