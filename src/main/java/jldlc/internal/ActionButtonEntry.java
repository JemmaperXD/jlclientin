package jldlc.internal;

public final class ActionButtonEntry {
   private final String labelText;
   private final Icons iconKind;
   private final Runnable onClick;

   public ActionButtonEntry(String label, Icons icon, Runnable action) {
      this.labelText = label;
      this.iconKind = icon;
      this.onClick = action;
   }

   public String label() {
      return this.labelText;
   }

   public Icons icon() {
      return this.iconKind;
   }

   public Runnable action() {
      return this.onClick;
   }
}
