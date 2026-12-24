package jldlc.internal;

public final class ActionButton {
   private final String label;
   private final Icons icon;
   private final Runnable action;

   public ActionButton(String label, Icons icon, Runnable action) {
      this.label = label;
      this.icon = icon;
      this.action = action;
   }

   public String label() {
      return this.label;
   }

   public Icons icon() {
      return this.icon;
   }

   public Runnable action() {
      return this.action;
   }
}
