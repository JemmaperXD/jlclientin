package jldlc.internal;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;

public final class OreVein {
   final LongArrayList ores = new LongArrayList();
   double x;
   double y;
   double z;

   public OreVein() {
   }

   void center() {
      double d = 0.0;
      double d2 = 0.0;
      double d3 = 0.0;

      for (int i = 0; i < this.ores.size(); i++) {
         long l = this.ores.getLong(i);
         d += BlockPos.getX(l) + 0.5;
         d2 += BlockPos.getY(l) + 0.5;
         d3 += BlockPos.getZ(l) + 0.5;
      }

      int i2 = Math.max(1, this.ores.size());
      this.x = d / i2;
      this.y = d2 / i2;
      this.z = d3 / i2;
   }
}
