package jldlc.internal;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

public final class EntityTrajectoryPredictor {
   private static final int lql = 5;
   private static final double lqm = 0.08;
   private final AABB[] futureBoxes = new AABB[40];

   public void predict(Entity arg, Level arg2) {
      AABB box = arg.getBoundingBox();
      double d = arg.getX() - arg.xo;
      double d2 = arg.getY() - arg.yo;
      double d3 = arg.getZ() - arg.zo;
      boolean flag = arg.onGround();
      if (flag) {
         d2 = 0.0;
      } else {
         d2 = (d2 - 0.08) * 0.98;
      }

      for (int i = 0; i < this.futureBoxes.length; i++) {
         this.futureBoxes[i] = box;
         double d4 = i < 5 ? d : 0.0;
         double d5 = i < 5 ? d3 : 0.0;
         double d6 = flag ? 0.0 : d2;
         if (d4 != 0.0 || d6 != 0.0 || d5 != 0.0) {
            Vec3 vec = Entity.collideBoundingBox(arg, new Vec3(d4, d6, d5), box, arg2, List.of());
            if (!flag) {
               if (vec.y != d6 && d6 < 0.0) {
                  flag = true;
                  d2 = 0.0;
               } else {
                  d2 = (d2 - 0.08) * 0.98;
               }
            }

            box = box.move(vec);
         }
      }
   }

   public AABB box(int i) {
      return this.futureBoxes[Mth.clamp(i, 0, this.futureBoxes.length - 1)];
   }
}
