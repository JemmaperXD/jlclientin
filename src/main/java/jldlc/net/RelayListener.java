package jldlc.net;

import com.google.gson.JsonObject;

public interface RelayListener {
   void opened(RelaySocket socket);

   void message(RelaySocket socket, JsonObject json);

   void closed(RelaySocket socket, int code, String reason);
}
