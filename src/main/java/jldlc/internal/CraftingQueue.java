package jldlc.internal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;

public final class CraftingQueue {
   static final int XP_DIAMOND_BLOCKS = 15;
   private final ArrayDeque<InventoryTask> steps = new ArrayDeque<>();
   private final List<String> notes = new ArrayList<>();
   private int pauseTicks;
   private int waitTicks;
   private int lastGridHash = -1;
   private int qbu;
   private boolean repeatCount;
   private int lastClearSlot = -1;
   private int lastClearCount;
   private int clearRepeatCount;

   CraftingQueue() {
   }

   void plan(boolean bl, int i) {
      this.steps.clear();
      this.notes.clear();
      this.pauseTicks = 0;
      this.waitTicks = 0;
      this.lastGridHash = -1;
      this.qbu = 0;
      this.repeatCount = false;
      this.steps.add(new InventoryTask(CraftStepKind.CLEAR, null, null, 0));
      this.addCompressSteps();
      if (bl) {
         this.steps.add(new InventoryTask(CraftStepKind.PLAN_XP, null, null, 0));
      }

      this.steps.add(new InventoryTask(CraftStepKind.KEEP, Items.DIAMOND, Items.DIAMOND_BLOCK, 16));
      this.steps.add(new InventoryTask(CraftStepKind.KEEP, Items.GOLD_INGOT, Items.GOLD_BLOCK, i));
      this.steps.add(new InventoryTask(CraftStepKind.CLEAR, null, null, 0));
   }

   private void addCompressSteps() {
      this.steps.add(new InventoryTask(CraftStepKind.COMPRESS, Items.GOLD_NUGGET, Items.GOLD_INGOT, 0));
      this.steps.add(new InventoryTask(CraftStepKind.COMPRESS, Items.GOLD_INGOT, Items.GOLD_BLOCK, 0));
      this.steps.add(new InventoryTask(CraftStepKind.COMPRESS, Items.DIAMOND, Items.DIAMOND_BLOCK, 0));
   }

   List<String> notes() {
      return this.notes;
   }

   boolean xpFailed() {
      return this.repeatCount;
   }

   boolean tick(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3) {
      if (this.pauseTicks > 0) {
         this.pauseTicks--;
         return false;
      } else {
         for (int i = 0; i < 3; i++) {
            InventoryTask qbf2 = this.steps.peek();
            if (qbf2 == null) {
               return true;
            }

            if (!arg3.getCarried().isEmpty() && qbf2.kind != CraftStepKind.CLEAR) {
               putBack(arg, arg2, arg3, -1);
               return false;
            }

            CraftStep qbl2 = this.runStep(arg, arg2, arg3, qbf2);
            if (qbl2 != CraftStep.WAIT && SupplyBaseRoutine.trace != null) {
               SupplyBaseRoutine.log(
                  "craft "
                     + qbf2.kind
                     + (qbf2.item == null ? "" : " " + qbf2.item)
                     + " "
                     + qbl2
                     + " grid="
                     + gridToString(arg3)
                     + " out="
                     + arg3.getResultSlot().getItem()
               );
            }

            if (qbl2 != CraftStep.DONE && qbl2 != CraftStep.FAIL) {
               if (qbl2 == CraftStep.WAIT) {
                  return false;
               }
            } else {
               if (this.steps.peek() == qbf2) {
                  this.steps.poll();
               }

               if (qbl2 == CraftStep.FAIL) {
                  this.steps.addFirst(new InventoryTask(CraftStepKind.CLEAR, null, null, 0));
               }

               this.waitTicks = 0;
               this.lastGridHash = -1;
               this.qbu = 0;
            }
         }

         return false;
      }
   }

   private CraftStep runStep(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, InventoryTask arg4) {
      List list = arg3.getInputGridSlots();

      return switch (arg4.kind) {
         case COMPRESS -> this.stepCompress(arg, arg2, arg3, list, arg4);
         case UNPACK -> this.stepUnpack(arg, arg2, arg3, list, arg4);
         case SPLIT -> this.stepSplit(arg, arg2, arg3, list, arg4);
         case XP -> this.stepCraftXp(arg, arg2, arg3, list);
         case PLAN_XP -> this.stepPlanXp(arg2, arg3);
         case KEEP -> {
            int i = count(arg3, arg2, arg4.item);
            if (i < arg4.amount && count(arg3, arg2, arg4.result) != 0) {
               this.steps.poll();
               this.steps.addFirst(new InventoryTask(CraftStepKind.UNPACK, arg4.result, arg4.item, Math.min(count(arg3, arg2, arg4.result), (arg4.amount - i + 8) / 9)));
               yield CraftStep.ACT;
            } else {
               yield CraftStep.DONE;
            }
         }
         case CLEAR -> this.clearGrid(arg, arg2, arg3, list, null);
      };
   }

   private CraftStep stepCompress(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, List<Slot> list, InventoryTask arg4) {
      if (gridHasForeign(list, arg4.item, null)) {
         return this.clearGrid(arg, arg2, arg3, list, arg4.item);
      } else {
         int i = count(arg3, arg2, arg4.item);
         int i2 = Integer.MAX_VALUE;
         int i3 = 0;

         for (Slot slot : list) {
            i2 = Math.min(i2, slot.getItem().getCount());
            i3 += slot.getItem().getCount();
         }

         if (i >= 9 && i2 < 64) {
            Slot slot2 = largestStackSlot(arg3, arg2, arg4.item);
            if (slot2.getItem().getCount() < 9) {
               Slot slot3 = smallerStackSlot(arg3, arg2, arg4.item, slot2);
               click(arg, arg2, arg3, slot3.index, 0, ClickType.PICKUP);
               click(arg, arg2, arg3, slot2.index, 0, ClickType.PICKUP);
               putBack(arg, arg2, arg3, slot3.index);
               return CraftStep.ACT;
            } else {
               int i4 = slot2.index;
               click(arg, arg2, arg3, i4, 0, ClickType.PICKUP);
               spreadCarried(arg, arg2, arg3, list);
               putBack(arg, arg2, arg3, i4);
               return CraftStep.ACT;
            }
         } else if (i2 >= 1) {
            return this.takeResult(arg, arg2, arg3, arg4.result);
         } else {
            return i3 > 0 ? this.clearGrid(arg, arg2, arg3, list, null) : CraftStep.DONE;
         }
      }
   }

   private CraftStep stepUnpack(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, List<Slot> list, InventoryTask arg4) {
      Slot slot = (Slot)list.get(4);
      if (gridHasForeign(list, arg4.item, slot)) {
         return this.clearGrid(arg, arg2, arg3, list, null);
      } else {
         if (!arg4.started) {
            arg4.started = true;
            int i = slot.getItem().getCount();
            if (i < arg4.amount && count(arg3, arg2, arg4.item) > 0) {
               Slot slot2 = largestStackSlot(arg3, arg2, arg4.item);
               int i2 = arg4.amount - i;
               click(arg, arg2, arg3, slot2.index, 0, ClickType.PICKUP);
               if (arg3.getCarried().getCount() <= i2) {
                  click(arg, arg2, arg3, slot.index, 0, ClickType.PICKUP);
               } else {
                  for (int i3 = 0; i3 < i2; i3++) {
                     click(arg, arg2, arg3, slot.index, 1, ClickType.PICKUP);
                  }
               }

               putBack(arg, arg2, arg3, slot2.index);
               return CraftStep.ACT;
            }
         }

         return slot.hasItem() ? this.takeResult(arg, arg2, arg3, arg4.result) : CraftStep.DONE;
      }
   }

   private CraftStep stepSplit(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, List<Slot> list, InventoryTask arg4) {
      Slot slot = (Slot)list.get(4);
      if (gridHasForeign(list, arg4.item, slot)) {
         return this.clearGrid(arg, arg2, arg3, list, null);
      } else if (slot.hasItem()) {
         return this.takeResult(arg, arg2, arg3, arg4.result);
      } else {
         int i = count(arg3, arg2, arg4.result);
         if (count(arg3, arg2, arg4.item) != 0 && (arg4.amount <= 0 || i < arg4.amount)) {
            int i2 = arg4.amount > 0 ? (arg4.amount - i + 8) / 9 : 64;
            Slot slot2 = largestStackSlot(arg3, arg2, arg4.item);
            click(arg, arg2, arg3, slot2.index, 0, ClickType.PICKUP);
            if (arg3.getCarried().getCount() > i2 && i2 <= 12) {
               for (int i3 = 0; i3 < i2; i3++) {
                  click(arg, arg2, arg3, slot.index, 1, ClickType.PICKUP);
               }
            } else {
               click(arg, arg2, arg3, slot.index, 0, ClickType.PICKUP);
            }

            putBack(arg, arg2, arg3, slot2.index);
            return CraftStep.ACT;
         } else {
            return CraftStep.DONE;
         }
      }
   }

   private CraftStep stepCraftXp(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, List<Slot> list) {
      if (this.repeatCount) {
         return this.clearGrid(arg, arg2, arg3, list, null);
      } else {
         Slot slot = (Slot)list.get(4);
         List list2 = List.of((Slot)list.get(1), (Slot)list.get(3), (Slot)list.get(5), (Slot)list.get(7));

         for (int i : new int[]{0, 2, 6, 8}) {
            if (((Slot)list.get(i)).hasItem()) {
               click(arg, arg2, arg3, ((Slot)list.get(i)).index, 0, ClickType.QUICK_MOVE);
               return CraftStep.ACT;
            }
         }

         if (slot.hasItem() && !slot.getItem().is(Items.DIAMOND)) {
            click(arg, arg2, arg3, slot.index, 0, ClickType.QUICK_MOVE);
            return CraftStep.ACT;
         } else {
            for (Slot slot4 : (Iterable<Slot>)(list2)) {
               if (slot4.hasItem() && !slot4.getItem().is(Items.GOLD_NUGGET)) {
                  click(arg, arg2, arg3, slot4.index, 0, ClickType.QUICK_MOVE);
                  return CraftStep.ACT;
               }
            }

            int i2 = count(arg3, arg2, Items.DIAMOND);
            int i3 = count(arg3, arg2, Items.GOLD_NUGGET);
            int i4 = 0;

            for (Slot slot2 : (Iterable<Slot>)(list2)) {
               if (!slot2.hasItem()) {
                  i4++;
               }
            }

            if ((slot.hasItem() || i2 != 0) && (i4 <= 0 || i3 >= Math.max(4, i4))) {
               if (slot.getItem().getCount() < 64 && i2 > 0) {
                  Slot slot5 = largestStackSlot(arg3, arg2, Items.DIAMOND);
                  click(arg, arg2, arg3, slot5.index, 0, ClickType.PICKUP);
                  click(arg, arg2, arg3, slot.index, 0, ClickType.PICKUP);
                  putBack(arg, arg2, arg3, slot5.index);
                  return CraftStep.ACT;
               } else {
                  int i5 = Integer.MAX_VALUE;

                  for (Slot slot3 : (Iterable<Slot>)(list2)) {
                     i5 = Math.min(i5, slot3.getItem().getCount());
                  }

                  if (i5 < 64 && i3 >= 4) {
                     Slot slot6 = largestStackSlot(arg3, arg2, Items.GOLD_NUGGET);
                     if (slot6.getItem().getCount() < 4) {
                        Slot slot7 = smallerStackSlot(arg3, arg2, Items.GOLD_NUGGET, slot6);
                        click(arg, arg2, arg3, slot7.index, 0, ClickType.PICKUP);
                        click(arg, arg2, arg3, slot6.index, 0, ClickType.PICKUP);
                        putBack(arg, arg2, arg3, slot7.index);
                        return CraftStep.ACT;
                     } else {
                        click(arg, arg2, arg3, slot6.index, 0, ClickType.PICKUP);
                        spreadCarried(arg, arg2, arg3, list2);
                        putBack(arg, arg2, arg3, slot6.index);
                        return CraftStep.ACT;
                     }
                  } else if (slot.hasItem() && i5 >= 1) {
                     CraftStep qbl2 = this.takeResult(arg, arg2, arg3, null);
                     if (qbl2 == CraftStep.FAIL && this.waitTicks < 0) {
                        this.repeatCount = true;
                        this.notes.add("сервер не дал крафт опыта (алмаз + 4 самородка)");
                     }

                     return qbl2;
                  } else {
                     return this.clearGrid(arg, arg2, arg3, list, null);
                  }
               }
            } else {
               return this.clearGrid(arg, arg2, arg3, list, null);
            }
         }
      }
   }

   private CraftStep stepPlanXp(LocalPlayer arg, CraftingMenu arg2) {
      int i = count(arg2, arg, Items.DIAMOND_BLOCK);
      int i2 = count(arg2, arg, Items.DIAMOND);
      int i3 = count(arg2, arg, Items.GOLD_BLOCK);
      int i4 = count(arg2, arg, Items.GOLD_INGOT);
      int i5 = count(arg2, arg, Items.GOLD_NUGGET);
      int i6 = Math.min(15, i - 2);
      if (i6 <= 0) {
         this.notes.add("мало алмазов на опыт");
         return CraftStep.DONE;
      } else {
         int i7 = 4 * (i6 * 9 + i2);
         int i8 = i4 * 9 + i5;
         int i9 = Math.max(0, Math.min(i3 - 2, (i7 - i8 + 80) / 81));
         if (i8 + i9 * 81 < 4) {
            this.notes.add("мало золота на опыт");
            return CraftStep.DONE;
         } else {
            ArrayList list = new ArrayList();
            list.add(new InventoryTask(CraftStepKind.UNPACK, Items.DIAMOND_BLOCK, Items.DIAMOND, i6));
            if (i9 > 0) {
               list.add(new InventoryTask(CraftStepKind.UNPACK, Items.GOLD_BLOCK, Items.GOLD_INGOT, i9));
            }

            list.add(new InventoryTask(CraftStepKind.SPLIT, Items.GOLD_INGOT, Items.GOLD_NUGGET, i7));
            list.add(new InventoryTask(CraftStepKind.XP, null, null, 0));
            list.add(new InventoryTask(CraftStepKind.CLEAR, null, null, 0));
            list.add(new InventoryTask(CraftStepKind.COMPRESS, Items.GOLD_NUGGET, Items.GOLD_INGOT, 0));
            list.add(new InventoryTask(CraftStepKind.COMPRESS, Items.GOLD_INGOT, Items.GOLD_BLOCK, 0));
            list.add(new InventoryTask(CraftStepKind.COMPRESS, Items.DIAMOND, Items.DIAMOND_BLOCK, 0));
            this.steps.poll();

            for (int i10 = list.size() - 1; i10 >= 0; i10--) {
               this.steps.addFirst((InventoryTask)list.get(i10));
            }

            return CraftStep.DONE;
         }
      }
   }

   private CraftStep takeResult(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, Item arg4) {
      Slot slot = arg3.getResultSlot();
      ItemStack stack = slot.getItem();
      boolean flag = arg4 != null
         ? !stack.is(arg4)
         : stack.is(Items.GOLD_NUGGET)
            || stack.is(Items.GOLD_INGOT)
            || stack.is(Items.GOLD_BLOCK)
            || stack.is(Items.DIAMOND)
            || stack.is(Items.DIAMOND_BLOCK);
      if (slot.hasItem() && !flag) {
         this.waitTicks = 0;
         int i = gridHash(arg3.getInputGridSlots());
         if (i == this.lastGridHash) {
            if (++this.qbu >= 3) {
               this.notes.add("нет места в инвентаре для крафта");
               return CraftStep.FAIL;
            }
         } else {
            this.qbu = 0;
         }

         this.lastGridHash = i;
         click(arg, arg2, arg3, slot.index, 0, ClickType.QUICK_MOVE);
         this.pauseTicks = resultDelayTicks(arg, arg2);
         return CraftStep.ACT;
      } else if (++this.waitTicks > craftWaitLimit(arg, arg2)) {
         this.waitTicks = -1;
         if (arg4 != null) {
            this.notes.add("верстак не дал " + arg4.getName().getString());
         }

         return CraftStep.FAIL;
      } else {
         return CraftStep.WAIT;
      }
   }

   private CraftStep clearGrid(Minecraft arg, LocalPlayer arg2, CraftingMenu arg3, List<Slot> list, Item arg4) {
      if (!arg3.getCarried().isEmpty()) {
         putBack(arg, arg2, arg3, -1);
         return CraftStep.ACT;
      } else {
         for (Slot slot : list) {
            if (slot.hasItem() && (arg4 == null || !slot.getItem().is(arg4))) {
               int i = slot.getItem().getCount();
               if (slot.index == this.lastClearSlot && i == this.lastClearCount) {
                  if (++this.clearRepeatCount > 4) {
                     this.notes.add("нет места в инвентаре, часть осталась в верстаке");
                     return CraftStep.DONE;
                  }
               } else {
                  this.clearRepeatCount = 0;
               }

               this.lastClearSlot = slot.index;
               this.lastClearCount = i;
               click(arg, arg2, arg3, slot.index, 0, ClickType.QUICK_MOVE);
               return CraftStep.ACT;
            }
         }

         return CraftStep.DONE;
      }
   }

   private static String gridToString(CraftingMenu arg) {
      StringBuilder stringBuilder = new StringBuilder("[");

      for (Slot slot : arg.getInputGridSlots()) {
         stringBuilder.append(slot.getItem().getCount()).append(' ');
      }

      return stringBuilder.append(']').toString();
   }

   private static boolean gridHasForeign(List<Slot> list, Item arg, Slot arg2) {
      for (Slot slot : list) {
         if (slot.hasItem() && (!slot.getItem().is(arg) || arg2 != null && slot != arg2)) {
            return true;
         }
      }

      return false;
   }

   private static int gridHash(List<Slot> list) {
      int i = 17;

      for (Slot slot : list) {
         i = i * 31 + slot.getItem().getCount();
      }

      return i;
   }

   private static int latencyMs(Minecraft arg, LocalPlayer arg2) {
      if (arg.getConnection() == null) {
         return 100;
      } else {
         PlayerInfo playerListEntry = arg.getConnection().getPlayerInfo(arg2.getUUID());
         return playerListEntry == null ? 100 : Math.max(0, playerListEntry.getLatency());
      }
   }

   private static int resultDelayTicks(Minecraft arg, LocalPlayer arg2) {
      return Math.min(14, 3 + latencyMs(arg, arg2) / 50);
   }

   private static int craftWaitLimit(Minecraft arg, LocalPlayer arg2) {
      return Math.min(100, 30 + latencyMs(arg, arg2) / 20);
   }

   private static void click(Minecraft arg, LocalPlayer arg2, AbstractContainerMenu arg3, int i, int j, ClickType arg4) {
      arg.gameMode.handleInventoryMouseClick(arg3.containerId, i, j, arg4, arg2);
   }

   private static void spreadCarried(Minecraft arg, LocalPlayer arg2, AbstractContainerMenu arg3, List<Slot> list) {
      click(arg, arg2, arg3, -999, AbstractContainerMenu.getQuickcraftMask(0, 0), ClickType.QUICK_CRAFT);

      for (Slot slot : list) {
         click(arg, arg2, arg3, slot.index, AbstractContainerMenu.getQuickcraftMask(1, 0), ClickType.QUICK_CRAFT);
      }

      click(arg, arg2, arg3, -999, AbstractContainerMenu.getQuickcraftMask(2, 0), ClickType.QUICK_CRAFT);
   }

   static void putBack(Minecraft arg, LocalPlayer arg2, AbstractContainerMenu arg3, int i) {
      for (int i2 = 0; i2 < 4 && !arg3.getCarried().isEmpty(); i2++) {
         ItemStack stack = arg3.getCarried();
         int i3 = -1;
         if (i >= 0 && i < arg3.slots.size()) {
            ItemStack stack2 = ((Slot)arg3.slots.get(i)).getItem();
            if (stack2.isEmpty() || ItemStack.isSameItemSameComponents(stack2, stack) && stack2.getCount() < stack2.getMaxStackSize()) {
               i3 = i;
            }
         }

         if (i3 < 0) {
            for (Slot slot : arg3.slots) {
               if (slot.container == arg2.getInventory()
                  && slot.hasItem()
                  && ItemStack.isSameItemSameComponents(slot.getItem(), stack)
                  && slot.getItem().getCount() < slot.getItem().getMaxStackSize()) {
                  i3 = slot.index;
                  break;
               }
            }
         }

         if (i3 < 0) {
            for (Slot slot2 : arg3.slots) {
               if (slot2.container == arg2.getInventory() && !slot2.hasItem() && slot2.getContainerSlot() < 36) {
                  i3 = slot2.index;
                  break;
               }
            }
         }

         click(arg, arg2, arg3, i3 < 0 ? -999 : i3, 0, ClickType.PICKUP);
         i = -1;
      }
   }

   static int count(AbstractContainerMenu arg, LocalPlayer arg2, Item arg3) {
      int i = 0;

      for (Slot slot : arg.slots) {
         if (slot.container == arg2.getInventory() && slot.getItem().is(arg3)) {
            i += slot.getItem().getCount();
         }
      }

      return i;
   }

   private static Slot largestStackSlot(AbstractContainerMenu arg, LocalPlayer arg2, Item arg3) {
      Slot slot = null;

      for (Slot slot2 : arg.slots) {
         if (slot2.container == arg2.getInventory()
            && slot2.getItem().is(arg3)
            && (slot == null || slot2.getItem().getCount() > slot.getItem().getCount())) {
            slot = slot2;
         }
      }

      return slot;
   }

   private static Slot smallerStackSlot(AbstractContainerMenu arg, LocalPlayer arg2, Item arg3, Slot arg4) {
      Slot slot = null;

      for (Slot slot2 : arg.slots) {
         if (slot2 != arg4
            && slot2.container == arg2.getInventory()
            && slot2.getItem().is(arg3)
            && (slot == null || slot2.getItem().getCount() < slot.getItem().getCount())) {
            slot = slot2;
         }
      }

      return slot;
   }
}
