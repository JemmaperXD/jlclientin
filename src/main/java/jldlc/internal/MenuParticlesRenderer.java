package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.splash.Snow;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

public final class MenuParticlesRenderer {
   private static final int[] PETAL_COLORS = new int[]{16762844, 16756940, 16768489, 16227517};
   private static final int[] LEAF_COLORS = new int[]{15234090, 14241823, 15901498, 13058076, 15319114};
   private final MenuParticles style;
   private final Snow snow;
   private final int count;
   private final float[] seedX;
   private final float[] seedY;
   private final float[] fallSpeed;
   private final float[] size;
   private final float[] swayAmp;
   private final float[] swayRate;
   private final float[] phase;
   private final float[] spinRate;
   private final float[] depth;
   private final int[] colors;

   public MenuParticlesRenderer(MenuParticles arg, long l) {
      this.style = arg;
      this.snow = arg == MenuParticles.SNOW ? new Snow(l) : null;

      this.count = switch (arg) {
         case SNOW -> 0;
         case PETALS -> 70;
         case MOTES -> 90;
         case LEAVES -> 34;
         case FIREFLIES -> 46;
         case SILVER, INK -> 64;
      };
      this.seedX = new float[this.count];
      this.seedY = new float[this.count];
      this.fallSpeed = new float[this.count];
      this.size = new float[this.count];
      this.swayAmp = new float[this.count];
      this.swayRate = new float[this.count];
      this.phase = new float[this.count];
      this.spinRate = new float[this.count];
      this.depth = new float[this.count];
      this.colors = new int[this.count];
      Random random = new Random(l);

      for (int i = 0; i < this.count; i++) {
         this.seedX[i] = random.nextFloat();
         this.seedY[i] = random.nextFloat();
         this.phase[i] = random.nextFloat() * 6.2832F;
         this.swayRate[i] = 0.3F + random.nextFloat() * 0.8F;
         this.spinRate[i] = (random.nextBoolean() ? 1.0F : -1.0F) * (0.6F + random.nextFloat() * 1.6F);
         this.depth[i] = 0.3F + random.nextFloat() * (i % 9 == 0 ? 1.3F : 0.7F);
         switch (arg) {
            case PETALS:
               this.size[i] = (1.6F + random.nextFloat() * 1.4F) * this.depth[i];
               this.fallSpeed[i] = (9.0F + random.nextFloat() * 9.0F) * this.depth[i];
               this.swayAmp[i] = 6.0F + random.nextFloat() * 10.0F;
               this.colors[i] = PETAL_COLORS[random.nextInt(PETAL_COLORS.length)];
               break;
            case MOTES:
               this.size[i] = (0.5F + random.nextFloat() * 0.9F) * this.depth[i];
               this.fallSpeed[i] = -(1.5F + random.nextFloat() * 4.0F) * this.depth[i];
               this.swayAmp[i] = 4.0F + random.nextFloat() * 8.0F;
               this.colors[i] = random.nextInt(3) == 0 ? 16777215 : 16769704;
               break;
            case LEAVES:
               this.size[i] = (2.6F + random.nextFloat() * 2.0F) * this.depth[i];
               this.fallSpeed[i] = (11.0F + random.nextFloat() * 10.0F) * this.depth[i];
               this.swayAmp[i] = 9.0F + random.nextFloat() * 14.0F;
               this.colors[i] = LEAF_COLORS[random.nextInt(LEAF_COLORS.length)];
               break;
            case FIREFLIES:
            default:
               this.size[i] = (0.7F + random.nextFloat() * 0.9F) * this.depth[i];
               this.fallSpeed[i] = -(1.0F + random.nextFloat() * 3.0F) * this.depth[i];
               this.swayAmp[i] = 6.0F + random.nextFloat() * 12.0F;
               this.colors[i] = random.nextInt(4) == 0 ? 16773296 : 12120319;
               break;
            case SILVER:
            case INK:
               this.size[i] = (0.45F + random.nextFloat() * 0.8F) * this.depth[i];
               this.fallSpeed[i] = -(1.0F + random.nextFloat() * 3.0F) * this.depth[i];
               this.swayAmp[i] = 4.0F + random.nextFloat() * 8.0F;
               this.colors[i] = arg == MenuParticles.SILVER ? (random.nextInt(3) == 0 ? 16777215 : 14476012) : 1974310;
         }
      }
   }

   public void draw(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, boolean bl, float i, float j, float k) {
      if (!(k <= 0.003F)) {
         Draw2D.pushAlpha(k);

         try {
            if (this.snow == null) {
               float f2 = 6.0F * (float)Math.sin(h * 0.27F) + 3.0F * (float)Math.sin(h * 0.71F + 1.1F);
               Draw2D.beginBatch();

               try {
                  for (int i2 = 0; i2 < this.count; i2++) {
                     if (this.depth[i2] > 1.05F == bl) {
                        this.drawParticle(arg, gpuTextureView, i2, f, g, h, f2, i, j);
                     }
                  }

                  return;
               } finally {
                  Draw2D.endBatch();
               }
            }

            this.snow.draw(arg, gpuTextureView, f, g, h, bl, i, j);
         } finally {
            Draw2D.popAlpha();
         }
      }
   }

   private void drawParticle(GuiGraphics arg, GpuTextureView gpuTextureView, int i, float f, float g, float h, float j, float k, float l) {
      float f2 = 16.0F;
      float f3 = g + f2 * 2.0F;
      float f4 = f + f2 * 2.0F;
      float f5 = this.seedY[i] * f3 + h * this.fallSpeed[i];
      float f6 = (f5 % f3 + f3) % f3 - f2;
      float f7 = this.depth[i] * (h * (this.style == MenuParticles.LEAVES ? 9.0F : 5.0F) + j) + this.swayAmp[i] * (float)Math.sin(h * this.swayRate[i] + this.phase[i]);
      float f8 = ((this.seedX[i] * f4 + f7) % f4 + f4) % f4 - f2;
      f8 -= k * this.depth[i] * 10.0F;
      f6 -= l * this.depth[i] * 6.0F;
      float f9 = Math.min(1.0F, 0.35F + this.depth[i] * 0.55F);
      switch (this.style) {
         case PETALS:
            this.drawPetalOrLeaf(arg, f8, f6, this.size[i], this.size[i] * 0.62F, h, i, withAlpha(this.colors[i], 0.85F * f9), true);
            break;
         case MOTES:
         case SILVER:
            float f13 = 0.55F + 0.45F * (float)Math.sin(h * (1.1F + this.swayRate[i]) + this.phase[i] * 3.0F);
            if (gpuTextureView != null) {
               Draw2D.additive(true);
               Draw2D.sprite(arg, gpuTextureView, f8, f6, this.size[i] * 7.0F, withAlpha(this.colors[i], 0.35F * f13 * f9));
               Draw2D.additive(false);
            }

            Draw2D.circle(arg, f8, f6, this.size[i] * 0.5F, withAlpha(this.colors[i], 0.8F * f13 * f9));
            break;
         case LEAVES:
            this.drawPetalOrLeaf(arg, f8, f6, this.size[i], this.size[i] * 0.55F, h, i, withAlpha(this.colors[i], 0.95F * f9), false);
            break;
         case FIREFLIES:
         default:
            float f12 = Math.max(0.0F, (float)Math.sin(h * (0.6F + this.swayRate[i] * 0.7F) + this.phase[i] * 5.0F));
            f12 *= f12;
            float f11 = f8 + 6.0F * (float)Math.sin(h * 0.43F + this.phase[i] * 2.0F);
            if (gpuTextureView != null) {
               Draw2D.additive(true);
               Draw2D.sprite(arg, gpuTextureView, f11, f6, this.size[i] * 11.0F, withAlpha(this.colors[i], 0.45F * f12 * f9));
               Draw2D.additive(false);
            }

            Draw2D.circle(arg, f11, f6, this.size[i] * 0.45F, withAlpha(16777215, (0.25F + 0.7F * f12) * f9));
            break;
         case INK:
            float f10 = 0.55F + 0.45F * (float)Math.sin(h * (1.1F + this.swayRate[i]) + this.phase[i] * 3.0F);
            Draw2D.circle(arg, f8, f6, this.size[i] * 0.5F, withAlpha(this.colors[i], 0.5F * f10 * f9));
      }
   }

   private void drawPetalOrLeaf(GuiGraphics arg, float f, float g, float h, float i, float j, int k, int l, boolean bl) {
      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.translate(f, g);
      matrix3x2fStack.rotate(this.phase[k] + j * this.spinRate[k] * 0.6F);
      float f2 = (float)Math.cos(j * this.spinRate[k] * 1.3F + this.phase[k]);
      float f3 = Math.max(0.12F, Math.abs(f2));
      matrix3x2fStack.scale(f3, 1.0F);
      int i2 = f2 < 0.0F ? scaleColor(l, 0.82F) : l;
      if (bl) {
         Draw2D.round(arg, -h * 0.5F, -i * 0.5F, h, i, i * 0.5F, i2);
      } else {
         matrix3x2fStack.rotate(0.785F);
         float f4 = h * 0.62F;
         Draw2D.round(arg, -f4 * 0.5F, -f4 * 0.5F, f4, f4, 0.0F, f4 * 0.5F, 0.0F, f4 * 0.5F, i2);
         Draw2D.line(arg, -f4 * 0.42F, -f4 * 0.42F, f4 * 0.42F, f4 * 0.42F, Math.max(0.25F, f4 * 0.07F), scaleColor(i2, 0.7F));
      }

      matrix3x2fStack.popMatrix();
   }

   private static int scaleColor(int i, float f) {
      int i2 = Math.round((i >> 16 & 0xFF) * f);
      int i3 = Math.round((i >> 8 & 0xFF) * f);
      int i4 = Math.round((i & 0xFF) * f);
      return i & 0xFF000000 | i2 << 16 | i3 << 8 | i4;
   }

   private static int withAlpha(int i, float f) {
      int i2 = Math.max(0, Math.min(255, Math.round(f * 255.0F)));
      return i2 << 24 | i & 16777215;
   }
}
