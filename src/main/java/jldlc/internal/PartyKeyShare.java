package jldlc.internal;

public final class PartyKeyShare {
   private final String from;
   private final String box;

   public PartyKeyShare(String from, String box) {
      this.from = from;
      this.box = box;
   }

   public String from() {
      return this.from;
   }

   public String box() {
      return this.box;
   }
}
