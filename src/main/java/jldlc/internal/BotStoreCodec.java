package jldlc.internal;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jldlc.net.CloudStore;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class BotStoreCodec {
   private static final byte[] OBFUSCATION_KEY = "jldlc-bots".getBytes(StandardCharsets.UTF_8);

   private BotStoreCodec() {
   }

   private static byte[] xor(byte[] bs) {
      byte[] bs2 = new byte[bs.length];

      for (int i = 0; i < bs.length; i++) {
         bs2[i] = (byte)(bs[i] ^ OBFUSCATION_KEY[i % OBFUSCATION_KEY.length] ^ i * 31);
      }

      return bs2;
   }

   static BotsConfig load() {
      ArrayList list = new ArrayList();
      int i = 0;

      try {
         String text = CloudStore.get("bots");
         if (text == null || text.isBlank()) {
            return new BotsConfig(0, list);
         }

         byte[] bs = Base64.getDecoder().decode(text.trim());
         String text2 = new String(xor(bs), StandardCharsets.UTF_8);
         JsonElement jsonElement = JsonParser.parseString(text2);
         if (!jsonElement.isJsonObject()) {
            return new BotsConfig(0, list);
         }

         JsonObject json = jsonElement.getAsJsonObject();
         if (json.has("v")) {
            i = json.get("v").getAsInt();
         }

         if (json.has("b") && json.get("b").isJsonArray()) {
            for (JsonElement jsonElement2 : json.getAsJsonArray("b")) {
               if (jsonElement2.isJsonObject()) {
                  JsonObject json2 = jsonElement2.getAsJsonObject();
                  if (json2.has("n") && json2.has("a")) {
                     String text3 = json2.has("p") ? json2.get("p").getAsString() : null;
                     boolean flag = !json2.has("r") || json2.get("r").getAsBoolean();
                     list.add(new ServerAccount(json2.get("n").getAsString(), json2.get("a").getAsString(), text3, flag));
                  }
               }
            }
         }
      } catch (Exception exception) {
      }

      return new BotsConfig(i, list);
   }

   static void save(List<BotClient> list, int i) {
      try {
         JsonArray jsonArray = new JsonArray();

         for (BotClient dtv2 : list) {
            JsonObject json = new JsonObject();
            json.addProperty("n", dtv2.getName());
            json.addProperty("a", dtv2.getAddress());
            String text = dtv2.loginPassword();
            if (text != null) {
               json.addProperty("p", text);
            }

            json.addProperty("r", dtv2.isAutoReconnect());
            jsonArray.add(json);
         }

         JsonObject json2 = new JsonObject();
         json2.addProperty("v", i);
         json2.add("b", jsonArray);
         byte[] bs = xor(json2.toString().getBytes(StandardCharsets.UTF_8));
         CloudStore.put("bots", Base64.getEncoder().encodeToString(bs));
      } catch (Exception exception) {
      }
   }
}
