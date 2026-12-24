package jldlc.internal;

public final class TargetGlowStyle {
   public float fill;
   public float line;
   public float width;
   public float glow;
   public float spread;
   public float speed;
   boolean on;
   boolean shown;

   public TargetGlowStyle set(float f, float g, float h, float i, float j, float k) {
      this.fill = f;
      this.line = g;
      this.width = h;
      this.glow = i;
      this.spread = j;
      this.speed = k;
      return this;
   }

   boolean visible() {
      return this.shown && (this.fill > 0.004F || this.line > 0.004F && this.width > 0.05F || this.glow > 0.004F);
   }
}
