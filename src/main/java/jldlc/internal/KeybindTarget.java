package jldlc.internal;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class KeybindTarget {
   private final String irl;
   private final IntSupplier irm;
   private final IntConsumer irn;
   private final boolean iro;

   public KeybindTarget(String name, IntSupplier getter, IntConsumer setter, boolean clearable) {
      this.irl = name;
      this.irm = getter;
      this.irn = setter;
      this.iro = clearable;
   }

   public int get() {
      return this.irm.getAsInt();
   }

   public void set(int i) {
      this.irn.accept(i);
   }

   public String name() {
      return this.irl;
   }

   public IntSupplier getter() {
      return this.irm;
   }

   public IntConsumer setter() {
      return this.irn;
   }

   public boolean clearable() {
      return this.iro;
   }
}
