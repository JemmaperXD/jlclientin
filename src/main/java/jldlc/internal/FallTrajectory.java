package jldlc.internal;

import java.util.List;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class FallTrajectory {
   public static final int HORIZON = 40;
   public static final double SMASH_FALL = 1.52;
   private static final int lmo = 2;
   private static final int lmp = 43;
   private final double[] xs = new double[43];
   private final double[] ys = new double[43];
   private final double[] zs = new double[43];
   private final double[] falls = new double[43];
   private final boolean[] grounded = new boolean[43];
   private int landingTick = 43;
   private double minFall = 1.52;
   private double maxFall = Double.MAX_VALUE;

   public void threshold(double d) {
      this.threshold(d, Double.MAX_VALUE);
   }

   public void threshold(double d, double e) {
      this.minFall = Math.max(1.52, d);
      this.maxFall = Math.max(this.minFall + 0.25, e);
   }

   public double threshold() {
      return this.minFall;
   }

   public void predict(LocalPlayer arg, Level arg2, double d) {
      AABB box = arg.getBoundingBox();
      boolean flag = arg.onGround();
      double d2 = d;
      Vec3 vec = arg.getDeltaMovement();
      double d3 = vec.x;
      double d4 = vec.y;
      double d5 = vec.z;
      double d6 = arg.getEyeY() - arg.getY();
      double d7 = arg.getGravity();
      double d8 = 0.0;
      double d9 = 0.0;
      double d10 = arg.xxa;
      double d11 = arg.zza;
      double d12 = d10 * d10 + d11 * d11;
      if (d12 > 1.0E-7) {
         if (d12 > 1.0) {
            double d13 = Math.sqrt(d12);
            d10 /= d13;
            d11 /= d13;
         }

         double d17 = arg.isSprinting() ? 0.026 : 0.02;
         float f = arg.getYRot() * (float) (Math.PI / 180.0);
         double d14 = Mth.sin(f);
         double d16 = Mth.cos(f);
         d8 = (d10 * d16 - d11 * d14) * d17;
         d9 = (d11 * d16 + d10 * d14) * d17;
      }

      double d18 = arg.getX();
      double d19 = arg.getY();
      double d15 = arg.getZ();
      this.landingTick = 43;

      for (int i = 0; i < 43; i++) {
         this.xs[i] = d18;
         this.ys[i] = d19 + d6;
         this.zs[i] = d15;
         this.grounded[i] = flag;
         this.falls[i] = flag ? 0.0 : d2;
         if (flag) {
            if (this.landingTick == 43) {
               this.landingTick = i;
            }
         } else {
            if (Math.abs(d3) < 0.003) {
               d3 = 0.0;
            }

            if (Math.abs(d4) < 0.003) {
               d4 = 0.0;
            }

            if (Math.abs(d5) < 0.003) {
               d5 = 0.0;
            }

            d3 += d8;
            d5 += d9;
            Vec3 vec2 = Entity.collideBoundingBox(arg, new Vec3(d3, d4, d5), box, arg2, List.of());
            boolean flag2 = vec2.y != d4;
            flag = flag2 && d4 < 0.0;
            if (vec2.x != d3) {
               d3 = 0.0;
            }

            if (vec2.z != d5) {
               d5 = 0.0;
            }

            if (vec2.y > 0.0) {
               d2 = 0.0;
            } else if (vec2.y < 0.0) {
               d2 -= vec2.y;
            }

            if (flag) {
               d2 = 0.0;
            }

            box = box.move(vec2);
            d18 += vec2.x;
            d19 += vec2.y;
            d15 += vec2.z;
            if (flag2) {
               d4 = 0.0;
            }

            d4 = (d4 - d7) * 0.98;
            d3 *= 0.91;
            d5 *= 0.91;
         }
      }
   }

   public boolean smash(int i) {
      return i >= 0 && i < 40 && !this.grounded[i] && this.falls[i] > this.minFall && this.falls[i] <= this.maxFall;
   }

   public boolean safe(int i) {
      if (!this.smash(i)) {
         return false;
      } else {
         for (int i2 = 1; i2 <= 2; i2++) {
            if (this.grounded[i + i2]) {
               return false;
            }
         }

         return true;
      }
   }

   public Vec3 eye(int i) {
      int i2 = Mth.clamp(i, 0, 42);
      return new Vec3(this.xs[i2], this.ys[i2], this.zs[i2]);
   }

   public double fall(int i) {
      return this.falls[Mth.clamp(i, 0, 42)];
   }

   public int landing() {
      return this.landingTick;
   }

   public AABB sweep(LocalPlayer arg) {
      Vec3 vec = this.eye(39).subtract(this.eye(0));
      return arg.getBoundingBox().expandTowards(vec);
   }

   public static boolean environment(LocalPlayer arg, Level arg2) {
      return !arg.onClimbable()
         && !arg.isInWater()
         && !arg.isInLava()
         && !arg.isPassenger()
         && !arg.isFallFlying()
         && !arg.getAbilities().flying
         && !arg.isInPowderSnow
         && !arg.hasEffect(MobEffects.LEVITATION)
         && !arg.hasEffect(MobEffects.SLOW_FALLING)
         && arg2.getBlockStates(arg.getBoundingBox().deflate(1.0E-7)).noneMatch(FallTrajectory::isHazard);
   }

   private static boolean isHazard(BlockState arg) {
      return arg.is(Blocks.COBWEB) || arg.is(Blocks.SWEET_BERRY_BUSH) || arg.is(Blocks.POWDER_SNOW);
   }
}
