package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;

public final class CooldownsHud extends HudListPanel<CooldownEntry> {
   private static Method startTickAccessor;
   private static Method endTickAccessor;
   private static final float izm = 15.0F;
   private static final float izn = 10.0F;
   private static final float izo = 64.0F;
   private static Field cooldownsMapField;
   private static Field tickCountField;
   private static boolean reflectionFailed;

   CooldownsHud() {
      super("cooldowns", "Cooldowns", Icons.CLOCK, true, 2, 2, 6.0F, 6.0F);
   }

   @Override
   List<CooldownEntry> items(boolean bl) {
      ArrayList<CooldownEntry> list = new ArrayList<>();
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      if (player != null) {
         try {
            collectCooldowns(player, client.getDeltaTracker().getGameTimeDeltaPartialTick(true), list);
         } catch (Throwable throwable) {
            if (!reflectionFailed) {
               reflectionFailed = true;
               System.out.println("cooldowns unavailable: " + throwable);
            }
         }
      }

      if (list.isEmpty() && bl) {
         list.add(createPreviewEntry(Items.ENDER_PEARL, 0.8F, 0.8F));
         list.add(createPreviewEntry(Items.WIND_CHARGE, 0.3F, 0.6F));
      }

      list.sort(Comparator.comparing(arg -> -arg.endsAtNanos));
      return list;
   }

   private static CooldownEntry createPreviewEntry(Item arg, float f, float g) {
      ItemStack stack = new ItemStack(arg);
      return new CooldownEntry(
         "preview:" + BuiltInRegistries.ITEM.getKey(arg),
         stack,
         shortName(stack, BuiltInRegistries.ITEM.getKey(arg)),
         System.nanoTime() + (long)(f * 1.0E9F),
         f / g
      );
   }

   private static void collectCooldowns(LocalPlayer arg, float f, List<CooldownEntry> list) throws Exception {
      if (!reflectionFailed) {
         ItemCooldowns itemCooldown = arg.getCooldowns();
         if (cooldownsMapField == null) {
            for (Field field : ItemCooldowns.class.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers())) {
                  if (Map.class.isAssignableFrom(field.getType())) {
                     cooldownsMapField = field;
                  } else if (field.getType() == int.class) {
                     tickCountField = field;
                  }
               }
            }

            if (cooldownsMapField == null || tickCountField == null) {
               throw new IllegalStateException("cooldown fields not found");
            }

            cooldownsMapField.setAccessible(true);
            tickCountField.setAccessible(true);
         }

         Map map = (Map)cooldownsMapField.get(itemCooldown);
         if (!map.isEmpty()) {
            int i2 = tickCountField.getInt(itemCooldown);
            Inventory playerInventory = arg.getInventory();
            long l = System.nanoTime();

            for (Entry entry : (Iterable<Entry>)(map.entrySet())) {
               if (entry.getKey() instanceof Identifier id && entry.getValue() != null) {
                  if (startTickAccessor == null) {
                     RecordComponent[] recordComponents = entry.getValue().getClass().getRecordComponents();
                     if (recordComponents == null || recordComponents.length < 2) {
                        continue;
                     }

                     startTickAccessor = recordComponents[0].getAccessor();
                     endTickAccessor = recordComponents[1].getAccessor();
                     startTickAccessor.setAccessible(true);
                     endTickAccessor.setAccessible(true);
                  }

                  int i3 = (Integer)startTickAccessor.invoke(entry.getValue());
                  int i = (Integer)endTickAccessor.invoke(entry.getValue());
                  float f2 = Math.max(1, i - i3) / 20.0F;
                  float f3 = (i - (i2 + f)) / 20.0F;
                  if (!(f3 <= 0.0F)) {
                     ItemStack stack = findCooldownStack(itemCooldown, playerInventory, id);
                     list.add(new CooldownEntry(id.toString(), stack, shortName(stack, id), l + (long)(f3 * 1.0E9F), f2));
                  }
               }
            }
         }
      }
   }

   static String shortName(ItemStack arg, Identifier arg2) {
      Item item = arg.isEmpty() ? (Item)BuiltInRegistries.ITEM.getValue(arg2) : arg.getItem();
      if (item == Items.ENCHANTED_GOLDEN_APPLE) {
         return Localization.s("God apple", "Чарка");
      } else if (item == Items.GOLDEN_APPLE) {
         return Localization.s("Gapple", "Гэпл");
      } else if (item == Items.ENDER_PEARL) {
         return Localization.s("Pearl", "Жемчуг");
      } else if (item == Items.CHORUS_FRUIT) {
         return Localization.s("Chorus", "Хорус");
      } else if (item == Items.WIND_CHARGE) {
         return Localization.s("Wind charge", "Заряд ветра");
      } else if (item == Items.TOTEM_OF_UNDYING) {
         return Localization.s("Totem", "Тотем");
      } else if (item == Items.EXPERIENCE_BOTTLE) {
         return Localization.s("XP bottle", "Пузырёк опыта");
      } else {
         String text = item == Items.AIR ? arg2.getPath().replace('_', ' ') : item.getName().getString();
         return text.isEmpty() ? arg2.getPath() : text;
      }
   }

   private static ItemStack findCooldownStack(ItemCooldowns arg, Inventory arg2, Identifier arg3) {
      for (int i = 0; i < arg2.getContainerSize(); i++) {
         ItemStack stack = arg2.getItem(i);
         if (!stack.isEmpty() && arg3.equals(arg.getCooldownGroup(stack))) {
            return new ItemStack(stack.getItem());
         }
      }

      Item item = (Item)BuiltInRegistries.ITEM.getValue(arg3);
      return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
   }

   static String seconds(float f) {
      return f >= 60.0F ? TextFormat.clock((int)f) : TextFormat.fixed(f, 1) + Localization.unit("s");
   }

   String key(CooldownEntry arg) {
      return arg.izc;
   }

   @Override
   float rowHeight() {
      return 15.0F;
   }

   float rowWidth(CooldownEntry arg) {
      return 14.0F + Math.min(64.0F, HudManager.TEXT.width(arg.ize)) + 12.0F + HudManager.VALUE.width("00.0s");
   }

   void drawRow(GuiGraphics arg, CooldownEntry arg2, float f, float g, float h, float i, float j, float k) {
      float f2 = g + 6.0F;
      if (!arg2.izd.isEmpty()) {
         float f3 = 0.625F * j;
         Draw2D.pushScissor(arg, f - 1.0F, f2 - 5.0F - 1.0F, 12.0F, 12.0F);
         arg.pose().pushMatrix();
         arg.pose().translate(f + 5.0F, f2);
         arg.pose().scale(f3, f3);
         arg.renderItem(arg2.izd, -8, -8);
         arg.pose().popMatrix();
         Draw2D.popScissor(arg);
      }

      float f5 = f + 10.0F + 4.0F;
      String text2 = seconds(arg2.seconds());
      float f4 = HudManager.VALUE.width(text2);
      HudManager.TEXT.draw(arg, HudManager.TEXT.ellipsize(arg2.ize, h - (f5 - f) - f4 - 8.0F), f5, HudManager.TEXT.centerTop(f2), ThemeManager.text);
      HudManager.VALUE.drawRight(arg, text2, f + h, HudManager.VALUE.centerTop(f2), ThemeManager.textDim);
      bar(arg, f5, g + i - 3.6F, h - (f5 - f), arg2.fraction(), ThemeManager.accent(), ThemeManager.accent2());
   }
}
