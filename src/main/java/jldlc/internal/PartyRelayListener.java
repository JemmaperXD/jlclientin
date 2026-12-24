package jldlc.internal;

import com.google.gson.JsonObject;
import jldlc.net.PartyManager;
import jldlc.net.RelayListener;
import jldlc.net.RelaySocket;

public class PartyRelayListener implements RelayListener {
   public void opened(RelaySocket relaySocket) {
      if (relaySocket == PartyManager.socket) {
         PartyManager.connectedAt = System.currentTimeMillis();
      }
   }

   public void message(RelaySocket relaySocket, JsonObject jsonObject) {
      if (relaySocket == PartyManager.socket) {
         try {
            PartyManager.handleMessage(jsonObject);
         } catch (RuntimeException runtimeException) {
            System.out.println("party message failed: " + runtimeException);
         }
      }
   }

   public void closed(RelaySocket relaySocket, int i, String string) {
      if (relaySocket == PartyManager.socket) {
         PartyManager.socket = null;
         if (i == 4000) {
            PartyManager.connectionState = PartyConnectionState.REPLACED;
            PartyManager.udn = Localization.s(
               "Connected from another game",
               "Подключено из другой игры"
            );
         } else {
            PartyManager.connectionState = PartyConnectionState.RETRY;
            PartyManager.udn = string != null && !string.isBlank() ? string : Localization.s("code ", "код ") + i;
            PartyManager.retries++;
            PartyManager.reconnectAt = System.currentTimeMillis() + Math.min(60000L, 2000L << Math.min(5, PartyManager.retries - 1));
         }

         PartyManager.revision++;
      }
   }
}
