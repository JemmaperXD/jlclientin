package jldlc.internal;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.jspecify.annotations.Nullable;

public final class PatternRenderState implements GuiElementRenderState {
   private final RenderPipeline uru;
   private final float[] urv;
   private final int urw;
   private final int urx;
   private final int ury;
   private final int urz;
   private final float usa;
   private final float usb;
   @Nullable
   private final ScreenRectangle usc;
   @Nullable
   private final ScreenRectangle usd;

   PatternRenderState(
      RenderPipeline pipeline,
      float[] corners,
      int color,
      int color2,
      int pattern,
      int flags,
      float param,
      float time,
      @Nullable ScreenRectangle scissorArea,
      @Nullable ScreenRectangle bounds
   ) {
      this.uru = pipeline;
      this.urv = corners;
      this.urw = color;
      this.urx = color2;
      this.ury = pattern;
      this.urz = flags;
      this.usa = param;
      this.usb = time;
      this.usc = scissorArea;
      this.usd = bounds;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.noTexture();
   }

   public void buildVertices(VertexConsumer arg) {
      int i = this.urx >> 16 & 0xFF;
      int i2 = this.urx >> 8 & 0xFF;
      int i3 = this.urx & 0xFF;
      int i4 = Math.max(0, Math.min(255, Math.round(this.usa * 255.0F)));
      int i5 = i << 8 | i2;
      int i6 = i3 << 8 | i4;

      for (int i7 = 0; i7 < 4; i7++) {
         int i8 = i7 * 5;
         float f = this.urv[i8 + 4];
         arg.addVertex(this.urv[i8], this.urv[i8 + 1], this.usb)
            .setColor(this.urw)
            .setUv(this.urv[i8 + 2] * f, this.urv[i8 + 3] * f)
            .setUv1(this.ury, this.urz)
            .setUv2(i5, i6)
            .setLineWidth(f);
      }
   }

   public RenderPipeline pipeline() {
      return this.uru;
   }

   public float[] corners() {
      return this.urv;
   }

   public int color() {
      return this.urw;
   }

   public int color2() {
      return this.urx;
   }

   public int pattern() {
      return this.ury;
   }

   public int flags() {
      return this.urz;
   }

   public float param() {
      return this.usa;
   }

   public float time() {
      return this.usb;
   }

   @Nullable
   public ScreenRectangle scissorArea() {
      return this.usc;
   }

   @Nullable
   public ScreenRectangle bounds() {
      return this.usd;
   }
}
