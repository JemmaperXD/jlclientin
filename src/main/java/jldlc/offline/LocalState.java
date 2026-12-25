package jldlc.offline;

import jldlc.internal.JLog;
import jldlc.internal.CloudConfig;
import jldlc.internal.Lifecycle;
import jldlc.net.CloudStore;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Properties;

public final class LocalState {
   private static boolean ready;
   private static Map<String, String> slots;
   private static Map<String, CloudConfig> configs;
   private static Path file;

   private LocalState() {
   }

   private static String encode(String s) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
   }

   private static String decode(String s) {
      return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
   }

   public static synchronized void init() {
      if (!ready) {
         ready = true;

         try {
            slots = CloudStore.localSlots();
            configs = CloudStore.localConfigs();
            Path game = Path.of(System.getProperty("user.dir"));

            try {
               Class<?> fabric = Class.forName("net.fabricmc.loader.api.FabricLoader");
               Object instance = fabric.getMethod("getInstance").invoke(null);
               game = (Path)fabric.getMethod("getGameDir").invoke(instance);
            } catch (ReflectiveOperationException reflectiveOperationException) {
            }

            file = game.resolve("config").resolve("jldlc-offline").resolve("state.properties");
            if (Files.isRegularFile(file)) {
               Properties p = new Properties();

               try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  p.load(r);
               }

               for (String key : p.stringPropertyNames()) {
                  if (key.startsWith("slot.")) {
                     slots.put(decode(key.substring(5)), p.getProperty(key));
                  } else if (key.startsWith("config.") && key.endsWith(".data")) {
                     String prefix = key.substring(0, key.length() - 5);
                     configs.put(
                        decode(prefix.substring(7)),
                        new CloudConfig(
                           p.getProperty(key),
                           Integer.parseInt(p.getProperty(prefix + ".enabled", "0")),
                           Integer.parseInt(p.getProperty(prefix + ".modules", "0")),
                           Long.parseLong(p.getProperty(prefix + ".updated", "0"))
                        )
                     );
                  }
               }
            }

            Lifecycle.addShutdownHook("jldlc local save", LocalState::save);
         } catch (Exception exception) {
            JLog.err.println("[jldlc] Local settings: " + exception);
         }
      }
   }

   public static synchronized void save() {
      if (ready && file != null && slots != null && configs != null) {
         try {
            Properties p = new Properties();
            slots.forEach((key, valuex) -> p.setProperty("slot." + encode(key), valuex));

            for (Entry<String, CloudConfig> e : configs.entrySet()) {
               String prefix = "config." + encode(e.getKey());
               CloudConfig value = e.getValue();
               p.setProperty(prefix + ".data", value.data());
               p.setProperty(prefix + ".enabled", String.valueOf(value.enabled()));
               p.setProperty(prefix + ".modules", String.valueOf(value.modules()));
               p.setProperty(prefix + ".updated", String.valueOf(value.updated()));
            }

            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling("state.properties.tmp");

            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
               p.store(writer, "jldlc local settings");
            }

            try {
               Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
               Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (Exception exception) {
            JLog.err.println("[jldlc] Could not save local settings: " + exception);
         }
      }
   }
}
