package jldlc.internal;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;

public final class PotionEffectSpec {
   private final Holder<MobEffect> emd;
   private final int eme;
   private final int emf;

   public PotionEffectSpec(Holder<MobEffect> effect, int level, int duration) {
      this.emd = effect;
      this.eme = level;
      this.emf = duration;
   }

   public Holder<MobEffect> effect() {
      return this.emd;
   }

   public int level() {
      return this.eme;
   }

   public int duration() {
      return this.emf;
   }
}
