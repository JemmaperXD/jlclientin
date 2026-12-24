package jldlc.internal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class MineBlockHit {
   private final BlockPos pos;
   private final Direction side;
   private final Vec3 point;
   private final byte cell;

   public MineBlockHit(BlockPos pos, Direction side, Vec3 point, byte cell) {
      this.pos = pos;
      this.side = side;
      this.point = point;
      this.cell = cell;
   }

   public BlockPos pos() {
      return this.pos;
   }

   public Direction side() {
      return this.side;
   }

   public Vec3 point() {
      return this.point;
   }

   public byte cell() {
      return this.cell;
   }
}
