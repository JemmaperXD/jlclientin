package jldlc.internal;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;

public final class CustomHandRenderer extends ItemInHandRenderer {
   private static Field mainStackField;
   private static Field offStackField;
   private static Field mainHeightField;
   private static Field mainHeightOldField;
   private static Field offHeightField;
   private static Field offHeightOldField;
   private static Field vgq;
   private static MethodHandle renderItemHandle;
   private static boolean broken;
   private static boolean installedLogged;
   private static Field handRendererField;
   private static ItemInHandRenderer originalRenderer;
   private final Minecraft mc;
   private final ItemModelResolver itemModels;

   private CustomHandRenderer(Minecraft arg, EntityRenderDispatcher arg2, ItemModelResolver arg3) {
      super(arg, arg2, arg3);
      this.mc = arg;
      this.itemModels = arg3;
   }

   public static void ensureInstalled(Minecraft arg) {
      if (!broken && arg.gameRenderer != null) {
         try {
            Field field = handRendererField;
            if (field == null) {
               for (Field field2 : GameRenderer.class.getDeclaredFields()) {
                  if (!Modifier.isStatic(field2.getModifiers()) && field2.getType() == ItemInHandRenderer.class) {
                     field = field2;
                     break;
                  }
               }

               if (field == null) {
                  throw new IllegalStateException("no hand renderer in GameRenderer");
               }

               field.setAccessible(true);
               handRendererField = field;
            }

            Object obj = field.get(arg.gameRenderer);
            if (obj instanceof CustomHandRenderer) {
               return;
            }

            findFields();
            ItemInHandRenderer heldItemRenderer = (ItemInHandRenderer)obj;
            if (originalRenderer == null) {
               originalRenderer = heldItemRenderer;
            }
            ItemModelResolver itemModel = (ItemModelResolver)vgq.get(heldItemRenderer);
            CustomHandRenderer vgj2 = new CustomHandRenderer(arg, arg.getEntityRenderDispatcher(), itemModel);

            for (Field field3 : ItemInHandRenderer.class.getDeclaredFields()) {
               int i = field3.getModifiers();
               if (!Modifier.isStatic(i) && !Modifier.isFinal(i)) {
                  field3.setAccessible(true);
                  field3.set(vgj2, field3.get(heldItemRenderer));
               }
            }

            field.set(arg.gameRenderer, vgj2);
            if (!installedLogged) {
               installedLogged = true;
               System.out.println("hand renderer ready (view model, hand shaders)");
            }
         } catch (Throwable throwable) {
            broken = true;
            System.out.println("hand tweaks unavailable, the game's hands stay: " + throwable);
         }
      }
   }


   public static void restore(Minecraft arg) {
      try {
         if (handRendererField != null && arg != null && arg.gameRenderer != null && originalRenderer != null) {
            Object current = handRendererField.get(arg.gameRenderer);
            if (current instanceof CustomHandRenderer) {
               handRendererField.set(arg.gameRenderer, originalRenderer);
            }
         }
      } catch (Throwable ignored) {
      }
      originalRenderer = null;
   }

   private static void findFields() throws ReflectiveOperationException {
      if (renderItemHandle == null) {
         ArrayList list = new ArrayList();
         ArrayList list2 = new ArrayList();

         for (Field field : ItemInHandRenderer.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
               field.setAccessible(true);
               if (field.getType() == ItemStack.class) {
                  list.add(field);
               } else if (field.getType() == float.class) {
                  list2.add(field);
               } else if (field.getType() == ItemModelResolver.class) {
                  vgq = field;
               }
            }
         }

         if (list.size() == 2 && list2.size() == 4 && vgq != null) {
            mainStackField = (Field)list.get(0);
            offStackField = (Field)list.get(1);
            mainHeightField = (Field)list2.get(0);
            mainHeightOldField = (Field)list2.get(1);
            offHeightField = (Field)list2.get(2);
            offHeightOldField = (Field)list2.get(3);
            Method method3 = null;

            for (Method method2 : ItemInHandRenderer.class.getDeclaredMethods()) {
               Class[] class2 = method2.getParameterTypes();
               if (method2.getReturnType() == void.class
                  && class2.length == 10
                  && class2[0] == AbstractClientPlayer.class
                  && class2[3] == InteractionHand.class
                  && class2[5] == ItemStack.class
                  && class2[7] == PoseStack.class
                  && class2[8] == SubmitNodeCollector.class
                  && class2[9] == int.class) {
                  method3 = method2;
                  break;
               }
            }

            if (method3 == null) {
               throw new IllegalStateException("first-person item method not found");
            } else {
               method3.setAccessible(true);
               renderItemHandle = MethodHandles.lookup().unreflect(method3);
            }
         } else {
            throw new IllegalStateException("unexpected hand renderer layout: " + list.size() + " stacks, " + list2.size() + " floats");
         }
      }
   }

   public void renderHandsWithItems(float f, PoseStack arg, SubmitNodeCollector arg2, LocalPlayer arg3, int i) {
      if (!ViewModelHooks.changesHands()) {
         super.renderHandsWithItems(f, arg, arg2, arg3, i);
         HandFxRenderer.afterHands(arg3, f);
      } else {
         try {
            this.renderHandsCustom(f, arg, arg2, arg3, i);
         } catch (Throwable throwable) {
            broken = true;
            System.out.println("hand tweaks failed, back to the game's hands: " + throwable);
            super.renderHandsWithItems(f, arg, arg2, arg3, i);
         }

         HandFxRenderer.afterHands(arg3, f);
      }
   }

   private void renderHandsCustom(float f, PoseStack arg, SubmitNodeCollector arg2, LocalPlayer arg3, int i) throws Throwable {
      float f2 = arg3.getAttackAnim(f);
      InteractionHand hand = arg3.swingingArm != null ? arg3.swingingArm : InteractionHand.MAIN_HAND;
      float f3 = arg3.getXRot(f);
      float f4 = Mth.lerp(f, arg3.xBobO, arg3.xBob);
      float f5 = Mth.lerp(f, arg3.yBobO, arg3.yBob);
      arg.mulPose(Axis.XP.rotationDegrees((arg3.getViewXRot(f) - f4) * 0.1F));
      arg.mulPose(Axis.YP.rotationDegrees((arg3.getViewYRot(f) - f5) * 0.1F));
      boolean[] flags = visibleHands(arg3);
      ItemStack stack = (ItemStack)mainStackField.get(this);
      ItemStack stack2 = (ItemStack)offStackField.get(this);
      if (flags[0]) {
         float f6 = this.itemModels.swapAnimationScale(stack) * (1.0F - Mth.lerp(f, mainHeightOldField.getFloat(this), mainHeightField.getFloat(this)));
         this.renderOneHand(arg3, f, f3, InteractionHand.MAIN_HAND, hand == InteractionHand.MAIN_HAND ? f2 : 0.0F, stack, f6, arg, arg2, i);
      }

      if (flags[1]) {
         float f7 = this.itemModels.swapAnimationScale(stack2) * (1.0F - Mth.lerp(f, offHeightOldField.getFloat(this), offHeightField.getFloat(this)));
         this.renderOneHand(arg3, f, f3, InteractionHand.OFF_HAND, hand == InteractionHand.OFF_HAND ? f2 : 0.0F, stack2, f7, arg, arg2, i);
      }

      this.mc.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
      this.mc.renderBuffers().bufferSource().endBatch();
   }

   private void renderOneHand(AbstractClientPlayer arg, float f, float g, InteractionHand arg2, float h, ItemStack arg3, float i, PoseStack arg4, SubmitNodeCollector arg5, int j) throws Throwable {
      HumanoidArm arm = arg2 == InteractionHand.MAIN_HAND ? arg.getMainArm() : arg.getMainArm().getOpposite();
      boolean flag = arg3.is(Items.MACE);
      boolean flag2 = ViewModelHooks.swings(arg, arg2, arg3);
      arg4.pushPose();
      if (!flag) {
         ViewModelHooks.viewModel(arg4, arm);
      }

      if (flag2) {
         ViewModelHooks.swing(arg4, arg, arm, arg2, h, arg3, f);
      }

      renderItemHandle.invoke(
         (ItemInHandRenderer)this,
         (AbstractClientPlayer)arg,
         (float)f,
         (float)g,
         (InteractionHand)arg2,
         (float)(flag2 ? 0.0F : h),
         (ItemStack)arg3,
         (float)(flag2 && !flag ? 0.0F : i),
         (PoseStack)arg4,
         (SubmitNodeCollector)arg5,
         (int)j
      );
      arg4.popPose();
   }

   private static boolean[] visibleHands(LocalPlayer arg) {
      ItemStack stack = arg.getMainHandItem();
      ItemStack stack2 = arg.getOffhandItem();
      boolean flag = stack.is(Items.BOW) || stack2.is(Items.BOW);
      boolean flag2 = stack.is(Items.CROSSBOW) || stack2.is(Items.CROSSBOW);
      if (!flag && !flag2) {
         return new boolean[]{true, true};
      } else if (!arg.isUsingItem()) {
         return new boolean[]{true, !chargedCrossbow(stack)};
      } else {
         ItemStack stack3 = arg.getUseItem();
         InteractionHand hand = arg.getUsedItemHand();
         if (!stack3.is(Items.BOW) && !stack3.is(Items.CROSSBOW)) {
            boolean flag3 = hand == InteractionHand.MAIN_HAND && chargedCrossbow(stack2);
            return new boolean[]{true, !flag3};
         } else {
            return new boolean[]{hand == InteractionHand.MAIN_HAND, hand == InteractionHand.OFF_HAND};
         }
      }
   }

   private static boolean chargedCrossbow(ItemStack arg) {
      return arg.is(Items.CROSSBOW) && CrossbowItem.isCharged(arg);
   }
}
