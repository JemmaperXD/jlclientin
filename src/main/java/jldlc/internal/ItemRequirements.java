package jldlc.internal;

import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.core.Holder;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class ItemRequirements {
   private static final double pin = 0.001;

   private ItemRequirements() {
   }

   public static AttributeRequirement flat(Holder<Attribute> arg, double d) {
      return new AttributeRequirement(arg, d, Operation.ADD_VALUE);
   }

   public static AttributeRequirement scaled(Holder<Attribute> arg, double d) {
      return new AttributeRequirement(arg, d, Operation.ADD_MULTIPLIED_BASE);
   }

   public static PotionEffectRequirement effect(Holder<MobEffect> arg, int i, int j) {
      return new PotionEffectRequirement(arg, i, j);
   }

   static boolean attrs(ItemStack arg, List<AttributeRequirement> list) {
      ItemAttributeModifiers attributeModifiersComponent = (ItemAttributeModifiers)arg.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);

      for (AttributeRequirement pia2 : list) {
         if (!pia2.in(attributeModifiersComponent)) {
            return false;
         }
      }

      return true;
   }

   static boolean effects(ItemStack arg, List<PotionEffectRequirement> list) {
      PotionContents potionContentsComponent = (PotionContents)arg.get(DataComponents.POTION_CONTENTS);
      if (potionContentsComponent == null) {
         return false;
      } else {
         int i = 0;

         for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
            i++;
         }

         if (i != list.size()) {
            return false;
         } else {
            for (PotionEffectRequirement pig2 : list) {
               if (!pig2.in(potionContentsComponent)) {
                  return false;
               }
            }

            return true;
         }
      }
   }
}
