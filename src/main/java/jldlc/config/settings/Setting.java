package jldlc.config.settings;

import java.util.function.BooleanSupplier;

public abstract class Setting {
   private final String vmp;
   private BooleanSupplier vmq;
   private BooleanSupplier vmr;

   protected Setting(String string) {
      this.vmp = string;
   }

   public String getName() {
      return this.vmp;
   }

   public void activeWhen(BooleanSupplier booleanSupplier) {
      this.vmq = booleanSupplier;
   }

   public BooleanSupplier activeCondition() {
      return this.vmq;
   }

   public void visibleWhen(BooleanSupplier booleanSupplier) {
      this.vmr = booleanSupplier;
   }

   public BooleanSupplier visibleCondition() {
      return this.vmr;
   }
}
