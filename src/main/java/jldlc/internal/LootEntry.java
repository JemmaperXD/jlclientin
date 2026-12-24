package jldlc.internal;

import java.util.function.Predicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;

public final class LootEntry {
   public final String id;
   public final String name;
   public final String nameEn;
   private final Item iconItem;
   private final String specialIcon;
   private final Predicate<CollectorStack> matcher;
   private ItemStack iconCache;

   public LootEntry(String string, String string2, String string3, Item arg, String string4, Predicate<CollectorStack> predicate) {
      this.id = string;
      this.name = string2;
      this.nameEn = string3;
      this.iconItem = arg;
      this.specialIcon = string4;
      this.matcher = predicate;
   }

   public boolean matches(ItemStack arg) {
      return arg != null && !arg.isEmpty() && this.matcher.test(new CollectorStack(arg));
   }

   boolean test(CollectorStack arg) {
      return this.matcher.test(arg);
   }

   public String shownName() {
      return Localization.s(this.nameEn, this.name);
   }

   public ItemStack icon() {
      if (this.iconCache == null) {
         ItemStack stack = null;
         if (this.specialIcon != null) {
            for (SpecialItemSpec emu2 : SpecialItemCatalog.entries()) {
               if (emu2.getName().equals(this.specialIcon)) {
                  try {
                     stack = emu2.buildStack();
                  } catch (RuntimeException runtimeException) {
                     stack = null;
                  }
                  break;
               }
            }
         }

         if (stack == null) {
            stack = new ItemStack(this.iconItem);
         }

         stack.set(DataComponents.CUSTOM_NAME, Component.literal(this.name).withStyle(arg -> arg.withItalic(false)));
         this.iconCache = stack;
      }

      return this.iconCache;
   }
}
