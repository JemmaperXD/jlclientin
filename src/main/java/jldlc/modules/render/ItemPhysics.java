package jldlc.modules.render;

import jldlc.internal.JLog;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.PhysicsItemRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.Minecraft;

public class ItemPhysics extends Module {
   private static ItemPhysics rfq;
   private static boolean rfr;
   private static EntityRendererProvider<?> previousProvider;
   private final NumberSetting rfs = this.add(new NumberSetting("Spin", 1.0, 0.2, 2.0, 0.1).unit("x"));

   public ItemPhysics() {
      super("ItemPhysics", "Items lie flat and tumble", Category.RENDER);
      rfq = this;
   }

   public static boolean on() {
      return rfq != null && rfq.isEnabled();
   }

   public static float spin() {
      return rfq == null ? 1.0F : (float)rfq.rfs.get();
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   public static void uninstall() {
      if (rfr) {
         rfr = false;
         try {
            Object current = currentProvider();
            // Do not clobber a renderer another mod installed after us.
            boolean ours = current == null
               || current.getClass().getClassLoader() == ItemPhysics.class.getClassLoader()
               || capturedByPayload(current);
            if (ours) {
               EntityRendererProvider<?> restore = previousProvider;
               if (restore != null) {
                  EntityRenderers.register(EntityType.ITEM, (EntityRendererProvider)restore);
               } else {
                  EntityRenderers.register(EntityType.ITEM, ItemEntityRenderer::new);
               }
            }
         } catch (Throwable ignored) {
         } finally {
            previousProvider = null;
         }
      }
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   @Override
   public void onEndTick(Minecraft arg) {
      if (!rfr) {
         rfr = true;

         try {
            try {
               previousProvider = (EntityRendererProvider<?>)currentProvider();
            } catch (Throwable ignored) {
               previousProvider = null;
            }
            EntityRendererRegistry.register(EntityType.ITEM, PhysicsItemRenderer::new);
            arg.getEntityRenderDispatcher().onResourceManagerReload(arg.getResourceManager());
         } catch (Throwable throwable) {
            JLog.out.println("item physics unavailable: " + throwable);
         }
      }
   }

   private static Object currentProvider() {
      try {
         for (Class<?> type = EntityRenderers.class; type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers()) || !Map.class.isAssignableFrom(field.getType())) {
                  continue;
               }
               field.setAccessible(true);
               Object raw = field.get(null);
               if (raw instanceof Map<?, ?> map) {
                  return map.get(EntityType.ITEM);
               }
            }
         }
      } catch (Throwable ignored) {
      }
      return null;
   }

   private static boolean capturedByPayload(Object provider) {
      try {
         for (Field field : provider.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
               continue;
            }
            field.setAccessible(true);
            Object value = field.get(provider);
            if (value instanceof Class<?> cls && cls.getClassLoader() == ItemPhysics.class.getClassLoader()) {
               return true;
            }
         }
      } catch (Throwable ignored) {
      }
      return false;
   }
}
