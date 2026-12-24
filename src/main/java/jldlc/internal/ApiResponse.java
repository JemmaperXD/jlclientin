package jldlc.internal;

import com.google.gson.JsonObject;

public final class ApiResponse {
   private final int status;
   private final JsonObject body;

   public ApiResponse(int status, JsonObject body) {
      this.status = status;
      this.body = body;
   }

   public boolean ok() {
      return this.status == 200 && this.body.has("ok") && this.body.get("ok").getAsBoolean();
   }

   public String error() {
      return this.body.has("error") && this.body.get("error").isJsonPrimitive()
         ? this.body.get("error").getAsString()
         : "http " + this.status;
   }

   public int status() {
      return this.status;
   }

   public JsonObject body() {
      return this.body;
   }
}
