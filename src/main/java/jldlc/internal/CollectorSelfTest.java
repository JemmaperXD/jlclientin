package jldlc.internal;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jldlc.Jldlc;
import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.Module;
import jldlc.modules.player.AutoCollector;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;

public final class CollectorSelfTest {
   private static final List<List<ShopOffer>> appleOffers = new ArrayList<>();
   private static final List<List<ShopOffer>> totemOffers = new ArrayList<>();
   public static final List<String> purchases = new ArrayList<>();
   public static int clickCount;
   private static int searchCount;
   private static int startTick;

   private CollectorSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) throws Exception {
      if (i == 1) {
         setupAuction(arg);
      }

      if (i == 10) {
         for (CollectorItemRule pdr2 : CollectorCatalog.items()) {
            pdr2.setActive(
               pdr2.name().equals("Золотое яблоко")
                  || pdr2.name().equals("Тотем бессмертия")
            );
         }

         for (String text : new String[]{"windowX", "windowY"}) {
            Field field = ClickGuiScreen.class.getDeclaredField(text);
            field.setAccessible(true);
            field.setFloat(null, Float.NaN);
         }

         arg.setScreen(new ClickGuiScreen());
      }

      if (i == 20) {
         AutoCollectorPanel.open();
      }

      if (i == 40) {
         screenshot(arg, "collector-editor");
         arg.setScreen(null);
      }

      if (i == 60) {
         Module module = findCollectorModule();
         module.setEnabled(true);

         for (Setting setting : module.getSettings()) {
            if (setting instanceof ActionButtonsSetting actionButtonsSetting && actionButtonsSetting.getName().equals("Work")) {
               actionButtonsSetting.buttons().get(0).action().run();
            }
         }

         startTick = i;
      }

      if (i == 220) {
         snapshotAuction(arg);
      }

      if (startTick > 0 && arg.screen instanceof PauseScreen) {
         arg.setScreen(null);
      }

      if (i > 60 && i % 100 == 0) {
         System.out
            .println(
               "collector test t="
                  + i
                  + " apples="
                  + countItem(arg, Items.GOLDEN_APPLE)
                  + " totems="
                  + countItem(arg, Items.TOTEM_OF_UNDYING)
                  + " clicks="
                  + clickCount
                  + " searches="
                  + searchCount
            );
      }

      boolean flag = countItem(arg, Items.GOLDEN_APPLE) >= 16
         && countItem(arg, Items.TOTEM_OF_UNDYING) >= 1
         && arg.screen == null
         && AutoCollector.collecting() == null;
      if (startTick > 0 && (flag || i > 2460)) {
         for (String text2 : purchases) {
            System.out.println("collector bought " + text2);
         }

         boolean flag2 = purchases.size() == 2
            && purchases.contains("golden_apple x16 @50")
            && purchases.contains("totem_of_undying x1 @200");
         System.out
            .println(
               "collector test "
                  + (flag2 ? "PASS" : "FAIL")
                  + " in "
                  + (i - startTick) / 20.0
                  + " s, clicks="
                  + clickCount
                  + " searches="
                  + searchCount
            );
         findCollectorModule().setEnabled(false);
         return true;
      } else {
         return false;
      }
   }

   private static Module findCollectorModule() {
      for (Module module : Jldlc.getInstance().getModuleManager().getModules()) {
         if (module.getName().equals("AutoCollector")) {
            return module;
         }
      }

      throw new IllegalStateException("no AutoCollector");
   }

   private static int countItem(Minecraft arg, Item arg2) {
      int i = 0;

      for (int i2 = 0; i2 < 41; i2++) {
         ItemStack stack = arg.player.getInventory().getItem(i2);
         if (stack.is(arg2)) {
            i += stack.getCount();
         }
      }

      return i;
   }

   private static void setupAuction(Minecraft arg) {
      arg.options.pauseOnLostFocus = false;
      appleOffers.clear();
      appleOffers.add(
         List.of(new ShopOffer(Items.GOLDEN_APPLE, 16, 100, false), new ShopOffer(Items.GOLDEN_APPLE, 8, 90, false), new ShopOffer(Items.DIAMOND, 1, 5, false))
      );
      appleOffers.add(List.of(new ShopOffer(Items.GOLDEN_APPLE, 16, 80, false), new ShopOffer(Items.GOLDEN_APPLE, 64, 10, false)));
      appleOffers.add(List.of(new ShopOffer(Items.GOLDEN_APPLE, 16, 50, false), new ShopOffer(Items.GOLDEN_APPLE, 16, 120, false)));
      totemOffers.clear();
      totemOffers.add(List.of(new ShopOffer(Items.TOTEM_OF_UNDYING, 1, 5, true), new ShopOffer(Items.TOTEM_OF_UNDYING, 1, 300, false)));
      totemOffers.add(List.of(new ShopOffer(Items.TOTEM_OF_UNDYING, 1, 200, false)));
      purchases.clear();
      arg.getSingleplayerServer()
         .execute(
            () -> arg.getSingleplayerServer()
               .getCommands()
               .getDispatcher()
               .register(
                  (LiteralArgumentBuilder)Commands.literal("ah")
                     .then(
                        Commands.literal("search")
                           .then(
                              Commands.argument("q", StringArgumentType.greedyString())
                                 .executes(
                                    commandContext -> {
                                       ServerPlayer player = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
                                       searchCount++;
                                       String text = StringArgumentType.getString(commandContext, "q");
                                       Object obj = text.toLowerCase().contains("яблоко")
                                          ? appleOffers
                                          : (text.toLowerCase().contains("тотем") ? totemOffers : new ArrayList());
                                       openAuction(player, text, (List<List<ShopOffer>>)obj);
                                       return 1;
                                    }
                                 )
                           )
                     )
               )
         );
      arg.getConnection().sendCommand("gamemode survival");
      arg.getConnection().sendCommand("clear @s");
   }

   public static void openAuction(ServerPlayer arg, String string, List<List<ShopOffer>> list) {
      arg.level()
         .getServer()
         .execute(
            () -> arg.openMenu(
               new SimpleMenuProvider(
                  (i, argxx, arg2) -> new FakeAuctionMenu(i, argxx, string, list), Component.literal("Аукционы » " + string)
               )
            )
         );
   }

   public static ItemStack auctionStack(ShopOffer arg) {
      ItemStack stack = new ItemStack(arg.item(), arg.count());
      stack.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.literal(" "),
               Component.literal(
                  "§6$ Цeнa: §e" + String.format("%,d", arg.price() * arg.count()).replace(',', ' ')
               ),
               Component.literal("§7Продавец: Seller")
            )
         )
      );
      if (arg.glint()) {
         stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      }

      return stack;
   }

   public static ItemStack namedStack(Item arg, String string) {
      ItemStack stack = new ItemStack(arg);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(string));
      return stack;
   }

   private static void snapshotAuction(Minecraft arg) {
      screenshot(arg, "collector-auction");
   }

   private static void screenshot(Minecraft arg, String string) {
      System.out.println("self test " + string);
      Screenshot.grab(
         arg.gameDirectory,
         "jldlc-" + string + ".png",
         arg.getMainRenderTarget(),
         1,
         argx -> System.out.println("" + argx.getString())
      );
   }
}
