package jldlc.internal;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;

public final class PotionEffectEntry {
   public final String key;
   public final Holder<MobEffect> type;
   public final String name;
   public final int ticks;
   public final boolean infinite;
   public final float fraction;
   public final int color;
   public final boolean harmful;

   PotionEffectEntry(String key, Holder<MobEffect> type, String name, int ticks, boolean infinite, float fraction, int color, boolean harmful) {
      this.key = key;
      this.type = type;
      this.name = name;
      this.ticks = ticks;
      this.infinite = infinite;
      this.fraction = fraction;
      this.color = color;
      this.harmful = harmful;
   }

   public String key() {
      return this.key;
   }

   public Holder<MobEffect> type() {
      return this.type;
   }

   public String name() {
      return this.name;
   }

   public int ticks() {
      return this.ticks;
   }

   public boolean infinite() {
      return this.infinite;
   }

   public float fraction() {
      return this.fraction;
   }

   public int color() {
      return this.color;
   }

   public boolean harmful() {
      return this.harmful;
   }
}
