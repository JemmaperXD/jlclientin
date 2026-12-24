package jldlc.internal;

public final class AnarchyPresence {
   public final String piw;
   public final long pix;

   public AnarchyPresence(String anarchy, long seen) {
      this.piw = anarchy;
      this.pix = seen;
   }

   public String anarchy() {
      return this.piw;
   }

   public long seen() {
      return this.pix;
   }
}
