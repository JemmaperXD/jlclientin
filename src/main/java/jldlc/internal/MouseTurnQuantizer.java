package jldlc.internal;

import net.minecraft.client.Minecraft;

public final class MouseTurnQuantizer {
   private static final Minecraft mc = Minecraft.getInstance();
   private double yawRemainder;
   private double pitchRemainder;

   private double mouseUnit() {
      double d = (Double)mc.options.sensitivity().get();
      double d2 = d * 0.6 + 0.2;
      double d3 = d2 * d2 * d2 * 1.2;
      return d3 * 0.15;
   }

   public float fix(float f, boolean bl) {
      double d = this.mouseUnit();
      double d2 = f + (bl ? this.yawRemainder : this.pitchRemainder);
      long l = Math.round(d2 / d);
      double d3 = l * d;
      double d4 = d2 - d3;
      if (bl) {
         this.yawRemainder = d4;
      } else {
         this.pitchRemainder = d4;
      }

      return (float)d3;
   }

   public void reset() {
      this.yawRemainder = 0.0;
      this.pitchRemainder = 0.0;
   }
}
