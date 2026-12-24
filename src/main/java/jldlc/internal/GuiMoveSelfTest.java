package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.player.Input;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;

public final class GuiMoveSelfTest {
   private static final int fym = 170;
   private static final Set<Integer> simulatedKeys = ConcurrentHashMap.newKeySet();
   private static final AtomicInteger clicksSeen = new AtomicInteger();
   private static final AtomicInteger closesSeen = new AtomicInteger();
   private static final AtomicInteger violations = new AtomicInteger();
   private static final StringBuffer violationLog = new StringBuffer();
   private static volatile boolean moving;
   private static volatile boolean sneaking;
   private static volatile boolean sprinting;
   private static int clicksMade;
   private static int guiTicks;
   private static int sprintTicks;
   private static int idleTicks;
   private static double distanceSum;
   private static Vec3 lastPos;
   private static int failures;
   private static boolean recorderInstalled;

   private GuiMoveSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      if (i == 1) {
         KeyCodes.simulated = simulatedKeys::contains;
         Module module = Jldlc.getInstance().getModuleManager().getByName("GuiMove");
         module.setEnabled(true);
         Module module2 = Jldlc.getInstance().getModuleManager().getByName("AutoSprint");
         if (module2 != null) {
            module2.setEnabled(false);
         }

         arg.getConnection().sendCommand("gamemode survival");
         arg.getConnection().sendCommand("effect give @s resistance 600 4 true");
         arg.getConnection().sendCommand("effect give @s saturation 600 4 true");
      }

      if (i == 5) {
         installRecorder(arg);
      }

      if (i < 10) {
         return false;
      } else {
         int i3 = i - 10;
         int i4 = i3 / 170;
         int i2 = i3 % 170;
         if (i4 >= 2) {
            KeyCodes.simulated = null;
            System.out
               .println(
                  "guimove test "
                     + (failures == 0 ? "PASS" : "FAIL (" + failures + ")")
               );
            return true;
         } else {
            runPhase(arg, i4 == 0, i2);
            return false;
         }
      }
   }

   private static void runPhase(Minecraft arg, boolean bl, int i) {
      LocalPlayer player = arg.player;
      String text = bl ? "A(gate on)" : "B(gate off)";
      switch (i) {
         case 0:
            setAntiMultiActions(bl);
            arg.getConnection().sendCommand("clear @s");
            arg.getConnection().sendCommand("item replace entity @s hotbar.0 with minecraft:stone 64");
            arg.getConnection().sendCommand("item replace entity @s hotbar.1 with minecraft:dirt 64");
            arg.getConnection()
               .sendCommand("item replace entity @s hotbar.2 with minecraft:oak_log 64");
            arg.getConnection().sendCommand("item replace entity @s hotbar.3 with minecraft:cobblestone 64");
            player.setYRot(player.tickCount * 37.0F % 360.0F);
            break;
         case 5:
            simulatedKeys.add(87);
            simulatedKeys.add(341);
            arg.options.keyUp.setDown(true);
            arg.options.keySprint.setDown(true);
            break;
         case 20:
            clicksSeen.set(0);
            closesSeen.set(0);
            violations.set(0);
            violationLog.setLength(0);
            clicksMade = 0;
            guiTicks = 0;
            sprintTicks = 0;
            idleTicks = 0;
            distanceSum = 0.0;
            lastPos = player.position();
            System.out
               .println(
                  "guimove "
                     + text
                     + " before open: sprinting="
                     + player.isSprinting()
                     + " serverSprint="
                     + ForwardKeyHold.serverSprinting(player)
               );
            arg.setScreen(new InventoryScreen(player));
            break;
         case 30:
            inventoryClick(arg, 36, 0, ClickType.PICKUP);
            break;
         case 38:
            inventoryClick(arg, 10, 0, ClickType.PICKUP);
            break;
         case 46:
            inventoryClick(arg, 37, 0, ClickType.PICKUP);
            break;
         case 54:
            inventoryClick(arg, 11, 0, ClickType.PICKUP);
            break;
         case 62:
            inventoryClick(arg, 38, 0, ClickType.PICKUP);
            inventoryClick(arg, 12, 0, ClickType.PICKUP);
            inventoryClick(arg, 12, 0, ClickType.PICKUP);
            inventoryClick(arg, 13, 0, ClickType.PICKUP);
            break;
         case 70:
            simulatedKeys.add(340);
            break;
         case 74:
            inventoryClick(arg, 39, 0, ClickType.QUICK_MOVE);
            break;
         case 75:
            inventoryClick(arg, 10, 0, ClickType.QUICK_MOVE);
            break;
         case 80:
            simulatedKeys.remove(340);
            break;
         case 86:
         case 87:
         case 88:
         case 89:
            inventoryClick(arg, 11 + (i - 86) % 2, 0, ClickType.PICKUP);
            break;
         case 100:
            simulatedKeys.add(32);
            break;
         case 104:
            inventoryClick(arg, 13, 1, ClickType.PICKUP);
            break;
         case 106:
            inventoryClick(arg, 14, 0, ClickType.PICKUP);
            break;
         case 110:
            simulatedKeys.remove(32);
            break;
         case 120:
            if (!player.containerMenu.getCarried().isEmpty()) {
               inventoryClick(arg, 15, 0, ClickType.PICKUP);
            }
            break;
         case 125:
            player.closeContainer();
            break;
         case 145:
            simulatedKeys.clear();
            arg.options.keyUp.setDown(false);
            arg.options.keySprint.setDown(false);
            break;
         case 160:
            report(text, bl, player);
      }

      if (i > 20 && i <= 125 && arg.screen instanceof InventoryScreen) {
         guiTicks++;
         Vec3 vec = player.position();
         distanceSum = distanceSum + Math.hypot(vec.x - lastPos.x, vec.z - lastPos.z);
         lastPos = vec;
         if (ForwardKeyHold.serverSprinting(player)) {
            sprintTicks++;
         }

         if (Input.EMPTY.equals(InputHold.lastSent(player))) {
            idleTicks++;
         }
      }

      if (i == 131 && arg.screen == null) {
         System.out
            .println(
               "guimove "
                  + text
                  + " after close: forward="
                  + arg.options.keyUp.isDown()
                  + " sprinting="
                  + player.isSprinting()
                  + " input="
                  + InputHold.lastSent(player)
            );
      }
   }

   private static void inventoryClick(Minecraft arg, int i, int j, ClickType arg2) {
      LocalPlayer player = arg.player;
      arg.gameMode.handleInventoryMouseClick(player.containerMenu.containerId, i, j, arg2, player);
      clicksMade++;
   }

   private static void report(String string, boolean bl, LocalPlayer arg) {
      double d = guiTicks == 0 ? 0.0 : distanceSum / guiTicks * 20.0;
      System.out
         .println(
            "guimove "
               + string
               + ": clicks made="
               + clicksMade
               + " seen="
               + clicksSeen.get()
               + " closes="
               + closesSeen.get()
               + " violations="
               + violations.get()
               + " guiTicks="
               + guiTicks
               + " sprintTicks="
               + sprintTicks
               + " idleTicks="
               + idleTicks
               + String.format(" speed=%.2f b/s", d)
               + " cursor="
               + arg.containerMenu.getCarried()
         );
      if (!violationLog.isEmpty()) {
         System.out.println("guimove " + string + " violations:" + violationLog);
      }

      if (clicksSeen.get() != clicksMade || closesSeen.get() != 1) {
         failures++;
         System.out.println("guimove " + string + " FAIL packets lost or duplicated");
      }

      if (bl) {
         if (violations.get() != 0) {
            failures++;
            System.out.println("guimove " + string + " FAIL MultiActions would flag");
         }

         if (d < 4.0 || sprintTicks < guiTicks * 0.7) {
            failures++;
            System.out.println("guimove " + string + " FAIL too slow in the inventory");
         }
      } else if (violations.get() == 0) {
         failures++;
         System.out
            .println(
               "guimove "
                  + string
                  + " FAIL control run saw no violations (recorder broken?)"
            );
      }
   }

   private static void setAntiMultiActions(boolean bl) {
      Module module = Jldlc.getInstance().getModuleManager().getByName("GuiMove");

      for (Setting setting : module.getSettings()) {
         if (setting instanceof BoolSetting boolSetting && boolSetting.getName().equals("Anti MultiActions")) {
            boolSetting.set(bl);
         }
      }
   }

   private static void installRecorder(Minecraft arg) throws Exception {
      if (!recorderInstalled) {
         IntegratedServer integratedServer = arg.getSingleplayerServer();
         ServerPlayer player = integratedServer.getPlayerList().getPlayer(arg.player.getUUID());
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
               "jldlc_test_recorder",
               new ChannelInboundHandlerAdapter() {
                  public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
                     GuiMoveSelfTest.recordPacket(object);
                     super.channelRead(channelHandlerContext, object);
                  }
               }
            );
         recorderInstalled = true;
         System.out.println("guimove recorder on " + channel.getClass().getSimpleName());
      }
   }

   public static void recordPacket(Object object) {
      if (object instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
         Input playerInput = playerInputC2SPacket.input();
         moving = playerInput.forward() || playerInput.backward() || playerInput.left() || playerInput.right() || playerInput.jump();
         sneaking = playerInput.shift();
      } else if (object instanceof ServerboundPlayerCommandPacket CommandC2SPacket) {
         if (CommandC2SPacket.getAction() == Action.START_SPRINTING) {
            sprinting = true;
         } else if (CommandC2SPacket.getAction() == Action.STOP_SPRINTING) {
            sprinting = false;
         }
      } else if (object instanceof ServerboundContainerClickPacket || object instanceof ServerboundContainerClosePacket) {
         if (object instanceof ServerboundContainerClickPacket) {
            clicksSeen.incrementAndGet();
         } else {
            closesSeen.incrementAndGet();
         }

         if (moving || sneaking || sprinting) {
            violations.incrementAndGet();
            if (violationLog.length() < 400) {
               violationLog.append(" [")
                  .append(object.getClass().getSimpleName())
                  .append(" moving=")
                  .append(moving)
                  .append(" sneak=")
                  .append(sneaking)
                  .append(" sprint=")
                  .append(sprinting)
                  .append(']');
            }
         }
      }
   }
}
