package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;

public final class BossBarAccess {
   private static final Pattern DIGITS = Pattern.compile("(\\d+)");
   private static Field eventsField;
   private static boolean resolved;

   private BossBarAccess() {
   }

   public static Field field() {
      if (!resolved) {
         resolved = true;

         for (Field field2 : BossHealthOverlay.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field2.getModifiers()) && Map.class.isAssignableFrom(field2.getType())) {
               field2.setAccessible(true);
               eventsField = field2;
               break;
            }
         }
      }

      return eventsField;
   }

   public static Map<UUID, LerpingBossEvent> of(Minecraft arg) {
      Field field2 = field();
      if (field2 != null && arg.gui != null) {
         try {
            return field2.get(arg.gui.getBossOverlay()) instanceof Map map ? map : Collections.emptyMap();
         } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
            return Collections.emptyMap();
         }
      } else {
         return Collections.emptyMap();
      }
   }

   public static boolean contains(Minecraft arg, String string) {
      for (LerpingBossEvent BossBar : of(arg).values()) {
         if (BossBar.getName().getString().contains(string)) {
            return true;
         }
      }

      return false;
   }

   public static int teleportSeconds(Minecraft arg, String string) {
      for (LerpingBossEvent BossBar : of(arg).values()) {
         String text = BossBar.getName().getString();
         if (text.contains(string)) {
            Matcher matcher2 = DIGITS.matcher(text);
            if (matcher2.find()) {
               try {
                  return Integer.parseInt(matcher2.group(1));
               } catch (NumberFormatException numberFormatException) {
               }
            }

            return 5;
         }
      }

      return -1;
   }
}
