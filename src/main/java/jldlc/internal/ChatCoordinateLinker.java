package jldlc.internal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.CopyToClipboard;
import net.minecraft.network.chat.HoverEvent.ShowText;

public final class ChatCoordinateLinker {
   private static final String wjx = "(-?\\d{1,8})";
   private static final String wjy = "(?:(?<=§.)|(?<![\\p{L}\\p{N}_.:#§-]))";
   private static final String wjz = "(?:(?<=§.)|(?<![\\p{L}\\p{N}_§]))";
   private static final String wka = "(?![\\p{L}\\p{N}_]|[.,:]\\d)";
   private static final Pattern XYZ_PATTERN = Pattern.compile(
      "(?:(?<=§.)|(?<![\\p{L}\\p{N}_§]))[xXхХ]\\s*[:=]?\\s*(-?\\d{1,8})[\\s,;]+[yYуУ]\\s*[:=]?\\s*(-?\\d{1,8})[\\s,;]+[zZ]\\s*[:=]?\\s*(-?\\d{1,8})(?![\\p{L}\\p{N}_]|[.,:]\\d)"
   );
   private static final Pattern XZ_PATTERN = Pattern.compile(
      "(?:(?<=§.)|(?<![\\p{L}\\p{N}_§]))[xXхХ]\\s*[:=]?\\s*(-?\\d{1,8})[\\s,;]+[zZ]\\s*[:=]?\\s*(-?\\d{1,8})(?![\\p{L}\\p{N}_]|[.,:]\\d)"
   );
   private static final Pattern TRIPLE_PATTERN = Pattern.compile(
      "(?:(?<=§.)|(?<![\\p{L}\\p{N}_.:#§-]))(-?\\d{1,8})(\\s*[,;/]\\s*|\\s+)(-?\\d{1,8})(\\s*[,;/]\\s*|\\s+)(-?\\d{1,8})(?![\\p{L}\\p{N}_]|[.,:]\\d)"
   );
   private static final Pattern PAIR_PATTERN = Pattern.compile(
      "(?:(?<=§.)|(?<![\\p{L}\\p{N}_.:#§-]))(-?\\d{1,8})\\s*[,;]\\s*(-?\\d{1,8})(?![\\p{L}\\p{N}_]|[.,:]\\d)"
   );
   private static final int MAX_LINKS = 8192;
   private static final Set<ClickEvent> activeClickEvents = Collections.newSetFromMap(new IdentityHashMap<>());
   private static final ArrayDeque<ClickEvent> clickEventOrder = new ArrayDeque<>();

   private ChatCoordinateLinker() {
   }

   public static Component link(Component arg) {
      if (arg != null && WaypointStore.CHAT.get() && !EmergencyShutdown.armed()) {
         ArrayList list = new ArrayList();
         ArrayList list2 = new ArrayList();
         StringBuilder stringBuilder = new StringBuilder();

         try {
            arg.visit((argx, string) -> {
               if (!string.isEmpty()) {
                  list.add(string);
                  list2.add(argx);
                  stringBuilder.append(string);
               }

               return Optional.empty();
            }, Style.EMPTY);
         } catch (RuntimeException runtimeException) {
            return arg;
         }

         List list3 = findCoordSpans(stringBuilder.toString());
         if (list3.isEmpty()) {
            return arg;
         } else {
            MutableComponent message = Component.empty();
            boolean flag = false;
            int i = 0;

            for (int i2 = 0; i2 < list.size(); i2++) {
               String text = (String)list.get(i2);
               Style style = (Style)list2.get(i2);
               int i3 = i + text.length();
               int i4 = i;

               while (i4 < i3) {
                  CoordinateSpan wjq2 = null;
                  int i5 = i3;

                  for (CoordinateSpan wjq3 : (Iterable<CoordinateSpan>)(list3)) {
                     if (i4 >= wjq3.startIndex && i4 < wjq3.endIndex) {
                        wjq2 = wjq3;
                        i5 = Math.min(i3, wjq3.endIndex);
                        break;
                     }

                     if (wjq3.startIndex > i4 && wjq3.startIndex < i5) {
                        i5 = wjq3.startIndex;
                     }
                  }

                  String text2 = text.substring(i4 - i, i5 - i);
                  if (wjq2 != null && style.getClickEvent() == null) {
                     message.append(
                        Component.literal(text2)
                           .setStyle(
                              style.withClickEvent(newClickEvent(wjq2.coordsText))
                                 .withHoverEvent(
                                    new ShowText(
                                       Component.literal(
                                          Localization.s(
                                             "Click: add a waypoint here",
                                             "Нажмите: поставить метку здесь"
                                          )
                                       )
                                    )
                                 )
                                 .withUnderlined(true)
                           )
                     );
                     flag = true;
                  } else {
                     message.append(Component.literal(text2).setStyle(style));
                  }

                  i4 = i5;
               }

               i = i3;
            }

            return (Component)(flag ? message : arg);
         }
      } else {
         return arg;
      }
   }

   private static ClickEvent newClickEvent(String string) {
      CopyToClipboard obj = new CopyToClipboard(string);
      synchronized (activeClickEvents) {
         activeClickEvents.add(obj);
         clickEventOrder.addLast(obj);

         while (clickEventOrder.size() > 8192) {
            activeClickEvents.remove(clickEventOrder.removeFirst());
         }

         return obj;
      }
   }

   public static boolean click(Style arg) {
      ClickEvent clickEvent = arg != null && !EmergencyShutdown.armed() ? arg.getClickEvent() : null;
      if (clickEvent instanceof CopyToClipboard obj) {
         synchronized (activeClickEvents) {
            if (!activeClickEvents.contains(clickEvent)) {
               return false;
            }
         }

         addWaypointFrom(obj.value());
         return true;
      } else {
         return false;
      }
   }

   private static void addWaypointFrom(String string) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null) {
         String[] texts = string.split(" ");

         int i;
         int i2;
         int i3;
         try {
            i = Integer.parseInt(texts[0]);
            i3 = Integer.parseInt(texts[texts.length - 1]);
            i2 = texts.length == 3 ? Integer.parseInt(texts[1]) : client.player.getBlockY();
         } catch (RuntimeException runtimeException) {
            return;
         }

         String text = Localization.s("Waypoint", "Метка");
         if (WaypointStore.exists(i, i2, i3)) {
            HudManager.alert(
               text,
               Localization.s("Already there  ", "Уже есть  ")
                  + i
                  + " "
                  + i2
                  + " "
                  + i3,
               Icons.PIN,
               false
            );
         } else {
            int i4 = WaypointStore.inWorld().size();
            String text2 = Localization.s("Waypoint ", "Метка ") + (i4 + 1);
            WaypointStore.add(text2, i, i2, i3, WaypointStore.COLORS[i4 % WaypointStore.COLORS.length]);
            HudManager.alert(
               text,
               Localization.s("Added ", "Добавлена ")
                  + text2
                  + "  "
                  + i
                  + " "
                  + i2
                  + " "
                  + i3,
               Icons.PIN,
               true
            );
         }
      }
   }

   private static List<CoordinateSpan> findCoordSpans(String string) {
      ArrayList<CoordinateSpan> list = new ArrayList<>();
      if (string.length() >= 3 && !string.chars().noneMatch(Character::isDigit)) {
         Matcher matcher2 = XYZ_PATTERN.matcher(string);

         while (matcher2.find()) {
            addSpan(list, matcher2, parseIntSafe(matcher2.group(1)), parseIntSafe(matcher2.group(2)), parseIntSafe(matcher2.group(3)));
         }

         matcher2 = XZ_PATTERN.matcher(string);

         while (matcher2.find()) {
            addSpan(list, matcher2, parseIntSafe(matcher2.group(1)), null, parseIntSafe(matcher2.group(2)));
         }

         matcher2 = TRIPLE_PATTERN.matcher(string);

         while (matcher2.find()) {
            Integer num = parseIntSafe(matcher2.group(1));
            Integer num2 = parseIntSafe(matcher2.group(5));
            boolean flag = !matcher2.group(2).isBlank() || !matcher2.group(4).isBlank();
            if (num != null && num2 != null && (flag || Math.max(Math.abs(num), Math.abs(num2)) >= 64) && !wko(string, matcher2.start(), matcher2.end())) {
               addSpan(list, matcher2, num, parseIntSafe(matcher2.group(3)), num2);
            }
         }

         matcher2 = PAIR_PATTERN.matcher(string);

         while (matcher2.find()) {
            Integer num3 = parseIntSafe(matcher2.group(1));
            Integer num4 = parseIntSafe(matcher2.group(2));
            if (num3 != null && num4 != null && Math.max(Math.abs(num3), Math.abs(num4)) >= 100 && !wko(string, matcher2.start(), matcher2.end())) {
               addSpan(list, matcher2, num3, null, num4);
            }
         }

         list.sort((arg, arg2) -> Integer.compare(arg.startIndex, arg2.startIndex));
         return list;
      } else {
         return list;
      }
   }

   private static void addSpan(List<CoordinateSpan> list, Matcher matcher, Integer integer, Integer integer2, Integer integer3) {
      if (integer != null && integer3 != null && Math.abs(integer) <= 30000000 && Math.abs(integer3) <= 30000000) {
         if (integer2 == null || integer2 >= -64 && integer2 <= 320) {
            for (CoordinateSpan wjq2 : list) {
               if (matcher.start() < wjq2.endIndex && matcher.end() > wjq2.startIndex) {
                  return;
               }
            }

            list.add(
               new CoordinateSpan(
                  matcher.start(),
                  matcher.end(),
                  integer2 != null
                     ? integer + " " + integer2 + " " + integer3
                     : integer + " " + integer3
               )
            );
         }
      }
   }

   private static boolean wko(String string, int i, int j) {
      int i2 = i - 1;

      while (i2 >= 0 && string.charAt(i2) == ' ') {
         i2--;
      }

      if (i2 < 0 || string.charAt(i2) != ',' && string.charAt(i2) != ';' && (i2 >= i - 1 || !Character.isDigit(string.charAt(i2)))) {
         int i3 = j;

         while (i3 < string.length() && string.charAt(i3) == ' ') {
            i3++;
         }

         if (i3 >= string.length() || string.charAt(i3) != ',' && string.charAt(i3) != ';') {
            if (i3 == j) {
               return false;
            }
         } else {
            i3++;
         }

         return string.substring(i3).trim().matches("(?s)-?\\d.*");
      } else {
         return true;
      }
   }

   private static Integer parseIntSafe(String string) {
      try {
         return string == null ? null : Integer.valueOf(string);
      } catch (NumberFormatException numberFormatException) {
         return null;
      }
   }
}
