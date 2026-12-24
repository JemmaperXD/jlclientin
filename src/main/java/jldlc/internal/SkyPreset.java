package jldlc.internal;

public enum SkyPreset {
   AURORA("Aurora", -7709441, -2513153, 1.0F, 0.34F),
   NEBULA("Nebula", -10914817, -42561, 1.0F, 0.16F),
   GALAXY("Galaxy", -9200897, -1654785, 1.0F, 0.08F),
   SUNSET("Sunset", -29632, -45696, 0.6F, 0.36F),
   CLOUDS("Clouds", -10904833, -1, 0.0F, 0.62F);

   public final String title;
   public final int color1;
   public final int color2;
   public final float stars;
   public final float luminance;
   private static final long START_NANOS = System.nanoTime();

   private SkyPreset(String string2, int j, int k, float f, float g) {
      this.title = string2;
      this.color1 = j;
      this.color2 = k;
      this.stars = f;
      this.luminance = g;
   }

   public int id() {
      return this.ordinal() + 1;
   }

   public static SkyPreset of(String string) {
      for (SkyPreset uxt2 : values()) {
         if (uxt2.title.equalsIgnoreCase(string)) {
            return uxt2;
         }
      }

      return AURORA;
   }

   public static String[] titles() {
      SkyPreset[] uxts = values();
      String[] texts = new String[uxts.length];

      for (int i = 0; i < uxts.length; i++) {
         texts[i] = uxts[i].title;
      }

      return texts;
   }

   public static float time() {
      return (float)(System.nanoTime() - START_NANOS) / 1.0E9F;
   }
}
