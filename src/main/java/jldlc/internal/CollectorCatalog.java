package jldlc.internal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jldlc.net.CloudStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceKey;

public final class CollectorCatalog {
   private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().create();
   private static List<CollectorItemRule> rules;
   private static int versionSeq;

   private CollectorCatalog() {
   }

   public static List<CollectorItemRule> items() {
      if (rules == null) {
         ArrayList list = new ArrayList();

         for (CollectorItemRule pdr2 : defaultRules()) {
            list.add(pdr2.init());
         }

         rules = Collections.unmodifiableList(list);
         loadFromCloud();
      }

      return rules;
   }

   public static int version() {
      return versionSeq;
   }

   public static int activeCount() {
      int i = 0;

      for (CollectorItemRule pdr2 : items()) {
         if (pdr2.active()) {
            i++;
         }
      }

      return i;
   }

   public static void changed() {
      versionSeq++;
      CloudStore.put("collector", PRETTY_GSON.toJson(toJson()));
   }

   public static void resetAll() {
      for (CollectorItemRule pdr2 : items()) {
         pdr2.reset();
      }

      changed();
   }

   private static JsonObject toJson() {
      JsonObject json = new JsonObject();

      for (CollectorItemRule pdr2 : rules) {
         JsonObject json2 = new JsonObject();
         json2.addProperty("active", pdr2.active());
         json2.addProperty("count", pdr2.count());
         JsonObject json3 = new JsonObject();

         for (EnchantRule phm2 : pdr2.rules()) {
            JsonObject json4 = new JsonObject();
            json4.addProperty("state", phm2.state().name());
            json4.addProperty("level", phm2.level());
            json3.add(phm2.key(), json4);
         }

         json2.add("rules", json3);
         json.add(pdr2.name(), json2);
      }

      return json;
   }

   private static void loadFromCloud() {
      String text = CloudStore.get("collector");
      if (text != null && !text.isBlank()) {
         try {
            JsonObject json = JsonParser.parseString(text).getAsJsonObject();

            for (CollectorItemRule pdr2 : rules) {
               JsonElement jsonElement = json.get(pdr2.name());
               if (jsonElement != null && jsonElement.isJsonObject()) {
                  JsonObject json2 = jsonElement.getAsJsonObject();
                  if (json2.has("active")) {
                     pdr2.setActive(json2.get("active").getAsBoolean());
                  }

                  if (json2.has("count")) {
                     pdr2.setCount(json2.get("count").getAsInt());
                  }

                  JsonObject json3 = json2.has("rules") && json2.get("rules").isJsonObject()
                     ? json2.getAsJsonObject("rules")
                     : null;
                  if (json3 != null) {
                     for (EnchantRule phm2 : pdr2.rules()) {
                        JsonElement jsonElement2 = json3.get(phm2.key());
                        if (jsonElement2 != null && jsonElement2.isJsonObject()) {
                           JsonObject json4 = jsonElement2.getAsJsonObject();

                           for (Entry entry : json4.entrySet()) {
                              if (((String)entry.getKey()).equals("state")) {
                                 try {
                                    phm2.setState(EnchantState.valueOf(((JsonElement)entry.getValue()).getAsString()));
                                 } catch (IllegalArgumentException illegalArgumentException) {
                                 }
                              } else if (((String)entry.getKey()).equals("level")) {
                                 phm2.setLevel(((JsonElement)entry.getValue()).getAsInt());
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception exception) {
            System.out.println("can't read collector list: " + exception);
         }
      }
   }

   private static EnchantRule[] withDenyDefaults(EnchantRule... args) {
      EnchantRule[] phms = new EnchantRule[args.length + 4];
      System.arraycopy(args, 0, phms, 0, args.length);
      phms[args.length] = EnchantRule.denyEnchant(Enchantments.THORNS);
      phms[args.length + 1] = EnchantRule.denyEnchant(Enchantments.KNOCKBACK);
      phms[args.length + 2] = EnchantRule.denyEnchant(Enchantments.BINDING_CURSE);
      phms[args.length + 3] = EnchantRule.denyEnchant(Enchantments.VANISHING_CURSE);
      return phms;
   }

   private static EnchantRule[] withLoreDenies(EnchantRule... args) {
      EnchantRule[] phms = new EnchantRule[args.length + 2];
      System.arraycopy(args, 0, phms, 0, args.length);
      phms[args.length] = EnchantRule.denyLore("Попрыгун");
      phms[args.length + 1] = EnchantRule.denyLore("Нестабильный ");
      return phms;
   }

   private static EnchantRule[] concat(EnchantRule[] args, EnchantRule[] args2) {
      EnchantRule[] phms = new EnchantRule[args.length + args2.length];
      System.arraycopy(args, 0, phms, 0, args.length);
      System.arraycopy(args2, 0, phms, args.length, args2.length);
      return phms;
   }

   private static EnchantRule enchantRule(ResourceKey<Enchantment> arg, int i) {
      return EnchantRule.enchant(arg, i);
   }

   private static EnchantRule loreRule(String string, int i) {
      return EnchantRule.lore(string, i, true);
   }

   private static EnchantRule loreFlagRule(String string) {
      return EnchantRule.lore(string, 0, true);
   }

   private static List<CollectorItemRule> defaultRules() {
      return List.of(
         CollectorItemRule.of(Items.NETHERITE_SWORD, 1, "Незеритовый меч")
            .deep()
            .rules(
               concat(
                  withDenyDefaults(enchantRule(Enchantments.SHARPNESS, 7), enchantRule(Enchantments.FIRE_ASPECT, 2)),
                  withLoreDenies(
                     loreRule("Яд", 3),
                     loreRule("Вампиризм", 2),
                     loreRule("Окисление", 2),
                     EnchantRule.lore("Опытный", 3, false),
                     loreRule("Детекция", 3)
                  )
               )
            ),
         CollectorItemRule.of(Items.MACE, 1, "Булава")
            .deep()
            .rules(concat(withDenyDefaults(enchantRule(Enchantments.SHARPNESS, 7), enchantRule(Enchantments.BREACH, 3), enchantRule(Enchantments.DENSITY, 5)), withLoreDenies())),
         CollectorItemRule.of(Items.TRIDENT, 1, "Трезубец")
            .deep()
            .rules(
               withLoreDenies(
                  loreRule("Ступор", 3),
                  loreRule("Притяжение", 2),
                  loreRule("Скаут", 3),
                  loreFlagRule("Возвращение"),
                  loreFlagRule("Подрывник")
               )
            ),
         CollectorItemRule.of(Items.NETHERITE_HELMET, 1, "Незеритовый шлем")
            .deep()
            .rules(withDenyDefaults(enchantRule(Enchantments.PROTECTION, 5), enchantRule(Enchantments.UNBREAKING, 5), enchantRule(Enchantments.RESPIRATION, 3), enchantRule(Enchantments.MENDING, 1))),
         CollectorItemRule.of(Items.NETHERITE_CHESTPLATE, 1, "Незеритовый нагрудник")
            .deep()
            .rules(withDenyDefaults(enchantRule(Enchantments.PROTECTION, 5), enchantRule(Enchantments.UNBREAKING, 5), enchantRule(Enchantments.MENDING, 1))),
         CollectorItemRule.of(Items.NETHERITE_LEGGINGS, 1, "Незеритовые поножи")
            .deep()
            .rules(withDenyDefaults(enchantRule(Enchantments.PROTECTION, 5), enchantRule(Enchantments.UNBREAKING, 5), enchantRule(Enchantments.MENDING, 1))),
         CollectorItemRule.of(Items.NETHERITE_BOOTS, 1, "Незеритовые ботинки")
            .deep()
            .rules(withDenyDefaults(enchantRule(Enchantments.PROTECTION, 5), enchantRule(Enchantments.UNBREAKING, 5), enchantRule(Enchantments.DEPTH_STRIDER, 3), enchantRule(Enchantments.MENDING, 1))),
         CollectorItemRule.of(Items.NETHERITE_SCRAP, 8, "Трапка").rules(withLoreDenies(loreFlagRule("Каст: Нерушимая клетка"))),
         CollectorItemRule.of(Items.SUGAR, 12, "Явная пыль")
            .rules(withLoreDenies(loreFlagRule("Каст: Световая вспышка"))),
         CollectorItemRule.of(Items.PHANTOM_MEMBRANE, 4, "Божья аура").rules(withLoreDenies(loreFlagRule("Каст: Божественная аура"))),
         CollectorItemRule.of(Items.ENDER_EYE, 16, "Дезориентация")
            .rules(withLoreDenies(loreFlagRule("Каст: Звуковая волна"))),
         CollectorItemRule.of(Items.WIND_CHARGE, 32, "Заряд ветра"),
         CollectorItemRule.of(Items.DRIED_KELP, 16, "Пласт")
            .rules(withLoreDenies(loreFlagRule("Каст: Нерушимая стена"))),
         CollectorItemRule.of(Items.SNOWBALL, 4, "Снежок заморозка")
            .rules(withLoreDenies(loreFlagRule("Каст: Ледяная сфера"))),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Тотем бессмертия"),
         CollectorItemRule.of(Items.CROSSBOW, 1, "Арбалет")
            .rules(withDenyDefaults(enchantRule(Enchantments.QUICK_CHARGE, 3), enchantRule(Enchantments.MENDING, 1), enchantRule(Enchantments.MULTISHOT, 1))),
         CollectorItemRule.of(Items.GOLDEN_APPLE, 16, "Золотое яблоко"),
         CollectorItemRule.of(Items.ENCHANTED_GOLDEN_APPLE, 8, "Зачарованное золотое яб"),
         CollectorItemRule.of(Items.GOLDEN_CARROT, 64, "Золотая морковь"),
         CollectorItemRule.of(Items.CHORUS_FRUIT, 64, "Хорус"),
         CollectorItemRule.of(Items.ELYTRA, 1, "Элитры"),
         CollectorItemRule.of(Items.FIREWORK_ROCKET, 64, "Фейерверк"),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Хлопушка")
            .color(16711680)
            .effects(
               ItemRequirements.effect(MobEffects.SLOWNESS, 10, 200),
               ItemRequirements.effect(MobEffects.SPEED, 5, 300),
               ItemRequirements.effect(MobEffects.BLINDNESS, 10, 100),
               ItemRequirements.effect(MobEffects.GLOWING, 1, 3600)
            ),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Святая вода")
            .color(16777215)
            .effects(ItemRequirements.effect(MobEffects.REGENERATION, 2, 900), ItemRequirements.effect(MobEffects.INVISIBILITY, 2, 12000), ItemRequirements.effect(MobEffects.INSTANT_HEALTH, 2, 0)),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Зелье Гнева")
            .deep()
            .color(10040115)
            .effects(ItemRequirements.effect(MobEffects.STRENGTH, 5, 600), ItemRequirements.effect(MobEffects.SLOWNESS, 4, 600)),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Зелье Палладина")
            .color(65535)
            .effects(
               ItemRequirements.effect(MobEffects.RESISTANCE, 1, 12000),
               ItemRequirements.effect(MobEffects.FIRE_RESISTANCE, 1, 12000),
               ItemRequirements.effect(MobEffects.HEALTH_BOOST, 3, 1200),
               ItemRequirements.effect(MobEffects.INVISIBILITY, 1, 18000)
            ),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Зелье Ассасина")
            .color(3355443)
            .effects(
               ItemRequirements.effect(MobEffects.STRENGTH, 4, 1200),
               ItemRequirements.effect(MobEffects.SPEED, 3, 6000),
               ItemRequirements.effect(MobEffects.HASTE, 1, 1200),
               ItemRequirements.effect(MobEffects.INSTANT_DAMAGE, 2, 0)
            ),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Зелье Радиации")
            .color(3329330)
            .effects(
               ItemRequirements.effect(MobEffects.POISON, 2, 300),
               ItemRequirements.effect(MobEffects.WITHER, 2, 300),
               ItemRequirements.effect(MobEffects.SLOWNESS, 3, 300),
               ItemRequirements.effect(MobEffects.HUNGER, 5, 300),
               ItemRequirements.effect(MobEffects.GLOWING, 1, 300)
            ),
         CollectorItemRule.of(Items.SPLASH_POTION, 1, "Снотворное")
            .color(4737096)
            .effects(
               ItemRequirements.effect(MobEffects.WEAKNESS, 2, 1800),
               ItemRequirements.effect(MobEffects.MINING_FATIGUE, 2, 200),
               ItemRequirements.effect(MobEffects.WITHER, 3, 1800),
               ItemRequirements.effect(MobEffects.BLINDNESS, 1, 200)
            ),
         CollectorItemRule.of(Items.POTION, 1, "Зелье")
            .query("силка")
            .effects(ItemRequirements.effect(MobEffects.STRENGTH, 3, 3600), ItemRequirements.effect(MobEffects.SPEED, 3, 3600)),
         CollectorItemRule.of(Items.POTION, 1, "Зелье регенерации")
            .query("исцел")
            .effects(ItemRequirements.effect(MobEffects.INSTANT_HEALTH, 2, 0), ItemRequirements.effect(MobEffects.REGENERATION, 1, 900)),
         CollectorItemRule.of(Items.TIPPED_ARROW, 32, "Кровавая стрела")
            .effects(
               ItemRequirements.effect(MobEffects.WEAKNESS, 3, 60),
               ItemRequirements.effect(MobEffects.BLINDNESS, 1, 40),
               ItemRequirements.effect(MobEffects.MINING_FATIGUE, 1, 40),
               ItemRequirements.effect(MobEffects.NAUSEA, 1, 100)
            ),
         CollectorItemRule.of(Items.TIPPED_ARROW, 64, "Стрела обледенения")
            .off()
            .effects(ItemRequirements.effect(MobEffects.SLOWNESS, 10, 100), ItemRequirements.effect(MobEffects.MINING_FATIGUE, 3, 40)),
         CollectorItemRule.of(Items.TIPPED_ARROW, 64, "Мучительная стрела")
            .off()
            .effects(ItemRequirements.effect(MobEffects.SLOWNESS, 3, 100), ItemRequirements.effect(MobEffects.WITHER, 3, 100), ItemRequirements.effect(MobEffects.POISON, 3, 100)),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Крушителя")
            .off()
            .deep()
            .attrs(
               ItemRequirements.flat(Attributes.MAX_HEALTH, 4.0),
               ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 3.0),
               ItemRequirements.flat(Attributes.ARMOR_TOUGHNESS, 2.0),
               ItemRequirements.flat(Attributes.ARMOR, 2.0)
            ),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Раздора")
            .off()
            .deep()
            .attrs(
               ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 4.0),
               ItemRequirements.flat(Attributes.MAX_HEALTH, 2.0),
               ItemRequirements.scaled(Attributes.MOVEMENT_SPEED, 0.10000001817743467),
               ItemRequirements.scaled(Attributes.ATTACK_SPEED, 0.10000001817743467),
               ItemRequirements.flat(Attributes.ARMOR, -3.0)
            ),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Тирана")
            .off()
            .deep()
            .attrs(ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 2.0), ItemRequirements.flat(Attributes.ARMOR, 2.0), ItemRequirements.flat(Attributes.MAX_HEALTH, -4.0)),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Ярости")
            .off()
            .deep()
            .attrs(ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 5.0), ItemRequirements.flat(Attributes.MAX_HEALTH, -4.0)),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Вихря")
            .off()
            .deep()
            .attrs(
               ItemRequirements.flat(Attributes.MAX_HEALTH, 2.0),
               ItemRequirements.scaled(Attributes.MOVEMENT_SPEED, 0.1500000347540806),
               ItemRequirements.scaled(Attributes.ATTACK_SPEED, 0.1500000347540806)
            ),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Мрака")
            .off()
            .deep()
            .attrs(ItemRequirements.flat(Attributes.ARMOR, 1.5), ItemRequirements.flat(Attributes.MAX_HEALTH, 1.5)),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Демона")
            .off()
            .deep()
            .attrs(ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 2.5), ItemRequirements.scaled(Attributes.ATTACK_SPEED, 0.10000001817743467)),
         CollectorItemRule.of(Items.TOTEM_OF_UNDYING, 1, "Талисман Карателя")
            .off()
            .deep()
            .attrs(ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 7.0), ItemRequirements.flat(Attributes.MAX_HEALTH, -4.0), ItemRequirements.scaled(Attributes.MOVEMENT_SPEED, 0.10000001817743467)),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Хаоса")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODY0MTkwMCwKICAicHJvZmlsZUlkIiA6ICIxNzRjZmRiNGEzY2I0M2I1YmZjZGU0MjRjM2JiMmM2ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJtYXJhZWwxOCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS9lN2E3YWU3Y2RjZjYxNmU4YjdhNDIyMWE2MjFiMjQzNTc1M2M2MGVkNmEyNThlYTA2MGRhZTMwMDJmZmU5ZTI4IiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0="
            )
            .attrs(
               ItemRequirements.flat(Attributes.MAX_HEALTH, -4.0),
               ItemRequirements.flat(Attributes.ARMOR, 1.5),
               ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 2.5),
               ItemRequirements.scaled(Attributes.MOVEMENT_SPEED, 0.07000004566537438),
               ItemRequirements.scaled(Attributes.ATTACK_SPEED, 0.13000000024761527),
               ItemRequirements.scaled(Attributes.GRAVITY, 0.09000001839414021)
            ),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Сатира")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODYwODUyOCwKICAicHJvZmlsZUlkIiA6ICJkMTQ4NjFiM2UwZmM0Njk5OTFlMTcyNTllMzdiZjZhZCIsCiAgInByb2ZpbGVOYW1lIiA6ICJyYXhpdG9jbCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS83NzFhOWE0OThiNGZhNWVjNDkzNjJmOWJjODhlZGE0ZjUyYjA0ZGU0OWQ3NWFhM2NhMzMyYTFmZWExYWEwZTU3IiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0="
            )
            .attrs(
               ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 2.0),
               ItemRequirements.scaled(Attributes.JUMP_STRENGTH, -0.10000000768432185),
               ItemRequirements.scaled(Attributes.ATTACK_SPEED, 0.1500000347540806)
            ),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Бестии")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM0MzgzNDkzMCwKICAicHJvZmlsZUlkIiA6ICI1MzUzNWIxN2M0ZDY0NWQ0YWUwY2U2ZjM4Zjk0NTFjYSIsCiAgInByb2ZpbGVOYW1lIiA6ICJVYml2aXMiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNTQxMWFjMTczODFiOWZjZTliYWIzYzcyYWZkYjdmMTk4NTcwZGFmNDczMmJkODExZDMxYzIyN2Q4MGZhMzliMSIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9"
            )
            .attrs(
               ItemRequirements.flat(Attributes.ARMOR, 1.0),
               ItemRequirements.flat(Attributes.MAX_HEALTH, 4.0),
               ItemRequirements.scaled(Attributes.MOVEMENT_SPEED, 0.10000001817743467),
               ItemRequirements.scaled(Attributes.ATTACK_SPEED, 0.10000001817743467)
            ),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Ареса")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM0Mzc3NDI1NSwKICAicHJvZmlsZUlkIiA6ICJhYWMxYjA2OWNkMjE0NWE2ODNlNzQxNzE4MDcxMGU4MiIsCiAgInByb2ZpbGVOYW1lIiA6ICJqdXNhbXUiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYzE2YWRjNmJhZmNiNTdmZDcwN2RlZTdkZDZhNzM2ZmUxMjY3MTFkNTNhMWZkNmNlNzg5ZGE0MWIzYmUxM2YyYSIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9"
            )
            .attrs(ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 6.0), ItemRequirements.flat(Attributes.ARMOR, -2.0), ItemRequirements.flat(Attributes.MAX_HEALTH, -2.0)),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Гидры")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODUzMjE4MywKICAicHJvZmlsZUlkIiA6ICI1OGZmZWI5NTMxNGQ0ODcwYTQwYjVjYjQyZDRlYTU5OCIsCiAgInByb2ZpbGVOYW1lIiA6ICJTa2luREJuZXQiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvM2UzYzExOGQ2OTZkOTEwZTU0ZGUwMmNhNGQ4MDc1NDNmOWIxOGMwMDhjOTgzOGQyZmY2OTM3NzYyMmZiMWQzMiIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9"
            )
            .attrs(
               ItemRequirements.flat(Attributes.MAX_HEALTH, 4.0),
               ItemRequirements.flat(Attributes.ARMOR, 2.0),
               ItemRequirements.scaled(Attributes.SUBMERGED_MINING_SPEED, 0.5),
               ItemRequirements.scaled(Attributes.OXYGEN_BONUS, 0.5)
            ),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Икара")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODU4MjQ5MSwKICAicHJvZmlsZUlkIiA6ICJhZWNkODIxZTQyYzE0ZDJlOThmNTA1OTg1MWI5OWMzNyIsCiAgInByb2ZpbGVOYW1lIiA6ICJSb2RyaVgyMDc1IiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2M2ODAzZTZkNTY2N2EyZDYxMDYyOGJjM2IzMmY4NjNjZGE0OTVjNDY1NjE2ZGU2NTVjYjMyOTkzM2I2MWFmNzciLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ=="
            )
            .attrs(ItemRequirements.flat(Attributes.ATTACK_DAMAGE, 2.0), ItemRequirements.flat(Attributes.MAX_HEALTH, 2.0)),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Эрида")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM0Mzg2MTE4NywKICAicHJvZmlsZUlkIiA6ICJlZGUyYzdhMGFjNjM0MTNiYjA5ZDNmMGJlZTllYzhlYyIsCiAgInByb2ZpbGVOYW1lIiA6ICJ0aGVEZXZKYWRlIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzZlNGUyZjEwNDdmM2VjNmU5ZTQ1OTE4NDczOWUzM2I3YzFmYzYzYWQ4MjAyYmRhYjlmMDI0NTA4YWRkMjNlNWIiLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ=="
            )
            .attrs(ItemRequirements.flat(Attributes.LUCK, 1.0), ItemRequirements.flat(Attributes.MAX_HEALTH, 2.0), ItemRequirements.flat(Attributes.BLOCK_INTERACTION_RANGE, 1.0)),
         CollectorItemRule.of(Items.PLAYER_HEAD, 1, "Сфера Титана")
            .off()
            .deep()
            .skin(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM1NDQ1NTE5MiwKICAicHJvZmlsZUlkIiA6ICJkOTcwYzEzZTM4YWI0NzlhOTY1OGM1ZDQ1MjZkMTM0YiIsCiAgInByb2ZpbGVOYW1lIiA6ICJDcmltcHlMYWNlODUxMjciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODFlOTY5ODQ1OGI3ODQxYzk2YWU0ZjI0ZWM4NGFlMDE3MjQxMDA2NDFjNTY0ZTJhN2IxODVmNDA2ZThlZDIzIiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0="
            )
            .attrs(ItemRequirements.flat(Attributes.ARMOR, 2.5), ItemRequirements.flat(Attributes.ARMOR_TOUGHNESS, 2.5), ItemRequirements.scaled(Attributes.MOVEMENT_SPEED, -0.15000007945819008))
      );
   }
}
