package jldlc.internal;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class BlockAimOption {
   private final BlockPos qdb;
   private final Vec3 qdc;
   private final int qdd;
   private final double[] qde;
   private final double qdf;
   private final float qdg;
   private final float qdh;

   public BlockAimOption(BlockPos pos, Vec3 point, int axis, double[] look, double turn, float yaw, float pitch) {
      this.qdb = pos;
      this.qdc = point;
      this.qdd = axis;
      this.qde = look;
      this.qdf = turn;
      this.qdg = yaw;
      this.qdh = pitch;
   }

   public BlockPos pos() {
      return this.qdb;
   }

   public Vec3 point() {
      return this.qdc;
   }

   public int axis() {
      return this.qdd;
   }

   public double[] look() {
      return this.qde;
   }

   public double turn() {
      return this.qdf;
   }

   public float yaw() {
      return this.qdg;
   }

   public float pitch() {
      return this.qdh;
   }
}
