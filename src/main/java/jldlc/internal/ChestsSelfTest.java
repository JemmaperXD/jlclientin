package jldlc.internal;

import com.mojang.authlib.GameProfile;
import jldlc.Jldlc;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.client.GuiMessage.Line;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public final class ChestsSelfTest {
   private static BlockPos chestPos;
   private static Entity friendBody;
   private static Entity enemyBody;
   private static String savedPreset;

   private ChestsSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      if (i == 1) {
         sendCommand(arg, "gamemode creative");
         sendCommand(arg, "time set 6000");
         sendCommand(arg, "clear @s");
         sendCommand(
            arg,
            "give @s minecraft:purple_shulker_box[minecraft:container=[{slot:0,item:{id:\"minecraft:diamond\",count:32}},{slot:4,item:{id:\"minecraft:golden_apple\",count:5}},{slot:13,item:{id:\"minecraft:netherite_sword\",count:1}},{slot:20,item:{id:\"minecraft:ender_pearl\",count:16}}]]"
         );
         setModuleEnabled(module, "ShulkerPreview", true);
      }

      if (i == 6) {
         sendCommand(arg, "gamemode survival");
      }

      if (i == 12) {
         arg.setScreen(new InventoryScreen(arg.player));
      }

      if (i == 16) {
         hoverSlot(arg, Items.PURPLE_SHULKER_BOX);
      }

      if (i == 24) {
         snapshot(arg, "chest-shulker-preview");
         arg.setScreen(null);
         sendCommand(arg, "clear @s");
         sendCommand(arg, "gamemode creative");
      }

      if (i == 30) {
         BlockPos pos = arg.player.blockPosition().offset(2, 0, 0);
         chestPos = pos;
         sendCommand(
            arg,
            "setblock "
               + pos.getX()
               + " "
               + pos.getY()
               + " "
               + pos.getZ()
               + " minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:12},{Slot:5b,id:\"minecraft:dirt\",count:40},{Slot:9b,id:\"minecraft:iron_ingot\",count:20},{Slot:20b,id:\"minecraft:golden_apple\",count:3}]}"
         );
         setModuleEnabled(module, "ChestStealer", true);
      }

      if (i == 36) {
         useItemOn(arg, chestPos);
      }

      if (i == 60) {
         System.out
            .println(
               "chest stealer: screen="
                  + (arg.screen == null ? "closed" : "open")
                  + " diamonds="
                  + countItem(arg, Items.DIAMOND)
                  + " dirt="
                  + countItem(arg, Items.DIRT)
                  + " iron="
                  + countItem(arg, Items.IRON_INGOT)
                  + " apples="
                  + countItem(arg, Items.GOLDEN_APPLE)
            );
         setModuleEnabled(module, "ChestStealer", false);
         arg.setScreen(null);
         sendCommand(arg, "clear @s");
      }

      if (i == 66) {
         BlockPos pos2 = chestPos;
         sendCommand(
            arg,
            "setblock "
               + pos2.getX()
               + " "
               + pos2.getY()
               + " "
               + pos2.getZ()
               + " minecraft:air"
         );
         sendCommand(
            arg,
            "setblock "
               + pos2.getX()
               + " "
               + pos2.getY()
               + " "
               + pos2.getZ()
               + " minecraft:chest{Items:[{Slot:0b,id:\"minecraft:dirt\",count:20},{Slot:3b,id:\"minecraft:diamond_sword\",count:1},{Slot:7b,id:\"minecraft:dirt\",count:30},{Slot:8b,id:\"minecraft:bread\",count:5},{Slot:12b,id:\"minecraft:iron_helmet\",count:1},{Slot:14b,id:\"minecraft:stone\",count:64},{Slot:19b,id:\"minecraft:diamond_pickaxe\",count:1},{Slot:25b,id:\"minecraft:bread\",count:7}]}"
         );
         setModuleEnabled(module, "ChestSorter", true);
      }

      if (i == 72) {
         useItemOn(arg, chestPos);
      }

      if (i == 80) {
         snapshot(arg, "chest-sorter-before");
         invokeModule(module.getByName("ChestSorter"), "start", arg);
      }

      if (i == 110) {
         snapshot(arg, "chest-sorter-after");
         System.out.println("chest sorter: " + describeSlots(arg));
         arg.setScreen(null);
         setModuleEnabled(module, "ChestSorter", false);
      }

      if (i == 116) {
         BlockPos pos3 = chestPos;
         sendCommand(
            arg,
            "setblock "
               + pos3.getX()
               + " "
               + pos3.getY()
               + " "
               + pos3.getZ()
               + " minecraft:air"
         );
         sendCommand(
            arg,
            "setblock "
               + pos3.getX()
               + " "
               + pos3.getY()
               + " "
               + pos3.getZ()
               + " minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:9},{Slot:4b,id:\"minecraft:dirt\",count:40},{Slot:10b,id:\"minecraft:totem_of_undying\",count:1},{Slot:16b,id:\"minecraft:cobblestone\",count:64}]}"
         );
         sendCommand(arg, "clear @s");
         setModuleEnabled(module, "ChestLooter", true);
      }

      if (i == 122) {
         useItemOn(arg, chestPos);
      }

      if (i == 128) {
         invokeModule(module.getByName("ChestLooter"), "start", arg);
      }

      if (i == 134) {
         snapshot(arg, "chest-looter-working");
      }

      if (i == 150) {
         System.out
            .println(
               "chest looter: screen="
                  + (arg.screen == null ? "closed" : "open")
                  + " diamonds="
                  + countItem(arg, Items.DIAMOND)
                  + " totems="
                  + countItem(arg, Items.TOTEM_OF_UNDYING)
                  + " dirt="
                  + countItem(arg, Items.DIRT)
                  + " cobble="
                  + countItem(arg, Items.COBBLESTONE)
            );
         arg.setScreen(null);
         lookAt(arg, Vec3.atCenterOf(chestPos));
      }

      if (i == 158) {
         snapshot(arg, "chest-looter-mark");
         setModuleEnabled(module, "ChestLooter", false);
         sendCommand(
            arg,
            "setblock "
               + chestPos.getX()
               + " "
               + chestPos.getY()
               + " "
               + chestPos.getZ()
               + " minecraft:air"
         );
         sendCommand(arg, "clear @s");
      }

      if (i == 162) {
         setModuleEnabled(module, "ChatTweaks", true);
      }

      if (i == 164) {
         ChatComponent chatHud2 = arg.gui.getChat();

         for (int i2 = 0; i2 < 150; i2++) {
            chatHud2.addMessage(Component.literal("Line " + i2));
         }

         for (int i4 = 0; i4 < 3; i4++) {
            chatHud2.addMessage(Component.literal("Спам, покупайте на сервере"));
         }

         List list = readMessages(chatHud2);
         System.out
            .println(
               "chat tweaks: kept "
                  + list.size()
                  + " messages, newest '"
                  + ((GuiMessage)list.get(0)).content().getString()
                  + "', lines "
                  + readVisibleLines(chatHud2).size()
                  + " "
                  + readVisibleLines(chatHud2).getClass().getSimpleName()
            );
         arg.setScreen(new ChatScreen("", false));
      }

      if (i == 166 || i == 169) {
         System.out
            .println(
               "chat tweaks screen at "
                  + i
                  + ": "
                  + (arg.screen == null ? "none" : arg.screen.getClass().getSimpleName())
                  + ", lines "
                  + readVisibleLines(arg.gui.getChat()).size()
            );
      }

      if (i == 170) {
         snapshot(arg, "chat-tweaks");
         Module module2 = module.getByName("ChatTweaks");
         Method method = module2.getClass().getDeclaredMethod("messageAt", double.class, double.class);
         method.setAccessible(true);
         double d = (Double)arg.options.chatScale().get();
         int i3 = (int)Math.floor((arg.getWindow().getGuiScaledHeight() - 40) / d);
         Object obj = method.invoke(null, 20.0, (i3 - 4) * d);
         System.out.println("chat tweaks copy: '" + obj + "'");
         arg.setScreen(null);
         ChatComponent chatHud = arg.gui.getChat();
         chatHud.clearMessages(true);
         chatHud.rescaleChat();
         System.out.println("chat tweaks after clear: " + readMessages(chatHud).size() + " messages");
         setModuleEnabled(module, "ChatTweaks", false);
      }

      if (i == 176) {
         setLook(arg, 0.0F, 0.0F);
         friendBody = spawnPlayer(arg, "Kolya", 1.8);
         enemyBody = spawnPlayer(arg, "Enemy", 2.9);
         FriendList.add("Kolya");
      }

      if (i == 180) {
         arg.gameRenderer.pick(1.0F);
         Entity entity = arg.hitResult instanceof EntityHitResult entityHitResult ? entityHitResult.getEntity() : null;
         Module module3 = module.getByName("TriggerBot");
         Object obj2 = invokeModule(module3, "findTarget", arg);
         System.out
            .println(
               "through friends: crosshair on "
                  + describeEntity(entity)
                  + ", target "
                  + describeEntity((Entity)obj2)
                  + " (expected Enemy)"
            );
         FriendList.remove("Kolya");
         arg.level.removeEntity(friendBody.getId(), RemovalReason.DISCARDED);
         arg.level.removeEntity(enemyBody.getId(), RemovalReason.DISCARDED);
      }

      if (i == 184) {
         savedPreset = ThemeManager.PRESET.get();
         ThemeManager.PRESET.set("Cyberpunk");
         openGuiTab(arg, "Theme");
      }

      if (i == 204) {
         snapshot(arg, "theme-cyberpunk");
         ThemeManager.PRESET.set("Emerald");
      }

      if (i == 220) {
         snapshot(arg, "theme-emerald");
         ThemeManager.PRESET.set("White");
      }

      if (i == 236) {
         snapshot(arg, "theme-white");
         ThemeManager.PRESET.set(savedPreset);
         arg.setScreen(null);
      }

      if (i >= 240) {
         MenuSettingsStore.save();
         return true;
      } else {
         return false;
      }
   }

   private static void useItemOn(Minecraft arg, BlockPos arg2) {
      arg.gameMode.useItemOn(arg.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(arg2), Direction.UP, arg2, false));
   }

   private static void hoverSlot(Minecraft arg, Item arg2) {
      if (arg.screen instanceof AbstractContainerScreen handledScreen) {
         for (Slot slot : handledScreen.getMenu().slots) {
            if (slot.getItem().is(arg2)) {
               double d = arg.getWindow().getGuiScale();
               double d2 = (handledScreen.width - 176) / 2.0 + slot.x + 8.0;
               double d3 = (handledScreen.height - 166) / 2.0 + slot.y + 8.0;
               long l = arg.getWindow().handle();
               GLFWCursorPosCallback gLFWCursorPosCallback = GLFW.glfwSetCursorPosCallback(l, null);
               GLFW.glfwSetCursorPosCallback(l, gLFWCursorPosCallback);
               GLFW.glfwSetCursorPos(l, d2 * d, d3 * d);
               if (gLFWCursorPosCallback != null) {
                  gLFWCursorPosCallback.invoke(l, d2 * d, d3 * d);
               }

               return;
            }
         }

         System.out.println("chest test: no " + arg2 + " to hover");
      }
   }

   private static int countItem(Minecraft arg, Item arg2) {
      int i = 0;

      for (int i2 = 0; i2 < arg.player.getInventory().getContainerSize(); i2++) {
         ItemStack stack = arg.player.getInventory().getItem(i2);
         if (stack.is(arg2)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private static String describeSlots(Minecraft arg) {
      if (arg.screen instanceof AbstractContainerScreen handledScreen) {
         StringBuilder stringBuilder = new StringBuilder();

         for (Slot slot : handledScreen.getMenu().slots) {
            if (slot.container != arg.player.getInventory()) {
               stringBuilder.append(
                     slot.hasItem()
                        ? BuiltInRegistries.ITEM.getKey(slot.getItem().getItem()).getPath()
                           + "x"
                           + slot.getItem().getCount()
                        : "-"
                  )
                  .append(' ');
            }
         }

         return stringBuilder.toString().trim();
      } else {
         return "no chest";
      }
   }

   private static List<GuiMessage> readMessages(ChatComponent arg) throws Exception {
      for (Field field : ChatComponent.class.getDeclaredFields()) {
         if (field.getGenericType() instanceof ParameterizedType parameterizedType && parameterizedType.getActualTypeArguments()[0] == GuiMessage.class) {
            field.setAccessible(true);
            return (List<GuiMessage>)field.get(arg);
         }
      }

      throw new IllegalStateException("no chat messages list");
   }

   private static List<?> readVisibleLines(ChatComponent arg) throws Exception {
      for (Field field : ChatComponent.class.getDeclaredFields()) {
         if (field.getGenericType() instanceof ParameterizedType parameterizedType && parameterizedType.getActualTypeArguments()[0] == Line.class) {
            field.setAccessible(true);
            return (List<?>)field.get(arg);
         }
      }

      throw new IllegalStateException("no chat lines list");
   }

   private static Object invokeModule(Object object, String string, Minecraft arg) throws Exception {
      Method method = object.getClass().getDeclaredMethod(string, Minecraft.class);
      method.setAccessible(true);
      return method.invoke(object, arg);
   }

   private static Entity spawnPlayer(Minecraft arg, String string, double d) {
      RemotePlayer otherClientPlayer = new RemotePlayer(arg.level, new GameProfile(UUID.randomUUID(), string));
      Vec3 vec = arg.player.position().add(0.0, 0.0, d);
      otherClientPlayer.snapTo(vec.x, arg.player.getY(), vec.z, 180.0F, 0.0F);
      otherClientPlayer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
      arg.level.addEntity(otherClientPlayer);
      return otherClientPlayer;
   }

   private static String describeEntity(Entity arg) {
      return arg == null ? "nothing" : arg.getName().getString();
   }

   private static void setModuleEnabled(ModuleManager moduleManager, String string, boolean bl) {
      moduleManager.getByName(string).setEnabled(bl);
   }

   private static Setting findSetting(Module module, String string) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            return setting;
         }
      }

      throw new IllegalStateException(module.getName() + " has no " + string);
   }

   private static void setLook(Minecraft arg, float f, float g) {
      arg.player.setYRot(f);
      arg.player.setXRot(g);
      arg.player.yRotO = f;
      arg.player.xRotO = g;
   }

   private static void lookAt(Minecraft arg, Vec3 arg2) {
      Vec3 vec = arg2.subtract(arg.player.getEyePosition());
      setLook(
         arg,
         (float)Math.toDegrees(Math.atan2(-vec.x, vec.z)),
         (float)(-Math.toDegrees(Math.atan2(vec.y, Math.hypot(vec.x, vec.z))))
      );
   }

   private static void openGuiTab(Minecraft arg, String string) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, string);

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field2 = ClickGuiScreen.class.getDeclaredField(text);
         field2.setAccessible(true);
         field2.setFloat(null, Float.NaN);
      }

      arg.setScreen(new ClickGuiScreen());
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out.println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
