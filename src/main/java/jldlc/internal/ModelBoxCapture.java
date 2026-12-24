package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.EntityModel;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public final class ModelBoxCapture {
   private static final float PLAYER_SCALE = 0.9375F;

   private ModelBoxCapture() {
   }

   @Nullable
   static List<OrientedBox> capture(Minecraft arg, LivingEntity arg2, float f, double[] ds) {
      try {
         EntityRenderer entityRenderer = arg.getEntityRenderDispatcher().getRenderer(arg2);
         if (entityRenderer instanceof LivingEntityRenderer livingEntityRenderer) {
            if (entityRenderer.createRenderState(arg2, f) instanceof LivingEntityRenderState livingEntityRenderState) {
               EntityModel entityModel = livingEntityRenderer.getModel();
               setupAnim(entityModel, livingEntityRenderState);
               boolean flag = entityModel instanceof HumanoidModel;
               boolean flag2 = arg2 instanceof Player;
               PoseStack matrixStack = modelPose(livingEntityRenderState.scale, livingEntityRenderState.bodyRot, flag2 ? 0.9375F : 1.0F);
               ArrayList list = new ArrayList();
               entityModel.root()
                  .visit(
                     matrixStack,
                     (arg2x, string, i, arg3) -> {
                        if (!flag || string.lastIndexOf(47) <= 0) {
                           list.add(
                              createBox(
                                 arg2x.pose(),
                                 arg2x.normal(),
                                 arg3.minX,
                                 arg3.minY,
                                 arg3.minZ,
                                 arg3.maxX,
                                 arg3.maxY,
                                 arg3.maxZ,
                                 partThickness(arg2, string, flag)
                              )
                           );
                        }
                     }
                  );
               entityModel.resetPose();
               ds[0] = livingEntityRenderState.x;
               ds[1] = livingEntityRenderState.y;
               ds[2] = livingEntityRenderState.z;
               return !list.isEmpty() && list.size() <= 64 ? list : null;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (Throwable throwable) {
         return null;
      }
   }

   static List<OrientedBox> steve(float f, float g) {
      PoseStack matrixStack = modelPose(1.0F, f, 0.9375F * g);
      ArrayList list = new ArrayList();
      addBox(list, matrixStack, 0.0F, 0.0F, 0.0F, -4.0F, -8.0F, -4.0F, 4.0F, 0.0F, 4.0F);
      addBox(list, matrixStack, 0.0F, 0.0F, 0.0F, -4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 2.0F);
      addBox(list, matrixStack, -5.0F, 2.0F, 0.0F, -3.0F, -2.0F, -2.0F, 1.0F, 10.0F, 2.0F);
      addBox(list, matrixStack, 5.0F, 2.0F, 0.0F, -1.0F, -2.0F, -2.0F, 3.0F, 10.0F, 2.0F);
      addBox(list, matrixStack, -1.9F, 12.0F, 0.0F, -2.0F, 0.0F, -2.0F, 2.0F, 12.0F, 2.0F);
      addBox(list, matrixStack, 1.9F, 12.0F, 0.0F, -2.0F, 0.0F, -2.0F, 2.0F, 12.0F, 2.0F);
      return list;
   }

   private static void addBox(List<OrientedBox> list, PoseStack arg, float f, float g, float h, float i, float j, float k, float l, float m, float n) {
      arg.pushPose();
      arg.translate(f / 16.0F, g / 16.0F, h / 16.0F);
      Pose obj = arg.last();
      list.add(createBox(obj.pose(), obj.normal(), i, j, k, l, m, n, 0.6F));
      arg.popPose();
   }

   private static PoseStack modelPose(float f, float g, float h) {
      PoseStack matrixStack = new PoseStack();
      matrixStack.scale(f, f, f);
      matrixStack.mulPose(Axis.YP.rotationDegrees(180.0F - g));
      matrixStack.scale(-1.0F, -1.0F, 1.0F);
      matrixStack.scale(h, h, h);
      matrixStack.translate(0.0F, -1.501F, 0.0F);
      return matrixStack;
   }

   private static OrientedBox createBox(Matrix4f matrix4f, Matrix3f matrix3f, float f, float g, float h, float i, float j, float k, float l) {
      Matrix4f matrix4f2 = new Matrix4f(matrix4f).translate((f + i) / 32.0F, (g + j) / 32.0F, (h + k) / 32.0F);
      float f2 = l / 16.0F;
      return new OrientedBox(matrix4f2, new Matrix3f(matrix3f), (i - f) / 32.0F + f2, (j - g) / 32.0F + f2, (k - h) / 32.0F + f2);
   }

   private static float partThickness(LivingEntity arg, String string, boolean bl) {
      if (!bl) {
         return 0.35F;
      } else {
         EquipmentSlot equipmentSlot = switch (string) {
            case "/head" -> EquipmentSlot.HEAD;
            case "/body", "/right_arm", "/left_arm" -> EquipmentSlot.CHEST;
            case "/right_leg", "/left_leg" -> EquipmentSlot.LEGS;
            default -> null;
         };
         if (equipmentSlot == null) {
            return 0.6F;
         } else {
            boolean flag = !arg.getItemBySlot(equipmentSlot).isEmpty() || equipmentSlot == EquipmentSlot.LEGS && !arg.getItemBySlot(EquipmentSlot.FEET).isEmpty();
            return flag ? 1.1F : 0.6F;
         }
      }
   }

   private static void setupAnim(EntityModel arg, LivingEntityRenderState arg2) {
      arg.setupAnim(arg2);
   }
}
