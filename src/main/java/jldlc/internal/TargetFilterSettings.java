package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TargetFilterSettings {
   private static final EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   public final BoolSetting naked = new BoolSetting("Naked", true);
   public final BoolSetting invisible = new BoolSetting("Invisible", true);
   public final BoolSetting armored = new BoolSetting("Armored", true);

   public boolean allows(Entity arg) {
      if (!this.invisible.get() && invisible(arg)) {
         return false;
      } else if (arg instanceof Player player) {
         return armor(player) ? this.armored.get() : this.naked.get();
      } else {
         return true;
      }
   }

   public static boolean invisible(Entity arg) {
      return arg.isInvisible() || arg instanceof LivingEntity living && living.hasEffect(MobEffects.INVISIBILITY);
   }

   public static boolean armor(LivingEntity arg) {
      for (EquipmentSlot equipmentSlot : armorSlots) {
         ItemStack stack = arg.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty() && !stack.is(Items.ELYTRA)) {
            return true;
         }
      }

      return false;
   }
}
