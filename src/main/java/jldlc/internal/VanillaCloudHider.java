package jldlc.internal;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CloudRenderer;

public final class VanillaCloudHider {
   private static final Set<Object> owners = new HashSet<>();
   private static Field cellsField;
   private static boolean broken;
   private static Object savedCells;

   private VanillaCloudHider() {
   }

   public static void hide(Object object, boolean bl) {
      if (bl) {
         owners.add(object);
      } else {
         owners.remove(object);
      }

      applyVisibility(!owners.isEmpty());
   }

   private static void applyVisibility(boolean bl) {
      Minecraft client = Minecraft.getInstance();
      if (!broken && client.levelRenderer != null) {
         try {
            CloudRenderer cloudRenderer = client.levelRenderer.getCloudRenderer();
            if (cellsField == null) {
               for (Field field2 : CloudRenderer.class.getDeclaredFields()) {
                  if (field2.getType().isRecord() && field2.getType().getEnclosingClass() == CloudRenderer.class) {
                     field2.setAccessible(true);
                     cellsField = field2;
                     break;
                  }
               }

               if (cellsField == null) {
                  throw new IllegalStateException("cloud cells field not found");
               }
            }

            Object obj = cellsField.get(cloudRenderer);
            if (bl) {
               if (obj != null) {
                  savedCells = obj;
                  cellsField.set(cloudRenderer, null);
               }
            } else if (savedCells != null) {
               if (obj == null) {
                  cellsField.set(cloudRenderer, savedCells);
               }

               savedCells = null;
            }
         } catch (Throwable throwable) {
            broken = true;
            System.out.println("can't hide clouds: " + throwable);
         }
      }
   }

   public static void restoreAll() {
      owners.clear();
      applyVisibility(false);
   }
}
