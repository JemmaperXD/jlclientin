package jldlc.internal;

import org.jspecify.annotations.Nullable;

public final class BackdropLook {
   public float time;
   public float motion = 1.0F;
   public float zoom = 1.04F;
   public float panX;
   public float panY;
   public float blur;
   public float dim;
   public int tint = 16777215;
   public float tintAmount;
   public float grain = 1.5F;
   @Nullable
   public float[] fall;
   @Nullable
   public float[] shape;
   @Nullable
   public float[] pool;
   public float logoX = 0.5F;
   public float logoY = 0.5F;
   public float logoSize;

   public void logo(float f, float g, float h) {
      this.logoX = f;
      this.logoY = g;
      this.logoSize = h;
   }

   public void logoF(float f, float g, float h, float i) {
      this.logo(f - 0.016F * h / i, g - -0.011F * h, h);
   }
}
