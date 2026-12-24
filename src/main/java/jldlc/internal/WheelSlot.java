package jldlc.internal;

import net.minecraft.world.item.ItemStack;

public final class WheelSlot {
   private final ItemStack icon;
   private final String title;
   private final String note;
   private final float cooldown;
   private final boolean usable;

   public WheelSlot(ItemStack icon, String title, String note, float cooldown, boolean usable) {
      this.icon = icon;
      this.title = title;
      this.note = note;
      this.cooldown = cooldown;
      this.usable = usable;
   }

   public ItemStack icon() {
      return this.icon;
   }

   public String title() {
      return this.title;
   }

   public String note() {
      return this.note;
   }

   public float cooldown() {
      return this.cooldown;
   }

   public boolean usable() {
      return this.usable;
   }
}
