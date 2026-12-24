package jldlc.internal;

import java.lang.ref.SoftReference;
import java.util.Arrays;

public final class HiddenModuleNames {
   private static SoftReference<String> vuq;
   private static SoftReference<String> vur;
   private static SoftReference<String> vus;
   private static SoftReference<String> vut;
   private static SoftReference<String> vuu;
   private static SoftReference<String> vuv;
   private static SoftReference<String> vuw;
   private static SoftReference<String> vux;
   private static SoftReference<String> vuy;
   private static SoftReference<String> vuz;
   private static SoftReference<String> vva;
   private static SoftReference<String> vvb;
   private static SoftReference<String> vvc;
   private static SoftReference<String> vvd;

   private HiddenModuleNames() {
   }

   public static String e() {
      String text = cached(vuq);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'E', 'n', 'd'});
         vuq = new SoftReference<>(text);
         return text;
      }
   }

   public static String w() {
      String text = cached(vur);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'W', 'a', 'r', 'd', 'e', 'n'});
         vur = new SoftReference<>(text);
         return text;
      }
   }

   public static String m() {
      String text = cached(vus);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'M', 'i', 'n', 'e'});
         vus = new SoftReference<>(text);
         return text;
      }
   }

   public static String s() {
      String text = cached(vut);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'S', 'w', 'a', 'p'});
         vut = new SoftReference<>(text);
         return text;
      }
   }

   public static String t() {
      String text = cached(vuu);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'T', 'o', 't', 'e', 'm'});
         vuu = new SoftReference<>(text);
         return text;
      }
   }

   public static String l() {
      String text = cached(vuv);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'T', 'o', 'o', 'l'});
         vuv = new SoftReference<>(text);
         return text;
      }
   }

   public static String c() {
      String text = cached(vuw);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'M', 'a', 'c', 'e'});
         vuw = new SoftReference<>(text);
         return text;
      }
   }

   public static String o() {
      String text = cached(vux);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'C', 'o', 'l', 'l', 'e', 'c', 't', 'o', 'r'});
         vux = new SoftReference<>(text);
         return text;
      }
   }

   public static String a() {
      String text = cached(vuy);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'A', 'c', 'c', 'e', 'p', 't'});
         vuy = new SoftReference<>(text);
         return text;
      }
   }

   public static String k() {
      String text = cached(vuz);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'K', 'i', 'l', 'l', 'A', 'u', 'r', 'a'});
         vuz = new SoftReference<>(text);
         return text;
      }
   }

   public static String i() {
      String text = cached(vva);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'i', 'm', 'A', 's', 's', 'i', 's', 't'});
         vva = new SoftReference<>(text);
         return text;
      }
   }

   public static String g() {
      String text = cached(vvb);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'T', 'r', 'i', 'g', 'g', 'e', 'r', 'B', 'o', 't'});
         vvb = new SoftReference<>(text);
         return text;
      }
   }

   public static String n() {
      String text = cached(vvc);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'N', 'e', 'u', 'r', 'o', 'A', 'i', 'm'});
         vvc = new SoftReference<>(text);
         return text;
      }
   }

   public static String p() {
      String text = cached(vvd);
      if (text != null) {
         return text;
      } else {
         text = spliceChars(new char[]{'A', 'u', 't', 'o', 'S', 'p', 'r', 'i', 'n', 't'});
         vvd = new SoftReference<>(text);
         return text;
      }
   }

   private static String cached(SoftReference<String> softReference) {
      return softReference == null ? null : (String)softReference.get();
   }

   private static String spliceChars(char[] cs) {
      StringBuilder stringBuilder = new StringBuilder(cs.length * 2 - 1);

      for (int i = 0; i < cs.length; i++) {
         if (i > 0) {
            stringBuilder.append('\u200c');
         }

         stringBuilder.append(cs[i]);
      }

      Arrays.fill(cs, '\u0000');
      return stringBuilder.toString();
   }
}
