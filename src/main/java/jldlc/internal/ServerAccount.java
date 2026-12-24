package jldlc.internal;

public final class ServerAccount {
   private final String accountName;
   private final String serverAddress;
   private final String accountPassword;
   private final boolean autoReconnectEnabled;

   ServerAccount(String name, String address, String password, boolean autoReconnect) {
      this.accountName = name;
      this.serverAddress = address;
      this.accountPassword = password;
      this.autoReconnectEnabled = autoReconnect;
   }

   public String name() {
      return this.accountName;
   }

   public String address() {
      return this.serverAddress;
   }

   public String password() {
      return this.accountPassword;
   }

   public boolean autoReconnect() {
      return this.autoReconnectEnabled;
   }
}
