package jldlc.internal;

public final class AimAngleMath {
   private AimAngleMath() {
   }

   public static double wrap(double d) {
      double d2 = d % 360.0;
      if (d2 >= 180.0) {
         d2 -= 360.0;
      } else if (d2 < -180.0) {
         d2 += 360.0;
      }

      return d2;
   }

   public static double yawTo(double d, double e) {
      return Math.toDegrees(Math.atan2(e, d)) - 90.0;
   }

   public static double pitchTo(double d, double e) {
      return -Math.toDegrees(Math.atan2(d, e));
   }

   public static boolean aim(double d, double e, double f, double g, double h, double i, double j, double k, double l, double m, AimTargetWindow arg) {
      double d2 = g - d;
      double d3 = i - f;
      double d4 = Math.sqrt(d2 * d2 + d3 * d3);
      if (d4 < 0.08) {
         return false;
      } else {
         double d5 = -d3 / d4;
         double d6 = d2 / d4;
         double d7 = j * (Math.abs(d5) + Math.abs(d6));
         double d8 = g + d5 * l * d7;
         double d9 = i + d6 * l * d7;
         double d10 = h + m * k;
         double d11 = d8 - d;
         double d12 = d9 - f;
         arg.yaw = yawTo(d11, d12);
         arg.pitch = pitchTo(d10 - e, Math.sqrt(d11 * d11 + d12 * d12));
         double d13 = yawTo(d2 - d5 * d7, d3 - d6 * d7);
         double d14 = yawTo(d2 + d5 * d7, d3 + d6 * d7);
         arg.leftYawBound = Math.min(0.0, wrap(d13 - arg.yaw));
         arg.rightYawBound = Math.max(0.0, wrap(d14 - arg.yaw));
         arg.halfYawWidth = (arg.rightYawBound - arg.leftYawBound) * 0.5;
         double d15 = Math.max(0.1, d4 - j);
         arg.topPitchBound = Math.min(0.0, pitchTo(h + k - e, d15) - arg.pitch);
         arg.bottomPitchBound = Math.max(0.0, pitchTo(h - e, d15) - arg.pitch);
         arg.pitchHeight = arg.bottomPitchBound - arg.topPitchBound;
         double d16 = h + k * 0.5 - e;
         arg.dist = Math.sqrt(d4 * d4 + d16 * d16);
         return true;
      }
   }

   public static double hitU(double d, double e, double f, double g, double h, double i, double j) {
      double d2 = f - d;
      double d3 = g - e;
      double d4 = Math.sqrt(d2 * d2 + d3 * d3);
      if (d4 < 0.08) {
         return 0.0;
      } else {
         double d5 = -d3 / d4;
         double d6 = d2 / d4;
         double d7 = h * (Math.abs(d5) + Math.abs(d6));
         double d8 = ((i - f) * d5 + (j - g) * d6) / Math.max(0.001, d7);
         return Math.max(-1.0, Math.min(1.0, d8));
      }
   }

   public static double hitV(double d, double e, double f) {
      return Math.max(0.0, Math.min(1.0, (f - d) / Math.max(0.001, e)));
   }
}
