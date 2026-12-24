package jldlc.internal;

import net.minecraft.world.entity.HumanoidArm;
import com.mojang.blaze3d.vertex.PoseStack;

public interface HandPoseModifier {
   boolean active();

   void apply(PoseStack arg, HumanoidArm arg2);
}
