package jldlc.internal;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.client.player.LocalPlayer;

public final class PlayerFallPredictor {
   static final int HORIZON = 20;
   static final double SMASH_FALL = 1.52;
   private static final int ksq = 2;
   private static final int ksr = 22;
   private final boolean[] falling = new boolean[22];
   private final boolean[] onGround = new boolean[22];
   private final double[] fallDistance = new double[22];
   private final double[] offsetX = new double[22];
   private final double[] offsetY = new double[22];
   private final double[] offsetZ = new double[22];

   public void predict(LocalPlayer arg, Level arg2, boolean bl, int i, boolean bl2, double d) {
      AABB box = arg.getBoundingBox();
      boolean flag = arg.onGround();
      double d2 = d;
      double d3 = arg.getDeltaMovement().y;
      double d4 = arg.getX() - arg.xo;
      double d5 = arg.getZ() - arg.zo;
      if (flag && arg.isShiftKeyDown()) {
         d4 = 0.0;
         d5 = 0.0;
      }

      double d6 = arg.getGravity();
      float f = jumpVelocity(arg, arg2);
      int i2 = bl2 ? 0 : i;
      double d7 = 0.0;
      double d8 = 0.0;
      double d9 = 0.0;

      for (int i3 = 0; i3 < 22; i3++) {
         this.falling[i3] = d2 > 0.0 && !flag;
         this.onGround[i3] = flag;
         this.fallDistance[i3] = flag ? 0.0 : d2;
         this.offsetX[i3] = d7;
         this.offsetY[i3] = d8;
         this.offsetZ[i3] = d9;
         if (i2 > 0) {
            i2--;
         }

         if (Math.abs(d3) < 0.003) {
            d3 = 0.0;
         }

         if (bl) {
            if (flag && i2 == 0 && f > 1.0E-5F) {
               d3 = Math.max((double)f, d3);
               i2 = bl2 ? 0 : 10;
            }
         } else {
            i2 = 0;
         }

         Vec3 vec = Entity.collideBoundingBox(arg, new Vec3(d4, d3, d5), box, arg2, List.of());
         boolean flag2 = vec.y != d3;
         flag = flag2 && d3 < 0.0;
         if (vec.x != d4) {
            d4 = 0.0;
         }

         if (vec.z != d5) {
            d5 = 0.0;
         }

         if (vec.y > 0.0) {
            d2 = 0.0;
         } else if (vec.y < 0.0) {
            d2 -= vec.y;
         }

         if (flag) {
            d2 = 0.0;
         }

         box = box.move(vec);
         d7 += vec.x;
         d8 += vec.y;
         d9 += vec.z;
         if (flag2) {
            d3 = 0.0;
         }

         d3 = (d3 - d6) * 0.98;
      }
   }

   public boolean critAt(int i) {
      return !this.rawCritAt(i) ? false : !this.landsSoon(i) || this.landsWithinHorizon(i);
   }

   private boolean landsSoon(int i) {
      for (int i2 = 1; i2 <= 2; i2++) {
         if (this.onGround[i + i2]) {
            return true;
         }
      }

      return false;
   }

   private boolean landsWithinHorizon(int i) {
      int i2 = i;

      while (i2 > 0 && !this.onGround[i2 - 1]) {
         i2--;
      }

      for (int i3 = i2; i3 < 20; i3++) {
         if (this.onGround[i3]) {
            return true;
         }

         if (this.falling[i3] && !this.landsSoon(i3)) {
            return false;
         }
      }

      return false;
   }

   public boolean rawCritAt(int i) {
      return i >= 0 && i < 20 && this.falling[i];
   }

   public double fallAt(int i) {
      return i >= 0 && i < 20 ? this.fallDistance[i] : 0.0;
   }

   public boolean smashAt(int i) {
      return i >= 0 && i < 20 && !this.onGround[i] && this.fallDistance[i] > 1.52;
   }

   public Vec3 offsetAt(int i) {
      int i2 = Math.max(0, Math.min(19, i));
      return new Vec3(this.offsetX[i2], this.offsetY[i2], this.offsetZ[i2]);
   }

   public static double headroom(LocalPlayer arg, Level arg2, double d) {
      return Entity.collideBoundingBox(arg, new Vec3(0.0, d, 0.0), arg.getBoundingBox(), arg2, List.of()).y;
   }

   static float jumpVelocity(LocalPlayer arg, Level arg2) {
      float f = arg2.getBlockState(arg.blockPosition()).getBlock().getJumpFactor();
      float f2 = arg2.getBlockState(arg.getBlockPosBelowThatAffectsMyMovement()).getBlock().getJumpFactor();
      float f3 = f == 1.0F ? f2 : f;
      return (float)arg.getAttributeValue(Attributes.JUMP_STRENGTH) * f3 + arg.getJumpBoostPower();
   }
}
