package jldlc.net;

import jldlc.internal.JLog;
import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.internal.FriendList;
import jldlc.internal.BackgroundEntry;
import jldlc.internal.HudManager;
import jldlc.internal.PartyInvite;
import jldlc.internal.Waypoint;
import jldlc.internal.PartyMemberInfo;
import jldlc.internal.JsonPayload;
import jldlc.internal.PartyKeyShare;
import jldlc.internal.PartyChatMessage;
import jldlc.internal.PartyConnectionState;
import jldlc.internal.PartyCrypto;
import jldlc.internal.PartyMarksHud;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.internal.ClientSoundPlayer;
import jldlc.internal.Localization;
import jldlc.internal.WaypointStore;
import jldlc.modules.player.FastUse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jldlc.cosmetic.Cosmetics;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult.Type;

public final class PartyManager {
   public static final String DEFAULT_RELAY = "";
   public static final int MAX_MEMBERS = 8;
   public static final int CODE_LEN = 6;
   public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
   public static final int DANGER = -1096636;
   public static final int[] COLORS = new int[]{-14494738, -340971, -5796870, -11870592, -290244, -757066, -10443270, -1906448};
   public static final BoolSetting ENABLED = new BoolSetting("Party", true);
   public static final NumberSetting MARK_TIME = new NumberSetting("Mark time", 20.0, 5.0, 60.0, 1.0)
      .unit("s");
   public static final BoolSetting SOUNDS = new BoolSetting("Sounds", true);
   public static final NumberSetting VOLUME = new NumberSetting("Volume", 0.7, 0.05, 1.5, 0.05).percent();
   public static final ActionButtonsSetting LISTEN = new ActionButtonsSetting(
      "Listen",
      new ActionButton("Mark", Icons.PIN, () -> playCue("Ping", null)),
      new ActionButton("Danger", Icons.ALERT, () -> playCue("Danger", null)),
      new ActionButton("Player", Icons.COMBAT, () -> playCue("Lock", null))
   );
   public static final List<Setting> OPTIONS = List.of(MARK_TIME, SOUNDS, VOLUME, LISTEN);
   public static final List<Setting> ALL = List.of(ENABLED, MARK_TIME, SOUNDS, VOLUME);
   private static final double MARK_REACH = 400.0;
   private static final long DOUBLE_PRESS_MS = 400L;
   private static final int MAX_OWN_MARKS = 3;
   private static final long uck = 25000L;
   private static final long ucl = 1000L;
   private static final long NEEDKEY_INTERVAL_MS = 10000L;
   private static final int MAX_KEY_EPOCHS = 3;
   private static final int MAX_COSMETICS_LEN = 1000;
   private static final long LATE_MESSAGE_MS = 15000L;
   private static final int MAX_PENDING_MESSAGES = 32;
   private static final List<PartyMemberInfo> memberList = new ArrayList<>();
   private static final List<PartyInvite> inviteList = new ArrayList<>();
   private static final List<Waypoint> markList = new ArrayList<>();
   private static final Map<Integer, byte[]> keysByEpoch = new TreeMap<>();
   private static final Set<String> pendingLookups = new HashSet<>();
   private static final List<PartyKeyShare> keyShares = new ArrayList<>();
   private static final List<PartyChatMessage> pendingMessages = new ArrayList<>();
   private static final Set<String> addedFriends = new HashSet<>();
   private static final Map<String, PartyInvite> acceptedInvites = new HashMap<>();
   private static final Map<String, Long> keyShareAt = new HashMap<>();
   private static String cloudKey;
   private static PrivateKey udc;
   private static String publicKey;
   private static String keyPartyId;
   private static int keyEpoch;
   private static byte[] newPartyKey;
   public static RelaySocket socket;
   private static String udi;
   public static PartyConnectionState connectionState = PartyConnectionState.OFF;
   private static String ownCode;
   private static String partyId;
   private static String leaderCode;
   public static String udn;
   public static long reconnectAt;
   public static int retries;
   public static long connectedAt;
   private static long udr;
   private static String lastStatus;
   private static long needKeyAt;
   private static long lastDecryptFailAt;
   private static long lastMarkAt;
   private static Waypoint lastMark;
   public static int revision;
   private static String friendsPartyId;
   private static String noticeText;
   private static boolean noticeIsError;
   private static int noticeCounter;

   private PartyManager() {
   }

   public static int version() {
      return revision;
   }

   public static PartyConnectionState status() {
      return connectionState;
   }

   public static String lastError() {
      return udn;
   }

   public static String code() {
      return ownCode;
   }

   public static String prettyCode() {
      return pretty(ownCode);
   }

   public static String pretty(String text) {
      return text != null && text.length() == 6 ? text.substring(0, 3) + "-" + text.substring(3) : text;
   }

   public static String fingerprint() {
      return publicKey == null ? null : PartyCrypto.fingerprint(publicKey);
   }

   public static boolean inParty() {
      return partyId != null;
   }

   public static boolean secured() {
      return partyId != null && partyId.equals(keyPartyId) && keysByEpoch.containsKey(keyEpoch);
   }

   public static String leader() {
      return leaderCode;
   }

   public static boolean isLeader() {
      return ownCode != null && ownCode.equals(leaderCode);
   }

   public static List<PartyMemberInfo> members() {
      return Collections.unmodifiableList(memberList);
   }

   public static List<PartyInvite> invites() {
      long l = System.currentTimeMillis();
      inviteList.removeIf(invite -> invite.until < l);
      return Collections.unmodifiableList(inviteList);
   }

   public static List<Waypoint> marks() {
      return markList;
   }

   public static int noticeSeq() {
      return noticeCounter;
   }

   public static String notice() {
      return noticeText;
   }

   public static boolean noticeError() {
      return noticeIsError;
   }

   public static boolean online() {
      return connectionState == PartyConnectionState.ONLINE;
   }

   public static String relay() {
      return "";
   }

   public static String normalize(String text) {
      if (text == null) {
         return null;
      } else {
         StringBuilder stringBuilder = new StringBuilder();

         for (char ch : text.toUpperCase(Locale.ROOT).toCharArray()) {
            if ("ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                  .indexOf(ch)
               >= 0) {
               stringBuilder.append(ch);
            } else if (Character.isLetterOrDigit(ch)) {
               return null;
            }
         }

         return stringBuilder.length() == 6 ? stringBuilder.toString() : null;
      }
   }

   public static PartyMemberInfo member(String text) {
      for (PartyMemberInfo ubm2 : memberList) {
         if (ubm2.code.equals(text)) {
            return ubm2;
         }
      }

      return null;
   }

   public static String cosmeticsOf(String text) {
      if (text != null && ownCode != null) {
         for (PartyMemberInfo ubm2 : memberList) {
            if (!ubm2.code.equals(ownCode)
               && ubm2.online
               && ubm2.cosmetics != null
               && text.equalsIgnoreCase(ubm2.name)
               && (ubm2.world == null || sameWorld(ubm2) || onThisServer(ubm2.name))) {
               return ubm2.cosmetics;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   static boolean onThisServer(String text) {
      return text != null && FriendList.listEntry(text) != null;
   }

   public static PartyMemberInfo self() {
      return ownCode == null ? null : member(ownCode);
   }

   public static boolean sameWorld(PartyMemberInfo ubm2) {
      return ubm2.world != null && sameServer(ubm2.world, WaypointStore.worldId());
   }

   public static boolean sameServer(String text, String text2) {
      return text != null && text2 != null && serverKey(text).equals(serverKey(text2));
   }

   static String serverKey(String text) {
      String text2 = text.trim().toLowerCase(Locale.ROOT);
      if (!text2.startsWith("mp:")) {
         return text2;
      } else {
         String text3 = text2.substring(3);
         int i = text3.indexOf(58);
         if (i > 0 && i == text3.lastIndexOf(58)) {
            text3 = text3.substring(0, i);
         }

         while (text3.endsWith(".")) {
            text3 = text3.substring(0, text3.length() - 1);
         }

         if (!text3.matches("[0-9.]+") && text3.indexOf(58) < 0) {
            String[] texts = text3.split("[.]");
            if (texts.length > 2) {
               text3 = texts[texts.length - 2] + "." + texts[texts.length - 1];
            }

            return "mp:" + text3;
         } else {
            return "mp:" + text3;
         }
      }
   }

   public static boolean visible(Waypoint ubj2) {
      if (!Objects.equals(ubj2.dim, WaypointStore.dimensionId())) {
         return false;
      } else {
         return !ubj2.mine && !sameServer(ubj2.world, WaypointStore.worldId()) ? ubj2.name != null && (FriendList.inWorld(ubj2.name) != null || onThisServer(ubj2.name)) : true;
      }
   }

   public static void invite(String text) {
      String text2 = normalize(text);
      if (text2 == null) {
         showNotice(
            Localization.s(
               "Codes look like ABC-234",
               "Код выглядит как ABC-234"
            ),
            true
         );
      } else if (text2.equals(ownCode)) {
         showNotice(
            Localization.s(
               "That's your own code",
               "Это ваш код"
            ),
            true
         );
      } else if (inParty() && !secured()) {
         requestKey();
         showNotice(
            Localization.s(
               "Waiting for the party key, try again",
               "Ждём ключ пати, попробуйте ещё раз"
            ),
            true
         );
      } else if (!send(payloadOf("lookup").put("code", text2))) {
         showNotice(notConnectedMessage(), true);
      } else {
         pendingLookups.add(text2);
      }
   }

   public static void accept(PartyInvite ubg2) {
      inviteList.remove(ubg2);
      if (ubg2.key != null) {
         acceptedInvites.put(ubg2.party, ubg2);
      }

      revision++;
      send(
         payloadOf("accept").put("party", ubg2.party)
      );
   }

   public static void decline(PartyInvite ubg2) {
      inviteList.remove(ubg2);
      revision++;
      send(payloadOf("decline").put("party", ubg2.party));
   }

   public static void leave() {
      if (send(payloadOf("leave"))) {
         clearParty();
         showNotice(
            Localization.s(
               "You left the party",
               "Вы вышли из пати"
            ),
            false
         );
      }
   }

   public static void kick(PartyMemberInfo ubm2) {
      send(payloadOf("kick").put("code", ubm2.code));
   }

   public static void newCode() {
      if (!send(payloadOf("newcode"))) {
         showNotice(notConnectedMessage(), true);
      }
   }

   public static void reconnect() {
      resetAll();
      connectionState = PartyConnectionState.OFF;
      reconnectAt = 0L;
      retries = 0;
   }

   public static void markKey() {
      Minecraft client = Minecraft.getInstance();
      Entity entity = client.getCameraEntity();
      if (client.player != null && client.level != null && entity != null) {
         if (!inParty()) {
            alert(
               Localization.s(
                  "Not in a party: Friends tab, Party",
                  "Вы не в пати: вкладка Друзья, Пати"
               )
            );
         } else if (!secured()) {
            requestKey();
            alert(
               Localization.s(
                  "Waiting for the party key",
                  "Ждём ключ пати"
               )
            );
         } else {
            long l = System.currentTimeMillis();
            String text = WaypointStore.worldId();
            String text2 = WaypointStore.dimensionId();
            if (lastMark != null && !lastMark.danger() && l - lastMarkAt < 400L && markList.contains(lastMark)) {
               lastMark.kind = 1;
               lastMark.born = l;
               lastMark.color = -1096636;
               lastMarkAt = 0L;
               sendMark(lastMark);
               playCue("Danger", null);
            } else {
               Vec3 vec = entity.getEyePosition(1.0F);
               Vec3 vec2 = entity.getViewVector(1.0F);
               Waypoint ubj2 = null;
               double d = Math.cos(Math.toRadians(2.5));

               for (Waypoint ubj3 : markList) {
                  if (ubj3.mine && visible(ubj3)) {
                     Vec3 vec3 = PartyMarksHud.anchor(ubj3, 1.0F).subtract(vec);
                     double d2 = vec3.length();
                     if (!(d2 < 0.001)) {
                        double d3 = vec3.dot(vec2) / d2;
                        if (d3 > d) {
                           d = d3;
                           ubj2 = ubj3;
                        }
                     }
                  }
               }

               if (ubj2 != null) {
                  markList.remove(ubj2);
                  JsonObject json = new JsonObject();
                  json.addProperty("t", "unmark");
                  json.addProperty("id", ubj2.id);
                  sendMessage(json);
                  lastMark = null;
                  playCue("Unping", null);
               } else {
                  Waypoint ubj4 = new Waypoint();
                  Player player = FriendList.aimed(client, 160.0);
                  if (player != null) {
                     ubj4.target = FriendList.nameOf(player);
                     ubj4.x = player.getX();
                     ubj4.y = player.getY();
                     ubj4.z = player.getZ();
                  } else {
                     HitResult hit = entity.pick(400.0, 1.0F, false);
                     if (hit == null || hit.getType() == Type.MISS) {
                        alert(
                           Localization.s(
                              "Too far to mark",
                              "Слишком далеко для метки"
                           )
                        );
                        return;
                     }

                     Vec3 vec4 = hit.getLocation();
                     ubj4.x = vec4.x;
                     ubj4.y = vec4.y;
                     ubj4.z = vec4.z;
                  }

                  ubj4.from = ownCode;
                  ubj4.name = client.getUser().getName();
                  ubj4.id = PartyCrypto.RANDOM.nextInt(Integer.MAX_VALUE);
                  ubj4.world = text;
                  ubj4.dim = text2;
                  ubj4.born = l;
                  ubj4.life = Math.round(MARK_TIME.get() * 1000.0);
                  ubj4.mine = true;
                  PartyMemberInfo ubm2 = self();
                  ubj4.color = ubm2 != null ? ubm2.color : COLORS[0];
                  storeMark(ubj4);
                  sendMark(ubj4);
                  JLog.out
                     .println(
                        "party mark placed at "
                           + Math.round(ubj4.x)
                           + " "
                           + Math.round(ubj4.y)
                           + " "
                           + Math.round(ubj4.z)
                           + (ubj4.target != null ? " on " + ubj4.target : "")
                           + " in "
                           + text
                           + " "
                           + text2
                     );
                  lastMark = ubj4;
                  lastMarkAt = l;
                  playCue(ubj4.target != null ? "Lock" : "Ping", null);
               }
            }
         }
      }
   }

   private static void sendMark(Waypoint ubj2) {
      JsonObject json = new JsonObject();
      json.addProperty("t", "mark");
      json.addProperty("id", ubj2.id);
      json.addProperty("x", ubj2.x);
      json.addProperty("y", ubj2.y);
      json.addProperty("z", ubj2.z);
      json.addProperty("w", ubj2.world);
      json.addProperty("d", ubj2.dim);
      json.addProperty("k", ubj2.kind);
      json.addProperty("n", ubj2.name);
      if (ubj2.target != null) {
         json.addProperty("p", ubj2.target);
      }

      sendMessage(json);
   }

   private static void storeMark(Waypoint ubj2) {
      markList.removeIf(var1x -> var1x.from.equals(ubj2.from) && var1x.id == ubj2.id);
      int i = 0;

      for (Waypoint ubj3 : markList) {
         if (ubj3.from.equals(ubj2.from)) {
            i++;
         }
      }

      if (i >= 3) {
         for (Waypoint ubj4 : markList) {
            if (ubj4.from.equals(ubj2.from)) {
               markList.remove(ubj4);
               break;
            }
         }
      }

      markList.add(ubj2);
   }

   private static void playCue(String text, Vec3 vec) {
      if (SOUNDS.get()) {
         float f = 0.0F;
         float f2 = 0.0F;
         Minecraft client = Minecraft.getInstance();
         if (vec != null && client.player != null) {
            Vec3 vec2 = client.player.getEyePosition();
            double d = vec.x - vec2.x;
            double d2 = vec.z - vec2.z;
            double d3 = Math.toRadians(client.player.getYRot());
            double d4 = -d * Math.cos(d3) - d2 * Math.sin(d3);
            double d5 = -d * Math.sin(d3) + d2 * Math.cos(d3);
            double d6 = Math.hypot(d4, d5);
            if (d6 > 1.5) {
               f = (float)(d4 / d6 * 0.85);
               f2 = (float)(-d5 / d6);
            }
         }

         ClientSoundPlayer.cue(text, (float)VOLUME.get(), f, f2);
      }
   }

   public static void tick(Minecraft client) {
      long l = System.currentTimeMillis();
      markList.removeIf(ping -> l - ping.born > ping.life);
      if (socket != null) {
         resetAll();
      }
      if (connectionState != PartyConnectionState.OFF) {
         connectionState = PartyConnectionState.OFF;
      }
   }

   private static void sendStatus(Minecraft client) {
      if (secured()) {
         String text = client.getUser().getName();
         String text2 = WaypointStore.worldId();
         String text3 = WaypointStore.dimensionId();
         String text4 = Cosmetics.shareCode();
         String text5 = partyId
            + "|"
            + keyEpoch
            + "|"
            + text
            + "|"
            + text2
            + "|"
            + text3
            + "|"
            + text4;
         if (!text5.equals(lastStatus)) {
            JsonObject json = new JsonObject();
            json.addProperty("n", text);
            json.addProperty("w", text2);
            json.addProperty("d", text3);
            if (!text4.isEmpty()) {
               json.addProperty("c", text4);
            }

            String text6 = sealPayload("st|" + partyId + "|" + ownCode, json);
            if (text6 != null && send(payloadOf("status").put("s", text6))) {
               lastStatus = text5;
            }
         }
      }
   }

   private static void markOffline(String text) {
      connectionState = PartyConnectionState.OFF;
   }

   static URI uri(String text, String text2, String text3) {
      String text4 = text.trim();

      while (text4.endsWith("/")) {
         text4 = text4.substring(0, text4.length() - 1);
      }

      if (text4.startsWith("https://")) {
         text4 = "wss://" + text4.substring(8);
      } else if (text4.startsWith("http://")) {
         text4 = "ws://" + text4.substring(7);
      } else if (!text4.startsWith("wss://")
         && !text4.startsWith("ws://")) {
         text4 = "wss://" + text4;
      }

      if (!text4.endsWith("/ws")) {
         text4 = text4 + "/ws";
      }

      return URI.create(
         text4 + "?v=2&key=" + text2 + "&pub=" + text3
      );
   }

   private static void resetAll() {
      if (socket != null) {
         RelaySocket relaySocket = socket;
         socket = null;
         relaySocket.close();
      }

      ownCode = null;
      partyId = null;
      leaderCode = null;
      memberList.clear();
      markList.removeIf(var0x -> !var0x.mine);
      inviteList.clear();
      pendingLookups.clear();
      keyShares.clear();
      pendingMessages.clear();
      revision++;
   }

   private static void clearParty() {
      partyId = null;
      leaderCode = null;
      memberList.clear();
      markList.removeIf(ping -> !ping.mine);
      keyShares.clear();
      pendingMessages.clear();
      addedFriends.clear();
      friendsPartyId = null;
      keysByEpoch.clear();
      keyPartyId = null;
      keyEpoch = 0;
      lastStatus = null;
      saveIdentity();
      revision++;
   }

   public static void handleMessage(JsonObject json) {
      String text = ufq(json, "t");
      if (text != null) {
         switch (text) {
            case "hello":
               boolean flag = ownCode != null && !ownCode.equals(ufq(json, "code"));
               ownCode = ufq(json, "code");
               connectionState = PartyConnectionState.ONLINE;
               retries = 0;
               udn = null;
               lastStatus = null;
               udr = 0L;
               if (flag) {
                  showNotice(
                     Localization.s(
                           "New code ",
                           "Новый код "
                        )
                        + prettyCode(),
                     false
                  );
               }
               break;
            case "party":
               handleParty(json);
               break;
            case "invite":
               PartyInvite ubg3 = parseInvite(json);
               if (ubg3 != null) {
                  inviteList.removeIf(var1x -> var1x.party.equals(ubg3.party));
                  inviteList.add(ubg3);
                  showNotice(
                     ubg3.name
                        + Localization.s(
                           " invites you to a party",
                           " зовёт вас в пати"
                        ),
                     false
                  );
                  alert(
                     ubg3.name
                        + Localization.s(
                           " invites you to a party. Menu, Friends",
                           " зовёт в пати. Меню, вкладка Друзья"
                        )
                  );
                  playCue("Invite", null);
               }
               break;
            case "invites":
               inviteList.clear();

               for (JsonElement jsonElement : ufp(json, "list")) {
                  if (jsonElement.isJsonObject()) {
                     PartyInvite ubg2 = parseInvite(jsonElement.getAsJsonObject());
                     if (ubg2 != null) {
                        inviteList.add(ubg2);
                     }
                  }
               }
               break;
            case "pub":
               handleInviteRequest(json);
               break;
            case "sent":
               showNotice(
                  Localization.s(
                        "Invite sent to ",
                        "Приглашение отправлено: "
                     )
                     + pretty(ufq(json, "code"))
                     + (
                        ufr(json, "online")
                           ? ""
                           : Localization.s(
                              " (offline)",
                              " (не в сети)"
                           )
                     ),
                  false
               );
               break;
            case "declined":
               showNotice(
                  pretty(ufq(json, "code"))
                     + Localization.s(
                        " declined",
                        " отклонил приглашение"
                     ),
                  true
               );
               break;
            case "kicked":
               showNotice(
                  Localization.s(
                     "You were removed from the party",
                     "Вас исключили из пати"
                  ),
                  true
               );
               break;
            case "err":
               if ("lookup".equals(ufq(json, "for"))) {
                  pendingLookups.clear();
               }

               showNotice(errorMessage(ufq(json, "m")), true);
               break;
            case "key":
               keyShares.add(new PartyKeyShare(ufq(json, "from"), ufq(json, "box")));
               applyKeyShares();

               for (PartyMemberInfo ubm2 : memberList) {
                  if (ubm2.sealed && !ubm2.code.equals(ownCode)) {
                     readMemberStatus(ubm2, ubm2.blob);
                  }
               }

               processMessages();
               addMembersToFriends();
               break;
            case "needkey":
               sendKeyTo(ufq(json, "from"));
               break;
            case "msg":
               queueMessage(ufq(json, "from"), ufq(json, "c"));
         }

         revision++;
      }
   }

   private static void handleParty(JsonObject json) {
      String text = ufq(json, "id");
      if (text == null) {
         if (partyId != null || keyPartyId != null) {
            clearParty();
         }
      } else {
         boolean flag = !text.equals(partyId);
         HashSet set = new HashSet();
         if (!flag) {
            for (PartyMemberInfo ubm2 : memberList) {
               set.add(ubm2.code);
            }
         }

         partyId = text;
         leaderCode = ufq(json, "leader");
         if (!text.equals(keyPartyId)) {
            PartyInvite ubg2 = acceptedInvites.remove(text);
            if (ubg2 != null) {
               ufd(text, ubg2.epoch, ubg2.key);
            } else if (newPartyKey != null && ownCode != null && ownCode.equals(leaderCode)) {
               ufd(text, 1, newPartyKey);
            } else {
               keysByEpoch.clear();
               keyPartyId = null;
               keyEpoch = 0;
            }

            newPartyKey = null;
            acceptedInvites.clear();
         }

         memberList.clear();
         int i = 0;

         for (JsonElement jsonElement : ufp(json, "members")) {
            if (jsonElement.isJsonObject()) {
               JsonObject json2 = jsonElement.getAsJsonObject();
               PartyMemberInfo ubm3 = new PartyMemberInfo();
               ubm3.code = ufq(json2, "code");
               if (ubm3.code != null) {
                  ubm3.online = ufr(json2, "online");
                  ubm3.pub = ufq(json2, "pub");
                  ubm3.fingerprint = ubm3.pub != null ? PartyCrypto.fingerprint(ubm3.pub) : null;
                  ubm3.color = COLORS[i++ % COLORS.length];
                  readMemberStatus(ubm3, ufq(json2, "s"));
                  if (ubm3.code.equals(ownCode)) {
                     ubm3.name = Minecraft.getInstance().getUser().getName();
                  }

                  if (ubm3.name == null) {
                     ubm3.name = pretty(ubm3.code);
                  }

                  memberList.add(ubm3);
               }
            }
         }

         for (Waypoint ubj2 : markList) {
            PartyMemberInfo ubm7 = member(ubj2.from);
            if (ubm7 != null && !ubj2.danger()) {
               ubj2.color = ubm7.color;
            }
         }

         applyKeyShares();

         for (PartyMemberInfo ubm5 : memberList) {
            if (ubm5.sealed && !ubm5.code.equals(ownCode)) {
               readMemberStatus(ubm5, ubm5.blob);
               if (ubm5.name == null) {
                  ubm5.name = pretty(ubm5.code);
               }
            }
         }

         if (!secured() && memberList.size() > 1) {
            requestKey();
         }

         if (isLeader() && secured()) {
            for (PartyMemberInfo ubm6 : memberList) {
               if (ubm6.sealed && ubm6.online && !ubm6.code.equals(ownCode)) {
                  shareKeyWith(ubm6);
               }
            }
         } else if (secured()) {
            PartyMemberInfo ubm4 = member(leaderCode);
            if (ubm4 != null && ubm4.sealed && ubm4.online) {
               requestKey();
            }
         }

         boolean flag2 = false;

         for (String text2 : (Iterable<String>)(set)) {
            if (member(text2) == null) {
               flag2 = true;
               break;
            }
         }

         if (flag2 && isLeader() && secured()) {
            rotateKeys();
         }

         if (flag && memberList.size() > 1) {
            showNotice(
               Localization.s(
                  "You are in a party",
                  "Вы в пати"
               ),
               false
            );
            playCue("Join", null);
         } else if (!flag) {
            for (PartyMemberInfo ubm8 : memberList) {
               if (!set.contains(ubm8.code) && !ubm8.code.equals(ownCode)) {
                  showNotice(
                     Localization.s(
                        "Someone joined the party",
                        "В пати новый участник"
                     ),
                     false
                  );
                  playCue("Join", null);
               }
            }
         }

         processMessages();
         addMembersToFriends();
      }
   }

   private static void addMembersToFriends() {
      if (partyId != null) {
         if (!partyId.equals(friendsPartyId)) {
            addedFriends.clear();
            friendsPartyId = partyId;
         }

         for (PartyMemberInfo ubm2 : memberList) {
            if (!ubm2.code.equals(ownCode)
               && !ubm2.sealed
               && ubm2.blob != null
               && ubm2.name != null
               && !ubm2.name.equals(pretty(ubm2.code))
               && addedFriends.add(ubm2.name.toLowerCase(Locale.ROOT))
               && FriendList.add(ubm2.name)) {
               JLog.out
                  .println(
                     "party member "
                        + ubm2.name
                        + " added to friends"
                  );
               HudManager.alert(
                  ubm2.name,
                  Localization.s(
                     "Friend (party)",
                     "Друг (пати)"
                  ),
                  Icons.FRIENDS,
                  true
               );
            }
         }
      }
   }

   private static void readMemberStatus(PartyMemberInfo ubm2, String text) {
      ubm2.blob = text;
      if (text != null) {
         JsonObject json = openPayload("st|" + partyId + "|" + ubm2.code, text);
         if (json == null) {
            ubm2.sealed = true;
         } else {
            ubm2.sealed = false;
            ubm2.name = cleanName(ufq(json, "n"));
            ubm2.world = ufq(json, "w");
            ubm2.dim = ufq(json, "d");
            String text2 = stripControlChars(ufq(json, "c"));
            ubm2.cosmetics = text2 != null && text2.length() <= 1000 ? text2 : null;
         }
      }
   }

   private static void handleInviteRequest(JsonObject json) {
      String text = ufq(json, "code");
      String text2 = ufq(json, "pub");
      if (text != null && text2 != null && pendingLookups.remove(text)) {
         byte[] bs;
         int i;
         if (inParty()) {
            if (!secured()) {
               requestKey();
               showNotice(
                  Localization.s(
                     "Waiting for the party key, try again",
                     "Ждём ключ пати, попробуйте ещё раз"
                  ),
                  true
               );
               return;
            }

            bs = keysByEpoch.get(keyEpoch);
            i = keyEpoch;
         } else {
            if (newPartyKey == null) {
               newPartyKey = PartyCrypto.randomKey();
            }

            bs = newPartyKey;
            i = 1;
         }

         String text3 = uff(text, text2, bs, i);
         if (text3 == null) {
            showNotice(
               Localization.s(
                  "Encryption failed",
                  "Ошибка шифрования"
               ),
               true
            );
         } else {
            send(
               payloadOf("invite")
                  .put("code", text)
                  .put("box", text3)
            );
         }
      }
   }

   private static PartyInvite parseInvite(JsonObject json) {
      String text = ufq(json, "party");
      String text2 = ufq(json, "from");
      String text3 = ufq(json, "pub");
      if (text != null && text2 != null && text3 != null) {
         PartyInvite ubg2 = new PartyInvite();
         ubg2.party = text;
         ubg2.from = text2;
         ubg2.pub = text3;
         ubg2.fingerprint = PartyCrypto.fingerprint(text3);
         long l = json.has("ms") ? json.get("ms").getAsLong() : 120000L;
         ubg2.until = System.currentTimeMillis() + Math.min(l, 120000L);
         JsonObject json2 = ufg(text2, text3, ufq(json, "box"));
         if (json2 != null) {
            ubg2.name = cleanName(ufq(json2, "n"));
            ubg2.key = uft(json2, "k");
            ubg2.epoch = json2.has("e") ? json2.get("e").getAsInt() : 1;
         }

         if (ubg2.name == null) {
            ubg2.name = pretty(text2);
         }

         return ubg2;
      } else {
         return null;
      }
   }

   private static void applyKeyShares() {
      if (!keyShares.isEmpty() && partyId != null) {
         ArrayList list = new ArrayList<>(keyShares);
         keyShares.clear();

         for (PartyKeyShare ubs2 : (Iterable<PartyKeyShare>)(list)) {
            PartyMemberInfo ubm2 = member(ubs2.from());
            if (ubm2 != null && ubm2.pub != null) {
               JsonObject json = ufg(ubm2.code, ubm2.pub, ubs2.box());
               byte[] bs = json != null ? uft(json, "k") : null;
               if (bs != null && bs.length == 32) {
                  int i = json.has("e") ? json.get("e").getAsInt() : 1;
                  boolean flag = ubm2.code.equals(leaderCode);
                  if (secured() && !flag && i <= keyEpoch) {
                     JLog.out
                        .println(
                           "party key from "
                              + ubm2.name
                              + " ignored: epoch "
                              + i
                              + ", ours "
                              + keyEpoch
                        );
                  } else {
                     JLog.out
                        .println(
                           "party key from "
                              + ubm2.name
                              + (flag ? " (leader)" : "")
                              + ", epoch "
                              + i
                        );
                     if (!partyId.equals(keyPartyId)) {
                        keysByEpoch.clear();
                        keyEpoch = 0;
                     }

                     keyPartyId = partyId;
                     keysByEpoch.put(i, bs);
                     if (i >= keyEpoch) {
                        keyEpoch = i;
                     }

                     trimKeys();
                     lastStatus = null;
                     saveIdentity();
                  }
               }
            } else if (memberList.isEmpty()) {
               keyShares.add(ubs2);
            }
         }
      }
   }

   private static void sendKeyTo(String text) {
      if (text != null && secured() && member(text) != null) {
         String text2 = null;
         PartyMemberInfo ubm2 = member(leaderCode);
         if (ubm2 != null && ubm2.online && !ubm2.code.equals(text)) {
            text2 = ubm2.code;
         } else {
            for (PartyMemberInfo ubm3 : memberList) {
               if (ubm3.online && !ubm3.code.equals(text)) {
                  text2 = ubm3.code;
                  break;
               }
            }
         }

         if (Objects.equals(text2, ownCode)) {
            PartyMemberInfo ubm4 = member(text);
            String text3 = ubm4.pub != null ? uff(ubm4.code, ubm4.pub, keysByEpoch.get(keyEpoch), keyEpoch) : null;
            if (text3 != null) {
               JsonObject json = new JsonObject();
               json.addProperty("to", ubm4.code);
               json.addProperty("box", text3);
               JsonArray jsonArray = new JsonArray();
               jsonArray.add(json);
               JsonObject json2 = new JsonObject();
               json2.addProperty("t", "keys");
               json2.add("boxes", jsonArray);
               ufo(json2);
            }
         }
      }
   }

   private static void shareKeyWith(PartyMemberInfo ubm2) {
      long l = System.currentTimeMillis();
      Long num = keyShareAt.get(ubm2.code);
      if (ubm2.pub != null && (num == null || l - num >= 5000L)) {
         keyShareAt.put(ubm2.code, l);
         String text = uff(ubm2.code, ubm2.pub, keysByEpoch.get(keyEpoch), keyEpoch);
         if (text != null) {
            JLog.out
               .println(
                  "party key sent to "
                     + ubm2.name
                     + ", epoch "
                     + keyEpoch
               );
            JsonObject json = new JsonObject();
            json.addProperty("to", ubm2.code);
            json.addProperty("box", text);
            JsonArray jsonArray = new JsonArray();
            jsonArray.add(json);
            JsonObject json2 = new JsonObject();
            json2.addProperty("t", "keys");
            json2.add("boxes", jsonArray);
            ufo(json2);
         }
      }
   }

   private static void rotateKeys() {
      byte[] bs = PartyCrypto.randomKey();
      int i = keyEpoch + 1;
      JsonArray jsonArray = new JsonArray();

      for (PartyMemberInfo ubm2 : memberList) {
         if (!ubm2.code.equals(ownCode) && ubm2.pub != null) {
            String text = uff(ubm2.code, ubm2.pub, bs, i);
            if (text != null) {
               JsonObject json = new JsonObject();
               json.addProperty("to", ubm2.code);
               json.addProperty("box", text);
               jsonArray.add(json);
            }
         }
      }

      keysByEpoch.put(i, bs);
      keyEpoch = i;
      trimKeys();
      lastStatus = null;
      saveIdentity();
      if (!jsonArray.isEmpty()) {
         JsonObject json2 = new JsonObject();
         json2.addProperty("t", "keys");
         json2.add("boxes", jsonArray);
         ufo(json2);
      }
   }

   private static void requestKey() {
      long l = System.currentTimeMillis();
      if (inParty() && l - needKeyAt > 10000L) {
         needKeyAt = l;
         send(payloadOf("needkey"));
      }
   }

   private static void queueMessage(String text, String text2) {
      if (text != null && text2 != null) {
         if (!decodeMessage(text, text2, System.currentTimeMillis())) {
            pendingMessages.add(new PartyChatMessage(text, text2, System.currentTimeMillis()));

            while (pendingMessages.size() > 32) {
               pendingMessages.removeFirst();
            }
         }
      }
   }

   private static void processMessages() {
      if (!pendingMessages.isEmpty()) {
         long l = System.currentTimeMillis();
         ArrayList list = new ArrayList<>(pendingMessages);
         pendingMessages.clear();

         for (PartyChatMessage ubx2 : (Iterable<PartyChatMessage>)(list)) {
            if (l - ubx2.at() < 15000L
               && openPayload("msg|" + partyId + "|" + ubx2.from(), ubx2.c()) != null) {
               JLog.out
                  .println(
                     "party message from "
                        + pretty(ubx2.from())
                        + " read late, "
                        + (l - ubx2.at())
                        + " ms after it came"
                  );
               decodeMessage(ubx2.from(), ubx2.c(), ubx2.at());
            } else if (l - ubx2.at() < 15000L) {
               pendingMessages.add(ubx2);
            }
         }
      }
   }

   private static boolean decodeMessage(String text, String text2, long l) {
      PartyMemberInfo ubm2 = member(text);
      if (ubm2 == null) {
         JLog.out
            .println(
               "party message from "
                  + pretty(text)
                  + " who isn't in FastUse list, asking for it"
            );
         lastStatus = null;
         udr = 0L;
      }

      JsonObject json = openPayload("msg|" + partyId + "|" + text, text2);
      if (json == null) {
         long l2 = System.currentTimeMillis();
         if (l2 - lastDecryptFailAt > 3000L) {
            lastDecryptFailAt = l2;
            JLog.out
               .println(
                  "party can't read "
                     + (ubm2 != null ? ubm2.name : pretty(text))
                     + "'s message "
                     + text2.substring(0, Math.max(0, text2.indexOf(46)))
                     + ", ours epoch "
                     + keyEpoch
                     + " "
                     + keysByEpoch.keySet()
                     + (
                        partyId != null && partyId.equals(keyPartyId)
                           ? ""
                           : " (key of another party)"
                     )
               );
         }

         if (ubm2 != null && isLeader() && secured()) {
            shareKeyWith(ubm2);
         } else {
            requestKey();
         }

         return false;
      } else {
         if (ubm2 == null) {
            ubm2 = new PartyMemberInfo();
            ubm2.code = text;
            ubm2.name = pretty(text);
            ubm2.color = COLORS[memberList.size() % COLORS.length];
         }

         String text3 = ufq(json, "t");
         if ("unmark".equals(text3)) {
            int i = json.has("id") ? json.get("id").getAsInt() : -1;
            markList.removeIf(var2x -> !var2x.mine && var2x.from.equals(text) && var2x.id == i);
            return true;
         } else if (!"mark".equals(text3)) {
            return true;
         } else {
            Waypoint ubj2 = new Waypoint();
            ubj2.from = text;
            ubj2.name = Objects.requireNonNullElse(cleanName(ufq(json, "n")), ubm2.name);
            ubj2.id = json.has("id") ? json.get("id").getAsInt() : 0;
            ubj2.x = ufs(json, "x");
            ubj2.y = ufs(json, "y");
            ubj2.z = ufs(json, "z");
            if (Double.isFinite(ubj2.x)
               && Double.isFinite(ubj2.y)
               && Double.isFinite(ubj2.z)
               && !(Math.abs(ubj2.x) > 3.1E7)
               && !(Math.abs(ubj2.z) > 3.1E7)
               && !(Math.abs(ubj2.y) > 100000.0)) {
               ubj2.world = ufq(json, "w");
               ubj2.dim = ufq(json, "d");
               ubj2.kind = json.has("k") && json.get("k").getAsInt() == 1 ? 1 : 0;
               ubj2.target = cleanName(ufq(json, "p"));
               ubj2.born = l;
               ubj2.life = Math.round(MARK_TIME.get() * 1000.0);
               ubj2.color = ubj2.danger() ? -1096636 : ubm2.color;
               String text4 = Minecraft.getInstance().getUser().getName();
               if (ubj2.target != null && ubj2.target.equalsIgnoreCase(text4)) {
                  alert(
                     ubj2.name
                        + (
                           ubj2.danger()
                              ? Localization.s(
                                 " warns: you are in danger",
                                 " предупреждает: вы в опасности"
                              )
                              : Localization.s(
                                 " marked you",
                                 " отметил вас"
                              )
                        )
                  );
                  playCue(
                     ubj2.danger()
                        ? "Danger"
                        : "Lock",
                     null
                  );
                  return true;
               } else {
                  storeMark(ubj2);
                  boolean flag = visible(ubj2);
                  JLog.out
                     .println(
                        "party mark from "
                           + ubj2.name
                           + (
                              flag
                                 ? " shown"
                                 : " hidden: theirs "
                                    + ubj2.world
                                    + " "
                                    + ubj2.dim
                                    + ", ours "
                                    + WaypointStore.worldId()
                                    + " "
                                    + WaypointStore.dimensionId()
                           )
                     );
                  if (flag) {
                     playCue(
                        ubj2.danger()
                           ? "Danger"
                           : (ubj2.target != null ? "Lock" : "Ping"),
                        PartyMarksHud.anchor(ubj2, 1.0F)
                     );
                  } else if (!Objects.equals(ubj2.dim, WaypointStore.dimensionId())) {
                     alert(
                        ubj2.name
                           + Localization.s(
                              " marked something in another dimension",
                              " поставил метку в другом измерении"
                           )
                     );
                  } else {
                     alert(
                        ubj2.name
                           + Localization.s(
                              " marked something on another server",
                              " поставил метку на другом сервере"
                           )
                     );
                  }

                  return true;
               }
            } else {
               return true;
            }
         }
      }
   }

   private static String errorMessage(String text) {
      if (text == null) {
         return Localization.s(
            "Something went wrong",
            "Что-то пошло не так"
         );
      } else {
         return switch (text) {
            case "not_found" -> Localization.s(
               "No player with that code",
               "Игрок с таким кодом не найден"
            );
            case "self" -> Localization.s(
               "That's your own code",
               "Это ваш код"
            );
            case "already" -> Localization.s(
               "Already in your party",
               "Уже в вашей пати"
            );
            case "full" -> Localization.s(
               "Party is full (8)",
               "Пати заполнено (8)"
            );
            case "bad_code" -> Localization.s(
               "Codes look like ABC-234",
               "Код выглядит как ABC-234"
            );
            case "expired" -> Localization.s(
               "The invite has expired",
               "Приглашение истекло"
            );
            case "gone" -> Localization.s(
               "That party no longer exists",
               "Этой пати больше нет"
            );
            case "rate" -> Localization.s(
               "Too fast, wait a moment",
               "Слишком часто, подождите"
            );
            case "no_party" -> Localization.s(
               "You are not in a party",
               "Вы не в пати"
            );
            case "not_leader" -> Localization.s(
               "Only the leader can do that",
               "Это может только лидер"
            );
            default -> text;
         };
      }
   }

   private static String notConnectedMessage() {
      return connectionState == PartyConnectionState.NO_SERVER
         ? Localization.s(
            "Set the party server first",
            "Сначала укажите сервер пати"
         )
         : Localization.s(
            "Not connected to the party server",
            "Нет связи с сервером пати"
         );
   }

   private static void showNotice(String text, boolean flag) {
      noticeText = text;
      noticeIsError = flag;
      noticeCounter++;
      Minecraft client = Minecraft.getInstance();
      if (!(client.screen instanceof ClickGuiScreen) && client.level != null) {
         HudManager.alert(
            Localization.s("Party", "Пати"),
            text,
            Icons.FRIENDS,
            !flag
         );
      }
   }

   private static void alert(String text) {
      HudManager.alert(Localization.s("Party", "Пати"), text, Icons.FRIENDS, true);
   }

   private static void ufd(String text, int i, byte[] bs) {
      keysByEpoch.clear();
      keyPartyId = text;
      keyEpoch = i;
      keysByEpoch.put(i, bs);
      lastStatus = null;
      saveIdentity();
   }

   private static void trimKeys() {
      while (keysByEpoch.size() > 3) {
         keysByEpoch.remove(((TreeMap)keysByEpoch).firstKey());
      }
   }

   private static String uff(String text, String text2, byte[] bs, int i) {
      try {
         JsonObject json = new JsonObject();
         json.addProperty("k", PartyCrypto.b64(bs));
         json.addProperty("e", i);
         json.addProperty("n", Minecraft.getInstance().getUser().getName());
         byte[] bs2 = PartyCrypto.boxKey(udc, publicKey, text2);
         return PartyCrypto.seal(
            bs2, "box|" + ownCode + "|" + text, json.toString().getBytes(StandardCharsets.UTF_8)
         );
      } catch (Exception exception) {
         JLog.out
            .println("party box failed: " + exception);
         return null;
      }
   }

   private static JsonObject ufg(String text, String text2, String text3) {
      if (text3 != null && udc != null) {
         try {
            byte[] bs = PartyCrypto.boxKey(udc, publicKey, text2);
            byte[] bs2 = PartyCrypto.open(bs, "box|" + text + "|" + ownCode, text3);
            return bs2 == null ? null : JsonParser.parseString(new String(bs2, StandardCharsets.UTF_8)).getAsJsonObject();
         } catch (Exception exception) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static String sealPayload(String text, JsonObject json) {
      byte[] bs = keysByEpoch.get(keyEpoch);
      if (bs != null && secured()) {
         try {
            return keyEpoch
               + "."
               + PartyCrypto.seal(bs, text + "|" + keyEpoch, json.toString().getBytes(StandardCharsets.UTF_8));
         } catch (GeneralSecurityException generalSecurityException) {
            return null;
         }
      } else {
         requestKey();
         return null;
      }
   }

   private static JsonObject openPayload(String text, String text2) {
      int i = text2.indexOf(46);
      if (i > 0 && partyId != null && partyId.equals(keyPartyId)) {
         int i2;
         try {
            i2 = Integer.parseInt(text2.substring(0, i));
         } catch (NumberFormatException numberFormatException) {
            return null;
         }

         byte[] bs = keysByEpoch.get(i2);
         if (bs == null) {
            return null;
         } else {
            byte[] bs2 = PartyCrypto.open(bs, text + "|" + i2, text2.substring(i + 1));
            if (bs2 == null) {
               return null;
            } else {
               try {
                  return JsonParser.parseString(new String(bs2, StandardCharsets.UTF_8)).getAsJsonObject();
               } catch (RuntimeException runtimeException) {
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   private static void sendMessage(JsonObject json) {
      String text = sealPayload("msg|" + partyId + "|" + ownCode, json);
      if (text != null) {
         send(payloadOf("msg").put("c", text));
      }
   }

   private static String cleanName(String text) {
      String text2 = stripControlChars(text);
      if (text2 != null && text2.length() > 20) {
         text2 = text2.substring(0, 20);
      }

      return text2;
   }

   private static String stripControlChars(String text) {
      if (text == null) {
         return null;
      } else {
         StringBuilder stringBuilder = new StringBuilder();

         for (char ch : text.toCharArray()) {
            if (ch >= ' ' && ch != 127 && ch != 167) {
               stringBuilder.append(ch);
            }
         }

         String text2 = stringBuilder.toString().trim();
         return text2.isEmpty() ? null : text2;
      }
   }

   private static JsonPayload payloadOf(String text) {
      return new JsonPayload().put("t", text);
   }

   private static boolean send(JsonPayload ubp2) {
      return ufo(ubp2.json);
   }

   private static boolean ufo(JsonObject json) {
      if (socket != null && connectionState == PartyConnectionState.ONLINE) {
         socket.send(json.toString());
         return true;
      } else {
         return false;
      }
   }

   private static JsonArray ufp(JsonObject json, String text) {
      JsonElement jsonElement = json.get(text);
      return jsonElement != null && jsonElement.isJsonArray() ? jsonElement.getAsJsonArray() : new JsonArray();
   }

   private static String ufq(JsonObject json, String text) {
      JsonElement jsonElement = json.get(text);
      return jsonElement != null && jsonElement.isJsonPrimitive() ? jsonElement.getAsString() : null;
   }

   private static boolean ufr(JsonObject json, String text) {
      JsonElement jsonElement = json.get(text);
      return jsonElement != null && jsonElement.isJsonPrimitive() && jsonElement.getAsBoolean();
   }

   private static double ufs(JsonObject json, String text) {
      JsonElement jsonElement = json.get(text);
      return jsonElement != null && jsonElement.isJsonPrimitive() ? jsonElement.getAsDouble() : Double.NaN;
   }

   private static byte[] uft(JsonObject json, String text) {
      String text2 = ufq(json, text);
      if (text2 == null) {
         return null;
      } else {
         try {
            return PartyCrypto.unb64(text2);
         } catch (IllegalArgumentException illegalArgumentException) {
            return null;
         }
      }
   }

   private static void loadIdentity() throws GeneralSecurityException {
      if (cloudKey == null || udc == null) {
         try {
            String text = CloudStore.get("party");
            if (text != null && !text.isBlank()) {
               JsonObject json2 = JsonParser.parseString(text).getAsJsonObject();
               String text2 = ufq(json2, "key");
               String text3 = ufq(json2, "priv");
               String text4 = ufq(json2, "pub");
               if (text2 != null
                  && text2.matches("[0-9a-f]{32,64}")
                  && text3 != null
                  && text4 != null) {
                  udc = PartyCrypto.privateKey(text3);
                  PartyCrypto.publicKey(text4);
                  cloudKey = text2;
                  publicKey = text4;
                  keyPartyId = ufq(json2, "party");
                  keyEpoch = json2.has("epoch")
                     ? json2.get("epoch").getAsInt()
                     : 0;
                  keysByEpoch.clear();
                  JsonElement jsonElement = json2.get("keys");
                  if (jsonElement != null && jsonElement.isJsonObject()) {
                     for (Entry entry : jsonElement.getAsJsonObject().entrySet()) {
                        keysByEpoch.put(Integer.parseInt((String)entry.getKey()), PartyCrypto.unb64(((JsonElement)entry.getValue()).getAsString()));
                     }
                  }

                  return;
               }

               if (text2 != null && text2.matches("[0-9a-f]{32,64}")) {
                  cloudKey = text2;
               }
            }
         } catch (Exception exception) {
            JLog.out
               .println(
                  "can't read party.json: "
                     + exception
               );
         }

         if (cloudKey == null) {
            byte[] bs = new byte[32];
            PartyCrypto.RANDOM.nextBytes(bs);
            cloudKey = HexFormat.of().formatHex(bs);
         }

         KeyPair keyPair = PartyCrypto.generate();
         udc = keyPair.getPrivate();
         publicKey = PartyCrypto.b64(keyPair.getPublic().getEncoded());
         keysByEpoch.clear();
         keyPartyId = null;
         keyEpoch = 0;
         saveIdentity();
      }
   }

   private static void saveIdentity() {
      if (cloudKey != null && udc != null) {
         JsonObject json = new JsonObject();
         json.addProperty("key", cloudKey);
         json.addProperty("priv", PartyCrypto.b64(udc.getEncoded()));
         json.addProperty("pub", publicKey);
         if (keyPartyId != null) {
            json.addProperty("party", keyPartyId);
            json.addProperty("epoch", keyEpoch);
            JsonObject json2 = new JsonObject();

            for (Entry entry : keysByEpoch.entrySet()) {
               json2.addProperty(String.valueOf(entry.getKey()), PartyCrypto.b64((byte[])entry.getValue()));
            }

            json.add("keys", json2);
         }

         CloudStore.put("party", json.toString());
      }
   }

   static {
      VOLUME.visibleWhen(SOUNDS::get);
      LISTEN.visibleWhen(SOUNDS::get);
   }
}
