package jldlc.internal;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;

public final class SpecialItemSpec {
   private static final String[] ROMAN_LEVELS = new String[]{
      "i",
      "ii",
      "iii",
      "iv",
      "v",
      "vi",
      "vii",
      "viii",
      "ix",
      "x"
   };
   private static final String LEVEL_CHARS = "ivx0123456789";
   private static final String SEPARATOR_CHARS = ":.-–—·»>|=";
   private static final double emy = 9.9999942618434E-4;
   private final String name;
   private final Item item;
   private final List<AttributeModifierEntry> attributes = new ArrayList<>();
   private final List<EnchantRequirement> enchantments = new ArrayList<>();
   private final List<LoreRequirement> loreLines = new ArrayList<>();
   private final List<PotionEffectSpec> effects = new ArrayList<>();
   private int potionColor;
   private String texture;

   private SpecialItemSpec(String string, Item arg) {
      this.name = string;
      this.item = arg;
   }

   public static SpecialItemSpec of(String string, Item arg) {
      return new SpecialItemSpec(string, arg);
   }

   public SpecialItemSpec attr(Holder<Attribute> arg, double d, Operation arg2) {
      this.attributes.add(new AttributeModifierEntry(arg, d, arg2));
      return this;
   }

   public SpecialItemSpec flat(Holder<Attribute> arg, double d) {
      return this.attr(arg, d, Operation.ADD_VALUE);
   }

   public SpecialItemSpec scaled(Holder<Attribute> arg, double d) {
      return this.attr(arg, d, Operation.ADD_MULTIPLIED_BASE);
   }

   public SpecialItemSpec ench(ResourceKey<Enchantment> arg, int i) {
      this.enchantments.add(new EnchantRequirement(arg, i, false));
      return this;
   }

   public SpecialItemSpec denyEnch(ResourceKey<Enchantment> arg) {
      this.enchantments.add(new EnchantRequirement(arg, 0, true));
      return this;
   }

   public SpecialItemSpec lore(String string) {
      this.loreLines.add(new LoreRequirement(string, 0, false));
      return this;
   }

   public SpecialItemSpec lore(String string, int i) {
      this.loreLines.add(new LoreRequirement(string, i, false));
      return this;
   }

   public SpecialItemSpec denyLore(String string) {
      this.loreLines.add(new LoreRequirement(string, 0, true));
      return this;
   }

   public SpecialItemSpec effect(Holder<MobEffect> arg, int i, int j) {
      this.effects.add(new PotionEffectSpec(arg, i, j));
      return this;
   }

   public SpecialItemSpec color(int i) {
      this.potionColor = i;
      return this;
   }

   public SpecialItemSpec profile(String string) {
      this.texture = string;
      return this;
   }

   public String getName() {
      return this.name;
   }

   public Item getItem() {
      return this.item;
   }

   public String getSearchQuery() {
      return this.name
         .replaceAll("\\[\\d+x\\d+]", "")
         .replace("⚡", "")
         .replace("xxx", "")
         .replace("[", "")
         .replace("]", "")
         .replace("★", "")
         .trim()
         .replaceAll("\\s+", " ");
   }

   public boolean matches(ItemStack arg) {
      return arg.is(this.item) && this.matchesAttributes(arg) && this.matchesEnchantments(arg) && this.matchesLore(arg) && this.matchesEffects(arg);
   }

   private boolean matchesAttributes(ItemStack arg) {
      if (this.attributes.isEmpty()) {
         return true;
      } else {
         ItemAttributeModifiers attributeModifiersComponent = (ItemAttributeModifiers)arg.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);

         for (AttributeModifierEntry elw2 : this.attributes) {
            boolean flag = false;

            for (Entry obj : attributeModifiersComponent.modifiers()) {
               if (obj.attribute().equals(elw2.attribute())
                  && Math.abs(obj.modifier().amount() - elw2.amount()) < 9.9999942618434E-4
                  && obj.modifier().operation() == elw2.operation()) {
                  flag = true;
                  break;
               }
            }

            if (!flag) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean matchesEnchantments(ItemStack arg) {
      if (this.enchantments.isEmpty()) {
         return true;
      } else {
         Minecraft client = Minecraft.getInstance();
         ItemEnchantments itemEnchantmentsComponent = (ItemEnchantments)arg.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

         for (EnchantRequirement emi2 : this.enchantments) {
            if (client.level != null) {
               var opt = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(emi2.key());
               int i = opt.<Integer>map(itemEnchantmentsComponent::getLevel).orElse(0);
               int i2 = emi2.level() == 0 ? 1 : emi2.level();
               if (!emi2.deny()) {
                  if (itemEnchantmentsComponent.isEmpty() || i < i2) {
                     return false;
                  }
               } else if (i >= i2) {
                  return false;
               }
            } else if (!emi2.deny()) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean matchesLore(ItemStack arg) {
      if (this.loreLines.isEmpty()) {
         return true;
      } else {
         Minecraft client = Minecraft.getInstance();

         String text2;
         try {
            text2 = arg.getTooltipLines(TooltipContext.EMPTY, client.player, TooltipFlag.NORMAL)
               .stream()
               .skip(1L)
               .map(argx -> normalize(argx.getString()))
               .collect(Collectors.joining("\n"));
         } catch (RuntimeException runtimeException) {
            return false;
         }

         for (LoreRequirement emo2 : this.loreLines) {
            String text3 = normalize(emo2.text());
            if (emo2.deny()) {
               if (text2.contains(text3)) {
                  return false;
               }
            } else if (emo2.level() == 0) {
               if (!text2.contains(text3)) {
                  return false;
               }
            } else if (maxLoreLevel(text2, text3) < emo2.level()) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean matchesEffects(ItemStack arg) {
      if (this.effects.isEmpty()) {
         return true;
      } else {
         PotionContents potionContentsComponent = (PotionContents)arg.get(DataComponents.POTION_CONTENTS);
         if (potionContentsComponent == null) {
            return false;
         } else {
            for (PotionEffectSpec emc2 : this.effects) {
               boolean flag = StreamSupport.<MobEffectInstance>stream(potionContentsComponent.getAllEffects().spliterator(), false)
                  .anyMatch(arg2 -> arg2.getEffect().equals(emc2.effect()) && arg2.getAmplifier() + 1 == emc2.level() && arg2.getDuration() >= emc2.duration());
               if (!flag) {
                  return false;
               }
            }

            return StreamSupport.stream(potionContentsComponent.getAllEffects().spliterator(), false).count() == this.effects.size();
         }
      }
   }

   public ItemStack buildStack() {
      ItemStack stack = new ItemStack(this.item);
      if (this.potionColor != 0 && !this.effects.isEmpty()) {
         ArrayList list = new ArrayList();

         for (PotionEffectSpec emc2 : this.effects) {
            list.add(new MobEffectInstance(emc2.effect(), Math.max(1, emc2.duration()), Math.max(0, emc2.level() - 1)));
         }

         stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(this.potionColor), list, Optional.empty()));
      }

      if (this.texture != null) {
         GameProfile gameProfile = new GameProfile(
            UUID.nameUUIDFromBytes(this.texture.getBytes(StandardCharsets.UTF_8)),
            "c" + Math.abs(this.name.hashCode() % 100000),
            new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", this.texture)))
         );
         stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(gameProfile));
      }

      return stack;
   }

   static String normalize(String string) {
      return string == null ? "" : string.replaceAll("§.", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", "").trim();
   }

   private static int maxLoreLevel(String string, String string2) {
      if (!string.isEmpty() && !string2.isEmpty()) {
         int i = 0;

         for (int i2 = string.indexOf(string2); i2 >= 0; i2 = string.indexOf(string2, i2 + string2.length())) {
            i = Math.max(i, Math.max(1, levelAfter(string, i2 + string2.length())));
         }

         return i;
      } else {
         return 0;
      }
   }

   private static int levelAfter(String string, int i) {
      int i2 = i;

      while (i2 < string.length() && ":.-–—·»>|=".indexOf(string.charAt(i2)) >= 0) {
         i2++;
      }

      int i3 = i2;

      while (i2 < string.length() && "ivx0123456789".indexOf(string.charAt(i2)) >= 0) {
         i2++;
      }

      return i2 == i3 ? 0 : parseLevel(string.substring(i3, i2));
   }

   private static int parseLevel(String string) {
      if (string != null && !string.isBlank()) {
         String text = normalize(string);

         for (int i = 0; i < ROMAN_LEVELS.length; i++) {
            if (text.equals(ROMAN_LEVELS[i])) {
               return i + 1;
            }
         }

         String text2 = text.replaceAll("[^0-9]", "");
         if (!text2.isEmpty()) {
            try {
               int i2 = Integer.parseInt(text2);
               if (i2 >= 1 && i2 <= 10) {
                  return i2;
               }
            } catch (NumberFormatException numberFormatException) {
            }
         }

         for (int i3 = ROMAN_LEVELS.length - 1; i3 >= 0; i3--) {
            if (text.contains(ROMAN_LEVELS[i3])) {
               return i3 + 1;
            }
         }

         return 0;
      } else {
         return 0;
      }
   }
}
