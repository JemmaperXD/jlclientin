package jldlc.internal;

import java.util.Random;

public final class ValueNoise2D {
   private final long seed;
   private final double cellSize;
   private final double amplitude;
   public final double wall;

   public ValueNoise2D(long l, double d, double e, double f) {
      this.seed = l;
      this.cellSize = d;
      this.amplitude = e;
      this.wall = f;
   }

   public static ValueNoise2D random(Random random) {
      return new ValueNoise2D(random.nextLong(), 4.5 + random.nextDouble() * 5.0, 0.18 + random.nextDouble() * 0.17, 0.6 + random.nextDouble() * 0.8);
   }

   public double at(int i, int j) {
      double d = i / this.cellSize;
      double d2 = j / this.cellSize;
      int i2 = (int)Math.floor(d);
      int i3 = (int)Math.floor(d2);
      double d3 = d - i2;
      double d4 = d2 - i3;
      d3 = d3 * d3 * (3.0 - 2.0 * d3);
      d4 = d4 * d4 * (3.0 - 2.0 * d4);
      double d5 = this.pqw(i2, i3);
      double d6 = this.pqw(i2 + 1, i3);
      double d7 = this.pqw(i2, i3 + 1);
      double d8 = this.pqw(i2 + 1, i3 + 1);
      double d9 = d5 + (d6 - d5) * d3 + (d7 - d5) * d4 + (d5 - d6 - d7 + d8) * d3 * d4;
      return 1.0 + this.amplitude * (d9 * 2.0 - 1.0);
   }

   private double pqw(int i, int j) {
      long l = this.seed ^ i * -7046029254386353131L ^ j * -4417276706812531889L;
      l ^= l >>> 31;
      l *= -4658895280553007687L;
      l ^= l >>> 29;
      return (l >>> 11) * 1.110223E-16F;
   }
}
