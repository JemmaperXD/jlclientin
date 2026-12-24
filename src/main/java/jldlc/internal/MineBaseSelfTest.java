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
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.StartTick;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.SharedConstants;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.MinecraftServer;

public final class MineBaseSelfTest {
   private static final String STAGES = System.getenv()
      .getOrDefault("JLDLC_BASE_ONLY", "layout,base,buyer,trap");
   private static String playerName;
   private static BlockPos baseOrigin;
   private static BlockPos dumpChest;
   private static BlockPos foodChest;
   private static BlockPos xpChest;
   private static BlockPos craftingTable;
   private static BlockPos homeSpot;
   private static BlockPos feg;
   private static long serverTicks;
   private static long homeTpAt = -1L;
   private static long anarchyTpAt = -1L;
   private static int failures;
   private static int stage;
   private static int stageTicks;
   private static boolean hooked;
   private static int xpBefore;
   private static final List<String> logs = new ArrayList<>();
   private static final InventoryJobRunner jobs = new InventoryJobRunner();
   private static boolean jobActive;
   private static BuyerMenuAutomation buyer;
   private static MinerWalker walker;
   private static final AimEngine usage = new AimEngine();
   private static final SilentAimController walkConfig = new SilentAimController();
   private static boolean walkerActive;
   private static BlockPos trapPos;
   public static int ironRejects = 1;
   private static volatile boolean recipeLoaded;
   private static volatile boolean serverReady = true;
   private static volatile long syncTick;
   public static final List<Item> boughtItems = new ArrayList<>();

   private MineBaseSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      LocalPlayer player = arg.player;
      lockCursor(arg);
      if (i == 1) {
         if (System.getenv("JLDLC_MINE_TRACE") != null) {
            SupplyBaseRoutine.trace = string -> System.out.println("stash " + string);
         }

         setModule("AimAssist", false);
         setModule("FreeLook", false);
         setModule("AutoTotem", false);
         setModule("AutoTool", false);
         command(arg, "gamemode survival");
         command(arg, "effect give @s resistance 1000 4 true");
         command(arg, "effect give @s night_vision 1000 0 true");
         command(arg, "time set day");
         command(arg, "gamerule doDaylightCycle false");
         command(arg, "gamerule doMobSpawning false");
         command(arg, "clear @s");
         if (!hooked) {
            hooked = true;
            ClientTickEvents.START_CLIENT_TICK
               .register(
                  (StartTick)argx -> {
                     if (argx.player != null && stage == 11 && stageTicks % 20 == 0 && System.getenv("JLDLC_MINE_TRACE") != null) {
                        System.out
                           .println(
                              "base test start-tick: use="
                                 + argx.options.keyUse.isDown()
                                 + " screen="
                                 + argx.screen
                                 + " cooldown="
                                 + argx.player.getCooldowns().isOnCooldown(argx.player.getMainHandItem())
                           );
                     }

                     if (jobActive && argx.player != null) {
                        jobs.startTick(argx);
                     }

                     if (walkerActive && argx.player != null) {
                        usage.newTick();
                        walker.startTick(argx, argx.player);
                     }
                  }
               );
         }
      }

      if (i == 5) {
         playerName = player.getName().getString();
         BlockPos pos2 = player.blockPosition();
         IntegratedServer integratedServer = arg.getSingleplayerServer();
         integratedServer.execute(() -> buildBase(integratedServer, pos2));
      }

      if (i == 30) {
         command(arg, "reload");
      }

      if (i >= 40 && !recipeLoaded && i % 20 == 0) {
         IntegratedServer integratedServer2 = arg.getSingleplayerServer();
         integratedServer2.execute(
            () -> {
               boolean var2x = integratedServer2.getRecipeManager()
                  .byKey(
                     ResourceKey.create(
                        Registries.RECIPE, Identifier.fromNamespaceAndPath("flowtest", "xp_bottle")
                     )
                  )
                  .isPresent();
               if (!recipeLoaded && (var2x || i > 1200)) {
                  System.out.println("base test: XP recipe loaded=" + var2x);
                  registerTestCommands(integratedServer2);
                  recipeLoaded = true;
               }
            }
         );
      }

      if (recipeLoaded && i >= 90 && serverReady) {
         stageTicks++;
         switch (stage) {
            case 0:
               enterStage(
                  STAGES.contains("layout")
                     ? 1
                     : (STAGES.contains("base") ? 10 : (STAGES.contains("buyer") ? 20 : 30))
               );
               break;
            case 1:
               onServer(arg, argx -> {
                  Inventory playerInventory = argx.getInventory();
                  playerInventory.clearContent();
                  playerInventory.setItem(4, pickaxe(argx, 1800));
                  playerInventory.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
                  playerInventory.setItem(7, new ItemStack(Items.DIAMOND, 40));
                  playerInventory.setItem(12, new ItemStack(Items.GOLD_INGOT, 30));
                  playerInventory.setItem(20, new ItemStack(Items.REDSTONE, 12));
                  playerInventory.setItem(21, new ItemStack(Items.REDSTONE, 7));
                  playerInventory.setItem(22, new ItemStack(Items.LAPIS_LAZULI, 9));
                  playerInventory.setItem(25, new ItemStack(Items.IRON_INGOT, 3));
                  playerInventory.setItem(26, new ItemStack(Items.COAL, 5));
                  playerInventory.setItem(30, new ItemStack(Items.ANCIENT_DEBRIS, 1));
                  playerInventory.setItem(31, new ItemStack(Items.GRANITE, 33));
                  playerInventory.setItem(33, new ItemStack(Items.RAW_IRON, 4));
                  playerInventory.setItem(34, new ItemStack(Items.GOLDEN_CARROT, 20));
                  playerInventory.setItem(35, new ItemStack(Items.TOTEM_OF_UNDYING));
                  argx.containerMenu.broadcastChanges();
               });
               enterStage(2);
               break;
            case 2:
               if (jobs.busy()) {
                  jobs.endTick(arg, player, Set.of("minecraft:cobblestone", "minecraft:granite"));
               }

               if (stageTicks == 20) {
                  jobActive = true;
                  jobs.layout();
               } else if (stageTicks > 20 && !jobs.busy()) {
                  jobActive = false;
                  Inventory playerInventory2 = player.getInventory();
                  StringBuilder stringBuilder = new StringBuilder();

                  for (int i2 = 0; i2 < 36; i2++) {
                     ItemStack stack = playerInventory2.getItem(i2);
                     stringBuilder.append(i2)
                        .append('=')
                        .append(
                           stack.isEmpty() ? "-" : itemId(stack.getItem()) + "x" + stack.getCount()
                        )
                        .append(' ');
                  }

                  System.out
                     .println(
                        "base test layout: "
                           + stringBuilder
                           + " off="
                           + itemId(player.getOffhandItem().getItem())
                           + "x"
                           + player.getOffhandItem().getCount()
                     );
                  int i3 = InventoryLayoutPlanner.misplaced(playerInventory2, InventoryLayoutPlanner.targets(playerInventory2, player.getOffhandItem()));
                  check(jobs.laidOut(), "layout gave up");
                  check(i3 == 0, "layout misplaced " + i3);
                  check(playerInventory2.getItem(0).is(Items.NETHERITE_PICKAXE), "pickaxe not in slot 0");
                  check(
                     player.getOffhandItem().is(Items.GOLDEN_CARROT),
                     "carrots not in the offhand"
                  );
                  check(
                     InventoryLayoutPlanner.count(playerInventory2, Items.DIAMOND) == 40 && InventoryLayoutPlanner.count(playerInventory2, Items.GOLD_INGOT) == 30,
                     "diamonds/gold lost: "
                        + InventoryLayoutPlanner.count(playerInventory2, Items.DIAMOND)
                        + "/"
                        + InventoryLayoutPlanner.count(playerInventory2, Items.GOLD_INGOT)
                  );
                  check(
                     InventoryLayoutPlanner.count(playerInventory2, Items.COBBLESTONE) == 0 && InventoryLayoutPlanner.count(playerInventory2, Items.GRANITE) == 0,
                     "junk still there"
                  );
                  check(InventoryLayoutPlanner.count(playerInventory2, Items.REDSTONE) >= 1 && InventoryLayoutPlanner.count(playerInventory2, Items.REDSTONE) <= 12, "redstone");
                  check(InventoryLayoutPlanner.count(playerInventory2, Items.TOTEM_OF_UNDYING) == 1, "totem thrown");
                  check(playerInventory2.getItem(32).is(Items.ANCIENT_DEBRIS), "debris not in its slot");
                  snapshot(arg, "minebase-layout");
                  enterStage(STAGES.contains("base") ? 10 : (STAGES.contains("buyer") ? 20 : 30));
               } else if (stageTicks > 600) {
                  check(false, "layout never finished");
                  jobActive = false;
                  jobs.cancel(arg);
                  enterStage(30);
               }
               break;
            case 10:
               onServer(arg, arg2 -> {
                  Inventory var2x = arg2.getInventory();
                  var2x.clearContent();
                  var2x.setItem(0, pickaxe(arg2, 90));

                  for (int var3x = 1; var3x <= 8; var3x++) {
                     var2x.setItem(var3x, new ItemStack(Items.DIAMOND, 64));
                  }

                  var2x.setItem(9, new ItemStack(Items.REDSTONE, 5));
                  var2x.setItem(10, new ItemStack(Items.LAPIS_LAZULI, 3));
                  var2x.setItem(11, new ItemStack(Items.IRON_INGOT, 1));
                  var2x.setItem(12, new ItemStack(Items.COAL, 2));
                  var2x.setItem(13, new ItemStack(Items.GOLD_INGOT, 64));
                  var2x.setItem(14, new ItemStack(Items.GOLD_INGOT, 64));
                  var2x.setItem(15, new ItemStack(Items.GOLD_INGOT, 40));

                  for (int var7x = 16; var7x <= 26; var7x++) {
                     var2x.setItem(var7x, new ItemStack(Items.GOLD_INGOT, 1));
                  }

                  var2x.setItem(27, new ItemStack(Items.DIAMOND, 64));
                  var2x.setItem(28, new ItemStack(Items.DIAMOND, 30));

                  for (int var6x : new int[]{29, 30, 31, 33, 34}) {
                     var2x.setItem(var6x, new ItemStack(Items.DIAMOND, 1));
                  }

                  var2x.setItem(35, new ItemStack(Items.COBBLESTONE, 64));
                  var2x.setItem(32, new ItemStack(Items.ANCIENT_DEBRIS, 3));
                  arg2.getInventory().setItem(40, new ItemStack(Items.GOLDEN_CARROT, 2));
                  arg2.containerMenu.broadcastChanges();
                  xpBefore = countItem(chestAt(arg2.level(), xpChest), Items.EXPERIENCE_BOTTLE);
                  teleport(server(arg), feg);
               });
               enterStage(11);
               break;
            case 11:
               if (stageTicks == 30) {
                  Module module = Jldlc.getInstance().getModuleManager().getByName("AutoMine");
                  AutoMineOverrides.solo = false;
                  AutoMineOverrides.anarchies = "101";
                  setSetting(module, "Анка склада", "an513");
                  setSetting(module, "Команда склада", "home");
                  setSetting(module, "Включать авто-скупку", false);
                  setSetting(module, "Сообщения", true);
                  module.setEnabled(true);
                  System.out.println("base test: AutoMine on");
               } else if (stageTicks > 30) {
                  AutoMine autoMine = (AutoMine)Jldlc.getInstance().getModuleManager().getByName("AutoMine");
                  String text2 = AutoMine.hudStatus();
                  if (stageTicks % 40 == 0) {
                     System.out
                        .println(
                           "base test t="
                              + stageTicks / 20.0
                              + "s "
                              + text2
                              + " pos="
                              + player.blockPosition().toShortString()
                              + " dur="
                              + InventoryLayoutPlanner.pickaxeDurability(player)
                        );
                  }

                  if (stageTicks == 900) {
                     snapshot(arg, "minebase-base");
                  }

                  boolean flag = stageTicks > 200 && !autoMine.debug().startsWith("BASE");
                  if (flag || stageTicks > 4800) {
                     System.out.println("base test: base over: " + text2 + " " + autoMine.debug());
                     autoMine.setEnabled(false);
                     checkAfterBase(arg, player);
                     enterStage(STAGES.contains("buyer") ? 20 : (STAGES.contains("trap") ? 30 : 99));
                  }
               }
               break;
            case 20:
               if (stageTicks == 10) {
                  buyer = new BuyerMenuAutomation();
                  buyer.begin(arg, "/buyer", System.currentTimeMillis());
               } else if (stageTicks > 10) {
                  if (stageTicks == 14) {
                     snapshot(arg, "minebase-buyer");
                  }

                  if (buyer.tick(arg, player, System.currentTimeMillis())) {
                     System.out
                        .println(
                           "base test buyer: ok="
                              + buyer.ok()
                              + " "
                              + buyer.result()
                              + " in "
                              + (stageTicks - 10)
                              + " ticks"
                        );
                     check(buyer.ok(), "buyer: " + buyer.result());
                     onServer(arg, argx -> {
                        for (Item var4x : new Item[]{Items.REDSTONE, Items.LAPIS_LAZULI, Items.COAL, Items.IRON_INGOT}) {
                           check(boughtItems.contains(var4x), "buyer left " + itemId(var4x) + " off");
                        }
                     });
                     enterStage(STAGES.contains("trap") ? 30 : 99);
                  } else if (stageTicks > 400) {
                     check(false, "buyer hung");
                     enterStage(30);
                  }
               }
               break;
            case 30:
               if (stageTicks == 5) {
                  BlockPos pos3 = baseOrigin.offset(-6, 0, -6);
                  onServer(arg, arg3 -> {
                     teleport(server(arg), pos3);
                     arg3.getInventory().setItem(0, pickaxe(arg3, 1500));
                     arg3.getInventory().setSelectedSlot(0);
                  });
                  trapPos = pos3.above();
               } else if (stageTicks == 30) {
                  walker = new MinerWalker();
                  walker.configure(walkConfig, false, false);
                  walker.guard(MineBounds.empty(player.blockPosition()));
                  usage.use(AimModel.profile1());
                  walkerActive = true;
                  BlockPos pos4 = BlockPos.containing(player.getEyePosition());
                  trapPos = pos4;
                  onServer(arg, arg2 -> {
                     ServerLevel var2x = arg2.level();

                     for (Direction var4x : Plane.HORIZONTAL) {
                        var2x.setBlockAndUpdate(pos4.relative(var4x), Blocks.STONE.defaultBlockState());
                        var2x.setBlockAndUpdate(pos4.below().relative(var4x), Blocks.STONE.defaultBlockState());
                     }

                     var2x.setBlockAndUpdate(pos4.above(), Blocks.STONE.defaultBlockState());
                     var2x.setBlockAndUpdate(pos4, Blocks.STONE.defaultBlockState());
                     var2x.setBlockAndUpdate(pos4.below(), Blocks.STONE.defaultBlockState());
                  });
                  System.out.println("base test: stone put in the head at " + pos4.toShortString());
               } else if (stageTicks > 32) {
                  walker.endTick(arg, player, usage);
                  if (stageTicks % 20 == 0) {
                     AABB box = player.getBoundingBox().deflate(0.001);
                     System.out
                        .println(
                           "base test trap: eye="
                              + player.getEyePosition()
                              + " pos="
                              + player.position()
                              + " empty="
                              + arg.level.noCollision(player, box)
                              + " trapped="
                              + MinerWalker.trapped(arg.level, player)
                              + " eyeBlock="
                              + arg.level.getBlockState(BlockPos.containing(player.getEyePosition()))
                              + " insideWall="
                              + player.isInWall()
                        );
                     System.out
                        .println(
                           "base test trap: sel="
                              + player.getInventory().getSelectedSlot()
                              + " main="
                              + player.getMainHandItem()
                              + " using="
                              + player.isUsingItem()
                              + " use="
                              + arg.options.keyUse.isDown()
                              + " attack="
                              + arg.options.keyAttack.isDown()
                              + " screen="
                              + arg.screen
                              + " hit="
                              + arg.hitResult.getType()
                              + " "
                              + walker.action()
                              + " status="
                              + walker.status()
                        );
                  }

                  boolean flag2 = arg.level.getBlockState(trapPos).isAir() && arg.level.getBlockState(trapPos.below()).isAir();
                  if (flag2) {
                     System.out.println("base test: dug out in " + (stageTicks - 30) + " ticks");
                     check(stageTicks - 30 <= 40, "dig-out slow: " + (stageTicks - 30) + " ticks");
                     walkerActive = false;
                     walker.stop(arg);
                     enterStage(99);
                  } else if (stageTicks > 200) {
                     check(false, "never dug out of " + trapPos.toShortString());
                     walkerActive = false;
                     walker.stop(arg);
                     enterStage(99);
                  }
               }
               break;
            default:
               for (String text : logs) {
                  System.out.println("base log " + text);
               }

               System.out
                  .println(
                     "base test "
                        + (failures == 0 ? "PASS" : "FAIL (" + failures + ")")
                  );
               return true;
         }

         return false;
      } else {
         return false;
      }
   }

   private static void enterStage(int i) {
      stage = i;
      stageTicks = 0;
   }

   private static void checkAfterBase(Minecraft arg, LocalPlayer arg2) {
      Inventory playerInventory = arg2.getInventory();
      int i = InventoryLayoutPlanner.pickaxeDurability(arg2);
      System.out
         .println(
            "base test: dur="
               + i
               + " diamonds="
               + InventoryLayoutPlanner.count(playerInventory, Items.DIAMOND)
               + " gold="
               + InventoryLayoutPlanner.count(playerInventory, Items.GOLD_INGOT)
               + " carrots="
               + InventoryLayoutPlanner.food(arg2)
               + " bottles="
               + InventoryLayoutPlanner.count(playerInventory, Items.EXPERIENCE_BOTTLE)
         );
      check(i >= 1500, "pickaxe not repaired: " + i);
      check(playerInventory.getItem(0).is(Items.NETHERITE_PICKAXE), "pickaxe not back in slot 0");
      check(InventoryLayoutPlanner.food(arg2) == 64, "carrots " + InventoryLayoutPlanner.food(arg2) + " (want 64)");
      check(arg2.getOffhandItem().is(Items.GOLDEN_CARROT), "carrots not in the offhand");
      check(
         InventoryLayoutPlanner.count(playerInventory, Items.DIAMOND) >= 16 && InventoryLayoutPlanner.count(playerInventory, Items.DIAMOND) < 34,
         "diamonds kept " + InventoryLayoutPlanner.count(playerInventory, Items.DIAMOND)
      );
      check(InventoryLayoutPlanner.count(playerInventory, Items.ANCIENT_DEBRIS) == 0, "debris not dumped " + InventoryLayoutPlanner.count(playerInventory, Items.ANCIENT_DEBRIS));
      check(playerInventory.getItem(32).is(Items.GOLD_INGOT), "debris slot holds " + playerInventory.getItem(32));
      check(
         InventoryLayoutPlanner.count(playerInventory, Items.REDSTONE) == 5,
         "redstone "
            + InventoryLayoutPlanner.count(playerInventory, Items.REDSTONE)
            + " (want all 5)"
      );
      check(InventoryLayoutPlanner.count(playerInventory, Items.COBBLESTONE) == 0, "junk wasn't thrown before the trip");
      check(InventoryLayoutPlanner.count(playerInventory, Items.DIAMOND_BLOCK) == 0 && InventoryLayoutPlanner.count(playerInventory, Items.GOLD_BLOCK) == 0, "blocks not dumped");
      onServer(
         arg,
         argx -> {
            ServerLevel world = argx.level();
            Container var2x = chestAt(world, dumpChest);
            int var3x = countItem(var2x, Items.DIAMOND_BLOCK);
            int i2 = countItem(var2x, Items.GOLD_BLOCK);
            int i3 = countItem(var2x, Items.ANCIENT_DEBRIS);
            int i4 = 0;

            for (int i5 = 0; i5 < var2x.getContainerSize(); i5++) {
               ItemStack stack = var2x.getItem(i5);
               if (!stack.isEmpty()
                  && !stack.is(Items.DIAMOND_BLOCK)
                  && !stack.is(Items.GOLD_BLOCK)
                  && !stack.is(Items.ANCIENT_DEBRIS)) {
                  i4 += stack.getCount();
               }
            }

            int i6 = world.getEntitiesOfClass(ItemEntity.class, new AABB(dumpChest).inflate(16.0), argxx -> true).size();
            int i7 = countItem(chestAt(world, xpChest), Items.EXPERIENCE_BOTTLE);
            System.out
               .println(
                  "base test chests: dump diamond_block="
                     + var3x
                     + " gold_block="
                     + i2
                     + " debris="
                     + i3
                     + " other="
                     + i4
                     + " | dropped at the base "
                     + i6
                     + " | xp "
                     + xpBefore
                     + " -> "
                     + i7
                     + " | food left "
                     + countItem(chestAt(world, foodChest), Items.GOLDEN_CARROT)
               );
            check(var3x >= 40, "diamond blocks in the dump " + var3x);
            check(i2 >= 3, "gold blocks in the dump " + i2);
            check(i3 == 3, "debris in the dump " + i3);
            check(i4 == 0, "something else than blocks in the dump: " + i4);
            check(i6 == 0, "items thrown out at the stash: " + i6);
            check(i7 > xpBefore, "no XP crafted into the XP chest");
            check(countItem(chestAt(world, foodChest), Items.GOLDEN_CARROT) == 66, "carrots taken wrong");
         }
      );
   }

   private static void buildBase(MinecraftServer minecraftServer, BlockPos arg) {
      ServerLevel world = minecraftServer.overworld();
      baseOrigin = arg.offset(0, 0, 200);
      feg = arg.offset(4, 0, 4);

      for (int i = (baseOrigin.getX() >> 4) - 2; i <= (baseOrigin.getX() >> 4) + 2; i++) {
         for (int i2 = (baseOrigin.getZ() >> 4) - 2; i2 <= (baseOrigin.getZ() >> 4) + 2; i2++) {
            world.getChunk(i, i2);
            world.setChunkForced(i, i2, true);
         }
      }

      for (int i4 = -12; i4 <= 12; i4++) {
         for (int i5 = -12; i5 <= 12; i5++) {
            world.setBlock(baseOrigin.offset(i4, -1, i5), Blocks.STONE.defaultBlockState(), 3);

            for (int i3 = 0; i3 <= 4; i3++) {
               world.setBlock(baseOrigin.offset(i4, i3, i5), Blocks.AIR.defaultBlockState(), 3);
            }
         }
      }

      dumpChest = baseOrigin.offset(1, 0, 0);
      foodChest = baseOrigin.offset(4, 0, 0);
      xpChest = baseOrigin.offset(7, 0, 0);
      craftingTable = baseOrigin.offset(8, 0, 0);
      homeSpot = baseOrigin.offset(3, 0, -4);
      BlockPos pos2 = baseOrigin.offset(-3, 0, 0);

      for (BlockPos pos : new BlockPos[]{dumpChest, foodChest, xpChest, pos2}) {
         world.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
      }

      world.setBlock(craftingTable, Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
      placeSign(world, dumpChest.north(), "Сброс");
      placeSign(world, foodChest.north(), "Золотая", "морковь");
      placeSign(world, xpChest.north(), "§lОпыт");
      placeSign(world, pos2.north(), "Разное");
      Container inventory = chestAt(world, foodChest);
      inventory.setItem(3, new ItemStack(Items.GOLDEN_CARROT, 64));
      inventory.setItem(5, new ItemStack(Items.GOLDEN_CARROT, 64));
      Container inventory2 = chestAt(world, xpChest);

      for (int i6 = 0; i6 < 3; i6++) {
         inventory2.setItem(i6 * 2, new ItemStack(Items.EXPERIENCE_BOTTLE, 64));
      }

      chestAt(world, pos2).setItem(0, new ItemStack(Items.DIRT, 10));
      writeDatapack(minecraftServer);
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)minecraftServerx -> {
               serverTicks++;
               ServerPlayer player = minecraftServerx.getPlayerList().getPlayerByName(playerName);
               if (player != null) {
                  if (anarchyTpAt >= 0L && serverTicks >= anarchyTpAt) {
                     anarchyTpAt = -1L;
                     teleport(minecraftServerx, baseOrigin.offset(0, 0, -70));
                     logs.add("t=" + serverTicks / 20.0 + " /an513");
                  }

                  if (homeTpAt >= 0L && serverTicks >= homeTpAt) {
                     homeTpAt = -1L;
                     teleport(minecraftServerx, homeSpot);
                     logs.add("t=" + serverTicks / 20.0 + " /home");
                  }

                  if (System.getenv("JLDLC_MINE_TRACE") != null
                     && player.containerMenu instanceof CraftingMenu var2x
                     && serverTicks % 5L == 0L) {
                     StringBuilder stringBuilder = new StringBuilder("[");

                     for (Slot var5x : var2x.getInputGridSlots()) {
                        stringBuilder.append(var5x.getItem().getCount())
                           .append(var5x.getItem().isEmpty() ? "" : itemId(var5x.getItem().getItem()).substring(0, 2))
                           .append(' ');
                     }

                     System.out
                        .println(
                           "srv grid "
                              + stringBuilder
                              + "] out="
                              + var2x.getResultSlot().getItem()
                              + " rev="
                              + var2x.getStateId()
                              + " t="
                              + serverTicks
                        );
                  }
               }
            }
         );
   }

   private static void registerTestCommands(MinecraftServer minecraftServer) {
      CommandDispatcher commandDispatcher = minecraftServer.getCommands().getDispatcher();
      commandDispatcher.register((LiteralArgumentBuilder)Commands.literal("an513").executes(commandContext -> {
         anarchyTpAt = serverTicks + 30L;
         return 1;
      }));
      commandDispatcher.register((LiteralArgumentBuilder)Commands.literal("home").executes(commandContext -> {
         ServerPlayer var1x = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
         var1x.sendSystemMessage(Component.literal("§c[⚡] Телепортация! §fПеремещение через §a3 сек"));
         homeTpAt = serverTicks + 60L;
         return 1;
      }));
      commandDispatcher.register((LiteralArgumentBuilder)Commands.literal("buyer").executes(commandContext -> {
         ServerPlayer var1x = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
         var1x.openMenu(new SimpleMenuProvider((i, arg, arg2) -> buyerMenu(i, arg), Component.literal("Скупщик")));
         return 1;
      }));
      ServerPlayer player = minecraftServer.getPlayerList().getPlayerByName(playerName);
      if (player != null) {
         minecraftServer.getPlayerList().sendPlayerPermissionLevel(player);
      }
   }

   private static void writeDatapack(MinecraftServer minecraftServer) {
      try {
         Path path = minecraftServer.getWorldPath(LevelResource.DATAPACK_DIR).resolve("flowtest");
         Files.createDirectories(path.resolve("data/flowtest/recipe"));
         int i = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA).major();
         Files.writeString(
            path.resolve("pack.mcmeta"),
            "{\"pack\":{\"description\":\"test\",\"min_format\":"
               + i
               + ",\"max_format\":"
               + i
               + "}}",
            StandardCharsets.UTF_8
         );
         Files.writeString(
            path.resolve("data/flowtest/recipe/xp_bottle.json"),
            "{\"type\":\"minecraft:crafting_shaped\",\"category\":\"misc\",\"pattern\":[\" N \",\"NDN\",\" N \"],\"key\":{\"N\":\"minecraft:gold_nugget\",\"D\":\"minecraft:diamond\"},\"result\":{\"id\":\"minecraft:experience_bottle\",\"count\":5}}",
            StandardCharsets.UTF_8
         );
         System.out.println("base test: datapack format " + i + " at " + path);
      } catch (Exception exception) {
         System.out.println("base test: no datapack: " + exception);
      }
   }

   private static ChestMenu buyerMenu(int i, Inventory arg) {
      final SimpleContainer simpleInventory = new SimpleContainer(27);
      ItemStack stack = new ItemStack(Items.LAPIS_LAZULI);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal("§9Шахтёр"));
      simpleInventory.setItem(11, new ItemStack(Items.WHEAT));
      simpleInventory.setItem(13, stack);
      simpleInventory.setItem(15, new ItemStack(Items.ROTTEN_FLESH));
      boughtItems.clear();
      boughtItems.add(Items.LAPIS_LAZULI);
      return new ChestMenu(MenuType.GENERIC_9x3, i, arg, simpleInventory, 3) {
         private boolean unlocked;

         public void clicked(int i, int j, ClickType argx, Player arg2) {
            if (i >= 0 && i < 27) {
               if (this.unlocked) {
                  ItemStack stack2 = simpleInventory.getItem(i);
                  if (argx == ClickType.THROW && !stack2.isEmpty()) {
                     if (stack2.is(Items.IRON_INGOT) && MineBaseSelfTest.ironRejects-- > 0) {
                        return;
                     }

                     if (MineBaseSelfTest.boughtItems.contains(stack2.getItem())) {
                        MineBaseSelfTest.boughtItems.remove(stack2.getItem());
                     } else {
                        MineBaseSelfTest.boughtItems.add(stack2.getItem());
                     }

                     simpleInventory.setItem(i, MineBaseSelfTest.pricedItem(stack2.getItem()));
                  }
               } else {
                  if (i == 13 && argx == ClickType.PICKUP) {
                     this.unlocked = true;
                     simpleInventory.clearContent();
                     Item[] items = new Item[]{Items.REDSTONE, Items.LAPIS_LAZULI, Items.COAL, Items.IRON_INGOT};

                     for (int i2 = 0; i2 < items.length; i2++) {
                        simpleInventory.setItem(10 + i2 * 2, MineBaseSelfTest.pricedItem(items[i2]));
                     }
                  }
               }
            }
         }
      };
   }

   public static ItemStack pricedItem(Item arg) {
      ItemStack stack = new ItemStack(arg);
      boolean flag = boughtItems.contains(arg);
      stack.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.literal("§7Цена: 1¢"),
               Component.literal(
                  flag
                     ? "§6[Q] §fавто-скупка: §aвключена"
                     : "§6[Q] §fавто-скупка: §cвыключена"
               )
            )
         )
      );
      return stack;
   }

   private static void placeSign(ServerLevel arg, BlockPos arg2, String... strings) {
      arg.setBlock(arg2, (BlockState)Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH), 3);
      if (arg.getBlockEntity(arg2) instanceof SignBlockEntity signBlock) {
         SignText signText = new SignText();

         for (int i = 0; i < strings.length; i++) {
            signText = signText.setMessage(i, Component.literal(strings[i]));
         }

         signBlock.setText(signText, true);
         arg.sendBlockUpdated(arg2, arg.getBlockState(arg2), arg.getBlockState(arg2), 3);
      }
   }

   private static Container chestAt(ServerLevel arg, BlockPos arg2) {
      return (ChestBlockEntity)arg.getBlockEntity(arg2);
   }

   private static int countItem(Container arg, Item arg2) {
      int i = 0;

      for (int i2 = 0; i2 < arg.getContainerSize(); i2++) {
         if (arg.getItem(i2).is(arg2)) {
            i += arg.getItem(i2).getCount();
         }
      }

      return i;
   }

   private static ItemStack pickaxe(ServerPlayer arg, int i) {
      ItemStack stack = new ItemStack(Items.NETHERITE_PICKAXE);
      Registry registry = arg.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      stack.enchant(registry.getOrThrow(Enchantments.EFFICIENCY), 5);
      stack.enchant(registry.getOrThrow(Enchantments.MENDING), 1);
      stack.setDamageValue(stack.getMaxDamage() - i);
      return stack;
   }

   private static void teleport(MinecraftServer minecraftServer, BlockPos arg) {
      minecraftServer.getCommands()
         .performPrefixedCommand(
            minecraftServer.createCommandSourceStack(),
            String.format(
               Locale.ROOT,
               "tp %s %.1f %d %.1f 0 10",
               playerName,
               arg.getX() + 0.5,
               arg.getY(),
               arg.getZ() + 0.5
            )
         );
   }

   private static MinecraftServer server(Minecraft arg) {
      return arg.getSingleplayerServer();
   }

   private static void onServer(Minecraft arg, Consumer<ServerPlayer> consumer) {
      IntegratedServer integratedServer = arg.getSingleplayerServer();
      serverReady = false;
      integratedServer.execute(() -> {
         ServerPlayer var2x = integratedServer.getPlayerList().getPlayerByName(playerName);
         if (var2x != null) {
            consumer.accept(var2x);
         }

         syncTick = serverTicks;
         serverReady = true;
      });
   }

   private static String itemId(Item arg) {
      return BuiltInRegistries.ITEM.getKey(arg).getPath();
   }

   private static void check(boolean bl, String string) {
      if (!bl) {
         failures++;
         System.out.println("base test check failed: " + string);
      }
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

   private static void setModule(String string, boolean bl) {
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

   private static void snapshot(Minecraft arg, String string) {
      Screenshot.grab(arg.gameDirectory, "jldlc-" + string + ".png", arg.getMainRenderTarget(), 1, argx -> {});
   }

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }
}
