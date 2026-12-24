package jldlc.config.settings;

public class BoolSetting extends Setting {
   private final boolean vkm;
   private boolean vkn;

   public BoolSetting(String string, boolean bl) {
      super(string);
      this.vkm = bl;
      this.vkn = bl;
   }

   public boolean get() {
      return this.vkn;
   }

   public void set(boolean bl) {
      this.vkn = bl;
   }

   public void toggle() {
      this.vkn = !this.vkn;
   }

   public void reset() {
      this.vkn = this.vkm;
   }
}
