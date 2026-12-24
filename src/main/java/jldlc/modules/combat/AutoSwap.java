package jldlc.modules.combat;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.StringSetting;
import jldlc.gui.screens.WheelScreen;
import jldlc.internal.WheelPage;
import jldlc.internal.WheelSlot;
import jldlc.internal.HudManager;
import jldlc.internal.AutoSwapItem;
import jldlc.internal.ItemSignature;
import jldlc.internal.Icons;
import jldlc.internal.InputHold;
import jldlc.internal.Localization;
import jldlc.internal.SilentInventoryClicker;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.ServerHelper;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class AutoSwap extends Module implements WheelPage {
   private static final int kqi = 3;
   private static final int kqj = -1;
   private final EnumSetting fromItem = this.add(new EnumSetting("From", "Sphere", AutoSwapItem.names()));
   private final EnumSetting toItem = this.add(new EnumSetting("To", "Totem", AutoSwapItem.names()));
   private final KeybindSetting swapKey = this.add(new KeybindSetting("Swap key"));
   private final KeybindSetting wheelKey = this.add(new KeybindSetting("Wheel key"));
   private final StringSetting[] wheelItems = new StringSetting[3];
   private static final int kqp = 10;
   private final InputHold inputHold = new InputHold();
   private final EnumMap<AutoSwapItem, ItemStack> lastOffhand = new EnumMap<>(AutoSwapItem.class);
   private boolean swapPending;
   private int wheelSlot = -1;
   private int waitTicks;

   public AutoSwap() {
      super(
         "AutoSwap",
         "Offhand swap and a 3-item wheel on a key",
         Category.COMBAT
      );

      for (int i = 0; i < 3; i++) {
         this.wheelItems[i] = this.add(new StringSetting("Wheel item " + (i + 1), "", 160));
         this.wheelItems[i].visibleWhen(() -> false);
      }
   }

   @Override
   public void onConfigLoaded(boolean bl) {
      if (!bl && this.getKey() != -1 && !this.swapKey.isBound()) {
         this.swapKey.set(this.getKey());
         this.setKey(-1);
         this.setEnabled(true);
      }
   }

   @Override
   protected void onEnable() {
      this.swapPending = false;
   }

   @Override
   protected void onDisable() {
      this.swapPending = false;
      this.inputHold.release(this.mc);
   }

   @Override
   public boolean keysAtStart() {
      return true;
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (arg.player != null) {
         if (i == this.wheelKey.get()) {
            if (arg.screen == null) {
               arg.setScreen(new WheelScreen(this, i));
            }
         } else {
            if (i == this.swapKey.get()) {
               this.wheelSlot = -1;
               this.swapPending = true;
               this.waitTicks = 0;
               if (canSwapNow(arg.player) && !ServerHelper.busy() && !KeyPearl.busy()) {
                  this.performSwap(arg);
               }
            }
         }
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (this.swapPending) {
         LocalPlayer player = arg.player;
         if (++this.waitTicks > 10) {
            this.finishSwap(arg);
         } else if (SilentInventoryClicker.canClick(player) && !ServerHelper.busy() && !KeyPearl.busy()) {
            if (canSwapNow(player)) {
               this.performSwap(arg);
            } else {
               this.inputHold.hold(arg);
               if (player.isUsingItem()) {
                  arg.gameMode.releaseUsingItem(player);
               }
            }
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (this.swapPending && canSwapNow(arg.player) && !ServerHelper.busy() && !KeyPearl.busy()) {
         this.performSwap(arg);
      }
   }

   @Override
   public String title() {
      return Localization.s("Swap", "Свап");
   }

   @Override
   public boolean editable() {
      return true;
   }

   @Override
   public List<WheelSlot> slots() {
      ArrayList list = new ArrayList(3);
      LocalPlayer player = this.mc.player;

      for (int i = 0; i < 3; i++) {
         ItemSignature kqa2 = ItemSignature.parse(this.wheelItems[i].get());
         if (kqa2 != null && player != null) {
            ItemStack stack = player.getOffhandItem();
            boolean flag = kqa2.matches(stack);
            int i2 = flag ? -1 : findSlot(player, kqa2::matches);
            ItemStack stack2 = flag ? stack : (i2 >= 0 ? player.getInventory().getItem(i2) : ItemStack.EMPTY);
            ItemStack stack3 = stack2.isEmpty() ? new ItemStack(kqa2.item()) : stack2;
            String text = !stack2.isEmpty() ? stack2.getHoverName().getString() : (kqa2.name().isEmpty() ? stack3.getHoverName().getString() : kqa2.name());
            String text2 = flag
               ? Localization.s("held", "в руке")
               : (stack2.isEmpty() ? Localization.s("none", "нет") : "");
            list.add(new WheelSlot(stack3, text, text2, 0.0F, !stack2.isEmpty() && !flag));
         } else {
            list.add(new WheelSlot(ItemStack.EMPTY, "", "", 0.0F, false));
         }
      }

      return list;
   }

   @Override
   public void pick(int i) {
      if (this.isEnabled() && i >= 0 && i < 3 && ItemSignature.parse(this.wheelItems[i].get()) != null) {
         this.wheelSlot = i;
         this.swapPending = true;
         this.waitTicks = 0;
      }
   }

   @Override
   public void assign(int i, ItemStack arg) {
      if (i >= 0 && i < 3) {
         this.wheelItems[i].set(arg.isEmpty() ? "" : ItemSignature.of(arg).text());
      }
   }

   private static boolean canSwapNow(LocalPlayer arg) {
      return SilentInventoryClicker.canClick(arg) && InputHold.serverIdle(arg) && !arg.isUsingItem();
   }

   private void finishSwap(Minecraft arg) {
      this.swapPending = false;
      this.inputHold.release(arg);
   }

   private void performSwap(Minecraft arg) {
      LocalPlayer player = arg.player;
      ItemStack stack = player.getOffhandItem();
      int i;
      boolean flag;
      if (this.wheelSlot == -1) {
         AutoSwapItem kpx2 = AutoSwapItem.of(this.fromItem);
         AutoSwapItem kpx3 = AutoSwapItem.of(this.toItem);
         boolean flag2 = kpx3.matches(stack) || kpx3.isTotem() && stack.is(Items.TOTEM_OF_UNDYING) && !kpx2.matches(stack);
         AutoSwapItem kpx4 = flag2 ? kpx2 : kpx3;
         flag = kpx4.isTotem();
         i = !flag && totemProtected(stack) ? -1 : this.findSwapSlot(player, kpx4, stack);
      } else {
         ItemSignature kqa2 = ItemSignature.parse(this.wheelItems[this.wheelSlot].get());
         if (kqa2 == null || kqa2.matches(stack)) {
            this.finishSwap(arg);
            return;
         }

         flag = kqa2.item() == Items.TOTEM_OF_UNDYING;
         i = !flag && totemProtected(stack) ? -1 : findSlot(player, kqa2::matches);
         if (i < 0 && (flag || !totemProtected(stack))) {
            HudManager.alert(
               this.getName(),
               Localization.s("Not in the inventory", "Нет в инвентаре"),
               Icons.INFO,
               false
            );
         }
      }

      if (!flag && totemProtected(stack)) {
         HudManager.alert(
            this.getName(),
            Localization.s("AutoTotem keeps the totem", "AutoTotem держит тотем"),
            Icons.INFO,
            false
         );
      } else if (i >= 0) {
         for (AutoSwapItem kpx5 : AutoSwapItem.values()) {
            if (kpx5.matches(stack)) {
               this.lastOffhand.put(kpx5, stack.copy());
            }
         }

         SilentInventoryClicker.swap(arg, i, 40);
      }

      this.finishSwap(arg);
   }

   private static boolean totemProtected(ItemStack arg) {
      return AutoTotem.needsTotem() && arg.is(Items.TOTEM_OF_UNDYING);
   }

   private int findSwapSlot(LocalPlayer arg, AutoSwapItem arg2, ItemStack arg3) {
      Predicate<ItemStack> predicate = arg2x -> !ItemStack.isSameItemSameComponents(arg2x, arg3);
      ItemStack stack = this.lastOffhand.getOrDefault(arg2, ItemStack.EMPTY);
      if (!stack.isEmpty() && predicate.test(stack)) {
         int i = findSlot(arg, arg2x -> ItemStack.isSameItemSameComponents(arg2x, stack));
         if (i >= 0) {
            return i;
         }
      }

      int i2 = findSlot(arg, arg2x -> arg2.matches(arg2x) && predicate.test(arg2x));
      if (i2 < 0 && arg2.isTotem()) {
         i2 = findSlot(arg, argx -> argx.is(Items.TOTEM_OF_UNDYING) && predicate.test(argx));
      }

      return i2;
   }

   private static int findSlot(LocalPlayer arg, Predicate<ItemStack> predicate) {
      Inventory playerInventory = arg.getInventory();
      int i = playerInventory.getSelectedSlot();

      for (int i2 = 9; i2 < 36; i2++) {
         if (predicate.test(playerInventory.getItem(i2))) {
            return i2;
         }
      }

      for (int i3 = 0; i3 < 9; i3++) {
         if (i3 != i && predicate.test(playerInventory.getItem(i3))) {
            return i3;
         }
      }

      return predicate.test(playerInventory.getItem(i)) ? i : -1;
   }
}
