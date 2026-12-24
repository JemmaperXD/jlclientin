package jldlc.internal;

public final class HudEditorMenuItem {
   public final String jbk;
   public final Icons jbl;
   public final Runnable jbm;
   public final HudElement jbn;
   public final float jbo;
   public final float jbp;

   public HudEditorMenuItem(String label, Icons icon, Runnable action, HudElement element, float x, float w) {
      this.jbk = label;
      this.jbl = icon;
      this.jbm = action;
      this.jbn = element;
      this.jbo = x;
      this.jbp = w;
   }

   public String label() {
      return this.jbk;
   }

   public Icons icon() {
      return this.jbl;
   }

   public Runnable action() {
      return this.jbm;
   }

   public HudElement element() {
      return this.jbn;
   }

   public float x() {
      return this.jbo;
   }

   public float w() {
      return this.jbp;
   }
}
