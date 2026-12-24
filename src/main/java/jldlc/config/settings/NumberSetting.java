package jldlc.config.settings;

import jldlc.internal.TextFormat;
import jldlc.internal.Localization;
import java.util.function.DoubleFunction;

public class NumberSetting extends Setting {
   private double value;
   private final double defaultValue;
   private final double min;
   private final double max;
   private final double step;
   private String suffixText = "";
   private boolean isUnit;
   private boolean asPercent;
   private DoubleFunction<String> formatter;

   public NumberSetting(String string, double d, double e, double f, double g) {
      super(string);
      this.min = e;
      this.max = f;
      this.step = g;
      this.set(d);
      this.defaultValue = this.value;
   }

   public double get() {
      return this.value;
   }

   public int getInt() {
      return (int)Math.round(this.value);
   }

   public double getMin() {
      return this.min;
   }

   public double getMax() {
      return this.max;
   }

   public double getStep() {
      return this.step;
   }

   public void set(double d) {
      if (d < this.min) {
         d = this.min;
      }

      if (d > this.max) {
         d = this.max;
      }

      if (this.step > 0.0) {
         d = this.min + Math.round((d - this.min) / this.step) * this.step;
      }

      this.value = d;
   }

   public NumberSetting suffix(String string) {
      this.suffixText = string;
      return this;
   }

   public NumberSetting unit(String string) {
      this.suffixText = string;
      this.isUnit = true;
      return this;
   }

   public double getDefault() {
      return this.defaultValue;
   }

   public void reset() {
      this.set(this.defaultValue);
   }

   public NumberSetting percent() {
      this.asPercent = true;
      return this;
   }

   public NumberSetting format(DoubleFunction<String> doubleFunction) {
      this.formatter = doubleFunction;
      return this;
   }

   public String display() {
      if (this.formatter != null) {
         return this.formatter.apply(this.value);
      } else if (this.asPercent) {
         return Math.round(this.value * 100.0) + "%";
      } else {
         String text;
         if (this.step >= 1.0) {
            text = String.valueOf(this.getInt());
         } else {
            int i = this.step >= 0.099999999 ? 1 : 2;
            text = TextFormat.fixed(this.value, i);
         }

         return this.suffixText.isEmpty() ? text : text + (this.isUnit ? "" : " ") + Localization.unit(this.suffixText);
      }
   }

   public double getFraction() {
      return this.max <= this.min ? 0.0 : (this.value - this.min) / (this.max - this.min);
   }

   public void setFromFraction(double d) {
      d = Math.max(0.0, Math.min(1.0, d));
      this.set(this.min + (this.max - this.min) * d);
   }
}
