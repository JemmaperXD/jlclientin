package jldlc.internal;

import java.util.Locale;

public enum MineTier {
   COMMON("Обычная", 1),
   MYTHIC("Мифическая", 2),
   LEGENDARY("Легендарная", 3);

   private final String titleText;
   private final int rankValue;

   private MineTier(String string2, int j) {
      this.titleText = string2;
      this.rankValue = j;
   }

   public String title() {
      return this.titleText;
   }

   public int rank() {
      return this.rankValue;
   }

   public boolean atLeast(MineTier arg) {
      return this.rankValue >= arg.rankValue;
   }

   public static MineTier parse(String string) {
      String text = string.toLowerCase(Locale.ROOT);
      if (text.contains("леген")) {
         return LEGENDARY;
      } else if (text.contains("миф")) {
         return MYTHIC;
      } else {
         return text.contains("обыч") ? COMMON : null;
      }
   }

   public static MineTier byTitle(String string) {
      for (MineTier qwj2 : values()) {
         if (qwj2.titleText.equalsIgnoreCase(string)) {
            return qwj2;
         }
      }

      return COMMON;
   }
}
