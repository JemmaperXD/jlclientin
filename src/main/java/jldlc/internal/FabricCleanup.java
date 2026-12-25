package jldlc.internal;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

/**
 * Removes every reference the payload left in Fabric API and Minecraft
 * registries. Without this the game (loaded by the parent loader) would keep
 * lambdas, HUD layers, textures and renderers alive and the payload class
 * loader could never be collected.
 */
public final class FabricCleanup {
   private static final Map<Identifier, Object> HUD_ORIGINALS = new HashMap<>();

   private FabricCleanup() {
   }

   /**
    * Remembers the layer about to be wrapped by replaceElement so Panic can
    * restore the exact previous layer (which may belong to another mod)
    * instead of clobbering it with a hardcoded vanilla identity layer.
    */
   public static void rememberHudLayer(Identifier id) {
      try {
         ClassLoader loader = FabricCleanup.class.getClassLoader();
         Class<?> impl = Class.forName("net.fabricmc.fabric.impl.client.rendering.hud.HudElementRegistryImpl", true, loader);
         Field rootsField = impl.getField("ROOT_ELEMENTS");
         Map<?, ?> roots = (Map<?, ?>)rootsField.get(null);
         Object root = roots.get(id);
         if (root == null) {
            return;
         }
         Method layersMethod = root.getClass().getMethod("layers");
         List<?> layers = (List<?>)layersMethod.invoke(root);
         if (layers == null) {
            return;
         }
         Class<?> hudLayerClass = Class.forName("net.fabricmc.fabric.impl.client.rendering.hud.HudLayer", true, loader);
         Method idMethod = hudLayerClass.getMethod("id");
         for (Object layer : layers) {
            if (layer == null) {
               continue;
            }
            if (id.equals(idMethod.invoke(layer))) {
               synchronized (HUD_ORIGINALS) {
                  HUD_ORIGINALS.putIfAbsent(id, layer);
               }
               return;
            }
         }
      } catch (Throwable ignored) {
      }
   }

   public static int unregisterEvents(ClassLoader payloadLoader) {
      int removed = 0;
      try {
         Class<?> factory = Class.forName("net.fabricmc.fabric.impl.base.event.EventFactoryImpl", true, payloadLoader);
         Field eventsField = factory.getDeclaredField("ARRAY_BACKED_EVENTS");
         eventsField.setAccessible(true);
         Object rawEvents = eventsField.get(null);
         if (!(rawEvents instanceof Set<?> events)) {
            return 0;
         }

         List<Object> snapshot;
         synchronized (events) {
            snapshot = new ArrayList<>(events);
         }

         for (Object event : snapshot) {
            if (event == null) {
               continue;
            }
            try {
               removed += unregisterFromEvent(event, payloadLoader);
            } catch (Throwable ignored) {
            }
         }
      } catch (Throwable throwable) {
         System.out.println("[jldlc] event cleanup unavailable: " + throwable);
      }
      return removed;
   }

   private static int unregisterFromEvent(Object event, ClassLoader payloadLoader) throws Exception {
      Class<?> type = event.getClass();
      Field lockField = findField(type, "lock");
      Object lock = lockField.get(event);
      if (lock == null) {
         lock = event;
      }

      synchronized (lock) {
         Field phasesField = findField(type, "phases");
         Map<?, ?> phases = (Map<?, ?>)phasesField.get(event);
         if (phases == null) {
            return 0;
         }

         int removed = 0;
         int total = 0;
         for (Object phase : phases.values()) {
            if (phase == null) {
               continue;
            }
            Field listenersField = findField(phase.getClass(), "listeners");
            Object[] listeners = (Object[])listenersField.get(phase);
            if (listeners == null) {
               continue;
            }
            List<Object> kept = new ArrayList<>(listeners.length);
            for (Object listener : listeners) {
               if (listener != null && listener.getClass().getClassLoader() == payloadLoader) {
                  removed++;
               } else {
                  kept.add(listener);
               }
            }
            if (kept.size() != listeners.length) {
               Object[] replacement = (Object[])Array.newInstance(listeners.getClass().getComponentType(), kept.size());
               for (int i = 0; i < kept.size(); i++) {
                  replacement[i] = kept.get(i);
               }
               listenersField.set(phase, replacement);
            }
            total += kept.size();
         }

         if (removed > 0) {
            Method rebuild = findMethod(type, "rebuildInvoker", int.class);
            rebuild.invoke(event, total);
         }
         return removed;
      }
   }

   public static int cleanupHud(ClassLoader payloadLoader) {
      int changed = 0;
      try {
         Class<?> impl = Class.forName("net.fabricmc.fabric.impl.client.rendering.hud.HudElementRegistryImpl", true, payloadLoader);
         Field rootsField = impl.getField("ROOT_ELEMENTS");
         Map<?, ?> roots = (Map<?, ?>)rootsField.get(null);
         Class<?> hudLayerClass = Class.forName("net.fabricmc.fabric.impl.client.rendering.hud.HudLayer", true, payloadLoader);
         Method idMethod = hudLayerClass.getMethod("id");
         Method ofVanilla = hudLayerClass.getMethod("ofVanilla", Identifier.class);

         for (Object root : roots.values()) {
            if (root == null) {
               continue;
            }
            Method rootIdMethod = root.getClass().getMethod("id");
            Method layersMethod = root.getClass().getMethod("layers");
            Identifier rootId = (Identifier)rootIdMethod.invoke(root);
            List<Object> layers = (List<Object>)layersMethod.invoke(root);
            if (layers == null) {
               continue;
            }

            for (int i = layers.size() - 1; i >= 0; i--) {
               Object layer = layers.get(i);
               if (layer == null) {
                  continue;
               }
               Identifier id = (Identifier)idMethod.invoke(layer);
               if (id == null) {
                  continue;
               }
               if ("jldlc".equals(id.getNamespace())) {
                  layers.remove(i);
                  changed++;
               } else if (id.equals(rootId)) {
                  Object original;
                  synchronized (HUD_ORIGINALS) {
                     original = HUD_ORIGINALS.remove(id);
                  }
                  if (original != null) {
                     layers.set(i, original);
                     changed++;
                  } else if (isPayloadObject(layer, payloadLoader)) {
                     Object vanilla = ofVanilla.invoke(null, id);
                     if (vanilla != null) {
                        layers.set(i, vanilla);
                        changed++;
                     }
                  }
               }
            }
         }
         synchronized (HUD_ORIGINALS) {
            HUD_ORIGINALS.clear();
         }
      } catch (Throwable throwable) {
         System.out.println("[jldlc] HUD cleanup unavailable: " + throwable);
      }
      return changed;
   }

   public static int cleanupEntityRenderers(ClassLoader payloadLoader) {
      int removed = 0;
      try {
         Class<?> impl = Class.forName("net.fabricmc.fabric.impl.client.rendering.EntityRendererRegistryImpl", true, payloadLoader);
         Field mapField = impl.getDeclaredField("map");
         mapField.setAccessible(true);
         Object raw = mapField.get(null);
         if (raw instanceof Map<?, ?> map) {
            synchronized (map) {
               Iterator<?> iterator = map.entrySet().iterator();
               while (iterator.hasNext()) {
                  Map.Entry<?, ?> entry = (Map.Entry<?, ?>)iterator.next();
                  if (isPayloadObject(entry.getValue(), payloadLoader)) {
                     iterator.remove();
                     removed++;
                  }
               }
            }
         }
      } catch (Throwable ignored) {
      }

      try {
         Class<?> renderers = Class.forName("net.minecraft.client.renderer.entity.EntityRenderers", true, payloadLoader);
         Field providersField = findStaticMapField(renderers);
         Object raw = providersField != null ? providersField.get(null) : null;
         if (raw instanceof Map<?, ?> map) {
            synchronized (map) {
               Iterator<?> iterator = map.entrySet().iterator();
               while (iterator.hasNext()) {
                  Map.Entry<?, ?> entry = (Map.Entry<?, ?>)iterator.next();
                  if (isPayloadObject(entry.getValue(), payloadLoader)) {
                     iterator.remove();
                     removed++;
                  }
               }
            }
         }
      } catch (Throwable ignored) {
      }
      return removed;
   }

   private static boolean isPayloadObject(Object value, ClassLoader payloadLoader) {
      if (value == null) {
         return false;
      }
      Class<?> type = value.getClass();
      if (type.getClassLoader() == payloadLoader) {
         return true;
      }
      // Method references/lambdas from JDK stand in for payload classes through
      // their captured arguments; inspect common field names conservatively.
      try {
         for (Field field : type.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
               continue;
            }
            Class<?> fieldType = field.getType();
            if (fieldType.isPrimitive()) {
               continue;
            }
            field.setAccessible(true);
            Object captured = field.get(value);
            if (captured != null && captured.getClass().getClassLoader() == payloadLoader) {
               return true;
            }
         }
      } catch (Throwable ignored) {
      }
      return false;
   }

   public static int cleanupTextures(ClassLoader payloadLoader) {
      int removed = 0;
      Minecraft client = Minecraft.getInstance();
      if (client == null) {
         return 0;
      }
      try {
         TextureManager manager = client.getTextureManager();
         Field byPathField = findInstanceMapField(TextureManager.class);
         Object raw = byPathField != null ? byPathField.get(manager) : null;
         if (raw instanceof Map<?, ?> map) {
            List<Identifier> ids = new ArrayList<>();
            synchronized (map) {
               for (Map.Entry<?, ?> entry : map.entrySet()) {
                  if (!(entry.getKey() instanceof Identifier id)) {
                     continue;
                  }
                  Object texture = entry.getValue();
                  boolean ours = "jldlc".equals(id.getNamespace());
                  if (!ours && texture != null) {
                     Class<?> textureType = texture.getClass();
                     if (textureType.getClassLoader() == payloadLoader) {
                        ours = true;
                     } else if (texture instanceof net.minecraft.client.renderer.texture.DynamicTexture) {
                        ours = false;
                     }
                  }
                  if (ours) {
                     ids.add(id);
                  }
               }
            }
            for (Identifier id : ids) {
               try {
                  manager.release(id);
                  removed++;
               } catch (Throwable ignored) {
               }
            }
         }
      } catch (Throwable throwable) {
         System.out.println("[jldlc] texture cleanup unavailable: " + throwable);
      }
      return removed;
   }

   public static int cleanupNetwork(Minecraft client) {
      int removed = 0;
      if (client == null) {
         return 0;
      }
      try {
         ClientPacketListener listener = client.getConnection();
         if (listener == null) {
            return 0;
         }
         Object connection = listener.getConnection();
         if (connection == null) {
            return 0;
         }
         Field channelField = null;
         for (Class<?> type = connection.getClass(); type != null && channelField == null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
               if (io.netty.channel.Channel.class.isAssignableFrom(field.getType())) {
                  channelField = field;
                  break;
               }
            }
         }
         if (channelField == null) {
            return 0;
         }
         channelField.setAccessible(true);
         Object channelObject = channelField.get(connection);
         if (!(channelObject instanceof io.netty.channel.Channel channel)) {
            return 0;
         }
         List<String> names = new ArrayList<>();
         for (String name : channel.pipeline().names()) {
            if (name != null && name.startsWith("jldlc")) {
               names.add(name);
            }
         }
         for (String name : names) {
            try {
               channel.pipeline().remove(name);
               removed++;
            } catch (Throwable ignored) {
            }
         }
      } catch (Throwable ignored) {
      }
      return removed;
   }

   private static Field findStaticMapField(Class<?> type) {
      for (Class<?> current = type; current != null; current = current.getSuperclass()) {
         for (Field field : current.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               return field;
            }
         }
      }
      return null;
   }

   private static Field findInstanceMapField(Class<?> type) {
      for (Class<?> current = type; current != null; current = current.getSuperclass()) {
         for (Field field : current.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               return field;
            }
         }
      }
      return null;
   }

   private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
      for (Class<?> current = type; current != null; current = current.getSuperclass()) {
         try {
            Field field = current.getDeclaredField(name);
            field.setAccessible(true);
            return field;
         } catch (NoSuchFieldException ignored) {
         }
      }
      throw new NoSuchFieldException(name);
   }

   private static Method findMethod(Class<?> type, String name, Class<?>... params) throws NoSuchMethodException {
      for (Class<?> current = type; current != null; current = current.getSuperclass()) {
         try {
            Method method = current.getDeclaredMethod(name, params);
            method.setAccessible(true);
            return method;
         } catch (NoSuchMethodException ignored) {
         }
      }
      throw new NoSuchMethodException(name);
   }
}
