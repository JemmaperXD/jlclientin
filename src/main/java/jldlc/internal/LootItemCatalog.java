package jldlc.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.core.component.DataComponents;

public final class LootItemCatalog {
   private static final List<LootEntry> ENTRIES = new ArrayList<>();
   public static final String[] WARDEN_DEFAULTS;
   public static final String[] END_DEFAULTS;

   private LootItemCatalog() {
   }

   private static void add(String string, String string2, String string3, Item arg, Predicate<CollectorStack> predicate) {
      ENTRIES.add(new LootEntry(string, string2, string3, arg, null, predicate));
   }

   private static void ppz(String string, String string2, String string3, Item arg, String string4, Predicate<CollectorStack> predicate) {
      ENTRIES.add(new LootEntry(string, string2, string3, arg, string4, predicate));
   }

   private static void addTalisman(String string, String string2, String string3, String string4) {
      ppz(
         string,
         string2,
         string3,
         Items.TOTEM_OF_UNDYING,
         "[★] " + string2,
         arg -> arg.is(Items.TOTEM_OF_UNDYING) && arg.named("талисман") && arg.named(string4)
      );
   }

   private static void addSphere(String string, String string2, String string3, String string4) {
      ppz(
         string,
         string2,
         string3,
         Items.PLAYER_HEAD,
         "[★] " + string2,
         arg -> arg.is(Items.PLAYER_HEAD) && arg.named("сфер") && arg.named(string4)
      );
   }

   private static boolean isWhiteTnt(CollectorStack arg) {
      return arg.is(Items.TNT)
         && (arg.named("вайт") || arg.lore().contains("в 10 раз сильнее"))
         && !arg.lore().contains("способен взорвать обсидиан");
   }

   private static boolean isBlackTnt(CollectorStack arg) {
      return arg.is(Items.TNT)
         && (arg.named("блэк") || arg.lore().contains("способен взорвать обсидиан"));
   }

   private static boolean isIcePotion(ItemStack arg) {
      PotionContents potionContentsComponent = (PotionContents)arg.get(DataComponents.POTION_CONTENTS);
      if (potionContentsComponent == null) {
         return false;
      } else {
         boolean flag = false;
         boolean flag2 = false;

         for (MobEffectInstance statusEffectInstance : potionContentsComponent.getAllEffects()) {
            if (statusEffectInstance.getEffect() == MobEffects.SLOWNESS && statusEffectInstance.getAmplifier() >= 5) {
               flag = true;
            } else if (statusEffectInstance.getEffect() == MobEffects.MINING_FATIGUE) {
               flag2 = true;
            }
         }

         return flag && flag2;
      }
   }

   static String norm(String string) {
      return string == null ? "" : string.replaceAll("§.", "").toLowerCase(Locale.ROOT).replace('ё', 'е');
   }

   public static List<LootEntry> entries() {
      return Collections.unmodifiableList(ENTRIES);
   }

   public static LootEntry byId(String string) {
      for (LootEntry ppn2 : ENTRIES) {
         if (ppn2.id.equals(string)) {
            return ppn2;
         }
      }

      return null;
   }

   public static boolean known(ItemStack arg) {
      if (arg != null && !arg.isEmpty()) {
         CollectorStack ppi2 = new CollectorStack(arg);

         for (LootEntry ppn2 : ENTRIES) {
            if (ppn2.test(ppi2)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean picked(ItemStack arg, Collection<String> collection) {
      if (arg != null && !arg.isEmpty() && collection != null && !collection.isEmpty()) {
         CollectorStack ppi2 = new CollectorStack(arg);

         for (LootEntry ppn2 : ENTRIES) {
            if (collection.contains(ppn2.id) && ppn2.test(ppi2)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   static {
      add(
         "elytra",
         "Элитры",
         "Elytra",
         Items.ELYTRA,
         arg -> arg.is(Items.ELYTRA)
      );
      add(
         "netherite_armor",
         "Незеритовая броня",
         "Netherite armour",
         Items.NETHERITE_CHESTPLATE,
         arg -> arg.is(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS)
      );
      add(
         "enchanted_apple",
         "Чарка",
         "Enchanted golden apple",
         Items.ENCHANTED_GOLDEN_APPLE,
         arg -> arg.is(Items.ENCHANTED_GOLDEN_APPLE)
      );
      add(
         "golden_apple",
         "Гэпл",
         "Golden apple",
         Items.GOLDEN_APPLE,
         arg -> arg.is(Items.GOLDEN_APPLE)
      );
      ppz(
         "potion_assassin",
         "Зелье Ассасина",
         "Assassin potion",
         Items.SPLASH_POTION,
         "[★] Зелье Ассасина",
         arg -> arg.potion() && arg.named("ассасин")
      );
      ppz(
         "potion_paladin",
         "Зелье Палладина",
         "Paladin potion",
         Items.SPLASH_POTION,
         "[★] Зелье Палладина",
         arg -> arg.potion() && arg.named("аладин")
      );
      ppz(
         "holy_water",
         "Святая вода",
         "Holy water",
         Items.SPLASH_POTION,
         "[★] Святая вода",
         arg -> arg.potion() && arg.named("свят", "вод")
      );
      ppz(
         "potion_radiation",
         "Зелье Радиации",
         "Radiation potion",
         Items.SPLASH_POTION,
         "[★] Зелье Радиации",
         arg -> arg.potion() && arg.named("радиац")
      );
      add(
         "diamond",
         "Алмаз",
         "Diamond",
         Items.DIAMOND,
         arg -> arg.is(Items.DIAMOND)
      );
      add(
         "silver",
         "Серебро",
         "Silver",
         Items.IRON_NUGGET,
         arg -> arg.is(Items.IRON_NUGGET) || arg.named("серебр")
      );
      add(
         "netherite_scrap",
         "Незеритовый лом",
         "Netherite scrap",
         Items.NETHERITE_SCRAP,
         arg -> arg.is(Items.NETHERITE_SCRAP) && !arg.says("трапк") && !arg.says("нерушимая клетка")
      );
      add(
         "netherite_ingot",
         "Незеритовый слиток",
         "Netherite ingot",
         Items.NETHERITE_INGOT,
         arg -> arg.is(Items.NETHERITE_INGOT)
      );
      ppz(
         "plast",
         "Пласт",
         "Plast",
         Items.DRIED_KELP,
         "[★] Пласт",
         arg -> arg.named("пласт") || arg.lore().contains("нерушимая стена")
      );
      ppz(
         "trap",
         "Трапка",
         "Trap",
         Items.NETHERITE_SCRAP,
         "[★] Трапка",
         arg -> arg.named("трапк") || arg.lore().contains("нерушимая клетка")
      );
      ppz(
         "disorient",
         "Дезориентация",
         "Disorientation",
         Items.ENDER_EYE,
         "[★] Дезориентация",
         arg -> arg.named("дезориент") || arg.lore().contains("звуковая волна")
      );
      ppz(
         "dust",
         "Явная пыль",
         "Clear dust",
         Items.SUGAR,
         "[★] Явная пыль",
         arg -> arg.named("явная пыль") || arg.lore().contains("световая вспышка")
      );
      add(
         "netherite_sword",
         "Незеритовый меч",
         "Netherite sword",
         Items.NETHERITE_SWORD,
         arg -> arg.is(Items.NETHERITE_SWORD)
      );
      add(
         "skeleton_skull",
         "Череп скелета",
         "Skeleton skull",
         Items.SKELETON_SKULL,
         arg -> arg.is(Items.SKELETON_SKULL)
      );
      add(
         "wither_skull",
         "Череп визер-скелета",
         "Wither skeleton skull",
         Items.WITHER_SKELETON_SKULL,
         arg -> arg.is(Items.WITHER_SKELETON_SKULL)
      );
      add(
         "dragon_head",
         "Голова дракона",
         "Dragon head",
         Items.DRAGON_HEAD,
         arg -> arg.is(Items.DRAGON_HEAD)
      );
      add(
         "creeper_head",
         "Голова крипера",
         "Creeper head",
         Items.CREEPER_HEAD,
         arg -> arg.is(Items.CREEPER_HEAD)
      );
      add(
         "zombie_head",
         "Голова зомби",
         "Zombie head",
         Items.ZOMBIE_HEAD,
         arg -> arg.is(Items.ZOMBIE_HEAD)
      );
      addTalisman(
         "talisman_tyrant",
         "Талисман Тирана",
         "Tyrant talisman",
         "тиран"
      );
      addTalisman(
         "talisman_discord",
         "Талисман Раздора",
         "Discord talisman",
         "раздор"
      );
      addTalisman(
         "talisman_gloom",
         "Талисман Мрака",
         "Gloom talisman",
         "мрак"
      );
      addTalisman(
         "talisman_whirl",
         "Талисман Вихря",
         "Whirl talisman",
         "вихр"
      );
      addTalisman(
         "talisman_demon",
         "Талисман Демона",
         "Demon talisman",
         "демон"
      );
      addSphere(
         "sphere_beast",
         "Сфера Бестии",
         "Beast sphere",
         "бести"
      );
      addSphere(
         "sphere_icarus",
         "Сфера Икара",
         "Icarus sphere",
         "икар"
      );
      addSphere(
         "sphere_satyr",
         "Сфера Сатира",
         "Satyr sphere",
         "сатир"
      );
      addSphere("sphere_ares", "Сфера Ареса", "Ares sphere", "арес");
      addSphere(
         "sphere_chaos",
         "Сфера Хаоса",
         "Chaos sphere",
         "хаос"
      );
      addSphere(
         "sphere_hydra",
         "Сфера Гидры",
         "Hydra sphere",
         "гидр"
      );
      ppz(
         "ice_arrow",
         "Стрела обледенения",
         "Ice arrow",
         Items.TIPPED_ARROW,
         "Стрела обледенения",
         arg -> arg.is(Items.TIPPED_ARROW, Items.ARROW, Items.SPECTRAL_ARROW) && (arg.named("обледен") || isIcePotion(arg.stack))
      );
      add(
         "golden_carrot",
         "Золотая морковь",
         "Golden carrot",
         Items.GOLDEN_CARROT,
         arg -> arg.is(Items.GOLDEN_CARROT)
      );
      ppz(
         "god_aura",
         "Божья аура",
         "God's aura",
         Items.PHANTOM_MEMBRANE,
         "[★] Божья аура",
         arg -> arg.named("божья аура") || arg.lore().contains("божественная аура")
      );
      add(
         "xp_bottle",
         "Опыт (все пузыри)",
         "XP (all bottles)",
         Items.EXPERIENCE_BOTTLE,
         arg -> arg.is(Items.EXPERIENCE_BOTTLE) || arg.named("пузыр", "опыт")
      );
      ppz(
         "mod_fix",
         "Модификатор починки",
         "Repair modifier",
         Items.AMETHYST_SHARD,
         "[⚡] Модификатор починки",
         arg -> arg.named("модиф", "починк") || arg.lore().contains("/fix")
      );
      add(
         "mod_anvil",
         "Модификатор наковальни",
         "Anvil modifier",
         Items.ANVIL,
         arg -> arg.named("модиф", "наковальн") || arg.lore().contains("/anvil")
      );
      ppz(
         "mod_fly",
         "Модификатор полёта",
         "Flight modifier",
         Items.FEATHER,
         "[⚡] Модификатор полёта",
         arg -> arg.named("модиф", "полет") || arg.lore().contains("/fly")
      );
      add("beacon", "Маяк", "Beacon", Items.BEACON, arg -> arg.is(Items.BEACON));
      ppz(
         "airdrop",
         "Аирдроп",
         "Airdrop",
         Items.REDSTONE_TORCH,
         "[★] Аирдроп",
         arg -> arg.says("аирдроп") || arg.says("airdrop")
      );
      add(
         "undead_altar",
         "Алтарь нежити",
         "Undead altar",
         Items.RESPAWN_ANCHOR,
         arg -> arg.named("алтар")
      );
      ppz(
         "white_tnt",
         "Вайт",
         "White TNT",
         Items.TNT,
         "[★] Вайт",
         LootItemCatalog::isWhiteTnt
      );
      ppz(
         "black_tnt",
         "Блэк",
         "Black TNT",
         Items.TNT,
         "[★] Блэк",
         LootItemCatalog::isBlackTnt
      );
      add(
         "tnt",
         "ТНТ",
         "TNT",
         Items.TNT,
         arg -> arg.is(Items.TNT) && !isWhiteTnt(arg) && !isBlackTnt(arg)
      );
      add(
         "emerald_ore",
         "Изумрудная руда",
         "Emerald ore",
         Items.EMERALD_ORE,
         arg -> arg.is(Items.EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE)
      );
      add(
         "gold_ingot",
         "Золотые слитки",
         "Gold ingots",
         Items.GOLD_INGOT,
         arg -> arg.is(Items.GOLD_INGOT)
      );
      ppz(
         "lockpick",
         "Отмычки (все)",
         "Lockpicks (all)",
         Items.TRIPWIRE_HOOK,
         "[★] Отмычка к Сферам",
         arg -> arg.named("отмычк")
      );
      add(
         "zombie_villager_egg",
         "Яйцо призыва зомби-крестьянина",
         "Zombie villager spawn egg",
         Items.ZOMBIE_VILLAGER_SPAWN_EGG,
         arg -> arg.is(Items.ZOMBIE_VILLAGER_SPAWN_EGG)
      );
      add(
         "villager_egg",
         "Яйцо призыва крестьянина",
         "Villager spawn egg",
         Items.VILLAGER_SPAWN_EGG,
         arg -> arg.is(Items.VILLAGER_SPAWN_EGG)
      );
      add(
         "nether_star",
         "Звезда Незера",
         "Nether star",
         Items.NETHER_STAR,
         arg -> arg.is(Items.NETHER_STAR)
      );
      ppz(
         "dragon_skin",
         "Драконий скин",
         "Dragon skin",
         Items.PAPER,
         "[★] Драконий скин",
         arg -> arg.says("драконий скин")
      );
      ppz(
         "inevitable_skin",
         "Неизбежный скин",
         "Inevitable skin",
         Items.PAPER,
         "[★] Неизбежный скин",
         arg -> arg.says("неизбежный скин")
      );
      add(
         "gunpowder",
         "Порох",
         "Gunpowder",
         Items.GUNPOWDER,
         arg -> arg.is(Items.GUNPOWDER)
      );
      add(
         "reinforced_deepslate",
         "Укреплённый глубинный сланец",
         "Reinforced deepslate",
         Items.REINFORCED_DEEPSLATE,
         arg -> arg.is(Items.REINFORCED_DEEPSLATE)
      );
      add(
         "fermented_eye",
         "Маринованный паучий глаз",
         "Fermented spider eye",
         Items.FERMENTED_SPIDER_EYE,
         arg -> arg.is(Items.FERMENTED_SPIDER_EYE)
      );
      addTalisman(
         "talisman_fury",
         "Талисман Ярости",
         "Fury talisman",
         "ярост"
      );
      add(
         "mace_head",
         "Навершие булавы",
         "Mace head",
         Items.HEAVY_CORE,
         arg -> arg.is(Items.HEAVY_CORE) || arg.named("навершие")
      );
      ArrayList list = new ArrayList();
      ArrayList list2 = new ArrayList();

      for (LootEntry ppn2 : ENTRIES) {
         if (!ppn2.id.equals("talisman_fury") && !ppn2.id.equals("mace_head")) {
            list.add(ppn2.id);
         }

         list2.add(ppn2.id);
      }

      WARDEN_DEFAULTS = (String[])list.toArray(new String[0]);
      END_DEFAULTS = (String[])list2.toArray(new String[0]);
   }
}
