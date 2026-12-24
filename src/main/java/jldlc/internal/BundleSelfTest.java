package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import jldlc.modules.player.ServerHelper;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;

public final class BundleSelfTest {
   private static final String SNOWBALL_NBT = "{id:\"minecraft:snowball\",count:8,components:{\"minecraft:custom_name\":\"Снежок заморозка\"}}";
   private static final Set<Integer> simulatedKeys = ConcurrentHashMap.newKeySet();
   private static final StringBuffer trail = new StringBuffer();
   private static volatile boolean recording;
   private static volatile boolean moving;
   private static volatile boolean sprinting;
   private static volatile int clicks;
   private static volatile int violations;
   private static volatile int tick;
   private static int failures;
   private static boolean recorderInstalled;
   private static Module serverHelper;
   private static int FREEZE_KEY = 75;
   private static int WIND_CHARGE_KEY = 74;
   private static int traceStartTick;

   private BundleSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      tick = i;
      if (arg.player != null && i > 10) {
         arg.player.setYRot(0.0F);
         if (!ServerHelper.busy()) {
            arg.player.setXRot(0.0F);
         }
      }

      switch (i) {
         case 1:
            KeyCodes.simulated = simulatedKeys::contains;
            setModule("AutoSprint", false);
            serverHelper = setModule("ServerHelper", true);

            for (Setting setting : serverHelper.getSettings()) {
               if (setting instanceof KeybindSetting keybindSetting && keybindSetting.getName().equals("Снежок заморозка")) {
                  keybindSetting.set(FREEZE_KEY);
               } else if (setting instanceof KeybindSetting keybindSetting2 && keybindSetting2.getName().equals("Заряд ветра")) {
                  keybindSetting2.set(WIND_CHARGE_KEY);
               } else if (setting instanceof BoolSetting boolSetting && boolSetting.getName().equals("Булава после заряда")) {
                  boolSetting.set(false);
               } else if (setting instanceof BoolSetting boolSetting2 && boolSetting2.getName().equals("Прыжок в тайминг")) {
                  boolSetting2.set(false);
               }
            }

            command(arg, "gamemode survival");
            command(arg, "effect give @s resistance 600 4 true");
            command(arg, "effect give @s saturation 600 4 true");
            command(arg, "gamerule doMobSpawning false");
            break;
         case 5:
            installRecorder(arg);
            break;
         case 10:
            command(arg, "clear @s");
            command(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
            command(
               arg,
               "item replace entity @s inventory.3 with minecraft:bundle[bundle_contents=[{id:\"minecraft:wind_charge\",count:5},{id:\"minecraft:arrow\",count:10}]]"
            );
            arg.player.getInventory().setSelectedSlot(0);
            break;
         case 20:
            holdForwardSprint(arg, true);
            break;
         case 40:
            pressKey(arg, WIND_CHARGE_KEY);
            break;
         case 70:
            holdForwardSprint(arg, false);
            checkHand(arg, "A", Items.DIAMOND_SWORD);
            checkBundle(arg, "A", 12, Items.WIND_CHARGE, 4);
            checkBundle(arg, "A", 12, Items.ARROW, 10);
            checkLeftovers(arg, "A");
            finish("A");
            break;
         case 80:
            fillSlots(arg, "minecraft:dirt 64");
            command(
               arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword"
            );
            command(arg, "item replace entity @s hotbar.5 with minecraft:ender_pearl 4");
            command(
               arg,
               "item replace entity @s inventory.3 with minecraft:bundle[bundle_contents=[{id:\"minecraft:snowball\",count:8,components:{\"minecraft:custom_name\":\"Снежок заморозка\"}},{id:\"minecraft:arrow\",count:32}]]"
            );
            arg.player.getInventory().setSelectedSlot(0);
            break;
         case 100:
            holdForwardSprint(arg, true);
            break;
         case 110:
            pressKey(arg, FREEZE_KEY);
            break;
         case 140:
            holdForwardSprint(arg, false);
            checkHand(arg, "B", Items.DIAMOND_SWORD);
            checkSlot(arg, "B", 5, Items.ENDER_PEARL, 4);
            checkBundle(arg, "B", 12, Items.SNOWBALL, 7);
            checkBundle(arg, "B", 12, Items.ARROW, 32);
            checkBundle(arg, "B", 12, Items.ENDER_PEARL, 0);
            checkTotal(arg, "B", Items.DIRT, 2112);
            checkDrops(arg, "B");
            finish("B");
            break;
         case 150:
            fillSlots(arg, "minecraft:dirt 64");
            command(arg, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
            command(
               arg,
               "item replace entity @s inventory.3 with minecraft:bundle[bundle_contents=[{id:\"minecraft:snowball\",count:8,components:{\"minecraft:custom_name\":\"Снежок заморозка\"}},{id:\"minecraft:arrow\",count:32}]]"
            );
            arg.player.getInventory().setSelectedSlot(0);
            break;
         case 170:
            pressKey(arg, FREEZE_KEY);
            break;
         case 200:
            checkHand(arg, "C", Items.DIAMOND_SWORD);
            checkBundle(arg, "C", 12, Items.SNOWBALL, 7);
            checkBundle(arg, "C", 12, Items.ARROW, 32);
            checkTotal(arg, "C", Items.DIRT, 2176);
            checkDrops(arg, "C");
            finish("C");
            break;
         case 210:
            fillSlots(arg, "minecraft:dirt 64");
            command(arg, "item replace entity @s hotbar.0 with minecraft:air");
            command(
               arg,
               "item replace entity @s inventory.3 with minecraft:bundle[bundle_contents=[{id:\"minecraft:arrow\",count:16},{id:\"minecraft:snowball\",count:8,components:{\"minecraft:custom_name\":\"Снежок заморозка\"}}]]"
            );
            arg.player.getInventory().setSelectedSlot(0);
            break;
         case 230:
            pressKey(arg, FREEZE_KEY);
            break;
         case 260:
            checkHand(arg, "D", Items.AIR);
            checkBundle(arg, "D", 12, Items.SNOWBALL, 7);
            checkBundle(arg, "D", 12, Items.ARROW, 16);
            checkDrops(arg, "D");
            finish("D");
            break;
         case 270:
            KeyCodes.simulated = null;
            simulatedKeys.clear();
            System.out
               .println(
                  "bundle test "
                     + (failures == 0 ? "PASS" : "FAIL (" + failures + ")")
               );
            return true;
      }

      if (i > traceStartTick && i < traceStartTick + 8 && arg.player != null) {
         System.out
            .println(
               "bundle t"
                  + i
                  + ": busy="
                  + ServerHelper.busy()
                  + " hand="
                  + arg.player.getMainHandItem()
                  + " cursor="
                  + arg.player.inventoryMenu.getCarried()
                  + " pitch="
                  + arg.player.getXRot()
            );
      }

      return false;
   }

   private static void pressKey(Minecraft arg, int i) {
      clicks = 0;
      violations = 0;
      trail.setLength(0);
      recording = true;
      traceStartTick = tick;
      serverHelper.onKey(arg, i);
   }

   private static void holdForwardSprint(Minecraft arg, boolean bl) {
      byte b = 87;
      short s = 341;
      if (bl) {
         simulatedKeys.add(Integer.valueOf(b));
         simulatedKeys.add(Integer.valueOf(s));
      } else {
         simulatedKeys.remove(Integer.valueOf(b));
         simulatedKeys.remove(Integer.valueOf(s));
      }

      arg.options.keyUp.setDown(bl);
      arg.options.keySprint.setDown(bl);
   }

   private static void fillSlots(Minecraft arg, String string) {
      command(arg, "kill @e[type=item]");
      command(arg, "clear @s");

      for (int i = 0; i < 9; i++) {
         command(arg, "item replace entity @s hotbar." + i + " with " + string);
      }

      for (int i2 = 0; i2 < 27; i2++) {
         command(
            arg,
            "item replace entity @s inventory."
               + i2
               + " with "
               + string
         );
      }
   }

   private static ServerPlayer serverPlayer(Minecraft arg) {
      return arg.getSingleplayerServer().getPlayerList().getPlayer(arg.player.getUUID());
   }

   private static void checkHand(Minecraft arg, String string, Item arg2) {
      ItemStack stack = serverPlayer(arg).getMainHandItem();
      expect(string, arg2 == Items.AIR ? stack.isEmpty() : stack.is(arg2), "hand=" + stack);
      expect(
         string,
         arg.player.inventoryMenu.getCarried().isEmpty() && serverPlayer(arg).inventoryMenu.getCarried().isEmpty(),
         "cursor not empty"
      );
      expect(string, !ServerHelper.busy(), "still busy");
   }

   private static void checkSlot(Minecraft arg, String string, int i, Item arg2, int j) {
      ItemStack stack = serverPlayer(arg).getInventory().getItem(i);
      expect(string, stack.is(arg2) && stack.getCount() == j, "slot" + i + "=" + stack);
   }

   private static void checkBundle(Minecraft arg, String string, int i, Item arg2, int j) {
      BundleContents bundleContentsComponent = BundleBorrower.contents(serverPlayer(arg).getInventory().getItem(i));
      int i2 = 0;
      if (bundleContentsComponent != null) {
         for (ItemStack stack : bundleContentsComponent.items()) {
            if (stack.is(arg2)) {
               i2 += stack.getCount();
            }
         }
      }

      expect(
         string,
         i2 == j,
         "bundle "
            + arg2
            + "="
            + i2
            + " expected "
            + j
            + " ("
            + bundleContentsComponent
            + ")"
      );
   }

   private static void checkTotal(Minecraft arg, String string, Item arg2, int i) {
      Inventory playerInventory = serverPlayer(arg).getInventory();
      int i2 = 0;

      for (int i3 = 0; i3 < 36; i3++) {
         if (playerInventory.getItem(i3).is(arg2)) {
            i2 += playerInventory.getItem(i3).getCount();
         }
      }

      expect(
         string,
         i2 == i,
         "total " + arg2 + "=" + i2 + " expected " + i
      );
   }

   private static void checkLeftovers(Minecraft arg, String string) {
      Inventory playerInventory = serverPlayer(arg).getInventory();

      for (int i = 0; i < 36; i++) {
         ItemStack stack = playerInventory.getItem(i);
         expect(
            string, i == 0 || i == 12 || stack.isEmpty(), "leftover slot" + i + "=" + stack
         );
      }
   }

   private static void checkDrops(Minecraft arg, String string) {
      ServerPlayer player = serverPlayer(arg);
      int i = player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16.0), argx -> true).size();
      expect(string, i == 0, "dropped items=" + i);
   }

   private static void finish(String string) {
      recording = false;
      System.out
         .println(
            "bundle "
               + string
               + ": clicks="
               + clicks
               + " violations="
               + violations
               + " trail="
               + trail
         );
      expect(string, violations == 0, "MultiActions would flag");
   }

   private static void expect(String string, boolean bl, String string2) {
      if (!bl) {
         failures++;
         System.out.println("bundle " + string + " FAIL " + string2);
      }
   }

   private static Module setModule(String string, boolean bl) {
      Module module = Jldlc.getInstance().getModuleManager().getByName(string);
      if (module != null) {
         module.setEnabled(bl);
      }

      return module;
   }

   private static void command(Minecraft arg, String string) {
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
            .addBefore("packet_handler", "jldlc_bundle_recorder", new ChannelInboundHandlerAdapter() {
               public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
                  BundleSelfTest.onServerPacket(object);
                  super.channelRead(channelHandlerContext, object);
               }
            });
         recorderInstalled = true;
      }
   }

   public static void onServerPacket(Object object) {
      if (object instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
         Input playerInput = playerInputC2SPacket.input();
         boolean flag = playerInput.forward() || playerInput.backward() || playerInput.left() || playerInput.right() || playerInput.jump() || playerInput.shift();
         if (flag != moving) {
            trace(flag ? "input" : "idle");
         }

         moving = flag;
      } else if (object instanceof ServerboundPlayerCommandPacket CommandC2SPacket) {
         if (CommandC2SPacket.getAction() == Action.START_SPRINTING) {
            sprinting = true;
            trace("sprint");
         } else if (CommandC2SPacket.getAction() == Action.STOP_SPRINTING) {
            sprinting = false;
            trace("stopSprint");
         }
      } else if (object instanceof ServerboundSetCarriedItemPacket updateSelectedSlotC2SPacket) {
         trace("select" + updateSelectedSlotC2SPacket.getSlot());
      } else if (object instanceof ServerboundUseItemPacket) {
         trace("USE");
      } else if (object instanceof ServerboundSelectBundleItemPacket bundleItemSelectedC2SPacket) {
         trace("bsel" + bundleItemSelectedC2SPacket.slotId() + "/" + bundleItemSelectedC2SPacket.selectedItemIndex());
      } else if (object instanceof ServerboundContainerClickPacket clickSlotC2SPacket) {
         clicks++;
         trace("CLICK" + clickSlotC2SPacket.slotNum() + "/" + clickSlotC2SPacket.buttonNum() + "/" + clickSlotC2SPacket.clickType());
         checkViolation();
      } else if (object instanceof ServerboundContainerClosePacket) {
         trace("CLOSE");
         checkViolation();
      }
   }

   private static void checkViolation() {
      if (recording && (moving || sprinting)) {
         violations++;
         trace("!VIOLATION");
      }
   }

   private static void trace(String string) {
      if (recording && trail.length() < 800) {
         trail.append(' ').append(tick).append(':').append(string);
      }
   }
}
