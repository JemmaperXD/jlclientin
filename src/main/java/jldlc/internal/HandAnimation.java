package jldlc.internal;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;

public interface HandAnimation {
   boolean active();

   boolean handles(AbstractClientPlayer arg, InteractionHand arg2, ItemStack arg3);

   void apply(PoseStack arg, AbstractClientPlayer arg2, HumanoidArm arg3, InteractionHand arg4, float f, ItemStack arg5, float g);
}
