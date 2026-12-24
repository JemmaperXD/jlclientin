package jldlc.internal;

public final class SoulBatch {
   private final int firstIndex;
   private final int vertexCount;
   private final float red;
   private final float green;
   private final float blue;
   private final float alpha;
   private final float scanAmount;
   private final float sweepAmount;
   private final float flashAmount;
   private final float brokenAmount;

   public SoulBatch(int first, int count, float r, float g, float b, float a, float scan, float sweep, float flash, float broken) {
      this.firstIndex = first;
      this.vertexCount = count;
      this.red = r;
      this.green = g;
      this.blue = b;
      this.alpha = a;
      this.scanAmount = scan;
      this.sweepAmount = sweep;
      this.flashAmount = flash;
      this.brokenAmount = broken;
   }

   public int first() {
      return this.firstIndex;
   }

   public int count() {
      return this.vertexCount;
   }

   public float r() {
      return this.red;
   }

   public float g() {
      return this.green;
   }

   public float b() {
      return this.blue;
   }

   public float a() {
      return this.alpha;
   }

   public float scan() {
      return this.scanAmount;
   }

   public float sweep() {
      return this.sweepAmount;
   }

   public float flash() {
      return this.flashAmount;
   }

   public float broken() {
      return this.brokenAmount;
   }
}
