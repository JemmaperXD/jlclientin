package jldlc.internal;


public final class LocalizationPhrases {
   private LocalizationPhrases() {
   }

   static void fill() {
      registerModuleDescriptions();
      registerSettingPhrases();
      registerEnumLabels();
   }

   private static void registerModuleDescriptions() {
      Localization.p(
         "Hits whoever is in your crosshair at the right moment: vanilla timing, predicted crits, sprint reset, never friends",
         "Бьёт того, кто под прицелом, в нужный момент: ванильный тайминг, предикт критов, сброс спринта, друзей не трогает"
      );
      Localization.p(
         "Mace smash on the right tick of your fall: predicts the fall, turns onto the target and takes the mace",
         "Удар булавой в нужный тик падения: предугадывает падение, доводит прицел до цели и сам берёт булаву"
      );
      Localization.p(
         "Smooth aim help with a weapon in hand: the neural model turns like a real hand, never onto friends",
         "Плавная помощь в наводке с оружием в руке: нейро-модель доводит как живая рука, друзей не трогает"
      );
      Localization.p(
         "Puts a totem in the offhand when health drops to the threshold and gives the old item back afterwards",
         "Берёт тотем во вторую руку, когда здоровье падает до порога, а потом возвращает прежний предмет"
      );
      Localization.p(
         "Sprints while you walk forward, strafing too, works with TriggerBot's sprint reset",
         "Бег при ходьбе вперёд, и со стрейфом тоже, не мешает сбросу спринта TriggerBot"
      );
      Localization.p(
         "Faster /fly flight: 40 b/s without inertia, 25 b/s up and down on jump and sneak",
         "Ускоряет полёт по /fly: 40 б/с без инерции, 25 б/с вверх и вниз на пробел и шифт"
      );
      Localization.p(
         "Timers over traps and plasts until they disappear, and a boss bar countdown while you are inside one",
         "Таймеры над трапками и пластами до исчезновения, а внутри — отсчёт в боссбаре"
      );
      Localization.p(
         "Faster right click while held: XP bottles, blocks or everything",
         "Быстрый ПКМ при удержании: пузырьки опыта, блоки или всё подряд"
      );
      Localization.p(
         "Fast stack moving: Shift + drag over slots, or the mouse wheel over an item",
         "Быстрый перенос стаков: Shift + проведение по слотам или колесо мыши над предметом"
      );
      Localization.p(
         "Sorts the opened chest on a key: merges stacks, then lays them out by type, name or count",
         "Сортирует открытый сундук по кнопке: объединяет стаки и раскладывает по типу, названию или количеству"
      );
      Localization.p(
         "Accepts teleport requests by itself: from friends only or from everyone",
         "Сам принимает запросы на телепорт: только от друзей или от всех"
      );
      Localization.p(
         "Sells your inventory on the /ah auction a little under the market by itself, can take items from nearby chests",
         "Сам продаёт инвентарь на аукционе /ah чуть ниже рынка, может брать вещи из ближних сундуков"
      );
      Localization.p(
         "Highlights the cheapest /ah lots. Middle click a lot to bind it, the search key looks it up",
         "Подсвечивает самые дешёвые лоты /ah. СКМ по лоту запоминает его, кнопка поиска ищет его"
      );
      Localization.p(
         "Keys for FunTime, HolyWorld and ReallyWorld donate items: uses them straight from the inventory, plus a potion wheel",
         "Бинды на донат-предметы FunTime, HolyWorld и ReallyWorld: использует прямо из инвентаря, плюс колесо зелий"
      );
      Localization.p(
         "Farms ancient debris in flight: blows up TNT and digs out what the blast reveals",
         "Автоматически фармит древние обломки в режиме полёта: взрывает динамит и выкапывает найденное"
      );
      Localization.p(
         "Highlights ancient debris revealed by TNT blasts",
         "Подсвечивает найденные древние обломки при взрыве динамита"
      );
      Localization.p(
         "Hold a key to look around with the camera while your player keeps facing and running the same way",
         "По кнопке камера осматривается вокруг, а игрок продолжает смотреть и бежать в ту же сторону"
      );
      Localization.p(
         "Hides the screen effects and HUD parts you pick: fire, darkness, nausea, scoreboard, boss bars and more",
         "Скрывает выбранные эффекты и части HUD: огонь, тьму, тошноту, скорборд, боссбары и другое"
      );
      Localization.p(
         "Tags over dropped items: icon, name and count, one tag for a pile of the same item",
         "Подписи над выпавшими предметами: иконка, название и количество, одинаковые рядом — одной подписью"
      );
      Localization.p(
         "A glowing effect on your current target: ghosts, sparkles, a ring, comets or lightning",
         "Светящийся эффект на текущей цели: призраки, искры, кольцо, кометы или молния"
      );
      Localization.p(
         "Shows where pearls, potions, arrows and tridents will fly and land, other players' pearls too",
         "Показывает, куда полетят и упадут жемчуг, зелья, стрелы и трезубцы, в том числе чужой жемчуг"
      );
      Localization.p(
         "Arrows around the crosshair pointing at nearby players, friends in their own colour",
         "Стрелки вокруг прицела на ближайших игроков, друзья — своим цветом"
      );
      Localization.p(
         "Swing animations for the held item, the mace shows its smash charge",
         "Анимации взмаха для предмета в руке, булава показывает заряд удара"
      );
      Localization.p(
         "Brighter nights and caves: lifts only the dark places or everything at once",
         "Светлее ночью и в пещерах: осветляет только тёмные места или всё сразу"
      );
      Localization.p(
         "Light shader look: richer colour, soft glow, a sharper image and a vignette, from presets or your own",
         "Лёгкие шейдеры: сочные цвета, мягкое свечение, чёткая картинка и виньетка, пресеты или свои настройки"
      );
      Localization.p(
         "Dropped items lie flat on the ground and tumble through the air",
         "Выпавшие предметы лежат плашмя на земле и кувыркаются в полёте"
      );
      Localization.p(
         "Smooth zoom on a key: the wheel zooms further, the mouse slows down with it",
         "Плавный зум по кнопке: колесом можно приблизить сильнее, мышь замедляется вместе с ним"
      );
      Localization.p(
         "Sounds for toggles and hits. Your own go in jldlc/sounds",
         "Звуки модулей и ударов. Свои — в папку jldlc/sounds"
      );
      Localization.p(
         "Shows saturation on the hunger bar",
         "Показывает насыщение на полоске голода"
      );
      Localization.p(
         "Wet ground after rain: puddles with reflections, ripples and footprints",
         "Мокрая земля после дождя: лужи с отражениями, рябь и следы"
      );
   }

   private static void registerSettingPhrases() {
      Localization.p("Toward target", "К цели");
      Localization.p("Away from target", "От цели");
      Localization.p("Naked", "Голые");
      Localization.p("Invisible", "Невидимые");
      Localization.p("Armored", "В броне");
      Localization.p("Instant hit", "Мгновенный удар");
      Localization.p(
         "Your own trained rotation for AutoMine, AutoEnd and AutoWarden",
         "Твоя обученная ротация для AutoMine, AutoEnd и AutoWarden"
      );
      Localization.p("Search key", "Поиск по биндy");
      Localization.p("No Thorns", "Без шипов");
      Localization.p("Unbreaking 5 only", "Только Прочность 5");
      Localization.p("Protection 5 only", "Только Защита 5");
      Localization.p("Depth Strider 3 only", "Только Подводная ходьба 3");
      Localization.p("Full durability only", "Только полная прочность");
      Localization.p("Price per item", "Цена за штуку");
      Localization.p("Highlight cheapest total", "Подсветка общего минимума");
      Localization.p("Searches per minute", "Поисков в минуту");
      Localization.p("Under market", "Ниже рынка");
      Localization.p("Enchant similarity", "Схожесть чар");
      Localization.p("Hotbar too", "Хотбар тоже");
      Localization.p("From chests", "Из сундуков");
      Localization.p("Min strike height", "Мин. высота удара");
      Localization.p("Max strike height", "Макс. высота удара");
      Localization.p("Notifications", "Уведомления");
      Localization.p(
         "Client notices: party, friends, modules",
         "Сообщения клиента: пати, друзья, модули"
      );
      Localization.p(
         "Stretched resolution: change the screen's width with a slider",
         "Растяг экрана: ширина картинки меняется ползунком"
      );
      Localization.p("Ratio", "Соотношение");
      Localization.alias(
         "AspectRatio",
         "аспект ратио растяг растянуть соотношение сторон ширина экрана стретч"
      );
      Localization.p("Sensitivity", "Чувствительность");
      Localization.p("Aim away from target", "Наводка: от цели");
      Localization.p("Aim max speed", "Наводка: макс. скорость");
      Localization.p("Aim only while moving", "Наводка только в движении");
      Localization.p("Aim reaction", "Наводка: реакция");
      Localization.p("Aim smooth", "Наводка: плавность");
      Localization.p("Aim toward target", "Наводка: к цели");
      Localization.p("Aim yield to mouse", "Наводка: уступать мышке");
      Localization.p("Loot anarchy no.", "Анка лута");
      Localization.p("TNT from the stash", "Динамит со склада");
      Localization.p("Hub command", "Команда хаба");
      Localization.p("Carrots from the stash", "Морковь со склада");
      Localization.p("Fire resistance from the stash", "Огнестойкость со склада");
      Localization.p("Area search mode", "Режим поиска территории");
      Localization.p("Stacks before the stash", "Стаков до склада");
      Localization.p(
         "Sells the inventory on the auction under the market by itself",
         "Сам продаёт инвентарь на аукционе ниже рынка"
      );
      Localization.p("Neuro mining", "Нейро-копание");
      Localization.p("Wheel item 1", "Предмет колеса 1");
      Localization.p("Wheel item 2", "Предмет колеса 2");
      Localization.p("Wheel item 3", "Предмет колеса 3");
      Localization.p(
         "Speeds the mouse up towards the target and slows it down away from it",
         "Ускоряет мышь к цели и замедляет от неё"
      );
      Localization.p("Threshold", "Порог");
      Localization.p("Chat coordinates", "Координаты из чата");
      Localization.p("Mine profile", "Профиль копания");
      Localization.p("Walk profile", "Профиль ходьбы");
      Localization.p(
         "Puts on netherite or diamond armour at once, swaps a breaking piece for a repaired one",
         "Сразу надевает незеритовую или алмазную броню, меняет ломающуюся на починенную"
      );
      Localization.p("Swap below durability", "Менять при прочности до");
      Localization.p("From bundles", "Из мешков");
      Localization.p("Keep elytra", "Не снимать элитры");
      Localization.alias(
         "AutoArmor",
         "автоброня броня авто армор надеть броню незерит алмаз мешок"
      );
      Localization.p(
         "Swaps the chestplate and the elytra on one key, uses a firework on the other",
         "Меняет нагрудник и элитры по одной кнопке, запускает фейерверк по другой"
      );
      Localization.p("Swap key", "Кнопка свапа");
      Localization.p("Firework key", "Кнопка фейерверка");
      Localization.p(
         "Bind the keys in its settings", "Назначь кнопки в настройках"
      );
      Localization.p("No fireworks", "Нет фейерверков");
      Localization.alias(
         "ElytraSwap",
         "элитры элитра свап элитр нагрудник крылья фейерверк феерверк"
      );
      Localization.p(
         "Hides your nickname everywhere on your screen: chat, tab, scoreboard, nametags, HUD",
         "Скрывает твой ник везде на экране: чат, таб, скорборд, ники над головой, HUD"
      );
      Localization.p("Fake name", "Подменный ник");
      Localization.p("Friends too", "И друзей");
      Localization.p("Friends' name", "Ник друзей");
      Localization.alias("NameProtect", "нейм протект скрыть ник защита ника стрим");
      Localization.p(
         "The words of the song you are listening to appear in the world in front of you or right on your screen",
         "Слова песни, которую ты слушаешь, красиво появляются в мире перед тобой или прямо на экране"
      );
      Localization.p("Anchor", "Привязка");
      Localization.p("Screen X", "Позиция X");
      Localization.p("Screen Y", "Позиция Y");
      Localization.p("Cover color", "Цвет обложки");
      Localization.p("Song title", "Название песни");
      Localization.p("Sync offset", "Сдвиг текста");
      Localization.alias(
         "Lyrics",
         "лирика слова песни текст песни музыка караоке трек спотифай яндекс музыка"
      );
   }

   private static void registerEnumLabels() {
      Localization.v("Totem", "Тотем");
      Localization.v("EnchTotem", "Зачар. тотем");
      Localization.v("Sphere", "Сфера");
      Localization.v("Smooth", "Плавная");
      Localization.v("Static", "Статичная");
      Localization.v("Down", "Вниз");
      Localization.v("Poke", "Тычок");
      Localization.v("SelfBack", "На себя");
      Localization.v("ToBack", "Назад");
      Localization.v("Block", "Блок");
      Localization.v("Break", "Излом");
      Localization.v("Slant", "Наклон");
      Localization.v("Screen", "На экране");
   }
}
