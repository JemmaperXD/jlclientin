package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item.TooltipContext;

public final class ItemPriceParser {
   private static final String PRICE_KEYWORD = "цена";
   private static final String STALE_KEYWORD = "не актуален";
   private static final String CLAIM_KEYWORD = "чтобы забрать";
   private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d[\\d\\s.,]*)");

   private ItemPriceParser() {
   }

   public static int of(ItemStack arg) {
      long l = parseTotalPrice(arg);
      return l > 0L ? (int)Math.min(2147483647L, l / Math.max(1, arg.getCount())) : -1;
   }

   public static int total(ItemStack arg) {
      long l = parseTotalPrice(arg);
      return l > 0L ? (int)Math.min(2147483647L, l) : -1;
   }

   private static long parseTotalPrice(ItemStack arg) {
      if (!arg.isEmpty() && !arg.is(Items.GRAY_DYE)) {
         List list = lines(arg);

         for (int i = 0; i < list.size(); i++) {
            String text = (String)list.get(i);
            if (i == 0) {
               if (text.contains("не актуален")) {
                  return -1L;
               }
            } else {
               int i2 = text.indexOf("цена");
               if (i2 >= 0) {
                  Matcher matcher2 = NUMBER_PATTERN.matcher(text.substring(i2 + "цена".length()));
                  long l = -1L;

                  while (matcher2.find()) {
                     String text2 = matcher2.group(1).replaceAll("[^0-9]", "");
                     if (!text2.isEmpty() && text2.length() <= 12) {
                        l = Math.max(l, Long.parseLong(text2));
                     }
                  }

                  if (l > 0L) {
                     return l;
                  }
               }
            }
         }

         return -1L;
      } else {
         return -1L;
      }
   }

   public static boolean claimed(ItemStack arg) {
      for (String text : lines(arg)) {
         if (text.contains("чтобы забрать")) {
            return true;
         }
      }

      return false;
   }

   static List<Component> tooltip(ItemStack arg) {
      Minecraft client = Minecraft.getInstance();
      return arg.getTooltipLines(TooltipContext.EMPTY, client.player, TooltipFlag.NORMAL);
   }

   public static List<String> lines(ItemStack arg) {
      List list = tooltip(arg);
      ArrayList list2 = new ArrayList(list.size());

      for (Component message : (Iterable<Component>)(list)) {
         list2.add(ItemTextNormalizer.title(message.getString()));
      }

      return list2;
   }
}
