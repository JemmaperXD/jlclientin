package jldlc.modules.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.MusicTrack;
import jldlc.internal.NowPlaying;
import jldlc.internal.LyricLine;
import jldlc.internal.LyricParser;
import jldlc.internal.LyricsProvider;
import jldlc.internal.TextStyle;
import jldlc.internal.LyricLineRenderer;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.HudManager;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public class Lyrics extends Module {
   private static Lyrics INSTANCE;
   private final EnumSetting anchorSetting = this.add(new EnumSetting("Anchor", "World", "World", "Screen") {
      @Override
      public void set(String string) {
         super.set("Follow view".equalsIgnoreCase(string) ? "Screen" : string);
      }
   });
   private final NumberSetting distanceSetting = this.add(new NumberSetting("Distance", 5.5, 2.5, 12.0, 0.5).suffix("blocks"));
   private final NumberSetting sizeSetting = this.add(new NumberSetting("Size", 1.0, 0.5, 2.0, 0.05).percent());
   private final NumberSetting spreadSetting = this.add(new NumberSetting("Spread", 0.6, 0.0, 1.0, 0.05).percent());
   private final BoolSetting coverColorSetting = this.add(new BoolSetting("Cover color", true));
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Theme"));
   private final NumberSetting glowSetting = this.add(new NumberSetting("Glow", 0.6, 0.0, 1.0, 0.05).percent());
   private final BoolSetting shadowSetting = this.add(new BoolSetting("Shadow", true));
   private final BoolSetting particlesSetting = this.add(new BoolSetting("Particles", true));
   private final BoolSetting songTitleSetting = this.add(new BoolSetting("Song title", true));
   private final BoolSetting throughWallsSetting = this.add(new BoolSetting("Through walls", false));
   private final NumberSetting syncOffsetSetting = this.add(new NumberSetting("Sync offset", 0.0, -2000.0, 2000.0, 50.0).suffix("ms"));
   private static final float TEXT_SCALE = 0.3F;
   private static final long REWIND_GUARD_MS = 1500L;
   private static final float TITLE_MAX_AGE = 5.5F;
   private static final float TITLE_MIN_AGE = 2.0F;
   private final List<LyricLineRenderer> lines = new ArrayList<>();
   private final Random random = new Random();
   private final float[] scratchPoint = new float[2];
   private boolean lastScreenMode;
   private String trackKey;
   private LyricParser lyrics;
   private int lineIndex = -1;
   private LyricLineRenderer currentLine;
   private LyricLineRenderer titleCard;
   private float dimScale = 1.0F;
   private long lastFrame = -1L;

   public Lyrics() {
      super(
         "Lyrics",
         "The words of the song you are listening to appear in the world in front of you or right on your screen",
         Category.RENDER
      );
      INSTANCE = this;
      this.colorSetting.visibleWhen(() -> !this.coverColorSetting.get());
      this.distanceSetting.visibleWhen(() -> !this.anchorSetting.is("Screen"));
      this.spreadSetting.visibleWhen(() -> !this.anchorSetting.is("Screen"));
      this.throughWallsSetting.visibleWhen(() -> !this.anchorSetting.is("Screen"));
   }

   public static boolean wantsMusic() {
      Lyrics lyrics = INSTANCE;
      return lyrics != null && lyrics.isEnabled();
   }

   @Override
   protected void onEnable() {
      this.reset();
   }

   @Override
   protected void onDisable() {
      this.reset();
   }

   private void reset() {
      this.lines.clear();
      this.lastScreenMode = false;
      this.trackKey = null;
      this.lyrics = null;
      this.lineIndex = -1;
      this.currentLine = null;
      this.titleCard = null;
      this.dimScale = 1.0F;
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Lyrics lyrics = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (lyrics != null
         && lyrics.isEnabled()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != lyrics.lastFrame) {
            lyrics.lastFrame = FrameClock.frame();
            CameraProjection usn2 = null;
            if (!lyrics.anchorSetting.is("Screen")) {
               try {
                  usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
               } catch (Throwable throwable) {
                  return;
               }
            }

            Draw2D.beginFrame();
            FontFace.setRenderScale(1.0F);
            lyrics.update(arg, usn2, Math.min(0.1F, FrameClock.delta()));
         }
      }
   }

   private void update(GuiGraphics arg, CameraProjection arg2, float f) {
      MusicTrack jgd2 = NowPlaying.track();
      String text = jgd2 == null ? null : jgd2.title() + '\u0001' + jgd2.artist();
      if (!Objects.equals(text, this.trackKey)) {
         this.trackKey = text;
         this.lyrics = null;
         this.lineIndex = -1;
         this.currentLine = null;

         for (LyricLineRenderer snp2 : this.lines) {
            snp2.dissolve();
         }

         this.titleCard = null;
         if (jgd2 != null && this.songTitleSetting.get()) {
            LyricLineRenderer snp4 = LyricLineRenderer.card(jgd2.title(), jgd2.artist(), this.random);
            if (!snp4.isEmpty()) {
               this.placeLine(snp4);
               this.lines.add(snp4);
               this.titleCard = snp4;
            }
         }
      }

      long l = 0L;
      if (jgd2 != null) {
         l = jgd2.position() + (long)this.syncOffsetSetting.get();
         if (this.lyrics == null) {
            this.lyrics = LyricsProvider.lyricsFor(jgd2);
         }

         if (this.lyrics != null && !this.lyrics.isEmpty()) {
            this.syncLine(l);
         }
      }

      if (this.titleCard != null && (this.titleCard.age > 5.5F || !this.songTitleSetting.get())) {
         this.titleCard.dissolve();
         this.titleCard = null;
      }

      this.dimScale = this.dimScale + ((jgd2 != null && !jgd2.playing() ? 0.45F : 1.0F) - this.dimScale) * Math.min(1.0F, f * 4.0F);
      boolean screen = this.anchorSetting.is("Screen");
      if (screen != this.lastScreenMode) {
         this.lastScreenMode = screen;
         for (LyricLineRenderer snp3 : this.lines) {
            snp3.screenPlaced = false;
         }
      }

      Vec3 vec = arg2 == null ? null : arg2.camera();
      float f2 = Math.min(1.0F, f * 6.0F);

      for (int i = this.lines.size() - 1; i >= 0; i--) {
         LyricLineRenderer snp3 = this.lines.get(i);
         snp3.update(f, l);
         if (snp3.finished()) {
            this.lines.remove(i);
         } else if (screen) {
            snp3.hidden = snp3.hidden + (0.0F - snp3.hidden) * f2;
         } else {
            snp3.y += f * 0.03;
            boolean flag2 = !this.throughWallsSetting.get() && this.isOccluded(vec, snp3);
            snp3.hidden = snp3.hidden + ((flag2 ? 1.0F : 0.0F) - snp3.hidden) * f2;
         }
      }

      if (!this.lines.isEmpty()) {
         if (screen) {
            this.drawScreenLines(arg, f);
         } else {
            this.drawLines(arg, arg2);
         }
      }
   }

   private void syncLine(long l) {
      List list = this.lyrics.lines();
      int i = this.lyrics.indexAt(l);
      if (this.lineIndex >= 0 && i < this.lineIndex && l > ((LyricLine)list.get(this.lineIndex)).start() - 1500L) {
         i = this.lineIndex;
      }

      if (i != this.lineIndex) {
         if (this.currentLine != null) {
            this.currentLine.dissolve();
            this.currentLine = null;
         }

         this.lineIndex = i;
         if (i >= 0) {
            LyricLine skx2 = (LyricLine)list.get(i);
            if (!skx2.blank() && l < skx2.end()) {
               LyricLineRenderer snp2 = LyricLineRenderer.line(i, skx2, this.random);
               if (!snp2.isEmpty()) {
                  if (this.titleCard != null && this.titleCard.age >= 2.0F) {
                     this.titleCard.dissolve();
                     this.titleCard = null;
                  }

                  this.placeLine(snp2);
                  this.lines.add(snp2);
                  this.currentLine = snp2;
               }
            }
         }
      }

      if (this.currentLine != null && l > this.currentLine.holdUntil) {
         this.currentLine.dissolve();
         this.currentLine = null;
      }
   }

   private void drawLines(GuiGraphics arg, CameraProjection arg2) {
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      int[] is = this.textColors();
      TextStyle sng2 = new TextStyle(is[0], is[1], (float)this.glowSetting.get(), this.shadowSetting.get(), this.particlesSetting.get(), this.dimScale);
      this.lines.sort((arg2x, arg3) -> Double.compare(arg2.distance(arg3.x, arg3.y, arg3.z), arg2.distance(arg2x.x, arg2x.y, arg2x.z)));
      float f = (float)this.sizeSetting.get() * 0.3F;
      float f2 = arg2.height() * 0.16F;
      Draw2D.beginBatch();

      try {
         for (LyricLineRenderer snp2 : this.lines) {
            if (arg2.project(snp2.x, snp2.y, snp2.z, this.scratchPoint)) {
               float f3 = arg2.unitsPerBlock(snp2.x, snp2.y, snp2.z) * f;
               if (!(f3 < 2.5F)) {
                  snp2.draw(arg, this.scratchPoint[0], this.scratchPoint[1], Math.min(f2, f3), sng2, gpuTextureView);
               }
            }
         }
      } finally {
         Draw2D.additive(false);
         Draw2D.endBatch();
      }
   }

   private void drawScreenLines(GuiGraphics arg, float f) {
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      int[] is = this.textColors();
      TextStyle style = new TextStyle(
         is[0], is[1], (float)this.glowSetting.get(), this.shadowSetting.get(), this.particlesSetting.get(), this.dimScale
      );
      float scale = Math.max(11.0F, arg.guiHeight() * 0.034F * (float)this.sizeSetting.get());
      float margin = Math.max(4.0F, scale * 0.35F);
      float width = arg.guiWidth();
      float height = arg.guiHeight();
      float inset = Math.max(margin, Math.min(width, height) * 0.05F);
      float[] container = HudManager.screenContainerBounds(width, height);

      for (LyricLineRenderer line : this.lines) {
         float halfWidth = line.width() * scale * 0.5F;
         float halfHeight = line.height() * scale * 0.5F;
         float minX = inset + halfWidth;
         float maxX = width - inset - halfWidth;
         float minY = inset + halfHeight;
         float maxY = height - inset - halfHeight;
         if (maxX < minX) {
            minX = maxX = width * 0.5F;
         }

         if (maxY < minY) {
            minY = maxY = height * 0.5F;
         }

         if (line.screenPlaced) {
            line.screenX = Mth.clamp(line.screenX, minX, maxX);
            line.screenY = Mth.clamp(line.screenY, minY, maxY);
         } else {
            this.placeScreenLine(line, container, minX, maxX, minY, maxY, scale, margin, width, height);
            line.screenPlaced = true;
         }
      }

      Draw2D.beginBatch();

      try {
         for (LyricLineRenderer line : this.lines) {
            line.draw(arg, line.screenX, line.screenY, scale, style, gpuTextureView);
         }
      } finally {
         Draw2D.additive(false);
         Draw2D.endBatch();
      }
   }

   private void placeScreenLine(
      LyricLineRenderer line,
      float[] container,
      float minX,
      float maxX,
      float minY,
      float maxY,
      float scale,
      float margin,
      float width,
      float height
   ) {
      float bestX = Mth.lerp(this.centerBiasedUnit(), minX, maxX);
      float bestY = Mth.lerp(this.centerBiasedUnit(), minY, maxY);
      float bestScore = Float.MAX_VALUE;

      if (container != null) {
         float offsetX = line.width() * scale * 0.5F + margin + 0.05F;
         float offsetY = line.height() * scale * 0.5F + margin + 0.05F;
         float containerCenterX = (container[0] + container[2]) * 0.5F;
         float containerCenterY = (container[1] + container[3]) * 0.5F;
         float sideTop = Math.max(minY, container[1]);
         float sideBottom = Math.min(maxY, container[3]);
         if (sideBottom < sideTop) {
            sideTop = sideBottom = Mth.clamp(containerCenterY, minY, maxY);
         }

         float spanLeft = Math.max(minX, container[0]);
         float spanRight = Math.min(maxX, container[2]);
         if (spanRight < spanLeft) {
            spanLeft = spanRight = Mth.clamp(containerCenterX, minX, maxX);
         }

         float containerBestX = bestX;
         float containerBestY = bestY;
         float containerBestScore = Float.MAX_VALUE;
         boolean containerFound = false;
         List<float[]> freeContainerSpots = new ArrayList<>();
         int steps = 6;

         for (int i = 0; i <= steps; i++) {
            float t = i / (float)steps;
            float candidateY = Mth.lerp(t, sideTop, sideBottom);
            for (float candidateX : new float[]{container[0] - offsetX, container[2] + offsetX}) {
               if (candidateX < minX || candidateX > maxX) {
                  continue;
               }

               float score = this.screenOverlapScore(line, candidateX, candidateY, scale, margin, width, height);
               containerFound = true;
               if (score <= 0.0F) {
                  freeContainerSpots.add(new float[]{candidateX, candidateY});
               } else if (score < containerBestScore) {
                  containerBestScore = score;
                  containerBestX = candidateX;
                  containerBestY = candidateY;
               }
            }
         }

         for (int i = 0; i <= steps; i++) {
            float t = i / (float)steps;
            float candidateX = Mth.lerp(t, spanLeft, spanRight);
            for (float candidateY : new float[]{container[1] - offsetY, container[3] + offsetY}) {
               if (candidateY < minY || candidateY > maxY) {
                  continue;
               }

               float score = this.screenOverlapScore(line, candidateX, candidateY, scale, margin, width, height);
               containerFound = true;
               if (score <= 0.0F) {
                  freeContainerSpots.add(new float[]{candidateX, candidateY});
               } else if (score < containerBestScore) {
                  containerBestScore = score;
                  containerBestX = candidateX;
                  containerBestY = candidateY;
               }
            }
         }

         if (!freeContainerSpots.isEmpty()) {
            float[] spot = freeContainerSpots.get(this.random.nextInt(freeContainerSpots.size()));
            line.screenX = spot[0];
            line.screenY = spot[1];
            return;
         }

         if (containerFound) {
            bestX = containerBestX;
            bestY = containerBestY;
            bestScore = containerBestScore;
         }
      }

      for (int attempt = 0; attempt < 48; attempt++) {
         float candidateX = Mth.lerp(this.centerBiasedUnit(), minX, maxX);
         float candidateY = Mth.lerp(this.centerBiasedUnit(), minY, maxY);
         float score = this.screenOverlapScore(line, candidateX, candidateY, scale, margin, width, height);
         if (score < bestScore) {
            bestScore = score;
            bestX = candidateX;
            bestY = candidateY;
         }
         if (score <= 0.0F) {
            break;
         }
      }

      line.screenX = bestX;
      line.screenY = bestY;
   }

   private float centerBiasedUnit() {
      float uniform = this.random.nextFloat();
      if (this.random.nextFloat() < 0.4F) {
         return uniform;
      }
      // Blend a triangular distribution with uniform to pull placements gently toward the center.
      return (uniform + this.random.nextFloat()) * 0.5F;
   }

   private float screenOverlapScore(
      LyricLineRenderer candidate, float x, float y, float scale, float margin, float width, float height
   ) {
      float halfWidth = candidate.width() * scale * 0.5F + margin;
      float halfHeight = candidate.height() * scale * 0.5F + margin;
      float left = x - halfWidth;
      float top = y - halfHeight;
      float right = x + halfWidth;
      float bottom = y + halfHeight;
      float score = HudManager.screenHudOverlap(left, top, right, bottom, width, height);

      for (LyricLineRenderer other : this.lines) {
         if (other == candidate || !other.screenPlaced) {
            continue;
         }

         float otherHalfWidth = other.width() * scale * 0.5F + margin;
         float otherHalfHeight = other.height() * scale * 0.5F + margin;
         float overlapWidth = Math.min(right, other.screenX + otherHalfWidth)
            - Math.max(left, other.screenX - otherHalfWidth);
         float overlapHeight = Math.min(bottom, other.screenY + otherHalfHeight)
            - Math.max(top, other.screenY - otherHalfHeight);
         if (overlapWidth > 0.0F && overlapHeight > 0.0F) {
            score += overlapWidth * overlapHeight;
         }
      }

      return score;
   }

   private int[] textColors() {
      if (this.coverColorSetting.get() && NowPlaying.cover() != null) {
         int i = NowPlaying.coverColor() | 0xFF000000;
         return new int[]{i, Colors.lerp(i, -1, 0.45F)};
      } else {
         return this.colorSetting.vivid(new int[]{-7635722, -10556716});
      }
   }

   private void placeLine(LyricLineRenderer arg) {
      Camera camera = this.mc.gameRenderer.getMainCamera();
      Vec3 vec = camera.position();
      float f = camera.yRot();
      float f2 = Mth.clamp(camera.xRot(), -50.0F, 50.0F);
      float f3 = (float)this.spreadSetting.get();
      float f4 = -Float.MAX_VALUE;
      float f5 = 0.0F;
      float f6 = -8.0F;

      for (int i = 0; i < 10; i++) {
         float f7 = (this.random.nextFloat() * 2.0F - 1.0F) * 26.0F * f3;
         float f8 = arg.card ? -(10.0F + this.random.nextFloat() * 6.0F * f3) : -(6.0F + this.random.nextFloat() * 10.0F * f3);
         float f9 = 14.0F;

         for (LyricLineRenderer snp2 : this.lines) {
            double d = snp2.x - vec.x;
            double d2 = snp2.y - vec.y;
            double d3 = snp2.z - vec.z;
            float f10 = (float)(Mth.atan2(d3, d) * 180.0F / (float)Math.PI) - 90.0F;
            float f11 = (float)(-(Mth.atan2(d2, Math.sqrt(d * d + d3 * d3)) * 180.0F / (float)Math.PI));
            float f12 = Mth.wrapDegrees(f + f7 - f10);
            float f13 = f2 + f8 - f11;
            f9 = Math.min(f9, (float)Math.hypot(f12 * 0.3F, f13));
         }

         float f14 = f9 - 0.06F * Math.abs(f7) - 0.08F * Math.abs(f8 + 8.0F) + this.random.nextFloat() * 0.5F;
         if (f14 > f4) {
            f4 = f14;
            f5 = f7;
            f6 = f8;
         }
      }

      arg.yawOff = f5;
      arg.pitchOff = f6;
      arg.dist = (float)this.distanceSetting.get() * (0.9F + this.random.nextFloat() * 0.2F);
      Vec3 vec2 = this.linePosition(arg);
      arg.x = vec2.x;
      arg.y = vec2.y;
      arg.z = vec2.z;
   }

   private Vec3 linePosition(LyricLineRenderer arg) {
      Camera camera = this.mc.gameRenderer.getMainCamera();
      Vec3 vec = camera.position();
      float f = Mth.clamp(camera.xRot(), -50.0F, 50.0F) + arg.pitchOff;
      Vec3 vec2 = Vec3.directionFromRotation(f, camera.yRot() + arg.yawOff);
      double d = arg.dist;
      Vec3 vec3 = vec.add(vec2.scale(d));
      BlockHitResult hit = this.mc.level.clip(new ClipContext(vec, vec3, Block.COLLIDER, Fluid.NONE, this.mc.player));
      if (hit.getType() != Type.MISS) {
         d = Math.max(1.6, hit.getLocation().distanceTo(vec) - 0.6);
      }

      return vec.add(vec2.scale(d));
   }

   private boolean isOccluded(Vec3 arg, LyricLineRenderer arg2) {
      Vec3 vec = new Vec3(arg2.x, arg2.y, arg2.z);
      double d = vec.distanceTo(arg);
      if (d < 0.5) {
         return false;
      } else {
         BlockHitResult hit = this.mc.level.clip(new ClipContext(arg, vec, Block.VISUAL, Fluid.NONE, this.mc.player));
         return hit.getType() != Type.MISS && hit.getLocation().distanceTo(arg) < d - 0.3;
      }
   }
}
