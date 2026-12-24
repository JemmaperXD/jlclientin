package jldlc.internal;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.tags.ItemTags;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;

public final class InventoryLayoutPlanner {
   public static final int SLOTS = 36;
   public static final int OFFHAND = 40;
   public static final int OUTSIDE = -999;
   public static final int DEBRIS_SLOT = 32;
   public static final int KEEP_DIAMONDS = 16;
   public static final int KEEP_GOLD = 14;
   public static final Item[] MARKERS = new Item[]{Items.REDSTONE, Items.LAPIS_LAZULI, Items.IRON_INGOT, Items.COAL};
   private static final Item[] layoutTemplate = new Item[36];
   private static final int[] fillOrder;

   private InventoryLayoutPlanner() {
   }

   public static int count(Inventory arg, Item arg2) {
      int i = 0;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = arg.getItem(i2);
         if (stack.is(arg2)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   public static int countAll(Player arg, Item arg2) {
      ItemStack stack = arg.getOffhandItem();
      return count(arg.getInventory(), arg2) + (stack.is(arg2) ? stack.getCount() : 0);
   }

   public static int food(Player arg) {
      return countAll(arg, Items.GOLDEN_CARROT);
   }

   public static int find(Inventory arg, Item arg2) {
      int i = -1;

      for (int i2 = 0; i2 < 36; i2++) {
         ItemStack stack = arg.getItem(i2);
         if (stack.is(arg2) && (i < 0 || stack.getCount() > arg.getItem(i).getCount())) {
            i = i2;
         }
      }

      return i;
   }

   public static int emptySlot(Inventory arg) {
      for (int i = 35; i >= 0; i--) {
         if (arg.getItem(i).isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   public static int durability(ItemStack arg) {
      return !arg.isEmpty() && arg.isDamageableItem() ? arg.getMaxDamage() - arg.getDamageValue() : -1;
   }

   public static int pickaxe(Inventory arg) {
      if (arg.getItem(0).is(ItemTags.PICKAXES)) {
         return 0;
      } else {
         int i = InventoryJobRunner.bestPickaxe(arg);
         if (i >= 0) {
            return i;
         } else {
            for (int i2 = 0; i2 < 36; i2++) {
               if (arg.getItem(i2).is(ItemTags.PICKAXES)) {
                  return i2;
               }
            }

            return -1;
         }
      }
   }

   public static int pickaxeDurability(LocalPlayer arg) {
      ItemStack stack = arg.getMainHandItem();
      if (stack.is(ItemTags.PICKAXES) && stack.isDamageableItem()) {
         return durability(stack);
      } else {
         int i = pickaxe(arg.getInventory());
         if (i >= 0) {
            return durability(arg.getInventory().getItem(i));
         } else {
            ItemStack stack2 = arg.getOffhandItem();
            return stack2.is(ItemTags.PICKAXES) ? durability(stack2) : -1;
         }
      }
   }

   public static boolean isFood(ItemStack arg) {
      return !arg.isEmpty() && arg.get(DataComponents.FOOD) != null
         ? !arg.is(Items.ROTTEN_FLESH)
            && !arg.is(Items.SPIDER_EYE)
            && !arg.is(Items.POISONOUS_POTATO)
            && !arg.is(Items.PUFFERFISH)
            && !arg.is(Items.CHORUS_FRUIT)
            && !arg.is(Items.SUSPICIOUS_STEW)
            && !arg.is(Items.ENCHANTED_GOLDEN_APPLE)
         : false;
   }

   public static boolean isLayoutItem(Item arg) {
      if (arg != Items.DIAMOND && arg != Items.GOLD_INGOT && arg != Items.ANCIENT_DEBRIS) {
         for (Item item : MARKERS) {
            if (item == arg) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public static boolean isMarker(Item arg) {
      for (Item item : MARKERS) {
         if (item == arg) {
            return true;
         }
      }

      return false;
   }

   public static boolean keeps(ItemStack arg) {
      if (arg.isEmpty()) {
         return false;
      } else if (arg.is(ItemTags.PICKAXES) || arg.isDamageableItem() || isFood(arg) || arg.is(Items.ENCHANTED_GOLDEN_APPLE)) {
         return true;
      } else {
         return !arg.is(Items.TOTEM_OF_UNDYING)
               && !arg.is(Items.EXPERIENCE_BOTTLE)
               && !arg.is(Items.NETHERITE_INGOT)
               && !arg.is(Items.NETHERITE_SCRAP)
               && !arg.is(Items.DIAMOND_BLOCK)
               && !arg.is(Items.GOLD_BLOCK)
               && !arg.is(Items.ENDER_PEARL)
               && !arg.is(Items.ELYTRA)
               && !arg.is(Items.EMERALD)
               && !arg.is(Items.EMERALD_BLOCK)
               && !arg.is(Items.NETHERITE_BLOCK)
            ? arg.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock
            : true;
      }
   }

   public static boolean throwable(ItemStack arg) {
      return !arg.isEmpty() && !keeps(arg) && !isLayoutItem(arg.getItem());
   }

   public static boolean ready(Inventory arg) {
      int i = 14 + (count(arg, Items.ANCIENT_DEBRIS) == 0 ? 1 : 0);
      return count(arg, Items.DIAMOND) >= 16 && count(arg, Items.GOLD_INGOT) >= i;
   }

   public static int keepGold(Inventory arg) {
      return 14 + (count(arg, Items.ANCIENT_DEBRIS) == 0 ? 1 : 0);
   }

   public static Item[] targets(Inventory arg, ItemStack arg2) {
      Item[] items = (Item[])layoutTemplate.clone();
      if (count(arg, Items.ANCIENT_DEBRIS) == 0) {
         items[32] = Items.GOLD_INGOT;
      }

      for (int i = 0; i < MARKERS.length; i++) {
         if (count(arg, MARKERS[i]) == 0) {
            items[9 + i] = null;
         }
      }

      int i4 = pickaxe(arg);
      boolean flag = arg2.isEmpty() || arg2.is(Items.GOLDEN_CARROT);
      int i2 = 0;

      for (int i3 = 0; i3 < 36; i3++) {
         ItemStack stack = arg.getItem(i3);
         if (!stack.isEmpty() && i3 != i4 && !isLayoutItem(stack.getItem()) && keeps(stack)) {
            if (flag && stack.is(Items.GOLDEN_CARROT)) {
               flag = false;
            } else {
               i2++;
            }
         }
      }

      for (int i5 = 1; i5 < 36; i5++) {
         if (items[i5] == null) {
            i2--;
         }
      }

      for (int i6 = fillOrder.length - 1; i6 >= 0 && i2 > 0; i6--) {
         if (items[fillOrder[i6]] != null) {
            items[fillOrder[i6]] = null;
            i2--;
         }
      }

      return items;
   }

   public static int misplaced(Inventory arg, Item[] args) {
      int i = 0;

      for (int i2 = 1; i2 < 36; i2++) {
         if (args[i2] != null && !arg.getItem(i2).is(args[i2])) {
            i++;
         }
      }

      return i;
   }

   public static SlotClick next(Inventory arg, ItemStack arg2, ItemStack arg3, Item[] args, boolean[] bls) {
      return next(arg, arg2, arg3, args, bls, false);
   }

   public static SlotClick next(Inventory arg, ItemStack arg2, ItemStack arg3, Item[] args, boolean[] bls, boolean bl) {
      if (arg2.isEmpty()) {
         int i = pickaxe(arg);
         if (i > 0 && !arg.getItem(0).is(ItemTags.PICKAXES)) {
            return new SlotClick(i, 0, ClickType.SWAP);
         } else {
            for (int i2 : fillOrder) {
               Item item = args[i2];
               if (item != null && !bls[i2]) {
                  ItemStack stack = arg.getItem(i2);
                  if (!stack.is(item)) {
                     if (!stack.isEmpty()) {
                        return new SlotClick(i2, 0, ClickType.PICKUP);
                     }

                     int i3 = bestDonorSlot(arg, args, item);
                     if (i3 >= 0) {
                        return new SlotClick(i3, 0, ClickType.PICKUP);
                     }

                     bls[i2] = true;
                  }
               }
            }

            if (!arg3.is(Items.GOLDEN_CARROT) && arg3.isEmpty()) {
               int i4 = find(arg, Items.GOLDEN_CARROT);
               if (i4 >= 0) {
                  return new SlotClick(i4, 40, ClickType.SWAP);
               }
            }

            return null;
         }
      } else {
         return !arg2.is(Items.GOLDEN_CARROT)
               || !arg3.isEmpty() && (!ItemStack.isSameItemSameComponents(arg3, arg2) || arg3.getCount() >= arg3.getMaxStackSize())
            ? placeHeld(arg, arg2, args, bls, bl)
            : new SlotClick(40, 0, ClickType.PICKUP);
      }
   }

   private static SlotClick placeHeld(Inventory arg, ItemStack arg2, Item[] args, boolean[] bls, boolean bl) {
      Item item = arg2.getItem();

      for (int i : fillOrder) {
         if (args[i] == item && !bls[i] && arg.getItem(i).isEmpty()) {
            return new SlotClick(i, arg2.getCount() > 1 ? 1 : 0, ClickType.PICKUP);
         }
      }

      int i2 = -1;

      for (int i3 = 0; i3 < 36; i3++) {
         ItemStack stack = arg.getItem(i3);
         if (!stack.isEmpty()
            && ItemStack.isSameItemSameComponents(stack, arg2)
            && stack.getCount() < stack.getMaxStackSize()
            && (i2 < 0 || args[i3] == item && args[i2] != item)) {
            i2 = i3;
         }
      }

      if (i2 >= 0) {
         return new SlotClick(i2, 0, ClickType.PICKUP);
      } else {
         for (int i4 = 35; i4 >= 1; i4--) {
            if (args[i4] == null && arg.getItem(i4).isEmpty()) {
               return new SlotClick(i4, 0, ClickType.PICKUP);
            }
         }

         if (!bl && !keeps(arg2) && !isLayoutItem(item)) {
            return new SlotClick(-999, 0, ClickType.PICKUP);
         } else {
            for (int i5 = fillOrder.length - 1; i5 >= 0; i5--) {
               int i6 = fillOrder[i5];
               if (arg.getItem(i6).isEmpty()) {
                  bls[i6] = true;
                  return new SlotClick(i6, 0, ClickType.PICKUP);
               }
            }

            return bl ? null : new SlotClick(-999, 0, ClickType.PICKUP);
         }
      }
   }

   private static int bestDonorSlot(Inventory arg, Item[] args, Item arg2) {
      int i = -1;
      int i2 = -1;

      for (int i3 = 0; i3 < 36; i3++) {
         ItemStack stack = arg.getItem(i3);
         if (stack.is(arg2)) {
            boolean flag = args[i3] == arg2;
            if (!flag || stack.getCount() >= 2) {
               int i4 = (flag ? 0 : 1000) + stack.getCount();
               if (i4 > i2) {
                  i2 = i4;
                  i = i3;
               }
            }
         }
      }

      return i;
   }

   static {
      for (int i = 1; i <= 8; i++) {
         layoutTemplate[i] = Items.DIAMOND;
      }

      for (int i4 = 0; i4 < MARKERS.length; i4++) {
         layoutTemplate[9 + i4] = MARKERS[i4];
      }

      for (int i5 = 13; i5 <= 26; i5++) {
         layoutTemplate[i5] = Items.GOLD_INGOT;
      }

      for (int i6 = 27; i6 <= 35; i6++) {
         layoutTemplate[i6] = Items.DIAMOND;
      }

      layoutTemplate[32] = Items.ANCIENT_DEBRIS;
      int[] is = new int[35];
      int i2 = 0;
      int i3 = 9;

      while (i3 <= 12) {
         is[i2++] = i3++;
      }

      is[i2++] = 32;
      i3 = 13;

      while (i3 <= 26) {
         is[i2++] = i3++;
      }

      for (int i7 = 27; i7 <= 35; i7++) {
         if (i7 != 32) {
            is[i2++] = i7;
         }
      }

      i3 = 1;

      while (i3 <= 8) {
         is[i2++] = i3++;
      }

      fillOrder = is;
   }
}
