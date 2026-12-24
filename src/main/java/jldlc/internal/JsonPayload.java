package jldlc.internal;

import com.google.gson.JsonObject;

public final class JsonPayload {
   public final JsonObject json = new JsonObject();

   public JsonPayload put(String string, String string2) {
      this.json.addProperty(string, string2);
      return this;
   }
}
