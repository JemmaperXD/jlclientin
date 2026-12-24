package jldlc.internal;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.Holder;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;

public final class InventoryJobRunner {
   private static final int layoutActionLimit = 420;
   private final InputHold clickHold = new InputHold();
   private final Random random = new Random();
   private final ArrayDeque<int[]> pendingSwaps = new ArrayDeque<>();
   private final IntArrayList throwSlots = new IntArrayList();
   private InventoryJob job = InventoryJob.NONE;
   private int waitTicks;
   private int pauseTicks;
   private boolean clickedAny;
   private int thrownCount;
   private int junkLeft;
   private int throwSlot;
   private Item[] layoutTargets;
   private boolean[] layoutDone;
   private int actionCount;
   private boolean layoutScanned;
   private boolean laidOut;
   private int pickupBackSlot = -1;
   private int pickupSourceSlot = -1;
   private int stowFromSlot = -1;
   private int stowToSlot = -1;
   private Item stowItem;
   public boolean noThrow;

   public boolean busy() {
      return this.job != InventoryJob.NONE;
   }

   public InventoryJob job() {
      return this.job;
   }

   public int thrown() {
      return this.thrownCount;
   }

   public boolean laidOut() {
      return this.laidOut;
   }

   public static int bestPickaxe(Inventory arg) {
      BlockState state = Blocks.STONE.defaultBlockState();
      int i = -1;
      double d = 0.0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = arg.getItem(i2);
         if (!stack.isEmpty() && stack.is(ItemTags.PICKAXES) && (!stack.isDamageableItem() || stack.getMaxDamage() - stack.getDamageValue() > 5)) {
            double d2 = stack.getDestroySpeed(state);
            int i3 = efficiencyLevel(stack);
            if (i3 > 0) {
               d2 += i3 * i3 + 1;
            }

            String text = loreText(stack);
            if (text.contains("бульдоз")) {
               d2 += 1000.0;
            }

            if (text.contains("магнит")) {
               d2 += 500.0;
            }

            if (i2 == arg.getSelectedSlot()) {
               d2 += 0.5;
            } else if (i2 < 9) {
               d2 += 0.25;
            }

            if (d2 > d) {
               d = d2;
               i = i2;
            }
         }
      }

      return i;
   }

   public static boolean holdsPickaxe(LocalPlayer arg) {
      return arg.getMainHandItem().is(ItemTags.PICKAXES);
   }

   public static boolean hasJunk(Inventory arg, Set<String> set) {
      for (int i = 0; i < 36; i++) {
         if (qpe(arg.getItem(i), set)) {
            return true;
         }
      }

      return false;
   }

   public static int empty(Inventory arg) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         if (arg.getItem(i2).isEmpty()) {
            i++;
         }
      }

      return i;
   }

   public static boolean isJunkStack(ItemStack arg, Set<String> set) {
      return qpe(arg, set);
   }

   private static boolean qpe(ItemStack arg, Set<String> set) {
      return !arg.isEmpty() && set.contains(BuiltInRegistries.ITEM.getKey(arg.getItem()).toString());
   }

   public boolean equip(Minecraft arg, LocalPlayer arg2) {
      Inventory playerInventory = arg2.getInventory();
      int i = bestPickaxe(playerInventory);
      if (i < 0) {
         return false;
      } else if (i < 9) {
         if (playerInventory.getSelectedSlot() != i) {
            playerInventory.setSelectedSlot(i);
         }

         return true;
      } else {
         if (this.job == InventoryJob.NONE) {
            this.job = InventoryJob.EQUIP;
            this.waitTicks = 0;
         }

         return true;
      }
   }

   public void dropJunk(int i) {
      if (this.job == InventoryJob.NONE) {
         this.beginJob(InventoryJob.JUNK);
         this.junkLeft = i;
         this.pauseTicks = 1;
      }
   }

   public void swaps(int... is) {
      if (this.job == InventoryJob.NONE && is.length >= 2) {
         this.pendingSwaps.clear();

         for (byte b = 0; b + 1 < is.length; b += 2) {
            this.pendingSwaps.add(new int[]{is[b], is[b + 1]});
         }

         this.beginJob(InventoryJob.SWAPS);
      }
   }

   public void throwOne(int i) {
      if (this.job == InventoryJob.NONE) {
         this.beginJob(InventoryJob.THROW);
         this.throwSlot = i;
      }
   }

   public void layout() {
      if (this.job == InventoryJob.NONE) {
         this.beginJob(InventoryJob.LAYOUT);
         this.layoutTargets = null;
         this.layoutScanned = false;
         this.laidOut = false;
      }
   }

   public void compact() {
      if (this.job == InventoryJob.NONE) {
         this.beginJob(InventoryJob.COMPACT);
      }
   }

   public void freeHand() {
      if (this.job == InventoryJob.NONE) {
         this.beginJob(InventoryJob.HAND);
         this.pickupBackSlot = -1;
      }
   }

   public void unstow(LocalPlayer arg) {
      if (this.stowToSlot >= 0 && this.job == InventoryJob.NONE) {
         Inventory playerInventory = arg.getInventory();
         int i = this.stowFromSlot;
         int i2 = this.stowToSlot;
         this.stowToSlot = -1;
         if (playerInventory.getItem(i).isEmpty() && playerInventory.getItem(i2).is(this.stowItem)) {
            this.swaps(i2, i);
         }
      }
   }

   private void beginJob(InventoryJob arg) {
      this.job = arg;
      this.waitTicks = 0;
      this.pauseTicks = 0;
      this.clickedAny = false;
      this.actionCount = 0;
   }

   public void startTick(Minecraft arg) {
      if (this.job != InventoryJob.NONE) {
         this.clickHold.hold(arg);
      }
   }

   public void endTick(Minecraft arg, LocalPlayer arg2, Set<String> set) {
      if (this.job != InventoryJob.NONE) {
         boolean flag = arg2.isAlive() && !arg2.isSpectator() && arg2.containerMenu == arg2.inventoryMenu;
         if (flag && (this.job == InventoryJob.LAYOUT || this.job == InventoryJob.COMPACT || this.job == InventoryJob.HAND || SilentInventoryClicker.canClick(arg2))) {
            boolean flag2 = InputHold.serverIdle(arg2) && InputHold.still(arg2) && !arg2.isUsingItem() && (arg.gameMode == null || !arg.gameMode.isDestroying());
            if (!flag2) {
               if (++this.waitTicks > 24) {
                  this.resetJob(arg);
               }
            } else {
               Inventory playerInventory = arg2.getInventory();
               switch (this.job) {
                  case EQUIP:
                     int i = bestPickaxe(playerInventory);
                     if (i >= 9) {
                        SilentInventoryClicker.swap(arg, i, playerInventory.getSelectedSlot());
                     }

                     this.resetJob(arg);
                     break;
                  case JUNK:
                     this.runDropJunk(arg, arg2, playerInventory, set);
                     break;
                  case SWAPS:
                     int[] is = this.pendingSwaps.poll();
                     if (is == null) {
                        this.finishClicked(arg);
                        return;
                     }

                     SilentInventoryClicker.click(arg, is[0], is[1]);
                     this.clickedAny = true;
                     if (this.pendingSwaps.isEmpty()) {
                        this.finishClicked(arg);
                     }
                     break;
                  case THROW:
                     if (!this.noThrow && !playerInventory.getItem(this.throwSlot).isEmpty()) {
                        arg.gameMode.handleInventoryMouseClick(arg2.inventoryMenu.containerId, SilentInventoryClicker.slotId(this.throwSlot), 0, ClickType.THROW, arg2);
                        this.clickedAny = true;
                        this.thrownCount++;
                     }

                     this.finishClicked(arg);
                     break;
                  case LAYOUT:
                     this.runLayout(arg, arg2, playerInventory, set);
                     break;
                  case COMPACT:
                     this.runCompact(arg, arg2, playerInventory);
                     break;
                  case HAND:
                     this.runFreeHand(arg, arg2, playerInventory, set);
                     break;
                  default:
                     this.resetJob(arg);
               }
            }
         } else {
            SupplyBaseRoutine.log(
               "inv "
                  + this.job
                  + " can't click: own="
                  + flag
                  + " handler="
                  + arg2.containerMenu
                  + " cursor="
                  + arg2.inventoryMenu.getCarried()
                  + " screen="
                  + arg.screen
            );
            this.resetJob(arg);
         }
      }
   }

   private void runDropJunk(Minecraft arg, LocalPlayer arg2, Inventory arg3, Set<String> set) {
      if (this.noThrow) {
         this.finishClicked(arg);
      } else if (this.pauseTicks > 0) {
         this.pauseTicks--;
      } else {
         int i = arg3.getSelectedSlot();

         for (int i2 = 35; i2 >= 0 && this.junkLeft > 0; i2--) {
            if (i2 != i && qpe(arg3.getItem(i2), set)) {
               this.junkLeft--;
               arg.gameMode.handleInventoryMouseClick(arg2.inventoryMenu.containerId, SilentInventoryClicker.slotId(i2), 1, ClickType.THROW, arg2);
               this.clickedAny = true;
               this.thrownCount++;
               this.pauseTicks = this.random.nextInt(5) == 0 ? 1 : 0;
               return;
            }
         }

         this.finishClicked(arg);
      }
   }

   private void runFreeHand(Minecraft arg, LocalPlayer arg2, Inventory arg3, Set<String> set) {
      InventoryMenu playerScreen = arg2.inventoryMenu;
      if (this.pauseTicks > 0) {
         this.pauseTicks--;
      } else if (this.pickupBackSlot >= 0) {
         arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(this.pickupBackSlot), 0, ClickType.PICKUP, arg2);
         if (!playerScreen.getCarried().isEmpty()) {
            arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(this.pickupSourceSlot), 0, ClickType.PICKUP, arg2);
         }

         this.pickupBackSlot = -1;
         this.pauseTicks = 1;
      } else if (!playerScreen.getCarried().isEmpty()) {
         this.finishClicked(arg);
      } else {
         for (int i = 0; i < 9; i++) {
            if (arg3.getItem(i).isEmpty()) {
               this.finishClicked(arg);
               return;
            }
         }

         if (++this.actionCount > 6) {
            this.finishClicked(arg);
         } else {
            int i3 = worstHotbarSlot(arg3);

            for (int i2 = 9; i2 < 36; i2++) {
               if (arg3.getItem(i2).isEmpty()) {
                  this.stowFromSlot = i3;
                  this.stowToSlot = i2;
                  this.stowItem = arg3.getItem(i3).getItem();
                  SilentInventoryClicker.click(arg, i2, i3);
                  this.clickedAny = true;
                  this.finishClicked(arg);
                  return;
               }
            }

            for (int i4 = 35; i4 >= 0 && !this.noThrow; i4--) {
               if (qpe(arg3.getItem(i4), set)) {
                  arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(i4), 1, ClickType.THROW, arg2);
                  this.clickedAny = true;
                  this.thrownCount++;
                  this.pauseTicks = 1;
                  return;
               }
            }

            int[] is = bestMergePair(arg3, i3);
            if (is == null) {
               this.finishClicked(arg);
            } else {
               this.pickupSourceSlot = is[0];
               arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(is[0]), 0, ClickType.PICKUP, arg2);
               this.clickedAny = true;
               this.pickupBackSlot = is[1];
               this.pauseTicks = 1;
            }
         }
      }
   }

   private static int worstHotbarSlot(Inventory arg) {
      int i = arg.getSelectedSlot();
      if (!arg.getItem(i).is(ItemTags.PICKAXES)) {
         return i;
      } else {
         int i2 = -1;

         for (int i3 = 0; i3 < 9; i3++) {
            ItemStack stack = arg.getItem(i3);
            if (!stack.is(ItemTags.PICKAXES) && (i2 < 0 || stack.getCount() < arg.getItem(i2).getCount())) {
               i2 = i3;
            }
         }

         return i2 >= 0 ? i2 : i;
      }
   }

   private static int[] bestMergePair(Inventory arg, int i) {
      int[] is = null;
      int i2 = Integer.MAX_VALUE;

      for (int i3 = 0; i3 < 36; i3++) {
         ItemStack stack = arg.getItem(i3);
         if (!stack.isEmpty() && stack.getMaxStackSize() > 1 && !stack.is(ItemTags.PICKAXES)) {
            for (int i4 = 0; i4 < 36; i4++) {
               ItemStack stack2 = arg.getItem(i4);
               if (i4 != i3 && !stack2.isEmpty() && stack.getCount() + stack2.getCount() <= stack2.getMaxStackSize() && ItemStack.isSameItemSameComponents(stack, stack2)) {
                  int i5 = (i3 == i ? 0 : (i3 < 9 ? 200 : 100)) + stack.getCount();
                  if (i5 < i2) {
                     i2 = i5;
                     is = new int[]{i3, i4};
                  }
               }
            }
         }
      }

      return is;
   }

   private void runCompact(Minecraft arg, LocalPlayer arg2, Inventory arg3) {
      InventoryMenu playerScreen = arg2.inventoryMenu;
      int i = -1;
      int i2 = -1;
      if (playerScreen.getCarried().isEmpty() && ++this.actionCount < 120) {
         for (int i3 = 0; i3 < 36 && i < 0; i3++) {
            ItemStack stack = arg3.getItem(i3);
            if (!stack.isEmpty() && stack.getCount() < stack.getMaxStackSize()) {
               for (int i4 = 0; i4 < 36; i4++) {
                  ItemStack stack2 = arg3.getItem(i4);
                  if (i4 != i3
                     && !stack2.isEmpty()
                     && stack2.getCount() < stack2.getMaxStackSize()
                     && ItemStack.isSameItemSameComponents(stack, stack2)
                     && (i2 < 0 || stack2.getCount() > arg3.getItem(i2).getCount())) {
                     i2 = i4;
                  }
               }

               if (i2 >= 0) {
                  i = stack.getCount() <= arg3.getItem(i2).getCount() ? i3 : i2;
                  i2 = i == i3 ? i2 : i3;
               }
            }
         }
      }

      if (i < 0) {
         if (!playerScreen.getCarried().isEmpty()) {
            int i5 = InventoryLayoutPlanner.emptySlot(arg3);
            arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, i5 >= 0 ? SilentInventoryClicker.slotId(i5) : -999, 0, ClickType.PICKUP, arg2);
         }

         this.finishClicked(arg);
      } else {
         arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(i), 0, ClickType.PICKUP, arg2);
         arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(i2), 0, ClickType.PICKUP, arg2);
         if (!playerScreen.getCarried().isEmpty()) {
            arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(i), 0, ClickType.PICKUP, arg2);
         }

         this.clickedAny = true;
      }
   }

   private void runLayout(Minecraft arg, LocalPlayer arg2, Inventory arg3, Set<String> set) {
      InventoryMenu playerScreen = arg2.inventoryMenu;
      if (!this.layoutScanned) {
         this.layoutScanned = true;
         this.throwSlots.clear();

         for (int i = 0; i < 36 && !this.noThrow; i++) {
            ItemStack stack = arg3.getItem(i);
            if (InventoryLayoutPlanner.throwable(stack) || qpe(stack, set)) {
               this.throwSlots.add(i);
            }
         }

         for (Item item : this.noThrow ? new Item[0] : InventoryLayoutPlanner.MARKERS) {
            int i2 = InventoryLayoutPlanner.find(arg3, item);

            for (int i3 = 0; i3 < 36; i3++) {
               if (i3 != i2 && arg3.getItem(i3).is(item)) {
                  this.throwSlots.add(i3);
               }
            }
         }
      }

      if (!this.throwSlots.isEmpty() && playerScreen.getCarried().isEmpty()) {
         int i5 = this.throwSlots.removeInt(this.throwSlots.size() - 1);
         if (!arg3.getItem(i5).isEmpty()) {
            arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, SilentInventoryClicker.slotId(i5), 1, ClickType.THROW, arg2);
            this.clickedAny = true;
            this.thrownCount++;
         }
      } else {
         if (this.layoutTargets == null) {
            this.layoutTargets = InventoryLayoutPlanner.targets(arg3, arg2.getOffhandItem());
            this.layoutDone = new boolean[36];
         }

         for (int i4 = 0; i4 < 2; i4++) {
            SlotClick qpq2 = InventoryLayoutPlanner.next(arg3, playerScreen.getCarried(), arg2.getOffhandItem(), this.layoutTargets, this.layoutDone, this.noThrow);
            boolean flag = false;
            if (qpq2 != null && this.noThrow && qpq2.slot() == -999) {
               qpq2 = null;
               flag = true;
            }

            if (qpq2 == null || ++this.actionCount > 420) {
               this.laidOut = qpq2 == null && !flag;
               if (!playerScreen.getCarried().isEmpty()) {
                  int i7 = InventoryLayoutPlanner.emptySlot(arg3);
                  if (i7 >= 0 || !this.noThrow) {
                     arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, i7 >= 0 ? SilentInventoryClicker.slotId(i7) : -999, 0, ClickType.PICKUP, arg2);
                  }
               }

               this.finishClicked(arg);
               return;
            }

            int i6 = qpq2.slot() == -999 ? -999 : (qpq2.slot() == 40 ? 45 : SilentInventoryClicker.slotId(qpq2.slot()));
            arg.gameMode.handleInventoryMouseClick(playerScreen.containerId, i6, qpq2.button(), qpq2.type(), arg2);
            this.clickedAny = true;
            if (qpq2.type() != ClickType.PICKUP) {
               return;
            }
         }
      }
   }

   private void finishClicked(Minecraft arg) {
      if (this.clickedAny) {
         SilentInventoryClicker.close(arg);
      }

      this.resetJob(arg);
   }

   public void cancel(Minecraft arg) {
      if (this.clickedAny && arg.player != null) {
         SilentInventoryClicker.close(arg);
      }

      this.resetJob(arg);
   }

   private void resetJob(Minecraft arg) {
      if (this.job != InventoryJob.NONE) {
         SupplyBaseRoutine.log(
            "inv "
               + this.job
               + " over, waited "
               + this.waitTicks
               + (this.clickedAny ? ", clicked" : ", no click")
         );
      }

      this.job = InventoryJob.NONE;
      this.clickedAny = false;
      this.waitTicks = 0;
      this.pendingSwaps.clear();
      this.throwSlots.clear();
      if (this.clickHold.isHeld()) {
         this.clickHold.release(arg);
      }
   }

   private static int efficiencyLevel(ItemStack arg) {
      for (Entry entry : arg.getEnchantments().entrySet()) {
         if (((Holder)entry.getKey()).is(Enchantments.EFFICIENCY)) {
            return entry.getIntValue();
         }
      }

      return 0;
   }

   private static String loreText(ItemStack arg) {
      StringBuilder stringBuilder = new StringBuilder();
      ItemLore loreComponent = (ItemLore)arg.get(DataComponents.LORE);
      if (loreComponent != null) {
         for (Component message : loreComponent.lines()) {
            stringBuilder.append(message.getString()).append('\n');
         }
      }

      stringBuilder.append(arg.getHoverName().getString());
      return stringBuilder.toString().toLowerCase(Locale.ROOT);
   }
}
