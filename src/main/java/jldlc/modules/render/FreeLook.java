package jldlc.modules.render;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.CameraHook;
import jldlc.internal.KeyCodes;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.FreeCam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public class FreeLook extends Module {
   private final KeybindSetting keySetting = this.add(new KeybindSetting("Key", 342));
   private final EnumSetting pressModeSetting = this.add(new EnumSetting("Press", "Hold", "Hold", "Toggle"));
   private final EnumSetting viewSetting = this.add(new EnumSetting("View", "Back", "Back", "Front", "First person"));
   private final NumberSetting distanceSetting = this.add(new NumberSetting("Distance", 4.0, 1.0, 12.0, 0.5).suffix("blocks"));
   private final NumberSetting sensitivitySetting = this.add(new NumberSetting("Sensitivity", 1.0, 0.2, 2.0, 0.05).unit("x"));
   private boolean engaged;
   private boolean toggled;
   private float viewYaw;
   private float viewPitch;
   private float playerYaw;
   private float playerPitch;
   private CameraType savedCameraType;
   private CameraType appliedCameraType;

   public FreeLook() {
      super("FreeLook", "Look around without turning your player", Category.RENDER);
      this.distanceSetting.visibleWhen(() -> !this.viewSetting.is("First person"));
   }

   @Override
   protected void onDisable() {
      this.toggled = false;
      this.end(Minecraft.getInstance());
   }

   @Override
   public void onKey(Minecraft arg, int i) {
      if (i == this.keySetting.get() && this.pressModeSetting.is("Toggle")) {
         this.toggled = !this.toggled;
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      if (!this.pressModeSetting.is("Toggle")) {
         this.toggled = false;
      }

      boolean flag = arg.screen == null
         && !FreeCam.active()
         && arg.player != null
         && (this.pressModeSetting.is("Toggle") ? this.toggled : KeyCodes.isDown(arg, this.keySetting.get()));
      if (flag && !this.engaged) {
         this.begin(arg);
      } else if (!flag && this.engaged) {
         this.end(arg);
      }

      if (this.engaged) {
         CameraType perspective = this.cameraType();
         if (perspective != this.appliedCameraType) {
            this.appliedCameraType = perspective;
            arg.options.setCameraType(perspective);
         }

         CameraHook.distance(this.viewSetting.is("First person") ? 0.0F : (float)this.distanceSetting.get());
         CameraHook.freeCamera(this.viewYaw, this.viewPitch);
      }
   }

   /**
    * Runs once per rendered frame right after vanilla applied accumulated
    * mouse movement to the player, so free look updates at full FPS instead
    * of once per game tick.
    */
   public void onFrame(Minecraft arg) {
      if (this.engaged && arg.player != null) {
         LocalPlayer player = arg.player;
         float deltaYaw = Mth.wrapDegrees(player.getYRot() - this.playerYaw);
         float deltaPitch = player.getXRot() - this.playerPitch;
         double sensitivity = this.sensitivitySetting.get();
         this.viewYaw = Mth.wrapDegrees(this.viewYaw + (float)(deltaYaw * sensitivity));
         this.viewPitch = Math.max(-90.0F, Math.min(90.0F, this.viewPitch + (float)(deltaPitch * sensitivity)));
         player.setYRot(this.playerYaw);
         player.setXRot(this.playerPitch);
         player.yRotO = this.playerYaw;
         player.xRotO = this.playerPitch;
         CameraHook.freeCamera(this.viewYaw, this.viewPitch);
      }
   }

   private CameraType cameraType() {
      String text = this.viewSetting.get();

      return switch (text) {
         case "Front" -> CameraType.THIRD_PERSON_FRONT;
         case "First person" -> CameraType.FIRST_PERSON;
         default -> CameraType.THIRD_PERSON_BACK;
      };
   }

   private void begin(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null) {
         this.engaged = true;
         this.viewYaw = player.getYRot();
         this.viewPitch = player.getXRot();
         this.playerYaw = this.viewYaw;
         this.playerPitch = this.viewPitch;
         this.savedCameraType = arg.options.getCameraType();
         this.appliedCameraType = this.cameraType();
         arg.options.setCameraType(this.appliedCameraType);
         CameraHook.freeCamera(this.viewYaw, this.viewPitch);
      }
   }

   private void end(Minecraft arg) {
      if (this.engaged) {
         this.engaged = false;
         CameraHook.distance(0.0F);
         CameraHook.clearFreeCamera();
         LocalPlayer player = arg.player;
         if (player != null) {
            player.setYRot(this.playerYaw);
            player.setXRot(this.playerPitch);
            player.yRotO = this.playerYaw;
            player.xRotO = this.playerPitch;
         }

         if (this.savedCameraType != null) {
            arg.options.setCameraType(this.savedCameraType);
            this.savedCameraType = null;
         }

         this.appliedCameraType = null;
      }
   }
}
