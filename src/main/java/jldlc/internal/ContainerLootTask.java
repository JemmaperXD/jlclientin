package jldlc.internal;

import java.util.ArrayList;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;

public final class ContainerLootTask {
   private static final int EXTRA_CLICKS = 6;
   private final Predicate<ItemStack> itemFilter;
   private final Inventory inventory;
   private final Random random;
   private final int maxSingles;
   private PlaceStage state = PlaceStage.PICK;
   private int takeSlot;
   private int placeSlot;
   private int singlesPlaced;
   private int retries;
   private int clicks;
   private long nextActionAt;
   private boolean gaveUp;

   private ContainerLootTask(Predicate<ItemStack> predicate, Inventory arg, Random random, int i, int j, int k) {
      this.itemFilter = predicate;
      this.inventory = arg;
      this.random = random;
      this.maxSingles = Math.max(1, i);
      this.takeSlot = j;
      this.placeSlot = k;
   }

   public static ContainerLootTask plan(AbstractContainerMenu arg, Inventory arg2, Predicate<ItemStack> predicate, int i, Random random, long l) {
      int i2 = randomTakeSlot(arg, arg2, predicate, random);
      if (i2 == -1) {
         return null;
      } else {
         int i3 = randomPlaceSlot(arg, arg2, ((Slot)arg.slots.get(i2)).getItem(), random);
         if (i3 == -1) {
            return null;
         } else {
            ContainerLootTask pmf2 = new ContainerLootTask(predicate, arg2, random, i, i2, i3);
            pmf2.nextActionAt = l + travelDelay(random);
            return pmf2;
         }
      }
   }

   public MovePlanStatus drive(AbstractContainerMenu arg, long l, MenuClickCallback arg2) {
      if (this.state == PlaceStage.DONE) {
         return this.gaveUp ? MovePlanStatus.GAVE_UP : MovePlanStatus.DONE;
      } else if (l < this.nextActionAt) {
         return MovePlanStatus.WAIT;
      } else {
         if (this.clicks > this.maxSingles + 2 + 6) {
            if (arg.getCarried().isEmpty() || this.retries >= 8) {
               return this.finish(true);
            }

            this.retries++;
            this.state = PlaceStage.RETURN;
         }

         ItemStack stack = arg.getCarried();
         switch (this.state) {
            case PICK:
               if (!stack.isEmpty()) {
                  this.state = PlaceStage.RETURN;
                  return MovePlanStatus.WAIT;
               } else {
                  if (!this.takeSlotValid(arg, this.takeSlot)) {
                     this.takeSlot = randomTakeSlot(arg, this.inventory, this.itemFilter, this.random);
                     if (this.takeSlot == -1) {
                        return this.finish(true);
                     }
                  }

                  int i2 = ((Slot)arg.slots.get(this.takeSlot)).getItem().getCount();
                  this.click(arg2, this.takeSlot, 0, l);
                  this.state = i2 <= this.maxSingles ? PlaceStage.PLACE_ALL : PlaceStage.PLACE_ONE;
                  return MovePlanStatus.CLICKED;
               }
            case PLACE_ALL:
            case PLACE_ONE:
               if (stack.isEmpty()) {
                  if (++this.retries > 2) {
                     return this.finish(true);
                  }

                  this.state = PlaceStage.PICK;
                  this.nextActionAt = l + clickDelay(this.random);
                  return MovePlanStatus.WAIT;
               } else if (!this.itemFilter.test(stack)) {
                  this.state = PlaceStage.RETURN;
                  return MovePlanStatus.WAIT;
               } else {
                  if (!placeSlotValid(arg, this.inventory, this.placeSlot, stack)) {
                     this.placeSlot = randomPlaceSlot(arg, this.inventory, stack, this.random);
                     if (this.placeSlot == -1) {
                        this.state = PlaceStage.RETURN;
                        return MovePlanStatus.WAIT;
                     }
                  }

                  if (this.state == PlaceStage.PLACE_ALL) {
                     this.click(arg2, this.placeSlot, 0, l);
                     this.state = PlaceStage.VERIFY;
                     this.nextActionAt = l + settleDelay(this.random);
                  } else {
                     this.click(arg2, this.placeSlot, 1, l);
                     if (++this.singlesPlaced >= this.maxSingles) {
                        this.state = PlaceStage.RETURN;
                     }
                  }

                  return MovePlanStatus.CLICKED;
               }
            case RETURN:
               if (stack.isEmpty()) {
                  this.state = PlaceStage.VERIFY;
                  this.nextActionAt = l + settleDelay(this.random);
                  return MovePlanStatus.WAIT;
               } else {
                  int i = stashSlot(arg, this.inventory, stack, this.takeSlot);
                  if (i == -1) {
                     return this.finish(true);
                  }

                  this.click(arg2, i, 0, l);
                  this.state = PlaceStage.VERIFY;
                  this.nextActionAt = l + settleDelay(this.random);
                  return MovePlanStatus.CLICKED;
               }
            case VERIFY:
               if (!stack.isEmpty()) {
                  if (++this.retries > 3) {
                     return this.finish(true);
                  }

                  this.state = PlaceStage.RETURN;
                  this.nextActionAt = l + clickDelay(this.random);
                  return MovePlanStatus.WAIT;
               }

               return this.finish(false);
            default:
               return this.finish(true);
         }
      }
   }

   public void abort() {
      if (this.state != PlaceStage.DONE) {
         this.state = PlaceStage.RETURN;
         this.nextActionAt = 0L;
      }
   }

   public boolean isDone() {
      return this.state == PlaceStage.DONE;
   }

   private MovePlanStatus finish(boolean bl) {
      this.state = PlaceStage.DONE;
      this.gaveUp = bl;
      return bl ? MovePlanStatus.GAVE_UP : MovePlanStatus.DONE;
   }

   private void click(MenuClickCallback arg, int i, int j, long l) {
      arg.click(i, j, ClickType.PICKUP);
      this.clicks++;
      this.nextActionAt = l + clickDelay(this.random);
   }

   private boolean takeSlotValid(AbstractContainerMenu arg, int i) {
      if (i >= 0 && i < arg.slots.size()) {
         Slot slot = (Slot)arg.slots.get(i);
         return slot.container != this.inventory && slot.hasItem() && this.itemFilter.test(slot.getItem());
      } else {
         return false;
      }
   }

   private static boolean placeSlotValid(AbstractContainerMenu arg, Inventory arg2, int i, ItemStack arg3) {
      if (i >= 0 && i < arg.slots.size()) {
         Slot slot = (Slot)arg.slots.get(i);
         if (slot.container != arg2 || slot.getContainerSlot() >= 36) {
            return false;
         } else if (!slot.hasItem()) {
            return true;
         } else {
            ItemStack stack = slot.getItem();
            return ItemStack.isSameItemSameComponents(stack, arg3) && stack.getCount() < stack.getMaxStackSize();
         }
      } else {
         return false;
      }
   }

   private static int randomTakeSlot(AbstractContainerMenu arg, Inventory arg2, Predicate<ItemStack> predicate, Random random) {
      ArrayList list = new ArrayList();

      for (int i = 0; i < arg.slots.size(); i++) {
         Slot slot = (Slot)arg.slots.get(i);
         if (slot.container != arg2 && slot.hasItem() && predicate.test(slot.getItem())) {
            list.add(i);
         }
      }

      return list.isEmpty() ? -1 : (Integer)list.get(random.nextInt(list.size()));
   }

   private static int randomPlaceSlot(AbstractContainerMenu arg, Inventory arg2, ItemStack arg3, Random random) {
      ArrayList list = new ArrayList();
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();

      for (int i = 0; i < arg.slots.size(); i++) {
         Slot slot = (Slot)arg.slots.get(i);
         if (slot.container == arg2 && slot.getContainerSlot() < 36) {
            if (!slot.hasItem()) {
               (slot.getContainerSlot() < 9 ? list : list2).add(i);
            } else if (ItemStack.isSameItemSameComponents(slot.getItem(), arg3) && slot.getItem().getCount() < slot.getItem().getMaxStackSize()) {
               list3.add(i);
            }
         }
      }

      ArrayList list4 = !list.isEmpty() ? list : (!list2.isEmpty() ? list2 : list3);
      return list4.isEmpty() ? -1 : (Integer)list4.get(random.nextInt(list4.size()));
   }

   public static int stashSlot(AbstractContainerMenu arg, Inventory arg2, ItemStack arg3, int i) {
      if (arg3.isEmpty()) {
         return -1;
      } else if (slotAccepts(arg, arg2, i, arg3, false)) {
         return i;
      } else {
         int i2 = -1;

         for (int i3 = 0; i3 < arg.slots.size(); i3++) {
            Slot slot = (Slot)arg.slots.get(i3);
            if (slot.container != arg2) {
               if (!slot.hasItem()) {
                  return i3;
               }

               if (i2 == -1 && slotAccepts(arg, arg2, i3, arg3, false)) {
                  i2 = i3;
               }
            }
         }

         if (i2 != -1) {
            return i2;
         } else {
            for (int i4 = 0; i4 < arg.slots.size(); i4++) {
               if (slotAccepts(arg, arg2, i4, arg3, true)) {
                  return i4;
               }
            }

            return -1;
         }
      }
   }

   private static boolean slotAccepts(AbstractContainerMenu arg, Inventory arg2, int i, ItemStack arg3, boolean bl) {
      if (i >= 0 && i < arg.slots.size()) {
         Slot slot = (Slot)arg.slots.get(i);
         if (slot.container == arg2 == bl && (!bl || slot.getContainerSlot() < 36)) {
            if (!slot.hasItem()) {
               return slot.mayPlace(arg3);
            } else {
               ItemStack stack = slot.getItem();
               return ItemStack.isSameItemSameComponents(stack, arg3) && stack.getCount() < Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack));
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static long clickDelay(Random random) {
      double d = 72.0 * Math.exp(random.nextGaussian() * 0.28);
      if (random.nextDouble() < 0.05) {
         d += 100.0 + random.nextDouble() * 160.0;
      }

      return Math.round(Mth.clamp(d, 45.0, 320.0));
   }

   public static long travelDelay(Random random) {
      return Math.round(Mth.clamp(160.0 * Math.exp(random.nextGaussian() * 0.25), 110.0, 300.0));
   }

   public static long settleDelay(Random random) {
      return Math.round(Mth.clamp(150.0 * Math.exp(random.nextGaussian() * 0.2), 110.0, 260.0));
   }
}
