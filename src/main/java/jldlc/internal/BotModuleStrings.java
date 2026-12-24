package jldlc.internal;


public final class BotModuleStrings {
   private BotModuleStrings() {
   }

   static void fill() {
      Localization.p(
         "Goes round the anarchies' auto-mines, waits for the best one to refresh and clears it, with trips to your stash anarchy",
         "Обходит анархии, ждёт обновления лучшей авто-шахты и выкапывает её, сам ходит на анку склада"
      );
      Localization.p(
         "Breaks the decorated pots in the End (and brushes suspicious sand), keeps only the items picked in its Loot list",
         "Бьёт вазы в Энде (и чистит кистью подозрительный песок), забирает только предметы из своего списка лута"
      );
      Localization.p(
         "Loots the Warden town chests by their timers, takes only the items picked in its Loot list",
         "Лутает сундуки в городе Вардена по их таймерам, забирает только предметы из своего списка лута"
      );
      Localization.p(
         "Opens the bot window: extra accounts in this client running AutoEnd, AutoWarden or AutoMine, at most 3 of them on one anarchy",
         "Открывает окно ботов: свои аккаунты в этом же клиенте с AutoEnd, AutoWarden или AutoMine, не больше 3 на одной анке"
      );
      Localization.p(
         "Clean timers over the Warden town chests at /warp warden, the server's own can be hidden",
         "Аккуратные таймеры над сундуками города Вардена на /warp warden, серверные можно скрыть"
      );
      Localization.p("Loot list", "Список лута");
      Localization.p("Common mines", "Обычные шахты");
      Localization.p("Mythic mines", "Мифические шахты");
      Localization.p("Legendary mines", "Легендарные шахты");
      Localization.p("Break prediction", "Предикт ломания");
      Localization.p("Inventory full - to the save", "Инвентарь полон - на сейв");
      Localization.p("Chests done - to the save", "Сундуки собраны - на сейв");
      Localization.p("No invisibility - to the save", "Нет невидимости - на сейв");
      Localization.p(
         "No invisibility at the base - waiting",
         "Нет невидимости на базе - ждём"
      );
      Localization.p("No food - to the save", "Нет еды - на сейв");
      Localization.p("Died - to the save", "Смерть - на сейв");
      Localization.p("Warden nearby - leaving", "Варден рядом - уходим");
      Localization.p(
         "Three of ours on the save already - waiting in line",
         "На сейве уже 3 наших - ждём очереди"
      );
      Localization.p(
         "Every loot anarchy is taken - waiting in line",
         "Все анки лута заняты - ждём очереди"
      );
      Localization.p(
         "The teleport into the city failed - trying another anarchy",
         "Не телепортировало в город - пробуем другую анку"
      );
   }
}
