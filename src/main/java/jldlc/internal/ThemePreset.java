package jldlc.internal;

public final class ThemePreset {
   public final String name;
   private final String group;
   public final int[] colors;
   public final float tintScale;
   public final boolean light;
   private final int[] accent;

   ThemePreset(String name, String group, int[] colors, float tintScale, boolean light, int[] accent) {
      this.name = name;
      this.group = group;
      this.colors = colors;
      this.tintScale = tintScale;
      this.light = light;
      this.accent = accent;
   }

   int color(int i) {
      return this.colors[i];
   }

   boolean isGlass() {
      return this.tintScale < 0.9F;
   }

   public String name() {
      return this.name;
   }

   public String group() {
      return this.group;
   }

   public int[] colors() {
      return this.colors;
   }

   public float tintScale() {
      return this.tintScale;
   }

   public boolean light() {
      return this.light;
   }

   public int[] accent() {
      return this.accent;
   }
}
