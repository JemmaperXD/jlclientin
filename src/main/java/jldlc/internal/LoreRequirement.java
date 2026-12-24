package jldlc.internal;

public final class LoreRequirement {
   private final String text;
   private final int level;
   private final boolean deny;

   public LoreRequirement(String text, int level, boolean deny) {
      this.text = text;
      this.level = level;
      this.deny = deny;
   }

   public String text() {
      return this.text;
   }

   public int level() {
      return this.level;
   }

   public boolean deny() {
      return this.deny;
   }
}
