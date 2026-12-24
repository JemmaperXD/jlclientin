package jldlc.modules.player;

import jldlc.config.settings.NumberSetting;
import jldlc.internal.FreeCamMarker;
import jldlc.internal.MappedFieldAccess;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;

public class FreeCam extends Module {
   private static FreeCam INSTANCE;
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 10.0, 1.0, 50.0, 1.0).suffix("b/s"));
   private final NumberSetting smoothSetting = this.add(new NumberSetting("Smooth", 0.5, 0.0, 1.0, 0.05).percent());
   private static Field cameraEyeHeightField;
   private static Field cameraPrevEyeHeightField;
   private static Field cameraEntityField;
   private static Field[] itemInHandFields;
   private static boolean fieldsResolved;
   private FreeCamMarker marker;
   private ClientInput savedInput;
   private CameraType prevCameraType;
   private boolean prevSmartCull = true;
   private boolean physicsDisabled;
   private float playerYaw;
   private float playerPitch;
   public float yaw;
   public float pitch;
   private double velX;
   private double velY;
   private double velZ;
   private long lastMoveNano;
   private long frame;
   private long lastHandledFrame = -1L;

   public FreeCam() {
      super("FreeCam", "Fly the camera, your player stays", Category.PLAYER);
      INSTANCE = this;
   }

   public static boolean active() {
      return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.marker != null;
   }

   @Override
   protected void onEnable() {
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      if (player != null && client.level != null) {
         resolveFields();
         this.playerYaw = player.getYRot();
         this.playerPitch = player.getXRot();
         this.yaw = this.playerYaw;
         this.pitch = this.playerPitch;
         this.velX = this.velY = this.velZ = 0.0;
         this.lastMoveNano = 0L;
         Vec3 vec = player.getEyePosition(1.0F);
         this.marker = new FreeCamMarker(this, client.level);
         this.marker.setPos(vec.x, vec.y, vec.z);
         this.marker.xo = vec.x;
         this.marker.yo = vec.y;
         this.marker.zo = vec.z;
         this.savedInput = player.input;
         player.input = new ClientInput();
         player.setSprinting(false);
         this.prevCameraType = client.options.getCameraType();
         client.options.setCameraType(CameraType.FIRST_PERSON);
         this.prevSmartCull = client.smartCull;
         client.smartCull = false;
         client.setCameraEntity(this.marker);
         setCameraEyeHeight(client, 0.0F);
      } else {
         this.setEnabled(false);
      }
   }

   @Override
   protected void onDisable() {
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      this.restorePhysics(player);
      if (this.marker != null && player != null) {
         client.setCameraEntity(player);
         if (this.savedInput != null) {
            player.input = this.savedInput;
         }

         player.setYRot(this.playerYaw);
         player.setXRot(this.playerPitch);
         player.yRotO = this.playerYaw;
         player.xRotO = this.playerPitch;
         setCameraEyeHeight(client, player.getEyeHeight());
      }

      if (this.marker != null) {
         client.smartCull = this.prevSmartCull;
      }

      if (this.prevCameraType != null) {
         client.options.setCameraType(this.prevCameraType);
      }

      this.marker = null;
      this.savedInput = null;
      this.prevCameraType = null;
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (this.marker != null) {
         this.restorePhysics(arg.player);
         if (this.marker.level() == arg.level && arg.getCameraEntity() == this.marker) {
            setCameraEntity(arg, arg.player);

            for (KeyMapping keyBinding : new KeyMapping[]{
               arg.options.keyAttack, arg.options.keyUse, arg.options.keyPickItem, arg.options.keyDrop, arg.options.keySwapOffhand
            }) {
               while (keyBinding.consumeClick()) {
               }

               keyBinding.setDown(false);
            }

            if (arg.player.input != null && arg.player.input.getClass() != ClientInput.class) {
               this.savedInput = arg.player.input;
               arg.player.input = new ClientInput();
            }
         } else {
            this.setEnabled(false);
         }
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      this.frame++;
      this.hideHeldItem(arg);
      LocalPlayer player = arg.player;
      if (this.marker != null && player != null && !player.noPhysics) {
         player.noPhysics = true;
         this.physicsDisabled = true;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (this.marker != null && arg.getCameraEntity() == arg.player) {
         setCameraEntity(arg, this.marker);
      }

      this.hideHeldItem(arg);
   }

   private void restorePhysics(LocalPlayer arg) {
      if (this.physicsDisabled && arg != null) {
         arg.noPhysics = false;
      }

      this.physicsDisabled = false;
   }

   private static void setCameraEntity(Minecraft arg, Entity arg2) {
      if (arg2 != null) {
         try {
            if (cameraEntityField != null) {
               cameraEntityField.set(arg, arg2);
               return;
            }
         } catch (RuntimeException | IllegalAccessException illegalAccessException) {
         }

         arg.setCameraEntity(arg2);
      }
   }

   public void move() {
      if (this.lastHandledFrame != this.frame) {
         this.lastHandledFrame = this.frame;
         Minecraft client = Minecraft.getInstance();
         LocalPlayer player = client.player;
         if (player != null && this.marker != null) {
            this.yaw = this.yaw + (player.getYRot() - this.playerYaw);
            this.pitch = Mth.clamp(this.pitch + player.getXRot() - this.playerPitch, -90.0F, 90.0F);
            player.setYRot(this.playerYaw);
            player.setXRot(this.playerPitch);
            player.yRotO = this.playerYaw;
            player.xRotO = this.playerPitch;
            long l = System.nanoTime();
            double d = this.lastMoveNano == 0L ? 0.0 : Math.min(0.1, (l - this.lastMoveNano) / 1.0E9);
            this.lastMoveNano = l;
            double d2 = owk(client.options.keyUp, client.options.keyDown);
            double d3 = owk(client.options.keyLeft, client.options.keyRight);
            double d4 = owk(client.options.keyJump, client.options.keyShift);
            double d5 = this.speedSetting.get() * (client.options.keySprint.isDown() ? 2.5 : 1.0);
            double d6 = Math.toRadians(this.yaw);
            double d7 = Math.sin(d6);
            double d8 = Math.cos(d6);
            double d9 = Math.sqrt(d2 * d2 + d3 * d3);
            double d10 = 0.0;
            double d11 = 0.0;
            if (d9 > 0.0) {
               d2 /= d9;
               d3 /= d9;
               d10 = (-d7 * d2 + d8 * d3) * d5;
               d11 = (d8 * d2 + d7 * d3) * d5;
            }

            double d12 = d4 * d5;
            double d13 = this.smoothSetting.get() <= 0.01 ? 1.0 : 1.0 - Math.exp(-d * (4.0 + 26.0 * (1.0 - this.smoothSetting.get())));
            this.velX = this.velX + (d10 - this.velX) * d13;
            this.velY = this.velY + (d12 - this.velY) * d13;
            this.velZ = this.velZ + (d11 - this.velZ) * d13;
            double d14 = this.marker.getX() + this.velX * d;
            double d15 = this.marker.getY() + this.velY * d;
            double d16 = this.marker.getZ() + this.velZ * d;
            this.marker.setPos(d14, d15, d16);
            this.marker.xo = d14;
            this.marker.yo = d15;
            this.marker.zo = d16;
         }
      }
   }

   private static double owk(KeyMapping arg, KeyMapping arg2) {
      return (arg.isDown() ? 1 : 0) - (arg2.isDown() ? 1 : 0);
   }

   private void hideHeldItem(Minecraft arg) {
      if (this.marker != null && itemInHandFields != null) {
         ItemInHandRenderer heldItemRenderer = arg.getEntityRenderDispatcher().getItemInHandRenderer();

         for (Field field : itemInHandFields) {
            MappedFieldAccess.setFloat(field, heldItemRenderer, 0.0F);
         }
      }
   }

   private static void resolveFields() {
      if (!fieldsResolved) {
         fieldsResolved = true;
         cameraEyeHeightField = MappedFieldAccess.find(
            Camera.class, "net.minecraft.class_4184", "field_18721", "F"
         );
         cameraPrevEyeHeightField = MappedFieldAccess.find(
            Camera.class,
            "net.minecraft.class_4184",
            "field_18722",
            "F"
         );
         cameraEntityField = MappedFieldAccess.find(
            Minecraft.class,
            "net.minecraft.class_310",
            "field_1719",
            "Lnet/minecraft/class_1297;"
         );
         Field[] fields = new Field[]{
            MappedFieldAccess.find(ItemInHandRenderer.class, "net.minecraft.class_759", "field_4043", "F"),
            MappedFieldAccess.find(
               ItemInHandRenderer.class,
               "net.minecraft.class_759",
               "field_4053",
               "F"
            ),
            MappedFieldAccess.find(
               ItemInHandRenderer.class, "net.minecraft.class_759", "field_4052", "F"
            ),
            MappedFieldAccess.find(
               ItemInHandRenderer.class,
               "net.minecraft.class_759",
               "field_4051",
               "F"
            )
         };
         itemInHandFields = fields[0] != null && fields[1] != null && fields[2] != null && fields[3] != null ? fields : null;
      }
   }

   private static void setCameraEyeHeight(Minecraft arg, float f) {
      Camera camera = arg.gameRenderer.getMainCamera();
      MappedFieldAccess.setFloat(cameraEyeHeightField, camera, f);
      MappedFieldAccess.setFloat(cameraPrevEyeHeightField, camera, f);
   }
}
