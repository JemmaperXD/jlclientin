package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.combat.AutoTotem;
import jldlc.modules.player.AutoTool;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.entity.player.Input;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;

public final class InventorySwapSelfTest {
   private static final Set<Integer> simulatedKeys = ConcurrentHashMap.newKeySet();
   private static final AtomicInteger clicks = new AtomicInteger();
   private static final AtomicInteger violations = new AtomicInteger();
   private static final StringBuffer trail = new StringBuffer();
   private static volatile boolean moving;
   private static volatile boolean sneaking;
   private static volatile boolean sprinting;
   private static volatile boolean recording;
   private static volatile int tick;
   private static boolean recorderInstalled;
   private static int failures;
   private static boolean attacking;
   private static BlockPos targetPos;
   private static int breakTick;
   private static int startTick;

   private InventorySwapSelfTest() {
   }

   static boolean totem(Minecraft arg, int i) throws Exception {
      LocalPlayer player = arg.player;
      tick = i;
      switch (i) {
         case 1:
            KeyCodes.simulated = simulatedKeys::contains;
            setModule(arg, "AutoSprint", false);
            Module module = setModule(arg, "AutoTotem", true);

            for (Setting setting : module.getSettings()) {
               if (setting instanceof NumberSetting numberSetting && numberSetting.getName().equals("Порог здоровья")) {
                  numberSetting.set(12.0);
               }
            }

            sendCommand(arg, "gamemode survival");
            sendCommand(arg, "effect give @s saturation 600 4 true");
         case 2:
         case 3:
         case 4:
         case 6:
         case 7:
         case 8:
         case 9:
         case 11:
         case 12:
         case 13:
         case 14:
         case 15:
         case 16:
         case 17:
         case 18:
         case 19:
         case 21:
         case 22:
         case 23:
         case 24:
         case 25:
         case 26:
         case 27:
         case 28:
         case 29:
         case 30:
         case 31:
         case 32:
         case 33:
         case 34:
         case 42:
         case 43:
         case 44:
         case 45:
         case 46:
         case 47:
         case 48:
         case 49:
         case 51:
         case 52:
         case 53:
         case 54:
         case 60:
         case 61:
         case 62:
         case 63:
         case 64:
         case 65:
         case 66:
         case 67:
         case 68:
         case 69:
         case 71:
         case 72:
         case 73:
         case 74:
         case 76:
         case 77:
         case 78:
         case 79:
         case 80:
         case 81:
         case 82:
         case 83:
         case 84:
         case 85:
         case 86:
         case 87:
         case 88:
         case 89:
         case 96:
         case 97:
         case 98:
         case 99:
         case 100:
         case 101:
         case 102:
         case 103:
         case 104:
         case 106:
         case 107:
         case 108:
         case 109:
         case 111:
         case 112:
         case 113:
         case 114:
         case 115:
         case 116:
         case 117:
         case 118:
         case 119:
         case 120:
         case 121:
         case 122:
         case 123:
         case 124:
         case 126:
         case 127:
         case 128:
         case 129:
         case 131:
         case 132:
         case 133:
         case 134:
         case 135:
         case 136:
         case 137:
         case 138:
         case 139:
         case 145:
         case 146:
         case 147:
         case 148:
         case 149:
         case 150:
         case 151:
         case 152:
         case 153:
         case 154:
         case 156:
         case 157:
         case 158:
         case 159:
         default:
            break;
         case 5:
            installRecorder(arg);
            break;
         case 10:
            sendCommand(arg, "clear @s");
            sendCommand(arg, "item replace entity @s weapon.offhand with minecraft:shield");
            sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
            sendCommand(
               arg,
               "item replace entity @s inventory.5 with minecraft:totem_of_undying[minecraft:enchantment_glint_override=true]"
            );
            sendCommand(
               arg,
               "item replace entity @s inventory.6 with minecraft:totem_of_undying"
            );
            sendCommand(arg, "item replace entity @s inventory.7 with minecraft:totem_of_undying");
            player.getInventory().setSelectedSlot(0);
            setHealth(arg, 20.0F);
            break;
         case 20:
            setMoving(arg, true, true);
            break;
         case 35:
            resetRecorder();
            setHealth(arg, 5.0F);
            break;
         case 36:
         case 37:
         case 38:
         case 39:
         case 40:
         case 41:
            trace(arg, "A", i);
            break;
         case 50:
            check("A", serverOffhand(arg).is(Items.TOTEM_OF_UNDYING) && !serverOffhand(arg).hasFoil(), "offhand=" + describeItem(serverOffhand(arg)));
            check("A", serverItem(arg, 15).is(Items.SHIELD), "slot15=" + describeItem(serverItem(arg, 15)));
            finish("A");
            break;
         case 55:
            resetRecorder();
            setHealth(arg, 20.0F);
            break;
         case 56:
         case 57:
         case 58:
         case 59:
            trace(arg, "B", i);
            break;
         case 70:
            check("B", serverOffhand(arg).is(Items.SHIELD), "offhand=" + describeItem(serverOffhand(arg)));
            check("B", serverItem(arg, 15).is(Items.TOTEM_OF_UNDYING), "slot15=" + describeItem(serverItem(arg, 15)));
            finish("B");
            break;
         case 75:
            resetRecorder();
            setHealth(arg, 5.0F);
            break;
         case 90:
            sendCommand(arg, "damage @s 40 minecraft:generic");
            break;
         case 91:
         case 92:
         case 93:
         case 94:
         case 95:
            trace(arg, "C", i);
            break;
         case 105:
            check("C", arg.player.isAlive() && serverPlayer(arg).isAlive(), "dead");
            check("C", serverOffhand(arg).is(Items.TOTEM_OF_UNDYING), "offhand=" + describeItem(serverOffhand(arg)));
            check("C", serverItem(arg, 16).isEmpty(), "slot16=" + describeItem(serverItem(arg, 16)));
            check(
               "C",
               serverItem(arg, 15).is(Items.SHIELD),
               "slot15=" + describeItem(serverItem(arg, 15))
            );
            finish("C");
            break;
         case 110:
            resetRecorder();
            sendCommand(arg, "effect clear @s minecraft:absorption");
            sendCommand(arg, "effect clear @s minecraft:regeneration");
            setHealth(arg, 20.0F);
            break;
         case 125:
            check("D", serverOffhand(arg).is(Items.SHIELD), "offhand=" + describeItem(serverOffhand(arg)));
            check(
               "D",
               serverItem(arg, 15).is(Items.TOTEM_OF_UNDYING),
               "slot15=" + describeItem(serverItem(arg, 15))
            );
            finish("D");
            break;
         case 130:
            setMoving(arg, false, false);
            setSneak(arg, true);
            break;
         case 140:
            resetRecorder();
            setHealth(arg, 5.0F);
            break;
         case 141:
         case 142:
         case 143:
         case 144:
            trace(arg, "E", i);
            break;
         case 155:
            check("E", serverOffhand(arg).is(Items.TOTEM_OF_UNDYING), "offhand=" + describeItem(serverOffhand(arg)));
            check("E", arg.options.keyShift.isDown(), "sneak not restored");
            finish("E");
            setSneak(arg, false);
            break;
         case 160:
            KeyCodes.simulated = null;
            simulatedKeys.clear();
            System.out
               .println(
                  "totem test "
                     + (failures == 0 ? "PASS" : "FAIL (" + failures + ")")
               );
            return true;
      }

      if (i > 20 && i < 130) {
         arg.options.keyUp.setDown(true);
      }

      return false;
   }

   static boolean tool(Minecraft arg, int i) throws Exception {
      LocalPlayer player = arg.player;
      tick = i;
      lockCursor(arg);
      switch (i) {
         case 1:
            KeyCodes.simulated = simulatedKeys::contains;
            setModule(arg, "AutoSprint", false);
            setModule(arg, "TriggerBot", false);
            setModule(arg, "AutoTool", true);
            sendCommand(arg, "gamemode survival");
            sendCommand(arg, "effect give @s saturation 600 4 true");
            sendCommand(arg, "effect give @s resistance 600 4 true");
         case 2:
         case 3:
         case 4:
         case 6:
         case 7:
         case 8:
         case 9:
         case 11:
         case 12:
         case 13:
         case 14:
         case 16:
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 22:
         case 23:
         case 24:
         case 30:
         case 31:
         case 32:
         case 33:
         case 34:
         case 35:
         case 36:
         case 37:
         case 38:
         case 39:
         case 40:
         case 41:
         case 42:
         case 43:
         case 44:
         case 45:
         case 46:
         case 47:
         case 48:
         case 49:
         case 51:
         case 52:
         case 53:
         case 54:
         case 55:
         case 56:
         case 57:
         case 58:
         case 59:
         case 60:
         case 61:
         case 62:
         case 63:
         case 64:
         case 65:
         case 66:
         case 67:
         case 68:
         case 69:
         case 71:
         case 72:
         case 73:
         case 74:
         case 76:
         case 77:
         case 78:
         case 79:
         case 81:
         case 82:
         case 83:
         case 84:
         case 85:
         case 86:
         case 87:
         case 88:
         case 89:
         case 101:
         case 102:
         case 103:
         case 104:
         case 105:
         case 106:
         case 107:
         case 108:
         case 109:
         case 111:
         case 112:
         case 113:
         case 114:
         case 115:
         case 116:
         case 117:
         case 118:
         case 119:
         case 120:
         case 121:
         case 122:
         case 123:
         case 124:
         case 125:
         case 126:
         case 127:
         case 128:
         case 129:
         case 132:
         case 133:
         case 134:
         case 136:
         case 137:
         case 138:
         case 139:
         case 140:
         case 141:
         case 142:
         case 143:
         case 144:
         case 148:
         case 149:
         case 150:
         case 151:
         case 152:
         case 153:
         case 154:
         case 155:
         case 156:
         case 157:
         case 158:
         case 159:
         case 160:
         case 161:
         case 162:
         case 163:
         case 164:
         case 165:
         case 166:
         case 167:
         case 168:
         case 169:
         case 171:
         case 172:
         case 173:
         case 174:
         case 175:
         case 176:
         case 177:
         case 178:
         case 179:
         case 180:
         case 181:
         case 182:
         case 183:
         case 184:
         case 186:
         case 187:
         case 189:
         case 191:
         case 192:
         case 193:
         case 194:
         case 200:
         case 201:
         case 202:
         case 203:
         case 204:
         case 205:
         case 206:
         case 207:
         case 208:
         case 209:
         case 210:
         case 211:
         case 212:
         case 213:
         case 214:
         case 217:
         case 219:
         case 225:
         case 226:
         case 227:
         case 228:
         case 229:
         case 230:
         case 231:
         case 233:
         case 234:
         case 235:
         case 236:
         case 237:
         case 238:
         case 239:
         default:
            break;
         case 5:
            installRecorder(arg);
            break;
         case 10:
            sendCommand(arg, "clear @s");
            sendCommand(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
            sendCommand(arg, "item replace entity @s hotbar.4 with minecraft:diamond_axe");
            sendCommand(
               arg,
               "item replace entity @s inventory.1 with minecraft:diamond_pickaxe"
            );
            sendCommand(
               arg,
               "item replace entity @s inventory.2 with minecraft:diamond_shovel"
            );
            player.getInventory().setSelectedSlot(0);
            BlockPos pos2 = player.blockPosition();
            sendCommand(
               arg,
               "tp @s "
                  + (pos2.getX() + 0.5)
                  + " "
                  + pos2.getY()
                  + " "
                  + (pos2.getZ() + 0.5)
                  + " 0 0"
            );
            targetPos = pos2.offset(0, 1, 2);
            sendCommand(
               arg,
               "fill "
                  + (targetPos.getX() - 1)
                  + " "
                  + (targetPos.getY() - 1)
                  + " "
                  + targetPos.getZ()
                  + " "
                  + (targetPos.getX() + 1)
                  + " "
                  + (targetPos.getY() + 2)
                  + " "
                  + (targetPos.getZ() + 1)
                  + " minecraft:air"
            );
            break;
         case 15:
            setTargetBlock(arg, "minecraft:stone");
            break;
         case 25:
            resetRecorder();
            resetLook(player);
            setAttacking(arg, true, i);
            break;
         case 26:
         case 27:
         case 28:
         case 29:
            trace(arg, "A", i);
            break;
         case 50:
            check("A", breakTick > 0 && breakTick - startTick <= 12, "stone broke after " + (breakTick - startTick));
            setAttacking(arg, false, i);
            break;
         case 70:
            check(
               "A",
               serverMainHand(arg).is(Items.DIAMOND_SWORD) && serverSlot(arg) == 0,
               "hand=" + describeItem(serverMainHand(arg)) + " slot=" + serverSlot(arg)
            );
            check("A", serverItem(arg, 10).is(Items.DIAMOND_PICKAXE), "slot10=" + describeItem(serverItem(arg, 10)));
            check("A", !AutoTool.busy(), "still busy");
            finish("A");
            break;
         case 75:
            setTargetBlock(arg, "minecraft:dirt");
            break;
         case 80:
            setMoving(arg, true, true);
            break;
         case 90:
            resetRecorder();
            resetLook(player);
            setAttacking(arg, true, i);
            break;
         case 91:
         case 92:
         case 93:
         case 94:
         case 95:
         case 96:
         case 97:
         case 98:
         case 99:
         case 100:
            trace(arg, "B", i);
            break;
         case 110:
            check("B", breakTick > 0 && breakTick - startTick <= 12, "dirt broke after " + (breakTick - startTick));
            setAttacking(arg, false, i);
            setMoving(arg, false, false);
            break;
         case 130:
            check(
               "B",
               serverMainHand(arg).is(Items.DIAMOND_SWORD) && serverSlot(arg) == 0,
               "hand=" + describeItem(serverMainHand(arg)) + " slot=" + serverSlot(arg)
            );
            check("B", serverItem(arg, 11).is(Items.DIAMOND_SHOVEL), "slot11=" + describeItem(serverItem(arg, 11)));
            finish("B");
            break;
         case 131:
            BlockPos pos = targetPos.offset(0, -1, -2);
            sendCommand(
               arg,
               "tp @s "
                  + (pos.getX() + 0.5)
                  + " "
                  + pos.getY()
                  + " "
                  + (pos.getZ() + 0.5)
                  + " 0 0"
            );
            break;
         case 135:
            setTargetBlock(arg, "minecraft:oak_log");
            break;
         case 145:
            resetRecorder();
            resetLook(player);
            setAttacking(arg, true, i);
            break;
         case 146:
         case 147:
            trace(arg, "C", i);
            break;
         case 170:
            check("C", breakTick > 0 && breakTick - startTick <= 20, "log broke after " + (breakTick - startTick));
            setAttacking(arg, false, i);
            break;
         case 185:
            check(
               "C",
               serverSlot(arg) == 0 && serverMainHand(arg).is(Items.DIAMOND_SWORD),
               "hand=" + describeItem(serverMainHand(arg)) + " slot=" + serverSlot(arg)
            );
            report("C", false);
            break;
         case 188:
            setSneak(arg, true);
            break;
         case 190:
            setTargetBlock(arg, "minecraft:stone");
            break;
         case 195:
            resetRecorder();
            resetLook(player);
            setAttacking(arg, true, i);
            break;
         case 196:
         case 197:
         case 198:
         case 199:
            trace(arg, "D", i);
            break;
         case 215:
            check("D", breakTick > 0 && breakTick - startTick <= 14, "stone broke after " + (breakTick - startTick));
            setAttacking(arg, false, i);
            break;
         case 216:
         case 218:
         case 220:
         case 221:
         case 222:
         case 223:
         case 224:
            trace(arg, "D", i);
            break;
         case 232:
            check(
               "D",
               serverMainHand(arg).is(Items.DIAMOND_SWORD) && serverItem(arg, 10).is(Items.DIAMOND_PICKAXE),
               "hand=" + describeItem(serverMainHand(arg)) + " slot10=" + describeItem(serverItem(arg, 10))
            );
            check("D", arg.options.keyShift.isDown(), "sneak not restored");
            finish("D");
            setSneak(arg, false);
            break;
         case 240:
            KeyCodes.simulated = null;
            simulatedKeys.clear();
            attacking = false;
            System.out
               .println(
                  "tool test "
                     + (failures == 0 ? "PASS" : "FAIL (" + failures + ")")
               );
            return true;
      }

      if (i > 12) {
         resetLook(player);
      }

      if (attacking) {
         arg.options.keyAttack.setDown(true);
         if (breakTick == 0 && targetPos != null && arg.getSingleplayerServer().overworld().getBlockState(targetPos).isAir()) {
            breakTick = i;
         }
      }

      if (simulatedKeys.contains(87)) {
         arg.options.keyUp.setDown(true);
      }

      return false;
   }

   private static void setTargetBlock(Minecraft arg, String string) {
      sendCommand(
         arg,
         "setblock "
            + targetPos.getX()
            + " "
            + targetPos.getY()
            + " "
            + targetPos.getZ()
            + " "
            + string
      );
   }

   private static void setAttacking(Minecraft arg, boolean bl, int i) {
      attacking = bl;
      KeyMapping keyBinding = arg.options.keyAttack;
      if (bl) {
         startTick = i;
         breakTick = 0;
         KeyMapping.click(KeyBindingHelper.getBoundKeyOf(keyBinding));
         keyBinding.setDown(true);
      } else {
         keyBinding.setDown(false);
      }
   }

   private static void resetLook(LocalPlayer arg) {
      arg.setYRot(0.0F);
      arg.setXRot(0.0F);
   }

   private static void setMoving(Minecraft arg, boolean bl, boolean bl2) {
      if (bl) {
         simulatedKeys.add(87);
         arg.options.keyUp.setDown(true);
         if (bl2) {
            simulatedKeys.add(341);
            arg.options.keySprint.setDown(true);
         }
      } else {
         simulatedKeys.remove(87);
         simulatedKeys.remove(341);
         arg.options.keyUp.setDown(false);
         arg.options.keySprint.setDown(false);
      }
   }

   private static void setSneak(Minecraft arg, boolean bl) {
      if (bl) {
         simulatedKeys.add(340);
      } else {
         simulatedKeys.remove(340);
      }

      arg.options.keyShift.setDown(bl);
   }

   private static void lockCursor(Minecraft arg) throws Exception {
      for (Field field : MouseHandler.class.getDeclaredFields()) {
         if (field.getName().equals("cursorLocked")) {
            field.setAccessible(true);
            field.setBoolean(arg.mouseHandler, true);
         }
      }
   }

   private static Module setModule(Minecraft arg, String string, boolean bl) {
      Module module = Jldlc.getInstance().getModuleManager().getByName(string);
      if (module != null) {
         module.setEnabled(bl);
      }

      return module;
   }

   private static void setHealth(Minecraft arg, float f) {
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      ServerPlayer player = serverPlayer(arg);
      integratedServer.execute(() -> player.setHealth(f));
   }

   private static ServerPlayer serverPlayer(Minecraft arg) {
      return arg.getSingleplayerServer().getPlayerList().getPlayer(arg.player.getUUID());
   }

   private static ItemStack serverOffhand(Minecraft arg) {
      return serverPlayer(arg).getOffhandItem();
   }

   private static ItemStack serverItem(Minecraft arg, int i) {
      return serverPlayer(arg).getInventory().getItem(i);
   }

   private static ItemStack serverMainHand(Minecraft arg) {
      return serverPlayer(arg).getMainHandItem();
   }

   private static int serverSlot(Minecraft arg) {
      return serverPlayer(arg).getInventory().getSelectedSlot();
   }

   private static String describeItem(ItemStack arg) {
      Item item = arg.getItem();
      return arg.isEmpty() ? "empty" : item + (arg.hasFoil() ? "*" : "");
   }

   private static void trace(Minecraft arg, String string, int i) {
      LocalPlayer player = arg.player;
      System.out
         .println(
            "swap "
               + string
               + " t"
               + i
               + ": hp="
               + player.getHealth()
               + " off="
               + describeItem(player.getOffhandItem())
               + " hand="
               + describeItem(player.getMainHandItem())
               + " totemBusy="
               + AutoTotem.busy()
               + " toolBusy="
               + AutoTool.busy()
               + " idle="
               + InputHold.serverIdle(player)
               + " fwd="
               + arg.options.keyUp.isDown()
               + " atk="
               + arg.options.keyAttack.isDown()
               + " breaking="
               + arg.gameMode.isDestroying()
               + " aim="
               + (arg.hitResult == null ? "null" : arg.hitResult.getType())
               + " z="
               + String.format("%.2f", player.getZ())
               + " cd="
               + debugField(arg, "attackCooldown")
               + " locked="
               + arg.mouseHandler.isMouseGrabbed()
         );
   }

   private static String debugField(Object object, String string) {
      try {
         Field field = object.getClass().getDeclaredField(string);
         field.setAccessible(true);
         return String.valueOf(field.get(object));
      } catch (ReflectiveOperationException reflectiveOperationException) {
         return "?";
      }
   }

   private static void check(String string, boolean bl, String string2) {
      if (!bl) {
         failures++;
         System.out.println("swap " + string + " FAIL " + string2);
      }
   }

   private static void finish(String string) {
      report(string, true);
   }

   private static void report(String string, boolean bl) {
      recording = false;
      System.out
         .println(
            "swap "
               + string
               + ": clicks="
               + clicks.get()
               + " violations="
               + violations.get()
               + " trail="
               + trail
         );
      if (bl == (clicks.get() == 0)) {
         failures++;
         System.out
            .println(
               "swap "
                  + string
                  + " FAIL clicks="
                  + clicks.get()
                  + " expected "
                  + (bl ? ">0" : "0")
            );
      }

      if (violations.get() != 0) {
         failures++;
         System.out.println("swap " + string + " FAIL MultiActions would flag");
      }
   }

   private static void resetRecorder() {
      clicks.set(0);
      violations.set(0);
      trail.setLength(0);
      recording = true;
   }

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void installRecorder(Minecraft arg) throws Exception {
      if (!recorderInstalled) {
         ServerPlayer player = serverPlayer(arg);
         Connection Connection = null;

         for (Field field : ServerCommonPacketListenerImpl.class.getDeclaredFields()) {
            if (field.getType() == Connection.class) {
               field.setAccessible(true);
               Connection = (Connection)field.get(player.connection);
            }
         }

         Channel channel = null;

         for (Field field2 : Connection.class.getDeclaredFields()) {
            if (Channel.class.isAssignableFrom(field2.getType())) {
               field2.setAccessible(true);
               channel = (Channel)field2.get(Connection);
            }
         }

         channel.pipeline()
            .addBefore(
               "packet_handler",
               "jldlc_swap_recorder",
               new ChannelInboundHandlerAdapter() {
                  public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
                     InventorySwapSelfTest.onServerPacket(object);
                     super.channelRead(channelHandlerContext, object);
                  }
               }
            );
         recorderInstalled = true;
      }
   }

   public static void onServerPacket(Object object) {
      if (object instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
         Input playerInput = playerInputC2SPacket.input();
         boolean flag = playerInput.forward() || playerInput.backward() || playerInput.left() || playerInput.right() || playerInput.jump();
         if (recording && (flag != moving || playerInput.shift() != sneaking)) {
            logEvent(!flag && !playerInput.shift() ? "idle" : "input");
         }

         moving = flag;
         sneaking = playerInput.shift();
      } else if (object instanceof ServerboundPlayerCommandPacket CommandC2SPacket) {
         if (CommandC2SPacket.getAction() == net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_SPRINTING) {
            sprinting = true;
            logEvent("sprint");
         } else if (CommandC2SPacket.getAction() == net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING) {
            sprinting = false;
            logEvent("stopSprint");
         }
      } else if (object instanceof ServerboundPlayerActionPacket playerActionC2SPacket) {
         Action obj = playerActionC2SPacket.getAction();
         if (obj == Action.START_DESTROY_BLOCK || obj == Action.ABORT_DESTROY_BLOCK || obj == Action.STOP_DESTROY_BLOCK) {
            logEvent(obj.name());
         }
      } else if (object instanceof ServerboundSetCarriedItemPacket updateSelectedSlotC2SPacket) {
         logEvent("select" + updateSelectedSlotC2SPacket.getSlot());
      } else if (object instanceof ServerboundContainerClickPacket || object instanceof ServerboundContainerClosePacket) {
         boolean flag2 = object instanceof ServerboundContainerClickPacket;
         if (flag2) {
            clicks.incrementAndGet();
         }

         logEvent(flag2 ? "CLICK" : "CLOSE");
         if (moving || sneaking || sprinting) {
            violations.incrementAndGet();
            logEvent(
               "!VIOLATION(moving="
                  + moving
                  + ",sneak="
                  + sneaking
                  + ",sprint="
                  + sprinting
                  + ")"
            );
         }
      }
   }

   private static void logEvent(String string) {
      if (recording && trail.length() < 600) {
         trail.append(' ').append(tick).append(':').append(string);
      }
   }
}
