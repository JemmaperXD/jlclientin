package jldlc.internal;

import jldlc.modules.player.FastUse;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.phys.HitResult.Type;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.world.level.ClipContext.Fluid;

public final class SupplyBaseRoutine {
   private static final String qsx = "dump";
   private static final String qsy = "food";
   private static final String qsz = "xp";
   private static final double qta = 4.3;
   private static final long qtb = 75000L;
   private static final long qtc = 160000L;
   private static final long qtd = 360000L;
   private static final int qte = 10;
   private static final int qtf = 2;
   private static final int qtg = 24;
   public static volatile Consumer<String> trace;
   public int repairTo = 1500;
   public int xpStock = 576;
   public Set<String> junk = Set.of();
   private final MinerWalker walker = new MinerWalker();
   private final CraftingQueue crafting = new CraftingQueue();
   private final Map<BlockPos, String> knownChests = new HashMap<>();
   private final ArrayDeque<BlockPos> scanQueue = new ArrayDeque<>();
   private Consumer<String> notesListener = string -> {};
   private SupplyPhase state = SupplyPhase.DONE;
   private long stateSince;
   private long sinceBegin;
   private BlockPos dumpChest;
   private BlockPos foodChest;
   private BlockPos xpChest;
   private BlockPos craftingTable;
   private int xpInChest = -1;
   private boolean craftXp;
   private boolean repairFailed;
   private long repairFailedAt;
   private String statusText = "";
   private BlockPos containerTarget;
   private int openPhase;
   private long phaseSince;
   private int retries;
   private Object lookToken;
   private boolean phaseStarted;
   private int clickBudget;
   private int repairPhase;
   private int pickaxeSlot;
   private long lastProgress;
   private int bestDurability;
   private long lastImproved;
   private long aimSince;
   private boolean holdingUse;
   private boolean outOfBottles;
   private long repairStart;
   private int restockTrips;
   private int craftRounds;

   public SupplyBaseRoutine() {
      this.walker.target(arg -> false);
   }

   public void notes(Consumer<String> consumer) {
      this.notesListener = consumer;
   }

   public MinerWalker walker() {
      return this.walker;
   }

   public boolean repairFailed() {
      if (this.repairFailed && System.currentTimeMillis() - this.repairFailedAt > 600000L) {
         this.repairFailed = false;
      }

      return this.repairFailed;
   }

   public String status() {
      return this.statusText;
   }

   public boolean running() {
      return this.state != SupplyPhase.DONE;
   }

   public boolean canPause() {
      return this.containerTarget == null && this.repairPhase == 0 && this.state != SupplyPhase.LAYOUT;
   }

   public void begin(long l) {
      this.sinceBegin = l;
      this.dumpChest = null;
      this.foodChest = null;
      this.xpChest = null;
      this.craftingTable = null;
      this.xpInChest = -1;
      this.craftXp = false;
      this.containerTarget = null;
      this.scanQueue.clear();
      this.repairPhase = 0;
      this.outOfBottles = false;
      this.repairStart = 0L;
      this.restockTrips = 0;
      this.craftRounds = 0;
      this.enterState(SupplyPhase.FIND, l);
   }

   public void forget() {
      this.knownChests.clear();
      this.repairFailed = false;
   }

   public void stop(Minecraft arg) {
      this.walker.stop(arg);
      this.releaseUseKey(arg);
      if (arg.player != null && arg.screen instanceof AbstractContainerScreen) {
         arg.player.closeContainer();
      }

      this.state = SupplyPhase.DONE;
      this.containerTarget = null;
   }

   public void startTick(Minecraft arg, LocalPlayer arg2) {
      if (this.state == SupplyPhase.REPAIR && this.repairPhase == 3 && arg2.getMainHandItem().is(Items.EXPERIENCE_BOTTLE) && arg.screen == null && lookingAtSurface(arg)) {
         this.walker.releaseKeys(arg);
         arg.options.keyUse.setDown(true);
         this.holdingUse = true;
      } else {
         this.releaseUseKey(arg);
         if (this.containerTarget != null && this.openPhase == 0) {
            this.walker.startTick(arg, arg2);
         } else {
            this.walker.releaseKeys(arg);
         }
      }
   }

   public RoutineStatus tick(Minecraft arg, LocalPlayer arg2, InventoryJobRunner arg3, AimEngine arg4, LookCallback arg5, long l) {
      if (this.state == SupplyPhase.DONE) {
         return RoutineStatus.DONE;
      } else if (l - this.stateSince > (this.state == SupplyPhase.REPAIR ? 160000L : 75000L)) {
         this.notesListener.accept("Склад: «" + quv(this.state) + "» не успел, дальше");
         this.closeScreen(arg);
         this.walker.stop(arg);
         this.releaseUseKey(arg);
         this.containerTarget = null;
         if (this.state == SupplyPhase.REPAIR) {
            this.repairPhase = 0;
            this.outOfBottles = false;
            if (arg2.getOffhandItem().is(ItemTags.PICKAXES) && !arg3.busy()) {
               arg3.swaps(this.pickaxeSlot, 40);
            }
         }

         this.advanceState(l);
         return RoutineStatus.RUNNING;
      } else {
         Inventory playerInventory = arg2.getInventory();
         boolean flag = this.containerTarget == null;
         switch (this.state) {
            case FIND:
               this.statusText = "Склад: ищу сундуки";
               if (l - this.sinceBegin >= 1500L) {
                  this.findChests(arg.level, arg2);
                  if (this.dumpChest != null && this.foodChest != null && this.xpChest != null) {
                     this.advanceState(l);
                  } else if (l - this.stateSince > 4000L) {
                     this.collectCandidates(arg.level, arg2);
                     this.enterState(SupplyPhase.SCAN, l);
                  }
               }
               break;
            case SCAN:
               this.statusText = "Склад: смотрю сундуки";
               BlockPos pos = this.scanQueue.peek();
               if (pos == null) {
                  if (this.dumpChest == null && this.foodChest == null && this.xpChest == null) {
                     this.notesListener
                        .accept(
                           "Не нашёл сундуки склада (таблички «сброс», «золотая морковь», «опыт»)"
                        );
                     this.stop(arg);
                     return RoutineStatus.FAILED;
                  }

                  this.note("не нашёл: " + this.quw());
                  this.advanceState(l);
               } else {
                  int i8 = this.openChest(arg, arg2, arg4, arg5, pos, l);
                  if (i8 != 0) {
                     if (i8 > 0) {
                        String text2 = role(arg.screen.getTitle().getString());
                        if (text2 != null) {
                           this.knownChests.put(pos, text2);
                           this.rememberChest(text2, pos, arg2);
                        }

                        this.closeScreen(arg);
                     }

                     this.containerTarget = null;
                     this.scanQueue.poll();
                  }
               }
               break;
            case JUNK:
               this.advanceState(l);
               break;
            case COMPACT:
               this.statusText = "Склад: стакаю алмазы и золото";
               if (!arg3.busy()) {
                  if (!this.phaseStarted) {
                     this.phaseStarted = true;
                     arg3.compact();
                  } else {
                     this.advanceState(l);
                  }
               }
               break;
            case XP_LOOK:
               this.statusText = "Склад: смотрю опыт";
               if (this.xpChest == null) {
                  this.craftXp = this.needsRepair(arg2);
                  this.advanceState(l);
               } else {
                  int i7 = this.openChest(arg, arg2, arg4, arg5, this.xpChest, l);
                  if (i7 < 0) {
                     this.note("не открылся сундук «опыт»");
                     this.containerTarget = null;
                     this.craftXp = this.needsRepair(arg2);
                     this.advanceState(l);
                  } else if (i7 > 0 && this.screenReady(arg, arg2, l) && this.checkXpChest(arg, arg2)) {
                     this.finishChest(arg, l);
                  }
               }
               break;
            case CRAFT:
               this.statusText = this.craftXp
                  ? "Склад: крафчу опыт и блоки"
                  : "Склад: крафчу блоки";
               if (this.craftingTable != null && (this.phaseStarted || this.needsCrafting(playerInventory) || this.craftXp)) {
                  int i6 = this.openChest(arg, arg2, arg4, arg5, this.craftingTable, l);
                  if (i6 < 0) {
                     this.note("не открылся верстак");
                     this.containerTarget = null;
                     this.advanceState(l);
                  } else if (i6 > 0) {
                     if (arg.screen instanceof CraftingScreen craftingScreen) {
                        if (!this.phaseStarted) {
                           this.phaseStarted = true;
                           if (this.craftXp) {
                              this.craftRounds++;
                           }

                           this.crafting.plan(this.craftXp, this.goldTarget(playerInventory));
                        }

                        CraftingMenu craftingScreen2 = (CraftingMenu)craftingScreen.getMenu();
                        if (this.crafting.tick(arg, arg2, craftingScreen2)) {
                           for (String text : this.crafting.notes()) {
                              this.note(text);
                           }

                           CraftingQueue.putBack(arg, arg2, craftingScreen2, -1);
                           this.finishChest(arg, l);
                        }
                     } else {
                        this.note("это не верстак");
                        this.finishChest(arg, l);
                     }
                  }
               } else {
                  if (this.craftingTable == null && this.craftXp) {
                     this.note("нет верстака у сундука «опыт»");
                  }

                  this.advanceState(l);
               }
               break;
            case XP_TAKE:
               this.statusText = "Склад: беру опыт";
               if (this.xpChest != null && (this.phaseStarted || this.needsRepair(arg2) && this.xpInChest != 0 && InventoryLayoutPlanner.count(playerInventory, Items.EXPERIENCE_BOTTLE) < this.qux(arg2))) {
                  int i5 = this.openChest(arg, arg2, arg4, arg5, this.xpChest, l);
                  if (i5 < 0) {
                     this.containerTarget = null;
                     this.advanceState(l);
                  } else if (i5 > 0 && this.screenReady(arg, arg2, l) && this.takeItems(arg, arg2, Items.EXPERIENCE_BOTTLE, this.qux(arg2))) {
                     this.xpInChest = this.countIn(arg, arg2, Items.EXPERIENCE_BOTTLE);
                     this.finishChest(arg, l);
                  }
               } else {
                  this.advanceState(l);
               }
               break;
            case REPAIR:
               if (this.repairStart == 0L) {
                  this.repairStart = l;
               }

               this.statusText = "Склад: чиню кирку"
                  + (this.repairPhase == 3 ? " (FastUse)" : "")
                  + " · "
                  + Math.max(0, InventoryLayoutPlanner.pickaxeDurability(arg2))
                  + " / "
                  + this.repairTo;
               if (this.repairStep(arg, arg2, arg3, arg5, l)) {
                  this.finishRepair(arg2, l);
               }
               break;
            case XP_STORE:
               this.statusText = "Склад: убираю опыт";
               if (this.xpChest != null && (this.phaseStarted || InventoryLayoutPlanner.count(playerInventory, Items.EXPERIENCE_BOTTLE) != 0)) {
                  int i4 = this.openChest(arg, arg2, arg4, arg5, this.xpChest, l);
                  if (i4 < 0) {
                     this.containerTarget = null;
                     this.advanceState(l);
                  } else if (i4 > 0 && this.screenReady(arg, arg2, l) && this.storeItems(arg, arg2, argx -> argx.is(Items.EXPERIENCE_BOTTLE))) {
                     this.finishChest(arg, l);
                  }
               } else {
                  this.advanceState(l);
               }
               break;
            case DUMP:
               this.statusText = "Склад: складываю в сброс";
               if (this.dumpChest != null && (this.phaseStarted || qvx(playerInventory))) {
                  int i3 = this.openChest(arg, arg2, arg4, arg5, this.dumpChest, l);
                  if (i3 < 0) {
                     this.note("не открылся сундук «сброс»");
                     this.containerTarget = null;
                     this.advanceState(l);
                  } else if (i3 > 0 && this.screenReady(arg, arg2, l) && this.dumpItems(arg, arg2)) {
                     this.finishChest(arg, l);
                  }
               } else {
                  this.advanceState(l);
               }
               break;
            case FOOD_PREP:
               label253:
               if (!arg3.busy()) {
                  int i2 = InventoryLayoutPlanner.emptySlot(playerInventory);
                  if (!this.phaseStarted) {
                     log(
                        "food prep: off="
                           + arg2.getOffhandItem()
                           + " inInv="
                           + InventoryLayoutPlanner.find(playerInventory, Items.GOLDEN_CARROT)
                           + " empty="
                           + i2
                           + " food="
                           + InventoryLayoutPlanner.food(arg2)
                     );
                     this.phaseStarted = true;
                     if (this.foodChest != null
                        && InventoryLayoutPlanner.food(arg2) < 64
                        && arg2.getOffhandItem().is(Items.GOLDEN_CARROT)
                        && InventoryLayoutPlanner.find(playerInventory, Items.GOLDEN_CARROT) < 0
                        && i2 >= 0) {
                        arg3.swaps(i2, 40);
                        break label253;
                     }
                  }

                  this.advanceState(l);
               }
               break;
            case FOOD:
               this.statusText = "Склад: беру золотую морковь";
               if (this.foodChest != null && (this.phaseStarted || InventoryLayoutPlanner.food(arg2) < 64)) {
                  int i = this.openChest(arg, arg2, arg4, arg5, this.foodChest, l);
                  if (i < 0) {
                     this.note("не открылся сундук «золотая морковь»");
                     this.containerTarget = null;
                     this.advanceState(l);
                  } else if (i > 0 && this.screenReady(arg, arg2, l) && this.takeFood(arg, arg2)) {
                     this.finishChest(arg, l);
                  }
               } else {
                  this.advanceState(l);
               }
               break;
            case LAYOUT:
               this.statusText = "Склад: раскладываю инвентарь";
               if (!arg3.busy()) {
                  if (arg.screen != null) {
                     this.closeScreen(arg);
                  } else if (!this.phaseStarted) {
                     this.phaseStarted = true;
                     arg3.layout();
                  } else {
                     if (playerInventory.getItem(0).is(ItemTags.PICKAXES)) {
                        playerInventory.setSelectedSlot(0);
                     }

                     this.advanceState(l);
                  }
               }
         }

         if (this.state == SupplyPhase.DONE) {
            this.walker.stop(arg);
            return RoutineStatus.DONE;
         } else {
            if (this.containerTarget != null && this.openPhase == 0) {
               this.walker.endTick(arg, arg2, arg4);
            } else if ((this.state != SupplyPhase.REPAIR || this.repairPhase < 1) && (flag || this.openPhase != 1)) {
               arg5.lookAt(arg, arg2, null, null);
            }

            return RoutineStatus.RUNNING;
         }
      }
   }

   static void log(String string) {
      Consumer consumer = trace;
      if (consumer != null) {
         consumer.accept(string);
      }
   }

   private void enterState(SupplyPhase arg, long l) {
      log("step " + arg);
      this.state = arg;
      this.stateSince = l;
      this.phaseStarted = false;
      this.clickBudget = 0;
   }

   private void advanceState(long l) {
      this.closeScreen(Minecraft.getInstance());
      this.containerTarget = null;
      SupplyPhase[] qsts = SupplyPhase.values();
      this.enterState(qsts[Math.min(qsts.length - 1, this.state.ordinal() + 1)], l);
      if (this.state == SupplyPhase.SCAN) {
         this.enterState(SupplyPhase.JUNK, l);
      }
   }

   private void note(String string) {
      this.notesListener.accept("Склад: " + string);
   }

   private static String quv(SupplyPhase arg) {
      return switch (arg) {
         case FIND, SCAN -> "поиск сундуков";
         case JUNK -> "мусор";
         case COMPACT -> "стаки";
         case XP_LOOK, XP_TAKE -> "опыт";
         case CRAFT -> "крафт";
         case REPAIR -> "починка";
         case XP_STORE -> "убрать опыт";
         case DUMP -> "сброс";
         case FOOD_PREP, FOOD -> "морковь";
         case LAYOUT -> "раскладка";
         case DONE -> "готово";
      };
   }

   private String quw() {
      ArrayList list = new ArrayList();
      if (this.dumpChest == null) {
         list.add("сброс");
      }

      if (this.foodChest == null) {
         list.add("морковь");
      }

      if (this.xpChest == null) {
         list.add("опыт");
      }

      if (this.craftingTable == null) {
         list.add("верстак");
      }

      return String.join(", ", list);
   }

   public boolean needsRepair(LocalPlayer arg) {
      int i = InventoryLayoutPlanner.pickaxeDurability(arg);
      return i >= 0 && i < this.repairTo && !this.repairFailed();
   }

   private int qux(LocalPlayer arg) {
      int i = Math.max(0, InventoryLayoutPlanner.pickaxeDurability(arg));
      return Math.max(64, Math.min(768, (this.repairTo - i) / 10 + 32));
   }

   // $VF: One or more variable merging failures!
   // $VF: Could not properly define all variable types!
   // Please report this to the Vineflower issue tracker, lookAt https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private void findChests(Level arg, LocalPlayer arg2) {
      BlockPos pos = arg2.blockPosition();
      double[] ds = new double[]{Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
      BlockPos[] pos2 = new BlockPos[3];

      for (int i = pos.getX() - 24 >> 4; i <= pos.getX() + 24 >> 4; i++) {
         for (int i2 = pos.getZ() - 24 >> 4; i2 <= pos.getZ() + 24 >> 4; i2++) {
            LevelChunk worldChunk = arg.getChunk(i, i2);

            for (BlockEntity block : (Iterable<BlockEntity>)(new ArrayList(worldChunk.getBlockEntities().values()))) {
               if (block instanceof SignBlockEntity signBlock && block.getBlockPos().closerThan(pos, 24.0)) {
                  String text = signText(signBlock);
                  String text2 = role(text);
                  if (text2 != null) {
                     BlockPos pos3 = chestBehindSign(arg, signBlock.getBlockPos(), arg.getBlockState(signBlock.getBlockPos()));
                     closerChest(text2, pos3, pos, pos2, ds);
                  }
               }
            }
         }
      }

      Iterable<Entity> list = arg instanceof ClientLevel ? ((ClientLevel)arg).entitiesForRendering() : List.of();
      for (Entity entity : list) {
         if (entity != arg2 && entity.blockPosition().closerThan(pos, 24.0)) {
            List list2 = MineBoardReader.lines(entity);
            if (!list2.isEmpty()) {
               String text3 = role(String.join(" ", list2));
               if (text3 != null) {
                  closerChest(text3, nearestChest(arg, entity.blockPosition(), 2), pos, pos2, ds);
               }
            }
         }
      }

      for (Entry entry : this.knownChests.entrySet()) {
         if (isStorage(arg.getBlockState((BlockPos)entry.getKey())) && ((BlockPos)entry.getKey()).closerThan(pos, 24.0)) {
            closerChest((String)entry.getValue(), (BlockPos)entry.getKey(), pos, pos2, ds);
         }
      }

      if (pos2[0] != null) {
         this.dumpChest = pos2[0];
      }

      if (pos2[1] != null) {
         this.foodChest = pos2[1];
      }

      if (pos2[2] != null) {
         this.xpChest = pos2[2];
      }

      this.craftingTable = this.xpChest != null ? findNearby(arg, this.xpChest, 6, Blocks.CRAFTING_TABLE) : null;
      if (this.craftingTable == null) {
         this.craftingTable = findNearby(arg, pos, 12, Blocks.CRAFTING_TABLE);
      }
   }

   public boolean atHome(Level arg, LocalPlayer arg2, double d) {
      if (arg == null) {
         return false;
      } else {
         Vec3 vec = arg2.getEyePosition();
         BlockPos pos = arg2.blockPosition();
         int i = (int)Math.ceil(d) + 1;

         for (int i2 = pos.getX() - i >> 4; i2 <= pos.getX() + i >> 4; i2++) {
            for (int i3 = pos.getZ() - i >> 4; i3 <= pos.getZ() + i >> 4; i3++) {
               for (BlockEntity block : (Iterable<BlockEntity>)(new ArrayList(arg.getChunk(i2, i3).getBlockEntities().values()))) {
                  if (block instanceof SignBlockEntity signBlock && Vec3.atCenterOf(block.getBlockPos()).distanceTo(vec) <= d && role(signText(signBlock)) != null) {
                     return true;
                  }
               }
            }
         }

         for (Entry entry : this.knownChests.entrySet()) {
            if (Vec3.atCenterOf((Vec3i)entry.getKey()).distanceTo(vec) <= d && isStorage(arg.getBlockState((BlockPos)entry.getKey()))) {
               return true;
            }
         }

         return false;
      }
   }

   private void rememberChest(String string, BlockPos arg, LocalPlayer arg2) {
      switch (string) {
         case "dump":
            this.dumpChest = this.dumpChest == null ? arg : this.dumpChest;
            break;
         case "food":
            this.foodChest = this.foodChest == null ? arg : this.foodChest;
            break;
         default:
            if (this.xpChest == null) {
               this.xpChest = arg;
               BlockPos pos = findNearby(arg2.level(), arg, 6, Blocks.CRAFTING_TABLE);
               if (pos != null) {
                  this.craftingTable = pos;
               }
            }
      }
   }

   private static void closerChest(String string, BlockPos arg, BlockPos arg2, BlockPos[] args, double[] ds) {
      if (arg != null) {
         byte b = switch (string) {
            case "dump" -> 0;
            case "food" -> 1;
            default -> 2;
         };
         double d = arg.distSqr(arg2);
         if (d < ds[b]) {
            ds[b] = d;
            args[b] = arg.immutable();
         }
      }
   }

   private void collectCandidates(Level arg, LocalPlayer arg2) {
      this.scanQueue.clear();
      BlockPos pos = arg2.blockPosition();
      ArrayList list = new ArrayList();

      for (BlockPos pos2 : BlockPos.withinManhattan(pos, 10, 4, 10)) {
         if (isStorage(arg.getBlockState(pos2)) && !pos2.equals(this.dumpChest) && !pos2.equals(this.foodChest) && !pos2.equals(this.xpChest) && !this.knownChests.containsKey(pos2)) {
            list.add(pos2.immutable());
         }
      }

      for (int i = 0; i < list.size() && this.scanQueue.size() < 8; i++) {
         BlockPos pos4 = (BlockPos)list.get(i);
         boolean flag = false;

         for (BlockPos pos3 : this.scanQueue) {
            if (pos3.distManhattan(pos4) == 1 && arg.getBlockState(pos3).getBlock() instanceof ChestBlock) {
               flag = true;
            }
         }

         if (!flag) {
            this.scanQueue.add(pos4);
         }
      }
   }

   static String role(String string) {
      String text = ItemTextNormalizer.title(string);
      if (text.contains("сброс")) {
         return "dump";
      } else if (text.contains("морков") || text.contains("еда")) {
         return "food";
      } else {
         return !text.contains("опыт") && !text.contains("пузыр")
            ? null
            : "xp";
      }
   }

   private static String signText(SignBlockEntity arg) {
      StringBuilder stringBuilder = new StringBuilder();

      for (boolean flag : new boolean[]{true, false}) {
         for (Component message : arg.getText(flag).getMessages(false)) {
            stringBuilder.append(message.getString()).append(' ');
         }
      }

      return stringBuilder.toString();
   }

   private static BlockPos chestBehindSign(Level arg, BlockPos arg2, BlockState arg3) {
      Direction direction = null;
      if (arg3.getBlock() instanceof WallSignBlock) {
         direction = (Direction)arg3.getValue(WallSignBlock.FACING);
      } else if (arg3.getBlock() instanceof WallHangingSignBlock) {
         direction = (Direction)arg3.getValue(WallHangingSignBlock.FACING);
      }

      if (direction != null) {
         BlockPos pos = arg2.relative(direction.getOpposite());
         if (isStorage(arg.getBlockState(pos))) {
            return pos;
         }
      }

      return isStorage(arg.getBlockState(arg2.below())) ? arg2.below() : nearestChest(arg, arg2, 2);
   }

   private static BlockPos nearestChest(Level arg, BlockPos arg2, int i) {
      for (BlockPos pos : BlockPos.withinManhattan(arg2, i, i, i)) {
         if (isStorage(arg.getBlockState(pos))) {
            return pos.immutable();
         }
      }

      return null;
   }

   private static BlockPos findNearby(Level arg, BlockPos arg2, int i, Block arg3) {
      for (BlockPos pos : BlockPos.withinManhattan(arg2, i, i, i)) {
         if (arg.getBlockState(pos).is(arg3)) {
            return pos.immutable();
         }
      }

      return null;
   }

   private static boolean isStorage(BlockState arg) {
      Block block = arg.getBlock();
      return block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock;
   }

   private int openChest(Minecraft arg, LocalPlayer arg2, AimEngine arg3, LookCallback arg4, BlockPos arg5, long l) {
      if (!arg5.equals(this.containerTarget)) {
         this.closeScreen(arg);
         this.containerTarget = arg5;
         this.openPhase = 0;
         this.phaseSince = l;
         this.retries = 0;
         this.walker.stop(arg);
      }

      switch (this.openPhase) {
         case 0:
            if (distanceTo(arg2, arg5) <= 4.3 && aimPoint(arg.level, arg2, arg5) != null) {
               this.walker.stop(arg);
               this.openPhase = 1;
               this.phaseSince = l;
               this.lookToken = new Object();
               return 0;
            } else {
               if (this.walker.status() == WalkerStatus.IDLE) {
                  this.walker.park(MineBounds.empty(arg2.blockPosition()), arg5, false);
               } else if (this.walker.parked() || this.walker.parkLost() || this.walker.status() == WalkerStatus.FAR) {
                  if (distanceTo(arg2, arg5) <= 5.3) {
                     this.walker.stop(arg);
                     this.openPhase = 1;
                     this.phaseSince = l;
                     this.lookToken = new Object();
                     return 0;
                  }

                  if (l - this.phaseSince > 3000L) {
                     this.walker.stop(arg);
                     return -1;
                  }
               }

               if (l - this.phaseSince > 25000L) {
                  this.walker.stop(arg);
                  return -1;
               }

               return 0;
            }
         case 1:
            Vec3 vec = aimPoint(arg.level, arg2, arg5);
            arg4.lookAt(arg, arg2, this.lookToken, vec != null ? vec : clampedPoint(arg2, arg5));
            arg.gameRenderer.pick(1.0F);
            if (arg.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK && sameChest(arg.level, hit.getBlockPos(), arg5)) {
               InteractionResult actionResult = arg.gameMode.useItemOn(arg2, InteractionHand.MAIN_HAND, hit);
               if (actionResult.consumesAction()) {
                  arg2.swing(InteractionHand.MAIN_HAND);
               }

               this.openPhase = 2;
               this.phaseSince = l;
            } else if (l - this.phaseSince > 3000L) {
               return ++this.retries > 2 ? -1 : 0;
            }

            return 0;
         default:
            if (arg.screen instanceof AbstractContainerScreen) {
               return 1;
            } else {
               if (l - this.phaseSince > 2500L) {
                  if (++this.retries > 2) {
                     return -1;
                  }

                  this.openPhase = 1;
                  this.phaseSince = l;
                  this.lookToken = new Object();
               }

               return 0;
            }
      }
   }

   private static boolean sameChest(Level arg, BlockPos arg2, BlockPos arg3) {
      if (arg2.equals(arg3)) {
         return true;
      } else {
         BlockState state = arg.getBlockState(arg2);
         return state.getBlock() instanceof ChestBlock && state.getBlock() == arg.getBlockState(arg3).getBlock() && arg2.distManhattan(arg3) == 1;
      }
   }

   private static double distanceTo(LocalPlayer arg, BlockPos arg2) {
      Vec3 vec = arg.getEyePosition();
      AABB box = new AABB(arg2);
      double d = Math.max(0.0, Math.max(box.minX - vec.x, vec.x - box.maxX));
      double d2 = Math.max(0.0, Math.max(box.minY - vec.y, vec.y - box.maxY));
      double d3 = Math.max(0.0, Math.max(box.minZ - vec.z, vec.z - box.maxZ));
      return Math.sqrt(d * d + d2 * d2 + d3 * d3);
   }

   private static Vec3 aimPoint(Level arg, LocalPlayer arg2, BlockPos arg3) {
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = arg2.getViewVector(1.0F);
      ArrayList list = new ArrayList();
      list.add(clampedPoint(arg2, arg3));
      Vec3 vec3 = Vec3.atCenterOf(arg3);

      for (Direction direction : Direction.values()) {
         double d = direction == Direction.UP ? 0.33 : 0.4;
         list.add(vec3.add(direction.getStepX() * d, direction.getStepY() * d, direction.getStepZ() * d));
      }

      Vec3 vec5 = null;
      double d4 = Double.MAX_VALUE;

      for (Vec3 vec6 : (Iterable<Vec3>)(list)) {
         Vec3 vec4 = vec6.subtract(vec);
         double d2 = vec4.length();
         if (!(d2 > 4.7) && !(d2 < 0.001)) {
            BlockHitResult hit = arg.clip(
               new ClipContext(vec, vec6.add(vec4.scale(0.05 / d2)), net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, arg2)
            );
            if (hit.getType() == Type.BLOCK && sameChest(arg, hit.getBlockPos(), arg3)) {
               double d3 = Math.acos(Math.max(-1.0, Math.min(1.0, vec4.scale(1.0 / d2).dot(vec2))));
               if (d3 < d4) {
                  d4 = d3;
                  vec5 = vec6;
               }
            }
         }
      }

      return vec5;
   }

   private static Vec3 clampedPoint(LocalPlayer arg, BlockPos arg2) {
      Vec3 vec = arg.getEyePosition();
      return new Vec3(
         clamp(vec.x, arg2.getX() + 0.3, arg2.getX() + 0.7),
         clamp(vec.y, arg2.getY() + 0.3, arg2.getY() + 0.65),
         clamp(vec.z, arg2.getZ() + 0.3, arg2.getZ() + 0.7)
      );
   }

   private static double clamp(double d, double e, double f) {
      return Math.max(e, Math.min(f, d));
   }

   private void closeScreen(Minecraft arg) {
      if (arg.player != null && arg.screen instanceof AbstractContainerScreen) {
         arg.player.closeContainer();
      }
   }

   private void finishChest(Minecraft arg, long l) {
      this.closeScreen(arg);
      this.containerTarget = null;
      this.advanceState(l);
   }

   private boolean screenReady(Minecraft arg, LocalPlayer arg2, long l) {
      if (!this.phaseStarted) {
         this.phaseStarted = true;
         this.phaseSince = l;
         return false;
      } else {
         return l - this.phaseSince >= 250L && arg.screen instanceof AbstractContainerScreen;
      }
   }

   private AbstractContainerMenu screenHandler(Minecraft arg) {
      return arg.screen instanceof AbstractContainerScreen handledScreen ? handledScreen.getMenu() : null;
   }

   private boolean checkXpChest(Minecraft arg, LocalPlayer arg2) {
      AbstractContainerMenu handler = this.screenHandler(arg);
      if (handler == null) {
         return true;
      } else {
         if (this.xpInChest < 0) {
            this.xpInChest = this.countIn(arg, arg2, Items.EXPERIENCE_BOTTLE);
            this.craftXp = this.xpInChest < this.xpStock;
            this.note(
               "опыта в сундуке "
                  + this.xpInChest
                  + (this.craftXp ? " — меньше " + this.xpStock + ", скрафчу" : "")
            );
         }

         if (!this.craftXp && this.needsRepair(arg2)) {
            if (this.takeItems(arg, arg2, Items.EXPERIENCE_BOTTLE, this.qux(arg2))) {
               this.xpInChest = this.countIn(arg, arg2, Items.EXPERIENCE_BOTTLE);
               return true;
            } else {
               return false;
            }
         } else {
            return true;
         }
      }
   }

   private int countIn(Minecraft arg, LocalPlayer arg2, Item arg3) {
      AbstractContainerMenu handler = this.screenHandler(arg);
      if (handler == null) {
         return -1;
      } else {
         int i = 0;

         for (Slot slot : ContainerSlots.own(handler, arg2.getInventory())) {
            if (slot.getItem().is(arg3)) {
               i += slot.getItem().getCount();
            }
         }

         return i;
      }
   }

   private boolean takeItems(Minecraft arg, LocalPlayer arg2, Item arg3, int i) {
      AbstractContainerMenu handler = this.screenHandler(arg);
      if (handler == null) {
         return true;
      } else {
         int i2 = 0;

         while (i2 < 2) {
            if (CraftingQueue.count(handler, arg2, arg3) < i && ++this.clickBudget <= 60) {
               Slot slot = null;

               for (Slot slot2 : ContainerSlots.own(handler, arg2.getInventory())) {
                  if (slot2.getItem().is(arg3)) {
                     slot = slot2;
                     break;
                  }
               }

               if (slot != null && ContainerSlots.hasRoom(handler, arg2.getInventory(), slot.getItem())) {
                  ContainerSlots.click(arg, handler, slot.index, 0, ClickType.QUICK_MOVE);
                  i2++;
                  continue;
               }

               return true;
            }

            return true;
         }

         return false;
      }
   }

   private boolean storeItems(Minecraft arg, LocalPlayer arg2, Predicate<ItemStack> predicate) {
      AbstractContainerMenu handler = this.screenHandler(arg);
      if (handler == null) {
         return true;
      } else {
         for (int i = 0; i < 2; i++) {
            Slot slot = null;

            for (Slot slot2 : handler.slots) {
               if (slot2.container == arg2.getInventory() && predicate.test(slot2.getItem())) {
                  slot = slot2;
                  break;
               }
            }

            if (slot == null || ++this.clickBudget > 80) {
               return true;
            }

            int i2 = slot.getItem().getCount();
            ContainerSlots.click(arg, handler, slot.index, 0, ClickType.QUICK_MOVE);
            if (slot.getItem().getCount() == i2) {
               this.note("сундук полон");
               return true;
            }
         }

         return false;
      }
   }

   private boolean takeFood(Minecraft arg, LocalPlayer arg2) {
      AbstractContainerMenu handler = this.screenHandler(arg);
      if (handler == null) {
         return true;
      } else if (!handler.getCarried().isEmpty()) {
         CraftingQueue.putBack(arg, arg2, handler, -1);
         return false;
      } else {
         int i = InventoryLayoutPlanner.food(arg2);
         if (i < 64 && ++this.clickBudget <= 30) {
            Slot slot = null;

            for (Slot slot2 : ContainerSlots.own(handler, arg2.getInventory())) {
               if (slot2.getItem().is(Items.GOLDEN_CARROT)) {
                  slot = slot2;
                  break;
               }
            }

            if (slot == null) {
               this.note("в сундуке нет золотой моркови");
               return true;
            } else {
               Slot slot4 = null;

               for (Slot slot3 : handler.slots) {
                  if (slot3.container == arg2.getInventory()
                     && slot3.getItem().is(Items.GOLDEN_CARROT)
                     && slot3.getItem().getCount() < slot3.getItem().getMaxStackSize()) {
                     slot4 = slot3;
                     break;
                  }
               }

               if (slot4 == null) {
                  for (Slot slot5 : handler.slots) {
                     if (slot5.container == arg2.getInventory() && !slot5.hasItem()) {
                        slot4 = slot5;
                        break;
                     }
                  }
               }

               if (slot4 == null) {
                  this.note("нет места для моркови");
                  return true;
               } else {
                  ContainerSlots.click(arg, handler, slot.index, 0, ClickType.PICKUP);
                  int i2 = 64 - i;
                  if (!slot4.hasItem() && handler.getCarried().getCount() > i2 && i2 <= 8) {
                     for (int i3 = 0; i3 < i2 && !handler.getCarried().isEmpty(); i3++) {
                        ContainerSlots.click(arg, handler, slot4.index, 1, ClickType.PICKUP);
                     }
                  } else {
                     ContainerSlots.click(arg, handler, slot4.index, 0, ClickType.PICKUP);
                  }

                  if (!handler.getCarried().isEmpty()) {
                     ContainerSlots.click(arg, handler, slot.index, 0, ClickType.PICKUP);
                  }

                  return false;
               }
            }
         } else {
            return true;
         }
      }
   }

   private static int[] firstDumpable(Inventory arg) {
      for (int i = 0; i < 36; i++) {
         if (dumpable(arg.getItem(i))) {
            return new int[]{i, 0};
         }
      }

      return null;
   }

   static boolean dumpable(ItemStack arg) {
      return arg.is(Items.DIAMOND_BLOCK)
         || arg.is(Items.GOLD_BLOCK)
         || arg.is(Items.ANCIENT_DEBRIS)
         || arg.is(Items.NETHERITE_SCRAP);
   }

   private static boolean qvx(Inventory arg) {
      return firstDumpable(arg) != null;
   }

   private boolean dumpItems(Minecraft arg, LocalPlayer arg2) {
      AbstractContainerMenu handler = this.screenHandler(arg);
      if (handler == null) {
         return true;
      } else {
         Inventory playerInventory = arg2.getInventory();
         if (!handler.getCarried().isEmpty()) {
            if (!this.putCarried(arg, arg2, handler)) {
               CraftingQueue.putBack(arg, arg2, handler, -1);
               this.note("сундук «сброс» полон");
               return true;
            } else {
               return false;
            }
         } else {
            int[] is = firstDumpable(playerInventory);
            if (is != null && ++this.clickBudget <= 120) {
               int i = SilentInventoryClicker.slotId(handler, playerInventory, is[0]);
               if (i < 0) {
                  return true;
               } else {
                  Slot slot = (Slot)handler.slots.get(i);
                  int i2 = slot.getItem().getCount();
                  if (is[1] == 0) {
                     ContainerSlots.click(arg, handler, i, 0, ClickType.QUICK_MOVE);
                     if (slot.getItem().getCount() == i2) {
                        this.note("сундук «сброс» полон");
                        return true;
                     } else {
                        return false;
                     }
                  } else {
                     ContainerSlots.click(arg, handler, i, 0, ClickType.PICKUP);

                     for (int i3 = 0; i3 < is[1]; i3++) {
                        ContainerSlots.click(arg, handler, i, 1, ClickType.PICKUP);
                     }

                     return false;
                  }
               }
            } else {
               return true;
            }
         }
      }
   }

   private boolean putCarried(Minecraft arg, LocalPlayer arg2, AbstractContainerMenu arg3) {
      ItemStack stack = arg3.getCarried();
      Slot slot = null;

      for (Slot slot2 : ContainerSlots.own(arg3, arg2.getInventory())) {
         if (slot2.hasItem() && ItemStack.isSameItemSameComponents(slot2.getItem(), stack) && slot2.getItem().getCount() < slot2.getItem().getMaxStackSize()) {
            slot = slot2;
            break;
         }
      }

      if (slot == null) {
         for (Slot slot3 : ContainerSlots.own(arg3, arg2.getInventory())) {
            if (!slot3.hasItem()) {
               slot = slot3;
               break;
            }
         }
      }

      if (slot == null) {
         return false;
      } else {
         ContainerSlots.click(arg, arg3, slot.index, 0, ClickType.PICKUP);
         return true;
      }
   }

   private boolean needsCrafting(Inventory arg) {
      return InventoryLayoutPlanner.count(arg, Items.DIAMOND) >= 25
         || InventoryLayoutPlanner.count(arg, Items.GOLD_INGOT) >= this.goldTarget(arg) + 9
         || InventoryLayoutPlanner.count(arg, Items.GOLD_NUGGET) >= 9;
   }

   private int goldTarget(Inventory arg) {
      return this.dumpChest != null ? 15 : InventoryLayoutPlanner.keepGold(arg);
   }

   private void finishRepair(LocalPlayer arg, long l) {
      boolean flag = this.outOfBottles;
      this.outOfBottles = false;
      if (flag && this.needsRepair(arg)) {
         int i = Math.max(0, InventoryLayoutPlanner.pickaxeDurability(arg));
         if (this.restockTrips < 10 && l - this.repairStart <= 360000L) {
            if (this.xpChest != null && this.xpInChest != 0) {
               this.restockTrips++;
               this.note(
                  Localization.s("the bottles ran out at ", "пузырьки кончились на ")
                     + i
                     + Localization.s(
                        " — more from the chest",
                        " — беру ещё из сундука"
                     )
               );
               this.containerTarget = null;
               this.enterState(SupplyPhase.XP_TAKE, l);
               return;
            }

            if (this.qwd(arg.getInventory())) {
               this.restockTrips++;
               this.note(
                  Localization.s("the bottles ran out at ", "пузырьки кончились на ")
                     + i
                     + Localization.s(" — crafting more", " — крафчу ещё")
               );
               this.craftXp = true;
               this.containerTarget = null;
               this.enterState(SupplyPhase.CRAFT, l);
               return;
            }

            this.note(
               Localization.s(
                     "no bottles left anywhere, durability ",
                     "опыта больше нет нигде, прочность "
                  )
                  + i
            );
         } else {
            this.note(
               Localization.s(
                     "the bottles ran out, durability ",
                     "пузырьки кончились, прочность "
                  )
                  + i
                  + Localization.s(
                     " (enough trips for more)",
                     " (хватит ходить за новыми)"
                  )
            );
         }
      }

      this.advanceState(l);
   }

   private boolean qwd(Inventory arg) {
      return this.craftingTable != null && this.craftRounds < 2 && !this.crafting.xpFailed() && InventoryLayoutPlanner.count(arg, Items.DIAMOND_BLOCK) > 2;
   }

   private boolean repairStep(Minecraft arg, LocalPlayer arg2, InventoryJobRunner arg3, LookCallback arg4, long l) {
      Inventory playerInventory = arg2.getInventory();
      switch (this.repairPhase) {
         case 0:
            if (arg3.busy()) {
               return false;
            }

            if (arg.screen != null) {
               this.closeScreen(arg);
               return false;
            }

            int i3 = InventoryLayoutPlanner.pickaxe(playerInventory);
            int i4 = InventoryLayoutPlanner.find(playerInventory, Items.EXPERIENCE_BOTTLE);
            if (this.needsRepair(arg2) && i3 >= 0 && i4 >= 0) {
               this.pickaxeSlot = i3;
               int i5 = playerInventory.getSelectedSlot();
               if (i4 < 9 && i4 != i3) {
                  playerInventory.setSelectedSlot(i4);
                  arg3.swaps(i3, 40);
               } else {
                  if (i5 == i3) {
                     i5 = i3 == 8 ? 7 : i3 + 1;
                     playerInventory.setSelectedSlot(i5);
                  }

                  arg3.swaps(i3, 40, i4, i5);
               }

               this.repairPhase = 1;
               this.lastProgress = l;
               break;
            }

            if (this.needsRepair(arg2) && i4 < 0 && i3 >= 0) {
               if (this.xpInChest != 0 && this.xpChest != null) {
                  this.note("нечем чинить кирку — нет пузырьков опыта");
               } else {
                  this.outOfBottles = true;
               }
            }

            return true;
         case 1:
            if (arg3.busy()) {
               return false;
            }

            if (!arg2.getOffhandItem().is(ItemTags.PICKAXES) || !arg2.getMainHandItem().is(Items.EXPERIENCE_BOTTLE)) {
               this.note("не смог взять кирку во вторую руку");
               this.repairPhase = 4;
               return false;
            }

            this.repairPhase = 2;
            this.bestDurability = InventoryLayoutPlanner.durability(arg2.getOffhandItem());
            this.lastImproved = l;
            this.lastProgress = l;
            this.aimSince = l;
            break;
         case 2:
            if (arg.screen instanceof AbstractContainerScreen) {
               this.closeScreen(arg);
               return false;
            }

            BlockPos pos2 = surfaceBelow(arg.level, arg2);
            arg4.lookAt(
               arg,
               arg2,
               this,
               pos2 == null
                  ? arg2.position().add(0.0, -1.0, 0.0)
                  : new Vec3(pos2.getX() + 0.5, pos2.getY() + 0.95, pos2.getZ() + 0.5)
            );
            arg.gameRenderer.pick(1.0F);
            if (arg2.getXRot() >= 60.0F && lookingAtSurface(arg) || l - this.aimSince > 3000L) {
               this.repairPhase = 3;
               this.lastImproved = l;
               Key obj = KeyBindingHelper.getBoundKeyOf(arg.options.keyUse);
               if (!obj.equals(InputConstants.UNKNOWN)) {
                  KeyMapping.click(obj);
               }
            }
            break;
         case 3:
            if (arg.screen instanceof AbstractContainerScreen || !lookingAtSurface(arg)) {
               this.releaseUseKey(arg);
               this.closeScreen(arg);
               this.repairPhase = 2;
               this.aimSince = l;
               return false;
            }

            BlockPos pos = surfaceBelow(arg.level, arg2);
            arg4.lookAt(
               arg,
               arg2,
               this,
               pos == null
                  ? arg2.position().add(0.0, -1.0, 0.0)
                  : new Vec3(pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5)
            );
            int i = InventoryLayoutPlanner.durability(arg2.getOffhandItem());
            if (trace != null && (l - this.lastProgress) % 1000L < 50L) {
               log(
                  "repair main="
                     + arg2.getMainHandItem()
                     + " off="
                     + arg2.getOffhandItem()
                     + " dur="
                     + i
                     + " pitch="
                     + (int)arg2.getXRot()
                     + " use="
                     + arg.options.keyUse.isDown()
                     + " using="
                     + arg2.isUsingItem()
               );
            }

            if (i > this.bestDurability) {
               this.bestDurability = i;
               this.lastImproved = l;
            }

            if (!arg2.getOffhandItem().is(ItemTags.PICKAXES) || i >= this.repairTo) {
               this.repairPhase = 4;
               return false;
            }

            if (!arg2.getMainHandItem().is(Items.EXPERIENCE_BOTTLE)) {
               int i2 = InventoryLayoutPlanner.find(playerInventory, Items.EXPERIENCE_BOTTLE);
               if (i2 < 0) {
                  this.outOfBottles = true;
                  this.repairPhase = 4;
               } else if (!arg3.busy()) {
                  this.releaseUseKey(arg);
                  arg3.swaps(i2, playerInventory.getSelectedSlot());
                  this.repairPhase = 1;
               }

               return false;
            }

            FastUse.repairing(arg);
            if (l - this.lastImproved > 9000L) {
               this.note("кирка не чинится (нет «Починки»?)");
               this.repairFailed = true;
               this.repairFailedAt = System.currentTimeMillis();
               this.repairPhase = 4;
            } else if (l - this.lastProgress > 150000L || l - this.repairStart > 360000L) {
               this.note(
                  Localization.s(
                        "the repair took too long, durability ",
                        "починка затянулась, прочность "
                     )
                     + i
               );
               this.repairPhase = 4;
            }
            break;
         case 4:
            this.releaseUseKey(arg);
            if (arg3.busy()) {
               return false;
            }

            if (arg2.getOffhandItem().is(ItemTags.PICKAXES)) {
               arg3.swaps(this.pickaxeSlot, 40);
            }

            this.repairPhase = 5;
            break;
         default:
            if (arg3.busy()) {
               return false;
            }

            if (!this.outOfBottles) {
               this.note("кирка починена до " + Math.max(0, InventoryLayoutPlanner.pickaxeDurability(arg2)));
            }

            this.repairPhase = 0;
            return true;
      }

      return false;
   }

   private static BlockPos surfaceBelow(Level arg, LocalPlayer arg2) {
      BlockPos pos = arg2.blockPosition().below();

      for (BlockPos pos2 : BlockPos.withinManhattan(pos, 1, 0, 1)) {
         if (isSolidSurface(arg, pos2)) {
            return pos2.immutable();
         }
      }

      return null;
   }

   private static boolean isSolidSurface(Level arg, BlockPos arg2) {
      BlockState state = arg.getBlockState(arg2);
      return state.isRedstoneConductor(arg, arg2) && !state.hasBlockEntity() && state.getMenuProvider(arg, arg2) == null;
   }

   private static boolean lookingAtSurface(Minecraft arg) {
      return arg.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK ? isSolidSurface(arg.level, hit.getBlockPos()) : true;
   }

   private void releaseUseKey(Minecraft arg) {
      if (this.holdingUse && arg.options != null && arg.getWindow() != null) {
         arg.options.keyUse.setDown(KeyCodes.isPhysicallyDown(arg, arg.options.keyUse));
      }

      this.holdingUse = false;
   }
}
