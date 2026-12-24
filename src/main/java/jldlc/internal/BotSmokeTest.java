package jldlc.internal;

import jldlc.Jldlc;
import jldlc.bot.BotScreen;
import java.lang.reflect.Field;
import java.util.Locale;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.SimpleMenuProvider;

public final class BotSmokeTest {
   private static final String BOT_NAME = "JldlcBot1";
   private static int lanPort;
   private static BotClient bot;
   private static int onlineAtTick = -1;
   private static double walkStartZ;
   private static int failCount;
   private static float ownYawBefore;
   private static float ownPitchBefore;

   private BotSmokeTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      if (integratedServer == null) {
         return i > 40;
      } else {
         if (i == 1) {
            integratedServer.setUsesAuthentication(false);
            lanPort = 25570 + (int)(System.nanoTime() % 20L);
            boolean flag = integratedServer.publishServer(GameType.SURVIVAL, true, lanPort);
            log("lan open " + flag + " port " + lanPort);
            if (!flag) {
               fail("LAN did not open");
               return true;
            }
         }

         if (i == 10) {
            bot = BotManager.get().add("JldlcBot1", "localhost:" + lanPort);
            log("bot added " + (bot != null));
            if (bot != null) {
               bot.setAddress("localhost:" + lanPort);
               if (bot.getStatus() == BotConnectionState.OFFLINE || bot.getStatus() == BotConnectionState.FAILED) {
                  bot.connect();
               }
            }
         }

         if (bot == null) {
            return i > 20;
         } else {
            if (i > 10 && i % 20 == 0 && onlineAtTick < 0) {
               log(
                  "status "
                     + bot.getStatus()
                     + " "
                     + bot.getStatusText()
                     + " pending "
                     + bot.getPendingPackets()
               );
            }

            if (onlineAtTick < 0 && bot.getStatus() == BotConnectionState.ONLINE && bot.getPlayer() != null) {
               onlineAtTick = i;
               log("ONLINE at t=" + i);
            }

            if (onlineAtTick < 0) {
               if (i > 900) {
                  fail("bot never came online: " + bot.getStatusText());
                  dumpChatLog();
                  return true;
               } else {
                  return false;
               }
            } else {
               int i3 = i - onlineAtTick;
               LocalPlayer player3 = bot.getPlayer();
               if (i3 == 40) {
                  check(arg.player != null && arg.player != player3, "main player is not the bot");
                  check(arg.level != null && arg.level != bot.getWorld(), "main world is not the bot's");
                  check(!BotSessionState.isActive(), "no bot context outside the frame hook");
                  ServerPlayer player4 = integratedServer.getPlayerList().getPlayerByName("JldlcBot1");
                  check(player4 != null, "server sees the bot");
                  if (player3 != null) {
                     log(
                        "bot at "
                           + player3.blockPosition()
                           + " hp "
                           + player3.getHealth()
                           + " loaded "
                           + (player3.connection != null && player3.connection.hasClientLoaded())
                     );
                     check(player3.connection.hasClientLoaded(), "bot marked loaded");
                  }

                  bot.sendChat("hello from bot");
                  integratedServer.execute(() -> {
                     ServerPlayer player2 = integratedServer.getPlayerList().getPlayerByName("JldlcBot1");
                     if (player2 != null) {
                        player2.sendSystemMessage(Component.literal("server says hi"));
                        player2.getInventory().add(new ItemStack(Items.DIAMOND, 5));
                     }
                  });
               }

               if (i3 == 80) {
                  boolean flag2 = false;

                  for (ChatLogEntry ech2 : bot.getChat().lines()) {
                     if (ech2.text.getString().contains("server says hi")) {
                        flag2 = true;
                     }
                  }

                  check(flag2, "bot chat got the server message");
                  boolean flag4 = player3 != null && player3.getInventory().countItem(Items.DIAMOND) == 5;
                  check(flag4, "bot inventory synced (5 diamonds)");
                  arg.setScreen(new BotScreen());
               }

               if (i3 == 110) {
                  screenshot(arg, "bots-window");
               }

               if (i3 == 120) {
                  walkStartZ = player3 == null ? 0.0 : player3.getZ();
                  bot.getControl().setActive(true);
                  bot.getControl().setMovement(true, false, false, false, false, false, false);
               }

               if (i3 == 160) {
                  bot.getControl().setMovement(false, false, false, false, false, false, false);
                  bot.getControl().setActive(false);
                  double d = player3 == null ? 0.0 : Math.abs(player3.getZ() - walkStartZ);
                  log("control moved " + String.format("%.2f", d));
                  check(d > 1.0, "bot walks under control");
                  integratedServer.execute(
                     () -> {
                        ServerPlayer player2 = integratedServer.getPlayerList().getPlayerByName("JldlcBot1");
                        if (player2 != null) {
                           SimpleContainer var2x = new SimpleContainer(27);
                           var2x.setItem(0, new ItemStack(Items.EMERALD, 3));
                           player2.openMenu(
                              new SimpleMenuProvider(
                                 (ix, arg2, arg3) -> ChestMenu.threeRows(ix, arg2, var2x),
                                 Component.literal("Тестовый сундук")
                              )
                           );
                        }
                     }
                  );
               }

               if (i3 == 200) {
                  boolean flag3 = player3 != null && player3.containerMenu != player3.inventoryMenu;
                  check(flag3, "bot sees the opened chest");
                  check(
                     "Тестовый сундук".equals(bot.getOpenedScreenTitle()),
                     "chest title reached the bot"
                  );
                  screenshot(arg, "bots-chest");
                  if (flag3) {
                     bot.clickSlot(player3.containerMenu.containerId, 0, 0, ClickType.QUICK_MOVE);
                  }
               }

               if (i3 == 240) {
                  check(
                     player3 != null && player3.getInventory().countItem(Items.EMERALD) == 3,
                     "bot took the emeralds"
                  );
                  bot.closeScreen();
               }

               if (i3 == 260) {
                  check(player3 != null && player3.containerMenu == player3.inventoryMenu, "bot closed the chest");
                  bot.setF1(true);
               }

               if (i3 == 320) {
                  setBotTab("TAB_W");
               }

               if (i3 == 325) {
                  screenshot(arg, "bots-tab-warden");
               }

               if (i3 == 340) {
                  check(bot.f1Run(), "AutoWarden runs on the bot");
                  log("warden state " + bot.f1ref().getStateIndex());
                  bot.setF0(true);
               }

               if (i3 == 400) {
                  setBotTab("TAB_E");
               }

               if (i3 == 405) {
                  screenshot(arg, "bots-tab-autoend");
                  setScreenFlag("lootPicker", true);
               }

               if (i3 == 410) {
                  screenshot(arg, "bots-loot-picker");
                  setScreenFlag("lootPicker", false);
               }

               if (i3 == 420) {
                  check(bot.f0Run() && !bot.f1Run(), "AutoEnd replaced AutoWarden");
                  log("autoend " + bot.f0ref().getStateDescription());
                  bot.stopAutomation();
               }

               if (i3 == 460) {
                  check(!bot.isActive(), "automation stopped");
                  integratedServer.execute(() -> {
                     ServerPlayer player2 = integratedServer.getPlayerList().getPlayerByName("JldlcBot1");
                     if (player2 != null) {
                        player2.kill(player2.level());
                     }
                  });
               }

               if (i3 == 480) {
                  setBotTab("BOT");
               }

               if (i3 == 485) {
                  screenshot(arg, "bots-tab-bot");
                  setBotTab("ALL");
               }

               if (i3 == 490) {
                  screenshot(arg, "bots-tab-all");
                  setBotTab("CHAT");
               }

               if (i3 == 640) {
                  LocalPlayer player5 = bot.getPlayer();
                  check(player5 != null && player5.isAlive(), "bot respawned by itself");
                  integratedServer.execute(() -> {
                     ServerPlayer player2 = integratedServer.getPlayerList().getPlayerByName("JldlcBot1");
                     if (player2 != null) {
                        ItemStack var2x = MapItem.create(player2.level(), player2.getBlockX(), player2.getBlockZ(), (byte)0, true, false);
                        player2.getInventory().setItem(player2.getInventory().getSelectedSlot(), var2x);
                     }
                  });
               }

               if (i3 == 700) {
                  check(bot.getCaptcha().isPresent(), "captcha picked up the map in hand");
                  screenshot(arg, "bots-captcha");
               }

               if (i3 == 760) {
                  log(
                     "captcha auto: '"
                        + bot.getCaptcha().getAutoCode()
                        + "' state '"
                        + bot.getCaptcha().getAutoState()
                        + "'"
                  );
                  bot.getCaptcha().dismiss();
                  integratedServer.execute(
                     () -> {
                        ServerPlayer player2 = integratedServer.getPlayerList().getPlayerByName("JldlcBot1");
                        if (player2 != null) {
                           ServerLevel var2x = player2.level();
                           player2.getInventory().setItem(player2.getInventory().getSelectedSlot(), new ItemStack(Items.DIAMOND_PICKAXE));
                           BlockPos var3x = player2.blockPosition();

                           for (int var4x = -4; var4x <= 4; var4x++) {
                              for (int var5x = 0; var5x <= 3; var5x++) {
                                 var2x.setBlockAndUpdate(
                                    var3x.offset(var4x, var5x, 7),
                                    var4x == 0 && var5x >= 1 && var5x <= 2
                                       ? Blocks.GLASS.defaultBlockState()
                                       : (var5x == 3 ? Blocks.OAK_LEAVES.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState())
                                 );
                              }
                           }

                           for (int i2 = -2; i2 <= 2; i2++) {
                              for (int var7x = 3; var7x <= 5; var7x++) {
                                 var2x.setBlockAndUpdate(var3x.offset(i2, -1, var7x), Blocks.WATER.defaultBlockState());
                              }
                           }

                           var2x.setBlockAndUpdate(var3x.offset(3, 0, 4), Blocks.TORCH.defaultBlockState());
                           var2x.setBlockAndUpdate(var3x.offset(-3, 0, 4), Blocks.DIAMOND_ORE.defaultBlockState());
                           var2x.setBlockAndUpdate(var3x.offset(-3, 1, 4), Blocks.POPPY.defaultBlockState());
                           integratedServer.getCommands()
                              .performPrefixedCommand(
                                 integratedServer.createCommandSourceStack(),
                                 String.format(
                                    Locale.ROOT,
                                    "tp %s %.2f %.2f %.2f 0 12",
                                    "JldlcBot1",
                                    var3x.getX() + 0.5,
                                    (double)var3x.getY(),
                                    var3x.getZ() + 0.5
                                 )
                              );
                        }
                     }
                  );
               }

               if (i3 == 790) {
                  setScreenFlag("cameraMode", true);
                  setBotTab("TAB_M");
               }

               if (i3 == 830) {
                  check(bot.getCamera().isReady(), "bot camera renders");
                  log("camera frame " + bot.getCamera().getRenderMillis() + " ms");
                  screenshot(arg, "bots-camera");
                  bot.setF2(true);
               }

               if (i3 == 930) {
                  check(bot.f2Run(), "AutoMine runs on the bot");
                  log("bot automine: " + bot.f2ref().status() + " / " + bot.f2ref().lastNote());
                  log(
                     "camera main thread "
                        + bot.getCamera().getRenderMillis()
                        + " ms, background trace "
                        + bot.getCamera().getTraceMillis()
                        + " ms"
                  );
                  screenshot(arg, "bots-tab-mine");
                  bot.setF2(false);
               }

               if (i3 == 960) {
                  check(!bot.f2Run(), "AutoMine stopped on the bot");
                  setScreenFlag("cameraMode", false);
                  arg.setScreen(null);
               }

               if (i3 == 1080) {
                  screenshot(arg, "bots-main-view");
                  check(arg.player != null && arg.level != null && arg.player.isAlive(), "main player fine");
                  dumpChatLog();
                  BotManager.get().remove(bot);
               }

               if (i3 == 1140) {
                  check(integratedServer.getPlayerList().getPlayerByName("JldlcBot1") == null, "bot left the server");
                  ownYawBefore = arg.player.getYRot();
                  ownPitchBefore = arg.player.getXRot();
                  AutoWarden nxa2 = Jldlc.getInstance().getModuleManager().get(AutoWarden.class);
                  nxa2.setEnabled(true);
               }

               if (i3 == 1220) {
                  AutoWarden nxa3 = Jldlc.getInstance().getModuleManager().get(AutoWarden.class);
                  log(
                     "own warden state "
                        + nxa3.getStateIndex()
                        + " spoof "
                        + SilentView.INSTANCE.engaged()
                  );
                  check(nxa3.isEnabled(), "own AutoWarden kept running");
                  nxa3.setEnabled(false);
                  Jldlc.getInstance().getModuleManager().get(AutoEndModule.class).setEnabled(true);
               }

               if (i3 == 1300) {
                  AutoEndModule mpq2 = Jldlc.getInstance().getModuleManager().get(AutoEndModule.class);
                  log(
                     "own autoend "
                        + mpq2.getStateDescription()
                        + " spoof "
                        + SilentView.INSTANCE.engaged()
                  );
                  check(mpq2.isEnabled(), "own AutoEnd kept running");
                  mpq2.setEnabled(false);
               }

               if (i3 == 1360) {
                  log(
                     "camera yaw "
                        + ownYawBefore
                        + " -> "
                        + arg.player.getYRot()
                        + ", pitch "
                        + ownPitchBefore
                        + " -> "
                        + arg.player.getXRot()
                  );
                  check(!SilentView.INSTANCE.engaged(), "silent view released");
                  check(arg.player.isAlive(), "main player alive after own farm modules");
                  screenshot(arg, "bots-own-after");
                  log("done, fails " + failCount);
                  return true;
               } else {
                  return false;
               }
            }
         }
      }
   }

   private static void setBotTab(String string) {
      try {
         Class class2 = Class.forName("jldlc.bot.BotScreen$Tab");
         Field field = BotScreen.class.getDeclaredField("tab");
         field.setAccessible(true);
         field.set(null, Enum.valueOf(class2, string));
      } catch (ReflectiveOperationException reflectiveOperationException) {
         fail("tab " + string + ": " + reflectiveOperationException);
      }
   }

   private static void setScreenFlag(String string, boolean bl) {
      try {
         Field field = BotScreen.class.getDeclaredField(string);
         field.setAccessible(true);
         field.setBoolean(null, bl);
      } catch (ReflectiveOperationException reflectiveOperationException) {
         fail("flag " + string + ": " + reflectiveOperationException);
      }
   }

   private static void dumpChatLog() {
      if (bot != null) {
         for (ChatLogEntry ech2 : bot.getChat().lines()) {
            log("chat [" + ech2.kind + "] " + ech2.text.getString());
         }
      }
   }

   private static void check(boolean bl, String string) {
      if (bl) {
         log("OK " + string);
      } else {
         fail(string);
      }
   }

   private static void fail(String string) {
      failCount++;
      log("FAIL " + string);
   }

   private static void log(String string) {
      System.out.println("bots: " + string);
   }

   private static void screenshot(Minecraft arg, String string) {
      log("shot " + string);
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
