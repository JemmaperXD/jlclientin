package jldlc.modules.movement;

import jldlc.internal.AncientFarmerModule;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.FreeCam;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

public class DragonFly extends Module {
   public static final double MAX_STEP = 9.5;
   public static final double SPEED = 40.0;
   public static final double VERTICAL = 25.0;
   private Abilities savedAbilities;
   private float savedFlyingSpeed;

   public DragonFly() {
      super(
         "DragonFly",
         "Faster /fly flight: 40 b/s without inertia, 25 b/s up and down on jump and sneak",
         Category.MOVEMENT
      );
   }

   @Override
   protected void onDisable() {
      this.restoreSpeed();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      this.restoreSpeed();
      LocalPlayer player = arg.player;
      Abilities playerAbilities = player.getAbilities();
      if (playerAbilities.flying && !player.isSpectator() && !player.isPassenger() && player.hurtTime <= 0 && !FreeCam.active() && !AncientFarmerModule.busy()) {
         Options options = arg.options;
         double d = axisInput(options.keyUp.isDown(), options.keyDown.isDown());
         double d2 = axisInput(options.keyLeft.isDown(), options.keyRight.isDown());
         double d3 = axisInput(options.keyJump.isDown(), options.keyShift.isDown());
         double d4 = 0.0;
         double d5 = 0.0;
         double d6 = Math.hypot(d, d2);
         if (d6 > 0.0) {
            double d7 = 2.0 / d6;
            double d8 = Math.toRadians(player.getYRot());
            double d10 = Math.sin(d8);
            double d11 = Math.cos(d8);
            d4 = (d2 * d11 - d * d10) * d7;
            d5 = (d * d11 + d2 * d10) * d7;
         }

         double d12 = d3 * 25.0 / 20.0;
         Vec3 vec = new Vec3(d4, d12, d5);
         double d9 = vec.length();
         player.setDeltaMovement(d9 > 9.5 ? vec.scale(9.5 / d9) : vec);
         this.savedAbilities = playerAbilities;
         this.savedFlyingSpeed = playerAbilities.getFlyingSpeed();
         playerAbilities.setFlyingSpeed(0.0F);
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.restoreSpeed();
   }

   private void restoreSpeed() {
      if (this.savedAbilities != null) {
         this.savedAbilities.setFlyingSpeed(this.savedFlyingSpeed);
         this.savedAbilities = null;
      }
   }

   private static double axisInput(boolean bl, boolean bl2) {
      return (bl ? 1 : 0) - (bl2 ? 1 : 0);
   }
}
