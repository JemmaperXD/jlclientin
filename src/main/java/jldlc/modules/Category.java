package jldlc.modules;


public enum Category {
   COMBAT("Combat"),
   MOVEMENT("Movement"),
   PLAYER("Player"),
   RENDER("Render"),
   MISC("Misc");

   private final String kfb;

   private Category(String string2) {
      this.kfb = string2;
   }

   public String title() {
      return this.kfb;
   }
}
