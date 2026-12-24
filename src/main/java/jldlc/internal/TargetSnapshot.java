package jldlc.internal;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.PlayerSkin;

public final class TargetSnapshot {
   public final String name;
   public final PlayerSkin skin;
   public final float health;
   public final float maxHealth;
   public final float absorption;
   public final boolean jjp;
   public final ItemStack[] armor;
   public final ItemStack mainHand;
   public final ItemStack offHand;
   public final float distance;
   private final int hurtTime;

   public TargetSnapshot(
      String name,
      PlayerSkin skin,
      float health,
      float max,
      float absorption,
      boolean unknown,
      ItemStack[] armor,
      ItemStack main,
      ItemStack off,
      float distance,
      int hurtTime
   ) {
      this.name = name;
      this.skin = skin;
      this.health = health;
      this.maxHealth = max;
      this.absorption = absorption;
      this.jjp = unknown;
      this.armor = armor;
      this.mainHand = main;
      this.offHand = off;
      this.distance = distance;
      this.hurtTime = hurtTime;
   }

   public String name() {
      return this.name;
   }

   public PlayerSkin skin() {
      return this.skin;
   }

   public float health() {
      return this.health;
   }

   public float max() {
      return this.maxHealth;
   }

   public float absorption() {
      return this.absorption;
   }

   public boolean unknown() {
      return this.jjp;
   }

   public ItemStack[] armor() {
      return this.armor;
   }

   public ItemStack main() {
      return this.mainHand;
   }

   public ItemStack off() {
      return this.offHand;
   }

   public float distance() {
      return this.distance;
   }

   public int hurtTime() {
      return this.hurtTime;
   }
}
