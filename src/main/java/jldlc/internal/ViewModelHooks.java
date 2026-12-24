package jldlc.internal;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;

public final class ViewModelHooks {
   private static HandPoseModifier poseHook;
   private static HandAnimation swingHook;

   private ViewModelHooks() {
   }

   public static void register(HandPoseModifier arg) {
      poseHook = arg;
   }

   public static void register(HandAnimation arg) {
      swingHook = arg;
   }

   static boolean changesHands() {
      return poseHook != null && poseHook.active() || swingHook != null && swingHook.active();
   }

   static void viewModel(PoseStack arg, HumanoidArm arg2) {
      if (poseHook != null && poseHook.active()) {
         poseHook.apply(arg, arg2);
      }
   }

   static boolean swings(AbstractClientPlayer arg, InteractionHand arg2, ItemStack arg3) {
      return swingHook != null && swingHook.active() && swingHook.handles(arg, arg2, arg3);
   }

   static void swing(PoseStack arg, AbstractClientPlayer arg2, HumanoidArm arg3, InteractionHand arg4, float f, ItemStack arg5, float g) {
      swingHook.apply(arg, arg2, arg3, arg4, f, arg5, g);
   }
}
