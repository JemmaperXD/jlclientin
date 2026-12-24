package jldlc.internal;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

public final class ItemEntrySelection {
   private final Set<String> selectedNames = new LinkedHashSet<>();
   private final Supplier<List<SpecialItemSpec>> entriesSupplier;

   ItemEntrySelection(Supplier<List<SpecialItemSpec>> supplier) {
      this.entriesSupplier = supplier;
   }

   public List<SpecialItemSpec> entries() {
      return this.entriesSupplier.get();
   }

   public boolean isSelected(SpecialItemSpec arg) {
      return arg != null && this.selectedNames.contains(arg.getName());
   }

   public void toggle(SpecialItemSpec arg) {
      if (arg != null) {
         if (!this.selectedNames.remove(arg.getName())) {
            this.selectedNames.add(arg.getName());
         }
      }
   }

   public int selectedCount() {
      return this.selectedNames.size();
   }

   public void selectAll(boolean bl) {
      this.selectedNames.clear();
      if (bl) {
         for (SpecialItemSpec emu2 : this.entries()) {
            this.selectedNames.add(emu2.getName());
         }
      }
   }

   public int selectWhere(Predicate<SpecialItemSpec> predicate) {
      this.selectedNames.clear();

      for (SpecialItemSpec emu2 : this.entries()) {
         if (predicate.test(emu2)) {
            this.selectedNames.add(emu2.getName());
         }
      }

      return this.selectedNames.size();
   }

   public SpecialItemSpec match(ItemStack arg) {
      if (arg != null && !arg.isEmpty() && !this.selectedNames.isEmpty()) {
         String text = null;

         for (SpecialItemSpec emu2 : this.entries()) {
            if (this.selectedNames.contains(emu2.getName()) && arg.is(emu2.getItem())) {
               if (emu2.matches(arg)) {
                  return emu2;
               }

               if (text == null) {
                  text = normalizeText(arg.getHoverName().getString());
               }

               String text2 = normalizeText(emu2.getSearchQuery());
               if (!text2.isEmpty() && text.contains(text2)) {
                  return emu2;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static String normalizeText(String string) {
      if (string == null) {
         return "";
      } else {
         StringBuilder stringBuilder = new StringBuilder(string.length());

         for (int i = 0; i < string.length(); i++) {
            char ch = string.charAt(i);
            if (ch == 167) {
               i++;
            } else if (Character.isLetterOrDigit(ch)) {
               ch = Character.toLowerCase(ch);
               stringBuilder.append(ch == 1105 ? 'е' : ch);
            }
         }

         return stringBuilder.toString();
      }
   }
}
