package jldlc.internal;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class AttributeModifierEntry {
   private final Holder<Attribute> elx;
   private final double ely;
   private final Operation elz;

   public AttributeModifierEntry(Holder<Attribute> attribute, double amount, Operation operation) {
      this.elx = attribute;
      this.ely = amount;
      this.elz = operation;
   }

   public Holder<Attribute> attribute() {
      return this.elx;
   }

   public double amount() {
      return this.ely;
   }

   public Operation operation() {
      return this.elz;
   }
}
