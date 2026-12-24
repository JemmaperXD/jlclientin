package jldlc.config.settings;

public class KeybindSetting extends Setting {
   private final int vlr;
   private int vls;

   public KeybindSetting(String string) {
      this(string, -1);
   }

   public KeybindSetting(String string, int i) {
      super(string);
      this.vlr = i;
      this.vls = i;
   }

   public int get() {
      return this.vls;
   }

   public void set(int i) {
      this.vls = i;
   }

   public boolean isBound() {
      return this.vls != -1;
   }

   public void reset() {
      this.vls = this.vlr;
   }
}
