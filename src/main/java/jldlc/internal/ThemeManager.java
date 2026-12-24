package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public final class ThemeManager {
   static final int WINDOW = 0;
   static final int PANEL = 1;
   static final int CARD = 2;
   static final int CARD_HOVER = 3;
   static final int STROKE = 4;
   static final int FIELD = 5;
   static final int FIELD_HOVER = 6;
   static final int TRACK = 7;
   static final int TEXT = 8;
   static final int TEXT_DIM = 9;
   static final int TEXT_MUTED = 10;
   static final int DIVIDER = 11;
   static final int SHADOW = 12;
   static final int KNOB = 13;
   static final int HOVER = 14;
   static final int SLOTS = 15;
   static final int ACCENT_SLOT = 15;
   static final int ACCENT2_SLOT = 16;
   static final int PAINT_SLOTS = 17;
   private static final String[] iow = new String[]{
      "window",
      "panel",
      "card",
      "card-hover",
      "stroke",
      "field",
      "field-hover",
      "track",
      "text",
      "text-dim",
      "text-muted",
      "divider",
      "shadow",
      "knob",
      "hover",
      "accent",
      "accent2"
   };
   static final String DARK = "Dark";
   static final String COLOUR = "Colour";
   static final String LIGHT = "Light";
   static final String GLASS = "Light & glass";
   static final String CUSTOM = "Custom";
   static final String BRAND = "Jldlc";
   static final String BRAND_BLACK = "Jldlc Black";
   static final String BRAND_WHITE = "Jldlc White";
   private static final int[] monoDark = new int[]{-1776408, -4934468};
   private static final int[] monoLight = new int[]{-14474457, -10592666};
   static final ThemePreset[] PRESETS = new ThemePreset[]{
      new ThemePreset(
         "Jldlc Black",
         "Jldlc",
         new int[]{
            -16448249,
            637534208,
            -804582642,
            -636349930,
            385875967,
            352321535,
            587202559,
            822083583,
            -657672,
            -4736318,
            -8683639,
            318767103,
            -1879048192,
            -1644308,
            218103807
         },
         0.62F,
         false,
         monoDark
      ),
      new ThemePreset(
         "Jldlc White",
         "Jldlc",
         new int[]{
            -920847,
            520093695,
            -754974721,
            -520093697,
            335544320,
            -2130706433,
            -1459617793,
            603979776,
            -15658474,
            -12763063,
            -9670534,
            301989888,
            805306368,
            -1,
            201326592
         },
         0.62F,
         true,
         monoLight
      ),
      new ThemePreset(
         "Graphite",
         "Dark",
         new int[]{
            -15724526,
            134217727,
            -15395561,
            -15132388,
            -14474457,
            -15132388,
            -14737629,
            -14145491,
            -1184273,
            -6579293,
            -10592666,
            251658239,
            -1946157056,
            -7434601,
            150994943
         },
         1.1F,
         false,
         monoDark
      ),
      new ThemePreset(
         "Obsidian",
         "Dark",
         new int[]{
            -16645629,
            184549375,
            -267777524,
            -233959919,
            -15198180,
            -15658732,
            -15329766,
            -14869214,
            -1,
            -6184534,
            -10855837,
            285212671,
            -1073741824,
            -7631979,
            184549375
         },
         1.1F,
         false,
         monoDark
      ),
      new ThemePreset(
         "Midnight",
         "Dark",
         new int[]{
            -15987694,
            855638016,
            -435023335,
            -350939875,
            -14803416,
            -15263969,
            -14935003,
            -14408658,
            -921098,
            -6513493,
            -10526868,
            318767103,
            -1610612736,
            -7697768,
            184549375
         },
         1.0F,
         false,
         new int[]{-7701008, -5660683}
      ),
      iqf("Tokyo Night", "Dark", -15592676, -8740105, -8740105, -4482313),
      iqf("Rose Pine", "Dark", -15132892, -1327942, -1327942, -3889177),
      new ThemePreset(
         "Frost",
         "Light & glass",
         new int[]{
            -723464,
            150994944,
            -167772161,
            -83886081,
            -1907478,
            -1052428,
            -1578514,
            -2301978,
            -15395301,
            -10723474,
            -6644311,
            301989888,
            939524096,
            -1,
            134217728
         },
         1.0F,
         true,
         monoLight
      ),
      new ThemePreset(
         "Mist",
         "Light & glass",
         new int[]{
            -526084,
            218103807,
            1895825407,
            -1929379841,
            469762048,
            1560281087,
            -2130706433,
            637534208,
            -15724266,
            -12828850,
            -9670784,
            369098752,
            805306368,
            -1,
            268435456
         },
         0.55F,
         true,
         monoLight
      ),
      new ThemePreset(
         "Crystal",
         "Light & glass",
         new int[]{
            -15856106,
            335544320,
            352321535,
            486539263,
            587202559,
            385875967,
            587202559,
            721420287,
            -1,
            -2302746,
            -5197632,
            486539263,
            1610612736,
            -3618606,
            285212671
         },
         0.5F,
         false,
         monoDark
      ),
      iqg("Neon Blue", -15591116, -15986650, -16250340, -16579570, -13474576, -14795616),
      iqg("Crimson", -13364714, -14283760, -15071221, -15858939, -2347716, -7595741),
      iqg("Emerald", -15848164, -16113644, -16378355, -16578042, -14762401, -15566793),
      iqg("Sunset", -13165042, -14019574, -14807545, -15792381, -686296, -5286631),
      iqg("Violet", -14282700, -15070426, -15595750, -16186611, -5949461, -9887589),
      iqg("Arctic", -14931918, -15590364, -15986151, -16381683, -9192991, -12485211),
      iqg("Cyberpunk", -14152664, -14940130, -15596268, -16186870, -53816, -4973428),
      iqg("Ocean", -16114131, -16313310, -16511464, -16644340, -15425336, -15965049),
      iqg("Ice", -15457488, -15853276, -16183272, -16513012, -6234881, -10182456),
      iqg("Aurora", -16115421, -16313830, -16446446, -16644599, -14099296, -15100306),
      iqg("Aquamarine", -15981789, -16246760, -16445424, -16644088, -13765156, -15092576),
      iqg("Royal", -14479571, -15201762, -15727084, -16252150, -3628801, -7573816),
      new ThemePreset(
         "White",
         "Light & glass",
         iqc(-1117962, -6129939, 1.0F),
         1.0F,
         true,
         new int[]{-6129939, -7576872}
      ),
      new ThemePreset("Glass", "Light & glass", iqd(-15987178, -8996097, 1.0F), 0.5F, false, new int[]{-8996097, -5731073})
   };
   public static final EnumSetting PRESET = new EnumSetting("Theme", "Jldlc Black", presetNames());
   public static final NumberSetting BG_HUE = new NumberSetting("Background hue", 0.68, 0.0, 1.0, 0.0);
   public static final NumberSetting BG_SATURATION = new NumberSetting("Background saturation", 0.35, 0.0, 1.0, 0.0);
   public static final NumberSetting BG_BRIGHTNESS = new NumberSetting("Background brightness", 0.12, 0.0, 1.0, 0.0);
   public static final NumberSetting OPACITY = new NumberSetting("Opacity", 1.0, 0.3, 1.0, 0.05).percent();
   public static final NumberSetting CONTRAST = new NumberSetting("Contrast", 1.0, 0.5, 2.0, 0.05).percent();
   public static final List<Setting> CUSTOM_SLIDERS = List.of(OPACITY, CONTRAST);
   public static final EnumSetting PAINT = new EnumSetting(
      "Colours of", "Menu", "Menu", "HUD"
   );
   static final ThemePaint[] MENU_PAINTS = new ThemePaint[]{
      new ThemePaint("Window", 0, false),
      new ThemePaint("Sidebar", 1, false),
      new ThemePaint("Cards", 2, false),
      new ThemePaint("Cards on hover", 3, false),
      new ThemePaint("Borders", 4, false),
      new ThemePaint("Fields and buttons", 5, false),
      new ThemePaint("Fields on hover", 6, false),
      new ThemePaint("Switch track", 7, false),
      new ThemePaint("Switch knob", 13, false),
      new ThemePaint("Text", 8, false),
      new ThemePaint("Secondary text", 9, false),
      new ThemePaint("Muted text", 10, false),
      new ThemePaint("Dividers", 11, false),
      new ThemePaint("Hover", 14, false),
      new ThemePaint("Shadow", 12, false),
      new ThemePaint("Accent", 15, false),
      new ThemePaint("Accent 2", 16, false)
   };
   static final ThemePaint[] HUD_PAINTS = new ThemePaint[]{
      new ThemePaint("Background", 0, true),
      new ThemePaint("Text", 8, true),
      new ThemePaint("Secondary text", 9, true),
      new ThemePaint("Muted text", 10, true),
      new ThemePaint("Accent", 15, true),
      new ThemePaint("Accent 2", 16, true),
      new ThemePaint("Bars", 7, true),
      new ThemePaint("Fields", 5, true),
      new ThemePaint("Borders", 4, true),
      new ThemePaint("Dividers", 11, true),
      new ThemePaint("Switch knob", 13, true),
      new ThemePaint("Hover", 14, true)
   };
   private static final int[] menuColors = new int[17];
   private static final boolean[] menuPainted = new boolean[17];
   private static final int[] hudColors = new int[17];
   private static final boolean[] hudPainted = new boolean[17];
   private static int customRevision;
   private static final String[] accentNames = new String[]{
      "Auto",
      "Mono",
      "Violet",
      "Ocean",
      "Sky",
      "Mint",
      "Lime",
      "Gold",
      "Sunset",
      "Crimson",
      "Rose",
      "Custom"
   };
   private static final int[][] accentPalettes = new int[][]{
      null,
      monoDark,
      {-7701008, -5660683},
      {-11760144, -8803596},
      {-13912621, -9974301},
      {-13649535, -10695780},
      {-7487681, -5516691},
      {-2049990, -1389716},
      {-1465797, -1000856},
      {-1748149, -1147787},
      {-1550470, -1146727}
   };
   public static final EnumSetting ACCENT = new EnumSetting("Accent", "Mono", accentNames);
   public static final BoolSetting GRADIENT = new BoolSetting("Gradient", false);
   public static final NumberSetting HUE = new NumberSetting("Hue", 0.72, 0.0, 1.0, 0.0);
   public static final NumberSetting SATURATION = new NumberSetting("Saturation", 0.62, 0.0, 1.0, 0.0);
   public static final NumberSetting BRIGHTNESS = new NumberSetting("Brightness", 0.97, 0.0, 1.0, 0.0);
   public static final EnumSetting STYLE = new EnumSetting(
      "Style", "Flat", "Flat", "Depth"
   );
   public static final NumberSetting SCALE = new NumberSetting("Scale", 1.0, 0.7, 1.3, 0.05).percent();
   public static final NumberSetting ROUNDNESS = new NumberSetting("Roundness", 1.6, 0.0, 1.6, 0.05).percent();
   public static final NumberSetting ANIMATION = new NumberSetting("Animations", 1.0, 0.5, 2.0, 0.1)
      .unit("x");
   public static final NumberSetting BG_BLUR = new NumberSetting("Blur world", 2.0, 0.0, 6.0, 1.0);
   public static final NumberSetting DIM = new NumberSetting("Dim world", 0.35, 0.0, 0.9, 0.05).percent();
   public static final List<Setting> INTERFACE = List.of(STYLE, SCALE, ROUNDNESS, ANIMATION, BG_BLUR, DIM);
   static final List<Setting> ALL = List.of(
      PRESET,
      ACCENT,
      GRADIENT,
      HUE,
      SATURATION,
      BRIGHTNESS,
      BG_HUE,
      BG_SATURATION,
      BG_BRIGHTNESS,
      OPACITY,
      CONTRAST,
      STYLE,
      SCALE,
      ROUNDNESS,
      ANIMATION,
      BG_BLUR,
      DIM
   );
   public static int window;
   public static int panel;
   public static int card;
   public static int cardHover;
   public static int stroke;
   public static int field;
   public static int fieldHover;
   public static int track;
   public static int text;
   public static int textDim;
   public static int textMuted;
   public static int divider;
   public static int shadow;
   public static int knob;
   public static int hover;
   private static final int[] colors = (int[])PRESETS[0].colors.clone();
   private static float tintScale = 1.0F;
   private static float lightness;
   private static float wallpaperLuminance = 0.4F;
   private static int accent = monoDark[0];
   private static int accent2 = monoDark[0];
   private static int tone = monoDark[0];
   private static float toneSaturation;
   private static final float[] ipo = new float[3];
   private static String lastDarkPreset = "Graphite";
   private static long lastFrame = -1L;
   private static long customStamp = Long.MIN_VALUE;
   private static ThemePreset cachedCustom;
   private static long seenCustomStamp = Long.MIN_VALUE;
   private static final int[] preHudColors = new int[17];
   private static float hudBlend;
   private static boolean inHud;
   private static final float ipx = 0.3F;

   private ThemeManager() {
   }

   private static String[] presetNames() {
      ArrayList list = new ArrayList();

      for (ThemePreset iom2 : PRESETS) {
         list.add(iom2.name);
      }

      list.add("Custom");
      return (String[])list.toArray(new String[0]);
   }

   private static int[] iqb(int i, int j, float f) {
      int i2 = Colors.lerp(j, -1, 0.8F);
      int i3 = Colors.lerp(-1, j, 0.08F);
      return new int[]{
         i,
         805306368,
         Colors.withAlpha(Colors.lerp(i, i2, 0.035F * f), 230),
         Colors.withAlpha(Colors.lerp(i, i2, 0.055F * f), 235),
         Colors.lerp(i, i2, 0.1F * f),
         Colors.lerp(i, i2, 0.055F * f),
         Colors.lerp(i, i2, 0.08F * f),
         Colors.lerp(i, i2, 0.12F * f),
         i3,
         Colors.lerp(i3, i, 0.36F),
         Colors.lerp(i3, i, 0.6F),
         Colors.withAlpha(i2, 20),
         -1610612736,
         Colors.lerp(i3, i, 0.42F),
         Colors.withAlpha(i2, 10)
      };
   }

   private static int[] iqc(int i, int j, float f) {
      int i2 = Colors.lerp(-15395301, j, 0.14F);
      int i3 = Colors.lerp(-16777216, j, 0.2F);
      return new int[]{
         i,
         150994944,
         Colors.withAlpha(Colors.lerp(i, -1, 0.7F), 245),
         Colors.withAlpha(Colors.lerp(i, -1, 0.85F), 250),
         Colors.lerp(i, i3, 0.09F * f),
         Colors.lerp(i, i3, 0.025F * f),
         Colors.lerp(i, i3, 0.05F * f),
         Colors.lerp(i, i3, 0.1F * f),
         i2,
         Colors.lerp(i2, i, 0.4F),
         Colors.lerp(i2, i, 0.62F),
         Colors.withAlpha(i3, 18),
         939524096,
         -1,
         Colors.withAlpha(i3, 8)
      };
   }

   private static int[] iqd(int i, int j, float f) {
      int i2 = Colors.lerp(-1, Colors.shade(j, 0.8F), 0.55F);
      return new int[]{
         i,
         335544320,
         Colors.withAlpha(j, Math.round(26.0F * f)),
         Colors.withAlpha(j, Math.round(36.0F * f)),
         Colors.withAlpha(j, Math.round(46.0F * f)),
         Colors.withAlpha(j, Math.round(31.0F * f)),
         Colors.withAlpha(j, Math.round(43.0F * f)),
         Colors.withAlpha(j, Math.round(51.0F * f)),
         -1,
         Colors.lerp(-1, j, 0.25F),
         i2,
         Colors.withAlpha(j, 34),
         1342177280,
         Colors.lerp(-1, j, 0.3F),
         Colors.withAlpha(j, 20)
      };
   }

   private static int[] iqe(int i, int j, float f) {
      int i2 = Colors.lerp(-15724266, j, 0.14F);
      return new int[]{
         i,
         218103807,
         Colors.withAlpha(-1, Math.round(112.0F * Math.min(1.4F, f))),
         Colors.withAlpha(-1, Math.round(140.0F * Math.min(1.4F, f))),
         Colors.withAlpha(-16777216, Math.round(28.0F * f)),
         Colors.withAlpha(-1, Math.round(92.0F * Math.min(1.4F, f))),
         Colors.withAlpha(-1, Math.round(128.0F * Math.min(1.4F, f))),
         Colors.withAlpha(-16777216, Math.round(38.0F * f)),
         i2,
         Colors.lerp(i2, i, 0.3F),
         Colors.lerp(i2, i, 0.52F),
         369098752,
         805306368,
         -1,
         268435456
      };
   }

   private static ThemePreset iqf(String string, String string2, int i, int j, int k, int l) {
      return new ThemePreset(string, string2, iqb(i, j, 1.0F), 1.0F, false, new int[]{k, l});
   }

   private static ThemePreset iqg(String string, int i, int j, int k, int l, int m, int n) {
      int[] is = (int[])iqb(k, m, 1.0F).clone();
      is[2] = Colors.withAlpha(j, 230);
      is[3] = Colors.withAlpha(i, 235);
      is[5] = Colors.lerp(j, i, 0.35F);
      is[6] = Colors.lerp(j, i, 0.75F);
      is[4] = Colors.lerp(i, m, 0.18F);
      is[7] = Colors.lerp(i, m, 0.14F);
      is[12] = Colors.withAlpha(l, 176);
      return new ThemePreset(string, "Colour", is, 1.0F, false, new int[]{m, n});
   }

   static ThemePreset custom() {
      long l = Double.doubleToLongBits(BG_HUE.get()) * 31L + Double.doubleToLongBits(BG_SATURATION.get());
      l = l * 31L + Double.doubleToLongBits(BG_BRIGHTNESS.get());
      l = l * 31L + Double.doubleToLongBits(OPACITY.get());
      l = l * 31L + Double.doubleToLongBits(CONTRAST.get());
      l = l * 31L + customRevision;
      if (cachedCustom != null && l == customStamp) {
         return cachedCustom;
      } else {
         customStamp = l;
         float f = (float)BG_HUE.get();
         float f2 = (float)BG_SATURATION.get();
         float f3 = (float)BG_BRIGHTNESS.get();
         float f4 = (float)CONTRAST.get();
         float f5 = (float)OPACITY.get();
         int i = Colors.hsv(f, f2, f3);
         boolean flag = Colors.luminance(i) > 0.55F;
         boolean flag2 = f5 < 0.9F;
         int[] is;
         int[] is2;
         if (flag) {
            int i2 = Colors.hsv(f, Math.max(0.45F, f2), 0.55F);
            is = flag2 ? iqe(i, i2, f4) : iqc(i, i2, f4);
            is2 = new int[]{Colors.hsv(f, Math.max(0.55F, f2), 0.72F), Colors.hsv(f, Math.max(0.4F, f2 * 0.8F), 0.85F)};
         } else {
            int i4 = Colors.hsv(f, Math.min(1.0F, 0.25F + f2 * 0.6F), 1.0F);
            is = flag2 ? iqd(i, i4, f4) : iqb(i, i4, f4);
            is2 = f2 < 0.08F
               ? monoDark
               : new int[]{Colors.hsv(f, Math.min(1.0F, 0.35F + f2 * 0.5F), 0.95F), Colors.hsv(f + 0.06F, Math.min(1.0F, 0.25F + f2 * 0.4F), 1.0F)};
         }

         is = (int[])is.clone();

         for (int i5 = 1; i5 < 15; i5++) {
            if (menuPainted[i5]) {
               is[i5] = menuColors[i5];
            }
         }

         if (menuPainted[15] || menuPainted[16]) {
            int i6 = menuPainted[15] ? menuColors[15] : is2[0];
            int i3 = menuPainted[16] ? menuColors[16] : (menuPainted[15] ? Colors.lerp(i6, -1, 0.3F) : is2[1]);
            is2 = new int[]{i6, i3};
         }

         cachedCustom = new ThemePreset("Custom", "Custom", is, flag2 ? f5 : 1.0F, flag, is2);
         return cachedCustom;
      }
   }

   public static void customFromCurrent() {
      ThemePreset iom2 = preset();
      int[] is = accentPair(ACCENT.index(), iom2);
      int i = iom2.color(0);
      float[] fs = Color.RGBtoHSB(i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF, null);
      int[] is2 = (int[])iom2.colors.clone();
      BG_HUE.set(fs[0]);
      BG_SATURATION.set(fs[1]);
      BG_BRIGHTNESS.set(fs[2]);
      OPACITY.set(Math.max(0.3, Math.min(1.0, (double)iom2.tintScale())));
      CONTRAST.reset();

      for (int i2 = 1; i2 < 15; i2++) {
         menuColors[i2] = is2[i2];
         menuPainted[i2] = true;
      }

      menuColors[15] = is[0];
      menuColors[16] = is[1];
      menuPainted[15] = true;
      menuPainted[16] = true;
      customRevision++;
      ACCENT.set("Auto");
      PRESET.set("Custom");
   }

   public static void resetCustom() {
      if (PAINT.is("HUD")) {
         Arrays.fill(hudPainted, false);
      } else {
         BG_HUE.reset();
         BG_SATURATION.reset();
         BG_BRIGHTNESS.reset();
         OPACITY.reset();
         CONTRAST.reset();
         Arrays.fill(menuPainted, false);
      }

      customRevision++;
   }

   static boolean isPainted(ThemePaint arg) {
      return !arg.hud() && arg.slot() == 0 ? true : (arg.hud() ? hudPainted : menuPainted)[arg.slot()];
   }

   static int paintColor(ThemePaint arg) {
      if (arg.hud() && hudPainted[arg.slot()]) {
         return hudColors[arg.slot()];
      } else if (arg.hud() && arg.slot() == 16 && hudPainted[15]) {
         return Colors.lerp(hudColors[15], -1, 0.3F);
      } else {
         ThemePreset iom2 = custom();

         return switch (arg.slot()) {
            case 15 -> iom2.accent()[0];
            case 16 -> iom2.accent()[1];
            default -> iom2.color(arg.slot());
         };
      }
   }

   static void setPaint(ThemePaint arg, int i, float f, float g, float h) {
      if (!arg.hasAlpha()) {
         i |= -16777216;
      }

      if (!arg.hud() && arg.slot() == 0) {
         BG_HUE.set(f);
         BG_SATURATION.set(g);
         BG_BRIGHTNESS.set(h);
      } else if (arg.hud()) {
         hudColors[arg.slot()] = i;
         hudPainted[arg.slot()] = true;
      } else {
         menuColors[arg.slot()] = i;
         menuPainted[arg.slot()] = true;
      }

      if (arg.slot() == 15 || arg.slot() == 16) {
         ACCENT.set("Auto");
      }

      customRevision++;
   }

   static void clearPaint(ThemePaint arg) {
      if (!arg.hud() && arg.slot() == 0) {
         BG_HUE.reset();
         BG_SATURATION.reset();
         BG_BRIGHTNESS.reset();
      } else {
         (arg.hud() ? hudPainted : menuPainted)[arg.slot()] = false;
      }

      customRevision++;
   }

   public static void saveColors(Properties properties) {
      for (int i = 0; i < 17; i++) {
         if (menuPainted[i]) {
            properties.setProperty("theme.color.menu." + iow[i], formatHex(menuColors[i]));
         }

         if (hudPainted[i]) {
            properties.setProperty("theme.color.hud." + iow[i], formatHex(hudColors[i]));
         }
      }
   }

   public static void loadColors(Properties properties) {
      for (int i = 0; i < 17; i++) {
         Integer num = parseHex(properties.getProperty("theme.color.menu." + iow[i]));
         menuPainted[i] = num != null && i != 0;
         menuColors[i] = num != null ? num : 0;
         Integer num2 = parseHex(properties.getProperty("theme.color.hud." + iow[i]));
         hudPainted[i] = num2 != null;
         hudColors[i] = num2 != null ? num2 : 0;
      }

      customRevision++;
   }

   private static String formatHex(int i) {
      return String.format(Locale.ROOT, "%08X", i);
   }

   private static Integer parseHex(String string) {
      if (string == null) {
         return null;
      } else {
         try {
            return (int)Long.parseLong(string.trim().replace("#", ""), 16);
         } catch (NumberFormatException numberFormatException) {
            return null;
         }
      }
   }

   public static void beginHud() {
      if (!inHud && !(hudBlend <= 0.002F)) {
         inHud = true;

         for (int i = 0; i < 17; i++) {
            preHudColors[i] = preHudColor(i);
            if (hudPainted[i]) {
               setColor(i, Colors.lerp(preHudColors[i], hudColors[i], hudBlend));
            }
         }

         if (!hudPainted[16] && hudPainted[15]) {
            int i2 = GRADIENT.get() ? Colors.lerp(hudColors[15], -1, 0.3F) : hudColors[15];
            setColor(16, Colors.lerp(preHudColors[16], i2, hudBlend));
         }
      }
   }

   public static void endHud() {
      if (inHud) {
         inHud = false;

         for (int i = 0; i < 17; i++) {
            setColor(i, preHudColors[i]);
         }
      }
   }

   private static boolean anyHudPaint() {
      for (boolean flag : hudPainted) {
         if (flag) {
            return true;
         }
      }

      return false;
   }

   private static int preHudColor(int i) {
      return switch (i) {
         case 15 -> accent;
         case 16 -> accent2;
         default -> colors[i];
      };
   }

   private static void setColor(int i, int j) {
      switch (i) {
         case 15:
            accent = j;
            break;
         case 16:
            accent2 = j;
            break;
         default:
            colors[i] = j;
      }

      publishColors();
   }

   static ThemePreset preset() {
      if (PRESET.is("Custom")) {
         return custom();
      } else {
         int i = PRESET.index();
         return PRESETS[Math.max(0, Math.min(PRESETS.length - 1, i))];
      }
   }

   public static void update(float f) {
      if (FrameClock.frame() != lastFrame) {
         lastFrame = FrameClock.frame();
         PanelEffects.enabled = STYLE.is("Depth");
         detectCustomDrift();
         float f2 = 1.0F - (float)Math.exp(-9.0F * f);
         ThemePreset iom2 = preset();

         for (int i = 0; i < 15; i++) {
            colors[i] = Colors.lerp(colors[i], iom2.colors[i], f2);
         }

         tintScale = tintScale + (iom2.tintScale - tintScale) * f2;
         lightness = lightness + ((iom2.light ? 1.0F : 0.0F) - lightness) * f2;
         float f3 = WallpaperManager.luminance();
         wallpaperLuminance = wallpaperLuminance + ((f3 >= 0.0F ? f3 : 0.4F) - wallpaperLuminance) * f2;
         int[] is2 = accentPair(ACCENT.index(), iom2);
         accent = Colors.lerp(accent, is2[0], f2);
         accent2 = Colors.lerp(accent2, GRADIENT.get() ? is2[1] : is2[0], f2);
         tone = Colors.lerp(tone, iom2.accent()[0], f2);
         toneSaturation = Color.RGBtoHSB(tone >> 16 & 0xFF, tone >> 8 & 0xFF, tone & 0xFF, ipo)[1];
         hudBlend = hudBlend + ((PRESET.is("Custom") && anyHudPaint() ? 1.0F : 0.0F) - hudBlend) * f2;
         if (!iom2.light) {
            lastDarkPreset = iom2.name;
         }

         publishColors();
      }
   }

   private static void detectCustomDrift() {
      custom();
      if (seenCustomStamp != Long.MIN_VALUE && seenCustomStamp != customStamp && !PRESET.is("Custom")) {
         PRESET.set("Custom");
      }

      seenCustomStamp = customStamp;
   }

   private static void publishColors() {
      window = colors[0];
      panel = colors[1];
      card = colors[2];
      cardHover = colors[3];
      stroke = colors[4];
      field = colors[5];
      fieldHover = colors[6];
      track = colors[7];
      text = colors[8];
      textDim = colors[9];
      textMuted = colors[10];
      divider = colors[11];
      shadow = colors[12];
      knob = colors[13];
      hover = colors[14];
   }

   static int[] accentPair(int i, ThemePreset arg) {
      String text = accentNames[Math.max(0, Math.min(accentNames.length - 1, i))];
      switch (text) {
         case "Custom":
            return customAccent();
         case "Auto":
            return arg.accent();
         case "Mono":
            return arg.light() ? monoLight : monoDark;
         default:
            return accentPalettes[i];
      }
   }

   static int[] customAccent() {
      float f = (float)HUE.get();
      float f2 = (float)SATURATION.get();
      float f3 = (float)BRIGHTNESS.get();
      return new int[]{Colors.hsv(f, f2, f3), Colors.hsv(f + 0.09F, Math.min(1.0F, f2 * 1.05F), f3)};
   }

   static void resetLook() {
      PRESET.reset();
      ACCENT.reset();
      GRADIENT.reset();
      STYLE.reset();
      ROUNDNESS.reset();
   }

   static void choose(String string) {
      PRESET.set(string);
      ACCENT.set("Auto");
      String text = wallpaperOf(string);
      if (text != null) {
         WallpaperManager.select(text);
      }
   }

   static String wallpaperOf(String string) {
      return switch (string) {
         case "Jldlc Black" -> "video:jl-dark";
         case "Jldlc White" -> "video:jl-light";
         default -> null;
      };
   }

   static void toggleLight() {
      ThemePreset iom2 = preset();
      if (!iom2.name.equals("Jldlc Black") && !iom2.name.equals("Jldlc White")) {
         choose(iom2.light ? lastDarkPreset : (iom2.isGlass() ? "Mist" : "Frost"));
      } else {
         choose(iom2.light ? "Jldlc Black" : "Jldlc White");
      }
   }

   public static void cycle(int i) {
      if (i < 0) {
         PRESET.cyclePrev();
      } else {
         PRESET.cycle();
      }

      ACCENT.set("Auto");
   }

   public static String presetName() {
      return PRESET.get();
   }

   public static String shownName(String string) {
      return "Custom".equals(string) ? Localization.s("Custom", "Своя") : Localization.value(string);
   }

   public static boolean isLight() {
      return lightness > 0.5F;
   }

   public static float lightness() {
      return lightness;
   }

   public static float tintScale() {
      return tintScale;
   }

   public static float windowTint() {
      return Math.max(Math.min(1.0F, (float)GlassTheme.TINT.get() * tintScale), contrastFloor());
   }

   public static float photoDarken() {
      return Math.max(Math.max((float)WallpaperManager.DARKEN.get(), 0.3F), contrastFloor());
   }

   public static int photoTone() {
      return Colors.lerp(-1, tone, (0.5F - 0.32F * lightness) * Math.min(1.0F, toneSaturation * 1.4F));
   }

   public static int logoTint() {
      return Colors.lerp(-1, accent, 0.55F);
   }

   public static int tone() {
      return tone;
   }

   public static int hudFill(float f) {
      float f2 = 1.0F - Math.max(0.0F, Math.min(1.0F, f));
      float f3 = hudPainted[0] ? 1.0F - hudBlend : 1.0F;
      int i = lightness > 0.5F ? Colors.lerp(tone, -1, 0.55F) : Colors.shade(tone, 0.5F);
      int i2 = Colors.lerp(window, i, Math.min(0.75F, (0.25F + f2) * 0.85F) * toneSaturation * f3);
      return Colors.withAlpha(i2, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, f))));
   }

   public static int hudEdge() {
      int i = Colors.lerp(stroke, tone, 0.35F + 0.4F * toneSaturation);
      return Colors.withAlpha(i, Math.round(40.0F + 70.0F * toneSaturation));
   }

   private static float contrastFloor() {
      float f = Colors.luminance(window);
      float f2;
      if (lightness > 0.5F) {
         float f3 = 0.7F;
         f2 = f - wallpaperLuminance > 0.05F ? (f3 - wallpaperLuminance) / (f - wallpaperLuminance) : 0.0F;
      } else {
         float f4 = 0.34F;
         f2 = wallpaperLuminance - f > 0.05F ? (wallpaperLuminance - f4) / (wallpaperLuminance - f) : 0.0F;
      }

      return Math.max(0.0F, Math.min(0.92F, f2));
   }

   public static int accent() {
      return accent;
   }

   public static int accent2() {
      return accent2;
   }

   public static int accent(int i) {
      return Colors.withAlpha(accent, i);
   }

   public static int onAccent() {
      return Colors.luminance(accent) > 0.62F ? -15592938 : -1;
   }

   public static float r(float f) {
      return f * (float)ROUNDNESS.get();
   }

   static {
      publishColors();
   }
}
