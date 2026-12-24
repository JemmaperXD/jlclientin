package jldlc.internal;

public final class ModuleBindEntry {
   public final String name;
   public final int key;
   public final boolean enabled;

   ModuleBindEntry(String name, int key, boolean on) {
      this.name = name;
      this.key = key;
      this.enabled = on;
   }

   public String name() {
      return this.name;
   }

   public int key() {
      return this.key;
   }

   public boolean on() {
      return this.enabled;
   }
}
