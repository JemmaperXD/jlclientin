package jldlc.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.net.CloudStore;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class WaypointStore {
   public static final BoolSetting ENABLED = new BoolSetting("Show waypoints", true);
   public static final EnumSetting COLOR = new EnumSetting(
      "Colour", "Theme", "Theme", "Own"
   );
   public static final EnumSetting COORDS = new EnumSetting(
      "Coordinates",
      "Always",
      "Always",
      "On aim",
      "Off"
   );
   public static final BoolSetting DISTANCE = new BoolSetting("Distance", true);
   public static final NumberSetting SCALE = new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05).percent();
   public static final BoolSetting CHAT = new BoolSetting("Chat coordinates", true);
   public static final List<Setting> DISPLAY = List.of(COLOR, COORDS, DISTANCE, SCALE, CHAT);
   public static final List<Setting> ALL = List.of(ENABLED, COLOR, COORDS, DISTANCE, SCALE, CHAT);
   private static final String OVERWORLD_ID = "minecraft:overworld";
   public static final int[] COLORS = new int[]{-7643914, -12877066, -14494738, -14498466, -340971, -429290, -1096636, -1292135};
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final List<WaypointData> waypoints = new ArrayList<>();
   private static boolean loaded;
   private static int version;
   private static final Map<WaypointData, WaypointData> projectedCache = new IdentityHashMap<>();

   private WaypointStore() {
   }

   public static int version() {
      return version;
   }

   public static List<WaypointData> inWorld() {
      ensureLoaded();
      String text = worldId();
      ArrayList list = new ArrayList();

      for (WaypointData wkq2 : waypoints) {
         if (text == null || text.equals(wkq2.world)) {
            list.add(wkq2);
         }
      }

      return list;
   }

   public static List<WaypointData> drawable() {
      ensureLoaded();
      String text = worldId();
      String text2 = dimensionId();
      ArrayList list = new ArrayList();
      if (text != null && text2 != null) {
         for (WaypointData wkq2 : waypoints) {
            if (wkq2.visible && text.equals(wkq2.world)) {
               if (text2.equals(wkq2.dimension)) {
                  list.add(wkq2);
               } else {
                  WaypointData wkq3 = projectToDimension(wkq2);
                  if (wkq3 != null) {
                     list.add(wkq3);
                  }
               }
            }
         }

         projectedCache.keySet().removeIf(arg -> !waypoints.contains(arg));
         return list;
      } else {
         return list;
      }
   }

   private static WaypointData projectToDimension(WaypointData arg) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null
         && "minecraft:overworld".equals(arg.dimension)
         && !(client.level.dimensionType().coordinateScale() <= 1.0)) {
         double d = client.level.dimensionType().coordinateScale();
         int i = client.level.getMinY();
         int i2 = i + client.level.dimensionType().logicalHeight() - 2;
         WaypointData wkq2 = projectedCache.computeIfAbsent(arg, argx -> new WaypointData());
         wkq2.name = arg.name + "  ·  " + dimensionName(arg.dimension);
         wkq2.x = Math.floor(arg.x / d);
         wkq2.y = Math.max((double)(i + 1), Math.min((double)i2, arg.y));
         wkq2.z = Math.floor(arg.z / d);
         wkq2.color = arg.color;
         wkq2.ownColor = arg.ownColor;
         wkq2.world = arg.world;
         wkq2.dimension = dimensionId();
         wkq2.visible = true;
         wkq2.created = arg.created;
         return wkq2;
      } else {
         return null;
      }
   }

   public static WaypointData here(WaypointData arg) {
      String text = dimensionId();
      if (text == null) {
         return null;
      } else {
         return text.equals(arg.dimension) ? arg : projectToDimension(arg);
      }
   }

   public static boolean exists(double d, double e, double f) {
      ensureLoaded();
      String text = worldId();
      String text2 = dimensionId();

      for (WaypointData wkq2 : waypoints) {
         if (Objects.equals(text, wkq2.world)
            && Objects.equals(text2, wkq2.dimension)
            && Math.floor(wkq2.x) == Math.floor(d)
            && Math.floor(wkq2.y) == Math.floor(e)
            && Math.floor(wkq2.z) == Math.floor(f)) {
            return true;
         }
      }

      return false;
   }

   public static int colorOf(WaypointData arg) {
      return COLOR.is("Theme") && !arg.ownColor ? ThemeManager.accent() | 0xFF000000 : arg.color | 0xFF000000;
   }

   public static WaypointData add(String string, double d, double e, double f, int i) {
      ensureLoaded();
      WaypointData wkq2 = new WaypointData(string, d, e, f, i, worldId(), dimensionId());
      waypoints.add(wkq2);
      changed();
      return wkq2;
   }

   public static void remove(WaypointData arg) {
      waypoints.remove(arg);
      changed();
   }

   public static void changed() {
      version++;
      save();
   }

   public static String worldId() {
      Minecraft client = Minecraft.getInstance();
      if (client.level == null) {
         return null;
      } else {
         try {
            if (client.isLocalServer() && client.getSingleplayerServer() != null) {
               return "sp:" + client.getSingleplayerServer().getWorldData().getLevelName();
            }
         } catch (Throwable throwable) {
         }

         ServerData serverInfo = client.getCurrentServer();
         return serverInfo != null ? "mp:" + serverInfo.ip : "unknown";
      }
   }

   public static String dimensionId() {
      Minecraft client = Minecraft.getInstance();
      return client.level == null ? null : client.level.dimension().identifier().toString();
   }

   public static String dimensionName(String string) {
      if (string == null) {
         return "?";
      } else {
         int i = string.indexOf(58);
         String text = (i >= 0 ? string.substring(i + 1) : string).replace("the_", "").replace('_', ' ');

         return switch (text) {
            case "overworld" -> Localization.s(text, "верхний мир");
            case "nether" -> Localization.s(text, "незер");
            case "end" -> Localization.s(text, "энд");
            default -> text;
         };
      }
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         String text = CloudStore.get("waypoints");
         if (text != null && !text.isBlank()) {
            try {
               List list = (List)GSON.fromJson(text, (new TypeToken<List<WaypointData>>() {}).getType());
               if (list != null) {
                  for (WaypointData wkq2 : (Iterable<WaypointData>)(list)) {
                     if (wkq2 != null && wkq2.name != null) {
                        waypoints.add(wkq2);
                     }
                  }
               }
            } catch (Exception exception) {
               System.out.println("can't read waypoints: " + exception);
            }
         }
      }
   }

   private static void save() {
      CloudStore.put("waypoints", GSON.toJson(waypoints));
   }
}
