package jldlc.internal;


public final class EntrySearchMatcher {
   final String[] nameCompacts;
   final String[] nameWholeSounds;
   final String[] nameWords;
   final String[] nameSounds;
   final String[] aliasWords;
   final String[] detailWords;
   final String[] descriptionWords;

   EntrySearchMatcher(String string, String string2, String string3, String string4) {
      String text = string == null ? "" : string;
      String[] texts = text.split("\n");
      this.nameCompacts = new String[texts.length];
      this.nameWholeSounds = new String[texts.length];

      for (int i = 0; i < texts.length; i++) {
         this.nameCompacts[i] = Localization.keepAlphanumeric(Localization.normalize(texts[i]));
         this.nameWholeSounds[i] = Localization.simplifyPhonetics(Localization.transliterate(this.nameCompacts[i]));
      }

      this.nameWords = Localization.splitWords(text);
      this.nameSounds = new String[this.nameWords.length];

      for (int i2 = 0; i2 < this.nameWords.length; i2++) {
         this.nameSounds[i2] = Localization.simplifyPhonetics(Localization.transliterate(this.nameWords[i2]));
      }

      this.aliasWords = Localization.splitWords(string2);
      this.detailWords = Localization.splitWords(string3);
      this.descriptionWords = Localization.splitWords(string4);
   }

   int score(String string) {
      String[] texts = Localization.splitWords(string);
      if (texts.length == 0) {
         return 0;
      } else {
         String text = String.join("", texts);
         String text2 = Localization.simplifyPhonetics(Localization.transliterate(text));
         byte b = 0;

         for (int i = 0; i < this.nameCompacts.length; i++) {
            String text3 = this.nameCompacts[i];
            if (!text3.isEmpty()) {
               if (text3.equals(text)) {
                  return 100;
               }

               if (text3.startsWith(text)) {
                  b = 90;
               } else if (b == 0 && text.length() >= 3 && text2.length() >= 3 && this.nameWholeSounds[i].startsWith(text2)) {
                  b = 88;
               }
            }
         }

         if (b > 0) {
            return b;
         } else if (text.length() >= 2 && wordMatches(this.aliasWords, text, true)) {
            return 85;
         } else {
            int i2 = 80;

            for (String text4 : texts) {
               byte b2;
               if (this.matchesName(text4)) {
                  b2 = 80;
               } else if (text4.length() >= 2 && wordMatches(this.aliasWords, text4, false)) {
                  b2 = 80;
               } else if (text4.length() >= 2 && wordMatches(this.detailWords, text4, false)) {
                  b2 = 60;
               } else {
                  if (text4.length() < 3 || !wordMatches(this.descriptionWords, text4, false)) {
                     return 0;
                  }

                  b2 = 40;
               }

               i2 = Math.min(i2, b2);
            }

            return i2;
         }
      }
   }

   private boolean matchesName(String string) {
      if (wordMatches(this.nameWords, string, false)) {
         return true;
      } else if (string.length() < 3) {
         return false;
      } else {
         for (String text : this.nameCompacts) {
            if (text.contains(string)) {
               return true;
            }
         }

         String text3 = Localization.simplifyPhonetics(Localization.transliterate(string));
         if (text3.length() < 3) {
            return false;
         } else {
            for (String text2 : this.nameSounds) {
               if (text2.startsWith(text3)) {
                  return true;
               }
            }

            for (String text4 : this.nameWholeSounds) {
               if (text4.contains(text3)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static boolean wordMatches(String[] strings, String string, boolean bl) {
      for (String text : strings) {
         if (bl ? text.equals(string) : text.startsWith(string)) {
            return true;
         }
      }

      return false;
   }
}
