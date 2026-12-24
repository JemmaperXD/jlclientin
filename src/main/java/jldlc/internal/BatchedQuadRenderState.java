package jldlc.internal;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

public final class BatchedQuadRenderState implements GuiElementRenderState {
   private final TextureSetup textureSetup;
   private final Matrix3x2f pose;
   private final float[] quads;
   private final int[] colors;
   private final int count;
   @Nullable
   private final ScreenRectangle scissorArea;
   @Nullable
   private final ScreenRectangle bounds;

   public BatchedQuadRenderState(TextureSetup textureSetup, Matrix3x2f pose, float[] quads, int[] colors, int count, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) {
      this.textureSetup = textureSetup;
      this.pose = pose;
      this.quads = quads;
      this.colors = colors;
      this.count = count;
      this.scissorArea = scissorArea;
      this.bounds = bounds;
   }

   public RenderPipeline pipeline() {
      return RenderPipelines.GUI_TEXTURED;
   }

   public void buildVertices(VertexConsumer arg) {
      for (int i = 0; i < this.count; i++) {
         int i2 = i * 8;
         float f = this.quads[i2];
         float f2 = this.quads[i2 + 1];
         float f3 = this.quads[i2 + 2];
         float f4 = this.quads[i2 + 3];
         float f5 = this.quads[i2 + 4];
         float f6 = this.quads[i2 + 5];
         float f7 = this.quads[i2 + 6];
         float f8 = this.quads[i2 + 7];
         int i3 = this.colors[i];
         arg.addVertexWith2DPose(this.pose, f, f2).setUv(f5, f6).setColor(i3);
         arg.addVertexWith2DPose(this.pose, f, f4).setUv(f5, f8).setColor(i3);
         arg.addVertexWith2DPose(this.pose, f3, f4).setUv(f7, f8).setColor(i3);
         arg.addVertexWith2DPose(this.pose, f3, f2).setUv(f7, f6).setColor(i3);
      }
   }

   public TextureSetup textureSetup() {
      return this.textureSetup;
   }

   public Matrix3x2f pose() {
      return this.pose;
   }

   public float[] quads() {
      return this.quads;
   }

   public int[] colors() {
      return this.colors;
   }

   public int count() {
      return this.count;
   }

   @Nullable
   public ScreenRectangle scissorArea() {
      return this.scissorArea;
   }

   @Nullable
   public ScreenRectangle bounds() {
      return this.bounds;
   }
}
