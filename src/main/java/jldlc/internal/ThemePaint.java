package jldlc.internal;

public final class ThemePaint {
   private final String name;
   private final int slot;
   private final boolean hud;

   ThemePaint(String name, int slot, boolean hud) {
      this.name = name;
      this.slot = slot;
      this.hud = hud;
   }

   boolean hasAlpha() {
      return this.slot != 0 && this.slot != 15 && this.slot != 16;
   }

   public String name() {
      return this.name;
   }

   public int slot() {
      return this.slot;
   }

   public boolean hud() {
      return this.hud;
   }
}
