package jldlc.internal;

import java.util.Optional;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext.Block;

public final class HitboxAimSampler {
   private static final double[] lerpCandidates = new double[]{0.0, 0.35, 0.6, 0.8, 1.0};
   private static final double lmg = 0.12;
   private final Random random = new Random();
   private double fracX = 0.5;
   private double fracY = 0.5;
   private double fracZ = 0.5;

   public void roll(double d) {
      double d2 = Mth.clamp(d, 0.0, 0.9);
      this.fracX = 0.5 + (this.random.nextDouble() - 0.5) * d2;
      this.fracY = 0.5 + (this.random.nextDouble() - 0.5) * d2;
      this.fracZ = 0.5 + (this.random.nextDouble() - 0.5) * d2;
   }

   public Vec3 on(AABB arg) {
      return new Vec3(
         Mth.lerp(this.fracX, arg.minX, arg.maxX),
         Mth.lerp(this.fracY, arg.minY, arg.maxY),
         Mth.lerp(this.fracZ, arg.minZ, arg.maxZ)
      );
   }

   public Vec3 resolve(Level arg, Entity arg2, Vec3 arg3, AABB arg4, double d) {
      Vec3 vec = this.on(arg4);
      if (arg4.contains(arg3)) {
         return vec;
      } else if (arg4.distanceToSqr(arg3) > d * d) {
         return null;
      } else {
         AABB box = arg4.deflate(
            Math.min(0.12, arg4.getXsize() * 0.25), Math.min(0.12, arg4.getYsize() * 0.25), Math.min(0.12, arg4.getZsize() * 0.25)
         );
         Vec3 vec2 = new Vec3(
            Mth.clamp(arg3.x, box.minX, box.maxX),
            Mth.clamp(arg3.y, box.minY, box.maxY),
            Mth.clamp(arg3.z, box.minZ, box.maxZ)
         );

         for (double d2 : lerpCandidates) {
            Vec3 vec3 = vec.lerp(vec2, d2);
            Vec3 vec4 = entry(arg4, arg3, vec3);
            if (vec4 != null && vec4.distanceToSqr(arg3) <= d * d && clear(arg, arg2, arg3, vec4)) {
               return vec3;
            }
         }

         return null;
      }
   }

   public static Vec3 entry(AABB arg, Vec3 arg2, Vec3 arg3) {
      if (arg.contains(arg2)) {
         return arg2;
      } else {
         Vec3 vec = arg2.add(arg3.subtract(arg2).scale(1.5));
         Optional opt = arg.clip(arg2, vec);
         return (Vec3)opt.orElse(null);
      }
   }

   public static boolean clear(Level arg, Entity arg2, Vec3 arg3, Vec3 arg4) {
      return arg.clip(new ClipContext(arg3, arg4, Block.OUTLINE, Fluid.NONE, arg2)).getType() == Type.MISS;
   }

   public static float yaw(Vec3 arg, Vec3 arg2) {
      return (float)(Mth.atan2(arg2.z - arg.z, arg2.x - arg.x) * 180.0F / (float)Math.PI) - 90.0F;
   }

   public static float pitch(Vec3 arg, Vec3 arg2) {
      double d = arg2.x - arg.x;
      double d2 = arg2.z - arg.z;
      return (float)(-(Mth.atan2(arg2.y - arg.y, Math.sqrt(d * d + d2 * d2)) * 180.0F / (float)Math.PI));
   }
}
