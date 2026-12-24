package jldlc.modules.player;

import jldlc.internal.BotDriver;
import jldlc.internal.HudManager;
import jldlc.internal.Icons;
import jldlc.internal.KeyCodes;
import jldlc.internal.Localization;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.entity.player.Input;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public abstract class BotModule extends Module {
   protected BotDriver driver;

   public BotModule(String string, String string2, Category category) {
      super(string, string2, category);
   }

   public void attachBot(BotDriver arg) {
      this.driver = arg;
   }

   public boolean isBotInstance() {
      return this.driver != null;
   }

   public void setBotRunning(boolean bl) {
      this.setEnabledSilently(bl);
   }

   @Override
   public void setEnabled(boolean bl) {
      if (this.driver != null) {
         this.setEnabledSilently(bl);
      } else {
         super.setEnabled(bl);
      }
   }

   protected LocalPlayer getPlayer() {
      return this.mc.player;
   }

   protected ClientLevel getWorld() {
      return this.mc.level;
   }

   protected ClientPacketListener getNetworkHandler() {
      return this.mc.getConnection();
   }

   protected MultiPlayerGameMode getInteractionManager() {
      return this.mc.gameMode;
   }

   protected boolean isNotInWorld() {
      return this.mc.player == null || this.mc.level == null;
   }

   protected boolean heldByHuman(KeyMapping arg) {
      if (this.driver != null) {
         return this.driver.heldByHuman(arg);
      } else if (arg != null && this.mc.getWindow() != null) {
         try {
            return KeyCodes.isPhysicallyDown(this.mc, arg);
         } catch (RuntimeException runtimeException) {
            return false;
         }
      } else {
         return false;
      }
   }

   protected void silenceMovement() {
      Options options = this.mc.options;
      LocalPlayer player = this.mc.player;
      if (options != null && player != null) {
         options.keyUp.setDown(false);
         options.keyDown.setDown(false);
         options.keyLeft.setDown(false);
         options.keyRight.setDown(false);
         options.keyJump.setDown(false);
         options.keySprint.setDown(false);
         if (player.isSprinting()) {
            player.setSprinting(false);
         }
      }
   }

   protected boolean isMovementSilent() {
      LocalPlayer player = this.mc.player;
      if (player != null && player.input != null) {
         Input playerInput = player.input.keyPresses;
         return !player.isSprinting()
            && !playerInput.forward()
            && !playerInput.backward()
            && !playerInput.left()
            && !playerInput.right()
            && !playerInput.jump()
            && !playerInput.sprint();
      } else {
         return false;
      }
   }

   protected void notifyUser(String string, boolean bl) {
      string = Localization.t(string);
      if (this.driver != null) {
         this.driver.report(this.getName() + ": " + string, bl);
      } else {
         try {
            HudManager.alert(this.getName(), string, Icons.INFO, bl);
         } catch (Throwable throwable) {
         }
      }
   }
}
