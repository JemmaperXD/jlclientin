package jldlc.internal;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class PlayerPhysicsState {
   public AABB box;
   public double vx;
   public double vy;
   public double vz;
   public boolean onGround;
   public boolean sprinting;
   public float stepHeight = 0.6F;
   public double movementSpeed = 0.1;
   public double jumpVelocity = 0.42F;
   public double gravity = 0.08;

   public static PlayerPhysicsState of(Player arg) {
      PlayerPhysicsState pwx2 = new PlayerPhysicsState();
      pwx2.box = arg.getBoundingBox();
      Vec3 vec = arg.getDeltaMovement();
      pwx2.vx = vec.x;
      pwx2.vy = vec.y;
      pwx2.vz = vec.z;
      pwx2.onGround = arg.onGround();
      pwx2.sprinting = arg.isSprinting();
      pwx2.stepHeight = arg.maxUpStep();
      double d = arg.getAttributeValue(Attributes.MOVEMENT_SPEED);
      pwx2.movementSpeed = arg.isSprinting() ? d / 1.3 : d;
      double d2 = arg.getAttributeValue(Attributes.JUMP_STRENGTH);
      MobEffectInstance statusEffectInstance = arg.getEffect(MobEffects.JUMP_BOOST);
      if (statusEffectInstance != null) {
         d2 += 0.1 * (statusEffectInstance.getAmplifier() + 1.0);
      }

      pwx2.jumpVelocity = d2;
      pwx2.gravity = arg.getGravity();
      return pwx2;
   }
}
