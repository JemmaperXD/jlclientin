package jldlc.internal;

import jldlc.util.LoaderInfo;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Base64.Decoder;
import java.util.Base64.Encoder;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class AeadCrypto {
   private static final String PREFIX = "v1|";
   private static final int IV_LENGTH = 12;
   private static final int TAG_BITS = 128;
   private static final Encoder urlEncoder = Base64.getUrlEncoder().withoutPadding();
   private static final Decoder urlDecoder = Base64.getUrlDecoder();
   private static final SecureRandom random = new SecureRandom();
   private static final byte[] MAGIC_ENCRYPTED = new byte[]{70, 50, 78, 49};
   private static final byte[] MAGIC_PLAIN = new byte[]{70, 50, 78, 48};

   private AeadCrypto() {
   }

   private static SecretKeySpec loadKey() {
      byte[] bs = LoaderInfo.encKey();
      return bs != null && bs.length == 32 ? new SecretKeySpec(bs, "AES") : null;
   }

   public static boolean armed() {
      return loadKey() != null;
   }

   public static String sealWith(byte[] bs, String string, String string2) {
      if (bs != null && bs.length == 32 && string2 != null) {
         try {
            byte[] bs2 = new byte[12];
            random.nextBytes(bs2);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(1, new SecretKeySpec(bs, "AES"), new GCMParameterSpec(128, bs2));
            cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
            byte[] bs3 = cipher.doFinal(string2.getBytes(StandardCharsets.UTF_8));
            return "v1|" + urlEncoder.encodeToString(bs2) + "|" + urlEncoder.encodeToString(bs3);
         } catch (Exception exception) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static String openWith(byte[] bs, String string, String string2) {
      if (bs != null && bs.length == 32 && string2 != null && string2.startsWith("v1|")) {
         int i = string2.indexOf(124, "v1|".length());
         if (i <= 0) {
            return null;
         } else {
            try {
               byte[] bs2 = urlDecoder.decode(string2.substring("v1|".length(), i));
               byte[] bs3 = urlDecoder.decode(string2.substring(i + 1));
               Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
               cipher.init(2, new SecretKeySpec(bs, "AES"), new GCMParameterSpec(128, bs2));
               cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
               return new String(cipher.doFinal(bs3), StandardCharsets.UTF_8);
            } catch (Exception exception) {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static byte[] sealBytes(String string, byte[] bs) {
      if (bs == null) {
         return null;
      } else {
         SecretKeySpec secretKeySpec = loadKey();
         if (secretKeySpec == null) {
            byte[] bs5 = new byte[MAGIC_PLAIN.length + bs.length];
            System.arraycopy(MAGIC_PLAIN, 0, bs5, 0, MAGIC_PLAIN.length);
            System.arraycopy(bs, 0, bs5, MAGIC_PLAIN.length, bs.length);
            return bs5;
         } else {
            try {
               byte[] bs2 = new byte[12];
               random.nextBytes(bs2);
               Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
               cipher.init(1, secretKeySpec, new GCMParameterSpec(128, bs2));
               cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
               byte[] bs3 = cipher.doFinal(bs);
               byte[] bs4 = new byte[MAGIC_ENCRYPTED.length + 12 + bs3.length];
               System.arraycopy(MAGIC_ENCRYPTED, 0, bs4, 0, MAGIC_ENCRYPTED.length);
               System.arraycopy(bs2, 0, bs4, MAGIC_ENCRYPTED.length, 12);
               System.arraycopy(bs3, 0, bs4, MAGIC_ENCRYPTED.length + 12, bs3.length);
               return bs4;
            } catch (Exception exception) {
               return null;
            }
         }
      }
   }

   public static byte[] openBytes(String string, byte[] bs) {
      if (bs != null && bs.length >= 4) {
         SecretKeySpec secretKeySpec = loadKey();
         if (hasPrefix(bs, MAGIC_PLAIN)) {
            return secretKeySpec == null ? Arrays.copyOfRange(bs, MAGIC_PLAIN.length, bs.length) : null;
         } else if (hasPrefix(bs, MAGIC_ENCRYPTED) && secretKeySpec != null && bs.length >= MAGIC_ENCRYPTED.length + 12 + 16) {
            try {
               Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
               cipher.init(2, secretKeySpec, new GCMParameterSpec(128, bs, MAGIC_ENCRYPTED.length, 12));
               cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
               int i = MAGIC_ENCRYPTED.length + 12;
               return cipher.doFinal(bs, i, bs.length - i);
            } catch (Exception exception) {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean hasPrefix(byte[] bs, byte[] cs) {
      for (int i = 0; i < cs.length; i++) {
         if (bs[i] != cs[i]) {
            return false;
         }
      }

      return true;
   }

   public static String seal(String string, String string2) {
      if (string2 == null) {
         return null;
      } else {
         SecretKeySpec secretKeySpec = loadKey();
         if (secretKeySpec == null) {
            return string2;
         } else {
            try {
               byte[] bs = new byte[12];
               random.nextBytes(bs);
               Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
               cipher.init(1, secretKeySpec, new GCMParameterSpec(128, bs));
               if (string != null) {
                  cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
               }

               byte[] bs2 = cipher.doFinal(string2.getBytes(StandardCharsets.UTF_8));
               return "v1|" + urlEncoder.encodeToString(bs) + "|" + urlEncoder.encodeToString(bs2);
            } catch (Exception exception) {
               return null;
            }
         }
      }
   }

   public static String open(String string, String string2) {
      if (string2 != null && !string2.isEmpty()) {
         SecretKeySpec secretKeySpec = loadKey();
         if (!string2.startsWith("v1|")) {
            return secretKeySpec == null ? string2 : null;
         } else if (secretKeySpec == null) {
            return null;
         } else {
            int i = string2.indexOf(124, "v1|".length());
            if (i <= 0) {
               return null;
            } else {
               try {
                  byte[] bs = urlDecoder.decode(string2.substring("v1|".length(), i));
                  byte[] bs2 = urlDecoder.decode(string2.substring(i + 1));
                  Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                  cipher.init(2, secretKeySpec, new GCMParameterSpec(128, bs));
                  if (string != null) {
                     cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
                  }

                  return new String(cipher.doFinal(bs2), StandardCharsets.UTF_8);
               } catch (Exception exception) {
                  return null;
               }
            }
         }
      } else {
         return string2;
      }
   }
}
