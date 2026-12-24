package jldlc.internal;

import jldlc.gui.screens.AltManagerScreen;

public class AltLoginFeedback implements AltLoginListener {
   private final AltManagerScreen this$0;

   public AltLoginFeedback(AltManagerScreen altManagerScreen) {
      this.this$0 = altManagerScreen;
   }

   public void stage(String string) {
      if (this.this$0.loginHandle != null) {
         this.this$0.toast(string, this.this$0.background.accent);
      }
   }

   public void done(String string) {
      this.this$0.loginHandle = null;
      this.this$0.toast(Localization.s("You are ", "Вы вошли как ") + string, 7268256);
   }

   public void failed(String string) {
      this.this$0.loginHandle = null;
      this.this$0.toast(string, 16747146);
   }
}
