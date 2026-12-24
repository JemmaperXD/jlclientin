package jldlc.internal;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.core.Holder;

public final class PotionEffectRequirement {
   private final Holder<MobEffect> effect;
   private final int level;
   private final int duration;

   public PotionEffectRequirement(Holder<MobEffect> effect, int level, int duration) {
      this.effect = effect;
      this.level = level;
      this.duration = duration;
   }

   boolean in(PotionContents arg) {
      for (MobEffectInstance statusEffectInstance : arg.getAllEffects()) {
         if (statusEffectInstance.getEffect().equals(this.effect) && statusEffectInstance.getAmplifier() + 1 == this.level && statusEffectInstance.getDuration() >= this.duration) {
            return true;
         }
      }

      return false;
   }

   public Holder<MobEffect> effect() {
      return this.effect;
   }

   public int level() {
      return this.level;
   }

   public int duration() {
      return this.duration;
   }
}
