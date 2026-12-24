package jldlc.internal;

public final class CommandBinding {
   public final String id;
   public final String name;
   public final Runnable action;
   public final int defaultKey;
   int key;
   public final KeybindTarget bind;

   CommandBinding(String string, String string2, Runnable runnable) {
      this(string, string2, -1, runnable);
   }

   CommandBinding(String string, String string2, int i, Runnable runnable) {
      this.id = string;
      this.name = string2;
      this.action = runnable;
      this.defaultKey = i;
      this.key = i;
      this.bind = new KeybindTarget(string2, () -> this.key, ix -> this.key = ix, true);
   }

   public int key() {
      return this.key;
   }

   public void reset() {
      this.key = this.defaultKey;
   }
}
