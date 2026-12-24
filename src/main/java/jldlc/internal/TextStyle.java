package jldlc.internal;

public final class TextStyle {
   private final int baseTone;
   private final int accentTone;
   private final float glowAmount;
   private final boolean castShadow;
   private final boolean spawnParticles;
   private final float alphaAmount;

   public TextStyle(int tone, int tone2, float glow, boolean shadow, boolean particles, float alpha) {
      this.baseTone = tone;
      this.accentTone = tone2;
      this.glowAmount = glow;
      this.castShadow = shadow;
      this.spawnParticles = particles;
      this.alphaAmount = alpha;
   }

   public int tone() {
      return this.baseTone;
   }

   public int tone2() {
      return this.accentTone;
   }

   public float glow() {
      return this.glowAmount;
   }

   public boolean shadow() {
      return this.castShadow;
   }

   public boolean particles() {
      return this.spawnParticles;
   }

   public float alpha() {
      return this.alphaAmount;
   }
}
