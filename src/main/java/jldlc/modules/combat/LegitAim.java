package jldlc.modules.combat;

import jldlc.Jldlc;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.FriendList;
import jldlc.internal.LegitAimDynamics;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.AimTargetWindow;
import jldlc.internal.AimAngleMath;
import jldlc.internal.TrainingMode;
import jldlc.internal.TrainingCoordinator;
import jldlc.internal.MappedFieldAccess;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.FreeCam;
import java.lang.reflect.Field;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.tags.ItemTags;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.MaceItem;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public class LegitAim extends Module {
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 5.0, 1.0, 10.0, 1.0));
   private final NumberSetting speedSpreadSetting = this.add(new NumberSetting("Speed spread", 0.3, 0.0, 0.6, 0.05).percent());
   private final NumberSetting slowdownSetting = this.add(new NumberSetting("Slowdown", 0.35, 0.0, 0.8, 0.05).percent());
   private final NumberSetting verticalSetting = this.add(new NumberSetting("Vertical", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting fovSetting = this.add(new NumberSetting("FOV", 90.0, 20.0, 180.0, 5.0).unit("°"));
   private final NumberSetting distanceSetting = this.add(
      new NumberSetting("Distance", 4.0, 2.0, 6.0, 0.1).suffix("m")
   );
   private final EnumSetting itemsSetting = this.add(
      new EnumSetting(
         "Items",
         "Weapons",
         "Weapons",
         "Swords",
         "Axes",
         "Any"
      )
   );
   private final BoolSetting clickOnlySetting = this.add(new BoolSetting("Click only", false));
   private final BoolSetting playersSetting = this.add(new BoolSetting("Players", true));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Mobs", false));
   private final BoolSetting throughWallsSetting = this.add(new BoolSetting("Through walls", false));
   private static final double kyz = 1.2;
   private static final double kza = 0.12;
   private static final double kzb = 0.08;
   private static final double kzc = 0.25;
   private static Field accumulatedDXField;
   private static Field accumulatedDYField;
   private static Field lastHandleMovementTimeField;
   private final Random random = new Random();
   private final LegitAimDynamics dynamics = new LegitAimDynamics();
   private final AimTargetWindow aimWindow = new AimTargetWindow();
   private final AimTargetWindow centerWindow = new AimTargetWindow();
   private final double[] mouseAdjust = new double[2];
   private long windowHandle;
   private GLFWCursorPosCallback originalCursorCallback;
   private GLFWCursorPosCallback cursorCallback;
   private boolean hookActive;
   private double accumX;
   private double accumY;
   private double appliedX;
   private double appliedY;
   private double lastFrameTime = Double.NaN;
   private double prevFrameTime = Double.NaN;
   private double carryX;
   private double carryY;
   private double fracX;
   private double fracY;
   private LivingEntity target;
   private boolean hasTarget;
   private long lastClickTime;
   private LivingEntity engagedTarget;
   private long engageStart;
   private double engageProgress;
   private double rampTime;
   private double windowScale;
   private double speedBias;
   private double wobbleFreq1;
   private double wobbleFreq2;
   private double wobblePhase1;
   private double wobblePhase2;
   private double aimOffsetX;
   private double aimOffsetY;
   private double prevOffsetX;
   private double prevOffsetY;
   private double nextOffsetX;
   private double nextOffsetY;
   private double segStartTime;
   private double segEndTime;
   private double nextOffsetTime;
   private long lastNanoTime;
   private double smoothedDt = 0.016666666666666666;
   private boolean assistActive;
   private long lastAimTime;
   private double aimYaw;
   private double aimPitch;
   private double leftYawBound;
   private double rightYawBound;
   private double topPitchBound;
   private double bottomPitchBound;
   private double assistGain;
   private double assistStrength;
   private boolean haveAimSample;
   private double lastCenterYaw;
   private double lastCenterPitch;
   private double centerYawVel;
   private double centerPitchVel;

   public LegitAim() {
      super(
         "LegitAim",
         "Helps your own mouse: faster to the target, softer on it",
         Category.COMBAT
      );
   }

   @Override
   protected void onEnable() {
      MouseAssist mouseAssist = getMouseAssist();
      if (mouseAssist != null && mouseAssist.isEnabled()) {
         mouseAssist.setEnabled(false);
      }
   }

   @Override
   protected void onDisable() {
      this.removeCursorHook();
      this.target = null;
      this.hasTarget = false;
      this.clearEngagement();
      this.dynamics.reset();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null && arg.level != null) {
         this.trackAttack(arg);
         this.hasTarget = this.canAssist(arg, player);
         this.target = this.hasTarget ? this.findTarget(arg, player) : null;
      } else {
         this.target = null;
         this.hasTarget = false;
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      MouseAssist mouseAssist = getMouseAssist();
      if (mouseAssist != null && mouseAssist.isEnabled()) {
         this.setEnabled(false);
      } else {
         if ((this.cursorCallback == null || !this.hookActive) && arg.getWindow() != null) {
            this.installCursorHook(arg.getWindow().handle());
         }

         long l = System.nanoTime();
         double d = this.lastNanoTime == 0L ? 0.016666666666666666 : Math.min(0.1, (l - this.lastNanoTime) / 1.0E9);
         this.lastNanoTime = l;
         this.smoothedDt = this.smoothedDt + (Math.min(0.05, d) - this.smoothedDt) * 0.2;
         LocalPlayer player = arg.player;
         boolean flag = player != null && arg.screen == null && arg.mouseHandler.isMouseGrabbed();
         LivingEntity living = flag && this.hasTarget ? this.target : null;
         if (living != null && living != this.engagedTarget) {
            this.engageTarget(living, l);
         }

         boolean flag2 = living != null && living == this.engagedTarget;
         this.engageProgress = flag2 ? Math.min(1.0, this.engageProgress + d / this.rampTime) : Math.max(0.0, this.engageProgress - d / 0.12);
         if (this.engagedTarget != null && (!flag2 && this.engageProgress <= 0.0 || this.engagedTarget.isRemoved() || !this.engagedTarget.isAlive())) {
            this.clearEngagement();
         }

         if (this.engagedTarget != null && player != null) {
            this.updateAssist(arg, player, l, d);
         } else {
            this.assistActive = false;
            this.assistStrength = 0.0;
         }
      }
   }

   private void engageTarget(LivingEntity arg, long l) {
      this.engagedTarget = arg;
      this.engageStart = l;
      this.engageProgress = 0.0;
      this.rampTime = 0.18 + this.random.nextDouble() * 0.22;
      this.windowScale = 0.35 + this.random.nextDouble() * 0.2;
      this.speedBias = this.random.nextDouble() * 2.0 - 1.0;
      this.wobbleFreq1 = 0.45 + this.random.nextDouble() * 0.45;
      this.wobbleFreq2 = 1.1 + this.random.nextDouble() * 0.6;
      this.wobblePhase1 = this.random.nextDouble() * Math.PI * 2.0;
      this.wobblePhase2 = this.random.nextDouble() * Math.PI * 2.0;
      double[] ds = this.randomOffsets();
      this.aimOffsetX = this.prevOffsetX = this.nextOffsetX = ds[0];
      this.aimOffsetY = this.prevOffsetY = this.nextOffsetY = ds[1];
      this.segStartTime = this.segEndTime = 0.0;
      this.nextOffsetTime = 0.4 + this.random.nextDouble() * 0.9;
      this.haveAimSample = false;
      this.centerYawVel = this.centerPitchVel = 0.0;
   }

   private void clearEngagement() {
      this.engagedTarget = null;
      this.engageProgress = 0.0;
      this.assistActive = false;
      this.haveAimSample = false;
      this.assistStrength = 0.0;
      this.centerYawVel = this.centerPitchVel = 0.0;
   }

   private void updateAssist(Minecraft arg, LocalPlayer arg2, long l, double d) {
      double d2 = (l - this.engageStart) / 1.0E9;
      this.updateAimOffsets(d2);
      float f = arg.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      Vec3 vec = arg2.getEyePosition(f);
      Vec3 vec2 = this.engagedTarget.getPosition(f);
      double d3 = this.engagedTarget.getBbWidth() * 0.5;
      double d4 = this.engagedTarget.getBbHeight();
      if (AimAngleMath.aim(
            vec.x,
            vec.y,
            vec.z,
            vec2.x,
            vec2.y,
            vec2.z,
            d3,
            d4,
            this.aimOffsetX,
            this.aimOffsetY,
            this.aimWindow
         )
         && AimAngleMath.aim(
            vec.x, vec.y, vec.z, vec2.x, vec2.y, vec2.z, d3, d4, 0.0, 0.5, this.centerWindow
         )) {
         if (this.haveAimSample && d > 1.0E-4) {
            double d5 = AimAngleMath.wrap(this.centerWindow.yaw - this.lastCenterYaw) / d;
            double d6 = (this.centerWindow.pitch - this.lastCenterPitch) / d;
            double d7 = 1.0 - Math.exp(-d / 0.08);
            this.centerYawVel = this.centerYawVel + (d5 - this.centerYawVel) * d7;
            this.centerPitchVel = this.centerPitchVel + (d6 - this.centerPitchVel) * d7;
         }

         this.lastCenterYaw = this.centerWindow.yaw;
         this.lastCenterPitch = this.centerWindow.pitch;
         this.haveAimSample = true;
         this.aimYaw = this.aimWindow.yaw;
         this.aimPitch = this.aimWindow.pitch;
         this.leftYawBound = this.aimWindow.leftYawBound;
         this.rightYawBound = this.aimWindow.rightYawBound;
         this.topPitchBound = this.aimWindow.topPitchBound;
         this.bottomPitchBound = this.aimWindow.bottomPitchBound;
         this.lastAimTime = l;
         this.assistGain = Math.max(1.0, 0.6 * this.aimWindow.halfYawWidth);
         this.assistActive = true;
         double d11 = this.fovSetting.get() * 0.5;
         double d12 = Math.hypot(AimAngleMath.wrap(this.aimWindow.yaw - arg2.getYRot()), this.aimWindow.pitch - arg2.getXRot());
         double d13 = 1.0 - smoothstep(d11 * 0.75, d11 * 1.2, d12);
         double d8 = 0.5 * (Math.sin((Math.PI * 2) * this.wobbleFreq1 * d2 + this.wobblePhase1) + Math.sin((Math.PI * 2) * this.wobbleFreq2 * d2 + this.wobblePhase2));
         double d9 = clamp(1.0 + this.speedSpreadSetting.get() * (this.speedBias + 0.6 * d8), 0.2, 2.0);
         double d10 = this.clickOnlySetting.get() ? 1.0 - smoothstep(0.45, 0.8, (System.currentTimeMillis() - this.lastClickTime) / 1000.0) : 1.0;
         this.assistStrength = smoothstep(0.0, 1.0, this.engageProgress) * d9 * d13 * d10;
         this.dynamics.pull = 0.1 * this.speedSetting.get();
         this.dynamics.slow = this.slowdownSetting.get();
         this.dynamics.vertical = this.verticalSetting.get();
      } else {
         this.assistActive = false;
         this.haveAimSample = false;
         this.assistStrength = 0.0;
      }
   }

   private void updateAimOffsets(double d) {
      if (d < this.segEndTime) {
         double d2 = smoothstep(this.segStartTime, this.segEndTime, d);
         this.aimOffsetX = this.prevOffsetX + (this.nextOffsetX - this.prevOffsetX) * d2;
         this.aimOffsetY = this.prevOffsetY + (this.nextOffsetY - this.prevOffsetY) * d2;
      } else {
         this.aimOffsetX = this.nextOffsetX;
         this.aimOffsetY = this.nextOffsetY;
         if (d >= this.nextOffsetTime) {
            double[] ds = this.randomOffsets();
            this.prevOffsetX = this.aimOffsetX;
            this.prevOffsetY = this.aimOffsetY;
            this.nextOffsetX = ds[0];
            this.nextOffsetY = ds[1];
            this.segStartTime = d;
            this.segEndTime = d + 0.25 + this.random.nextDouble() * 0.3;
            this.nextOffsetTime = this.segEndTime + 0.5 + this.random.nextDouble() * 0.9;
         }
      }
   }

   private double[] randomOffsets() {
      double d = clamp(this.random.nextGaussian() * 0.18, -0.35, 0.35);
      double d2 = 0.55 + this.random.nextDouble() * 0.3;
      return new double[]{d, d2};
   }

   private LivingEntity findTarget(Minecraft arg, LocalPlayer arg2) {
      Vec3 vec = arg2.getEyePosition();
      double d = this.distanceSetting.get();
      double d2 = this.fovSetting.get() * 0.5;
      if (this.target != null && this.isValidTarget(arg2, this.target) && withinDistance(vec, this.target, d) && angularDistance(arg2, vec, this.target) <= d2 * 1.2) {
         return this.target;
      } else {
         LivingEntity living = null;
         double d3 = Double.MAX_VALUE;

         for (Entity entity : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0))) {
            if (entity instanceof LivingEntity living2 && this.isValidTarget(arg2, living2) && withinDistance(vec, living2, d)) {
               double d4 = angularDistance(arg2, vec, living2);
               if (d4 <= d2 && d4 < d3) {
                  d3 = d4;
                  living = living2;
               }
            }
         }

         return living;
      }
   }

   private boolean isValidTarget(LocalPlayer arg, LivingEntity arg2) {
      if (arg2 != arg && !arg2.isRemoved() && arg2.isAlive() && arg2.isAttackable() && !(arg2 instanceof ArmorStand)) {
         if (arg2 instanceof Player player) {
            if (!this.playersSetting.get() || player.isSpectator() || FriendList.protects(player)) {
               return false;
            }
         } else if (!this.mobsSetting.get() || !(arg2 instanceof Enemy)) {
            return false;
         }

         return this.throughWallsSetting.get() || arg.hasLineOfSight(arg2);
      } else {
         return false;
      }
   }

   private static boolean withinDistance(Vec3 arg, Entity arg2, double d) {
      return arg2.getBoundingBox().distanceToSqr(arg) <= d * d;
   }

   private static double angularDistance(LocalPlayer arg, Vec3 arg2, Entity arg3) {
      Vec3 vec = arg3.getBoundingBox().getCenter();
      double d = vec.x - arg2.x;
      double d2 = vec.z - arg2.z;
      double d3 = AimAngleMath.yawTo(d, d2);
      double d4 = AimAngleMath.pitchTo(vec.y - arg2.y, Math.sqrt(d * d + d2 * d2));
      return Math.hypot(AimAngleMath.wrap(d3 - arg.getYRot()), d4 - arg.getXRot());
   }

   private void trackAttack(Minecraft arg) {
      boolean flag = arg.options.keyAttack.isDown()
         || arg.screen == null && arg.getWindow() != null && GLFW.glfwGetMouseButton(arg.getWindow().handle(), 0) == 1;
      if (flag) {
         this.lastClickTime = System.currentTimeMillis();
      }
   }

   private boolean canAssist(Minecraft arg, LocalPlayer arg2) {
      if (arg.screen != null || !arg.isWindowActive() || !arg.mouseHandler.isMouseGrabbed() || !arg2.isAlive() || arg2.isSpectator() || arg2.isUsingItem()) {
         return false;
      } else if (!arg.options.getCameraType().isFirstPerson() || arg.options.smoothCamera) {
         return false;
      } else if (arg.gameMode != null && arg.gameMode.isDestroying()) {
         return false;
      } else {
         return !FreeCam.active() && !AutoMace.busy() && !AutoMine.busy() && TrainingCoordinator.mode() != TrainingMode.RECORD && !AncientFarmerModule.busy() ? this.isAllowedItem(arg2.getMainHandItem()) : false;
      }
   }

   private boolean isAllowedItem(ItemStack arg) {
      String text = this.itemsSetting.get();

      return switch (text) {
         case "Any" -> true;
         case "Swords" -> arg.is(ItemTags.SWORDS);
         case "Axes" -> arg.is(ItemTags.AXES);
         default -> arg.is(ItemTags.SWORDS)
            || arg.is(ItemTags.AXES)
            || arg.getItem() instanceof MaceItem
            || arg.getItem() instanceof TridentItem;
      };
   }

   private static MouseAssist getMouseAssist() {
      Jldlc client = Jldlc.getInstance();
      return client != null && client.getModuleManager() != null ? client.getModuleManager().get(MouseAssist.class) : null;
   }

   private void installCursorHook(long l) {
      if (accumulatedDXField == null || accumulatedDYField == null || lastHandleMovementTimeField == null) {
         accumulatedDXField = MappedFieldAccess.find(
            MouseHandler.class,
            "net.minecraft.class_312",
            "field_1789",
            "D"
         );
         accumulatedDYField = MappedFieldAccess.find(MouseHandler.class, "net.minecraft.class_312", "field_1787", "D");
         lastHandleMovementTimeField = MappedFieldAccess.find(
            MouseHandler.class, "net.minecraft.class_312", "field_47842", "D"
         );
      }

      if (accumulatedDXField != null && accumulatedDYField != null && lastHandleMovementTimeField != null) {
         this.accumX = this.accumY = this.appliedX = this.appliedY = 0.0;
         this.lastFrameTime = Double.NaN;
         this.prevFrameTime = Double.NaN;
         this.carryX = this.carryY = this.fracX = this.fracY = 0.0;
         this.dynamics.reset();
         if (this.cursorCallback == null) {
            this.windowHandle = l;
            this.cursorCallback = GLFWCursorPosCallback.create(this::onCursorPos);
            this.originalCursorCallback = GLFW.glfwSetCursorPosCallback(l, this.cursorCallback);
         }

         this.hookActive = true;
      }
   }

   private void removeCursorHook() {
      this.hookActive = false;
      if (this.cursorCallback != null) {
         GLFWCursorPosCallback gLFWCursorPosCallback = GLFW.glfwSetCursorPosCallback(this.windowHandle, this.originalCursorCallback);
         if (gLFWCursorPosCallback != null && gLFWCursorPosCallback.address() == this.cursorCallback.address()) {
            this.cursorCallback.free();
            this.cursorCallback = null;
            this.originalCursorCallback = null;
         } else {
            GLFW.glfwSetCursorPosCallback(this.windowHandle, gLFWCursorPosCallback);
         }
      }
   }

   private void onCursorPos(long l, double d, double e) {
      if (this.originalCursorCallback != null) {
         this.originalCursorCallback.invoke(l, d, e);
      }

      if (this.hookActive) {
         Minecraft.getInstance().execute(this::processMouseFrame);
      }
   }

   private void processMouseFrame() {
      if (this.hookActive && accumulatedDXField != null) {
         Minecraft client = Minecraft.getInstance();

         try {
            double d = accumulatedDXField.getDouble(client.mouseHandler);
            double d2 = accumulatedDYField.getDouble(client.mouseHandler);
            double d3 = lastHandleMovementTimeField.getDouble(client.mouseHandler);
            if (d3 != this.lastFrameTime) {
               double d4 = Double.isNaN(this.prevFrameTime) ? 1.0 : d3 - this.prevFrameTime;
               this.dynamics.frame(d4);
               boolean flag = d4 < 0.25;
               this.carryX = flag ? this.fracX : 0.0;
               this.carryY = flag ? this.fracY : 0.0;
               this.fracX = this.fracY = 0.0;
               this.lastFrameTime = d3;
               this.prevFrameTime = d3;
               this.accumX = d;
               this.accumY = d2;
            } else {
               this.accumX = this.accumX + (d - this.appliedX);
               this.accumY = this.accumY + (d2 - this.appliedY);
            }

            this.assistMouse(client);
            this.appliedX = this.accumX + this.mouseAdjust[0];
            this.appliedY = this.accumY + this.mouseAdjust[1];
            accumulatedDXField.setDouble(client.mouseHandler, this.appliedX);
            accumulatedDYField.setDouble(client.mouseHandler, this.appliedY);
         } catch (IllegalAccessException illegalAccessException) {
            accumulatedDXField = null;
            this.hookActive = false;
         }
      }
   }

   private void assistMouse(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null && (this.accumX != 0.0 || this.accumY != 0.0)) {
         double d = sensitivityFactor(arg, player);
         double d2 = arg.options.invertMouseX().get() ? -1.0 : 1.0;
         double d3 = arg.options.invertMouseY().get() ? -1.0 : 1.0;
         double d4 = this.accumX * d * d2;
         double d5 = this.accumY * d * d3;
         boolean flag = this.isEnabled() && this.assistActive && this.assistStrength > 0.0 && arg.screen == null && arg.mouseHandler.isMouseGrabbed() && !arg.options.smoothCamera;
         if (!flag) {
            this.dynamics.extra(d4, d5, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, this.mouseAdjust);
            this.fracX = this.fracY = 0.0;
            this.mouseAdjust[0] = this.mouseAdjust[1] = 0.0;
         } else {
            double d6 = clamp((System.nanoTime() - this.lastAimTime) / 1.0E9, 0.0, 0.05);
            double d7 = this.aimYaw + this.centerYawVel * d6;
            double d8 = this.aimPitch + this.centerPitchVel * d6;
            double d9 = AimAngleMath.wrap(d7 - player.getYRot());
            double d10 = d8 - player.getXRot();
            double d11 = clampToBand(d9 + this.leftYawBound * this.windowScale, d9 + this.rightYawBound * this.windowScale);
            double d12 = clampToBand(d10 + this.topPitchBound * this.windowScale, d10 + this.bottomPitchBound * this.windowScale);
            this.dynamics.extra(d4, d5, d11, d12, this.centerYawVel * this.smoothedDt, this.centerPitchVel * this.smoothedDt, this.assistGain, this.assistStrength, this.mouseAdjust);
            double d13 = this.mouseAdjust[0] / d * d2 + this.carryX;
            double d14 = this.mouseAdjust[1] / d * d3 + this.carryY;
            double d15 = Math.rint(d13);
            double d16 = Math.rint(d14);
            this.fracX = d13 - d15;
            this.fracY = d14 - d16;
            this.mouseAdjust[0] = d15;
            this.mouseAdjust[1] = d16;
         }
      } else {
         this.mouseAdjust[0] = this.mouseAdjust[1] = 0.0;
      }
   }

   private static double clampToBand(double d, double e) {
      return d > 0.0 ? d : (e < 0.0 ? e : 0.0);
   }

   private static double sensitivityFactor(Minecraft arg, LocalPlayer arg2) {
      double d = (Double)arg.options.sensitivity().get() * 0.6F + 0.2F;
      double d2 = d * d * d;
      boolean flag = arg.options.getCameraType().isFirstPerson() && arg2.isScoping();
      return (flag ? d2 : d2 * 8.0) * 0.15;
   }

   private static double smoothstep(double d, double e, double f) {
      double d2 = clamp((f - d) / (e - d), 0.0, 1.0);
      return d2 * d2 * (3.0 - 2.0 * d2);
   }

   private static double clamp(double d, double e, double f) {
      return d < e ? e : (d > f ? f : d);
   }
}
