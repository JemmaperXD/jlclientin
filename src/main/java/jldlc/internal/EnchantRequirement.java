package jldlc.internal;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.resources.ResourceKey;

public final class EnchantRequirement {
   private final ResourceKey<Enchantment> key;
   private final int level;
   private final boolean deny;

   public EnchantRequirement(ResourceKey<Enchantment> key, int level, boolean deny) {
      this.key = key;
      this.level = level;
      this.deny = deny;
   }

   public ResourceKey<Enchantment> key() {
      return this.key;
   }

   public int level() {
      return this.level;
   }

   public boolean deny() {
      return this.deny;
   }
}
