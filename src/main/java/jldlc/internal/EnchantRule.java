package jldlc.internal;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Holder.Reference;

public final class EnchantRule {
   private final ResourceKey<Enchantment> enchantKey;
   private final String loreText;
   private final String normalizedLore;
   private final EnchantState initialState;
   private final int initialLevel;
   private EnchantState state;
   private int level;

   private EnchantRule(ResourceKey<Enchantment> arg, String string, EnchantState arg2, int i) {
      this.enchantKey = arg;
      this.loreText = string;
      this.normalizedLore = string == null ? null : ItemTextNormalizer.normalize(string);
      this.initialState = arg2;
      this.initialLevel = i;
      this.state = arg2;
      this.level = i;
   }

   public static EnchantRule enchant(ResourceKey<Enchantment> arg, int i) {
      return new EnchantRule(arg, null, EnchantState.ON, i);
   }

   public static EnchantRule denyEnchant(ResourceKey<Enchantment> arg) {
      return new EnchantRule(arg, null, EnchantState.DENY, 0);
   }

   public static EnchantRule lore(String string, int i, boolean bl) {
      return new EnchantRule(null, string, bl ? EnchantState.ON : EnchantState.OFF, i);
   }

   public static EnchantRule denyLore(String string) {
      return new EnchantRule(null, string, EnchantState.DENY, 0);
   }

   public boolean isEnchant() {
      return this.enchantKey != null;
   }

   public String key() {
      return this.enchantKey != null ? this.enchantKey.identifier().toString() : this.loreText;
   }

   public EnchantState state() {
      return this.state;
   }

   public void setState(EnchantState arg) {
      this.state = arg;
   }

   public int level() {
      return this.level;
   }

   public void setLevel(int i) {
      this.level = i > 0 && this.initialLevel != 0 ? Math.max(1, Math.min(this.maxLevel(), i)) : this.initialLevel;
   }

   public boolean hasLevel() {
      return this.initialLevel > 0;
   }

   public void reset() {
      this.state = this.initialState;
      this.level = this.initialLevel;
   }

   public boolean changed() {
      return this.state != this.initialState || this.level != this.initialLevel;
   }

   public int maxLevel() {
      if (this.enchantKey != null) {
         if (this.enchantKey.equals(Enchantments.SHARPNESS)) {
            return 7;
         } else if (!this.enchantKey.equals(Enchantments.PROTECTION) && !this.enchantKey.equals(Enchantments.UNBREAKING)) {
            Optional<Reference<Enchantment>> opt = this.lookupEnchantment();
            return opt.<Integer>map(arg -> Math.max(1, arg.value().getMaxLevel())).orElse(Math.max(1, this.initialLevel));
         } else {
            return 5;
         }
      } else {
         return !"Окисление".equals(this.loreText) && !"Вампиризм".equals(this.loreText) ? 3 : 2;
      }
   }

   public String label() {
      String text = this.loreText != null
         ? this.loreText
         : Component.translatable(
               "enchantment."
                  + this.enchantKey.identifier().getNamespace()
                  + "."
                  + this.enchantKey.identifier().getPath().replace('/', '.')
            )
            .getString();
      if (this.level == 0) {
         return text;
      } else {
         return this.loreText != null ? text + " " + ItemTextNormalizer.roman(this.level) : text + " " + this.level;
      }
   }

   public boolean matches(ItemStack arg, ItemLoreView arg2) {
      if (this.state == EnchantState.OFF) {
         return true;
      } else if (this.enchantKey != null) {
         Optional opt = this.lookupEnchantment();
         if (opt.isEmpty()) {
            return this.state == EnchantState.DENY;
         } else {
            ItemEnchantments itemEnchantmentsComponent = (ItemEnchantments)arg.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            int i = itemEnchantmentsComponent.getLevel((Holder)opt.get());
            int i2 = Math.max(1, this.level);
            return this.state == EnchantState.DENY ? i < i2 : i >= i2;
         }
      } else {
         String text = arg2.lore();
         if (this.state == EnchantState.DENY) {
            return !text.contains(this.normalizedLore);
         } else {
            return this.level == 0 ? text.contains(this.normalizedLore) : ItemTextNormalizer.levelOf(text, this.normalizedLore) >= this.level;
         }
      }
   }

   private Optional<Reference<Enchantment>> lookupEnchantment() {
      Minecraft client = Minecraft.getInstance();
      if (client.level == null) {
         return Optional.empty();
      } else {
         Registry registry = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
         return registry.get(this.enchantKey);
      }
   }
}
