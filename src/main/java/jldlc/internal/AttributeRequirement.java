package jldlc.internal;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.core.Holder;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;

public final class AttributeRequirement {
   private final Holder<Attribute> pib;
   private final double pic;
   private final Operation pid;

   public AttributeRequirement(Holder<Attribute> attribute, double amount, Operation op) {
      this.pib = attribute;
      this.pic = amount;
      this.pid = op;
   }

   boolean in(ItemAttributeModifiers arg) {
      for (Entry obj : arg.modifiers()) {
         if (obj.attribute().equals(this.pib) && obj.modifier().operation() == this.pid && Math.abs(obj.modifier().amount() - this.pic) < 0.001) {
            return true;
         }
      }

      return false;
   }

   public Holder<Attribute> attribute() {
      return this.pib;
   }

   public double amount() {
      return this.pic;
   }

   public Operation op() {
      return this.pid;
   }
}
