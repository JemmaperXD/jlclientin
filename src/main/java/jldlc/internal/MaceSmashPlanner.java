package jldlc.internal;

import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class MaceSmashPlanner {
   private static final float lpz = 0.9F;
   private final FallTrajectory fall = new FallTrajectory();
   private final EntityTrajectoryPredictor targetBoxes = new EntityTrajectoryPredictor();
   private final HitboxAimSampler aim = new HitboxAimSampler();
   private LivingEntity target;

   public FallTrajectory path() {
      return this.fall;
   }

   public void forget() {
      this.target = null;
   }

   public MaceSwingPlan plan(LocalPlayer arg, Level arg2, double d, List<LivingEntity> list, ToIntFunction<LivingEntity> toIntFunction, MaceAttackParams arg3) {
      this.fall.threshold(arg3.minFall(), arg3.maxFall());
      this.fall.predict(arg, arg2, d);
      if (!this.fall.smash(this.firstSmashTick())) {
         this.target = null;
         return null;
      } else {
         if (this.target != null && list.contains(this.target)) {
            MaceSwingPlan lpp2 = this.planFor(arg, arg2, this.target, toIntFunction.applyAsInt(this.target), arg3);
            if (lpp2 != null) {
               return lpp2;
            }
         }

         MaceSwingPlan lpp4 = null;
         double d2 = Double.MAX_VALUE;

         for (LivingEntity living : list) {
            if (living != this.target) {
               MaceSwingPlan lpp3 = this.planFor(arg, arg2, living, toIntFunction.applyAsInt(living), arg3);
               if (lpp3 != null) {
                  double d3 = this.targetBoxes.box(lpp3.tick()).distanceToSqr(lpp3.eye());
                  if (lpp4 == null || lpp3.tick() < lpp4.tick() || lpp3.tick() == lpp4.tick() && d3 < d2) {
                     lpp4 = lpp3;
                     d2 = d3;
                  }
               }
            }
         }

         if (lpp4 != null && lpp4.target() != this.target) {
            this.target = lpp4.target();
            this.aim.roll(arg3.spread());
            lpp4 = this.planFor(arg, arg2, this.target, toIntFunction.applyAsInt(this.target), arg3);
         }

         if (lpp4 == null) {
            this.target = null;
         }

         return lpp4;
      }
   }

   public Vec3 aimNow(Level arg, LocalPlayer arg2, LivingEntity arg3, double d) {
      return this.aim.resolve(arg, arg2, arg2.getEyePosition(), arg3.getBoundingBox(), d);
   }

   public void hit() {
      this.target = null;
   }

   private int firstSmashTick() {
      for (int i = 0; i < 40; i++) {
         if (this.fall.smash(i)) {
            return i;
         }
      }

      return -1;
   }

   private MaceSwingPlan planFor(LocalPlayer arg, Level arg2, LivingEntity arg3, int i, MaceAttackParams arg4) {
      this.targetBoxes.predict(arg3, arg2);
      MaceSwingPlan lpp2 = null;
      MaceSwingPlan lpp3 = null;

      for (int i2 = Math.max(0, i); i2 < 40; i2++) {
         if (this.fall.smash(i2)) {
            boolean flag = this.fall.safe(i2);
            if (flag || arg4.lateSmash() && lpp3 == null) {
               Vec3 vec = this.fall.eye(i2);
               AABB box2 = this.targetBoxes.box(i2);
               Vec3 vec2 = this.aim.resolve(arg2, arg, vec, box2, arg4.reach());
               if (vec2 != null && canTurn(arg4, vec, vec2, i2)) {
                  if (!flag) {
                     lpp3 = new MaceSwingPlan(arg3, i2, false, vec, vec2, box2);
                  } else {
                     boolean flag2 = arg4.crits() && charged(arg, i2) && (i2 >= 1 || !arg4.serverSprinting());
                     MaceSwingPlan lpp4 = new MaceSwingPlan(arg3, i2, flag2, vec, vec2, box2);
                     if (flag2 || !arg4.crits()) {
                        return lpp4;
                     }

                     if (lpp2 == null) {
                        lpp2 = lpp4;
                     }
                  }
               }
            }
         }
      }

      return lpp2 != null ? lpp2 : lpp3;
   }

   private static boolean canTurn(MaceAttackParams arg, Vec3 arg2, Vec3 arg3, int i) {
      double d = Mth.wrapDegrees(HitboxAimSampler.yaw(arg2, arg3) - arg.lookYaw());
      double d2 = HitboxAimSampler.pitch(arg2, arg3) - arg.lookPitch();
      return Math.sqrt(d * d + d2 * d2) <= arg.maxTurn() * (i + 1) + 0.5;
   }

   private static boolean charged(LocalPlayer arg, int i) {
      return arg.getAttackStrengthScale(0.5F + i) > 0.9F;
   }
}
