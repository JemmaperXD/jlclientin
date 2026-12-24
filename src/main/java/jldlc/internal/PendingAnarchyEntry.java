package jldlc.internal;

public final class PendingAnarchyEntry {
   final Object owner;
   final String anarchy;
   long seen;

   PendingAnarchyEntry(Object object, String string, long l) {
      this.owner = object;
      this.anarchy = string;
      this.seen = l;
   }
}
