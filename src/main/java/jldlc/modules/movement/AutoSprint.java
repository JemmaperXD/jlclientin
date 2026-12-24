package jldlc.modules.movement;

import jldlc.internal.InputHold;
import jldlc.internal.KeyCodes;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.combat.KeyPearl;
import jldlc.modules.player.ServerHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

public class AutoSprint extends Module {
   private static final int MIN_FOOD_LEVEL = 7;
   private static AutoSprint instance;
   private boolean sprintPressed;
   private boolean toggleInitiated;

   public AutoSprint() {
      super("AutoSprint", "Sprints while you walk forward", Category.MOVEMENT);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static boolean wants(Minecraft arg, LocalPlayer arg2) {
      Options options = arg.options;
      return (arg2.getFoodData().getFoodLevel() >= 7 || arg2.getAbilities().mayfly)
         && KeyCodes.isPhysicallyDown(arg, options.keyUp)
         && !KeyCodes.isPhysicallyDown(arg, options.keyDown)
         && !options.keyShift.isDown();
   }

   @Override
   protected void onDisable() {
      this.restoreSprint(this.mc);
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (arg.screen == null && !InputHold.anyHeld() && !ServerHelper.busy() && !KeyPearl.busy()) {
         if (!player.isSpectator() && !player.isPassenger() && wants(arg, player)) {
            this.applySprint(arg.options);
         } else {
            this.restoreSprint(arg);
         }
      }
   }

   private void applySprint(Options arg) {
      KeyMapping keyBinding = arg.keySprint;
      if ((Boolean)arg.toggleSprint().get()) {
         if (!keyBinding.isDown()) {
            keyBinding.setDown(true);
            this.toggleInitiated = true;
         }
      } else {
         keyBinding.setDown(true);
      }

      this.sprintPressed = true;
   }

   private void restoreSprint(Minecraft arg) {
      if (this.sprintPressed) {
         this.sprintPressed = false;
         if (arg != null && arg.options != null && arg.getWindow() != null) {
            KeyMapping keyBinding = arg.options.keySprint;
            if ((Boolean)arg.options.toggleSprint().get()) {
               if (this.toggleInitiated && keyBinding.isDown()) {
                  keyBinding.setDown(true);
               }
            } else {
               keyBinding.setDown(KeyCodes.isPhysicallyDown(arg, keyBinding));
            }

            this.toggleInitiated = false;
         } else {
            this.toggleInitiated = false;
         }
      }
   }
}
