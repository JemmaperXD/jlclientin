package jldlc.internal;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Base64.Decoder;
import java.util.Base64.Encoder;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class PartyCrypto {
   public static final SecureRandom RANDOM = new SecureRandom();
   private static final Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
   private static final Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
   private static final byte[] KDF_INFO = "jldlc-party-box-v1".getBytes(StandardCharsets.UTF_8);

   private PartyCrypto() {
   }

   public static KeyPair generate() throws GeneralSecurityException {
      return KeyPairGenerator.getInstance("X25519").generateKeyPair();
   }

   public static PrivateKey privateKey(String string) throws GeneralSecurityException {
      return KeyFactory.getInstance("X25519").generatePrivate(new PKCS8EncodedKeySpec(BASE64_URL_DECODER.decode(string)));
   }

   public static PublicKey publicKey(String string) throws GeneralSecurityException {
      return KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(BASE64_URL_DECODER.decode(string)));
   }

   public static String b64(byte[] bs) {
      return BASE64_URL_ENCODER.encodeToString(bs);
   }

   public static byte[] unb64(String string) {
      return BASE64_URL_DECODER.decode(string);
   }

   public static byte[] randomKey() {
      byte[] bs = new byte[32];
      RANDOM.nextBytes(bs);
      return bs;
   }

   public static String fingerprint(String string) {
      try {
         byte[] bs = MessageDigest.getInstance("SHA-256")
            .digest(("jldlc-fp|" + string).getBytes(StandardCharsets.UTF_8));
         long l = (bs[0] & 255L) << 32 | (bs[1] & 255L) << 24 | (bs[2] & 255L) << 16 | (bs[3] & 255L) << 8 | bs[4] & 255L;
         String text = String.format("%08d", l % 100000000L);
         return text.substring(0, 4) + " " + text.substring(4);
      } catch (GeneralSecurityException generalSecurityException) {
         return "????";
      }
   }

   public static byte[] boxKey(PrivateKey privateKey, String string, String string2) throws GeneralSecurityException {
      KeyAgreement keyAgreement = KeyAgreement.getInstance("X25519");
      keyAgreement.init(privateKey);
      keyAgreement.doPhase(publicKey(string2), true);
      byte[] bs = keyAgreement.generateSecret();
      boolean flag = true;

      for (byte b : bs) {
         if (b != 0) {
            flag = false;
            break;
         }
      }

      if (flag) {
         throw new GeneralSecurityException("weak key");
      } else {
         String text = string.compareTo(string2) < 0 ? string : string2;
         String text2 = text.equals(string) ? string2 : string;
         byte[] bs2 = deriveKey(bs, KDF_INFO, (text + "|" + text2).getBytes(StandardCharsets.UTF_8));
         Arrays.fill(bs, (byte)0);
         return bs2;
      }
   }

   public static String seal(byte[] bs, String string, byte[] cs) throws GeneralSecurityException {
      byte[] bs2 = new byte[12];
      RANDOM.nextBytes(bs2);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(1, new SecretKeySpec(bs, "AES"), new GCMParameterSpec(128, bs2));
      cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
      byte[] bs3 = cipher.doFinal(cs);
      byte[] bs4 = new byte[12 + bs3.length];
      System.arraycopy(bs2, 0, bs4, 0, 12);
      System.arraycopy(bs3, 0, bs4, 12, bs3.length);
      return b64(bs4);
   }

   public static byte[] open(byte[] bs, String string, String string2) {
      try {
         byte[] bs2 = unb64(string2);
         if (bs2.length < 28) {
            return null;
         } else {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(2, new SecretKeySpec(bs, "AES"), new GCMParameterSpec(128, bs2, 0, 12));
            cipher.updateAAD(string.getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(bs2, 12, bs2.length - 12);
         }
      } catch (IllegalArgumentException | GeneralSecurityException generalSecurityException) {
         return null;
      }
   }

   private static byte[] deriveKey(byte[] bs, byte[] cs, byte[] ds) throws GeneralSecurityException {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(cs, "HmacSHA256"));
      byte[] bs2 = mac.doFinal(bs);
      mac.init(new SecretKeySpec(bs2, "HmacSHA256"));
      mac.update(ds);
      mac.update((byte)1);
      byte[] bs3 = mac.doFinal();
      Arrays.fill(bs2, (byte)0);
      return bs3;
   }
}
