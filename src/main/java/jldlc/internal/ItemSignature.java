package jldlc.internal;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;

public final class ItemSignature {
   private final String itemId;
   private final boolean glint;
   private final String customName;

   private ItemSignature(String id, boolean glint, String name) {
      this.itemId = id;
      this.glint = glint;
      this.customName = name;
   }

   public static ItemSignature of(ItemStack arg) {
      return new ItemSignature(BuiltInRegistries.ITEM.getKey(arg.getItem()).toString(), arg.hasFoil(), customNameOf(arg));
   }

   public static ItemSignature parse(String string) {
      if (string != null && !string.isBlank()) {
         String[] texts = string.split("\\|", 3);
         return new ItemSignature(texts[0], texts.length > 1 && texts[1].equals("1"), texts.length > 2 ? texts[2] : "");
      } else {
         return null;
      }
   }

   public String text() {
      return this.itemId
         + "|"
         + (this.glint ? "1" : "0")
         + "|"
         + this.customName;
   }

   public boolean matches(ItemStack arg) {
      return !arg.isEmpty()
         && BuiltInRegistries.ITEM.getKey(arg.getItem()).toString().equals(this.itemId)
         && arg.hasFoil() == this.glint
         && customNameOf(arg).equals(this.customName);
   }

   public Item item() {
      Identifier id = Identifier.tryParse(this.itemId);
      return id == null ? Items.AIR : (Item)BuiltInRegistries.ITEM.getValue(id);
   }

   private static String customNameOf(ItemStack arg) {
      Component message = (Component)arg.get(DataComponents.CUSTOM_NAME);
      return message == null ? "" : message.getString();
   }

   public String id() {
      return this.itemId;
   }

   public boolean glint() {
      return this.glint;
   }

   public String name() {
      return this.customName;
   }
}
