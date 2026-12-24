package jldlc.config.settings;

import java.util.Arrays;
import java.util.List;

public class EnumSetting extends Setting {
   private final String defaultMode;
   private List<String> modes;
   private int defaultIndex;
   private int currentIndex;

   public EnumSetting(String string, String string2, String... strings) {
      super(string);
      this.defaultMode = string2;
      this.modes = Arrays.asList(strings);
      int i = this.modes.indexOf(string2);
      this.currentIndex = i < 0 ? 0 : i;
      this.defaultIndex = this.currentIndex;
   }

   public void setModes(List<String> list) {
      if (!list.isEmpty() && !list.equals(this.modes)) {
         String text = this.get();
         this.modes = List.copyOf(list);
         this.defaultIndex = Math.max(0, this.modes.indexOf(this.defaultMode));
         this.currentIndex = this.defaultIndex;
         this.set(text);
      }
   }

   public int index() {
      return this.currentIndex;
   }

   public void reset() {
      this.currentIndex = this.defaultIndex;
   }

   public String get() {
      return this.modes.get(this.currentIndex);
   }

   public boolean is(String string) {
      return this.get().equalsIgnoreCase(string);
   }

   public List<String> getModes() {
      return this.modes;
   }

   public void set(String string) {
      for (int i = 0; i < this.modes.size(); i++) {
         if (this.modes.get(i).equalsIgnoreCase(string)) {
            this.currentIndex = i;
            return;
         }
      }
   }

   public void cycle() {
      this.currentIndex = (this.currentIndex + 1) % this.modes.size();
   }

   public void cyclePrev() {
      this.currentIndex = (this.currentIndex - 1 + this.modes.size()) % this.modes.size();
   }
}
