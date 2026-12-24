package jldlc.internal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MaceSwingPlan {
   private final LivingEntity lpq;
   private final int lpr;
   private final boolean lps;
   private final Vec3 lpt;
   private final Vec3 lpu;
   private final AABB lpv;

   public MaceSwingPlan(LivingEntity target, int tick, boolean crit, Vec3 eye, Vec3 aim, AABB box) {
      this.lpq = target;
      this.lpr = tick;
      this.lps = crit;
      this.lpt = eye;
      this.lpu = aim;
      this.lpv = box;
   }

   public float yaw() {
      return HitboxAimSampler.yaw(this.lpt, this.lpu);
   }

   public float pitch() {
      return HitboxAimSampler.pitch(this.lpt, this.lpu);
   }

   public LivingEntity target() {
      return this.lpq;
   }

   public int tick() {
      return this.lpr;
   }

   public boolean crit() {
      return this.lps;
   }

   public Vec3 eye() {
      return this.lpt;
   }

   public Vec3 aim() {
      return this.lpu;
   }

   public AABB box() {
      return this.lpv;
   }
}
