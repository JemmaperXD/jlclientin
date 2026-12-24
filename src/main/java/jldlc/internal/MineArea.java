package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;

public final class MineArea {
   final int id;
   final int cx;
   final int cz;
   final int y0;
   final boolean armor;
   final String[] tiers;
   int tierAt;
   long refreshAt;
   final long period;
   final List<Entity> labels = new ArrayList<>();
   BlockPos warp;
   BlockPos spawn;
   int refreshes;
   int mined;
   int minedOres;
   int minedDiamonds;
   final List<String> events = new ArrayList<>();

   MineArea(int i, int j, int k, int l, boolean bl, long m, long n, String... strings) {
      this.id = i;
      this.cx = j;
      this.cz = k;
      this.y0 = l;
      this.armor = bl;
      this.refreshAt = m;
      this.period = n;
      this.tiers = strings;
   }

   boolean inMine(BlockPos arg) {
      return arg.getX() >= this.cx - 8
         && arg.getX() <= this.cx + 8
         && arg.getZ() >= this.cz - 8
         && arg.getZ() <= this.cz + 8
         && arg.getY() >= this.y0 - AutoMineSelfTest.MINE_DEPTH
         && arg.getY() <= this.y0 - 1;
   }

   String tier() {
      return this.tiers[this.tierAt % this.tiers.length];
   }
}
