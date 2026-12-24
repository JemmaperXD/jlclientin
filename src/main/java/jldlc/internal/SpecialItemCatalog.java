package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class SpecialItemCatalog {
   private static List<SpecialItemSpec> cachedEntries;

   private SpecialItemCatalog() {
   }

   public static List<SpecialItemSpec> entries() {
      if (cachedEntries == null) {
         ArrayList list = new ArrayList<>(baseEntries());
         list.add(SpecialItemSpec.of("Тяжёлое ядро", Items.HEAVY_CORE));
         list.add(SpecialItemSpec.of("Яйцо призыва крестьянина-зомби", Items.ZOMBIE_VILLAGER_SPAWN_EGG));
         list.add(SpecialItemSpec.of("Железный самородок", Items.IRON_NUGGET));
         list.add(SpecialItemSpec.of("Незеритовый шлем", Items.NETHERITE_HELMET));
         list.add(SpecialItemSpec.of("Незеритовый нагрудник", Items.NETHERITE_CHESTPLATE));
         list.add(SpecialItemSpec.of("Незеритовые поножи", Items.NETHERITE_LEGGINGS));
         list.add(SpecialItemSpec.of("Незеритовые ботинки", Items.NETHERITE_BOOTS));
         cachedEntries = list;
      }

      return cachedEntries;
   }

   private static List<SpecialItemSpec> baseEntries() {
      return List.of(
         SpecialItemSpec.of("[★] Хлопушка", Items.SPLASH_POTION)
            .effect(MobEffects.SLOWNESS, 10, 200)
            .effect(MobEffects.SPEED, 5, 300)
            .effect(MobEffects.BLINDNESS, 10, 100)
            .effect(MobEffects.GLOWING, 1, 3600)
            .color(16711680),
         SpecialItemSpec.of("[★] Святая вода", Items.SPLASH_POTION)
            .effect(MobEffects.REGENERATION, 2, 900)
            .effect(MobEffects.INVISIBILITY, 2, 12000)
            .effect(MobEffects.INSTANT_HEALTH, 2, 0)
            .color(16777215),
         SpecialItemSpec.of("[★] Зелье Гнева", Items.SPLASH_POTION)
            .effect(MobEffects.STRENGTH, 5, 600)
            .effect(MobEffects.SLOWNESS, 4, 600)
            .color(10040115),
         SpecialItemSpec.of("[★] Зелье Палладина", Items.SPLASH_POTION)
            .effect(MobEffects.RESISTANCE, 1, 12000)
            .effect(MobEffects.FIRE_RESISTANCE, 1, 12000)
            .effect(MobEffects.HEALTH_BOOST, 3, 1200)
            .effect(MobEffects.INVISIBILITY, 1, 18000)
            .color(65535),
         SpecialItemSpec.of("[★] Зелье Ассасина", Items.SPLASH_POTION)
            .effect(MobEffects.STRENGTH, 4, 1200)
            .effect(MobEffects.SPEED, 3, 6000)
            .effect(MobEffects.HASTE, 1, 1200)
            .effect(MobEffects.INSTANT_DAMAGE, 2, 0)
            .color(3355443),
         SpecialItemSpec.of("[★] Зелье Радиации", Items.SPLASH_POTION)
            .effect(MobEffects.POISON, 2, 300)
            .effect(MobEffects.WITHER, 2, 300)
            .effect(MobEffects.SLOWNESS, 3, 300)
            .effect(MobEffects.HUNGER, 5, 300)
            .effect(MobEffects.GLOWING, 1, 300)
            .color(3329330),
         SpecialItemSpec.of("[★] Снотворное", Items.SPLASH_POTION)
            .effect(MobEffects.WEAKNESS, 2, 1800)
            .effect(MobEffects.MINING_FATIGUE, 2, 200)
            .effect(MobEffects.WITHER, 3, 1800)
            .effect(MobEffects.BLINDNESS, 1, 200)
            .color(4737096),
         SpecialItemSpec.of("[★] Талисман Крушителя", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.MAX_HEALTH, 4.0, Operation.ADD_VALUE)
            .attr(Attributes.ATTACK_DAMAGE, 3.0, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR_TOUGHNESS, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR, 2.0, Operation.ADD_VALUE),
         SpecialItemSpec.of("[★] Талисман Раздора", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.ATTACK_DAMAGE, 4.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.MOVEMENT_SPEED, 0.10000001817743467, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.ATTACK_SPEED, 0.10000001817743467, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.ARMOR, -3.0, Operation.ADD_VALUE),
         SpecialItemSpec.of("[★] Талисман Тирана", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.ATTACK_DAMAGE, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, -4.0, Operation.ADD_VALUE),
         SpecialItemSpec.of("[★] Талисман Ярости", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.ATTACK_DAMAGE, 5.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, -4.0, Operation.ADD_VALUE),
         SpecialItemSpec.of("[★] Талисман Вихря", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.MAX_HEALTH, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.MOVEMENT_SPEED, 0.1500000347540806, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.ATTACK_SPEED, 0.1500000347540806, Operation.ADD_MULTIPLIED_BASE),
         SpecialItemSpec.of("[★] Талисман Мрака", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.ARMOR, 1.5, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, 1.5, Operation.ADD_VALUE),
         SpecialItemSpec.of("[★] Талисман Демона", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.ATTACK_DAMAGE, 2.5, Operation.ADD_VALUE)
            .attr(Attributes.ATTACK_SPEED, 0.10000001817743467, Operation.ADD_MULTIPLIED_BASE),
         SpecialItemSpec.of("[★] Талисман Карателя xxx", Items.TOTEM_OF_UNDYING)
            .attr(Attributes.ATTACK_DAMAGE, 7.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, -4.0, Operation.ADD_VALUE)
            .attr(Attributes.MOVEMENT_SPEED, 0.10000001817743467, Operation.ADD_MULTIPLIED_BASE),
         SpecialItemSpec.of("[★] Сфера Хаоса", Items.PLAYER_HEAD)
            .attr(Attributes.MAX_HEALTH, -4.0, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR, 1.5, Operation.ADD_VALUE)
            .attr(Attributes.ATTACK_DAMAGE, 2.5, Operation.ADD_VALUE)
            .attr(Attributes.MOVEMENT_SPEED, 0.07000004566537438, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.ATTACK_SPEED, 0.13000000024761527, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.GRAVITY, 0.09000001839414021, Operation.ADD_MULTIPLIED_BASE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODY0MTkwMCwKICAicHJvZmlsZUlkIiA6ICIxNzRjZmRiNGEzY2I0M2I1YmZjZGU0MjRjM2JiMmM2ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJtYXJhZWwxOCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS9lN2E3YWU3Y2RjZjYxNmU4YjdhNDIyMWE2MjFiMjQzNTc1M2M2MGVkNmEyNThlYTA2MGRhZTMwMDJmZmU5ZTI4IiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0="
            ),
         SpecialItemSpec.of("[★] Сфера Сатира", Items.PLAYER_HEAD)
            .attr(Attributes.ATTACK_DAMAGE, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.JUMP_STRENGTH, -0.10000000768432185, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.ATTACK_SPEED, 0.1500000347540806, Operation.ADD_MULTIPLIED_BASE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODYwODUyOCwKICAicHJvZmlsZUlkIiA6ICJkMTQ4NjFiM2UwZmM0Njk5OTFlMTcyNTllMzdiZjZhZCIsCiAgInByb2ZpbGVOYW1lIiA6ICJyYXhpdG9jbCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS83NzFhOWE0OThiNGZhNWVjNDkzNjJmOWJjODhlZGE0ZjUyYjA0ZGU0OWQ3NWFhM2NhMzMyYTFmZWExYWEwZTU3IiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0="
            ),
         SpecialItemSpec.of("[★] Сфера Бестии", Items.PLAYER_HEAD)
            .attr(Attributes.ARMOR, 1.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, 4.0, Operation.ADD_VALUE)
            .attr(Attributes.MOVEMENT_SPEED, 0.10000001817743467, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.ATTACK_SPEED, 0.10000001817743467, Operation.ADD_MULTIPLIED_BASE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM0MzgzNDkzMCwKICAicHJvZmlsZUlkIiA6ICI1MzUzNWIxN2M0ZDY0NWQ0YWUwY2U2ZjM4Zjk0NTFjYSIsCiAgInByb2ZpbGVOYW1lIiA6ICJVYml2aXMiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNTQxMWFjMTczODFiOWZjZTliYWIzYzcyYWZkYjdmMTk4NTcwZGFmNDczMmJkODExZDMxYzIyN2Q4MGZhMzliMSIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9"
            ),
         SpecialItemSpec.of("[★] Сфера Ареса", Items.PLAYER_HEAD)
            .attr(Attributes.ATTACK_DAMAGE, 6.0, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR, -2.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, -2.0, Operation.ADD_VALUE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM0Mzc3NDI1NSwKICAicHJvZmlsZUlkIiA6ICJhYWMxYjA2OWNkMjE0NWE2ODNlNzQxNzE4MDcxMGU4MiIsCiAgInByb2ZpbGVOYW1lIiA6ICJqdXNhbXUiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYzE2YWRjNmJhZmNiNTdmZDcwN2RlZTdkZDZhNzM2ZmUxMjY3MTFkNTNhMWZkNmNlNzg5ZGE0MWIzYmUxM2YyYSIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9"
            ),
         SpecialItemSpec.of("[★] Сфера Гидры", Items.PLAYER_HEAD)
            .attr(Attributes.MAX_HEALTH, 4.0, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.SUBMERGED_MINING_SPEED, 0.5, Operation.ADD_MULTIPLIED_BASE)
            .attr(Attributes.OXYGEN_BONUS, 0.5, Operation.ADD_MULTIPLIED_BASE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODUzMjE4MywKICAicHJvZmlsZUlkIiA6ICI1OGZmZWI5NTMxNGQ0ODcwYTQwYjVjYjQyZDRlYTU5OCIsCiAgInByb2ZpbGVOYW1lIiA6ICJTa2luREJuZXQiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvM2UzYzExOGQ2OTZkOTEwZTU0ZGUwMmNhNGQ4MDc1NDNmOWIxOGMwMDhjOTgzOGQyZmY2OTM3NzYyMmZiMWQzMiIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9"
            ),
         SpecialItemSpec.of("[★] Сфера Икара", Items.PLAYER_HEAD)
            .attr(Attributes.ATTACK_DAMAGE, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, 2.0, Operation.ADD_VALUE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDI3ODU4MjQ5MSwKICAicHJvZmlsZUlkIiA6ICJhZWNkODIxZTQyYzE0ZDJlOThmNTA1OTg1MWI5OWMzNyIsCiAgInByb2ZpbGVOYW1lIiA6ICJSb2RyaVgyMDc1IiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2M2ODAzZTZkNTY2N2EyZDYxMDYyOGJjM2IzMmY4NjNjZGE0OTVjNDY1NjE2ZGU2NTVjYjMyOTkzM2I2MWFmNzciLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ=="
            ),
         SpecialItemSpec.of("[★] Сфера Эрида", Items.PLAYER_HEAD)
            .attr(Attributes.LUCK, 1.0, Operation.ADD_VALUE)
            .attr(Attributes.MAX_HEALTH, 2.0, Operation.ADD_VALUE)
            .attr(Attributes.BLOCK_INTERACTION_RANGE, 1.0, Operation.ADD_VALUE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM0Mzg2MTE4NywKICAicHJvZmlsZUlkIiA6ICJlZGUyYzdhMGFjNjM0MTNiYjA5ZDNmMGJlZTllYzhlYyIsCiAgInByb2ZpbGVOYW1lIiA6ICJ0aGVEZXZKYWRlIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzZlNGUyZjEwNDdmM2VjNmU5ZTQ1OTE4NDczOWUzM2I3YzFmYzYzYWQ4MjAyYmRhYjlmMDI0NTA4YWRkMjNlNWIiLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ=="
            ),
         SpecialItemSpec.of("[★] Сфера Титана", Items.PLAYER_HEAD)
            .attr(Attributes.ARMOR, 2.5, Operation.ADD_VALUE)
            .attr(Attributes.ARMOR_TOUGHNESS, 2.5, Operation.ADD_VALUE)
            .attr(Attributes.MOVEMENT_SPEED, -0.15000007945819008, Operation.ADD_MULTIPLIED_BASE)
            .profile(
               "ewogICJ0aW1lc3RhbXAiIDogMTc1MDM1NDQ1NTE5MiwKICAicHJvZmlsZUlkIiA6ICJkOTcwYzEzZTM4YWI0NzlhOTY1OGM1ZDQ1MjZkMTM0YiIsCiAgInByb2ZpbGVOYW1lIiA6ICJDcmltcHlMYWNlODUxMjciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODFlOTY5ODQ1OGI3ODQxYzk2YWU0ZjI0ZWM4NGFlMDE3MjQxMDA2NDFjNTY0ZTJhN2IxODVmNDA2ZThlZDIzIiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0="
            ),
         SpecialItemSpec.of("[★] Трапка", Items.NETHERITE_SCRAP)
            .lore("Каст: Нерушимая клетка"),
         SpecialItemSpec.of("[★] Явная пыль", Items.SUGAR).lore("Каст: Световая вспышка"),
         SpecialItemSpec.of("[★] Снежок заморозка", Items.SNOWBALL)
            .lore("Каст: Ледяная сфера"),
         SpecialItemSpec.of("[★] Божья аура", Items.PHANTOM_MEMBRANE).lore("Каст: Божественная аура"),
         SpecialItemSpec.of("[★] Дезориентация", Items.ENDER_EYE).lore("Каст: Звуковая волна"),
         SpecialItemSpec.of("[★] Пласт", Items.DRIED_KELP).lore("Каст: Нерушимая стена"),
         SpecialItemSpec.of("xxx Меч Крушителя xxx", Items.NETHERITE_SWORD)
            .denyEnch(Enchantments.KNOCKBACK)
            .lore("[★] Оригинальный предмет")
            .lore("Опытный", 3)
            .lore("Вампиризм", 2)
            .lore("Окисление", 2)
            .lore("Яд", 3)
            .lore("Детекция", 3),
         SpecialItemSpec.of("xxx Булава Крушителя xxx", Items.MACE)
            .lore("[★] Оригинальный предмет")
            .lore("Опытный", 3)
            .lore("Вампиризм", 2)
            .lore("Окисление", 2)
            .lore("Яд", 3)
            .lore("Детекция", 3),
         SpecialItemSpec.of("xxx Трезубец Крушителя xxx", Items.TRIDENT)
            .lore("[★] Оригинальный предмет")
            .lore("Скаут", 3)
            .lore("Ступор", 3)
            .lore("Притяжение", 2)
            .lore("Возвращение")
            .lore("Подрывник"),
         SpecialItemSpec.of("xxx Кирка Крушителя xxx", Items.NETHERITE_PICKAXE)
            .lore("[★] Оригинальный предмет")
            .lore("Бульдозер", 2)
            .lore("Опытный", 3)
            .lore("Магнит")
            .lore("Авто-Плавка")
            .lore("Паутина")
            .lore("Пингер"),
         SpecialItemSpec.of("xxx Арбалет Крушителя xxx", Items.CROSSBOW)
            .lore("[★] Оригинальный предмет"),
         SpecialItemSpec.of("xxx Шлем Крушителя xxx", Items.NETHERITE_HELMET)
            .ench(Enchantments.PROTECTION, 5)
            .ench(Enchantments.FIRE_PROTECTION, 5)
            .ench(Enchantments.BLAST_PROTECTION, 5)
            .ench(Enchantments.PROJECTILE_PROTECTION, 5)
            .ench(Enchantments.UNBREAKING, 5)
            .ench(Enchantments.MENDING, 1)
            .ench(Enchantments.AQUA_AFFINITY, 1)
            .ench(Enchantments.RESPIRATION, 3)
            .denyEnch(Enchantments.THORNS),
         SpecialItemSpec.of("xxx Нагрудник Крушителя xxx", Items.NETHERITE_CHESTPLATE)
            .ench(Enchantments.PROTECTION, 5)
            .ench(Enchantments.FIRE_PROTECTION, 5)
            .ench(Enchantments.BLAST_PROTECTION, 5)
            .ench(Enchantments.PROJECTILE_PROTECTION, 5)
            .ench(Enchantments.UNBREAKING, 5)
            .ench(Enchantments.MENDING, 1)
            .denyEnch(Enchantments.THORNS),
         SpecialItemSpec.of("xxx Поножи Крушителя xxx", Items.NETHERITE_LEGGINGS)
            .ench(Enchantments.PROTECTION, 5)
            .ench(Enchantments.FIRE_PROTECTION, 5)
            .ench(Enchantments.BLAST_PROTECTION, 5)
            .ench(Enchantments.PROJECTILE_PROTECTION, 5)
            .ench(Enchantments.UNBREAKING, 5)
            .ench(Enchantments.MENDING, 1)
            .denyEnch(Enchantments.THORNS),
         SpecialItemSpec.of("xxx Ботинки Крушителя xxx", Items.NETHERITE_BOOTS)
            .ench(Enchantments.PROTECTION, 5)
            .ench(Enchantments.FIRE_PROTECTION, 5)
            .ench(Enchantments.BLAST_PROTECTION, 5)
            .ench(Enchantments.PROJECTILE_PROTECTION, 5)
            .ench(Enchantments.UNBREAKING, 5)
            .ench(Enchantments.MENDING, 1)
            .ench(Enchantments.FEATHER_FALLING, 4)
            .ench(Enchantments.SOUL_SPEED, 3)
            .ench(Enchantments.DEPTH_STRIDER, 3)
            .denyEnch(Enchantments.THORNS),
         SpecialItemSpec.of("[★] Отмычка к Сферам", Items.TRIPWIRE_HOOK).lore("С Сферами"),
         SpecialItemSpec.of("[★] Божье касание", Items.GOLDEN_PICKAXE).lore("Может добыть спавнер"),
         SpecialItemSpec.of("[★] Мощный удар", Items.GOLDEN_PICKAXE)
            .lore("Может разрушить бедрок"),
         SpecialItemSpec.of("Обычный мист", Items.CAMPFIRE).lore("Уровень лута: Обычный"),
         SpecialItemSpec.of("Богатый мист", Items.CAMPFIRE)
            .lore("Уровень лута: Богатый"),
         SpecialItemSpec.of("Легендарный мист", Items.SOUL_CAMPFIRE)
            .lore("Уровень лута: Легендарный"),
         SpecialItemSpec.of("[★] Неизбежный скин", Items.PAPER)
            .lore("получаете Неизбежный скин"),
         SpecialItemSpec.of("[★] Драконий скин", Items.PAPER)
            .lore("получаете Драконий скин"),
         SpecialItemSpec.of("[★] Прогрузчик чанков [1x1]", Items.STRUCTURE_BLOCK)
            .lore("прогружаемой области (1x1)"),
         SpecialItemSpec.of("[★] Прогрузчик чанков [3x3]", Items.STRUCTURE_BLOCK)
            .lore("прогружаемой области (3x3)"),
         SpecialItemSpec.of("[★] Прогрузчик чанков [5x5]", Items.STRUCTURE_BLOCK)
            .lore("прогружаемой области (5x5)"),
         SpecialItemSpec.of("[★] Регион 25x25", Items.CHAIN_COMMAND_BLOCK)
            .lore("Размер: 25x25 блоков"),
         SpecialItemSpec.of("[★] Аирдроп", Items.REDSTONE_TORCH).lore("призыва Аирдропа"),
         SpecialItemSpec.of("[★] Блок дамагер", Items.JIGSAW)
            .lore("Каст: Нанесение урона"),
         SpecialItemSpec.of("[⚡] Модификатор полёта", Items.FEATHER).lore("Доступ к /fly"),
         SpecialItemSpec.of("[⚡] Модификатор починки", Items.AMETHYST_SHARD)
            .lore("Доступ к /fix"),
         SpecialItemSpec.of("[★] Ключ от кейса с Привилегиями", Items.TRIAL_KEY)
            .lore("Открывает: Кейс с Привилегиями"),
         SpecialItemSpec.of("[★] Ключ от кейса с Токенами", Items.TRIAL_KEY)
            .lore("Открывает: Кейс с Токенами"),
         SpecialItemSpec.of("[★] Вайт", Items.TNT)
            .lore("в 10 раз сильнее обычного")
            .denyLore("способен взорвать обсидиан"),
         SpecialItemSpec.of("[★] Блэк", Items.TNT)
            .lore("способен взорвать обсидиан"),
         SpecialItemSpec.of("Кровавая стрела", Items.TIPPED_ARROW)
            .effect(MobEffects.WEAKNESS, 3, 60)
            .effect(MobEffects.BLINDNESS, 1, 40)
            .effect(MobEffects.MINING_FATIGUE, 1, 40)
            .effect(MobEffects.NAUSEA, 1, 100),
         SpecialItemSpec.of("Стрела обледенения", Items.TIPPED_ARROW)
            .effect(MobEffects.SLOWNESS, 10, 100)
            .effect(MobEffects.MINING_FATIGUE, 3, 40),
         SpecialItemSpec.of("Мучительная стрела", Items.TIPPED_ARROW)
            .effect(MobEffects.SLOWNESS, 3, 100)
            .effect(MobEffects.WITHER, 3, 100)
            .effect(MobEffects.POISON, 3, 100),
         SpecialItemSpec.of("Золотое яблоко", Items.GOLDEN_APPLE),
         SpecialItemSpec.of("Чарка", Items.ENCHANTED_GOLDEN_APPLE),
         SpecialItemSpec.of("Спавнер", Items.SPAWNER),
         SpecialItemSpec.of("Изумрудная руда", Items.EMERALD_ORE),
         SpecialItemSpec.of("Голова дракона", Items.DRAGON_HEAD),
         SpecialItemSpec.of("Яйцо дракона", Items.DRAGON_EGG),
         SpecialItemSpec.of("Элитры", Items.ELYTRA),
         SpecialItemSpec.of("Маяк", Items.BEACON),
         SpecialItemSpec.of("Яйцо призыва крестьянина", Items.VILLAGER_SPAWN_EGG),
         SpecialItemSpec.of("Яйцо призыва эндермена", Items.ENDERMAN_SPAWN_EGG),
         SpecialItemSpec.of("Отделка незеритовая", Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
         SpecialItemSpec.of("Алмаз", Items.DIAMOND),
         SpecialItemSpec.of("Звезда Незера", Items.NETHER_STAR),
         SpecialItemSpec.of("Древние обломки", Items.ANCIENT_DEBRIS),
         SpecialItemSpec.of("Незеритовый слиток", Items.NETHERITE_INGOT)
      );
   }
}
