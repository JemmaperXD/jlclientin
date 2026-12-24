package jldlc.internal;

import net.minecraft.world.phys.Vec3;

public final class MineBoardInfo {
   private final MineTier pzq;
   private final String pzr;
   private final int pzs;
   private final Vec3 pzt;

   public MineBoardInfo(MineTier tier, String tierWord, int seconds, Vec3 pos) {
      this.pzq = tier;
      this.pzr = tierWord;
      this.pzs = seconds;
      this.pzt = pos;
   }

   public MineTier tier() {
      return this.pzq;
   }

   public String tierWord() {
      return this.pzr;
   }

   public int seconds() {
      return this.pzs;
   }

   public Vec3 pos() {
      return this.pzt;
   }
}
