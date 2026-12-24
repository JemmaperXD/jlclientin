package jldlc.internal;


public final class ItemTextNormalizer {
   private static final String[] romanUpper = new String[]{
      "I",
      "II",
      "III",
      "IV",
      "V",
      "VI",
      "VII",
      "VIII",
      "IX",
      "X"
   };
   private static final String[] romanLower = new String[]{
      "i",
      "ii",
      "iii",
      "iv",
      "v",
      "vi",
      "vii",
      "viii",
      "ix",
      "x"
   };
   private static final String pfo = "ivx0123456789";
   private static final String pfp = ":.-–—·»>|=";
   private static final String pfq = "[\\s\\u00A0\\u2007\\u202F]+";
   private static final String pfr = "acekopxy";
   private static final String pfs = "асекорху";

   private ItemTextNormalizer() {
   }

   public static String roman(int i) {
      return i >= 1 && i <= romanUpper.length ? romanUpper[i - 1] : String.valueOf(i);
   }

   public static String normalize(String string) {
      return string == null
         ? ""
         : string.replaceAll("§.", "").toLowerCase().replaceAll("[\\s\\u00A0\\u2007\\u202F]+", "");
   }

   public static String title(String string) {
      if (string == null) {
         return "";
      } else {
         String text = string.replaceAll("§.", "")
            .toLowerCase()
            .replaceAll("[\\s\\u00A0\\u2007\\u202F]+", " ")
            .trim();
         StringBuilder stringBuilder = new StringBuilder(text.length());

         for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int i2 = "acekopxy".indexOf(ch);
            stringBuilder.append(i2 < 0 ? ch : "асекорху".charAt(i2));
         }

         return stringBuilder.toString();
      }
   }

   public static int levelOf(String string, String string2) {
      if (!string.isEmpty() && !string2.isEmpty()) {
         int i = 0;

         for (int i2 = string.indexOf(string2); i2 >= 0; i2 = string.indexOf(string2, i2 + string2.length())) {
            i = Math.max(i, Math.max(1, levelAfter(string, i2 + string2.length())));
         }

         return i;
      } else {
         return 0;
      }
   }

   private static int levelAfter(String string, int i) {
      int i2 = i;

      while (i2 < string.length() && ":.-–—·»>|=".indexOf(string.charAt(i2)) >= 0) {
         i2++;
      }

      int i3 = i2;

      while (i2 < string.length() && "ivx0123456789".indexOf(string.charAt(i2)) >= 0) {
         i2++;
      }

      return i2 == i3 ? 0 : parseLevel(string.substring(i3, i2));
   }

   static int parseLevel(String string) {
      String text = normalize(string);
      if (text.isEmpty()) {
         return 0;
      } else {
         for (int i = 0; i < romanLower.length; i++) {
            if (text.equals(romanLower[i])) {
               return i + 1;
            }
         }

         String text2 = text.replaceAll("[^0-9]", "");
         if (!text2.isEmpty() && text2.length() < 3) {
            int i2 = Integer.parseInt(text2);
            if (i2 >= 1 && i2 <= 10) {
               return i2;
            }
         }

         for (int i3 = romanLower.length - 1; i3 >= 0; i3--) {
            if (text.contains(romanLower[i3])) {
               return i3 + 1;
            }
         }

         return 0;
      }
   }
}
