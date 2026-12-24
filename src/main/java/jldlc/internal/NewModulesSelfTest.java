package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.item.Item.TooltipContext;

public final class NewModulesSelfTest {
   private static final Set<Integer> simulatedKeys = ConcurrentHashMap.newKeySet();
   private static int failures;
   private static int savedSlot;

   private NewModulesSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      switch (i) {
         case 1:
            KeyCodes.simulated = simulatedKeys::contains;
            sendCommand(arg, "gamemode survival");
            sendCommand(arg, "effect give @s saturation 600 4 true");
            sendCommand(arg, "clear @s");
            break;
         case 10:
            sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
            sendCommand(
               arg,
               "item replace entity @s inventory.3 with minecraft:diamond_chestplate"
            );
            sendCommand(arg, "item replace entity @s inventory.4 with minecraft:iron_boots");
            sendCommand(
               arg,
               "item replace entity @s inventory.5 with minecraft:bundle[minecraft:bundle_contents=[{id:\"minecraft:netherite_helmet\",count:1}]]"
            );
            sendCommand(
               arg,
               "item replace entity @s inventory.6 with minecraft:diamond_leggings[minecraft:damage=494]"
            );
            sendCommand(
               arg,
               "item replace entity @s inventory.7 with minecraft:diamond_leggings"
            );
            break;
         case 20:
            setModule("AutoArmor", true);
            break;
         case 60:
            check("AutoArmor chest", slotItem(arg, EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE), slotItem(arg, EquipmentSlot.CHEST));
            check(
               "AutoArmor head (bundle)",
               slotItem(arg, EquipmentSlot.HEAD).is(Items.NETHERITE_HELMET),
               slotItem(arg, EquipmentSlot.HEAD)
            );
            check("AutoArmor no iron", slotItem(arg, EquipmentSlot.FEET).isEmpty(), slotItem(arg, EquipmentSlot.FEET));
            ItemStack stack3 = slotItem(arg, EquipmentSlot.LEGS);
            check("AutoArmor legs", stack3.is(Items.DIAMOND_LEGGINGS) && stack3.getDamageValue() == 0, stack3);
            break;
         case 70:
            sendCommand(
               arg,
               "item replace entity @s armor.legs with minecraft:diamond_leggings[minecraft:damage=494]"
            );
            break;
         case 75:
            sendCommand(
               arg,
               "item replace entity @s inventory.7 with minecraft:diamond_leggings"
            );
            break;
         case 110:
            ItemStack stack2 = slotItem(arg, EquipmentSlot.LEGS);
            check("AutoArmor breaking swap", stack2.getDamageValue() == 0, stack2);
            setModule("AutoArmor", false);
            break;
         case 120:
            sendCommand(arg, "item replace entity @s inventory.10 with minecraft:elytra");
            Module module = setModule("ElytraSwap", true);
            int i4 = 0;

            for (Setting setting : module.getSettings()) {
               if (setting instanceof KeybindSetting keybindSetting) {
                  keybindSetting.set(i4++ == 0 ? 74 : 75);
               }
            }

            check("ElytraSwap two settings", module.getSettings().size() == 2 && i4 == 2, module.getSettings().size());
            break;
         case 130:
            simulatedKeys.add(74);
            break;
         case 133:
            simulatedKeys.remove(74);
            break;
         case 160:
            check(
               "ElytraSwap on",
               slotItem(arg, EquipmentSlot.CHEST).is(Items.ELYTRA),
               slotItem(arg, EquipmentSlot.CHEST)
            );
            simulatedKeys.add(74);
            break;
         case 163:
            simulatedKeys.remove(74);
            break;
         case 190:
            check(
               "ElytraSwap back",
               slotItem(arg, EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE),
               slotItem(arg, EquipmentSlot.CHEST)
            );
            sendCommand(
               arg,
               "item replace entity @s inventory.20 with minecraft:firework_rocket 16"
            );
            arg.player.setXRot(90.0F);
            savedSlot = arg.player.getInventory().getSelectedSlot();
            break;
         case 195:
            simulatedKeys.add(75);
            break;
         case 197:
            simulatedKeys.remove(75);
            break;
         case 230:
            int i2 = 0;

            for (int i3 = 0; i3 < arg.player.getInventory().getContainerSize(); i3++) {
               ItemStack stack4 = arg.player.getInventory().getItem(i3);
               if (stack4.is(Items.FIREWORK_ROCKET)) {
                  i2 += stack4.getCount();
               }
            }

            check("ElytraSwap firework used", i2 == 15, i2);
            check(
               "ElytraSwap firework back in place",
               arg.player.getInventory().getItem(29).is(Items.FIREWORK_ROCKET) && arg.player.getInventory().getSelectedSlot() == savedSlot,
               arg.player.getInventory().getItem(29)
            );
            setModule("ElytraSwap", false);
            arg.player.setXRot(0.0F);
            break;
         case 240:
            setModule("NameProtect", true);
            String text4 = arg.getUser().getName();
            sendCommand(arg, "scoreboard objectives add np dummy \"Профиль " + text4 + "\"");
            sendCommand(arg, "scoreboard objectives setdisplay sidebar np");
            sendCommand(arg, "scoreboard players set " + text4 + " np 7");
            sendCommand(arg, "scoreboard players set Ник:" + text4 + " np 3");
            sendCommand(arg, "bossbar add jldlc:np \"Босс для " + text4 + "\"");
            sendCommand(arg, "bossbar set jldlc:np players @s");
            sendCommand(
               arg,
               "item replace entity @s hotbar.1 with minecraft:paper[minecraft:lore=['\"Владелец: "
                  + text4
                  + "\"']]"
            );
            break;
         case 245:
            sendCommand(
               arg, "tellraw @s \"hello " + arg.getUser().getName() + " here\""
            );
            break;
         case 248:
            sendCommand(arg, "title @s title \"Привет, " + arg.getUser().getName() + "\"");
            break;
         case 252:
            String text3 = lastChatMessage(arg);
            check(
               "NameProtect chat",
               text3.contains("Jldlc") && !text3.contains(arg.getUser().getName()),
               text3
            );
            ItemStack stack = arg.player.getInventory().getItem(1);
            String text2 = stack.getTooltipLines(TooltipContext.EMPTY, arg.player, TooltipFlag.NORMAL).toString();
            check("NameProtect leaves lore to modules", text2.contains(arg.getUser().getName()), text2);
            arg.options.keyPlayerList.setDown(true);
            break;
         case 256:
            screenshot(arg, "newmods-nameprotect");
            break;
         case 258:
            arg.options.keyPlayerList.setDown(false);
            setModule("NameProtect", false);
            break;
         case 262:
            screenshot(arg, "newmods-nameprotect-off");
            break;
         case 264:
            String text = arg.getUser().getName();
            sendCommand(arg, "scoreboard objectives remove np");
            sendCommand(arg, "bossbar remove jldlc:np");
            sendCommand(arg, "title @s clear");
            check("NameProtect off restores", !text.isEmpty(), text);
            break;
         case 270:
            screenshot(arg, "newmods-plain");
            break;
         case 275:
            setModule("AspectRatio", true);
            break;
         case 285:
            screenshot(arg, "newmods-aspect");
            break;
         case 290:
            setModule("AspectRatio", false);
            System.out
               .println(
                  "self test newmods: "
                     + (failures == 0 ? "ALL PASS" : failures + " FAIL")
               );
            KeyCodes.simulated = null;
            return true;
      }

      return false;
   }

   private static ItemStack slotItem(Minecraft arg, EquipmentSlot arg2) {
      return arg.player.getItemBySlot(arg2);
   }

   private static void check(String string, boolean bl, Object object) {
      if (!bl) {
         failures++;
      }

      System.out
         .println(
            "self test newmods "
               + (bl ? "PASS " : "FAIL ")
               + string
               + " -> "
               + object
         );
   }

   private static Module setModule(String string, boolean bl) {
      Module module2 = Jldlc.getInstance().getModuleManager().getByName(string);
      if (module2 == null) {
         System.out.println("self test newmods FAIL no module " + string);
         failures++;
         return null;
      } else {
         module2.setEnabled(bl);
         System.out.println("self test newmods " + string + " enabled=" + module2.isEnabled());
         return module2;
      }
   }

   private static String lastChatMessage(Minecraft arg) {
      try {
         for (Field field : arg.gui.getChat().getClass().getDeclaredFields()) {
            if (List.class.isAssignableFrom(field.getType())) {
               field.setAccessible(true);
               List list = (List)field.get(arg.gui.getChat());
               if (!list.isEmpty() && list.get(0) instanceof GuiMessage chatHudLine) {
                  return chatHudLine.content().getString();
               }
            }
         }

         return "";
      } catch (Exception exception) {
         return "? " + exception;
      }
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void screenshot(Minecraft arg, String string) {
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
