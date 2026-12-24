package jldlc.internal;

import jldlc.modules.render.TargetESP;

public final class TargetEspPalette {
   public final float vis;
   public final float hit;
   public final float size;
   final int fromColor;
   public final int toColor;
   final int hitColor;

   public TargetEspPalette(TargetESP targetESP, float f, float g) {
      this.vis = f;
      this.hit = g;
      this.size = (float)targetESP.size.get() * (0.7F + 0.3F * f);
      this.hitColor = targetESP.hitColor.color();
      this.fromColor = Colors.lerp(targetESP.color.color(), this.hitColor, g);
      this.toColor = Colors.lerp(targetESP.color.color2(), targetESP.hitColor.color2(), g);
   }

   public int at(float f) {
      return Colors.lerp(this.fromColor, this.toColor, f);
   }

   public int core(float f) {
      return Colors.lerp(this.fromColor, -1, f);
   }
}
