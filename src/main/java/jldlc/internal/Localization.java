package jldlc.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Localization {
   private static AppLanguage language = AppLanguage.EN;
   private static boolean chosen;
   private static final Map<Integer, String> ruPhrases = new HashMap<>();
   private static final Map<Integer, String> enPhrases = new HashMap<>();
   private static final Map<Integer, String> ruValues = new HashMap<>();
   private static final Map<Integer, String> enValues = new HashMap<>();
   private static final Map<Integer, String> aliases = new HashMap<>();
   private static final String ruKeyboard = "йцукенгшщзхъфывапролджэячсмитьбюё";
   private static final String enKeyboard = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`";
   public static final int NAME_EXACT = 100;
   public static final int NAME_START = 90;
   public static final int NAME_SOUND = 88;
   public static final int ALIAS = 85;
   public static final int NAME = 80;
   public static final int SETTING = 60;
   public static final int DESCRIPTION = 40;

   private Localization() {
   }

   public static AppLanguage get() {
      return language;
   }

   public static boolean ru() {
      return language == AppLanguage.RU;
   }

   public static boolean chosen() {
      return chosen;
   }

   public static void set(AppLanguage arg) {
      language = arg;
      chosen = true;
   }

   public static void load(String string) {
      if (string != null) {
         language = "ru".equalsIgnoreCase(string.trim()) ? AppLanguage.RU : AppLanguage.EN;
         chosen = true;
      }
   }

   public static String code() {
      return language == AppLanguage.RU ? "ru" : "en";
   }

   public static String s(String string, String string2) {
      return language == AppLanguage.RU ? string2 : string;
   }

   public static String t(String string) {
      if (string != null && !string.isEmpty()) {
         String text = (language == AppLanguage.RU ? ruPhrases : enPhrases).get(string.hashCode());
         return text != null ? text : string;
      } else {
         return string;
      }
   }

   public static String value(String string) {
      if (string != null && !string.isEmpty()) {
         String text = (language == AppLanguage.RU ? ruValues : enValues).get(string.hashCode());
         return text != null ? text : t(string);
      } else {
         return string;
      }
   }

   public static String unit(String string) {
      if (string == null) {
         return null;
      } else if (language != AppLanguage.RU) {
         return switch (string) {
            case "мс" -> "ms";
            case "м" -> "m";
            case "с" -> "s";
            case "мин" -> "min";
            default -> string;
         };
      } else {
         return switch (string) {
            case "ms" -> "мс";
            case "ticks" -> "тиков";
            case "m" -> "м";
            case "s" -> "с";
            case "min" -> "мин";
            case "h" -> "ч";
            case "b/s" -> "бл/с";
            case "/tick" -> "/тик";
            case "px" -> "пкс";
            case "blocks" -> "блоков";
            default -> string;
         };
      }
   }

   public static String both(String string) {
      if (string == null) {
         return "";
      } else {
         int i = string.hashCode();
         String text = ruPhrases.get(i);
         String text2 = enPhrases.get(i);
         String text3 = ruValues.get(i);
         String text4 = enValues.get(i);
         StringBuilder stringBuilder = new StringBuilder(string);
         if (text != null) {
            stringBuilder.append(' ').append(text);
         }

         if (text2 != null) {
            stringBuilder.append(' ').append(text2);
         }

         if (text3 != null) {
            stringBuilder.append(' ').append(text3);
         }

         if (text4 != null) {
            stringBuilder.append(' ').append(text4);
         }

         return stringBuilder.toString();
      }
   }

   public static String names(String string) {
      if (string == null) {
         return "";
      } else {
         StringBuilder stringBuilder = new StringBuilder(string);
         int i = string.hashCode();
         String text = ruPhrases.get(i);
         String text2 = enPhrases.get(i);
         if (text != null) {
            stringBuilder.append('\n').append(text);
         }

         if (text2 != null) {
            stringBuilder.append('\n').append(text2);
         }

         return stringBuilder.toString();
      }
   }

   public static String aliases(String string) {
      return aliases.getOrDefault(string.hashCode(), "");
   }

   public static boolean matches(String string, String string2) {
      return string2 == null || string2.isBlank() || score(string2, string, null, null, null) > 0;
   }

   public static int score(String string, String string2, String string3, String string4, String string5) {
      if (string != null && !string.isBlank()) {
         String text = normalize(string).trim();
         EntrySearchMatcher wah2 = new EntrySearchMatcher(string2, string3, string4, string5);
         String text2 = remapLayout(
            text,
            "йцукенгшщзхъфывапролджэячсмитьбюё",
            "qwertyuiop[]asdfghjkl;'zxcvbnm,.`"
         );
         String text3 = remapLayout(
            text,
            "qwertyuiop[]asdfghjkl;'zxcvbnm,.`",
            "йцукенгшщзхъфывапролджэячсмитьбюё"
         );
         String text4 = transliterate(text);
         int i = wah2.score(text);
         if (keepAlphanumeric(text).length() < 2) {
            return i;
         } else {
            for (String text5 : new String[]{text2, text3, text4}) {
               if (!text5.equals(text)) {
                  i = Math.max(i, wah2.score(text5) - 2);
               }
            }

            return Math.max(0, i);
         }
      } else {
         return 0;
      }
   }

   public static String normalize(String string) {
      return string.toLowerCase(Locale.ROOT).replace('ё', 'е');
   }

   public static String[] splitWords(String string) {
      if (string != null && !string.isEmpty()) {
         ArrayList list = new ArrayList();
         StringBuilder stringBuilder = new StringBuilder();
         char ch = 0;

         for (int i = 0; i < string.length(); i++) {
            char ch2 = string.charAt(i);
            if (!Character.isLetterOrDigit(ch2)) {
               flushWord(stringBuilder, list);
            } else {
               if (Character.isUpperCase(ch2) && Character.isLowerCase(ch)) {
                  flushWord(stringBuilder, list);
               }

               stringBuilder.append(ch2);
            }

            ch = ch2;
         }

         flushWord(stringBuilder, list);
         return (String[])list.toArray(new String[0]);
      } else {
         return new String[0];
      }
   }

   private static void flushWord(StringBuilder stringBuilder, List<String> list) {
      if (!stringBuilder.isEmpty()) {
         list.add(normalize(stringBuilder.toString()));
         stringBuilder.setLength(0);
      }
   }

   private static String remapLayout(String string, String string2, String string3) {
      StringBuilder stringBuilder = new StringBuilder(string.length());

      for (int i = 0; i < string.length(); i++) {
         char ch = string.charAt(i);
         int i2 = string2.indexOf(ch);
         stringBuilder.append(i2 >= 0 ? string3.charAt(i2) : ch);
      }

      return stringBuilder.toString();
   }

   public static String keepAlphanumeric(String string) {
      StringBuilder stringBuilder = new StringBuilder(string.length());

      for (int i = 0; i < string.length(); i++) {
         char ch = string.charAt(i);
         if (Character.isLetterOrDigit(ch)) {
            stringBuilder.append(ch);
         }
      }

      return stringBuilder.toString();
   }

   public static String transliterate(String string) {
      StringBuilder stringBuilder = new StringBuilder(string.length() + 4);

      for (int i2 = 0; i2 < string.length(); i2++) {
         char ch2 = string.charAt(i2);

         stringBuilder.append(switch (ch2) {
            case 'а' -> "a";
            case 'б' -> "b";
            case 'в' -> "v";
            case 'г' -> "g";
            case 'д' -> "d";
            case 'е', 'э' -> "e";
            case 'ж' -> "zh";
            case 'з' -> "z";
            case 'и' -> "i";
            case 'й' -> "y";
            case 'к' -> "k";
            case 'л' -> "l";
            case 'м' -> "m";
            case 'н' -> "n";
            case 'о' -> "o";
            case 'п' -> "p";
            case 'р' -> "r";
            case 'с' -> "s";
            case 'т' -> "t";
            case 'у' -> "u";
            case 'ф' -> "f";
            case 'х' -> "h";
            case 'ц' -> "c";
            case 'ч' -> "ch";
            case 'ш' -> "sh";
            case 'щ' -> "sch";
            case 'ъ', 'ь' -> "";
            case 'ы' -> "y";
            case 'ю' -> "yu";
            case 'я' -> "ya";
            default -> String.valueOf(ch2);
         });
      }

      return stringBuilder.toString();
   }

   public static String simplifyPhonetics(String string) {
      String text = string.replace("ck", "k")
         .replace("ph", "f")
         .replace("ee", "i")
         .replace("ea", "i")
         .replace("oo", "u")
         .replace("au", "av")
         .replace("ey", "ei")
         .replace("ay", "ei")
         .replace("x", "ks")
         .replace("qu", "kv")
         .replace('q', 'k')
         .replace('c', 'k')
         .replace('w', 'v')
         .replace('y', 'i')
         .replace("zh", "j")
         .replace("sh", "s");
      StringBuilder stringBuilder = new StringBuilder(text.length());
      char ch = 0;

      for (int i2 = 0; i2 < text.length(); i2++) {
         char ch2 = text.charAt(i2);
         if (ch2 != ch) {
            stringBuilder.append(ch2);
         }

         ch = ch2;
      }

      return stringBuilder.toString();
   }

   static void p(String string, String string2) {
      ruPhrases.put(string.hashCode(), string2);
      enPhrases.putIfAbsent(string2.hashCode(), string);
   }

   static void v(String string, String string2) {
      ruValues.put(string.hashCode(), string2);
      enValues.putIfAbsent(string2.hashCode(), string);
   }

   static void alias(String string, String string2) {
      aliases.put(string.hashCode(), string2);
   }

   static {
      p("Combat", "Бой");
      p("Movement", "Движение");
      p("Player", "Игрок");
      p("Render", "Визуалы");
      p("Misc", "Разное");
      p("Theme", "Тема");
      p("Configs", "Конфиги");
      p("Waypoints", "Метки");
      p("Friends", "Друзья");
      p("Cosmetics", "Косметика");
      p("Wings", "Крылья");
      p("Pets", "Питомцы");
      p("Hats", "Шапки");
      p("Backpacks", "Рюкзаки");
      p("Capes", "Плащи");
      p("Cosmetic particles", "Частицы косметики");
      p("Pet in first person", "Питомец от первого лица");
      p("Take everything off", "Снять всё");
      p(
         "Wings, pets, hats, backpacks and capes. Seen in F5, in the inventory and by your party",
         "Крылья, питомцы, шапки, рюкзаки и плащи. Видно в F5, в инвентаре и твоей пати"
      );
      p("Party cosmetics", "Косметика пати");
      p("Avatars", "Облик");
      p(
         "Replaces your whole player model: animations, physics and particles",
         "Заменяет всю модель игрока: анимации, физика и частицы"
      );
      p(
         "Click to put on, click again to take off",
         "Клик — надеть, ещё клик — снять"
      );
      p(
         "Floats by your shoulder and follows you",
         "Парит у плеча и следует за тобой"
      );
      p(
         "By your shoulder, or running after you on the ground: Pet mode above",
         "У плеча или бегает за тобой по земле: режим «Питомец» выше"
      );
      p("Glasses", "Очки");
      p(
         "On your face, worn together with any hat",
         "На лице, носятся вместе с любой шапкой"
      );
      p(
         "Animated and live video capes, replace your own cape while worn",
         "Анимированные и живые видео-плащи, заменяют твой плащ, пока надеты"
      );
      p("On your head, turns with it", "На голове, поворачивается вместе с ней");
      p(
         "On your back, with wings or without",
         "На спине, можно вместе с крыльями"
      );
      p(
         "Animated, replace your own cape while worn",
         "Анимированные, заменяют твой плащ, пока надеты"
      );
      p("Search", "Поиск");
      p("Hits the target under your crosshair", "Бьёт цель под прицелом");
      p("Mace smash timed to your fall", "Удар булавой в тайминг падения");
      p(
         "Smooth aim help with a weapon",
         "Плавная помощь в наводке с оружием"
      );
      p(
         "Offhand swap and a 3-item wheel on a key",
         "Свап во вторую руку и колесо из 3 предметов"
      );
      p("Keeps a totem in the offhand", "Держит тотем во второй руке");
      p(
         "Your hits never land on friends",
         "Удары не попадают по друзьям"
      );
      p("Throws an ender pearl on a key", "Кидает эндер-жемчуг по кнопке");
      p(
         "Move with the inventory or menu open",
         "Движение с открытым инвентарём или меню"
      );
      p(
         "Jump again the instant you land",
         "Прыжок сразу после приземления"
      );
      p("Sprints while you walk forward", "Авто-бег при ходьбе вперёд");
      p("Look around without turning your player", "Осмотр без поворота игрока");
      p(
         "Hides effects and HUD parts you pick",
         "Скрывает выбранные эффекты и части HUD"
      );
      p(
         "Tags above players: name, health, armour",
         "Теги над игроками: ник, здоровье, броня"
      );
      p(
         "Tags over dropped items",
         "Подписи над выпавшими предметами"
      );
      p(
         "An effect on your current target",
         "Эффект на текущей цели"
      );
      p(
         "Where throws and shots will land",
         "Куда прилетит бросок или выстрел"
      );
      p("Arrows pointing at players around you", "Стрелки на игроков вокруг");
      p(
         "A clean outline on the block you aim at",
         "Аккуратная обводка блока под прицелом"
      );
      p(
         "Chosen blocks seen through walls",
         "Выбранные блоки видно сквозь стены"
      );
      p(
         "Players through walls: outline or box",
         "Игроки сквозь стены: обводка или бокс"
      );
      p("Friends turn see-through", "Друзья становятся прозрачными");
      p(
         "Invisible players show up see-through",
         "Невидимых игроков видно прозрачными"
      );
      p("A circle where you jump", "Круг в месте прыжка");
      p(
         "A soul or glass copy on a kill",
         "Душа или стеклянная копия при убийстве"
      );
      p(
         "Move, turn and resize your hands",
         "Двигай, крути и меняй размер рук"
      );
      p("Swing animations for the held item", "Анимации взмаха предметом в руке");
      p("A soft glow around your hands", "Мягкое свечение вокруг рук");
      p(
         "Your colour instead of the red hit flash",
         "Свой цвет вместо красной вспышки при ударе"
      );
      p("Brighter nights and caves", "Светлее ночью и в пещерах");
      p(
         "Your own time of day, on your screen",
         "Своё время суток, только у вас"
      );
      p(
         "Animated shader sky",
         "Анимированное шейдерное небо"
      );
      p("Seasons and weather effects", "Времена года и погода");
      p(
         "Volumetric fog that curls around you",
         "Объёмный туман, клубится вокруг"
      );
      p(
         "Smooth motion blur, hand and HUD stay sharp",
         "Плавный моушен-блюр, рука и HUD чёткие"
      );
      p(
         "Richer colour, soft glow, crisp image",
         "Сочные цвета, мягкое свечение, чёткая картинка"
      );
      p("Items lie flat and tumble", "Предметы лежат плашмя и кувыркаются");
      p(
         "Smooth tab list, chat and inventories",
         "Плавные таб, чат и инвентари"
      );
      p("Timers over the Warden chests", "Таймеры над сундуками Вардена");
      p("Timers over traps and plasts", "Таймеры над трапками и пластами");
      p(
         "Fly the camera, your player stays",
         "Свободная камера, игрок стоит"
      );
      p("Takes the best tool while you mine", "Берёт лучший инструмент при копке");
      p(
         "Clears the anarchy auto-mines by itself",
         "Сам чистит авто-шахты анархий"
      );
      p("Faster right click while held", "Быстрее ПКМ при удержании");
      p(
         "Shift drag and wheel to move stacks",
         "Перенос стаков через Shift и колесо"
      );
      p("See inside a shulker on hover", "Загляни в шалкер при наведении");
      p("Sorts the open chest on a key", "Сортирует открытый сундук по кнопке");
      p(
         "Takes your listed items from chests",
         "Забирает из сундуков предметы из списка"
      );
      p("Empties the chests you open", "Опустошает открытые сундуки");
      p(
         "Accepts teleport requests by itself",
         "Сам принимает запросы телепорта"
      );
      p("Buys your listed items on /ah", "Скупает предметы из списка на /ah");
      p(
         "Sells your inventory on /ah under market",
         "Продаёт инвентарь на /ah ниже рынка"
      );
      p(
         "Highlights the cheapest /ah lots",
         "Подсвечивает самые дешёвые лоты /ah"
      );
      p(
         "Breaks End pots, keeps your loot",
         "Ломает энд-поты, берёт нужный лут"
      );
      p(
         "Loots the Warden town chests by timers",
         "Собирает сундуки города Варден по таймерам"
      );
      p("Extra bot accounts for farming", "Доп-аккаунты-боты для фарма");
      p("Sounds for toggles and hits", "Звуки для модулей и ударов");
      p(
         "Longer chat, merged repeats, copy on click",
         "Длиннее чат, склейка повторов, копия по клику"
      );
      p(
         "More FPS: uncaps frames, heavy effects off",
         "Больше FPS: без лимита кадров, тяжёлые эффекты off"
      );
      p("Smooth zoom on a key", "Плавный зум по кнопке");
      p("Items lie flat and tumble", "Предметы лежат плашмя и кувыркаются");
      p("Hides effects and HUD parts", "Скрывает эффекты и части HUD");
      p(
         "Timers over traps and plasts until they disappear",
         "Таймеры над трапками и пластами до исчезновения"
      );
      p("Tags over dropped items", "Подписи над выпавшими предметами");
      p(
         "Keys for server donate items: uses them straight from the inventory",
         "Бинды на донат-предметы сервера: использует прямо из инвентаря"
      );
      p(
         "Volumetric smoke fog that curls, drifts and parts around you",
         "Объёмный дымный туман: клубится, плывёт и расступается вокруг"
      );
      p(
         "Glass tags above players: name, health, armour, hands",
         "Теги над игроками: ник, здоровье, броня, руки"
      );
      p("Where throws and shots land", "Куда прилетит бросок или выстрел");
      p(
         "Your colour instead of the red flash on hits",
         "Свой цвет вместо красной вспышки при ударе"
      );
      p(
         "Accepts teleport requests from friends",
         "Принимает запросы на телепорт от друзей"
      );
      p(
         "Richer colour, soft glow, crisp image",
         "Сочные цвета, мягкое свечение, чёткая картинка"
      );
      p(
         "Shift drag and wheel to move stacks",
         "Перенос стаков через Shift и колесо мыши"
      );
      p("Smooth aim help with weapons", "Плавная помощь в наводке с оружием");
      p(
         "Helps your own mouse: faster to the target, softer on it",
         "Помогает твоей мыши: быстрее к цели, мягче на ней"
      );
      p("Speed spread", "Разброс скорости");
      p("Slowdown", "Торможение на цели");
      p(
         "Fights the nearest target with the neural rotation",
         "Бьёт ближайшую цель на нейро-ротации"
      );
      p("Move fix", "Коррекция движения");
      p("Aim", "Наводка");
      v("Neural", "Нейро");
      v("Common", "Обычная");
      v("Fast", "Быстрая");
      v("Mythic", "Мифическая");
      v("Legendary", "Легендарная");
      v("Shard", "Шард");
      p("Neural model", "Нейро-модель");
      v("Profile 1", "Профиль 1");
      v("Studio", "Из студии");
      p("Aim height", "Высота прицела");
      p("Height from", "Высота от");
      p("Height to", "Высота до");
      v("Model", "Как у меня");
      p(
         "Fly the camera, your player stays",
         "Свободная камера, игрок стоит на месте"
      );
      p(
         "Key: swaps the offhand between the From and To items",
         "По кнопке меняет предмет во второй руке"
      );
      p(
         "Offhand swap on a key, and a wheel of 3 items of your choice",
         "Свап во вторую руку по кнопке и колесо из 3 своих предметов"
      );
      p("Swap key", "Кнопка свапа");
      p("Wheel key", "Кнопка колеса");
      p("Item wheel", "Колесо предметов");
      p(
         "Animated shader sky: aurora, nebula, galaxy, sunset, clouds",
         "Анимированное шейдерное небо: аврора, туманность, галактика, закат, облака"
      );
      p("Palette", "Палитра");
      p("Stars", "Звёзды");
      p("Horizon blend", "Слияние с горизонтом");
      p("Motion", "Движение");
      p(
         "Menu background: live skies, moving photos, your own pictures",
         "Фон меню: живое небо, ожившие фото, свои картинки"
      );
      p("Points at players around you", "Стрелки на игроков вокруг");
      p(
         "A clean outline on the block you look at",
         "Аккуратная обводка блока под прицелом"
      );
      p(
         "Throws an ender pearl on a key, straight from the inventory",
         "Кидает эндер-жемчуг по кнопке прямо из инвентаря"
      );
      p("Faster right click for XP bottles", "Быстрый ПКМ для пузырьков опыта");
      p("Brighter nights and caves", "Светлее ночью и в пещерах");
      p(
         "Your hits never land on friends",
         "Удары никогда не попадают по друзьям"
      );
      p(
         "Apple sounds for toggles and hits. Originals go in jldlc/sounds",
         "Звуки Apple для модулей и ударов. Оригиналы - в папку jldlc/sounds"
      );
      p(
         "Your own time of day, only on your screen",
         "Своё время суток, только у вас на экране"
      );
      p(
         "Mace smashes in time: predicted fall, neural rotation onto the target",
         "Удары булавой в тайминг: предикт падения, нейро-ротация на цель"
      );
      p(
         "Attacks the entity in your crosshair (vanilla timing, predicted crits)",
         "Бьёт цель под прицелом (ванильный тайминг, предсказание критов)"
      );
      p(
         "An effect on the one you fight",
         "Эффект на цели, с которой деритесь"
      );
      p("Look around without turning", "Осматривайтесь, не поворачивая игрока");
      p("Jump again the instant you land", "Прыжок сразу после приземления");
      p(
         "Sprints while you walk straight forward",
         "Бег при ходьбе прямо вперёд"
      );
      p(
         "Seasons and weather: snow, petals, summer clouds and sun rays, falling leaves or a thunderstorm with rain",
         "Времена года и погода: снег, лепестки, летние облака и лучи солнца, листопад или гроза с дождём"
      );
      p(
         "Walk, run and jump with the inventory or the menu open",
         "Ходьба, бег и прыжки с открытым инвентарём или меню"
      );
      p(
         "More FPS: no frame cap, heavy vanilla effects off",
         "Больше FPS: без лимита кадров, тяжёлые эффекты ванилы выключены"
      );
      p(
         "Smooth motion blur: turning and moving smear the world, the hand and HUD stay sharp",
         "Плавное размытие в движении: при поворотах и беге мир смазывается, рука и HUD остаются чёткими"
      );
      p(
         "Puts a totem in the offhand when health drops low",
         "Берёт тотем во вторую руку, когда здоровье падает ниже порога"
      );
      p(
         "Takes the best tool while you mine, from the inventory too, and puts it back",
         "Берёт лучший инструмент при копании, в том числе из инвентаря, и возвращает обратно"
      );
      p(
         "Goes round the anarchies' auto-mines, waits for the best one to refresh and mines its ores",
         "Обходит анархии, ждёт обновления лучшей авто-шахты и копает её руды"
      );
      p("Anarchies", "Анархии");
      p("Hop between anarchies", "Переходить по анархиям");
      p("Anarchy command", "Команда анархии");
      p("Mine command", "Команда шахты");
      p("Min. mine", "Мин. шахта");
      p("Wait if refresh within", "Ждать, если до обновления");
      p("Be there before", "Быть на месте за");
      p("Min. mining time", "Мин. время копания");
      p("Max. mining time", "Макс. время копания");
      p("Ores", "Руды");
      p("Turn speed", "Скорость поворота");
      p("Sprint", "Бег");
      p("Wait on the stairs", "Ждать на ступеньках");
      p("Stairs", "Ступеньки");
      p("Go down if refresh in more than", "Спускаться, если до обновления");
      p("Sit", "Садиться");
      p("3x3 pickaxe", "Кирка 3×3");
      p("Drop junk", "Выкидывать мусор");
      p("Junk", "Мусор");
      p("Diamonds only", "Только алмазы");
      p("Digging depth", "Глубина копания");
      p("Inventory layout", "Раскладка инвентаря");
      p("Eat golden carrots", "Есть золотую морковь");
      p("Turn on auto-selling", "Включать авто-скупку");
      p("Buyer command", "Команда скупщика");
      p("Stash anarchy", "Анка склада");
      p("Stash command", "Команда склада");
      p("To the stash if durability below", "На склад, если прочность ниже");
      p(
         "To the stash if diamonds over",
         "На склад, если алмазов больше"
      );
      p("To the stash if HP below", "На склад, если HP ниже");
      p("Repair the pickaxe to", "Чинить кирку до");
      p(
         "Craft XP if the chest has less than",
         "Крафтить опыт, если в сундуке меньше"
      );
      p("Respawn", "Возрождаться");
      p("Messages", "Сообщения");
      p("Auto-save", "Автосохранение");
      p("Load on start", "Загружать при запуске");
      p("Protect friends", "Защищать друзей");
      p("Show waypoints", "Показывать метки");
      p("Colour", "Цвет");
      p("Color", "Цвет");
      p("Coordinates", "Координаты");
      p("Distance", "Дистанция");
      p("Size", "Размер");
      p("Ping", "Пинг");
      p("Time", "Время");
      p("Toggle alerts", "Уведомления модулей");
      p("Account", "Аккаунт");
      p("Music", "Музыка");
      p("View", "Вид");
      p("Expand on new track", "Раскрывать на новом треке");
      p("Cover", "Обложка");
      p("Players only", "Только игроки");
      p("Armor and hands", "Броня и руки");
      p("Hide vanilla icons", "Скрыть ванильные иконки");
      p("Time bars", "Полоски времени");
      p("Bar colour", "Цвет полосок");
      p("Show", "Показывать");
      p("Background", "Фон");
      p("Opacity", "Непрозрачность");
      p("Arrange in chat", "Расставлять в чате");
      p("Layout", "Расположение");
      p("Durability", "Прочность");
      p("Hands", "Руки");
      p("Fit", "Масштаб");
      p("Darken", "Затемнение");
      p("Server", "Сервер");
      p("Background hue", "Оттенок фона");
      p("Background saturation", "Насыщенность фона");
      p("Background brightness", "Яркость фона");
      p("Contrast", "Контраст");
      p("Accent", "Акцент");
      p("Gradient", "Градиент");
      p("Hue", "Оттенок");
      p("Saturation", "Насыщенность");
      p("Brightness", "Яркость");
      p("Style", "Стиль");
      p("Scale", "Масштаб");
      p("Roundness", "Скругление");
      p("Animations", "Анимации");
      p("Blur world", "Размытие мира");
      p("Dim world", "Затемнение мира");
      p("Key", "Кнопка");
      p("Press", "Нажатие");
      p("Zoom", "Зум");
      p("Speed", "Скорость");
      p("Scroll", "Колесо мыши");
      p("Slow mouse", "Медленная мышь");
      p("Cinematic", "Кинематографично");
      p("Shift drag", "Перенос с Shift");
      p("Wheel", "Колесо");
      p("Smooth", "Плавность");
      p("Items", "Предметы");
      p("Every", "Каждые");
      p("Liquid Glass", "Жидкое стекло");
      p("Frost", "Матовость");
      p("Refraction", "Преломление");
      p("Edge", "Край");
      p("Dispersion", "Дисперсия");
      p("Highlight", "Блик");
      p("Light angle", "Угол света");
      p("Vibrancy", "Сочность");
      p("Tint", "Тонировка");
      p("Window", "Окно");
      p("Tab pill", "Выделение вкладки");
      p("Group boxes", "Карточки");
      p("Popups", "Всплывающие окна");
      p("From", "От");
      p("To", "На");
      p("Command", "Команда");
      p("Delay", "Задержка");
      p("Mode", "Режим");
      p("Hit color", "Цвет удара");
      p("Mobs", "Мобы");
      p("Strength", "Сила");
      p("Shimmer", "Мерцание");
      p("Toggle", "Включение");
      p("Hit", "Удар");
      p("Menu", "Меню");
      p("Sound files", "Файлы звуков");
      p("Volume", "Громкость");
      p("Pearls", "Жемчуг");
      p("Bows", "Луки и арбалеты");
      p("Tridents", "Трезубцы");
      p("Throwables", "Метательное");
      p("Flying pearls", "Летящий жемчуг");
      p("Path", "Траектория");
      p("Night", "Ночь");
      p("Caves", "Пещеры");
      p("Look", "Пресет");
      p("Warmth", "Теплота");
      p("Vignette", "Виньетка");
      p("Sharpen", "Резкость");
      p("Glow", "Свечение");
      p("FOV", "Угол обзора");
      p("Vertical", "По вертикали");
      p("Priority", "Приоритет");
      p("Click only", "Только с кликом");
      p("Players", "Игроки");
      p("Through walls", "Сквозь стены");
      p(
         "Aim trained on your own rotation",
         "Аим, обученный на твоей ротации"
      );
      p("Studio", "Студия");
      p("Open studio", "Открыть студию");
      p("New profile", "Новый профиль");
      p("Texture", "Живость");
      p("Preset", "Пресет");
      p("Activation", "Активация");
      p("Aim key", "Кнопка аима");
      p("Yield to mouse", "Уступать мышке");
      p("Stop stands", "Убрать стенды");
      v("On attack", "При атаке");
      v("On key", "По кнопке");
      p("Width", "Толщина");
      p("Fill", "Заливка");
      p("Spin", "Вращение");
      p("Fire", "Огонь");
      p("Lava", "Лава");
      p("Scoreboard", "Скорборд");
      p("Hurt shake", "Тряска от урона");
      p("View bobbing", "Покачивание камеры");
      p("Darkness", "Тьма");
      p("Blindness", "Слепота");
      p("Nausea", "Тошнота");
      p("Attack indicator", "Индикатор атаки");
      p("Effects", "Эффекты");
      p("Boss bar", "Боссбар");
      p("Bubbles", "Пузырьки воздуха");
      p("Glowing", "Подсветка");
      p("Rain", "Дождь");
      p("Pumpkin", "Тыква");
      p("Crits", "Криты");
      p("Predict", "Предугадывать");
      p("SprintReset", "Сброс спринта");
      p("Keep sprint", "Не сбрасывать спринт");
      p("Sprint reset", "Сброс спринта");
      p("Clear", "Очистить");
      p("Info", "Инфо");
      p("MaceSmash", "Удар булавой");
      p("Reaction", "Реакция");
      p("Range", "Дальность");
      p("Radius", "Радиус");
      p("Friend color", "Цвет друзей");
      p("Icon", "Иконка");
      p("Merge", "Объединять");
      p("Rarity colour", "Цвет редкости");
      p("Blur", "Размытие");
      p("Rounding", "Скругление");
      p("Shrink", "Меньше вдали");
      p("Health", "Здоровье");
      p("Self", "Себя");
      p("Menu key", "Кнопка меню");
      p("Friend key", "Кнопка друга");
      p("Season", "Сезон");
      p("Intensity", "Интенсивность");
      p("Particles", "Частицы");
      p("Ground cover", "Покров земли");
      p("Colour grade", "Цветокоррекция");
      p("Clouds", "Тучи");
      p("Cold", "Холод");
      p("Cumulus", "Облака");
      p("Sun rays", "Лучи солнца");
      p("Light shafts", "Свет в дымке");
      p("Cloud shadows", "Тени облаков");
      p("Sky", "Небо");
      p("Wetness", "Мокрость");
      p("Puddles", "Лужи");
      p("Reflections", "Отражения");
      p("Drops", "Капли");
      p("Rainfall", "Сила дождя");
      p("Lightning", "Молнии");
      p("Gloom", "Мрачность");
      p("Lens drops", "Капли на экране");
      p("Footprints", "Следы");
      p("Footprint time", "Время следов");
      p("Only under the sky", "Только под небом");
      p("Quality", "Качество");
      p("Frame limit", "Лимит кадров");
      p("No vsync", "Без VSync");
      p("No entity shadows", "Без теней сущностей");
      p("No clouds", "Без облаков");
      p("Fewer particles", "Меньше частиц");
      p("No biome blend", "Без смешивания биомов");
      p("No menu blur", "Без размытия меню");
      p("No improved transparency", "Без улучшенной прозрачности");
      p("Fewer far entities", "Меньше дальних сущностей");
      p("Light far players", "Лёгкие дальние игроки");
      p("Light from", "Облегчать дальше");
      p("Hide far displays", "Скрывать дальние дисплеи");
      p("Displays up to", "Дисплеи до");
      p("Fast leaves", "Быстрая листва");
      p("No smooth lighting", "Без мягкого освещения");
      p("Sprint on Ctrl", "Бег на Ctrl");
      p("Jump", "Прыжок");
      p("In client menu", "В меню клиента");
      p("Anti MultiActions", "Обход MultiActions");
      p("Config name", "Имя конфига");
      p("Player name", "Ник игрока");
      p("Name (optional)", "Название (необязательно)");
      p("none", "нет");
      p("Outline", "Обводка");
      p("Glow size", "Размер свечения");
      p("Animation", "Анимация");
      p("Health color", "Цвет по здоровью");
      p("Health bar", "Полоска здоровья");
      p("Item color", "Цвет предмета");
      p(
         "Players through walls: a glowing outline or a box",
         "Игроки сквозь стены: светящаяся обводка или куб"
      );
      p(
         "Friends turn see-through, with an outline and a glow",
         "Друзья становятся прозрачными, с обводкой и свечением"
      );
      p(
         "Invisible players show up see-through",
         "Невидимые игроки видны полупрозрачными"
      );
      p(
         "A soft aura of light around your hands",
         "Мягкая аура света вокруг рук"
      );
      p(
         "The blocks you pick, seen through walls",
         "Выбранные блоки сквозь стены"
      );
      p(
         "A circle on the ground where you jump",
         "Круг на земле там, где вы прыгнули"
      );
      p(
         "A soul rises from the ones you kill or whose totem you pop, or a glass copy of them shatters",
         "Душа взлетает из тех, кого вы убили или кому сбили тотем, или их стеклянная копия разбивается"
      );
      p(
         "Move, turn and resize your hands",
         "Положение, поворот и размер рук"
      );
      p(
         "See what is inside a shulker box by hovering it",
         "Содержимое шалкера при наведении"
      );
      p(
         "Takes everything out of the chests you open",
         "Забирает всё из открытых сундуков"
      );
      p(
         "Sorts the opened chest on a key",
         "Сортирует открытый сундук по кнопке"
      );
      p(
         "Takes the items on your list out of chests on a key and marks looted chests",
         "Забирает предметы из списка по кнопке и отмечает обобранные сундуки"
      );
      p(
         "Longer chat history, repeats merged, right click copies",
         "Длинная история чата, повторы склеиваются, ПКМ копирует"
      );
      p(
         "Sounds for toggles and hits. Your own go in jldlc/sounds",
         "Звуки модулей и ударов. Свои - в папку jldlc/sounds"
      );
      p("Notify", "Уведомления");
      p("Corner size", "Размер углов");
      p("Duration", "Длительность");
      p("On kill", "При убийстве");
      p("On totem pop", "При сносе тотема");
      p("Only my targets", "Только мои цели");
      p("Totem color", "Цвет тотема");
      p("Wings", "Крылья");
      p("Halo", "Нимб");
      p("Pieces", "Осколки");
      p("Sound", "Звук");
      v("Angel", "Ангел");
      v("Shards", "Острые");
      v("Cubes", "Кубики");
      p("Blocks", "Блоки");
      p("Block colors", "Цвета блоков");
      p("Limit", "Лимит");
      p(
         "Chosen mobs through walls, each in its colour",
         "Выбранные мобы сквозь стены, у каждого свой цвет"
      );
      p("Mob colors", "Цвета мобов");
      p("Only owned", "Только чьи-то");
      p("Mob color", "Цвет мобов");
      p(
         "Tags above players and mobs: name, health, armour",
         "Теги над игроками и мобами: ник, здоровье, броня"
      );
      p(
         "Arrows pointing at players and mobs around you",
         "Стрелки на игроков и мобов вокруг"
      );
      p("Click friend", "Друг по колёсику");
      p("Click range", "Дальность клика");
      p(
         "The friend key adds or removes the player you aim at. Off: it does nothing",
         "Кнопка друга (колёсико) добавляет или убирает игрока под прицелом. Выкл — ничего не делает"
      );
      p("Mob range", "Дальность мобов");
      p("Follow", "Бегает рядом");
      p("Pet mode", "Питомец");
      v("Shoulder", "На плече");
      v("Follow", "Бегает рядом");
      p("X", "X");
      p("Y", "Y");
      p("Z", "Z");
      p("Turn X", "Поворот X");
      p("Turn Y", "Поворот Y");
      p("Turn Z", "Поворот Z");
      p("Left mirrors right", "Левая как правая");
      p("Left X", "Левая X");
      p("Left Y", "Левая Y");
      p("Left Z", "Левая Z");
      p("Left size", "Размер левой");
      p("Left turn X", "Левая поворот X");
      p("Left turn Y", "Левая поворот Y");
      p("Left turn Z", "Левая поворот Z");
      p("Mace charge", "Заряд булавы");
      p("Only main hand", "Только в главной руке");
      p("Box color", "Цвет шалкера");
      p("Compact", "Компактно");
      p("Random", "Разброс");
      p("Auto close", "Закрывать сам");
      p("No hotbar", "Без хотбара");
      p("Order", "Порядок");
      p("Merge stacks", "Объединять стаки");
      p("Close chest", "Закрывать сундук");
      p("Mark chests", "Отмечать сундуки");
      p(
         "Farms the decorated pots in the End",
         "Автоматически фармит вазы в Энде"
      );
      p(
         "Loots the Warden town chests by their timers",
         "Лутает сундуки в городе Вардена по их таймерам"
      );
      p(
         "Chest timers at /warp warden",
         "Таймеры сундуков на /warp warden"
      );
      p(
         "Bots in this same client: their own accounts",
         "Боты в этом же клиенте: свои аккаунты"
      );
      p("Max vases", "Макс. ваз");
      p("Show route", "Показывать маршрут");
      p("Neuro walking", "Нейро-ходьба");
      p("Record and train", "Записать и обучить");
      p("Use brush", "Использовать кисть");
      p("Take speed", "Брать скорость");
      p("Save End", "Сейв Энд");
      p("Loot End", "Лут Энд");
      p("Teleport by", "Способ ТП");
      p("Warp name", "Название варпа");
      p("Home name", "Название хома");
      p("Max chests", "Макс. сундуков");
      p("Loot priority", "Приоритет лута");
      p("Loot delay", "Задержка лута");
      p("Save anarchy", "Анархия сейва");
      p("Loot anarchy", "Анархия лута");
      p("Hide timer", "Скрывать таймер");
      p("Solve captcha", "Решать капчу");
      v("Home", "Хом");
      v("Warp", "Варп");
      v("Low", "Низкий");
      v("Medium", "Средний");
      v("High", "Высокий");
      p(
         "Buys the items on your list at the /ah auction, cheapest lots first",
         "Скупает предметы из списка на аукционе /ah, самые дешёвые лоты"
      );
      p("Work", "Работа");
      p("Start", "Запустить");
      p("Stop", "Остановить");
      p("Item list", "Список предметов");
      p("Edit list", "Открыть список");
      p("Marks", "Отметки");
      p("Clear marks", "Снять отметки");
      p("Long history", "Длинная история");
      p("History", "История");
      p("Keep chat", "Не очищать чат");
      p("Merge repeats", "Склеивать повторы");
      p("Copy on right click", "Копировать ПКМ");
      p("Smooth tab list, chat and inventories", "Плавные таб, чат и инвентарь");
      p("Tab", "Таб");
      p("Chat", "Чат");
      p("Inventory", "Инвентарь");
      p("Through friends", "Сквозь друзей");
      p("Choose", "Выбрать");
      p("Mace after charge", "Булава после заряда");
      p("Mace while falling", "Булава в падении");
      p("Timed jump", "Прыжок в тайминг");
      p("Throw key", "Кнопка броска");
      p("Density", "Плотность");
      p("Transparency", "Прозрачность");
      p("Puffs", "Клубы");
      p("Height falloff", "Спад по высоте");
      p("Swirls", "Завихрения");
      p("Sunlight", "Свет солнца");
      p("Hide clouds", "Скрыть облака");
      p("Parts around you", "Расступается");
      p("From movement", "От движения");
      p("Health threshold", "Порог здоровья");
      p("Return item", "Возвращать предмет");
      p("Plain totems first", "Сначала обычные тотемы");
      p("Not while eating", "Не во время еды");
      p("Rotation", "Ротация");
      p("Speed from", "Скорость от");
      p("Speed to", "Скорость до");
      p("Spread", "Разброс");
      p("Return view", "Возврат взгляда");
      p("Swap to mace", "Свап на булаву");
      p("Swap back", "Вернуть слот");
      p("Strike height", "Высота удара");
      v("Client", "Клиентская");
      v("Silent", "Тихая");
      p("Smart swap", "Умное перемещение");
      p("From inventory", "Из инвентаря");
      p("Put back", "Возвращать");
      p("Return delay", "Задержка возврата");
      p("Save durability", "Беречь прочность");
      enPhrases.put("Цвет".hashCode(), "Color");
      enPhrases.put("Яркость".hashCode(), "Brightness");
      enPhrases.put("Размер".hashCode(), "Size");
      enPhrases.put("Скорость".hashCode(), "Speed");
      p("Wind charge", "Заряд ветра");
      p("God's aura", "Божья аура");
      p("Trap", "Трапка");
      p("Plast", "Пласт");
      p("Clear dust", "Явная пыль");
      p("Disorientation", "Дезориентация");
      p("Freeze snowball", "Снежок заморозка");
      p("Firecracker", "Хлопушка");
      p("Holy water", "Святая вода");
      p("Wrath potion", "Зелье гнева");
      p("Paladin potion", "Зелье паладина");
      p("Assassin potion", "Зелье ассасина");
      p("Radiation potion", "Зелье радиации");
      p("Sleeping potion", "Снотворное");
      p("Fireball", "Огненный шар");
      p("Dragon trap", "Драконья трапка");
      p("Dragon plast", "Драконий пласт");
      p("Explosive trap", "Взрывная трапка");
      p("Regular trap", "Обычная трапка");
      p("Stun", "Стан");
      p("Explosive thing", "Взрывная штучка");
      p("Freeze snowball HW", "Снежок заморозка HW");
      p("Jack o'Lantern", "Светильник Джека");
      p("XP bubble", "Пузырь опыта");
      p("Backpack level 1", "Рюкзак 1 уровня");
      p("Backpack level 2", "Рюкзак 2 уровня");
      p("Backpack level 3", "Рюкзак 3 уровня");
      p("Anti-flight", "Анти полет");
      p("XP scroll", "Свиток опыта");
      p(
         "Presets. Glass ones let the picture through",
         "Пресеты. Стеклянные пропускают картинку"
      );
      p(
         "Auto takes the theme's own. Or pick your colour",
         "Авто берёт цвет темы. Или выберите свой"
      );
      p("Custom theme", "Своя тема");
      p(
         "Your colours. Editing switches to it",
         "Ваши цвета. Изменение включает её"
      );
      p(
         "Every colour of the menu and the HUD. Editing switches to it",
         "Любой цвет меню и HUD. Изменение включает её"
      );
      p("From current", "Из текущей");
      p("Colours of", "Цвета для");
      p("Sidebar", "Боковая панель");
      p("Cards", "Карточки");
      p("Cards on hover", "Карточки при наведении");
      p("Borders", "Обводка");
      p("Fields and buttons", "Поля и кнопки");
      p("Fields on hover", "Поля при наведении");
      p("Switch track", "Дорожка переключателя");
      p("Switch knob", "Кружок переключателя");
      p("Text", "Текст");
      p("Secondary text", "Вторичный текст");
      p("Muted text", "Тусклый текст");
      p("Dividers", "Разделители");
      p("Hover", "Подсветка наведения");
      p("Shadow", "Тень");
      p("Accent 2", "Акцент 2");
      p("Bars", "Полоски");
      p("Fields", "Поля");
      v("Menu", "Меню");
      p("Reset", "Сброс");
      p("Wallpaper", "Обои");
      p(
         "Menu background. Add pictures with Folder, then Reload",
         "Фон меню. Добавьте картинки через «Папка» и нажмите «Обновить»"
      );
      p("Folder", "Папка");
      p("Reload", "Обновить");
      p(
         "Refraction over the picture and the world",
         "Преломление поверх картинки и мира"
      );
      p("Reset glass", "Сбросить стекло");
      p("Glass parts", "Стеклянные части");
      p("Which parts are glass", "Какие части из стекла");
      p("Interface", "Интерфейс");
      p(
         "Size, corners, motion, the game behind",
         "Размер, углы, анимации, игра на фоне"
      );
      p(
         "In the chat: drag parts to move, right drag to size",
         "В чате: тащите элементы, ПКМ — размер"
      );
      p("Edit layout", "Расставить");
      p("Watermark", "Ватермарка");
      p(
         "FPS, ping, TPS, speed and position, top centre",
         "FPS, пинг, TPS, скорость и координаты сверху"
      );
      p("Target", "Цель");
      p(
         "Who you hit or look at: health, armour, hands",
         "Кого бьёте или на кого смотрите: здоровье, броня, руки"
      );
      p(
         "Spotify, Yandex Music, a browser. Controls in the chat",
         "Spotify, Яндекс Музыка, браузер. Управление в чате"
      );
      p("Now", "Сейчас");
      p("Play / Pause", "Пуск / Пауза");
      p("Potions", "Зелья");
      p("Active effects and time left", "Активные эффекты и оставшееся время");
      p("Keybinds", "Бинды");
      p("Mines", "Шахты");
      p(
         "Modules with a key. Middle click a module to bind",
         "Модули с кнопкой. СКМ по модулю — назначить"
      );
      p("Cooldowns", "Кулдауны");
      p(
         "Pearls, chorus, wind charges",
         "Жемчуг, хорус, заряды ветра"
      );
      p(
         "ServerHelper item keys: item, count, cooldown, key",
         "Бинды ServerHelper: предмет, количество, кулдаун, кнопка"
      );
      p("Armor", "Броня");
      p(
         "Your armour and how much of it is left",
         "Ваша броня и её прочность"
      );
      p(
         "Modules, settings and binds under a name",
         "Модули, настройки и бинды под одним именем"
      );
      p(
         "Modules, settings and binds. Share one with a code",
         "Модули, настройки и бинды. Делитесь по коду"
      );
      p("Find a config by code", "Найти конфиг по коду");
      p("Options", "Настройки");
      p(
         "Auto-save writes the active config when the menu closes",
         "Автосохранение записывает активный конфиг при закрытии меню"
      );
      p("Files", "Файлы");
      p(
         "Plain JSON in jldlc/configs",
         "Обычный JSON в jldlc/configs"
      );
      p("Active", "Активный");
      p("Saved", "Сохранено");
      p("Open folder", "Открыть папку");
      p("Hotkeys", "Горячие клавиши");
      p(
         "Client functions on keys. One key can run many things",
         "Функции клиента на кнопках. Одна кнопка может делать несколько вещей"
      );
      p("New waypoint", "Новая метка");
      p(
         "Coordinates or Here. Tab moves, Enter adds",
         "Координаты или «Здесь». Tab — дальше, Enter — добавить"
      );
      p("Display", "Отображение");
      p("Markers in the world", "Метки в мире");
      p(
         "This world. Click one to edit",
         "Этот мир. Нажмите, чтобы изменить"
      );
      p("Add friend", "Добавить друга");
      p("Party", "Пати");
      p(
         "Your code: send it to a friend. Or invite theirs",
         "Ваш код: отправьте другу. Или пригласите по его коду"
      );
      p("Party members", "Участники пати");
      p(
         "Invites and who is in. Marks: the mark key",
         "Приглашения и состав. Метки: кнопка метки"
      );
      p("Party settings", "Настройки пати");
      p(
         "Marks. Double press: danger. Everything is end-to-end encrypted",
         "Метки. Двойное нажатие: опасность. Всё зашифровано"
      );
      p("Mark time", "Время метки");
      p("Sounds", "Звуки");
      p("Listen", "Прослушать");
      p("Mark", "Метка");
      p("Danger", "Опасность");
      p("Mark key", "Кнопка метки");
      p("Party mark", "Метка для пати");
      p("Friend's code", "Код друга");
      p(
         "By name. Or middle click a player in the world",
         "По нику. Или СКМ по игроку в мире"
      );
      p("Nearby", "Рядом");
      p(
         "Players around you. Click one to add or remove",
         "Игроки вокруг. Нажмите, чтобы добавить или убрать"
      );
      p(
         "Combat modules never go for friends",
         "Боевые модули не трогают друзей"
      );
      p(
         "Everywhere, by name. Hover one to remove it",
         "Везде, по нику. Наведите, чтобы удалить"
      );
      p("Show HUD", "Показать / скрыть HUD");
      p("Waypoint here", "Метка здесь");
      p("Light / dark theme", "Светлая / тёмная тема");
      p("Next theme", "Следующая тема");
      p("Next wallpaper", "Следующие обои");
      p("Play / pause music", "Музыка: пуск / пауза");
      p("Next track", "Следующий трек");
      p("Add / remove friend", "Добавить / убрать друга");
      p("Language", "Язык");
      p("Done", "Готово");
      p("Off", "Выкл");
      p("Unavailable", "Недоступно");
      p("Starting…", "Запуск…");
      p("Restarting…", "Перезапуск…");
      p("Nothing playing", "Ничего не играет");
      p("Playing", "Играет");
      p("Paused", "Пауза");
      p("Items", "Предметы");
      p("BPS", "Скорость (BPS)");
      p("Food preview", "Превью еды");
      p("Number", "Число");
      p("Profile", "Профиль");
      p("Aura profile", "Профиль ауры");
      v("Smart", "Умные");
      v("Random", "Рандом");
      v("Off", "Выкл");
      v("On", "Вкл");
      v("Hold", "Удержание");
      v("Toggle", "Переключение");
      v("Auto", "Авто");
      v("Full", "Полный");
      v("Back", "Сзади");
      v("Front", "Спереди");
      v("First person", "От первого лица");
      v("Soft", "Мягкий");
      v("Vivid", "Яркий");
      v("Warm", "Тёплый");
      v("Cold", "Холодный");
      v("Cinema", "Кино");
      v("Custom", "Свой");
      v("Classic", "Классика");
      v("Neuro1", "Нейро1");
      v("Weapons", "Оружие");
      v("Swords", "Мечи");
      v("Axes", "Топоры");
      v("Any", "Любое");
      v("Angle", "Угол");
      v("Distance", "Дистанция");
      v("Health", "Здоровье");
      v("Box", "Куб");
      v("Face", "Грань");
      v("Solid", "Сплошной");
      v("None", "Нет");
      v("Glass", "Стекло");
      v("Liquid", "Жидкое");
      v("Frosted", "Матовое");
      v("Dark", "Тёмный");
      v("Accent", "Акцент");
      v("Effect", "Эффект");
      v("Text", "Текст");
      v("Bar", "Полоска");
      v("Both", "Оба");
      v("Inline", "В строку");
      v("Above", "Сверху");
      v("Friends", "Друзья");
      v("Everyone", "Все");
      v("XP bottles", "Пузырьки опыта");
      v("Blocks", "Блоки");
      v("All", "Все");
      v("Active", "Активные");
      v("Row", "Строка");
      v("Column", "Столбец");
      v("Percent", "Проценты");
      v("Compact", "Компактный");
      v("Theme", "Тема");
      v("Own", "Свой");
      v("Always", "Всегда");
      v("On aim", "При наводке");
      v("Flat", "Плоский");
      v("Depth", "Объём");
      v("Fill", "Заполнить");
      v("Fit", "Вписать");
      v("Ghosts", "Призраки");
      v("Sparkles", "Искры");
      v("Ring", "Кольцо");
      v("Comets", "Кометы");
      v("Lightning", "Молния");
      v("Aurora", "Аврора");
      v("Nebula", "Туманность");
      v("Galaxy", "Галактика");
      v("Clouds", "Облака");
      v("Sakura", "Сакура");
      v("Ice", "Лёд");
      v("Violet", "Фиолет");
      v("Sunset", "Закат");
      v("Mint", "Мята");
      v("Crimson", "Алый");
      v("Gold", "Золото");
      v("Snow", "Снег");
      v("Mono", "Моно");
      v("Ocean", "Океан");
      v("Sky", "Небо");
      v("Lime", "Лайм");
      v("Rose", "Роза");
      v("World", "Мир");
      v("Celestial", "Селестиал");
      v("Bubble", "Пузырь");
      v("Twinkle", "Перезвон");
      v("Plain", "Обычный");
      v("Cosmos", "Космос");
      v("Neon", "Неон");
      v("Corners", "Углы");
      v("Type", "По типу");
      v("Name", "По названию");
      v("Count", "По количеству");
      v("Winter", "Зима");
      v("Spring", "Весна");
      v("Summer", "Лето");
      v("Autumn", "Осень");
      v("Rain", "Дождь");
      v("Low", "Низкое");
      v("Medium", "Среднее");
      v("High", "Высокое");
      v("Ultra", "Ультра");
      v("Monitor", "Монитор");
      v("Unlimited", "Без лимита");
      v("Game", "Как в игре");
      v("Jldlc Black", "Jldlc Чёрная");
      v("Jldlc White", "Jldlc Белая");
      v("Graphite", "Графит");
      v("Obsidian", "Обсидиан");
      v("Midnight", "Полночь");
      v("Frost", "Иней");
      v("Mist", "Туман");
      v("Crystal", "Кристалл");
      v("Neon Blue", "Синий неон");
      v("Emerald", "Изумруд");
      v("Arctic", "Арктика");
      v("Cyberpunk", "Киберпанк");
      v("Aquamarine", "Аквамарин");
      v("Royal", "Королевская");
      v("White", "Белая");
      enValues.put("Низкое".hashCode(), "Low");
      enValues.put("Среднее".hashCode(), "Medium");
      enValues.put("Высокое".hashCode(), "High");
      enValues.put("Ультра".hashCode(), "Ultra");
      alias(
         "AimAssist",
         "аим ассист аимбот аим помощь наводка прицел мышь мышка маус сенса легит"
      );
      alias(
         "NeuroAim",
         "нейро аим нейроаим нейросеть нейронка обучение стенды ротация тренер модель"
      );
      alias(
         "NeuroRotation",
         "нейро ротация нейросеть нейронка обучение студия стенды тренер модель боты майн энд варден"
      );
      alias(
         "KillAura",
         "киллаура килаура кил аура аура килка нейро ротация"
      );
      alias("TriggerBot", "триггербот триггер бот кликер автоудар");
      alias("AutoSwap", "автосвап свап тотем сфера вторая рука колесо");
      alias("NoFriendDamage", "друзья урон по друзьям");
      alias("AutoMace", "автобулава булава мейс мэйс смэш автомейс");
      alias("KeyPearl", "перл жемчуг эндер пёрл кипёрл");
      alias("AutoTotem", "автототем тотем бессмертия вторая рука");
      alias("AutoTool", "автотул инструмент кирка лопата топор копать");
      alias("AutoMine", "автошахта авто шахта копать руды майнер кирка анархия");
      alias(
         "AncientFarmer",
         "древние обломки незерит фарм обломков анциент динамит тнт полёт флай"
      );
      alias("XRay", "иксрей икс рей обломки древние незерит подсветка");
      alias("AutoSprint", "автоспринт спринт бег");
      alias(
         "DragonFly",
         "драгон флай драгонфлай флай полёт полет ускорение полёта фантайм"
      );
      alias(
         "GuiMove",
         "гуи мув гуимув инвмув инвентарь мув ходьба в инвентаре движение в меню"
      );
      alias("NoJumpDelay", "прыжок задержка прыжка ноу джамп");
      alias("NoRender", "норендер скрыть эффекты огонь");
      alias("Nametags", "неймтеги ники теги");
      alias("ItemESP", "итем есп предметы подписи");
      alias("TargetESP", "таргет есп цель эффект");
      alias(
         "Predictions",
         "предикты предсказания траектория арбалет лук жемчуг"
      );
      alias("Arrows", "стрелки указатели");
      alias("BlockOutline", "обводка блока аутлайн космос зима лава");
      alias("BlockESP", "блок есп блоки руды поиск блоков иксрей");
      alias(
         "PlayerESP",
         "плеер есп есп игроки обводка аутлайн коробка бокс"
      );
      alias("TransparentFriends", "прозрачные друзья призраки");
      alias("ShowInvisible", "невидимки невидимые показать невидимых");
      alias("JumpCircles", "джамп серклы круги прыжок кольца под ногами");
      alias(
         "SoulESP",
         "соул есп душа душа убийство килл эффект тотем стекло осколки ангел"
      );
      alias("ViewModel", "вьюмодел рука позиция рук руки");
      alias(
         "SwingAnimations",
         "анимации удара взмах свинг анимация руки булава заряд"
      );
      alias("ShaderHands", "шейдер руки руки свечение аура");
      alias("ShulkerPreview", "шалкер превью просмотр шалкера");
      alias("ChestStealer", "честстилер стилер сундук забрать всё");
      alias("ChestSorter", "сортировка сундука сортер");
      alias("ChestLooter", "лутер лут сундук обобрать");
      alias("ChatTweaks", "чат твикс история чата копировать");
      alias("HitColor", "цвет удара хит колор");
      alias("FullBright", "фулбрайт яркость гамма");
      alias("CustomTime", "время суток кастом тайм");
      alias(
         "Weather",
         "погода времена года сезоны зима весна лето осень снег дождь гроза молнии гром ливень тучи мокрая земля листопад сакура"
      );
      alias("VolumetricFog", "туман объёмный туман дым");
      alias(
         "ShaderSky",
         "шейдер скай небо шейдерное небо аврора туманность галактика закат облака звёзды sky"
      );
      alias("Shaders", "шейдеры цвета свечение");
      alias(
         "MotionBlur",
         "моушн блюр моушен блюр размытие в движении смаз блюр"
      );
      alias("ItemPhysics", "физика предметов");
      alias("Zoom", "зум приближение");
      alias(
         "Animations",
         "анимации анимация таб чат инвентарь плавно"
      );
      alias("FreeLook", "фрилук свободный обзор");
      alias("Structures", "структуры таймеры трапки");
      alias("FreeCam", "фрикам свободная камера");
      alias("FastUse", "фаст юз быстрое использование опыт");
      alias("ItemScroller", "итем скроллер перенос стаков");
      alias("AutoAccept", "автоакцепт принять тпа телепорт");
      alias(
         "AutoCollector",
         "автоколлектор коллектор автосбор аукцион ах автобай закупка фантайм"
      );
      alias(
         "AutoSell",
         "автосел автопродажа аукцион ах продать выставить лоты фантайм"
      );
      alias(
         "AuctionHelper",
         "аукцион хелпер ах поиск бинд цена подсветка лоты фантайм"
      );
      alias("AutoEnd", "автоэнд энд вазы кисть песок фарм");
      alias("AutoWarden", "автоварден варден сундуки город таймеры фарм");
      alias("WardenHelper", "варден таймер сундуков хелпер");
      alias("Bots", "боты бот аккаунты твинки фарм капча");
      alias("ClientSounds", "звуки клиента саунды");
      alias(
         "ServerHelper",
         "сервер хелпер донат предметы фантайм холиворлд риливорлд"
      );
      alias(
         "Optimization",
         "оптимизация фпс буст производительность лаги"
      );
      LocalizationPhrases.fill();
      BotModuleStrings.fill();
   }
}
