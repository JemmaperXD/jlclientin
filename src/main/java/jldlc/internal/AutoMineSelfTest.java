package jldlc.internal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.config.settings.StringSetting;
import jldlc.modules.Module;
import jldlc.modules.player.AutoMine;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.server.MinecraftServer;
import org.lwjgl.glfw.GLFW;

public final class AutoMineSelfTest {
   private static final String mineMode = System.getenv().getOrDefault("JLDLC_MINE_ONLY", "hop");
   public static final boolean TRACE = System.getenv("JLDLC_MINE_TRACE") != null;
   private static final String dozerMode = System.getenv().getOrDefault("JLDLC_MINE_DOZER", "look");
   public static volatile BlockPos lastBreakPos;
   public static volatile Direction lastBreakDir;
   private static final boolean sweepMode = mineMode.equals("sweep");
   private static final int gem = 8;
   public static final int MINE_DEPTH = sweepMode ? 10 : 6;
   private static double sweepClearedAt = -1.0;
   private static double sweepFirstMinedAt = -1.0;
   private static int blocksLeft = -1;
   private static int mineDiamondTotal;
   private static int diamondsLeft = -1;
   private static Entity obstacleVillager;
   public static volatile int entityHits;
   private static int startDiamonds = -1;
   public static volatile int breakClicks;
   private static final List<String> remainingBlocks = new ArrayList<>();
   private static final int gey = 3;
   private static final List<MineArea> mines = new ArrayList<>();
   private static final List<BlockPos> decorOrePositions = new ArrayList<>();
   private static final List<String> eventLog = new ArrayList<>();
   private static boolean hooksRegistered;
   public static boolean miningActive;
   public static long serverTicks;
   private static MineArea currentMine;
   private static BlockPos hopStartPos;
   private static MineArea pendingMine;
   private static long joinAtTick = -1L;
   private static long warpAtTick = -1L;
   private static int protectedBreaks;
   private static int doubleWarpCount;
   private static int rejectedServerAttempts;
   public static String playerName;
   private static EntityDataAccessor<Component> textDisplayAccessor;
   private static int startTick;
   private static int endTick;
   private static float lastYaw;
   private static float lastPitch;
   private static boolean hasPrevRotation;
   private static final List<Double> clientTurns = new ArrayList<>();
   public static final List<Double> packetTurns = Collections.synchronizedList(new ArrayList<>());
   public static float lastPacketYaw;
   public static float lastPacketPitch;
   public static boolean hasPrevPacketRotation;
   public static volatile long packetIgnoreUntil;
   private static String lastDebugState = "";
   private static int failures;
   private static boolean miningStarted;
   private static boolean sawWait;
   private static boolean sawMine;
   private static int firstRefreshOres;
   private static double firstRefreshSeconds;
   private static long firstOreTick = -1L;
   private static volatile int deepestY = Integer.MAX_VALUE;
   private static double leftMineSeconds = -1.0;

   private AutoMineSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      LocalPlayer player = arg.player;
      lockCursor(arg);
      boolean flag = mineMode.equals("diamonds");
      boolean flag2 = mineMode.equals("dig") || flag || sweepMode;
      if (i == 1) {
         GLFW.glfwSetCursorPosCallback(arg.getWindow().handle(), (l, d, e) -> {});
         setModuleEnabled(arg, "AimAssist", false);
         setModuleEnabled(arg, "FreeLook", false);
         sendCommand(arg, "gamemode survival");
         sendCommand(arg, "effect give @s saturation 1000 4 true");
         sendCommand(arg, "effect give @s resistance 1000 4 true");
         sendCommand(arg, "effect give @s night_vision 1000 0 true");
         sendCommand(arg, "clear @s");
         sendCommand(arg, "time set day");
         sendCommand(arg, "gamerule doDaylightCycle false");
         sendCommand(arg, "gamerule doMobSpawning false");
         arg.options.renderDistance().set(12);
      }

      if (i == 5) {
         BlockPos pos2 = player.blockPosition();
         playerName = player.getName().getString();
         IntegratedServer integratedServer = arg.getSingleplayerServer();
         integratedServer.execute(() -> setupScenario(integratedServer, pos2, flag2));
      }

      if (i == 40) {
         IntegratedServer integratedServer2 = arg.getSingleplayerServer();
         integratedServer2.execute(
            () -> {
               ServerPlayer var2x = integratedServer2.getPlayerList().getPlayerByName(playerName);
               ItemStack var3x = new ItemStack(Items.NETHERITE_PICKAXE);
               var3x.enchant(integratedServer2.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 10);
               var3x.set(
                  DataComponents.LORE,
                  new ItemLore(
                     List.of(Component.literal("§7Бульдозер II"), Component.literal("§7Магнит I"))
                  )
               );
               var2x.getInventory().setItem(3, new ItemStack(Items.DIAMOND_SWORD));
               var2x.getInventory().setItem(20, var3x);

               for (int var4x = 9; var4x < 36; var4x++) {
                  if (var4x != 20 && var4x != 35) {
                     var2x.getInventory().setItem(var4x, new ItemStack(Items.COBBLESTONE, 64));
                  }
               }

               for (int var6x = 5; var6x < 9; var6x++) {
                  var2x.getInventory().setItem(var6x, new ItemStack(Items.GRANITE, 64));
               }

               MineArea var7x = mines.get(0);
               BlockPos var5x = flag2 ? var7x.warp : hopStartPos;
               teleportPlayer(integratedServer2, var5x, 180.0F, 10.0F);
               currentMine = flag2 ? var7x : null;
            }
         );
      }

      if (i == 60) {
         player.getInventory().setSelectedSlot(3);
      }

      if (!miningStarted && i >= 140 && player != null && hasPickaxe(player)) {
         miningStarted = true;
         Module module = Jldlc.getInstance().getModuleManager().getByName("AutoMine");
         AutoMineOverrides.solo = flag2;
         AutoMineOverrides.anarchies = "101, 104, 102, 103";
         AutoMineOverrides.minMineMs = 15000L;
         AutoMineOverrides.maxMineMs = sweepMode ? 110000L : (flag2 ? 75000L : 45000L);
         startDiamonds = player.getInventory().countItem(Items.DIAMOND);
         setModuleEnabled(arg, "AimAssist", false);
         setModuleEnabled(arg, "TriggerBot", false);
         setModuleEnabled(arg, "AutoTool", false);
         arg.getSingleplayerServer().execute(() -> {
            long l2 = serverTicks;

            for (MineArea var3x : mines) {
               var3x.refreshAt += l2;
            }

            miningActive = true;
         });
         if (TRACE) {
            MinerWalker.trace = string -> System.out.println("dig " + string);
         }

         module.setEnabled(true);
         startTick = i;
         endTick = i + (sweepMode ? 2000 : (flag2 ? 1700 : 4000));
         System.out.println("mine test: start " + mineMode);
      }

      if (miningStarted && i > startTick && player != null) {
         float f = player.getYRot();
         float f2 = player.getXRot();
         if (hasPrevRotation) {
            double d2 = Mth.wrapDegrees(f - lastYaw);
            double d3 = f2 - lastPitch;
            double d4 = Math.sqrt(d2 * d2 + d3 * d3);
            clientTurns.add(d4);
            if (d4 > 35.0) {
               String text2 = ((AutoMine)Jldlc.getInstance().getModuleManager().getByName("AutoMine")).debug();
               System.out
                  .println(
                     String.format(
                           Locale.ROOT,
                           "mine big turn t=%.2f yaw %.1f->%.1f pitch %.1f->%.1f focus="
                              + arg.isWindowActive()
                              + " %s pos=%s",
                           (i - startTick) / 20.0,
                           lastYaw,
                           f,
                           lastPitch,
                           f2,
                           text2.substring(0, text2.indexOf(32)),
                           player.position()
                        )
                        + " "
                        + ((AutoMine)Jldlc.getInstance().getModuleManager().getByName("AutoMine")).action()
                  );
            }
         }

         lastYaw = f;
         lastPitch = f2;
         hasPrevRotation = true;
         AutoMine autoMine = (AutoMine)Jldlc.getInstance().getModuleManager().getByName("AutoMine");
         String text = autoMine.debug();
         String text4 = text.substring(0, text.indexOf(32));
         if (!text4.equals(lastDebugState)) {
            if (lastDebugState.equals("MINE") && text4.equals("DECIDE") && leftMineSeconds < 0.0) {
               leftMineSeconds = (i - startTick) / 20.0;
            }

            lastDebugState = text4;
            System.out.println("mine test t=" + (i - startTick) / 20.0 + "s " + text);
         }

         if (text.startsWith("WAIT") && !sawWait || text.startsWith("MINE") && !sawMine && i - startTick > 1300) {
            if (text.startsWith("WAIT")) {
               sawWait = true;
            } else {
               sawMine = true;
            }

            screenshot(
               arg,
               "automine-hud-"
                  + (text.startsWith("WAIT") ? "wait" : "mine")
            );
         }

         if ((i - startTick) % 200 == 0) {
            System.out
               .println(
                  "mine test t="
                     + (i - startTick) / 20.0
                     + "s "
                     + text
                     + " pos="
                     + player.blockPosition().toShortString()
               );
         }
      }

      if (i == endTick) {
         Module module2 = Jldlc.getInstance().getModuleManager().getByName("AutoMine");
         String text3 = ((AutoMine)module2).debug();
         module2.setEnabled(false);
         miningActive = false;
         reportResults(arg, text3, flag2, flag);
         return true;
      } else {
         return false;
      }
   }

   private static void reportResults(Minecraft arg, String string, boolean bl, boolean bl2) {
      System.out.println("mine test end (dozer sim " + dozerMode + "): " + string);

      for (String text : eventLog) {
         System.out.println("mine log " + text);
      }

      for (MineArea gec2 : mines) {
         System.out
            .println(
               "mine "
                  + gec2.id
                  + ": refreshes="
                  + gec2.refreshes
                  + " broken="
                  + gec2.mined
                  + " ores="
                  + gec2.minedOres
                  + " "
                  + String.join(" | ", gec2.events)
            );
      }

      System.out
         .println(
            String.format(
               Locale.ROOT,
               "mine first-mine ore rate: %.1f ores/min",
               firstRefreshOres * 60.0 / Math.max(1.0, firstRefreshSeconds)
            )
         );
      ArrayList<Double> list2 = new ArrayList<>(clientTurns);
      list2.sort(Double::compare);
      double d5 = list2.isEmpty() ? 0.0 : (Double)list2.get(list2.size() - 1);
      double d2 = list2.isEmpty() ? 0.0 : (Double)list2.get((int)(list2.size() * 0.95));
      System.out
         .println(
            String.format(
               Locale.ROOT, "mine turns (client ticks): p95 %.1f max %.1f deg/tick", d2, d5
            )
         );
      ArrayList<Double> list;
      synchronized (packetTurns) {
         list = new ArrayList<>(packetTurns);
      }

      list.sort(Double::compare);
      double d6 = list.isEmpty() ? 0.0 : (Double)list.get(list.size() - 1);
      double d3 = list.isEmpty() ? 0.0 : (Double)list.get((int)(list.size() * 0.95));
      long l = list.stream().filter(double_ -> double_ > 30.0).count();
      System.out
         .println(
            String.format(
               Locale.ROOT,
               "mine turns (server packets): n=%d p95 %.1f max %.1f deg/packet, >30: %d",
               list.size(),
               d3,
               d6,
               l
            )
         );
      ServerLevel world = arg.getSingleplayerServer().overworld();
      int i = 0;

      for (BlockPos pos : decorOrePositions) {
         if (!world.getBlockState(pos).isAir()) {
            i++;
         }
      }

      check(protectedBreaks == 0, "protected break attempts: " + protectedBreaks);
      check(doubleWarpCount == 0, "second /warp while teleporting: " + doubleWarpCount);
      if (!bl) {
         check(rejectedServerAttempts == 4, "an104 tries " + rejectedServerAttempts + " (want 1 + 3 retries)");
      }

      check(i == decorOrePositions.size(), "decor ores left " + i + "/" + decorOrePositions.size());
      check(d6 <= 118.0, "turn max " + d6);
      if (sweepMode) {
         MineArea gec3 = mines.get(0);
         int i3 = 289 * MINE_DEPTH;
         int i2 = arg.player == null ? 0 : arg.player.getInventory().countItem(Items.DIAMOND) - startDiamonds;
         double d4 = leftMineSeconds;
         System.out
            .println(
               String.format(
                  Locale.ROOT,
                  "mine sweep: %d of %d blocks broken, %d left, left the mine at %.1f s, %.1f blocks/s, diamonds %d in the mine, %d left in it, %d picked up, %d clicks (%.2f blocks a click), %d entity hits",
                  gec3.mined,
                  i3,
                  blocksLeft,
                  d4,
                  gec3.mined / Math.max(1.0, d4 > 0.0 ? d4 : (endTick - startTick) / 20.0),
                  mineDiamondTotal,
                  diamondsLeft,
                  i2,
                  breakClicks,
                  (double)gec3.mined / Math.max(1, breakClicks),
                  entityHits
               )
            );
         check(d4 > 0.0 && d4 < 75.0, "didn't leave the mine in time: " + d4);
         check(diamondsLeft >= 0 && diamondsLeft <= 4, "diamonds left in the mine " + diamondsLeft);
         check(entityHits == 0, "hit the mob standing in the way " + entityHits + " times");
      } else if (bl2) {
         MineArea gec4 = mines.get(0);
         System.out
            .println(
               "mine diamonds: "
                  + gec4.minedDiamonds
                  + " diamonds, "
                  + (gec4.minedOres - gec4.minedDiamonds)
                  + " other ores, deepest targeted y="
                  + deepestY
                  + " (top y="
                  + (gec4.y0 - 1)
                  + ", depth "
                  + 3
                  + "), left the mine at "
                  + leftMineSeconds
                  + " s"
            );
         check(gec4.minedDiamonds >= 4, "diamonds mined " + gec4.minedDiamonds);
         check(deepestY >= gec4.y0 - 3, "dug below the depth limit: y=" + deepestY);
         check(leftMineSeconds > 0.0 && leftMineSeconds < 70.0, "didn't leave once the diamonds ran out: " + leftMineSeconds);
      } else if (bl) {
         check(mines.get(0).minedOres >= 25, "ores mined " + mines.get(0).minedOres);
      } else {
         MineArea gec5 = mines.get(0);
         MineArea gec6 = mines.get(1);
         check(gec5.minedOres >= 10, "101 ores " + gec5.minedOres);
         check(gec6.minedOres >= 10, "102 ores " + gec6.minedOres);
         check(
            gec5.events.stream().anyMatch(stringx -> stringx.startsWith("refresh1 near")),
            "not at 101 on its refresh"
         );
         check(
            gec6.events.stream().anyMatch(stringx -> stringx.startsWith("refresh1 near")),
            "not at 102 on its refresh"
         );
      }

      check(
         string.contains("thrown=") && !string.contains("thrown=0"),
         "junk not thrown: " + string
      );
      System.out
         .println(
            "mine test "
               + (failures == 0 ? "PASS" : "FAIL (" + failures + ")")
         );
   }

   private static boolean hasPickaxe(LocalPlayer arg) {
      for (int i = 0; i < 36; i++) {
         if (arg.getInventory().getItem(i).is(Items.NETHERITE_PICKAXE)) {
            return true;
         }
      }

      return false;
   }

   private static void check(boolean bl, String string) {
      if (!bl) {
         failures++;
         System.out.println("mine test check failed: " + string);
      }
   }

   private static void setupScenario(MinecraftServer minecraftServer, BlockPos arg, boolean bl) {
      ServerLevel world = minecraftServer.overworld();
      mines.clear();
      decorOrePositions.clear();
      int i = arg.getY() + 10;
      hopStartPos = new BlockPos(arg.getX() + 100, arg.getY(), arg.getZ() - 250);

      for (int i2 = (hopStartPos.getX() >> 4) - 2; i2 <= (hopStartPos.getX() >> 4) + 2; i2++) {
         for (int i3 = (hopStartPos.getZ() >> 4) - 2; i3 <= (hopStartPos.getZ() >> 4) + 2; i3++) {
            world.getChunk(i2, i3);
         }
      }

      if (sweepMode) {
         mines.add(new MineArea(0, arg.getX(), arg.getZ() + 40, i, false, 8000L, 8000L, "Обычная"));
      } else if (bl) {
         mines.add(
            new MineArea(0, arg.getX(), arg.getZ() + 40, i, false, 120L, 1800L, "Обычная", "Мифическая")
         );
      } else {
         mines.add(
            new MineArea(
               101,
               arg.getX(),
               arg.getZ() + 40,
               i,
               false,
               1000L,
               2000L,
               "Мифическая",
               "Обычная"
            )
         );
         mines.add(
            new MineArea(
               102,
               arg.getX() + 220,
               arg.getZ() + 40,
               i,
               true,
               2400L,
               2400L,
               "Легендарная",
               "Обычная"
            )
         );
         mines.add(
            new MineArea(
               103,
               arg.getX() + 440,
               arg.getZ() + 40,
               i,
               false,
               4000L,
               2000L,
               "Обычная",
               "Мифическая"
            )
         );
      }

      for (MineArea gec3 : mines) {
         buildMine(world, gec3, arg.getY());
      }

      if (sweepMode) {
         Villager villager = (Villager)EntityType.VILLAGER.create(world, EntitySpawnReason.COMMAND);
         MineArea gec4 = mines.get(0);
         villager.snapTo(gec4.cx + 0.5, gec4.y0, gec4.cz + 0.5, 0.0F, 0.0F);
         villager.setNoAi(true);
         villager.setInvulnerable(true);
         villager.setSilent(true);
         world.addFreshEntity(villager);
         obstacleVillager = villager;
      }

      if (!hooksRegistered) {
         hooksRegistered = true;
         ServerTickEvents.END_SERVER_TICK.register(AutoMineSelfTest::onServerTick);
         PlayerBlockBreakEvents.BEFORE.register((Before)(argx, arg2, arg3, arg4, arg5) -> {
            if (miningActive && !argx.isClientSide()) {
               for (MineArea var6x : mines) {
                  if (var6x.inMine(arg3)) {
                     return true;
                  }
               }

               protectedBreaks++;
               eventLog.add("protected " + arg3.toShortString() + " " + arg4.getBlock());
               return false;
            } else {
               return true;
            }
         });
         PlayerBlockBreakEvents.AFTER.register((After)(argx, arg2, arg3, arg4, arg5) -> {
            if (miningActive && !argx.isClientSide() && arg2 instanceof ServerPlayer var5x) {
               for (MineArea var7x : mines) {
                  if (var7x.inMine(arg3)) {
                     if (TRACE) {
                        System.out.println("srv broke " + arg3.toShortString() + " t=" + serverTicks);
                     }

                     deepestY = Math.min(deepestY, arg3.getY());
                     recordBreak(var7x, arg4);
                     breakNeighbors((ServerLevel)argx, var5x, var7x, arg3);
                  }
               }
            }
         });
      }

      CommandDispatcher commandDispatcher = minecraftServer.getCommands().getDispatcher();

      for (MineArea gec2 : mines) {
         commandDispatcher.register((LiteralArgumentBuilder)Commands.literal("an" + gec2.id).executes(commandContext -> {
            ServerPlayer player2 = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
            if (currentMine == gec2) {
               player2.sendSystemMessage(Component.literal("§cВы уже находитесь на этом сервере!"));
               return 1;
            } else {
               pendingMine = gec2;
               joinAtTick = serverTicks + 25L;
               return 1;
            }
         }));
      }

      commandDispatcher.register(
         (LiteralArgumentBuilder)Commands.literal("warp")
            .then(
               Commands.literal("mine")
                  .executes(
                     commandContext -> {
                        ServerPlayer player = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
                        if (warpAtTick >= 0L) {
                           doubleWarpCount++;
                           eventLog.add("t=" + serverTicks / 20.0 + " SECOND WARP while teleporting");
                        }

                        warpAtTick = serverTicks + 140L;
                        player.sendSystemMessage(Component.literal("§6⚡ §fПеремещение на варп §emine§f."));
                        player.sendSystemMessage(
                           Component.literal(
                              "§c[⚡] Телепортация! §fПеремещение через §a7 сек"
                           )
                        );
                        player.sendSystemMessage(
                           Component.literal(
                              "§c[⚡] Внимание! §fНе получайте §cурон §fот игроков!"
                           )
                        );
                        player.sendSystemMessage(Component.literal("§c        [Отменить телепорт]"));
                        return 1;
                     }
                  )
            )
      );
      commandDispatcher.register(
         (LiteralArgumentBuilder)Commands.literal("an104")
            .executes(
               commandContext -> {
                  rejectedServerAttempts++;
                  ((CommandSourceStack)commandContext.getSource())
                     .getPlayerOrException()
                     .sendSystemMessage(
                        Component.literal(
                           "§cСервер на который Вы пытаетесь подключиться в данный момент недоступен!"
                        )
                     );
                  return 1;
               }
            )
      );
      ServerPlayer player3 = minecraftServer.getPlayerList().getPlayerByName(playerName);
      if (player3 != null) {
         minecraftServer.getPlayerList().sendPlayerPermissionLevel(player3);
         installPacketRecorder(minecraftServer, player3);
      }
   }

   private static void installPacketRecorder(MinecraftServer minecraftServer, ServerPlayer arg) {
      try {
         Connection Connection = null;

         for (Field field : ServerCommonPacketListenerImpl.class.getDeclaredFields()) {
            if (field.getType() == Connection.class) {
               field.setAccessible(true);
               Connection = (Connection)field.get(arg.connection);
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
               "jldlc_mine_recorder",
               new ChannelInboundHandlerAdapter() {
                  public void channelRead(ChannelHandlerContext channelHandlerContext, Object object) throws Exception {
                     if (object instanceof ServerboundMovePlayerPacket playerMoveC2SPacket && playerMoveC2SPacket.hasRotation()) {
                        float f = playerMoveC2SPacket.getYRot(0.0F);
                        float f2 = playerMoveC2SPacket.getXRot(0.0F);
                        if (AutoMineSelfTest.serverTicks < AutoMineSelfTest.packetIgnoreUntil) {
                           AutoMineSelfTest.hasPrevPacketRotation = false;
                        } else if (AutoMineSelfTest.hasPrevPacketRotation && AutoMineSelfTest.miningActive) {
                           double var6x = Mth.wrapDegrees(f - AutoMineSelfTest.lastPacketYaw);
                           double var8x = f2 - AutoMineSelfTest.lastPacketPitch;
                           double d2 = Math.sqrt(var6x * var6x + var8x * var8x);
                           AutoMineSelfTest.packetTurns.add(d2);
                           if (d2 > 30.0) {
                              System.out
                                 .println(
                                    String.format(
                                       Locale.ROOT,
                                       "mine packet turn %.1f yaw %.1f->%.1f pitch %.1f->%.1f t=%d",
                                       d2,
                                       AutoMineSelfTest.lastPacketYaw,
                                       f,
                                       AutoMineSelfTest.lastPacketPitch,
                                       f2,
                                       AutoMineSelfTest.serverTicks
                                    )
                                 );
                           }
                        }

                        AutoMineSelfTest.lastPacketYaw = f;
                        AutoMineSelfTest.lastPacketPitch = f2;
                        AutoMineSelfTest.hasPrevPacketRotation = true;
                     }

                     if (object instanceof ServerboundPlayerActionPacket playerActionC2SPacket && playerActionC2SPacket.getAction() == Action.START_DESTROY_BLOCK) {
                        AutoMineSelfTest.lastBreakPos = playerActionC2SPacket.getPos().immutable();
                        AutoMineSelfTest.lastBreakDir = playerActionC2SPacket.getDirection();
                        if (AutoMineSelfTest.miningActive) {
                           AutoMineSelfTest.breakClicks++;
                        }
                     }

                     if (AutoMineSelfTest.miningActive && object instanceof ServerboundInteractPacket) {
                        AutoMineSelfTest.entityHits++;
                     }

                     if (AutoMineSelfTest.TRACE && object instanceof ServerboundPlayerActionPacket playerActionC2SPacket2) {
                        minecraftServer.execute(
                           () -> {
                              ServerPlayer var2x = minecraftServer.getPlayerList().getPlayerByName(AutoMineSelfTest.playerName);
                              BlockState var3x = var2x.level().getBlockState(playerActionC2SPacket2.getPos());
                              System.out
                                 .println(
                                    String.format(
                                       Locale.ROOT,
                                       "srv %s %s t=%d delta=%.3f ground=%s hand=%s dist=%.2f %s",
                                       playerActionC2SPacket2.getAction(),
                                       playerActionC2SPacket2.getPos().toShortString(),
                                       AutoMineSelfTest.serverTicks,
                                       var3x.getDestroyProgress(var2x, var2x.level(), playerActionC2SPacket2.getPos()),
                                       var2x.onGround(),
                                       var2x.getMainHandItem().getItem(),
                                       Math.sqrt(new AABB(playerActionC2SPacket2.getPos()).distanceToSqr(var2x.getEyePosition())),
                                       var3x.getBlock()
                                    )
                                 );
                           }
                        );
                     }

                     super.channelRead(channelHandlerContext, object);
                  }
               }
            );
      } catch (ReflectiveOperationException reflectiveOperationException) {
         throw new RuntimeException(reflectiveOperationException);
      }
   }

   private static void recordBreak(MineArea arg, BlockState arg2) {
      arg.mined++;
      String text = BuiltInRegistries.BLOCK.getKey(arg2.getBlock()).getPath();
      if (text.endsWith("diamond_ore")) {
         arg.minedDiamonds++;
      }

      if (text.endsWith("_ore")) {
         arg.minedOres++;
         if (arg == mines.get(0) && arg.refreshes == 1) {
            firstRefreshOres++;
            if (firstOreTick < 0L) {
               firstOreTick = serverTicks;
            }

            firstRefreshSeconds = (serverTicks - firstOreTick) / 20.0;
         }
      }
   }

   private static void breakNeighbors(ServerLevel arg, ServerPlayer arg2, MineArea arg3, BlockPos arg4) {
      if (!dozerMode.equals("none")) {
         float f = arg2.getXRot();
         ArrayList list = new ArrayList();
         float f2 = Mth.wrapDegrees(arg2.getYRot());
         boolean flag = Math.abs(f2) < 45.0F || Math.abs(f2) > 135.0F;
         Axis obj = Math.abs(f) > 50.0F ? Axis.Y : (flag ? Axis.Z : Axis.X);
         if (dozerMode.equals("face") && arg4.equals(lastBreakPos) && lastBreakDir != null) {
            obj = lastBreakDir.getAxis();
         }

         for (int i = -1; i <= 1; i++) {
            for (int i2 = -1; i2 <= 1; i2++) {
               if (i != 0 || i2 != 0) {
                  if (obj == Axis.Y) {
                     list.add(arg4.offset(i, 0, i2));
                  } else if (obj == Axis.Z) {
                     list.add(arg4.offset(i, i2, 0));
                  } else {
                     list.add(arg4.offset(0, i2, i));
                  }
               }
            }
         }

         for (BlockPos pos : (Iterable<BlockPos>)(list)) {
            BlockState state = arg.getBlockState(pos);
            if (arg3.inMine(pos) && !state.isAir()) {
               for (ItemStack stack : Block.getDrops(state, arg, pos, null, arg2, arg2.getMainHandItem())) {
                  arg2.getInventory().add(stack);
               }

               arg.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
               recordBreak(arg3, state);
            }
         }
      }
   }

   private static void onServerTick(MinecraftServer minecraftServer) {
      if (miningActive || !mines.isEmpty()) {
         serverTicks++;
         ServerLevel world = minecraftServer.overworld();
         ServerPlayer player = playerName == null ? null : minecraftServer.getPlayerList().getPlayerByName(playerName);
         if (joinAtTick >= 0L && serverTicks >= joinAtTick && player != null) {
            joinAtTick = -1L;
            currentMine = pendingMine;
            teleportPlayer(minecraftServer, currentMine.spawn, 0.0F, 0.0F);
            eventLog.add("t=" + serverTicks / 20.0 + " joined " + currentMine.id);
         }

         if (warpAtTick >= 0L && serverTicks >= warpAtTick && player != null) {
            warpAtTick = -1L;
            if (currentMine != null) {
               teleportPlayer(minecraftServer, currentMine.warp, 180.0F, 15.0F);
               player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
               eventLog.add("t=" + serverTicks / 20.0 + " warped " + currentMine.id);
            }
         }

         if (miningActive) {
            if (sweepMode && serverTicks % 10L == 0L && !mines.isEmpty()) {
               MineArea gec2 = mines.get(0);
               if (sweepFirstMinedAt < 0.0 && gec2.mined > 0) {
                  sweepFirstMinedAt = serverTicks / 20.0;
               }

               int i = 0;
               int i2 = 0;
               ArrayList list = new ArrayList();

               for (int i3 = gec2.cx - 8; i3 <= gec2.cx + 8; i3++) {
                  for (int i4 = gec2.cz - 8; i4 <= gec2.cz + 8; i4++) {
                     for (int i5 = gec2.y0 - MINE_DEPTH; i5 <= gec2.y0 - 1; i5++) {
                        BlockState state = world.getBlockState(new BlockPos(i3, i5, i4));
                        if (state.is(Blocks.DIAMOND_ORE)) {
                           i2++;
                        }

                        if (!state.isAir()) {
                           i++;
                           if (list.size() < 80) {
                              list.add(i3 - gec2.cx + "," + (i5 - gec2.y0) + "," + (i4 - gec2.cz));
                           }
                        }
                     }
                  }
               }

               synchronized (remainingBlocks) {
                  remainingBlocks.clear();
                  remainingBlocks.addAll(list);
               }

               blocksLeft = i;
               diamondsLeft = i2;
               if (obstacleVillager != null && player != null && serverTicks % 40L == 0L) {
                  Vec3 vec = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
                  obstacleVillager.snapTo(player.getX() + vec.x * 1.6, player.getY(), player.getZ() + vec.z * 1.6, 0.0F, 0.0F);
               }

               int i6 = 289 * MINE_DEPTH;
               if (sweepClearedAt < 0.0 && i <= i6 / 50) {
                  sweepClearedAt = serverTicks / 20.0;
                  eventLog.add(String.format(Locale.ROOT, "cleared at %.1f s (%d left)", sweepClearedAt, i));
               }

               if (serverTicks % 100L == 0L) {
                  System.out
                     .println(
                        "mine sweep t="
                           + serverTicks / 20.0
                           + " left="
                           + i
                           + " broken="
                           + gec2.mined
                     );
               }
            }

            for (MineArea gec3 : mines) {
               if (serverTicks >= gec3.refreshAt) {
                  gec3.refreshAt = gec3.refreshAt + gec3.period;
                  gec3.tierAt++;
                  gec3.refreshes++;
                  fillOres(world, gec3, new Random(gec3.id * 31L + gec3.refreshes), 0.0);
                  String text = player != null && player.blockPosition().closerThan(gec3.warp, 30.0) ? "near" : "away";
                  gec3.events
                     .add(
                        "refresh"
                           + gec3.refreshes
                           + " "
                           + text
                           + " t="
                           + serverTicks / 20.0
                     );
               }

               if (serverTicks % 20L == 0L) {
                  updateMineLabels(gec3);
               }

               if (player != null && serverTicks % 2L == 0L) {
                  collectDrops(world, player, gec3);
               }
            }
         }
      }
   }

   private static void collectDrops(ServerLevel arg, ServerPlayer arg2, MineArea arg3) {
      AABB box = new AABB(arg3.cx - 8 - 2, arg3.y0 - MINE_DEPTH - 2, arg3.cz - 8 - 2, arg3.cx + 8 + 3, arg3.y0 + 4, arg3.cz + 8 + 3);

      for (ItemEntity item : arg.getEntitiesOfClass(ItemEntity.class, box, argx -> argx.getOwner() == null)) {
         ItemStack stack = item.getItem().copy();
         arg2.getInventory().add(stack);
         if (stack.isEmpty()) {
            item.discard();
         } else {
            item.setItem(stack);
         }
      }
   }

   private static void buildMine(ServerLevel arg, MineArea arg2, int i) {
      for (int i2 = arg2.cx - 40 >> 4; i2 <= arg2.cx + 40 >> 4; i2++) {
         for (int i3 = arg2.cz - 140 >> 4; i3 <= arg2.cz + 40 >> 4; i3++) {
            arg.getChunk(i2, i3);
         }
      }

      for (int i7 = arg2.cx - 8 - 6 >> 4; i7 <= arg2.cx + 8 + 6 >> 4; i7++) {
         for (int i8 = arg2.cz - 8 - 6 >> 4; i8 <= arg2.cz + 8 + 6 >> 4; i8++) {
            arg.setChunkForced(i7, i8, true);
         }
      }

      byte b = 12;

      for (int i9 = arg2.cx - b; i9 <= arg2.cx + b; i9++) {
         for (int i4 = arg2.cz - b; i4 <= arg2.cz + b; i4++) {
            for (int i5 = arg2.y0 - MINE_DEPTH - 1; i5 <= arg2.y0 + 5; i5++) {
               boolean flag = Math.abs(i9 - arg2.cx) == b || Math.abs(i4 - arg2.cz) == b;
               BlockState state = Blocks.AIR.defaultBlockState();
               if (i5 < arg2.y0) {
                  state = Blocks.STONE_BRICKS.defaultBlockState();
               } else if (flag && i5 <= arg2.y0 + 2 && (i4 != arg2.cz + b || Math.abs(i9 - arg2.cx) > 1)) {
                  state = Blocks.STONE_BRICKS.defaultBlockState();
               }

               arg.setBlock(new BlockPos(i9, i5, i4), state, 3);
            }
         }
      }

      fillOres(arg, arg2, new Random(arg2.id), sweepMode ? 0.0 : 0.55);
      if (sweepMode) {
         mineDiamondTotal = 0;

         for (int i10 = arg2.cx - 8; i10 <= arg2.cx + 8; i10++) {
            for (int i11 = arg2.cz - 8; i11 <= arg2.cz + 8; i11++) {
               for (int i13 = arg2.y0 - MINE_DEPTH; i13 <= arg2.y0 - 1; i13++) {
                  if (arg.getBlockState(new BlockPos(i10, i13, i11)).is(Blocks.DIAMOND_ORE)) {
                     mineDiamondTotal++;
                  }
               }
            }
         }
      }

      BlockPos[] pos = new BlockPos[]{
         new BlockPos(arg2.cx - 8 - 2, arg2.y0 - 1, arg2.cz),
         new BlockPos(arg2.cx + 8 + 2, arg2.y0 - 1, arg2.cz + 2),
         new BlockPos(arg2.cx, arg2.y0 - 1, arg2.cz - 8 - 2),
         new BlockPos(arg2.cx + 3, arg2.y0 + 1, arg2.cz - b),
         new BlockPos(arg2.cx - 8 - 1, arg2.y0 - 2, arg2.cz - 3)
      };

      for (BlockPos pos2 : pos) {
         arg.setBlock(pos2, Blocks.DIAMOND_ORE.defaultBlockState(), 3);
         decorOrePositions.add(pos2);
      }

      arg2.warp = new BlockPos(arg2.cx, arg2.y0, arg2.cz + 8 + 2);
      arg2.spawn = arg2.id != 101 && arg2.id != 0 ? new BlockPos(arg2.cx + 3, arg2.y0, arg2.cz + 8 + 4 + 18) : new BlockPos(arg2.cx, i, arg2.cz - 100);
      if (arg2.id != 101 && arg2.id != 0) {
         for (int i12 = arg2.spawn.getX() - 3; i12 <= arg2.spawn.getX() + 3; i12++) {
            for (int i14 = arg2.spawn.getZ() - 3; i14 <= arg2.spawn.getZ() + 3; i14++) {
               arg.setBlock(new BlockPos(i12, arg2.y0 - 1, i14), Blocks.DIRT.defaultBlockState(), 3);
            }
         }
      }

      double d2 = arg2.cx + 0.5;
      double d3 = arg2.y0 + 1.6;
      double d = arg2.cz + 8 - 0.5;
      if (arg2.armor) {
         for (int i6 = 0; i6 < 4; i6++) {
            ArmorStand armorStand = new ArmorStand(arg, d2, d3 + 0.27 * (3 - i6), d);
            armorStand.setInvisible(true);
            armorStand.setNoGravity(true);
            armorStand.setCustomNameVisible(true);

            try {
               Method method = ArmorStand.class.getDeclaredMethod("setMarker", boolean.class);
               method.setAccessible(true);
               method.invoke(armorStand, true);
            } catch (ReflectiveOperationException reflectiveOperationException) {
               throw new RuntimeException(reflectiveOperationException);
            }

            arg.addFreshEntity(armorStand);
            arg2.labels.add(armorStand);
         }
      } else {
         TextDisplay obj = (TextDisplay)EntityType.TEXT_DISPLAY.create(arg, EntitySpawnReason.COMMAND);
         obj.snapTo(d2, d3, d, 0.0F, 0.0F);
         arg.addFreshEntity(obj);
         arg2.labels.add(obj);
      }

      updateMineLabels(arg2);
   }

   private static void fillOres(ServerLevel arg, MineArea arg2, Random random, double d) {
      Block[] blocks = new Block[]{
         Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE
      };
      double[] ds = new double[]{0.04, 0.035, 0.025, 0.02, 0.018, 0.012};

      for (int i = arg2.cx - 8; i <= arg2.cx + 8; i++) {
         for (int i2 = arg2.cz - 8; i2 <= arg2.cz + 8; i2++) {
            for (int i3 = arg2.y0 - MINE_DEPTH; i3 <= arg2.y0 - 1; i3++) {
               double d2 = (double)(arg2.y0 - 1 - i3) / MINE_DEPTH;
               BlockState state;
               if (d > 0.0 && random.nextDouble() < d * (1.0 - d2)) {
                  state = Blocks.AIR.defaultBlockState();
               } else {
                  double d3 = random.nextDouble();
                  Block block = null;
                  double d4 = 0.0;

                  for (int i4 = 0; i4 < blocks.length; i4++) {
                     d4 += ds[i4];
                     if (d3 < d4) {
                        block = blocks[i4];
                        break;
                     }
                  }

                  if (block == null) {
                     double d5 = random.nextDouble();
                     block = d5 < 0.35 ? Blocks.GRANITE : (d5 < 0.68 ? Blocks.COBBLESTONE : Blocks.DIORITE);
                  }

                  state = block.defaultBlockState();
               }

               arg.setBlock(new BlockPos(i, i3, i2), state, 3);
            }
         }
      }
   }

   private static void updateMineLabels(MineArea arg) {
      long l = Math.max(0L, arg.refreshAt - serverTicks);
      if (!miningActive) {
         l = arg.refreshAt;
      }

      long l2 = (l + 19L) / 20L;
      String text = String.format(Locale.ROOT, "%02d:%02d", l2 / 60L, l2 % 60L);
      String[] texts = new String[]{
         "§6⚒ Авто-Шахта ⚒",
         "§fСледующая: §d" + arg.tier(),
         "§fОбновление через:",
         "§6" + text
      };
      if (arg.armor) {
         for (int i = 0; i < 4 && i < arg.labels.size(); i++) {
            arg.labels.get(i).setCustomName(Component.literal(texts[i]));
         }
      } else if (!arg.labels.isEmpty()) {
         setTextDisplayText((TextDisplay)arg.labels.get(0), Component.literal(String.join("\n", texts)));
      }
   }

   private static void setTextDisplayText(TextDisplay arg, Component arg2) {
      if (textDisplayAccessor == null) {
         for (Field field : TextDisplay.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == EntityDataAccessor.class) {
               try {
                  field.setAccessible(true);
                  EntityDataAccessor trackedData = (EntityDataAccessor)field.get(null);
                  if (trackedData.serializer() == EntityDataSerializers.COMPONENT) {
                     textDisplayAccessor = trackedData;
                     break;
                  }
               } catch (ReflectiveOperationException reflectiveOperationException) {
                  throw new RuntimeException(reflectiveOperationException);
               }
            }
         }
      }

      arg.getEntityData().set(textDisplayAccessor, arg2);
   }

   private static void teleportPlayer(MinecraftServer minecraftServer, BlockPos arg, float f, float g) {
      hasPrevPacketRotation = false;
      packetIgnoreUntil = serverTicks + 20L;
      minecraftServer.getCommands()
         .performPrefixedCommand(
            minecraftServer.createCommandSourceStack(),
            String.format(
               Locale.ROOT,
               "tp %s %.1f %d %.1f %.0f %.0f",
               playerName,
               arg.getX() + 0.5,
               arg.getY(),
               arg.getZ() + 0.5,
               f,
               g
            )
         );
   }

   private static void setSetting(Module module, String string, Object object) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(string)) {
            if (setting instanceof BoolSetting boolSetting) {
               boolSetting.set((Boolean)object);
            } else if (setting instanceof NumberSetting numberSetting) {
               numberSetting.set(((Number)object).doubleValue());
            } else if (setting instanceof StringSetting stringSetting) {
               stringSetting.set((String)object);
            }
         }
      }
   }

   private static void setModuleEnabled(Minecraft arg, String string, boolean bl) {
      Module module = Jldlc.getInstance().getModuleManager().getByName(string);
      if (module != null) {
         module.setEnabled(bl);
      }
   }

   private static void lockCursor(Minecraft arg) throws Exception {
      for (Field field : MouseHandler.class.getDeclaredFields()) {
         if (field.getName().equals("cursorLocked")) {
            field.setAccessible(true);
            field.setBoolean(arg.mouseHandler, true);
         }
      }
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

   private static void sendCommand(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
