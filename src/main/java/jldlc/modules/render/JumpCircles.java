package jldlc.modules.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.JumpCircle;
import jldlc.internal.Colors;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.CameraProjection;
import jldlc.internal.Draw2D;
import jldlc.internal.EasingFunctions;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.DeltaTracker;

public class JumpCircles extends Module {
   private static JumpCircles instance;
   private final EnumSetting theme = this.add(
      new EnumSetting("Theme", "Ring", "Ring", "Lightning", "Winter", "Lava", "Cosmos", "Aurora", "Ocean", "Neon", "Sakura")
   );
   private final ThemeSetting color = this.add(new ThemeSetting("Color", "Theme"));
   private final NumberSetting size = this.add(new NumberSetting("Size", 1.2, 0.5, 3.0, 0.05).suffix("blocks"));
   private final NumberSetting duration = this.add(new NumberSetting("Duration", 1.2, 0.4, 3.0, 0.1).suffix("s"));
   private final NumberSetting brightness = this.add(new NumberSetting("Brightness", 0.9, 0.3, 1.0, 0.05).percent());
   private final BoolSetting particles = this.add(new BoolSetting("Particles", true));
   private static final int MAX_CIRCLES = 8;
   private static final float TAU = (float) (Math.PI * 2);
   private final List<JumpCircle> circles = new ArrayList<>();
   private final Random random = new Random();
   private boolean wasOnGround = true;
   private double groundY;
   private long lastFrame = -1L;
   private float animTime;
   private final float[] quadBuffer = new float[20];
   private final float[][] gridPoints = new float[49][3];
   private final boolean[] gridVisible = new boolean[49];
   private final float[] pointA = new float[3];
   private final float[] pointB = new float[3];

   public JumpCircles() {
      super("JumpCircles", "A circle where you jump", Category.RENDER);
      instance = this;
      this.color.visibleWhen(() -> this.theme.is("Ring") || this.theme.is("Lightning") || this.theme.is("Cosmos") || this.theme.is("Neon"));
   }

   @Override
   protected void onEnable() {
      this.circles.clear();
      this.wasOnGround = this.mc.player == null || this.mc.player.onGround();
   }

   @Override
   protected void onDisable() {
      this.circles.clear();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      boolean flag = player.onGround();
      if (flag) {
         this.groundY = player.getY();
      }

      if (this.wasOnGround
         && !flag
         && player.getDeltaMovement().y > 0.06
         && !player.isPassenger()
         && !player.isSpectator()
         && !player.isInWater()
         && !player.onClimbable()) {
         this.spawnCircle(player.getX(), this.groundY, player.getZ());
      }

      this.wasOnGround = flag;
   }

   private void spawnCircle(double d, double e, double f) {
      if (this.circles.size() >= 8) {
         this.circles.remove(0);
      }

      JumpCircle rfv2 = new JumpCircle();
      rfv2.x = d;
      rfv2.y = e + 0.02;
      rfv2.z = f;
      rfv2.seed = this.random.nextFloat() * 100.0F;
      rfv2.bolts = this.generateBolts();
      byte b = 18;
      rfv2.parts = new float[b * 5];

      for (int i = 0; i < b; i++) {
         rfv2.parts[i * 5] = this.random.nextFloat() * (float) (Math.PI * 2);
         rfv2.parts[i * 5 + 1] = 0.55F + this.random.nextFloat() * 0.5F;
         rfv2.parts[i * 5 + 2] = 0.5F + this.random.nextFloat();
         rfv2.parts[i * 5 + 3] = this.random.nextFloat() * (float) (Math.PI * 2);
         rfv2.parts[i * 5 + 4] = 0.6F + this.random.nextFloat() * 0.6F;
      }

      this.circles.add(rfv2);
   }

   private float[][] generateBolts() {
      ArrayList list = new ArrayList();
      int i = 9 + this.random.nextInt(4);
      float f = this.random.nextFloat() * (float) (Math.PI * 2);

      for (int i2 = 0; i2 < i; i2++) {
         float f2 = f + i2 * (float) (Math.PI * 2) / i + (this.random.nextFloat() - 0.5F) * 0.4F;
         float f3 = 0.18F + this.random.nextFloat() * 0.1F;
         float f4 = 0.62F + this.random.nextFloat() * 0.35F;
         list.add(this.boltPath(f2, f3, f4, 7));
         if (this.random.nextFloat() < 0.7F) {
            float f5 = f3 + (f4 - f3) * (0.35F + this.random.nextFloat() * 0.3F);
            float f6 = this.random.nextBoolean() ? 1.0F : -1.0F;
            float[] fs = this.boltPath(f2, f5, f5 + 0.25F + this.random.nextFloat() * 0.2F, 4);

            for (int i3 = 0; i3 < fs.length / 2; i3++) {
               float f7 = (float)i3 / (fs.length / 2 - 1);
               float f8 = f6 * f7 * 0.35F;
               float f9 = fs[i3 * 2];
               float f10 = fs[i3 * 2 + 1];
               fs[i3 * 2] = (float)(f9 * Math.cos(f8) - f10 * Math.sin(f8));
               fs[i3 * 2 + 1] = (float)(f9 * Math.sin(f8) + f10 * Math.cos(f8));
            }

            list.add(fs);
         }
      }

      return (float[][])list.toArray(new float[0][]);
   }

   private float[] boltPath(float f, float g, float h, int i) {
      float[] fs = new float[i * 2];
      float f2 = 0.0F;

      for (int i2 = 0; i2 < i; i2++) {
         float f3 = (float)i2 / (i - 1);
         float f4 = g + (h - g) * f3;
         if (i2 > 0 && i2 < i - 1) {
            f2 = f2 * 0.5F + (this.random.nextFloat() - 0.5F) * 0.35F;
         }

         float f5 = f + f2 / Math.max(0.2F, f4);
         fs[i2 * 2] = (float)Math.cos(f5) * f4;
         fs[i2 * 2 + 1] = (float)Math.sin(f5) * f4;
      }

      return fs;
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      JumpCircles jumpCircles = instance;
      Minecraft client = Minecraft.getInstance();
      if (jumpCircles != null
         && jumpCircles.isEnabled()
         && !jumpCircles.circles.isEmpty()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != jumpCircles.lastFrame) {
            jumpCircles.lastFrame = FrameClock.frame();
            float f = FrameClock.delta();
            jumpCircles.animTime += f;

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
            } catch (Throwable throwable) {
               return;
            }

            float f2 = (float)jumpCircles.duration.get();
            Draw2D.beginFrame();
            Draw2D.pushAlpha((float)jumpCircles.brightness.get());

            try {
               for (int i = jumpCircles.circles.size() - 1; i >= 0; i--) {
                  JumpCircle rfv2 = jumpCircles.circles.get(i);
                  rfv2.age += f;
                  if (rfv2.age >= f2) {
                     jumpCircles.circles.remove(i);
                  } else if (!(usn2.distance(rfv2.x, rfv2.y, rfv2.z) > 64.0)) {
                     jumpCircles.renderCircle(arg, usn2, rfv2, rfv2.age / f2);
                  }
               }
            } finally {
               Draw2D.additive(false);
               Draw2D.popAlpha();
            }
         }
      }
   }

   private int patternIndex(String string) {
      return switch (string) {
         case "Winter" -> 1;
         case "Lava" -> 2;
         case "Cosmos" -> 0;
         case "Aurora" -> 3;
         case "Ocean" -> 4;
         case "Neon" -> 5;
         case "Sakura" -> 6;
         default -> 7;
      };
   }

   private int[] themeColors(String string) {
      return switch (string) {
         case "Winter" -> new int[]{-4199937, -1};
         case "Lava" -> new int[]{-34278, -11654};
         case "Aurora" -> new int[]{-11665488, -5796865};
         case "Ocean" -> new int[]{-11544321, -2556929};
         case "Sakura" -> new int[]{-24890, -7186};
         case "Cosmos" -> this.color.vivid(new int[]{-7709441, -13383425});
         case "Neon" -> this.color.vivid(new int[]{-49717, -12722945});
         case "Lightning" -> this.color.vivid(new int[]{-7359233, -1779457});
         default -> new int[]{this.color.color() | 0xFF000000, this.color.color2() | 0xFF000000};
      };
   }

   private void renderCircle(GuiGraphics arg, CameraProjection arg2, JumpCircle arg3, float f) {
      String text = this.theme.get();
      int[] is = this.themeColors(text);
      float f2 = Math.min(1.0F, arg3.age / 0.08F);
      float f3 = f < 0.5F ? 1.0F : 1.0F - EasingFunctions.inOutCubic((f - 0.5F) / 0.5F);
      float f4 = f2 * f3;
      float f5 = EasingFunctions.outCubic(Math.min(1.0F, f / 0.55F));
      float f6 = (float)this.size.get() * (0.3F + 0.7F * f5);
      if (text.equals("Lightning")) {
         this.renderLightning(arg, arg2, arg3, f6, f4, f, is);
      } else {
         this.renderPattern(arg, arg2, arg3, f6 / 0.8F, this.patternIndex(text), is, f4, f);
      }

      if (this.particles.get()) {
         this.renderParticles(arg, arg2, arg3, text, f6, f4, f, is);
      }
   }

   private void renderPattern(GuiGraphics arg, CameraProjection arg2, JumpCircle arg3, float f, int i, int[] is, float g, float h) {
      int i2 = Colors.withAlpha(is[0], Math.round(255.0F * g));
      byte b = 6;
      boolean flag = true;

      for (int i3 = 0; i3 <= b; i3++) {
         for (int i4 = 0; i4 <= b; i4++) {
            int i5 = i3 * (b + 1) + i4;
            double d = arg3.x - f + 2.0 * f * i4 / b;
            double d2 = arg3.z - f + 2.0 * f * i3 / b;
            this.gridVisible[i5] = arg2.depth(d, arg3.y, d2) > 0.08F && arg2.project3(d, arg3.y, d2, this.gridPoints[i5]);
            flag &= this.gridVisible[i5];
         }
      }

      if (flag) {
         this.writeVertex(0, this.gridPoints[0], 0.0F, 0.0F);
         this.writeVertex(1, this.gridPoints[b], 1.0F, 0.0F);
         this.writeVertex(2, this.gridPoints[b * (b + 1) + b], 1.0F, 1.0F);
         this.writeVertex(3, this.gridPoints[b * (b + 1)], 0.0F, 1.0F);
         Draw2D.pattern(arg, this.quadBuffer, i, 2, i2, is[1], h, this.animTime + arg3.seed);
      } else {
         for (int i7 = 0; i7 < b; i7++) {
            for (int i8 = 0; i8 < b; i8++) {
               int i9 = i7 * (b + 1) + i8;
               int i10 = i9 + 1;
               int i6 = i9 + b + 1;
               int i11 = i6 + 1;
               if (this.gridVisible[i9] && this.gridVisible[i10] && this.gridVisible[i6] && this.gridVisible[i11]) {
                  float f2 = (float)i8 / b;
                  float f3 = (float)(i8 + 1) / b;
                  float f4 = (float)i7 / b;
                  float f5 = (float)(i7 + 1) / b;
                  this.writeVertex(0, this.gridPoints[i9], f2, f4);
                  this.writeVertex(1, this.gridPoints[i10], f3, f4);
                  this.writeVertex(2, this.gridPoints[i11], f3, f5);
                  this.writeVertex(3, this.gridPoints[i6], f2, f5);
                  Draw2D.pattern(arg, this.quadBuffer, i, 2, i2, is[1], h, this.animTime + arg3.seed);
               }
            }
         }
      }
   }

   private void writeVertex(int i, float[] fs, float f, float g) {
      int i2 = i * 5;
      this.quadBuffer[i2] = fs[0];
      this.quadBuffer[i2 + 1] = fs[1];
      this.quadBuffer[i2 + 2] = f;
      this.quadBuffer[i2 + 3] = g;
      this.quadBuffer[i2 + 4] = fs[2];
   }

   private void renderLightning(GuiGraphics arg, CameraProjection arg2, JumpCircle arg3, float f, float g, float h, int[] is) {
      float f2 = arg2.unitsPerBlock(arg3.x, arg3.y, arg3.z);
      if (!(f2 <= 0.0F)) {
         float f3 = Math.min(1.0F, h / 0.25F);
         float f4 = 0.8F + 0.2F * (float)Math.sin(this.animTime * 38.0F + arg3.seed);
         float f5 = Math.max(0.8F, Math.min(2.2F, f2 * 0.02F));
         float f6 = Math.min(7.0F, f2 * 0.07F);
         Draw2D.additive(true);

         for (float[] fs : arg3.bolts) {
            int i = fs.length / 2;
            int i2 = Math.max(2, Math.round(i * f3));
            boolean flag = arg2.project(arg3.x + fs[0] * f, arg3.y, arg3.z + fs[1] * f, this.pointA);

            for (int i3 = 1; i3 < i2; i3++) {
               boolean flag2 = arg2.project(arg3.x + fs[i3 * 2] * f, arg3.y, arg3.z + fs[i3 * 2 + 1] * f, this.pointB);
               if (flag && flag2) {
                  float f7 = g * f4 * (1.0F - 0.4F * i3 / i);
                  Draw2D.softLine(arg, this.pointA[0], this.pointA[1], this.pointB[0], this.pointB[1], f6 * 0.5F, f6, Colors.withAlpha(is[0], Math.round(110.0F * f7)));
                  Draw2D.line(arg, this.pointA[0], this.pointA[1], this.pointB[0], this.pointB[1], f5, Colors.withAlpha(Colors.lerp(is[0], -1, 0.7F), Math.round(240.0F * f7)));
               }

               this.pointA[0] = this.pointB[0];
               this.pointA[1] = this.pointB[1];
               flag = flag2;
            }
         }

         byte b = 40;
         boolean flag3 = arg2.project(arg3.x + f, arg3.y, arg3.z, this.pointA);

         for (int i4 = 1; i4 <= b; i4++) {
            double d = (float) (Math.PI * 2) * i4 / b;
            boolean flag4 = arg2.project(arg3.x + Math.cos(d) * f, arg3.y, arg3.z + Math.sin(d) * f, this.pointB);
            if (flag3 && flag4) {
               Draw2D.softLine(arg, this.pointA[0], this.pointA[1], this.pointB[0], this.pointB[1], f6 * 0.4F, f6 * 0.8F, Colors.withAlpha(is[0], Math.round(70.0F * g)));
               Draw2D.line(arg, this.pointA[0], this.pointA[1], this.pointB[0], this.pointB[1], f5 * 0.8F, Colors.withAlpha(Colors.lerp(is[0], -1, 0.5F), Math.round(200.0F * g)));
            }

            this.pointA[0] = this.pointB[0];
            this.pointA[1] = this.pointB[1];
            flag3 = flag4;
         }

         Draw2D.additive(false);
      }
   }

   private void renderParticles(GuiGraphics arg, CameraProjection arg2, JumpCircle arg3, String string, float f, float g, float h, int[] is) {
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      float f2 = arg2.unitsPerBlock(arg3.x, arg3.y, arg3.z);
      if (gpuTextureView != null && !(f2 <= 0.0F)) {
         Draw2D.additive(true);
         float[] fs = arg3.parts;
         int i = fs.length / 5;

         for (int i2 = 0; i2 < i; i2++) {
            float f3 = fs[i2 * 5];
            float f4 = fs[i2 * 5 + 1] * f;
            float f5 = fs[i2 * 5 + 2];
            float f6 = fs[i2 * 5 + 3];
            float f7 = fs[i2 * 5 + 4];
            double d = arg3.x + Math.cos(f3) * f4;
            double d2 = arg3.z + Math.sin(f3) * f4;
            double d3 = arg3.y;
            float f8 = 1.0F;
            switch (string) {
               case "Lava":
                  d3 += arg3.age * 0.9 * f5;
                  d += Math.sin(arg3.age * 3.0F + f6) * 0.05;
                  f8 = 1.0F - h;
                  break;
               case "Winter":
                  d3 += 0.05 + arg3.age * 0.25 * f5;
                  f8 = 0.5F + 0.5F * (float)Math.sin(this.animTime * 9.0F * f5 + f6);
                  break;
               case "Sakura":
                  d3 += arg3.age * 0.5 * f5;
                  d += Math.sin(arg3.age * 2.5F + f6) * 0.15;
                  d2 += Math.cos(arg3.age * 2.1F + f6) * 0.15;
                  break;
               case "Ocean":
                  double d7 = 1.6 * f5;
                  double d5 = d7 * arg3.age - 4.5 * arg3.age * arg3.age;
                  if (d5 < 0.0) {
                     continue;
                  }

                  d3 += d5;
                  double d6 = 0.5 * arg3.age * f5;
                  d += Math.cos(f3) * d6;
                  d2 += Math.sin(f3) * d6;
                  break;
               case "Cosmos":
                  d3 += 0.1 + f6 / (float) (Math.PI * 2) * 0.6;
                  f8 = Math.max(0.0F, (float)Math.sin(this.animTime * 4.0F * f5 + f6));
                  break;
               default:
                  double d4 = 0.7 * arg3.age * f5;
                  d += Math.cos(f3) * d4;
                  d2 += Math.sin(f3) * d4;
                  d3 += 0.8 * f5 * arg3.age - 2.0 * arg3.age * arg3.age;
                  f8 = 1.0F - h;
            }

            if (arg2.project(d, d3, d2, this.pointA)) {
               float f9 = Math.min(14.0F, Math.max(2.0F, f2 * 0.09F * f7));
               float f10 = g * f8;
               if (!(f10 <= 0.02F)) {
                  int i3 = i2 % 3 == 0 ? is[1] : is[0];
                  Draw2D.sprite(arg, gpuTextureView, this.pointA[0], this.pointA[1], f9 * 3.0F, Colors.withAlpha(i3, Math.round(90.0F * f10)));
                  Draw2D.sprite(arg, gpuTextureView, this.pointA[0], this.pointA[1], f9, Colors.withAlpha(Colors.lerp(i3, -1, 0.6F), Math.round(230.0F * f10)));
               }
            }
         }

         Draw2D.additive(false);
      }
   }
}
