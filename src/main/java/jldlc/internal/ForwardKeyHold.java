package jldlc.internal;

import jldlc.modules.movement.AutoSprint;
import java.lang.reflect.Field;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ForwardKeyHold {
   private static final Field serverSprintField = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_3919",
      "Z"
   );
   private static int holdDepth;
   private static int sprintRestoreTicks;
   private boolean held;
   private boolean wasSprinting;

   public static boolean anyHeld() {
      return holdDepth > 0;
   }

   public static boolean serverSprinting(LocalPlayer arg) {
      return MappedFieldAccess.getBoolean(serverSprintField, arg, arg.isSprinting());
   }

   public boolean isHeld() {
      return this.held;
   }

   public void hold(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (!this.held) {
         this.wasSprinting = player.isSprinting() || MappedFieldAccess.getBoolean(serverSprintField, player, false);
         holdDepth++;
      }

      arg.options.keyUp.setDown(false);
      this.held = true;
   }

   public void release(Minecraft arg) {
      if (this.held) {
         this.held = false;
         holdDepth = Math.max(0, holdDepth - 1);
         if (arg != null && arg.options != null && arg.player != null) {
            KeyMapping keyBinding = arg.options.keyUp;
            keyBinding.setDown(KeyCodes.isPhysicallyDown(arg, keyBinding));
            LocalPlayer player = arg.player;
            if (this.wasSprinting
               && !AutoSprint.active()
               && !(Boolean)arg.options.toggleSprint().get()
               && !arg.options.keySprint.isDown()
               && canResumeSprint(arg, player)) {
               arg.options.keySprint.setDown(true);
               sprintRestoreTicks = 2;
            }

            this.wasSprinting = false;
         } else {
            this.wasSprinting = false;
         }
      }
   }

   public static void settle(Minecraft arg) {
      if (sprintRestoreTicks > 0 && --sprintRestoreTicks <= 0) {
         if (arg.options != null && arg.getWindow() != null && !(Boolean)arg.options.toggleSprint().get()) {
            arg.options.keySprint.setDown(KeyCodes.isPhysicallyDown(arg, arg.options.keySprint));
         }
      }
   }

   public static boolean canResumeSprint(Minecraft arg, LocalPlayer arg2) {
      return arg.options.keyUp.isDown()
         && !arg.options.keyDown.isDown()
         && !arg2.isShiftKeyDown()
         && !arg2.isUsingItem()
         && !arg2.horizontalCollision
         && !arg2.isInWater()
         && !arg2.isFallFlying()
         && !arg2.hasEffect(MobEffects.BLINDNESS)
         && (arg2.getFoodData().getFoodLevel() > 6 || arg2.getAbilities().mayfly);
   }
}
