package jldlc.internal;

import net.minecraft.world.entity.Entity;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.HitResult.Type;

public final class PredictionRay {
   public final double[] pts = new double[726];
   public int n;
   public Type hit = Type.MISS;
   public double hitX;
   public double hitY;
   public double hitZ;
   public Direction face = Direction.UP;
   public Entity entity;
   public int ticks;

   public void add(double d, double e, double f) {
      this.pts[this.n * 3] = d;
      this.pts[this.n * 3 + 1] = e;
      this.pts[this.n * 3 + 2] = f;
      this.n++;
   }
}
