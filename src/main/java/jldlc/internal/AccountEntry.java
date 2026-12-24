package jldlc.internal;

import java.util.UUID;

public final class AccountEntry {
   private final String name;
   private final UUID uuid;
   private final UUID skin;
   private final boolean microsoft;
   private final Object handle;

   AccountEntry(String name, UUID uuid, UUID skin, boolean microsoft, Object handle) {
      this.name = name;
      this.uuid = uuid;
      this.skin = skin;
      this.microsoft = microsoft;
      this.handle = handle;
   }

   public String name() {
      return this.name;
   }

   public UUID uuid() {
      return this.uuid;
   }

   public UUID skin() {
      return this.skin;
   }

   public boolean microsoft() {
      return this.microsoft;
   }

   public Object handle() {
      return this.handle;
   }
}
