package jldlc.internal;

import java.lang.reflect.Field;

public final class MappedFieldAccess {
   private MappedFieldAccess() {
   }

   public static Field find(Class<?> class_, String string, String string2, String string3) {
      try {
         Class<?> fabric = Class.forName("net.fabricmc.loader.api.FabricLoader");
         Object instance = fabric.getMethod("getInstance").invoke(null);
         Object resolver = fabric.getMethod("getMappingResolver").invoke(instance);
         String text = (String)resolver.getClass()
            .getMethod("mapFieldName", String.class, String.class, String.class, String.class)
            .invoke(resolver, "intermediary", string, string2, string3);
         Field field2 = class_.getDeclaredField(text);
         field2.setAccessible(true);
         return field2;
      } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
         System.out
            .println("field " + string + "." + string2 + " not found: " + reflectiveOperationException);
         return null;
      }
   }

   public static int getInt(Field field, Object object, int i) {
      if (field == null) {
         return i;
      } else {
         try {
            return field.getInt(object);
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            return i;
         }
      }
   }

   public static float getFloat(Field field, Object object, float f) {
      if (field == null) {
         return f;
      } else {
         try {
            return field.getFloat(object);
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            return f;
         }
      }
   }

   public static boolean getBoolean(Field field, Object object, boolean bl) {
      if (field == null) {
         return bl;
      } else {
         try {
            return field.getBoolean(object);
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            return bl;
         }
      }
   }

   public static boolean setFloat(Field field, Object object, float f) {
      if (field == null) {
         return false;
      } else {
         try {
            field.setFloat(object, f);
            return true;
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            return false;
         }
      }
   }

   public static boolean setInt(Field field, Object object, int i) {
      if (field == null) {
         return false;
      } else {
         try {
            field.setInt(object, i);
            return true;
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            return false;
         }
      }
   }
}
