package jldlc.internal;

public final class WatermarkStatLine {
   String label = "";
   String value = "";
   String unit = "";
   int color;
   int dot;
   float wide;
   long wideAt;

   public WatermarkStatLine() {
   }

   float natural() {
      float f = HudManager.VALUE.width(this.value);
      if (!this.label.isEmpty()) {
         f += HudManager.SMALL.width(this.label) + 3.0F;
      }

      if (!this.unit.isEmpty()) {
         f += 2.0F + HudManager.SMALL.width(this.unit);
      }

      if (this.dot != 0) {
         f += 6.2F;
      }

      return f;
   }
}
