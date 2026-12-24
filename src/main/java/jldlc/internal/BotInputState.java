package jldlc.internal;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public final class BotInputState {
   private static final Minecraft CLIENT = Minecraft.getInstance();
   private boolean active;
   private boolean needRelease;
   private boolean forward;
   private boolean back;
   private boolean left;
   private boolean right;
   private boolean jump;
   private boolean sneak;
   private boolean sprint;
   private boolean attack;
   private boolean use;
   private int attackClicks;
   private int useClicks;
   private double lookX;
   private double lookY;

   public boolean isActive() {
      return this.active;
   }

   public void setActive(boolean bl) {
      if (!bl && this.active) {
         this.release();
         this.needRelease = true;
      }

      this.active = bl;
   }

   public void setMovement(boolean bl, boolean bl2, boolean bl3, boolean bl4, boolean bl5, boolean bl6, boolean bl7) {
      this.forward = bl;
      this.back = bl2;
      this.left = bl3;
      this.right = bl4;
      this.jump = bl5;
      this.sneak = bl6;
      this.sprint = bl7;
   }

   public void setMouse(boolean bl, boolean bl2) {
      if (bl && !this.attack) {
         this.attackClicks++;
      }

      if (bl2 && !this.use) {
         this.useClicks++;
      }

      this.attack = bl;
      this.use = bl2;
   }

   public void addLook(double d, double e) {
      this.lookX += d;
      this.lookY += e;
   }

   void release() {
      this.forward = false;
      this.back = false;
      this.left = false;
      this.right = false;
      this.jump = false;
      this.sneak = false;
      this.sprint = false;
      this.attack = false;
      this.use = false;
      this.attackClicks = 0;
      this.useClicks = 0;
      this.lookX = 0.0;
      this.lookY = 0.0;
   }

   void apply(BotClient arg) {
      if (CLIENT.player != null) {
         Options options = CLIENT.options;
         if (this.needRelease) {
            this.needRelease = false;
            if (!arg.isActive()) {
               for (KeyMapping keyBinding : new KeyMapping[]{
                  options.keyUp,
                  options.keyDown,
                  options.keyLeft,
                  options.keyRight,
                  options.keyJump,
                  options.keyShift,
                  options.keySprint,
                  options.keyAttack,
                  options.keyUse
               }) {
                  keyBinding.setDown(false);
               }
            }
         }

         if (this.active) {
            boolean flag = !arg.isActive();
            setKey(options.keyUp, this.forward, flag);
            setKey(options.keyDown, this.back, flag);
            setKey(options.keyLeft, this.left, flag);
            setKey(options.keyRight, this.right, flag);
            setKey(options.keyJump, this.jump, flag);
            setKey(options.keyShift, this.sneak, flag);
            setKey(options.keySprint, this.sprint, flag);
            setKey(options.keyAttack, this.attack, flag);
            setKey(options.keyUse, this.use, flag);

            while (this.attackClicks > 0) {
               ClientContextSwitcher.click(options.keyAttack);
               this.attackClicks--;
            }

            while (this.useClicks > 0) {
               ClientContextSwitcher.click(options.keyUse);
               this.useClicks--;
            }

            if (this.lookX != 0.0 || this.lookY != 0.0) {
               double d = arg.mouseMultiplier();
               double d2 = options.invertMouseY().get() ? -1.0 : 1.0;
               CLIENT.player.turn(this.lookX * d, this.lookY * d * d2);
               this.lookX = 0.0;
               this.lookY = 0.0;
            }
         }
      }
   }

   private static void setKey(KeyMapping arg, boolean bl, boolean bl2) {
      if (bl) {
         arg.setDown(true);
      } else if (bl2) {
         arg.setDown(false);
      }
   }

   boolean isHeld(KeyMapping arg) {
      if (this.active && arg != null && CLIENT.options != null) {
         Options options = CLIENT.options;
         if (arg == options.keyUp) {
            return this.forward;
         } else if (arg == options.keyDown) {
            return this.back;
         } else if (arg == options.keyLeft) {
            return this.left;
         } else if (arg == options.keyRight) {
            return this.right;
         } else if (arg == options.keyJump) {
            return this.jump;
         } else if (arg == options.keyShift) {
            return this.sneak;
         } else if (arg == options.keySprint) {
            return this.sprint;
         } else {
            return arg == options.keyAttack ? this.attack : arg == options.keyUse && this.use;
         }
      } else {
         return false;
      }
   }
}
