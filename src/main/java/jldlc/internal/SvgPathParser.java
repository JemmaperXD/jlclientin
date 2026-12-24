package jldlc.internal;

import java.awt.geom.Path2D.Float;

public final class SvgPathParser {
   private final String pathData;
   private int pos;

   private SvgPathParser(String string) {
      this.pathData = string;
   }

   static Float parse(String string) {
      return new SvgPathParser(string).parsePath();
   }

   private Float parsePath() {
      Float num = new Float();
      float f = 0.0F;
      float f2 = 0.0F;
      float f3 = 0.0F;
      float f4 = 0.0F;
      float f5 = 0.0F;
      float f6 = 0.0F;
      char ch = ' ';
      char ch2 = ' ';

      while (true) {
         this.skipSeparators();
         if (this.pos >= this.pathData.length()) {
            return num;
         }

         char ch3 = this.pathData.charAt(this.pos);
         if (Character.isLetter(ch3)) {
            ch2 = ch3;
            this.pos++;
         } else if (ch2 == 'M') {
            ch2 = 'L';
         } else if (ch2 == 'm') {
            ch2 = 'l';
         }

         boolean flag = Character.isLowerCase(ch2);
         float f7 = flag ? f : 0.0F;
         float f8 = flag ? f2 : 0.0F;
         switch (Character.toUpperCase(ch2)) {
            case 'A':
               float f17 = this.number();
               float f21 = this.number();
               float f24 = this.number();
               boolean flag4 = this.flag();
               boolean flag5 = this.flag();
               float f13 = f7 + this.number();
               float f14 = f8 + this.number();
               arc(num, f, f2, f17, f21, f24, flag4, flag5, f13, f14);
               f = f13;
               f2 = f14;
               f5 = f13;
               f6 = f14;
               break;
            case 'B':
            case 'D':
            case 'E':
            case 'F':
            case 'G':
            case 'I':
            case 'J':
            case 'K':
            case 'N':
            case 'O':
            case 'P':
            case 'R':
            case 'U':
            case 'W':
            case 'X':
            case 'Y':
            default:
               throw new IllegalArgumentException("bad path command '" + ch2 + "' in " + this.pathData);
            case 'C':
               float f16 = f7 + this.number();
               float f20 = f8 + this.number();
               float f23 = f7 + this.number();
               float f25 = f8 + this.number();
               f = f7 + this.number();
               f2 = f8 + this.number();
               num.curveTo(f16, f20, f23, f25, f, f2);
               f5 = f23;
               f6 = f25;
               break;
            case 'H':
               f = f7 + this.number();
               num.lineTo(f, f2);
               f5 = f;
               f6 = f2;
               break;
            case 'L':
               f = f7 + this.number();
               f2 = f8 + this.number();
               num.lineTo(f, f2);
               f5 = f;
               f6 = f2;
               break;
            case 'M':
               f = f7 + this.number();
               f2 = f8 + this.number();
               num.moveTo(f, f2);
               f3 = f;
               f4 = f2;
               f5 = f;
               f6 = f2;
               break;
            case 'Q':
               float f15 = f7 + this.number();
               float f19 = f8 + this.number();
               f = f7 + this.number();
               f2 = f8 + this.number();
               num.quadTo(f15, f19, f, f2);
               f5 = f15;
               f6 = f19;
               break;
            case 'S':
               boolean flag3 = "CcSs".indexOf(ch) >= 0;
               float f18 = flag3 ? 2.0F * f - f5 : f;
               float f22 = flag3 ? 2.0F * f2 - f6 : f2;
               float f11 = f7 + this.number();
               float f12 = f8 + this.number();
               f = f7 + this.number();
               f2 = f8 + this.number();
               num.curveTo(f18, f22, f11, f12, f, f2);
               f5 = f11;
               f6 = f12;
               break;
            case 'T':
               boolean flag2 = "QqTt".indexOf(ch) >= 0;
               float f9 = flag2 ? 2.0F * f - f5 : f;
               float f10 = flag2 ? 2.0F * f2 - f6 : f2;
               f = f7 + this.number();
               f2 = f8 + this.number();
               num.quadTo(f9, f10, f, f2);
               f5 = f9;
               f6 = f10;
               break;
            case 'V':
               f2 = f8 + this.number();
               num.lineTo(f, f2);
               f5 = f;
               f6 = f2;
               break;
            case 'Z':
               num.closePath();
               f = f3;
               f2 = f4;
               f5 = f3;
               f6 = f4;
         }

         ch = ch2;
      }
   }

   private void skipSeparators() {
      while (this.pos < this.pathData.length()) {
         char ch = this.pathData.charAt(this.pos);
         if (ch == ' ' || ch == ',' || ch == '\n' || ch == '\t') {
            this.pos++;
            continue;
         }
         break;
      }
   }

   private float number() {
      this.skipSeparators();
      int i = this.pos;
      if (this.pos < this.pathData.length() && (this.pathData.charAt(this.pos) == '-' || this.pathData.charAt(this.pos) == '+')) {
         this.pos++;
      }

      boolean flag = false;

      while (this.pos < this.pathData.length()) {
         char ch = this.pathData.charAt(this.pos);
         if (Character.isDigit(ch)) {
            this.pos++;
         } else {
            if (ch != '.' || flag) {
               break;
            }

            flag = true;
            this.pos++;
         }
      }

      if (i == this.pos) {
         throw new IllegalArgumentException("number expected at " + this.pos + " in " + this.pathData);
      } else {
         return java.lang.Float.parseFloat(this.pathData.substring(i, this.pos));
      }
   }

   private boolean flag() {
      this.skipSeparators();
      char ch = this.pathData.charAt(this.pos++);
      return ch == '1';
   }

   private static void arc(Float float_, float f, float g, float h, float i, float j, boolean bl, boolean bl2, float k, float l) {
      if (h != 0.0F && i != 0.0F && (f != k || g != l)) {
         h = Math.abs(h);
         i = Math.abs(i);
         double d = Math.toRadians(j);
         double d2 = Math.cos(d);
         double d3 = Math.sin(d);
         double d4 = (f - k) * 0.5;
         double d5 = (g - l) * 0.5;
         double d6 = d2 * d4 + d3 * d5;
         double d7 = -d3 * d4 + d2 * d5;
         double d8 = d6 * d6 / (h * h) + d7 * d7 / (i * i);
         if (d8 > 1.0) {
            double d9 = Math.sqrt(d8);
            h = (float)(h * d9);
            i = (float)(i * d9);
         }

         double d30 = h * h * i * i - h * h * d7 * d7 - i * i * d6 * d6;
         double d10 = h * h * d7 * d7 + i * i * d6 * d6;
         double d11 = (bl != bl2 ? 1 : -1) * Math.sqrt(Math.max(0.0, d30 / d10));
         double d12 = d11 * h * d7 / i;
         double d13 = -d11 * i * d6 / h;
         double d14 = d2 * d12 - d3 * d13 + (f + k) * 0.5;
         double d15 = d3 * d12 + d2 * d13 + (g + l) * 0.5;
         double d16 = (d6 - d12) / h;
         double d17 = (d7 - d13) / i;
         double d18 = (-d6 - d12) / h;
         double d19 = (-d7 - d13) / i;
         double d20 = Math.atan2(d17, d16);
         double d21 = Math.atan2(d16 * d19 - d17 * d18, d16 * d18 + d17 * d19);
         if (!bl2 && d21 > 0.0) {
            d21 -= Math.PI * 2;
         } else if (bl2 && d21 < 0.0) {
            d21 += Math.PI * 2;
         }

         int i2 = (int)Math.ceil(Math.abs(d21) / (Math.PI / 2) - 1.0E-6);
         double d22 = d21 / Math.max(1, i2);
         double d23 = 1.3333333333333333 * Math.tan(d22 / 4.0);

         for (int i3 = 0; i3 < i2; i3++) {
            double d24 = d20 + d22 * i3;
            double d25 = d24 + d22;
            double d26 = Math.cos(d24);
            double d27 = Math.sin(d24);
            double d28 = Math.cos(d25);
            double d29 = Math.sin(d25);
            double[] ds = ellipsePoint(d26 - d23 * d27, d27 + d23 * d26, h, i, d2, d3, d14, d15);
            double[] ds2 = ellipsePoint(d28 + d23 * d29, d29 - d23 * d28, h, i, d2, d3, d14, d15);
            double[] ds3 = ellipsePoint(d28, d29, h, i, d2, d3, d14, d15);
            float_.curveTo((float)ds[0], (float)ds[1], (float)ds2[0], (float)ds2[1], (float)ds3[0], (float)ds3[1]);
         }
      } else {
         float_.lineTo(k, l);
      }
   }

   private static double[] ellipsePoint(double d, double e, double f, double g, double h, double i, double j, double k) {
      double d2 = d * f;
      double d3 = e * g;
      return new double[]{h * d2 - i * d3 + j, i * d2 + h * d3 + k};
   }
}
