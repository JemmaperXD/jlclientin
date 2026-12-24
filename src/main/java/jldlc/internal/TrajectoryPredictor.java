package jldlc.internal;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class TrajectoryPredictor {
   static final int HORIZON = 20;
   private static final double MIN_Y_VELOCITY = 0.003;
   private static final double MIN_MOVE_SQ = 4.0E-8;
   private static final double MAX_MOVE_SQ = 16.0;
   private final VerticalMotionState liveState = new VerticalMotionState();
   private final VerticalMotionState simState = new VerticalMotionState();
   private LocalPlayer player;
   private double lastX;
   private double lastY;
   private double lastZ;
   private float lastYaw;
   private float lastPitch;
   private boolean lastOnGround;
   private final boolean[] critFlags = new boolean[20];
   private final boolean[] safeCritFlags = new boolean[20];
   private final boolean[] airFlags = new boolean[20];
   private final boolean[] groundFlags = new boolean[20];
   private final double[] fallDistances = new double[20];
   private final double[] offsetX = new double[20];
   private final double[] offsetY = new double[20];
   private final double[] offsetZ = new double[20];

   public void sync(LocalPlayer arg) {
      this.player = arg;
      this.lastX = arg.getX();
      this.lastY = arg.getY();
      this.lastZ = arg.getZ();
      this.lastYaw = arg.getYRot();
      this.lastPitch = arg.getXRot();
      this.lastOnGround = arg.onGround();
      this.liveState.ground = this.lastOnGround;
      this.liveState.velocity = this.lastOnGround ? -arg.getGravity() * 0.98 : arg.getDeltaMovement().y;
      this.liveState.fall = 0.0;
   }

   public void afterMove(LocalPlayer arg, Level arg2) {
      if (arg != this.player) {
         this.sync(arg);
      } else {
         double d = arg.getX() - this.lastX;
         double d2 = arg.getY() - this.lastY;
         double d3 = arg.getZ() - this.lastZ;
         double d4 = d * d + d2 * d2 + d3 * d3;
         if (!(d4 > 16.0) && !arg.isPassenger()) {
            boolean flag = arg.onGround();
            boolean flag2 = d4 > 4.0E-8;
            boolean flag3 = arg.getYRot() != this.lastYaw || arg.getXRot() != this.lastPitch;
            if (flag2 || flag3 || flag != this.lastOnGround) {
               this.liveState.receive(flag2 ? d2 : 0.0, flag, PlayerFallPredictor.jumpVelocity(arg, arg2), arg.isInWater());
               if (flag2) {
                  this.lastX = arg.getX();
                  this.lastY = arg.getY();
                  this.lastZ = arg.getZ();
               }

               if (flag3) {
                  this.lastYaw = arg.getYRot();
                  this.lastPitch = arg.getXRot();
               }

               this.lastOnGround = flag;
            }

            this.liveState.tick(arg, arg2, arg.getBoundingBox(), arg.getGravity());
         } else {
            this.sync(arg);
         }
      }
   }

   public void predict(LocalPlayer arg, Level arg2, boolean bl, int i, boolean bl2) {
      AABB box = arg.getBoundingBox();
      boolean flag = arg.onGround();
      Vec3 vec = arg.getDeltaMovement();
      double d = vec.x;
      double d2 = vec.y;
      double d3 = vec.z;
      double d4 = arg.xxa;
      double d5 = arg.zza;
      double d6 = d4 * d4 + d5 * d5;
      if (d6 < 1.0E-7) {
         d4 = 0.0;
         d5 = 0.0;
      } else if (d6 > 1.0) {
         double d7 = Math.sqrt(d6);
         d4 /= d7;
         d5 /= d7;
      }

      float f3 = arg.getYRot() * (float) (Math.PI / 180.0);
      double d8 = Mth.sin(f3);
      double d9 = Mth.cos(f3);
      double d10 = d4 * d9 - d5 * d8;
      double d11 = d5 * d9 + d4 * d8;
      if (flag && arg.isShiftKeyDown()) {
         d = 0.0;
         d3 = 0.0;
         d10 = 0.0;
         d11 = 0.0;
      }

      float f = arg2.getBlockState(arg.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
      double d12 = arg.getSpeed() * (0.21600002 / (f * f * f));
      double d13 = arg.isSprinting() ? 0.026 : 0.02;
      boolean flag2 = arg.isSprinting();
      double d14 = arg.getGravity();
      float f2 = PlayerFallPredictor.jumpVelocity(arg, arg2);
      int i2 = bl2 ? 0 : i;
      boolean flag3 = arg.isInWater();
      this.simState.copy(this.liveState);
      double d15 = 0.0;
      double d16 = 0.0;
      double d17 = 0.0;

      for (int i3 = 0; i3 < 20; i3++) {
         this.airFlags[i3] = !flag;
         this.groundFlags[i3] = this.simState.ground;
         this.fallDistances[i3] = this.simState.fall;
         this.critFlags[i3] = this.simState.fall > 0.0 && !this.simState.ground;
         this.safeCritFlags[i3] = this.critFlags[i3] && !this.simState.groundsLater(arg, arg2, box, d14);
         this.offsetX[i3] = d15;
         this.offsetY[i3] = d16;
         this.offsetZ[i3] = d17;
         if (i2 > 0) {
            i2--;
         }

         if (Math.abs(d2) < 0.003) {
            d2 = 0.0;
         }

         if (d * d + d3 * d3 < 9.0E-6) {
            d = 0.0;
            d3 = 0.0;
         }

         if (bl) {
            if (flag && i2 == 0 && f2 > 1.0E-5F) {
               d2 = Math.max((double)f2, d2);
               i2 = bl2 ? 0 : 10;
               if (flag2) {
                  d -= d8 * 0.2;
                  d3 += d9 * 0.2;
               }
            }
         } else {
            i2 = 0;
         }

         boolean flag4 = flag;
         double d18 = flag ? d12 : d13;
         d += d10 * d18;
         d3 += d11 * d18;
         Vec3 vec2 = Entity.collideBoundingBox(arg, new Vec3(d, d2, d3), box, arg2, List.of());
         boolean flag5 = vec2.y != d2;
         flag = flag5 && d2 < 0.0;
         if (vec2.x != d) {
            d = 0.0;
         }

         if (vec2.z != d3) {
            d3 = 0.0;
         }

         box = box.move(vec2);
         d15 += vec2.x;
         d16 += vec2.y;
         d17 += vec2.z;
         if (flag5) {
            d2 = 0.0;
         }

         d2 = (d2 - d14) * 0.98;
         double d19 = (flag4 ? f : 1.0) * 0.91;
         d *= d19;
         d3 *= d19;
         this.simState.receive(vec2.y, flag, f2, flag3);
         this.simState.tick(arg, arg2, box, d14);
      }
   }

   public boolean critAt(int i) {
      return i >= 0 && i < 20 && this.critFlags[i];
   }

   public boolean safeAt(int i) {
      return i >= 0 && i < 20 && this.safeCritFlags[i];
   }

   public boolean airAt(int i) {
      return i >= 0 && i < 20 && this.airFlags[i];
   }

   public boolean serverGroundAt(int i) {
      return i >= 0 && i < 20 && this.groundFlags[i];
   }

   public double fallAt(int i) {
      return i >= 0 && i < 20 ? this.fallDistances[i] : 0.0;
   }

   public boolean landsWithin(int i, int j) {
      if (!this.airAt(i)) {
         return false;
      } else {
         for (int i2 = 1; i2 <= j && i + i2 < 20; i2++) {
            if (!this.airFlags[i + i2]) {
               return true;
            }
         }

         return false;
      }
   }

   public Vec3 offsetAt(int i) {
      int i2 = Math.max(0, Math.min(19, i));
      return new Vec3(this.offsetX[i2], this.offsetY[i2], this.offsetZ[i2]);
   }

   public static double collideVertical(Entity arg, Level arg2, AABB arg3, double d) {
      return Entity.collideBoundingBox(arg, new Vec3(0.0, d, 0.0), arg3, arg2, List.of()).y;
   }
}
