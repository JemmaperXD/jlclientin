package jldlc.config.settings;

public class StringSetting extends Setting {
   private final String defaultText;
   private final int lengthLimit;
   private String value;
   private String exampleText;

   public StringSetting(String string, String string2, int i) {
      super(string);
      this.defaultText = string2;
      this.lengthLimit = i;
      this.value = string2;
   }

   public String get() {
      return this.value;
   }

   public void set(String string) {
      if (string == null) {
         string = "";
      }

      this.value = string.length() > this.lengthLimit ? string.substring(0, this.lengthLimit) : string;
   }

   public int maxLength() {
      return this.lengthLimit;
   }

   public String defaultValue() {
      return this.defaultText;
   }

   public StringSetting example(String string) {
      this.exampleText = string;
      return this;
   }

   public String example() {
      return this.exampleText;
   }

   public void reset() {
      this.value = this.defaultText;
   }
}
