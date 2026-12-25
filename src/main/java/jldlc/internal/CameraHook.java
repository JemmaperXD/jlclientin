package jldlc.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.client.renderer.GameRenderer;
import sun.misc.Unsafe;

public final class CameraHook extends Camera {
   private static Unsafe unsafe;
   private static long cameraFieldOffset = -1L;
   private static Camera originalCamera;
   private static boolean installFailed;
   private static boolean cullDisabled;
   private static float distance;
   private boolean detached;
   private static float viewOffsetX;
   private static float viewOffsetY;
   private static boolean viewOffsetActive;
   private static boolean freeCameraActive;
   private static float freeCameraYaw;
   private static float freeCameraPitch;
   private static long lastNanoTime;
   private static boolean originalSmartCull = true;

   private CameraHook() {
   }

   public static void distance(float f) {
      distance = Math.max(0.0F, f);
   }

   public static void viewOffset(float f, float g) {
      viewOffsetX = f;
      viewOffsetY = g;
      viewOffsetActive = true;
   }

   public static void releaseView() {
      viewOffsetActive = false;
   }

   public static void freeCamera(float yaw, float pitch) {
      freeCameraActive = true;
      freeCameraYaw = yaw;
      freeCameraPitch = Math.max(-90.0F, Math.min(90.0F, pitch));
   }

   public static void clearFreeCamera() {
      freeCameraActive = false;
   }

   private void applyViewOffset() {
      long l = System.nanoTime();
      float f = lastNanoTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - lastNanoTime) / 1.0E9F);
      lastNanoTime = l;
      if (!viewOffsetActive && (viewOffsetX != 0.0F || viewOffsetY != 0.0F)) {
         float f2 = (float)Math.exp(-f * 14.0F);
         viewOffsetX *= f2;
         viewOffsetY *= f2;
         if (Math.abs(viewOffsetX) < 0.02F && Math.abs(viewOffsetY) < 0.02F) {
            viewOffsetX = 0.0F;
            viewOffsetY = 0.0F;
         }
      }

      if (viewOffsetX != 0.0F || viewOffsetY != 0.0F) {
         this.setRotation(this.yRot() - viewOffsetX, Math.max(-90.0F, Math.min(90.0F, this.xRot() - viewOffsetY)));
      }
   }

   public static void install(Minecraft arg) {
      if (!installFailed && originalCamera == null && arg != null && arg.gameRenderer != null && !EmergencyShutdown.armed()) {
         try {
            GameRenderer gameRenderer = arg.gameRenderer;
            Unsafe unsafe = getUnsafe();
            long l = -1L;

            for (Field field2 : GameRenderer.class.getDeclaredFields()) {
               if (!Modifier.isStatic(field2.getModifiers()) && field2.getType() == Camera.class) {
                  l = unsafe.objectFieldOffset(field2);
                  break;
               }
            }

            if (l < 0L) {
               throw new IllegalStateException("camera field not found");
            }

            Camera camera2 = (Camera)unsafe.getObject(gameRenderer, l);
            if (camera2 instanceof CameraHook) {
               return;
            }

            cameraFieldOffset = l;
            originalCamera = camera2;
            unsafe.putObject(gameRenderer, l, new CameraHook());
         } catch (Throwable throwable) {
            installFailed = true;
            System.out.println("[jldlc] third-person camera stays vanilla: " + throwable);
         }
      }
   }

   public static void uninstall(Minecraft arg) {
      if (originalCamera != null && arg != null && arg.gameRenderer != null) {
         try {
            getUnsafe().putObject(arg.gameRenderer, cameraFieldOffset, originalCamera);
         } catch (Throwable throwable) {
         }

         originalCamera = null;
         clearFreeCamera();
         setSmartCull(arg, false);
      }
   }

   public void setup(Level arg, Entity arg2, boolean bl, boolean bl2, float f) {
      Minecraft client = Minecraft.getInstance();
      boolean free = freeCameraActive && arg2 != null && arg2 == client.player;
      if (!bl || arg2 == null || EmergencyShutdown.armed() || arg2 instanceof LivingEntity living && living.isSleeping()) {
         this.detached = bl;
         super.setup(arg, arg2, bl, bl2, f);
         if (free) {
            this.setRotation(freeCameraYaw, freeCameraPitch);
         }

         if (!bl && arg2 == client.player) {
            this.applyViewOffset();
         }

         setSmartCull(client, false);
      } else {
         super.setup(arg, arg2, false, bl2, f);
         this.detached = true;
         if (free) {
            this.setRotation(freeCameraYaw, freeCameraPitch);
         }

         if (arg2 == client.player) {
            this.applyViewOffset();
         }

         if (bl2) {
            this.setRotation(this.yRot() + 180.0F, -this.xRot());
         }

         float f4 = 4.0F;
         float f2 = 1.0F;
         if (arg2 instanceof LivingEntity living2) {
            f2 = living2.getScale();
            f4 = (float)living2.getAttributeValue(Attributes.CAMERA_DISTANCE);
         }

         float f5 = f2;
         float f3 = f4;
         if (arg2.isPassenger() && arg2.getVehicle() instanceof LivingEntity living3) {
            f5 = living3.getScale();
            f3 = (float)living3.getAttributeValue(Attributes.CAMERA_DISTANCE);
         }

         float f6 = Math.max(f2 * f4, f5 * f3);
         this.move(-(distance > 0.0F ? distance * f2 : f6), 0.0F, 0.0F);
         boolean flag = false;
         if (arg != null) {
            BlockPos pos = this.blockPosition();
            BlockState state = arg.getBlockState(pos);
            flag = state.isSolidRender();
         }

         setSmartCull(client, flag);
      }
   }

   public boolean isDetached() {
      return this.detached;
   }

   private static void setSmartCull(Minecraft arg, boolean bl) {
      if (arg != null && bl != cullDisabled) {
         cullDisabled = bl;
         if (bl) {
            originalSmartCull = arg.smartCull;
            arg.smartCull = false;
         } else {
            arg.smartCull = originalSmartCull;
         }
      }
   }

   private static Unsafe getUnsafe() throws ReflectiveOperationException {
      if (unsafe == null) {
         Field field = Unsafe.class.getDeclaredField("theUnsafe");
         field.setAccessible(true);
         unsafe = (Unsafe)field.get(null);
      }

      return unsafe;
   }
}
