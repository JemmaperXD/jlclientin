package jldlc.modules.combat;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.FriendList;
import jldlc.internal.TrainingMode;
import jldlc.internal.TrainingCoordinator;
import jldlc.internal.MappedFieldAccess;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.FreeCam;
import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public class MouseAssist extends Module {
   private final NumberSetting towardTargetSetting = this.add(
      new NumberSetting("К цели", 1.5, 1.0, 3.0, 0.05).suffix("x")
   );
   private final NumberSetting awayFromTargetSetting = this.add(new NumberSetting("От цели", 0.5, 0.0, 1.0, 0.05).suffix("x"));
   private final NumberSetting thresholdSetting = this.add(new NumberSetting("Порог", 50.0, 5.0, 200.0, 1.0));
   private final NumberSetting distanceSetting = this.add(new NumberSetting("Дистанция", 3.5, 2.0, 6.0, 0.1).suffix("m"));
   private final NumberSetting fovSetting = this.add(new NumberSetting("FOV", 360.0, 10.0, 360.0, 5.0).unit("°"));
   private final BoolSetting playersSetting = this.add(new BoolSetting("Игроки", true));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Мобы", true));
   private final BoolSetting throughWallsSetting = this.add(new BoolSetting("Сквозь стены", true));
   private static Field accumulatedDxField;
   private static Field lcu;
   private LivingEntity target;
   private long windowHandle;
   private GLFWCursorPosCallback originalCallback;
   private GLFWCursorPosCallback cursorCallback;
   private double actualDx;
   private double writtenDx;
   private double ldb = Double.NaN;
   private double carryIn;
   private double carryRemainder;

   public MouseAssist() {
      super(
         "MouseAssist",
         "Speeds the mouse up towards the target and slows it down away from it",
         Category.COMBAT
      );
   }

   @Override
   protected void onDisable() {
      this.removeCallback();
      this.target = null;
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      if (this.cursorCallback == null && arg.getWindow() != null) {
         this.installCallback(arg.getWindow().handle());
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null && arg.level != null) {
         double d = this.distanceSetting.get();
         if (this.target == null || !this.isValidTarget(player, this.target) || !inRange(player, this.target, d) || angleDiff(player, this.target) > this.fovSetting.get() * 0.5) {
            this.target = this.findTarget(arg, player, d);
         }
      } else {
         this.target = null;
      }
   }

   private LivingEntity findTarget(Minecraft arg, LocalPlayer arg2, double d) {
      LivingEntity living = null;
      double d2 = Double.MAX_VALUE;
      double d3 = this.fovSetting.get() * 0.5;

      for (Entity entity : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d))) {
         if (entity instanceof LivingEntity living2 && this.isValidTarget(arg2, living2) && inRange(arg2, living2, d)) {
            double d4 = angleDiff(arg2, living2);
            if (d4 <= d3 && d4 < d2) {
               d2 = d4;
               living = living2;
            }
         }
      }

      return living;
   }

   private boolean isValidTarget(LocalPlayer arg, LivingEntity arg2) {
      if (arg2 != arg && !arg2.isRemoved() && arg2.isAlive() && !arg2.isDeadOrDying() && !(arg2 instanceof ArmorStand)) {
         if (arg2 instanceof Player player) {
            if (!this.playersSetting.get() || player.isSpectator() || FriendList.protects(player)) {
               return false;
            }
         } else if (!this.mobsSetting.get()) {
            return false;
         }

         return this.throughWallsSetting.get() || arg.hasLineOfSight(arg2);
      } else {
         return false;
      }
   }

   private static boolean inRange(LocalPlayer arg, Entity arg2, double d) {
      return arg.distanceToSqr(arg2) <= d * d;
   }

   private static double angleDiff(LocalPlayer arg, Entity arg2) {
      return Math.abs(yawDiffTo(arg, arg2.getBoundingBox().getCenter()));
   }

   private static double yawDiffTo(LocalPlayer arg, Vec3 arg2) {
      Vec3 vec = arg.getEyePosition();
      double d = Math.toDegrees(Math.atan2(-(arg2.x - vec.x), arg2.z - vec.z));
      return Mth.wrapDegrees(d - arg.getYRot());
   }

   private void installCallback(long l) {
      if (accumulatedDxField == null) {
         accumulatedDxField = MappedFieldAccess.find(
            MouseHandler.class, "net.minecraft.class_312", "field_1789", "D"
         );
         lcu = MappedFieldAccess.find(MouseHandler.class, "net.minecraft.class_312", "field_47842", "D");
      }

      this.windowHandle = l;
      this.actualDx = 0.0;
      this.writtenDx = 0.0;
      this.ldb = Double.NaN;
      this.carryIn = 0.0;
      this.carryRemainder = 0.0;
      this.cursorCallback = GLFWCursorPosCallback.create(this::onCursorMove);
      this.originalCallback = GLFW.glfwSetCursorPosCallback(l, this.cursorCallback);
   }

   private void removeCallback() {
      if (this.cursorCallback != null) {
         GLFWCursorPosCallback gLFWCursorPosCallback = GLFW.glfwSetCursorPosCallback(this.windowHandle, this.originalCallback);
         if (gLFWCursorPosCallback != null && gLFWCursorPosCallback.address() == this.cursorCallback.address()) {
            this.cursorCallback.free();
         } else {
            GLFW.glfwSetCursorPosCallback(this.windowHandle, gLFWCursorPosCallback);
         }

         this.cursorCallback = null;
         this.originalCallback = null;
      }
   }

   private void onCursorMove(long l, double d, double e) {
      if (this.originalCallback != null) {
         this.originalCallback.invoke(l, d, e);
      }

      if (accumulatedDxField != null && lcu != null) {
         Minecraft.getInstance().execute(this::applyBoost);
      }
   }

   private void applyBoost() {
      if (this.cursorCallback != null) {
         Minecraft client = Minecraft.getInstance();

         try {
            double d = accumulatedDxField.getDouble(client.mouseHandler);
            double d2 = lcu.getDouble(client.mouseHandler);
            if (d2 != this.ldb) {
               this.carryIn = d2 - this.ldb < 0.25 ? this.carryRemainder : 0.0;
               this.carryRemainder = 0.0;
               this.ldb = d2;
               this.actualDx = d;
            } else {
               this.actualDx = this.actualDx + (d - this.writtenDx);
            }

            this.writtenDx = this.actualDx + this.computeBoost(client, this.actualDx);
            accumulatedDxField.setDouble(client.mouseHandler, this.writtenDx);
         } catch (IllegalAccessException illegalAccessException) {
            accumulatedDxField = null;
         }
      }
   }

   private double computeBoost(Minecraft arg, double d) {
      LocalPlayer player = arg.player;
      if (d != 0.0
         && this.isEnabled()
         && player != null
         && this.target != null
         && this.target.isAlive()
         && arg.mouseHandler.isMouseGrabbed()
         && arg.screen == null
         && !arg.options.smoothCamera
         && !FreeCam.active()
         && !AutoMace.busy()
         && TrainingCoordinator.mode() != TrainingMode.RECORD) {
         double d2 = d * sensitivityFactor(arg, player);
         if ((Boolean)arg.options.invertMouseX().get()) {
            d2 = -d2;
         }

         double d3 = yawDiffTo(player, this.target.getBoundingBox().getCenter());
         double d4 = d2 * d3 > 0.0 ? this.towardTargetSetting.get() : this.awayFromTargetSetting.get();
         double d5 = Mth.clamp(1.0 - Math.abs(d2) / this.thresholdSetting.get(), 0.0, 1.0);
         d4 = Mth.lerp(d5, 1.0, d4);
         double d6 = d * (d4 - 1.0) + this.carryIn;
         double d7 = Math.rint(d6);
         this.carryRemainder = d6 - d7;
         return d7;
      } else {
         this.carryRemainder = 0.0;
         return 0.0;
      }
   }

   private static double sensitivityFactor(Minecraft arg, LocalPlayer arg2) {
      double d = (Double)arg.options.sensitivity().get() * 0.6F + 0.2F;
      double d2 = d * d * d;
      boolean flag = arg.options.getCameraType().isFirstPerson() && arg2.isScoping();
      return flag ? d2 : d2 * 8.0;
   }
}
