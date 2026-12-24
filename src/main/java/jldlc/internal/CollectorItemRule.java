package jldlc.internal;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.core.component.DataComponents;

public final class CollectorItemRule {
   private final Item item;
   private final String name;
   private final int defaultCount;
   private String query;
   private boolean enabledByDefault = true;
   private boolean deepScan;
   private int color;
   private String skinTexture;
   private final List<EnchantRule> rules = new ArrayList<>();
   private final List<AttributeRequirement> attrs = new ArrayList<>();
   private final List<PotionEffectRequirement> effects = new ArrayList<>();
   private boolean active;
   private int count;
   private ItemStack iconCache;

   private CollectorItemRule(Item arg, int i, String string) {
      this.item = arg;
      this.name = string;
      this.defaultCount = i;
      this.count = i;
   }

   public static CollectorItemRule of(Item arg, int i, String string) {
      return new CollectorItemRule(arg, i, string);
   }

   public CollectorItemRule query(String string) {
      this.query = string;
      return this;
   }

   public CollectorItemRule off() {
      this.enabledByDefault = false;
      return this;
   }

   public CollectorItemRule deep() {
      this.deepScan = true;
      return this;
   }

   public CollectorItemRule color(int i) {
      this.color = i;
      return this;
   }

   public CollectorItemRule skin(String string) {
      this.skinTexture = string;
      return this;
   }

   public CollectorItemRule rules(EnchantRule... args) {
      this.rules.addAll(Arrays.asList(args));
      return this;
   }

   public CollectorItemRule attrs(AttributeRequirement... args) {
      this.attrs.addAll(Arrays.asList(args));
      return this;
   }

   public CollectorItemRule effects(PotionEffectRequirement... args) {
      this.effects.addAll(Arrays.asList(args));
      return this;
   }

   CollectorItemRule init() {
      this.active = this.enabledByDefault;
      return this;
   }

   public Item item() {
      return this.item;
   }

   public String name() {
      return this.name;
   }

   public String query() {
      return this.query == null ? this.name : this.query;
   }

   public boolean hasQuery() {
      return this.query != null;
   }

   public boolean deepScan() {
      return this.deepScan;
   }

   public boolean active() {
      return this.active;
   }

   public void setActive(boolean bl) {
      this.active = bl;
   }

   public int count() {
      return this.count;
   }

   public void setCount(int i) {
      this.count = Math.max(1, Math.min(this.maxCount(), i));
   }

   public List<EnchantRule> rules() {
      return this.rules;
   }

   public List<EnchantRule> shownRules() {
      ArrayList list = new ArrayList();

      for (EnchantRule phm2 : this.rules) {
         if (phm2.state() != EnchantState.DENY || phm2.hasLevel() || !isTrivialDeny(phm2)) {
            list.add(phm2);
         }
      }

      return list;
   }

   private static boolean isTrivialDeny(EnchantRule arg) {
      String text = arg.key();
      return text.equals("Попрыгун")
         || text.equals("Нестабильный ")
         || text.equals("minecraft:thorns")
         || text.equals("minecraft:knockback")
         || text.equals("minecraft:binding_curse")
         || text.equals("minecraft:vanishing_curse");
   }

   public boolean hasAttrs() {
      return !this.attrs.isEmpty();
   }

   public List<PotionEffectRequirement> effects() {
      return this.effects;
   }

   public boolean hasEffects() {
      return !this.effects.isEmpty();
   }

   public boolean isPotion() {
      return this.item == Items.POTION || this.item == Items.SPLASH_POTION || this.item == Items.LINGERING_POTION;
   }

   public boolean stackable() {
      return this.attrs.isEmpty() && (this.item.getDefaultMaxStackSize() > 1 || this.item == Items.TOTEM_OF_UNDYING || this.isPotion());
   }

   public int maxCount() {
      if (!this.stackable()) {
         return 1;
      } else if (this.item == Items.POTION) {
         return 16;
      } else {
         return this.item != Items.TOTEM_OF_UNDYING && !this.isPotion() ? this.item.getDefaultMaxStackSize() : 6;
      }
   }

   public boolean changed() {
      if (this.active == this.enabledByDefault && this.count == this.defaultCount) {
         for (EnchantRule phm2 : this.rules) {
            if (phm2.changed()) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public void reset() {
      this.active = this.enabledByDefault;
      this.count = this.defaultCount;

      for (EnchantRule phm2 : this.rules) {
         phm2.reset();
      }
   }

   public boolean matches(ItemStack arg) {
      return this.matches(arg, new ItemLoreView(arg));
   }

   public boolean matches(ItemStack arg, ItemLoreView arg2) {
      if (!arg.is(this.item)) {
         return false;
      } else if (!this.attrs.isEmpty() && !ItemRequirements.attrs(arg, this.attrs)) {
         return false;
      } else if (!this.effects.isEmpty() && !ItemRequirements.effects(arg, this.effects)) {
         return false;
      } else {
         for (EnchantRule phm2 : this.rules) {
            if (!phm2.matches(arg, arg2)) {
               return false;
            }
         }

         return true;
      }
   }

   public ItemStack icon() {
      if (this.iconCache == null) {
         ItemStack stack = new ItemStack(this.item);
         if (this.skinTexture != null) {
            GameProfile gameProfile = new GameProfile(
               UUID.nameUUIDFromBytes(this.skinTexture.getBytes(StandardCharsets.UTF_8)),
               "c" + Math.abs(this.name.hashCode() % 100000),
               new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", this.skinTexture)))
            );
            stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(gameProfile));
         }

         if (this.color != 0) {
            ArrayList list = new ArrayList();

            for (PotionEffectRequirement pig2 : this.effects) {
               list.add(new MobEffectInstance(pig2.effect(), Math.max(1, pig2.duration()), Math.max(0, pig2.level() - 1)));
            }

            stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(this.color), list, Optional.empty()));
         }

         this.iconCache = stack;
      }

      return this.iconCache;
   }

   public String searchText() {
      return (this.name + " " + this.query()).toLowerCase(Locale.ROOT);
   }
}
