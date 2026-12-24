package jldlc.internal;

import jldlc.modules.render.ItemPhysics;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.RandomSource;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public final class PhysicsItemRenderer extends ItemEntityRenderer {
   private final RandomSource random = RandomSource.create();

   public PhysicsItemRenderer(Context arg) {
      super(arg);
   }

   public ItemEntityRenderState createRenderState() {
      return new PhysicsItemState();
   }

   public void extractRenderState(ItemEntity arg, ItemEntityRenderState arg2, float f) {
      super.extractRenderState(arg, arg2, f);
      if (arg2 instanceof PhysicsItemState usg2) {
         usg2.onGround = arg.onGround();
         usg2.inWater = arg.isInWater();
         usg2.id = arg.getId();
      }
   }

   public void submit(ItemEntityRenderState arg, PoseStack arg2, SubmitNodeCollector arg3, CameraRenderState arg4) {
      if (ItemPhysics.on() && arg instanceof PhysicsItemState usg2 && !arg.item.isEmpty()) {
         AABB box = arg.item.getModelBoundingBox();
         boolean flag = box.getZsize() <= 0.0625;
         float f = usg2.id * 137.508F % 360.0F;
         int i = Math.max(1, arg.count);
         arg2.pushPose();
         if (!usg2.onGround || usg2.inWater) {
            float f3 = arg.ageInTicks * (usg2.inWater ? 4.0F : 14.0F) * ItemPhysics.spin();
            arg2.translate(0.0F, (float)(-box.minY + 0.0625), 0.0F);
            arg2.mulPose(Axis.YP.rotationDegrees(f + f3));
            arg2.mulPose(Axis.XP.rotationDegrees(f3 * 0.8F));
         } else if (flag) {
            float f2 = (float)(box.getZsize() * 0.5) + (i - 1) * 0.046875F + 0.004F;
            arg2.translate(0.0F, f2, 0.0F);
            arg2.mulPose(Axis.YP.rotationDegrees(f));
            arg2.mulPose(Axis.XN.rotationDegrees(90.0F));
            arg2.translate((float)(-box.getCenter().x), (float)(-box.getCenter().y), 0.0F);
         } else {
            arg2.translate(0.0F, (float)(-box.minY), 0.0F);
            arg2.mulPose(Axis.YP.rotationDegrees(f));
         }

         ItemEntityRenderer.submitMultipleFromCount(arg2, arg3, arg.lightCoords, arg, this.random, box);
         arg2.popPose();
      } else {
         super.submit(arg, arg2, arg3, arg4);
      }
   }
}
