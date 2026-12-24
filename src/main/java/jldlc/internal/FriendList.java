package jldlc.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.net.CloudStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.HitResult.Type;

public final class FriendList {
   public static final BoolSetting PROTECT = new BoolSetting("Protect friends", true);
   public static final List<Setting> OPTIONS = List.of(PROTECT);
   public static final BoolSetting CLICK = new BoolSetting("Click friend", true);
   public static final NumberSetting CLICK_RANGE = new NumberSetting("Click range", 8.0, 3.0, 160.0, 1.0)
      .suffix("blocks");
   public static final List<Setting> CLICK_OPTIONS = List.of(CLICK_RANGE);
   public static final List<Setting> ALL = List.of(PROTECT, CLICK, CLICK_RANGE);
   public static final int MAX_NAME = 20;
   private static final double hhg = 0.3;
   private static final Gson hhh = new GsonBuilder().setPrettyPrinting().create();
   private static final List<FriendEntry> entries = new ArrayList<>();
   private static final Set<String> names = new HashSet<>();
   private static boolean loaded;
   private static int version;

   private FriendList() {
   }

   public static int version() {
      return version;
   }

   public static List<FriendEntry> all() {
      loadOnce();
      return Collections.unmodifiableList(entries);
   }

   public static boolean isFriend(String string) {
      loadOnce();
      return string != null && names.contains(lowercase(string));
   }

   public static boolean isFriend(Entity arg) {
      return arg instanceof Player player && isFriend(nameOf(player));
   }

   public static boolean protects(Entity arg) {
      return PROTECT.get() && isFriend(arg);
   }

   public static boolean add(String string) {
      loadOnce();
      String text = clean(string);
      if (text != null && !names.contains(lowercase(text))) {
         entries.add(new FriendEntry(text));
         names.add(lowercase(text));
         bumpAndSave();
         return true;
      } else {
         return false;
      }
   }

   public static boolean remove(String string) {
      loadOnce();
      if (string != null && names.remove(lowercase(string))) {
         entries.removeIf(arg -> lowercase(arg.name).equals(lowercase(string)));
         bumpAndSave();
         return true;
      } else {
         return false;
      }
   }

   public static boolean toggle(String string) {
      if (isFriend(string)) {
         remove(string);
         return false;
      } else {
         return add(string);
      }
   }

   public static String nameOf(Player arg) {
      return arg.getName().getString();
   }

   public static String clean(String string) {
      if (string == null) {
         return null;
      } else {
         String text = string.trim();
         return !text.isEmpty() && text.length() <= 20 && !text.chars().anyMatch(i -> i <= 32 || i == 167) ? text : null;
      }
   }

   private static String lowercase(String string) {
      return string.toLowerCase(Locale.ROOT);
   }

   public static Player aimed(Minecraft arg, double d) {
      Entity entity = arg.getCameraEntity();
      if (entity != null && arg.level != null && arg.player != null) {
         if (arg.crosshairPickEntity instanceof Player player && player != arg.player) {
            return player;
         } else {
            Vec3 vec2 = entity.getEyePosition(1.0F);
            Vec3 vec3 = entity.getViewVector(1.0F);
            double d2 = d;
            HitResult hit = entity.pick(d, 1.0F, false);
            if (hit != null && hit.getType() != Type.MISS) {
               d2 = hit.getLocation().distanceTo(vec2);
            }

            Vec3 vec = vec2.add(vec3.scale(d2));
            Player player2 = null;
            double d3 = Double.MAX_VALUE;

            for (Player player3 : arg.level.players()) {
               if (player3 != arg.player && player3 != entity && !player3.isSpectator() && player3.isAlive()) {
                  Optional opt = player3.getBoundingBox().inflate(0.3).clip(vec2, vec);
                  if (opt.isPresent()) {
                     double d4 = ((Vec3)opt.get()).distanceToSqr(vec2);
                     if (d4 < d3) {
                        d3 = d4;
                        player2 = player3;
                     }
                  }
               }
            }

            return player2;
         }
      } else {
         return null;
      }
   }

   public static void toggleAimed() {
      if (CLICK.get()) {
         Minecraft client = Minecraft.getInstance();
         Player player = aimed(client, CLICK_RANGE.get());
         if (player != null) {
            String text = nameOf(player);
            boolean flag = toggle(text);
            HudManager.alert(
               text,
               flag ? Localization.s("Friend", "Друг") : Localization.s("Removed", "Удалён"),
               Icons.FRIENDS,
               flag
            );
         }
      }
   }

   public static PlayerSkin skinOf(String string) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null) {
         for (Player player : client.level.players()) {
            if (nameOf(player).equalsIgnoreCase(string) && player instanceof AbstractClientPlayer abstractClientPlayer) {
               return abstractClientPlayer.getSkin();
            }
         }
      }

      PlayerInfo playerListEntry = listEntry(string);
      return playerListEntry != null ? playerListEntry.getSkin() : null;
   }

   public static PlayerInfo listEntry(String string) {
      ClientPacketListener PlayNetwork = Minecraft.getInstance().getConnection();
      if (PlayNetwork != null && string != null) {
         try {
            return PlayNetwork.getPlayerInfoIgnoreCase(string);
         } catch (RuntimeException runtimeException) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static Player inWorld(String string) {
      Minecraft client = Minecraft.getInstance();
      if (client.level == null) {
         return null;
      } else {
         for (Player player : client.level.players()) {
            if (nameOf(player).equalsIgnoreCase(string)) {
               return player;
            }
         }

         return null;
      }
   }

   private static void bumpAndSave() {
      version++;
      save();
   }

   private static void loadOnce() {
      if (!loaded) {
         loaded = true;
         String text = CloudStore.get("friends");
         if (text != null && !text.isBlank()) {
            try {
               List list = (List)hhh.fromJson(text, (new TypeToken<List<FriendEntry>>() {}).getType());
               if (list != null) {
                  for (FriendEntry hhc2 : (Iterable<FriendEntry>)(list)) {
                     String text2 = hhc2 != null ? clean(hhc2.name) : null;
                     if (text2 != null && names.add(lowercase(text2))) {
                        hhc2.name = text2;
                        entries.add(hhc2);
                     }
                  }
               }
            } catch (Exception exception) {
               System.out.println("can't read friends: " + exception);
            }
         }
      }
   }

   private static void save() {
      CloudStore.put("friends", hhh.toJson(entries));
   }
}
