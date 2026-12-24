package jldlc.internal;

public final class SpringDamper {
   private static final float FIXED_STEP = 0.004166667F;
   private final float stiffness;
   private final float damping;
   private float position;
   private float velocity;
   private boolean started;

   public SpringDamper(float f, float g) {
      this.stiffness = f;
      this.damping = 2.0F * g * (float)Math.sqrt(f);
   }

   public float step(float f, float g) {
      if (!this.started) {
         this.set(f);
         return this.position;
      } else {
         float f2 = g;

         while (f2 > 0.0F) {
            float f3 = Math.min(f2, 0.004166667F);
            this.velocity = this.velocity + (this.stiffness * (f - this.position) - this.damping * this.velocity) * f3;
            this.position = this.position + this.velocity * f3;
            f2 -= f3;
         }

         if (Math.abs(f - this.position) < 0.005F && Math.abs(this.velocity) < 0.05F) {
            this.position = f;
            this.velocity = 0.0F;
         }

         return this.position;
      }
   }

   public float get() {
      return this.position;
   }

   public void set(float f) {
      this.position = f;
      this.velocity = 0.0F;
      this.started = true;
   }
}
