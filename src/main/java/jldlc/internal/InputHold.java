package jldlc.internal;

import java.lang.reflect.Field;
import net.minecraft.world.entity.player.Input;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

public final class InputHold {
   private static final Field LAST_SENT_INPUT_FIELD = MappedFieldAccess.find(
      LocalPlayer.class,
      "net.minecraft.class_746",
      "field_54156",
      "Lnet/minecraft/class_10185;"
   );
   private static int holdDepth;
   private final ForwardKeyHold sprintRestorer = new ForwardKeyHold();
   private final boolean strict;
   private boolean held;
   private boolean wasSneaking;
   private boolean wasSprinting;

   public InputHold() {
      this(false);
   }

   public InputHold(boolean bl) {
      this.strict = bl;
   }

   public boolean idle(LocalPlayer arg) {
      return this.strict ? inputIdle(arg, true) : serverIdle(arg);
   }

   public static boolean serverIdle(LocalPlayer arg) {
      return inputIdle(arg, false);
   }

   private static boolean inputIdle(LocalPlayer arg, boolean bl) {
      if (ForwardKeyHold.serverSprinting(arg)) {
         return false;
      } else {
         Object obj = arg.input.keyPresses;
         if (LAST_SENT_INPUT_FIELD != null) {
            try {
               obj = LAST_SENT_INPUT_FIELD.get(arg);
            } catch (RuntimeException | IllegalAccessException illegalAccessException) {
            }
         }

         return bl && obj instanceof Input playerInput
            ? !playerInput.forward() && !playerInput.backward() && !playerInput.left() && !playerInput.right() && !playerInput.jump() && !playerInput.sprint()
            : Input.EMPTY.equals(obj);
      }
   }

   public static boolean still(LocalPlayer arg) {
      double d = arg.getX() - arg.xo;
      double d2 = arg.getZ() - arg.zo;
      return arg.onGround() && d * d + d2 * d2 < 9.0E-4;
   }

   public static Input lastSent(LocalPlayer arg) {
      if (LAST_SENT_INPUT_FIELD != null) {
         try {
            if (LAST_SENT_INPUT_FIELD.get(arg) instanceof Input playerInput) {
               return playerInput;
            }
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
         }
      }

      return arg.input.keyPresses;
   }

   public boolean isHeld() {
      return this.held;
   }

   public static boolean anyHeld() {
      return holdDepth > 0;
   }

   public void hold(Minecraft arg) {
      Options options = arg.options;

      for (KeyMapping keyBinding : movementKeys(options)) {
         keyBinding.setDown(false);
      }

      KeyMapping keyBinding2 = options.keyShift;
      if (this.strict) {
         PacketGateManager.sneakOk(true);
      } else if ((Boolean)options.toggleCrouch().get()) {
         if (keyBinding2.isDown()) {
            keyBinding2.setDown(true);
            this.wasSneaking = true;
         }
      } else {
         keyBinding2.setDown(false);
      }

      KeyMapping keyBinding3 = options.keySprint;
      if ((Boolean)options.toggleSprint().get()) {
         if (keyBinding3.isDown()) {
            keyBinding3.setDown(true);
            this.wasSprinting = true;
         }
      } else {
         keyBinding3.setDown(false);
      }

      this.sprintRestorer.hold(arg);
      if (!this.held) {
         holdDepth++;
      }

      this.held = true;
   }

   public void release(Minecraft arg) {
      if (this.held) {
         this.held = false;
         holdDepth = Math.max(0, holdDepth - 1);
         if (this.strict) {
            PacketGateManager.sneakOk(false);
         }

         if (arg != null && arg.options != null && arg.getWindow() != null) {
            Options options = arg.options;

            for (KeyMapping keyBinding : movementKeys(options)) {
               keyBinding.setDown(KeyCodes.isPhysicallyDown(arg, keyBinding));
            }

            KeyMapping keyBinding2 = options.keyShift;
            if (!this.strict) {
               if ((Boolean)options.toggleCrouch().get()) {
                  if (this.wasSneaking && !keyBinding2.isDown()) {
                     keyBinding2.setDown(true);
                  }
               } else {
                  keyBinding2.setDown(KeyCodes.isPhysicallyDown(arg, keyBinding2));
               }
            }

            this.wasSneaking = false;
            KeyMapping keyBinding3 = options.keySprint;
            if ((Boolean)options.toggleSprint().get()) {
               if (this.wasSprinting && !keyBinding3.isDown()) {
                  keyBinding3.setDown(true);
               }
            } else {
               keyBinding3.setDown(KeyCodes.isPhysicallyDown(arg, keyBinding3));
            }

            this.wasSprinting = false;
            this.sprintRestorer.release(arg);
         } else {
            this.wasSneaking = false;
            this.wasSprinting = false;
            this.sprintRestorer.release(arg);
         }
      }
   }

   private static KeyMapping[] movementKeys(Options arg) {
      return new KeyMapping[]{arg.keyUp, arg.keyDown, arg.keyLeft, arg.keyRight, arg.keyJump, arg.keyUse};
   }
}
