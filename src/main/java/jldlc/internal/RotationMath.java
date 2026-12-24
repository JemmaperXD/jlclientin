package jldlc.internal;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class RotationMath {
   private RotationMath() {
   }

   public static Vec3 getEyesPos(Entity arg) {
      return arg.position().add(0.0, arg.getEyeHeight(arg.getPose()), 0.0);
   }

   public static float[] calculateAngle(Vec3 arg) {
      Minecraft client = Minecraft.getInstance();
      return client.player == null ? new float[]{0.0F, 0.0F} : calculateAngle(getEyesPos(client.player), arg);
   }

   public static float[] calculateAngle(Vec3 arg, Vec3 arg2) {
      double d = arg2.x - arg.x;
      double d2 = (arg2.y - arg.y) * -1.0;
      double d3 = arg2.z - arg.z;
      double d4 = Mth.sqrt((float)(d * d + d3 * d3));
      float f = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(d3, d)) - 90.0);
      float f2 = (float)Mth.clamp(Mth.wrapDegrees(Math.toDegrees(Math.atan2(d2, d4))), -90.0, 90.0);
      return new float[]{f, f2};
   }
}
