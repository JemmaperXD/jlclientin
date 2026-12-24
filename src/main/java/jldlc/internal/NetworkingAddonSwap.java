package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;

public final class NetworkingAddonSwap {
   private static final Field[] ADDON_FIELDS = findAddonFields();

   private NetworkingAddonSwap() {
   }

   private static Field[] findAddonFields() {
      try {
         Class clazz = Class.forName(
            "net.fabricmc.fabric.impl.networking.client.ClientNetworkingImpl"
         );
         ArrayList list = new ArrayList();

         for (Field field : clazz.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())
               && !Modifier.isFinal(field.getModifiers())
               && field.getType().getSimpleName().contains("Addon")) {
               field.setAccessible(true);
               list.add(field);
            }
         }

         return (Field[])list.toArray(new Field[0]);
      } catch (Throwable throwable) {
         return new Field[0];
      }
   }

   static Object[] saveAddons() {
      if (ADDON_FIELDS.length == 0) {
         return null;
      } else {
         Object[] objs = new Object[ADDON_FIELDS.length];

         try {
            for (int i = 0; i < ADDON_FIELDS.length; i++) {
               objs[i] = ADDON_FIELDS[i].get(null);
            }

            return objs;
         } catch (Throwable throwable) {
            return null;
         }
      }
   }

   static void restoreAddons(Object[] objects) {
      if (objects != null) {
         for (int i = 0; i < ADDON_FIELDS.length && i < objects.length; i++) {
            try {
               ADDON_FIELDS[i].set(null, objects[i]);
            } catch (Throwable throwable) {
            }
         }
      }
   }

   static void clearConfiguration() {
      for (Field field : ADDON_FIELDS) {
         if (field.getType().getSimpleName().contains("Configuration")) {
            try {
               field.set(null, null);
            } catch (Throwable throwable) {
            }
         }
      }
   }

   static Object[] created(Object[] objects, Object[] objects2) {
      Object[] objs = saveAddons();
      if (objs == null) {
         return objects2;
      } else {
         Object[] objs2 = new Object[objs.length];

         for (int i = 0; i < objs.length; i++) {
            boolean flag = objects == null || i >= objects.length || objs[i] != objects[i];
            objs2[i] = flag ? objs[i] : (objects2 != null && i < objects2.length ? objects2[i] : null);
         }

         return objs2;
      }
   }
}
