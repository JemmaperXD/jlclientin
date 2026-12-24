package jldlc.internal;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.jspecify.annotations.Nullable;

public final class GuiRenderBatch implements GuiElementRenderState {
   private final RenderPipeline uhy;
   private final TextureSetup uhz;
   @Nullable
   private final ScreenRectangle uia;
   private final List<GuiElementRenderState> children = new ArrayList<>();
   private int minX = Integer.MAX_VALUE;
   private int minY = Integer.MAX_VALUE;
   private int maxX = Integer.MIN_VALUE;
   private int maxY = Integer.MIN_VALUE;
   @Nullable
   private ScreenRectangle boundsCache;

   GuiRenderBatch(GuiElementRenderState arg) {
      this.uhy = arg.pipeline();
      this.uhz = arg.textureSetup();
      this.uia = arg.scissorArea();
      this.add(arg);
   }

   boolean accepts(GuiElementRenderState arg) {
      return arg.pipeline() == this.uhy && Objects.equals(arg.scissorArea(), this.uia) && arg.textureSetup().equals(this.uhz);
   }

   void add(GuiElementRenderState arg) {
      ScreenRectangle screenRect = arg.bounds();
      if (screenRect != null) {
         this.children.add(arg);
         this.minX = Math.min(this.minX, screenRect.left());
         this.minY = Math.min(this.minY, screenRect.top());
         this.maxX = Math.max(this.maxX, screenRect.right());
         this.maxY = Math.max(this.maxY, screenRect.bottom());
         this.boundsCache = null;
      }
   }

   boolean isEmpty() {
      return this.children.isEmpty();
   }

   public void buildVertices(VertexConsumer arg) {
      for (GuiElementRenderState simpleGuiElementRenderState : this.children) {
         simpleGuiElementRenderState.buildVertices(arg);
      }
   }

   public RenderPipeline pipeline() {
      return this.uhy;
   }

   public TextureSetup textureSetup() {
      return this.uhz;
   }

   @Nullable
   public ScreenRectangle scissorArea() {
      return this.uia;
   }

   @Nullable
   public ScreenRectangle bounds() {
      if (this.boundsCache == null && this.maxX > this.minX && this.maxY > this.minY) {
         this.boundsCache = new ScreenRectangle(this.minX, this.minY, this.maxX - this.minX, this.maxY - this.minY);
      }

      return this.boundsCache;
   }
}
