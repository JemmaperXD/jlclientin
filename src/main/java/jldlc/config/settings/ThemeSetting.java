package jldlc.config.settings;

import jldlc.internal.ThemeManager;

public class ThemeSetting extends EnumSetting {
   public static final String THEME = "Theme";
   private static final String[] vlb = new String[]{
      "Theme",
      "Aurora",
      "Sakura",
      "Ice",
      "Violet",
      "Sunset",
      "Mint",
      "Crimson",
      "Gold",
      "Snow"
   };
   private static final int[][] vlc = new int[][]{
      null,
      {-10556716, -5796870},
      {-28744, -14630},
      {-8599297, -1837825},
      {-7635722, -3688193},
      {-26035, -41334},
      {-12723049, -4852266},
      {-45730, -25948},
      {-538296, -5208},
      {-723720, -4209712}
   };

   public ThemeSetting(String string, String string2) {
      super(string, string2, vlb);
   }

   public static int[] pair(int i) {
      int i2 = Math.max(0, Math.min(vlc.length - 1, i));
      return vlc[i2] == null ? new int[]{ThemeManager.accent(), ThemeManager.accent2()} : vlc[i2];
   }

   public int color() {
      return pair(this.index())[0];
   }

   public int[] vivid(int[] is) {
      if (this.index() == 0) {
         int i = ThemeManager.accent();
         int i2 = i >> 16 & 0xFF;
         int i3 = i >> 8 & 0xFF;
         int i4 = i & 0xFF;
         int i5 = Math.max(i2, Math.max(i3, i4));
         int i6 = Math.min(i2, Math.min(i3, i4));
         if (i5 == 0 || (float)(i5 - i6) / i5 < 0.18F) {
            return is;
         }
      }

      return new int[]{this.color() | 0xFF000000, this.color2() | 0xFF000000};
   }

   public int color2() {
      int[] is = pair(this.index());
      return this.index() == 0 && is[0] == is[1] ? vlf(is[0]) : is[1];
   }

   private static int vlf(int i) {
      int i2 = i >> 16 & 0xFF;
      int i3 = i >> 8 & 0xFF;
      int i4 = i & 0xFF;
      return i & 0xFF000000 | i2 + (255 - i2) / 2 << 16 | i3 + (255 - i3) / 2 << 8 | i4 + (255 - i4) / 2;
   }
}
