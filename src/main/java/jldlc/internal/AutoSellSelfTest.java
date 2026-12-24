package jldlc.internal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.component.DataComponents;

public final class AutoSellSelfTest {
   private static final String talismanTitle = "§6[★] §eТалисман Крушителя";
   private static final String appleTitle = "§fЗолотое яблоко";
   private static final List<String> searchQueries = Collections.synchronizedList(new ArrayList<>());
   private static final List<String> soldEntries = Collections.synchronizedList(new ArrayList<>());
   private static int startTick;

   private AutoSellSelfTest() {
   }

   static boolean tick(Minecraft arg, int i) {
      if (i == 1) {
         arg.options.pauseOnLostFocus = false;
         arg.getConnection().sendCommand("gamemode survival");
         setupTestServer(arg);
      }

      Module module = Jldlc.getInstance().getModuleManager().getByName("AutoSell");
      if (i == 40) {
         for (Setting setting : module.getSettings()) {
            if (setting instanceof BoolSetting boolSetting && setting.getName().equals("Из сундуков")) {
               boolSetting.set(false);
            }
         }

         module.setEnabled(true);
         startTick = i;
      }

      if (startTick > 0 && i > startTick + 5 && (!module.isEnabled() || i > startTick + 1800)) {
         System.out.println("auc test searches: " + searchQueries);
         System.out.println("auc test sold: " + soldEntries);
         boolean flag = searchQueries.contains("талисман крушителя")
            && searchQueries.contains("золотое яблоко")
            && soldEntries.contains("talisman 949")
            && soldEntries.contains("apple16 909")
            && !module.isEnabled();
         System.out
            .println(
               "auc test "
                  + (flag ? "PASS" : "FAIL")
                  + " in "
                  + (i - startTick) / 20.0
                  + " s"
            );
         module.setEnabled(false);
         return true;
      } else {
         return false;
      }
   }

   private static void setupTestServer(Minecraft arg) {
      arg.getSingleplayerServer()
         .execute(
            () -> {
               IntegratedServer integratedServer = arg.getSingleplayerServer();
               CommandDispatcher commandDispatcher = integratedServer.getCommands().getDispatcher();
               commandDispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ah")
                        .then(
                           Commands.literal("search")
                              .then(Commands.argument("q", StringArgumentType.greedyString()).executes(commandContext -> {
                                 ServerPlayer var1x = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
                                 String var2x = StringArgumentType.getString(commandContext, "q");
                                 searchQueries.add(var2x);
                                 System.out.println("auc test: ah search " + var2x);
                                 openAuctionMenu(var1x, var2x);
                                 return 1;
                              }))
                        ))
                     .then(
                        Commands.literal("sell")
                           .then(
                              Commands.argument("price", StringArgumentType.word())
                                 .executes(
                                    commandContext -> {
                                       ServerPlayer var1x = ((CommandSourceStack)commandContext.getSource()).getPlayerOrException();
                                       String var2x = StringArgumentType.getString(commandContext, "price");
                                       ItemStack var3x = var1x.getMainHandItem();
                                       String text = var3x.is(Items.TOTEM_OF_UNDYING)
                                          ? "talisman"
                                          : (
                                             var3x.is(Items.GOLDEN_APPLE)
                                                ? "apple" + var3x.getCount()
                                                : var3x.getItem().toString()
                                          );
                                       soldEntries.add(text + " " + var2x);
                                       System.out
                                          .println(
                                             "auc test: ah sell "
                                                + var2x
                                                + " ("
                                                + text
                                                + ")"
                                          );
                                       var1x.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                                       var1x.sendSystemMessage(
                                          Component.literal(
                                             "§aВы успешно выставили предмет на продажу"
                                          )
                                       );
                                       return 1;
                                    }
                                 )
                           )
                     )
               );
               ServerPlayer player = integratedServer.getPlayerList().getPlayerByName(arg.player.getName().getString());
               player.getInventory().clearContent();
               player.getInventory().setItem(9, createNamedStack(Items.TOTEM_OF_UNDYING, "§6[★] §eТалисман Крушителя", 1));
               player.getInventory().setItem(14, createNamedStack(Items.GOLDEN_APPLE, "§fЗолотое яблоко", 16));
               integratedServer.getPlayerList().sendPlayerPermissionLevel(player);
            }
         );
   }

   private static void openAuctionMenu(ServerPlayer arg, String string) {
      ArrayList list = new ArrayList();
      if (string.contains("талисман")) {
         for (int i3 : new int[]{5000, 1200, 1000, 1300}) {
            list.add(createAuctionEntry(Items.TOTEM_OF_UNDYING, "§6[★] §eТалисман Крушителя", 1, i3));
         }
      } else if (string.contains("яблоко")) {
         list.add(createAuctionEntry(Items.GOLDEN_APPLE, "§fЗолотое яблоко", 16, 800));
         list.add(createAuctionEntry(Items.GOLDEN_APPLE, "§fЗолотое яблоко", 8, 480));
         list.add(createAuctionEntry(Items.GOLDEN_APPLE, "§fЗолотое яблоко", 16, 1120));
      }

      arg.level().getServer().execute(() -> arg.openMenu(new SimpleMenuProvider((i, argxx, arg2) -> {
         SimpleContainer simpleInventory = new SimpleContainer(54);

         for (int i2 = 0; i2 < list.size(); i2++) {
            simpleInventory.setItem(i2, (ItemStack)list.get(i2));
         }

         return new ChestMenu(MenuType.GENERIC_9x6, i, argxx, simpleInventory, 6) {
            public void clicked(int i, int j, ClickType argx, Player arg2x) {
               this.broadcastChanges();
               this.sendAllDataToRemote();
            }

            public ItemStack quickMoveStack(Player arg, int ix) {
               return ItemStack.EMPTY;
            }
         };
      }, Component.literal("Аукционы » " + string))));
   }

   private static ItemStack createAuctionEntry(Item arg, String string, int i, int j) {
      ItemStack stack = createNamedStack(arg, string, i);
      stack.set(
         DataComponents.LORE,
         new ItemLore(
            List.of(
               Component.literal(" "),
               Component.literal("§6$ Цeнa: §e" + String.format("%,d", j).replace(',', ' ')),
               Component.literal("§7Продавец: Seller")
            )
         )
      );
      return stack;
   }

   private static ItemStack createNamedStack(Item arg, String string, int i) {
      ItemStack stack = new ItemStack(arg, i);
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(string));
      return stack;
   }
}
