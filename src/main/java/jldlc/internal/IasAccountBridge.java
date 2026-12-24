package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import ru.vidtu.ias.IAS;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.account.MicrosoftAccount;
import ru.vidtu.ias.account.OfflineAccount;
import ru.vidtu.ias.auth.LoginData;
import ru.vidtu.ias.config.IASStorage;
import ru.vidtu.ias.screen.AccountScreen;

public final class IasAccountBridge {
   private IasAccountBridge() {
   }

   public static boolean disabled() {
      return IAS.disabled();
   }

   public static List<AccountEntry> accounts() {
      ArrayList list = new ArrayList();

      for (Account account : IASStorage.ACCOUNTS) {
         list.add(new AccountEntry(account.name(), account.uuid(), account.skin(), account instanceof MicrosoftAccount, account));
      }

      return list;
   }

   public static boolean addOffline(String string) {
      for (Account account : IASStorage.ACCOUNTS) {
         if (account instanceof OfflineAccount && account.name().equalsIgnoreCase(string)) {
            return false;
         }
      }

      IASStorage.ACCOUNTS.add(new OfflineAccount(string, OfflineAccount.uuid(string)));
      save();
      return true;
   }

   public static void remove(AccountEntry arg) {
      IASStorage.ACCOUNTS.remove(arg.handle());
      save();
   }

   public static void save() {
      try {
         IAS.disclaimersStorage();
         IAS.saveStorage();
      } catch (Throwable throwable) {
         System.out.println("IAS can't save the accounts: " + throwable);
      }
   }

   public static void openOriginal(Screen arg) {
      Minecraft.getInstance().setScreen(new AccountScreen(arg));
   }

   public static void login(AccountEntry arg, AltLoginListener arg2) {
      Account account = (Account)arg.handle();
      IasLoginHandler jyq2 = new IasLoginHandler(arg2);
      if (!account.canLogin()) {
         String text = account.name();
         jyq2.success(new LoginData(text, OfflineAccount.uuid(text), "ias:offline", false), false);
      } else {
         IAS.executor().execute(() -> {
            try {
               account.login(jyq2, () -> {});
            } catch (Throwable var3x) {
               jyq2.error(var3x);
            }
         });
      }
   }
}
