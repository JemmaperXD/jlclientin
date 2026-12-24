package jldlc.internal;

public final class FriendEntry {
   public String name;
   public long added;

   public FriendEntry() {
   }

   FriendEntry(String string) {
      this.name = string;
      this.added = System.currentTimeMillis();
   }
}
