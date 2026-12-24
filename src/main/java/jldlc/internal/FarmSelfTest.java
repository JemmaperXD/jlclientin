package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.SetSetting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.ModuleManager;
import jldlc.modules.player.ChestLooter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public final class FarmSelfTest {
   private static int failures;
   private static BlockPos basePos;

   private FarmSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      ModuleManager module = Jldlc.getInstance().getModuleManager();
      if (i == 1) {
         command(arg, "gamemode creative");
         command(arg, "time set 6000");
         command(arg, "weather clear");
         checkLootLists();
         checkAnarchyRegistry();
         checkDescriptions(module);
         basePos = arg.player.blockPosition();
         command(arg, "setblock ~2 ~ ~4 minecraft:chest");
         command(arg, "setblock ~2 ~1 ~4 minecraft:chest");
         command(
            arg,
            "setblock ~2 ~1 ~3 minecraft:oak_wall_sign[facing=north]{front_text:{messages:[\"инвиз\",\"\",\"\",\"\"]}}"
         );
         command(arg, "setblock ~-2 ~ ~4 minecraft:chest");
         command(
            arg,
            "setblock ~-2 ~1 ~4 minecraft:oak_sign{front_text:{messages:[\"Сброс\",\"\",\"\",\"\"]}}"
         );
      }

      if (i == 20) {
         BlockPos pos = SignChestFinder.find(arg, basePos, "инвиз", "невидим");
         BlockPos pos2 = SignChestFinder.find(arg, basePos, "сброс");
         check("wall sign marks the chest it hangs on", basePos.offset(2, 1, 4).equals(pos), String.valueOf(pos));
         check(
            "standing sign marks the chest under it",
            basePos.offset(-2, 0, 4).equals(pos2),
            String.valueOf(pos2)
         );
      }

      if (i == 24) {
         Localization.set(AppLanguage.EN);
         openLootPicker(arg, module.get(AutoWarden.class).lootList());
      }

      if (i == 36) {
         snapshot(arg, "farm-loot-warden-en");
      }

      if (i == 37) {
         arg.setScreen(null);
         Localization.set(AppLanguage.RU);
         openLootPicker(arg, module.get(AutoEndModule.class).lootList());
      }

      if (i == 49) {
         snapshot(arg, "farm-loot-end-ru");
      }

      if (i == 50) {
         typeText(arg.screen, "талис");
      }

      if (i == 58) {
         snapshot(arg, "farm-loot-end-search");
         arg.setScreen(null);
      }

      if (i == 60 || i == 116) {
         Localization.set(i == 60 ? AppLanguage.RU : AppLanguage.EN);
         openGui(arg, "Player");
      }

      if (i == 70 || i == 126) {
         hoverCard(arg, AutoWarden.class);
      }

      if (i == 86) {
         snapshot(arg, "farm-tooltip-ru");
      }

      if (i == 87) {
         clickCard(arg, AutoWarden.class, 1);
      }

      if (i == 100) {
         snapshot(arg, "farm-card-ru");
      }

      if (i == 101) {
         clickCard(arg, ChestLooter.class, 1);
      }

      if (i == 112) {
         snapshot(arg, "farm-card-looter");
      }

      if (i == 142) {
         snapshot(arg, "farm-tooltip-en");
         arg.setScreen(null);
         Localization.set(AppLanguage.RU);
      }

      if (i == 146) {
         System.out.println("farm test: " + (failures == 0 ? "ALL PASSED" : failures + " FAILED"));
         return true;
      } else {
         return false;
      }
   }

   private static double[] cardPos(Minecraft arg, Class<? extends Module> class_) throws Exception {
      if (arg.screen instanceof ClickGuiScreen clickGuiScreen) {
         Field field = ClickGuiScreen.class.getDeclaredField("visible");
         field.setAccessible(true);

         for (Object obj : (List)field.get(clickGuiScreen)) {
            if (class_.isInstance(fieldValue(obj, "module"))) {
               float f = (Float)fieldValue(obj, "x") + 24.0F;
               float f2 = (Float)fieldValue(obj, "y") + 10.0F;
               float f3 = (Float)fieldValue(clickGuiScreen, "originX");
               float f4 = (Float)fieldValue(clickGuiScreen, "originY");
               float f5 = (Float)fieldValue(clickGuiScreen, "scale");
               return new double[]{f3 + f * f5, f4 + f2 * f5};
            }
         }

         System.out.println("farm test: no card for " + class_.getSimpleName());
         return null;
      } else {
         return null;
      }
   }

   private static void clickCard(Minecraft arg, Class<? extends Module> class_, int i) throws Exception {
      double[] ds = cardPos(arg, class_);
      if (ds != null) {
         arg.screen.mouseClicked(new MouseButtonEvent(ds[0], ds[1], new MouseButtonInfo(i, 0)), false);
      }
   }

   private static void hoverCard(Minecraft arg, Class<? extends Module> class_) throws Exception {
      double[] ds = cardPos(arg, class_);
      if (ds != null) {
         double d = arg.getWindow().getGuiScale();
         double d2 = ds[0] * d;
         double d3 = ds[1] * d;
         long l = arg.getWindow().handle();
         GLFWCursorPosCallback gLFWCursorPosCallback = GLFW.glfwSetCursorPosCallback(l, null);
         GLFW.glfwSetCursorPosCallback(l, gLFWCursorPosCallback);
         GLFW.glfwSetCursorPos(l, d2, d3);
         if (gLFWCursorPosCallback != null) {
            gLFWCursorPosCallback.invoke(l, d2, d3);
         }
      }
   }

   private static Object fieldValue(Object object, String string) throws Exception {
      for (Class clazz = object.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
         try {
            Field field = clazz.getDeclaredField(string);
            field.setAccessible(true);
            return field.get(object);
         } catch (NoSuchFieldException noSuchFieldException) {
         }
      }

      throw new NoSuchFieldException(string);
   }

   private static void openGui(Minecraft arg, String string) throws Exception {
      Field field = ClickGuiScreen.class.getDeclaredField("tabKey");
      field.setAccessible(true);
      field.set(null, string);

      for (String text : new String[]{"windowX", "windowY"}) {
         Field field2 = ClickGuiScreen.class.getDeclaredField(text);
         field2.setAccessible(true);
         field2.setFloat(null, Float.NaN);
      }

      arg.setScreen(new ClickGuiScreen());
   }

   private static void checkLootLists() {
      List list2 = List.of(LootItemCatalog.WARDEN_DEFAULTS);
      List list3 = List.of(LootItemCatalog.END_DEFAULTS);
      check("warden list has 57 lines", list2.size() == 57, String.valueOf(list2.size()));
      check("end list has 59 lines", list3.size() == 59, String.valueOf(list3.size()));
      checkPick("elytra", new ItemStack(Items.ELYTRA), true, true);
      checkPick("netherite boots", new ItemStack(Items.NETHERITE_BOOTS), true, true);
      checkPick("enchanted apple", new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), true, true);
      checkPick(
         "tyrant talisman", namedItem(Items.TOTEM_OF_UNDYING, "[★] Талисман Тирана"), true, true
      );
      checkPick(
         "fury talisman: End only",
         namedItem(Items.TOTEM_OF_UNDYING, "[★] Талисман Ярости"),
         false,
         true
      );
      checkPick("mace head: End only", new ItemStack(Items.HEAVY_CORE), false, true);
      checkPick("hydra sphere", namedItem(Items.PLAYER_HEAD, "[★] Сфера Гидры"), true, true);
      checkPick(
         "trap (scrap with the cage cast)",
         loreItem(Items.NETHERITE_SCRAP, "[★] Трапка", "Каст: Нерушимая клетка"),
         true,
         true
      );
      check(
         "a trap is not netherite scrap",
         !LootItemCatalog.picked(
            loreItem(Items.NETHERITE_SCRAP, "[★] Трапка", "Каст: Нерушимая клетка"),
            Set.of("netherite_scrap")
         ),
         ""
      );
      check(
         "plain scrap is netherite scrap",
         LootItemCatalog.picked(new ItemStack(Items.NETHERITE_SCRAP), Set.of("netherite_scrap")),
         ""
      );
      ItemStack stack = loreItem(Items.TNT, "[★] Блэк", "Способен взорвать обсидиан");
      check(
         "black TNT is black, not white or plain",
         LootItemCatalog.picked(stack, Set.of("black_tnt"))
            && !LootItemCatalog.picked(stack, Set.of("white_tnt", "tnt")),
         ""
      );
      check(
         "plain TNT is plain TNT",
         LootItemCatalog.picked(new ItemStack(Items.TNT), Set.of("tnt"))
            && !LootItemCatalog.picked(new ItemStack(Items.TNT), Set.of("white_tnt", "black_tnt")),
         ""
      );
      checkPick("lockpick", namedItem(Items.TRIPWIRE_HOOK, "[★] Отмычка к Сферам"), true, true);
      checkPick(
         "dragon skin",
         loreItem(
            Items.PAPER,
            "[★] Драконий скин",
            "Нажмите, чтобы получить Драконий скин"
         ),
         true,
         true
      );
      checkPick(
         "fly modifier",
         loreItem(Items.FEATHER, "[⚡] Модификатор полёта", "Доступ к /fly"),
         true,
         true
      );
      checkPick("golden carrot", new ItemStack(Items.GOLDEN_CARROT), true, true);
      checkPick("fermented eye", new ItemStack(Items.FERMENTED_SPIDER_EYE), true, true);
      check("a plain totem is no line", !LootItemCatalog.known(new ItemStack(Items.TOTEM_OF_UNDYING)), "");
      check("dirt is no line", !LootItemCatalog.known(new ItemStack(Items.DIRT)), "");
      check("a plain feather is no line", !LootItemCatalog.known(new ItemStack(Items.FEATHER)), "");
      check(
         "the Russian name in Russian",
         LootItemCatalog.byId("talisman_tyrant").name.equals("Талисман Тирана"),
         ""
      );
   }

   private static void checkPick(String string, ItemStack arg, boolean bl, boolean bl2) {
      boolean flag = LootItemCatalog.picked(arg, Set.of(LootItemCatalog.WARDEN_DEFAULTS));
      boolean flag2 = LootItemCatalog.picked(arg, Set.of(LootItemCatalog.END_DEFAULTS));
      check(string, flag == bl && flag2 == bl2, "warden=" + flag + " end=" + flag2);
   }

   private static ItemStack namedItem(Item arg, String string) {
      ItemStack stack = new ItemStack(arg);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(string));
      return stack;
   }

   private static ItemStack loreItem(Item arg, String string, String string2) {
      ItemStack stack = namedItem(arg, string);
      stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(string2))));
      return stack;
   }

   private static void checkAnarchyRegistry() {
      Object obj = new Object();
      Object obj2 = new Object();
      Object obj3 = new Object();
      Object obj4 = new Object();
      Object obj5 = new Object();
      check("1st in", AnarchySlotRegistry.enter(obj, "an238"), "");
      check("2nd in", AnarchySlotRegistry.enter(obj2, "/an238"), "");
      check("3rd in", AnarchySlotRegistry.enter(obj3, "238"), "");
      check("4th waits", !AnarchySlotRegistry.enter(obj4, "an238"), "");
      check("4th is first in line", AnarchySlotRegistry.position(obj4) == 1, String.valueOf(AnarchySlotRegistry.position(obj4)));
      check(
         "5th waits behind it",
         !AnarchySlotRegistry.enter(obj5, "an238") && AnarchySlotRegistry.position(obj5) == 2,
         ""
      );
      check("another anarchy is free", AnarchySlotRegistry.hasRoom("an239", obj5), "");
      check("one leaves for the loot", AnarchySlotRegistry.enter(obj, "an239"), "");
      check("the 5th still waits (the 4th was first)", !AnarchySlotRegistry.enter(obj5, "an238"), "");
      check("the 4th goes in", AnarchySlotRegistry.enter(obj4, "an238"), "");
      check("the 5th is next now", AnarchySlotRegistry.position(obj5) == 1, String.valueOf(AnarchySlotRegistry.position(obj5)));
      AnarchySlotRegistry.leave(obj2);
      check("the 5th goes in after a log-off", AnarchySlotRegistry.enter(obj5, "an238"), "");
      check(
         "three there",
         AnarchySlotRegistry.count("an238", null) == 3,
         String.valueOf(AnarchySlotRegistry.count("an238", null))
      );

      for (Object obj6 : new Object[]{obj, obj2, obj3, obj4, obj5}) {
         AnarchySlotRegistry.leave(obj6);
      }

      check(
         "typed hop parsed",
         "238".equals(AnarchyJoinQueue.anarchy("an 238"))
            && "238".equals(AnarchyJoinQueue.anarchy("/AN238")),
         ""
      );
      check(
         "other command is no hop",
         AnarchyJoinQueue.anarchy("home") == null && AnarchyJoinQueue.anarchy("ah 238") == null,
         ""
      );
      check("own account in", AnarchyJoinQueue.allow("an238"), "");
      check(
         "two bots join it",
         AnarchySlotRegistry.enter(obj, "an238") && AnarchySlotRegistry.enter(obj2, "an238"),
         ""
      );
      check(
         "a 3rd bot waits behind the own account",
         !AnarchySlotRegistry.enter(obj3, "an238"),
         ""
      );
      AnarchySlotRegistry.leave(obj);
      AnarchySlotRegistry.leave(obj2);
      AnarchySlotRegistry.enter(obj, "an240");
      AnarchySlotRegistry.enter(obj2, "an240");
      AnarchySlotRegistry.enter(obj3, "an240");
      check(
         "own account's typed hop to a full anarchy is held back",
         !AnarchyJoinQueue.allow("an240"),
         ""
      );
      check(
         "typing it again cancels the wait",
         !AnarchyJoinQueue.allow("an240") && AnarchySlotRegistry.position(AnarchySlotRegistry.MAIN) == 0,
         ""
      );

      for (Object obj7 : new Object[]{obj, obj2, obj3, AnarchySlotRegistry.MAIN}) {
         AnarchySlotRegistry.leave(obj7);
      }
   }

   private static void checkDescriptions(ModuleManager moduleManager) {
      Localization.set(AppLanguage.RU);
      int i2 = 0;

      for (Module module2 : moduleManager.getModules()) {
         String text = Localization.t(module2.getDescription());
         boolean flag = text.chars().anyMatch(i -> i >= 1024 && i <= 1279);
         if (!flag) {
            i2++;
            System.out
               .println(
                  "farm test: no Russian description for "
                     + module2.getName()
                     + ": "
                     + text
               );
         }
      }

      check("every module described in Russian", i2 == 0, i2 + " in English");
   }

   private static void check(String string, boolean bl, String string2) {
      if (!bl) {
         failures++;
      }

      System.out
         .println(
            "farm test "
               + (bl ? "PASS " : "FAIL ")
               + string
               + (!bl && !string2.isEmpty() ? " (" + string2 + ")" : "")
         );
   }

   private static void openLootPicker(Minecraft arg, SetSetting setSetting) throws Exception {
      openGui(arg, "Player");
      Method method = ClickGuiScreen.class.getDeclaredMethod("openPicker", SetSetting.class);
      method.setAccessible(true);
      method.invoke(arg.screen, setSetting);
   }

   private static void typeText(Screen arg, String string) {
      if (arg != null) {
         for (char ch : string.toCharArray()) {
            arg.charTyped(new CharacterEvent(ch, 0));
         }
      }
   }

   private static void command(Minecraft arg, String string) {
      arg.getConnection().sendCommand(string);
   }

   private static void snapshot(Minecraft arg, String string) {
      System.out
         .println("self test " + string + " @ " + arg.getFps() + " fps");
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
