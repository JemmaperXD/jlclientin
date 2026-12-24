package jldlc.internal;

public final class PartyChatMessage {
   private final String sender;
   private final String content;
   private final long timestamp;

   public PartyChatMessage(String from, String c, long at) {
      this.sender = from;
      this.content = c;
      this.timestamp = at;
   }

   public String from() {
      return this.sender;
   }

   public String c() {
      return this.content;
   }

   public long at() {
      return this.timestamp;
   }
}
