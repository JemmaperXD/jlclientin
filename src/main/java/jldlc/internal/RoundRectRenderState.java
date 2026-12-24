package jldlc.internal;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

public final class RoundRectRenderState implements GuiElementRenderState {
   private final RenderPipeline pipeline;
   private final TextureSetup textureSetup;
   private final Matrix3x2f pose;
   private final float xPos;
   private final float yPos;
   private final float width;
   private final float height;
   private final int colorTL;
   private final int colorTR;
   private final int colorBR;
   private final int colorBL;
   private final int radiusA;
   private final int radiusB;
   private final float zLevel;
   private final float padSize;
   private final float lineWidth;
   @Nullable
   private final ScreenRectangle scissorArea;
   @Nullable
   private final ScreenRectangle bounds;

   RoundRectRenderState(
      RenderPipeline pipeline,
      TextureSetup textureSetup,
      Matrix3x2f pose,
      float x,
      float y,
      float w,
      float h,
      int cTL,
      int cTR,
      int cBR,
      int cBL,
      int radiiA,
      int radiiB,
      float z,
      float pad,
      float param,
      @Nullable ScreenRectangle scissorArea,
      @Nullable ScreenRectangle bounds
   ) {
      this.pipeline = pipeline;
      this.textureSetup = textureSetup;
      this.pose = pose;
      this.xPos = x;
      this.yPos = y;
      this.width = w;
      this.height = h;
      this.colorTL = cTL;
      this.colorTR = cTR;
      this.colorBR = cBR;
      this.colorBL = cBL;
      this.radiusA = radiiA;
      this.radiusB = radiiB;
      this.zLevel = z;
      this.padSize = pad;
      this.lineWidth = param;
      this.scissorArea = scissorArea;
      this.bounds = bounds;
   }

   static float pad(float f) {
      return f + 1.5F;
   }

   public void buildVertices(VertexConsumer arg) {
      float f = this.xPos - this.padSize;
      float f2 = this.yPos - this.padSize;
      float f3 = this.xPos + this.width + this.padSize;
      float f4 = this.yPos + this.height + this.padSize;
      float f5 = this.xPos + this.width * 0.5F;
      float f6 = this.yPos + this.height * 0.5F;
      int i = Math.min(32767, Math.round(this.width * 4.0F));
      int i2 = Math.min(32767, Math.round(this.height * 4.0F));
      Vector2f vector2f = new Vector2f();
      this.emitVertex(arg, vector2f, f, f2, f - f5, f2 - f6, this.colorTL, i, i2);
      this.emitVertex(arg, vector2f, f, f4, f - f5, f4 - f6, this.colorBL, i, i2);
      this.emitVertex(arg, vector2f, f3, f4, f3 - f5, f4 - f6, this.colorBR, i, i2);
      this.emitVertex(arg, vector2f, f3, f2, f3 - f5, f2 - f6, this.colorTR, i, i2);
   }

   private void emitVertex(VertexConsumer arg, Vector2f vector2f, float f, float g, float h, float i, int j, int k, int l) {
      this.pose.transformPosition(f, g, vector2f);
      arg.addVertex(vector2f.x, vector2f.y, this.zLevel)
         .setColor(j)
         .setUv(h, i)
         .setUv1(k, l)
         .setUv2(this.radiusA, this.radiusB)
         .setLineWidth(this.lineWidth);
   }

   static int packRadii(float f, float g) {
      int i = Math.max(0, Math.min(255, Math.round(f * 2.0F)));
      int i2 = Math.max(0, Math.min(255, Math.round(g * 2.0F)));
      return i | i2 << 8;
   }

   public RenderPipeline pipeline() {
      return this.pipeline;
   }

   public TextureSetup textureSetup() {
      return this.textureSetup;
   }

   public Matrix3x2f pose() {
      return this.pose;
   }

   public float x() {
      return this.xPos;
   }

   public float y() {
      return this.yPos;
   }

   public float w() {
      return this.width;
   }

   public float h() {
      return this.height;
   }

   public int cTL() {
      return this.colorTL;
   }

   public int cTR() {
      return this.colorTR;
   }

   public int cBR() {
      return this.colorBR;
   }

   public int cBL() {
      return this.colorBL;
   }

   public int radiiA() {
      return this.radiusA;
   }

   public int radiiB() {
      return this.radiusB;
   }

   public float z() {
      return this.zLevel;
   }

   public float pad() {
      return this.padSize;
   }

   public float param() {
      return this.lineWidth;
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
