package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import sun.misc.Unsafe;

public final class UnsafeAccess {
   static final Unsafe U = obtainUnsafe();

   private UnsafeAccess() {
   }

   private static Unsafe obtainUnsafe() {
      try {
         Field field = Unsafe.class.getDeclaredField("theUnsafe");
         field.setAccessible(true);
         return (Unsafe)field.get(null);
      } catch (Throwable throwable) {
         throw new IllegalStateException(throwable);
      }
   }

   static long offset(Class<?> class_, Class<?> class2, int i) {
      int i2 = 0;

      for (Field field : class_.getDeclaredFields()) {
         if (!Modifier.isStatic(field.getModifiers()) && field.getType() == class2 && i2++ == i) {
            return U.objectFieldOffset(field);
         }
      }

      throw new IllegalStateException(class_.getSimpleName() + "#" + class2.getSimpleName());
   }

   static long offset(Class<?> class_, Class<?> class2) {
      return offset(class_, class2, 0);
   }

   static long offsetOf(Object object, Object object2) {
      if (object != null && object2 != null) {
         for (Class class2 = object.getClass(); class2 != null && class2 != Object.class; class2 = class2.getSuperclass()) {
            for (Field field : class2.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers()) && !field.getType().isPrimitive() && field.getType().isInstance(object2)) {
                  long l = U.objectFieldOffset(field);
                  if (U.getObject(object, l) == object2) {
                     return l;
                  }
               }
            }
         }
      }

      throw new IllegalStateException(
         (object == null ? "null" : object.getClass().getSimpleName())
            + "#"
            + (object2 == null ? "null" : object2.getClass().getSimpleName())
      );
   }

   static Object get(Object object, long l) {
      return U.getObject(object, l);
   }

   static void put(Object object, long l, Object object2) {
      U.putObject(object, l, object2);
   }

   static <T> T allocate(Class<T> class_) {
      try {
         return (T)U.allocateInstance(class_);
      } catch (InstantiationException instantiationException) {
         throw new IllegalStateException(instantiationException);
      }
   }
}
