package jldlc.internal;

public final class SmoothDamp {
   private static final float vck = 1.7F;
   private final float speed;
   private float value;
   private float velocity;

   public SmoothDamp(float f, float g) {
      this.speed = f;
      this.value = g;
   }

   public SmoothDamp(float f) {
      this(f, 0.0F);
   }

   public float step(float f, float g) {
      if (g <= 0.0F) {
         return this.value;
      } else {
         g = Math.min(g, 0.1F);
         float f2 = this.speed * 1.7F;
         float f3 = f2 * g;
         float f4 = 1.0F / (1.0F + f3 + 0.48F * f3 * f3 + 0.235F * f3 * f3 * f3);
         float f5 = this.value - f;
         float f6 = (this.velocity + f2 * f5) * g;
         this.velocity = (this.velocity - f2 * f6) * f4;
         float f7 = f + (f5 + f6) * f4;
         if (f - this.value > 0.0F == f7 > f) {
            f7 = f;
            this.velocity = 0.0F;
         }

         this.value = f7;
         if (Math.abs(f - this.value) < 5.0E-4F && Math.abs(this.velocity) < 0.01F) {
            this.value = f;
            this.velocity = 0.0F;
         }

         return this.value;
      }
   }

   public float step(boolean bl, float f) {
      return this.step(bl ? 1.0F : 0.0F, f);
   }

   public float get() {
      return this.value;
   }

   public void set(float f) {
      this.value = f;
      this.velocity = 0.0F;
   }
}
