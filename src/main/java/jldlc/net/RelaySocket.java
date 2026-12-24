package jldlc.net;

/**
 * The party relay WebSocket client is disabled in this build: no network access is performed.
 */
public final class RelaySocket {
   private final RelayListener uhj;
   private final java.util.concurrent.atomic.AtomicBoolean uhk = new java.util.concurrent.atomic.AtomicBoolean(true);

   RelaySocket(java.net.URI uRI, RelayListener relayListener) {
      this.uhj = relayListener;
   }

   void send(String text) {
   }

   void close() {
   }
}
