package jldlc.internal;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AuraTargetState {
   public static final int AHEAD = 16;
   public Entity target;
   public AABB box;
   public float yawToTarget;
   public float pitchToTarget;
   public boolean attackReady;
   public int strikeIn;
   public final Vec3[] eyeAt = new Vec3[16];
   public final Vec3[] targetAt = new Vec3[16];
}
