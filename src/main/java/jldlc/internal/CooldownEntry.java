package jldlc.internal;

import net.minecraft.world.item.ItemStack;

public final class CooldownEntry {
   public final String izc;
   public final ItemStack izd;
   public final String ize;
   public final long endsAtNanos;
   private final float izg;

   CooldownEntry(String key, ItemStack stack, String name, long endsAt, float totalSeconds) {
      this.izc = key;
      this.izd = stack;
      this.ize = name;
      this.endsAtNanos = endsAt;
      this.izg = totalSeconds;
   }

   float seconds() {
      return Math.max(0.0F, (float)(this.endsAtNanos - System.nanoTime()) / 1.0E9F);
   }

   float fraction() {
      return Math.min(1.0F, this.seconds() / Math.max(0.05F, this.izg));
   }

   public String key() {
      return this.izc;
   }

   public ItemStack stack() {
      return this.izd;
   }

   public String name() {
      return this.ize;
   }

   public long endsAt() {
      return this.endsAtNanos;
   }

   public float totalSeconds() {
      return this.izg;
   }
}
