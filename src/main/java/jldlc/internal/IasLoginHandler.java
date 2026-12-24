package jldlc.internal;

import java.util.concurrent.CompletableFuture;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import ru.vidtu.ias.IASMinecraft;
import ru.vidtu.ias.auth.LoginData;
import ru.vidtu.ias.auth.handlers.LoginHandler;
import ru.vidtu.ias.utils.exceptions.FriendlyException;

public final class IasLoginHandler implements LoginHandler {
   private final AltLoginListener screen;
   private final Minecraft client = Minecraft.getInstance();

   IasLoginHandler(AltLoginListener arg) {
      this.screen = arg;
   }

   public boolean cancelled() {
      return false;
   }

   public void stage(String string, Object... objects) {
      String text = Component.translatable(string, objects).getString();
      this.client.execute(() -> this.screen.stage(text));
   }

   public CompletableFuture<String> password() {
      return CompletableFuture.failedFuture(new IllegalStateException("password"));
   }

   public void success(LoginData loginData, boolean bl) {
      if (bl) {
         IasAccountBridge.save();
      }

      this.client.execute(() -> this.screen.stage(Component.translatable("ias.login.services").getString()));
      IASMinecraft.account(this.client, loginData).thenRunAsync(() -> this.screen.done(loginData.name()), this.client).exceptionally(throwable -> {
         this.error(throwable);
         return null;
      });
   }

   public void error(Throwable throwable) {
      String text;
      if ((!(throwable instanceof IllegalStateException) || !"password".equals(throwable.getMessage()))
         && (
            !(throwable.getCause() instanceof IllegalStateException)
               || !"password".equals(throwable.getCause().getMessage())
         )) {
         FriendlyException friendlyException = FriendlyException.friendlyInChain(throwable);
         text = friendlyException != null
            ? Component.translatable(friendlyException.key()).getString()
            : String.valueOf(throwable.getMessage() != null ? throwable.getMessage() : throwable);
      } else {
         text = Localization.s(
            "This account has a password: sign in through IAS",
            "У аккаунта есть пароль: войдите через IAS"
         );
      }

      System.out.println("IAS login failed: " + throwable);
      this.client.execute(() -> this.screen.failed(text));
   }
}
