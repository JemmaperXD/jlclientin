package jldlc.internal;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class AnarchyJoinQueue {
   private static final Pattern pns = Pattern.compile("/?an\\s*(\\d+)\\s*", 2);
   private static final int pnt = 20;
   private static String pendingCommand;
   private static String pendingAnarchy;
   private static int tickCount;

   private AnarchyJoinQueue() {
   }

   public static String anarchy(String string) {
      if (string == null) {
         return null;
      } else {
         Matcher matcher2 = pns.matcher(string.trim());
         return matcher2.matches() ? matcher2.group(1) : null;
      }
   }

   public static boolean allow(String string) {
      String text = anarchy(string);
      if (text == null || BotSessionState.isActive() || EmergencyShutdown.armed()) {
         return true;
      } else if (AnarchySlotRegistry.enter(AnarchySlotRegistry.MAIN, text)) {
         pendingCommand = null;
         return true;
      } else {
         String text2 = string.trim().toLowerCase(Locale.ROOT);
         if (text2.equals(pendingCommand)) {
            AnarchySlotRegistry.cancel(AnarchySlotRegistry.MAIN);
            pendingCommand = null;
            HudManager.notify(
               "Очередь",
               "Очередь на an" + text + " отменена"
            );
            return false;
         } else {
            pendingCommand = text2;
            pendingAnarchy = text;
            tickCount = 0;
            HudManager.notify(
               "Очередь",
               "На an"
                  + text
                  + " уже "
                  + 3
                  + " наших — жду места ("
                  + AnarchySlotRegistry.position(AnarchySlotRegistry.MAIN)
                  + "-й). Повтори команду, чтобы отменить"
            );
            return false;
         }
      }
   }

   public static void tick(Minecraft arg) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      if (PlayNetwork != null && arg.player != null && !arg.isLocalServer()) {
         AnarchySlotRegistry.keep(AnarchySlotRegistry.MAIN);
         if (pendingCommand != null && !EmergencyShutdown.armed() && ++tickCount % 20 == 0) {
            if (AnarchySlotRegistry.enter(AnarchySlotRegistry.MAIN, pendingAnarchy)) {
               String text = pendingCommand;
               pendingCommand = null;
               HudManager.notify(
                  "Очередь",
                  "Место на an"
                     + pendingAnarchy
                     + " освободилось — перехожу"
               );
               PlayNetwork.sendCommand(text.startsWith("/") ? text.substring(1) : text);
            }
         }
      } else {
         if (PlayNetwork == null) {
            AnarchySlotRegistry.leave(AnarchySlotRegistry.MAIN);
         }

         pendingCommand = null;
      }
   }
}
