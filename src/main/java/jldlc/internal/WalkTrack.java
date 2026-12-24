package jldlc.internal;

public final class WalkTrack {
   public static final byte JUMP = 1;
   public static final byte DROP = 2;
   public static final byte WATER = 4;
   public static final byte CLIMB = 8;
   public final int n;
   public final float[] x;
   public final float[] y;
   public final float[] z;
   public final byte[] flag;
   public final float[] s;

   public WalkTrack(float[] fs, float[] gs, float[] hs, byte[] bs) {
      this.n = fs.length;
      this.x = fs;
      this.y = gs;
      this.z = hs;
      this.flag = bs;
      this.s = new float[this.n];

      for (int i = 1; i < this.n; i++) {
         this.s[i] = this.s[i - 1] + (float)Math.hypot(fs[i] - fs[i - 1], hs[i] - hs[i - 1]);
      }
   }

   public double length() {
      return this.n == 0 ? 0.0 : this.s[this.n - 1];
   }

   public int closest(double d, double e, double f, int i, int j, int k) {
      if (this.n == 0) {
         return 0;
      } else {
         int i2 = Math.max(0, i - j);
         int i3 = Math.min(this.n - 1, i + k);
         int i4 = Math.max(i2, Math.min(i3, i));
         double d2 = Double.MAX_VALUE;

         for (int i5 = i2; i5 <= i3; i5++) {
            double d3 = this.x[i5] - d;
            double d4 = this.z[i5] - f;
            double d5 = this.y[i5] - e;
            double d6 = d3 * d3 + d4 * d4 + d5 * d5 * 0.35;
            if (d6 < d2 - 1.0E-9) {
               d2 = d6;
               i4 = i5;
            }
         }

         return i4;
      }
   }

   public double project(double d, double e, int i) {
      if (this.n < 2) {
         return 0.0;
      } else {
         double d2 = this.s[i];
         double d3 = Double.MAX_VALUE;

         for (int i2 = Math.max(0, i - 1); i2 <= Math.min(this.n - 2, i); i2++) {
            double d4 = this.x[i2];
            double d5 = this.z[i2];
            double d6 = this.x[i2 + 1] - d4;
            double d7 = this.z[i2 + 1] - d5;
            double d8 = d6 * d6 + d7 * d7;
            double d9 = d8 < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, ((d - d4) * d6 + (e - d5) * d7) / d8));
            double d10 = d4 + d6 * d9 - d;
            double d11 = d5 + d7 * d9 - e;
            double d12 = d10 * d10 + d11 * d11;
            if (d12 < d3) {
               d3 = d12;
               d2 = this.s[i2] + (this.s[i2 + 1] - this.s[i2]) * d9;
            }
         }

         return d2;
      }
   }

   public int index(double d) {
      if (this.n == 0) {
         return 0;
      } else if (d <= 0.0) {
         return 0;
      } else if (d >= this.s[this.n - 1]) {
         return this.n - 1;
      } else {
         int i = 0;
         int i2 = this.n - 1;

         while (i2 - i > 1) {
            int i3 = i + i2 >>> 1;
            if (this.s[i3] <= d) {
               i = i3;
            } else {
               i2 = i3;
            }
         }

         return i;
      }
   }

   public void at(double d, double[] ds) {
      if (this.n == 0) {
         ds[0] = 0.0;
         ds[1] = 0.0;
         ds[2] = 0.0;
      } else if (this.n == 1 || d <= 0.0) {
         ds[0] = this.x[0];
         ds[1] = this.y[0];
         ds[2] = this.z[0];
      } else if (d >= this.s[this.n - 1]) {
         ds[0] = this.x[this.n - 1];
         ds[1] = this.y[this.n - 1];
         ds[2] = this.z[this.n - 1];
      } else {
         int i = this.index(d);
         double d2 = this.s[i + 1] - this.s[i];
         double d3 = d2 < 1.0E-9 ? 0.0 : (d - this.s[i]) / d2;
         ds[0] = this.x[i] + (this.x[i + 1] - this.x[i]) * d3;
         ds[1] = this.y[i] + (this.y[i + 1] - this.y[i]) * d3;
         ds[2] = this.z[i] + (this.z[i + 1] - this.z[i]) * d3;
      }
   }

   public double heading(double d) {
      if (this.n < 2) {
         return 0.0;
      } else {
         int i = Math.min(this.n - 2, this.index(d));
         int i2 = i + 1;

         while (i2 < this.n - 1 && this.s[i2] - this.s[i] < 0.4) {
            i2++;
         }

         while (i > 0 && this.s[i2] - this.s[i] < 0.4) {
            i--;
         }

         return yawOf(this.x[i2] - this.x[i], this.z[i2] - this.z[i]);
      }
   }

   public double lateral(double d, double e, double f) {
      if (this.n < 2) {
         return 0.0;
      } else {
         double[] ds = new double[3];
         this.at(f, ds);
         double d2 = Math.toRadians(this.heading(f));
         double d3 = d - ds[0];
         double d4 = e - ds[2];
         return d3 * Math.cos(d2) + d4 * Math.sin(d2);
      }
   }

   public double offset(double d, double e, double f) {
      double[] ds = new double[3];
      this.at(f, ds);
      return Math.hypot(d - ds[0], e - ds[2]);
   }

   public double next(double d, double e, byte b, double f, double[] ds) {
      int i = this.index(d);
      double d2 = d + e;

      for (int i2 = i; i2 < this.n && this.s[i2] <= d2; i2++) {
         if ((this.flag[i2] & b) != 0) {
            if (b == 1) {
               double d3 = this.y[i2] - f;

               for (int i3 = i2; i3 < this.n && this.s[i3] <= this.s[i2] + 1.6; i3++) {
                  d3 = Math.max(d3, this.y[i3] - f);
               }

               if (!(d3 < 0.55)) {
                  ds[0] = d3;
                  return Math.max(0.0, this.s[i2] - d);
               }
            } else {
               if (b != 2) {
                  ds[0] = 0.0;
                  return Math.max(0.0, this.s[i2] - d);
               }

               double d4 = this.y[i2];

               for (int i4 = i2; i4 < this.n && this.s[i4] <= this.s[i2] + 2.0; i4++) {
                  d4 = Math.min(d4, (double)this.y[i4]);
               }

               ds[0] = f - d4;
               if (!(ds[0] < 0.55)) {
                  return Math.max(0.0, this.s[i2] - d);
               }
            }
         }
      }

      ds[0] = 0.0;
      return -1.0;
   }

   public double flatAhead(double d, double e, double f) {
      int i = this.index(d);
      double d2 = d + e;

      for (int i2 = i; i2 < this.n && this.s[i2] <= d2; i2++) {
         if (Math.abs(this.y[i2] - f) > 0.55 || (this.flag[i2] & 15) != 0) {
            return this.s[i2] - d;
         }
      }

      return Math.min(e, this.length() - d);
   }

   public double bend(double d, double e) {
      if (this.n < 3) {
         return 0.0;
      } else {
         double d2 = this.heading(d);
         double d3 = 0.0;

         for (double d4 = 0.5; d4 <= e && !(d + d4 > this.length()); d4 += 0.5) {
            d3 = Math.max(d3, Math.abs(wrap(this.heading(d + d4) - d2)));
         }

         return d3;
      }
   }

   public static double yawOf(double d, double e) {
      return Math.toDegrees(Math.atan2(-d, e));
   }

   public static double wrap(double d) {
      double d2 = d % 360.0;
      if (d2 >= 180.0) {
         d2 -= 360.0;
      }

      if (d2 < -180.0) {
         d2 += 360.0;
      }

      return d2;
   }
}
