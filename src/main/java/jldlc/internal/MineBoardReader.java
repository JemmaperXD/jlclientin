package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Display.TextDisplay;

public final class MineBoardReader {
   private static final Pattern CLOCK_HMS_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2}):(\\d{2})");
   private static final Pattern CLOCK_MS_PATTERN = Pattern.compile("(\\d{1,3}):(\\d{2})");
   private static final Pattern MINUTES_PATTERN = Pattern.compile("(\\d+)\\s*мин");
   private static final Pattern SECONDS_PATTERN = Pattern.compile("(\\d+)\\s*сек");
   private static EntityDataAccessor<?> textAccessor;
   private static boolean accessorFound;

   private MineBoardReader() {
   }

   public static MineBoardInfo read(Minecraft arg, double d) {
      LocalPlayer player = arg.player;
      if (player != null && arg.level != null) {
         Vec3 vec = player.position();
         ArrayList list = new ArrayList();
         EntityLabelSnapshot pzk2 = null;
         double d2 = Double.MAX_VALUE;

         for (Entity entity : arg.level.entitiesForRendering()) {
            if (entity != player) {
               Vec3 vec2 = entity.position();
               if (!(vec2.distanceToSqr(vec) > d * d)) {
                  List list2 = lines(entity);
                  if (!list2.isEmpty()) {
                     EntityLabelSnapshot pzk3 = new EntityLabelSnapshot(vec2, list2);
                     list.add(pzk3);

                     for (String text : (Iterable<String>)(list2)) {
                        if (ItemTextNormalizer.title(text).contains("шахт")) {
                           double d3 = vec2.distanceToSqr(vec);
                           if (d3 < d2) {
                              d2 = d3;
                              pzk2 = pzk3;
                           }
                           break;
                        }
                     }
                  }
               }
            }
         }

         if (pzk2 == null) {
            return null;
         } else {
            ArrayList<EntityLabelSnapshot> list3 = new ArrayList<>();

            for (EntityLabelSnapshot pzk4 : (Iterable<EntityLabelSnapshot>)(list)) {
               double d4 = pzk4.position.x - pzk2.position.x;
               double d5 = pzk4.position.z - pzk2.position.z;
               if (d4 * d4 + d5 * d5 <= 9.0 && Math.abs(pzk4.position.y - pzk2.position.y) <= 5.0) {
                  list3.add(pzk4);
               }
            }

            list3.sort((argx, arg2) -> Double.compare(arg2.position.y, argx.position.y));
            ArrayList list4 = new ArrayList();

            for (EntityLabelSnapshot pzk5 : (Iterable<EntityLabelSnapshot>)(list3)) {
               for (String text4 : pzk5.textLines) {
                  list4.add(ItemTextNormalizer.title(text4));
               }
            }

            MineTier qwj2 = null;
            String text3 = "";

            for (int i = 0; i < list4.size() && qwj2 == null; i++) {
               String text5 = (String)list4.get(i);
               int i4 = text5.indexOf("следующ");
               if (i4 >= 0) {
                  int i5 = text5.indexOf(58, i4);
                  String text2 = i5 >= 0 ? text5.substring(i5 + 1) : text5.substring(i4 + 7);
                  if (MineTier.parse(text2) == null && text2.replaceAll("[^\\p{L}]", "").length() < 3 && i + 1 < list4.size()) {
                     text2 = (String)list4.get(i + 1);
                  }

                  text3 = text2.replaceAll("[^\\p{L} ]", "").trim();
                  qwj2 = MineTier.parse(text2);
               }
            }

            if (qwj2 == null) {
               for (String text6 : (Iterable<String>)(list4)) {
                  qwj2 = MineTier.parse(text6);
                  if (qwj2 != null) {
                     break;
                  }
               }
            }

            int i2 = -1;

            for (int i3 = 0; i3 < list4.size() && i2 < 0; i3++) {
               String text7 = (String)list4.get(i3);
               if (text7.contains("обновлен") || text7.contains("через")) {
                  for (int i6 = i3; i6 < Math.min(list4.size(), i3 + 3) && i2 < 0; i6++) {
                     i2 = seconds((String)list4.get(i6));
                  }
               }
            }

            if (i2 < 0) {
               for (String text8 : (Iterable<String>)(list4)) {
                  i2 = clock(text8);
                  if (i2 >= 0) {
                     break;
                  }
               }
            }

            return i2 < 0 ? null : new MineBoardInfo(qwj2, text3, i2, pzk2.position);
         }
      } else {
         return null;
      }
   }

   static int clock(String string) {
      Matcher matcher2 = CLOCK_HMS_PATTERN.matcher(string);
      if (matcher2.find()) {
         return Integer.parseInt(matcher2.group(1)) * 3600 + Integer.parseInt(matcher2.group(2)) * 60 + Integer.parseInt(matcher2.group(3));
      } else {
         matcher2 = CLOCK_MS_PATTERN.matcher(string);
         return matcher2.find() ? Integer.parseInt(matcher2.group(1)) * 60 + Integer.parseInt(matcher2.group(2)) : -1;
      }
   }

   static int seconds(String string) {
      int i = clock(string);
      if (i >= 0) {
         return i;
      } else {
         int i2 = -1;
         Matcher matcher2 = MINUTES_PATTERN.matcher(string);
         if (matcher2.find()) {
            i2 = Integer.parseInt(matcher2.group(1)) * 60;
         }

         matcher2 = SECONDS_PATTERN.matcher(string);
         if (matcher2.find()) {
            i2 = Math.max(0, i2) + Integer.parseInt(matcher2.group(1));
         }

         return i2;
      }
   }

   static List<String> lines(Entity arg) {
      ArrayList list = new ArrayList();
      if (arg instanceof TextDisplay obj) {
         Component message = displayText(obj);
         if (message != null) {
            for (String text : message.getString().split("\n")) {
               if (!text.isBlank()) {
                  list.add(text);
               }
            }
         }
      }

      if (arg.hasCustomName() && arg.getCustomName() != null) {
         String text2 = arg.getCustomName().getString();
         if (!text2.isBlank()) {
            list.add(text2);
         }
      }

      return list;
   }

   private static Component displayText(TextDisplay arg) {
      if (!accessorFound) {
         accessorFound = true;

         for (Field field : TextDisplay.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == EntityDataAccessor.class) {
               try {
                  field.setAccessible(true);
                  EntityDataAccessor trackedData = (EntityDataAccessor)field.get(null);
                  if (trackedData != null && trackedData.serializer() == EntityDataSerializers.COMPONENT) {
                     textAccessor = trackedData;
                     break;
                  }
               } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
               }
            }
         }
      }

      if (textAccessor == null) {
         return null;
      } else {
         try {
            return arg.getEntityData().get(textAccessor) instanceof Component message ? message : null;
         } catch (RuntimeException runtimeException) {
            return null;
         }
      }
   }
}
