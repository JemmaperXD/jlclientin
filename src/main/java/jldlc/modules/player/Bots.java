package jldlc.modules.player;

import jldlc.bot.BotScreen;
import jldlc.config.settings.BoolSetting;
import jldlc.modules.Category;
import jldlc.modules.Module;

public class Bots extends Module {
   private final BoolSetting oqn = this.add(new BoolSetting("Solve captcha", true));

   public Bots() {
      super("Bots", "Extra bot accounts for farming", Category.PLAYER);
   }

   public boolean solvesCaptcha() {
      return this.oqn.get();
   }

   @Override
   public boolean isAction() {
      return true;
   }

   @Override
   public boolean isMaintenance() {
      return false;
   }

   @Override
   public void toggle() {
      if (!this.isMaintenance()) {
         if (this.mc.screen instanceof BotScreen) {
            this.mc.setScreen(null);
         } else {
            this.mc.setScreen(new BotScreen());
         }
      }
   }
}
