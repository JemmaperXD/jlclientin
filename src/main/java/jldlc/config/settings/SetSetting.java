package jldlc.config.settings;

import jldlc.internal.ItemListKind;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SetSetting extends Setting {
   private final ItemListKind listKind;
   private final List<String> defaults;
   private final Set<String> selected = new LinkedHashSet<>();
   private int modCount;

   public SetSetting(String string, ItemListKind arg, String... strings) {
      super(string);
      this.listKind = arg;
      this.defaults = List.of(strings);
      this.selected.addAll(this.defaults);
   }

   public ItemListKind kind() {
      return this.listKind;
   }

   public int version() {
      return this.modCount;
   }

   public Set<String> ids() {
      return Collections.unmodifiableSet(this.selected);
   }

   public boolean contains(String string) {
      return this.selected.contains(string);
   }

   public int size() {
      return this.selected.size();
   }

   public boolean toggle(String string) {
      boolean flag = !this.selected.remove(string);
      if (flag) {
         this.selected.add(string);
      }

      this.modCount++;
      return flag;
   }

   public void set(Collection<String> collection) {
      this.selected.clear();

      for (String text : collection) {
         if (text != null && !text.isBlank()) {
            this.selected.add(text.trim());
         }
      }

      this.modCount++;
   }

   public void clear() {
      this.selected.clear();
      this.modCount++;
   }

   public void reset() {
      this.selected.clear();
      this.selected.addAll(this.defaults);
      this.modCount++;
   }
}
