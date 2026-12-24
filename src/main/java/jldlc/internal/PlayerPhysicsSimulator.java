package jldlc.internal;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.floats.FloatArraySet;
import it.unimi.dsi.fastutil.floats.FloatArrays;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Direction.Axis;

public final class PlayerPhysicsSimulator {
   private static final double pxe = 0.98F;
   private static final double pxf = 0.98F;
   private final CollisionGetter level;
   private final Entity entity;
   private final float stepHeight;
   private final double movementSpeed;
   private final double airAccel;
   private final double jumpVelocity;
   private final double gravity;
   private final boolean sprinting;
   private AABB box;
   private double vx;
   private double vy;
   private double vz;
   private boolean onGround;
   private double intendedMotion;
   private double actualMotion;

   private PlayerPhysicsSimulator(CollisionGetter arg, Entity arg2, PlayerPhysicsState arg3, boolean bl) {
      this.level = arg;
      this.entity = arg2;
      this.sprinting = bl;
      this.stepHeight = arg3.stepHeight;
      this.movementSpeed = bl ? arg3.movementSpeed * 1.3 : arg3.movementSpeed;
      this.airAccel = bl ? 0.025999999 : 0.02;
      this.jumpVelocity = arg3.jumpVelocity;
      this.gravity = arg3.gravity;
      this.box = arg3.box;
      this.vx = arg3.vx;
      this.vy = arg3.vy;
      this.vz = arg3.vz;
      this.onGround = arg3.onGround;
   }

   public static WalkSimResult run(Player arg, float f, boolean bl, boolean bl2, int i) {
      return run(arg.level(), arg, PlayerPhysicsState.of(arg), f, bl, bl2, i);
   }

   public static WalkSimResult run(CollisionGetter arg, Entity arg2, PlayerPhysicsState arg3, float f, boolean bl, boolean bl2, int i) {
      PlayerPhysicsSimulator pxd2 = new PlayerPhysicsSimulator(arg, arg2, arg3, bl);
      double d = Math.toRadians(f);
      double d2 = -Math.sin(d);
      double d3 = Math.cos(d);
      double d4 = pxd2.centerX();
      double d5 = pxd2.centerZ();
      WalkSimResult pxa2 = new WalkSimResult();
      pxa2.startY = pxd2.box.minY;
      pxa2.maxY = pxd2.box.minY;
      pxa2.minY = pxd2.box.minY;

      for (int i2 = 0; i2 < i; i2++) {
         pxd2.simulateTick(d2, d3, bl2 && i2 == 0);
         if (pxa2.firstBlockTick < 0 && pxd2.intendedMotion > 0.02 && pxd2.actualMotion < pxd2.intendedMotion * 0.5) {
            pxa2.firstBlockTick = i2;
         }

         pxa2.maxY = Math.max(pxa2.maxY, pxd2.box.minY);
         pxa2.minY = Math.min(pxa2.minY, pxd2.box.minY);
      }

      pxa2.endX = pxd2.centerX();
      pxa2.endZ = pxd2.centerZ();
      pxa2.progress = (pxd2.centerX() - d4) * d2 + (pxd2.centerZ() - d5) * d3;
      pxa2.endY = pxd2.box.minY;
      pxa2.endOnGround = pxd2.onGround;
      return pxa2;
   }

   public static boolean jumpHelps(Player arg, float f, boolean bl, int i) {
      return jumpHelps(arg.level(), arg, PlayerPhysicsState.of(arg), f, bl, i);
   }

   public static boolean jumpHelps(CollisionGetter arg, Entity arg2, PlayerPhysicsState arg3, float f, boolean bl, int i) {
      WalkSimResult pxa2 = run(arg, arg2, arg3, f, bl, false, 12);
      if (!pxa2.blockedWithin(i)) {
         return false;
      } else {
         WalkSimResult pxa3 = run(arg, arg2, arg3, f, bl, true, 12);
         return pxa3.progress > pxa2.progress + 0.5;
      }
   }

   public static boolean reaches(Player arg, Vec3 arg2, boolean bl, int i) {
      return reaches(arg.level(), arg, PlayerPhysicsState.of(arg), arg2, bl, i);
   }

   public static boolean reaches(CollisionGetter arg, Entity arg2, PlayerPhysicsState arg3, Vec3 arg4, boolean bl, int i) {
      PlayerPhysicsSimulator pxd2 = new PlayerPhysicsSimulator(arg, arg2, arg3, bl);
      boolean flag = false;
      double d = Double.MAX_VALUE;
      int i2 = 0;

      for (int i3 = 0; i3 < i; i3++) {
         double d2 = arg4.x - pxd2.centerX();
         double d3 = arg4.z - pxd2.centerZ();
         double d4 = Math.hypot(d2, d3);
         if (d4 < 0.45 && pxd2.onGround && Math.abs(pxd2.box.minY - arg4.y) < 0.6) {
            return true;
         }

         if (d4 < d - 0.05) {
            d = d4;
            i2 = 0;
         } else if (++i2 > 8) {
            return false;
         }

         double d5 = d4 < 1.0E-4 ? 0.0 : d2 / d4;
         double d6 = d4 < 1.0E-4 ? 0.0 : d3 / d4;
         pxd2.simulateTick(d5, d6, flag);
         flag = pxd2.onGround && pxd2.intendedMotion > 0.02 && pxd2.actualMotion < pxd2.intendedMotion * 0.5;
      }

      return false;
   }

   private double centerX() {
      return (this.box.minX + this.box.maxX) * 0.5;
   }

   private double centerZ() {
      return (this.box.minZ + this.box.maxZ) * 0.5;
   }

   private void simulateTick(double d, double e, boolean bl) {
      if (Math.abs(this.vx) < 0.003) {
         this.vx = 0.0;
      }

      if (Math.abs(this.vy) < 0.003) {
         this.vy = 0.0;
      }

      if (Math.abs(this.vz) < 0.003) {
         this.vz = 0.0;
      }

      if (bl && this.onGround) {
         this.vy = Math.max(this.jumpVelocity, this.vy);
         if (this.sprinting) {
            this.vx += d * 0.2;
            this.vz += e * 0.2;
         }
      }

      float f = 1.0F;
      if (this.onGround) {
         BlockPos pos = BlockPos.containing(this.centerX(), this.box.minY - 0.500001, this.centerZ());
         f = this.level.getBlockState(pos).getBlock().getFriction();
      }

      double d2 = this.onGround ? this.movementSpeed * (0.21600002 / (f * f * f)) : this.airAccel;
      this.vx += d * 0.98F * d2;
      this.vz += e * 0.98F * d2;
      Vec3 vec = new Vec3(this.vx, this.vy, this.vz);
      Vec3 vec2 = this.collideWithStepUp(vec);
      this.box = this.box.move(vec2);
      boolean flag = Math.abs(vec2.x - vec.x) > 1.0E-7;
      boolean flag2 = Math.abs(vec2.z - vec.z) > 1.0E-7;
      boolean flag3 = Math.abs(vec2.y - vec.y) > 1.0E-7;
      this.onGround = flag3 && vec.y < 0.0;
      this.intendedMotion = vec.x * d + vec.z * e;
      this.actualMotion = vec2.x * d + vec2.z * e;
      if (flag) {
         this.vx = 0.0;
      }

      if (flag2) {
         this.vz = 0.0;
      }

      if (flag3) {
         this.vy = 0.0;
      }

      float f2 = f * 0.91F;
      this.vy = (this.vy - this.gravity) * 0.98F;
      this.vx *= f2;
      this.vz *= f2;
   }

   private Vec3 collideWithStepUp(Vec3 arg) {
      if (arg.lengthSqr() == 0.0) {
         return arg;
      } else {
         Vec3 vec = collide(arg, this.box, this.blockCollisions(this.box.expandTowards(arg)));
         boolean flag = arg.x != vec.x;
         boolean flag2 = arg.z != vec.z;
         boolean flag3 = arg.y != vec.y && arg.y < 0.0;
         if (!(this.stepHeight <= 0.0F) && (flag3 || this.onGround) && (flag || flag2)) {
            AABB box = flag3 ? this.box.move(0.0, vec.y, 0.0) : this.box;
            AABB box2 = box.expandTowards(arg.x, this.stepHeight, arg.z);
            if (!flag3) {
               box2 = box2.expandTowards(0.0, -1.0E-5, 0.0);
            }

            List list = this.blockCollisions(box2);
            FloatArraySet floatArraySet = new FloatArraySet(4);
            float f = (float)vec.y;

            for (VoxelShape voxelShape : (Iterable<VoxelShape>)(list)) {
               DoubleList doubleList = voxelShape.getCoords(Axis.Y);

               for (int i = 0; i < doubleList.size(); i++) {
                  float f2 = (float)(doubleList.getDouble(i) - box.minY);
                  if (!(f2 < 0.0F) && f2 != f) {
                     if (f2 > this.stepHeight) {
                        break;
                     }

                     floatArraySet.add(f2);
                  }
               }
            }

            float[] fs = floatArraySet.toFloatArray();
            FloatArrays.unstableSort(fs);

            for (float f3 : fs) {
               Vec3 vec2 = collide(new Vec3(arg.x, f3, arg.z), box, list);
               if (vec2.horizontalDistanceSqr() > vec.horizontalDistanceSqr()) {
                  return vec2.add(0.0, box.minY - this.box.minY, 0.0);
               }
            }

            return vec;
         } else {
            return vec;
         }
      }
   }

   private List<VoxelShape> blockCollisions(AABB arg) {
      ArrayList list = new ArrayList();

      for (VoxelShape voxelShape : this.level.getBlockCollisions(this.entity, arg)) {
         if (!voxelShape.isEmpty()) {
            list.add(voxelShape);
         }
      }

      return list;
   }

   private static Vec3 collide(Vec3 arg, AABB arg2, List<VoxelShape> list) {
      if (list.isEmpty()) {
         return arg;
      } else {
         double d = arg.x;
         double d2 = arg.y;
         double d3 = arg.z;
         if (d2 != 0.0) {
            d2 = Shapes.collide(Axis.Y, arg2, list, d2);
            if (d2 != 0.0) {
               arg2 = arg2.move(0.0, d2, 0.0);
            }
         }

         boolean flag = Math.abs(d) < Math.abs(d3);
         if (flag && d3 != 0.0) {
            d3 = Shapes.collide(Axis.Z, arg2, list, d3);
            if (d3 != 0.0) {
               arg2 = arg2.move(0.0, 0.0, d3);
            }
         }

         if (d != 0.0) {
            d = Shapes.collide(Axis.X, arg2, list, d);
            if (!flag && d != 0.0) {
               arg2 = arg2.move(d, 0.0, 0.0);
            }
         }

         if (!flag && d3 != 0.0) {
            d3 = Shapes.collide(Axis.Z, arg2, list, d3);
         }

         return new Vec3(d, d2, d3);
      }
   }
}
