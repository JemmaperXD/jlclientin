package jldlc.internal;

public final class TextFormat {
   private static final long[] SCALE_FACTORS = new long[]{1L, 10L, 100L, 1000L, 10000L};

   private TextFormat() {
   }

   public static String fixed(double d, int i) {
      int i2 = Math.max(0, Math.min(4, i));
      long l = Math.round(Math.abs(d) * SCALE_FACTORS[i2]);
      StringBuilder stringBuilder = new StringBuilder(12);
      if (d < 0.0 && l != 0L) {
         stringBuilder.append('-');
      }

      stringBuilder.append(l / SCALE_FACTORS[i2]);
      if (i2 > 0) {
         stringBuilder.append('.');
         String text = Long.toString(l % SCALE_FACTORS[i2]);

         for (int i3 = text.length(); i3 < i2; i3++) {
            stringBuilder.append('0');
         }

         stringBuilder.append(text);
      }

      return stringBuilder.toString();
   }

   public static String clock(long l) {
      long l2 = Math.max(0L, l);
      StringBuilder stringBuilder = new StringBuilder(8);
      if (l2 >= 3600L) {
         stringBuilder.append(l2 / 3600L).append(':');
         twoDigits(stringBuilder, l2 / 60L % 60L);
      } else {
         stringBuilder.append(l2 / 60L);
      }

      stringBuilder.append(':');
      twoDigits(stringBuilder, l2 % 60L);
      return stringBuilder.toString();
   }

   public static String hoursMinutes(int i, int j) {
      StringBuilder stringBuilder = new StringBuilder(5);
      twoDigits(stringBuilder, i);
      stringBuilder.append(':');
      twoDigits(stringBuilder, j);
      return stringBuilder.toString();
   }

   private static void twoDigits(StringBuilder stringBuilder, long l) {
      if (l < 10L) {
         stringBuilder.append('0');
      }

      stringBuilder.append(l);
   }
}
