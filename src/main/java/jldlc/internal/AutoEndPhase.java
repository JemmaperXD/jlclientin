package jldlc.internal;


public enum AutoEndPhase {
   RESTOCK_AND_DUMP("Сброс лута и пополнение"),
   TELEPORT_TO_LOOT("Телепорт на Анархию Лута"),
   WARPING_TO_LOOT_BASE("ТП на базу (Лут)"),
   ENTER_PORTAL("Прыгаем в портал"),
   RUN_TO_FARM_COORDS("Бежим на координаты фарма"),
   FARMING("Поиск ваз"),
   LOOTING_VASE("Ломаем вазу и ждем лут"),
   FARMING_SAND("Поиск подозрительного песка"),
   BRUSHING_SAND("Очистка песка кистью"),
   LOOTING_SAND("Ждем лут с песка"),
   CHECK_PVP_COOLDOWN("Ждем спадения КД"),
   TELEPORT_TO_SAVE("Телепорт на Анархию Сейва"),
   WARPING_TO_SAVE_BASE("ТП на базу (Сейв)"),
   ESCAPING("Убегаем от опасности");

   public final String label;

   private AutoEndPhase(String string2) {
      this.label = string2;
   }
}
