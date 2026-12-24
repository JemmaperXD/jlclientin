package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.HudManager;
import jldlc.internal.Icons;
import jldlc.internal.ContainerSlots;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;

public class ChestSorter extends Module {
   private static ChestSorter instance;
   private final KeybindSetting key = this.add(new KeybindSetting("Key", 82));
   private final EnumSetting order = this.add(
      new EnumSetting(
         "Order", "Type", "Type", "Name", "Count"
      )
   );
   private final BoolSetting mergeStacks = this.add(new BoolSetting("Merge stacks", true));
   private final NumberSetting speed = this.add(new NumberSetting("Speed", 3.0, 1.0, 8.0, 1.0).suffix("/tick"));
   private final BoolSetting notify = this.add(new BoolSetting("Notify", true));
   private static final int MAX_CLICKS = 600;
   private boolean wasKeyDown;
   private boolean sorting;
   private int containerId = -1;
   private int clicks;

   public ChestSorter() {
      super("ChestSorter", "Sorts the open chest on a key", Category.PLAYER);
      instance = this;
   }

   public static boolean busy() {
      return instance != null && instance.sorting;
   }

   @Override
   protected void onDisable() {
      this.sorting = false;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      boolean flag = arg.screen instanceof AbstractContainerScreen && ContainerSlots.isStorage(arg.screen);
      boolean flag2 = flag && this.key.isBound() && KeyCodes.isDown(arg, this.key.get());
      if (flag2 && !this.wasKeyDown && !this.sorting && !ChestLooter.busy()) {
         this.startSorting(arg);
      }

      this.wasKeyDown = flag2;
      if (this.sorting) {
         if (arg.screen instanceof AbstractContainerScreen handledScreen && handledScreen.getMenu().containerId == this.containerId) {
            AbstractContainerMenu handler = handledScreen.getMenu();
            List list = ContainerSlots.own(handler, arg.player.getInventory());

            for (int i = 0; i < this.speed.getInt() && this.sorting; i++) {
               if (this.clicks > 600) {
                  this.finishSorting(
                     Localization.s("Sorting stopped", "Сортировка остановлена"),
                     false
                  );
                  return;
               }

               if (!handler.getCarried().isEmpty()) {
                  Slot slot = findEmptySlot(list);
                  if (slot == null) {
                     this.finishSorting(
                        Localization.s(
                           "Put the item on the cursor down",
                           "Уберите предмет с курсора"
                        ),
                        false
                     );
                     return;
                  }

                  this.clickSlot(arg, handler, slot);
               } else if ((!this.mergeStacks.get() || !this.tryMerge(arg, handler, list)) && !this.sortSlots(arg, handler, list)) {
                  this.finishSorting(
                     Localization.s("Sorted", "Отсортировано")
                        + " · "
                        + this.clicks
                        + Localization.s(" clicks", " кликов"),
                     true
                  );
               }
            }
         } else {
            this.sorting = false;
         }
      }
   }

   private void startSorting(Minecraft arg) {
      AbstractContainerScreen handledScreen = (AbstractContainerScreen)arg.screen;
      if (!handledScreen.getMenu().getCarried().isEmpty()) {
         if (this.notify.get()) {
            HudManager.alert(
               this.getName(),
               Localization.s(
                  "Put the item on the cursor down first",
                  "Сначала уберите предмет с курсора"
               ),
               Icons.INFO,
               false
            );
         }
      } else {
         this.sorting = true;
         this.containerId = handledScreen.getMenu().containerId;
         this.clicks = 0;
      }
   }

   private void finishSorting(String string, boolean bl) {
      this.sorting = false;
      if (this.notify.get()) {
         HudManager.alert(this.getName(), string, bl ? Icons.CHECK : Icons.INFO, bl);
      }
   }

   private void clickSlot(Minecraft arg, AbstractContainerMenu arg2, Slot arg3) {
      ContainerSlots.click(arg, arg2, arg3.index, 0, ClickType.PICKUP);
      this.clicks++;
   }

   private static Slot findEmptySlot(List<Slot> list) {
      for (Slot slot : list) {
         if (!slot.hasItem()) {
            return slot;
         }
      }

      return null;
   }

   private boolean tryMerge(Minecraft arg, AbstractContainerMenu arg2, List<Slot> list) {
      for (int i = 0; i < list.size(); i++) {
         ItemStack stack = ((Slot)list.get(i)).getItem();
         if (!stack.isEmpty() && stack.getCount() < stack.getMaxStackSize()) {
            for (int i2 = list.size() - 1; i2 > i; i2--) {
               ItemStack stack2 = ((Slot)list.get(i2)).getItem();
               if (!stack2.isEmpty() && stack2.getCount() < stack2.getMaxStackSize() && ItemStack.isSameItemSameComponents(stack, stack2)) {
                  this.clickSlot(arg, arg2, (Slot)list.get(i2));
                  this.clickSlot(arg, arg2, (Slot)list.get(i));
                  if (!arg2.getCarried().isEmpty()) {
                     this.clickSlot(arg, arg2, (Slot)list.get(i2));
                  }

                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean sortSlots(Minecraft arg, AbstractContainerMenu arg2, List<Slot> list) {
      ArrayList list2 = new ArrayList();

      for (Slot slot : list) {
         if (slot.hasItem()) {
            list2.add(slot.getItem());
         }
      }

      list2.sort(this.comparator());

      for (int i2 = 0; i2 < list.size(); i2++) {
         ItemStack stack2 = i2 < list2.size() ? (ItemStack)list2.get(i2) : ItemStack.EMPTY;
         ItemStack stack = ((Slot)list.get(i2)).getItem();
         if (!stacksMatch(stack, stack2)) {
            if (stack2.isEmpty()) {
               return false;
            }

            for (int i = i2 + 1; i < list.size(); i++) {
               if (stacksMatch(((Slot)list.get(i)).getItem(), stack2)) {
                  this.clickSlot(arg, arg2, (Slot)list.get(i));
                  this.clickSlot(arg, arg2, (Slot)list.get(i2));
                  if (!arg2.getCarried().isEmpty()) {
                     this.clickSlot(arg, arg2, (Slot)list.get(i));
                  }

                  return true;
               }
            }

            return false;
         }
      }

      return false;
   }

   private static boolean stacksMatch(ItemStack arg, ItemStack arg2) {
      return !arg.isEmpty() && !arg2.isEmpty()
         ? arg.getCount() == arg2.getCount() && ItemStack.isSameItemSameComponents(arg, arg2)
         : arg.isEmpty() == arg2.isEmpty();
   }

   private Comparator<ItemStack> comparator() {
      Comparator<ItemStack> comparator = Comparator.comparing(arg -> arg.getHoverName().getString().toLowerCase(Locale.ROOT));
      Comparator comparator2 = Comparator.comparingInt(ItemStack::getCount).reversed();
      Comparator<ItemStack> comparator3 = Comparator.comparingInt(arg -> BuiltInRegistries.ITEM.getId(arg.getItem()));
      String text = this.order.get();

      return switch (text) {
         case "Name" -> comparator.thenComparing(comparator3).thenComparing(comparator2);
         case "Count" -> comparator2.thenComparing(comparator);
         default -> Comparator.comparingInt(ChestSorter::itemCategory).thenComparing(comparator3).thenComparing(comparator).thenComparing(comparator2);
      };
   }

   private static int itemCategory(ItemStack arg) {
      Item item = arg.getItem();
      String text = BuiltInRegistries.ITEM.getKey(item).getPath();
      if (text.endsWith("_sword")
         || text.endsWith("_axe")
         || item == Items.MACE
         || item == Items.TRIDENT
         || item == Items.BOW
         || item == Items.CROSSBOW
         || text.endsWith("_spear")) {
         return 0;
      } else if (!text.endsWith("_pickaxe")
         && !text.endsWith("_shovel")
         && !text.endsWith("_hoe")
         && item != Items.SHEARS
         && item != Items.FISHING_ROD
         && item != Items.FLINT_AND_STEEL
         && item != Items.BRUSH) {
         Equippable equippableComponent = (Equippable)arg.get(DataComponents.EQUIPPABLE);
         if ((equippableComponent == null || equippableComponent.slot() == EquipmentSlot.MAINHAND || equippableComponent.slot() == EquipmentSlot.OFFHAND)
            && item != Items.SHIELD
            && item != Items.TOTEM_OF_UNDYING) {
            if (arg.has(DataComponents.FOOD)) {
               return 3;
            } else if (arg.has(DataComponents.POTION_CONTENTS)) {
               return 4;
            } else {
               return item instanceof BlockItem ? 5 : 6;
            }
         } else {
            return 2;
         }
      } else {
         return 1;
      }
   }
}
