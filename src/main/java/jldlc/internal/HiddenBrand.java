package jldlc.internal;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class HiddenBrand {
   private static final int SEED = (int)(System.nanoTime() ^ -1640531527L);
   private static final byte[] ENCODED_BYTES;

   private HiddenBrand() {
   }

   public static String get() {
      byte[] bs = new byte[ENCODED_BYTES.length];

      for (int i = 0; i < ENCODED_BYTES.length; i++) {
         bs[i] = (byte)(ENCODED_BYTES[i] ^ (byte)(SEED >>> (i & 3) * 8));
      }

      StringBuilder stringBuilder = new StringBuilder(bs.length * 2 - 1);

      for (int i2 = 0; i2 < bs.length; i2++) {
         if (i2 > 0) {
            stringBuilder.append('\u200c');
         }

         stringBuilder.append((char)(bs[i2] & 255));
      }

      Arrays.fill(bs, (byte)0);
      return stringBuilder.toString();
   }

   public static String getRaw() {
      byte[] bs = new byte[ENCODED_BYTES.length];

      for (int i = 0; i < ENCODED_BYTES.length; i++) {
         bs[i] = (byte)(ENCODED_BYTES[i] ^ (byte)(SEED >>> (i & 3) * 8));
      }

      return new String(bs, StandardCharsets.UTF_8);
   }

   static {
      byte[] bs = new byte[]{106, 108, 100, 108, 99};

      for (int i = 0; i < bs.length; i++) {
         bs[i] ^= (byte)(SEED >>> (i & 3) * 8);
      }

      ENCODED_BYTES = bs;
   }
}
