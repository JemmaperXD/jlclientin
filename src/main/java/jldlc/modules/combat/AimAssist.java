package jldlc.modules.combat;

import jldlc.config.ConfigManager;
import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.internal.FriendList;
import jldlc.internal.TargetFilterSettings;
import jldlc.internal.AncientFarmerModule;
import jldlc.internal.AimTargetWindow;
import jldlc.internal.AimAngleMath;
import jldlc.internal.AimModel;
import jldlc.internal.TrainingMode;
import jldlc.internal.TrainingCoordinator;
import jldlc.internal.AimEngine;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.HealthSnapshot;
import jldlc.internal.EntityHealthReader;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.AutoMine;
import jldlc.modules.player.FreeCam;
import java.lang.reflect.Field;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.MaceItem;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;

public class AimAssist extends Module {
   private final ActionButtonsSetting presetSetting = this.add(
      new ActionButtonsSetting("Preset", new ActionButton("FT", Icons.CHECK, this::kit))
   );
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 1.0, 0.3, 1.6, 0.05).percent());
   private final NumberSetting aimSmoothSetting = this.add(new NumberSetting("Aim smooth", 0.5, 0.0, 1.0, 0.05).percent());
   private final NumberSetting aimMaxSpeedSetting = this.add(
      new NumberSetting("Aim max speed", 30.0, 5.0, 90.0, 1.0).suffix("°/t")
   );
   private final NumberSetting aimReactionSetting = this.add(
      new NumberSetting("Aim reaction", 100.0, 0.0, 300.0, 10.0).suffix("ms")
   );
   private final BoolSetting aimYieldToMouseSetting = this.add(new BoolSetting("Aim yield to mouse", false));
   private final BoolSetting aimOnlyWhileMovingSetting = this.add(new BoolSetting("Aim only while moving", false));
   private final NumberSetting aimTowardTargetSetting = this.add(
      new NumberSetting("Aim toward target", 3.0, 1.0, 3.0, 0.05).suffix("x")
   );
   private final NumberSetting aimAwayFromTargetSetting = this.add(
      new NumberSetting("Aim away from target", 1.0, 0.0, 1.0, 0.05).suffix("x")
   );
   private final NumberSetting fovSetting = this.add(new NumberSetting("FOV", 70.0, 10.0, 360.0, 5.0).unit("°"));
   private final NumberSetting distanceSetting = this.add(new NumberSetting("Distance", 4.5, 2.0, 8.0, 0.1).suffix("m"));
   private final NumberSetting verticalSetting = this.add(new NumberSetting("Vertical", 1.0, 0.0, 1.0, 0.05).percent());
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
   private final EnumSetting prioritySetting = this.add(
      new EnumSetting(
         "Priority",
         "Angle",
         "Angle",
         "Distance",
         "Health"
      )
   );
   private final BoolSetting clickOnlySetting = this.add(new BoolSetting("Click only", false));
   private final BoolSetting playersSetting = this.add(new BoolSetting("Players", true));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Mobs", false));
   private final BoolSetting throughWallsSetting = this.add(new BoolSetting("Through walls", false));
   private final TargetFilterSettings targetFilters = new TargetFilterSettings();
   private static final double khd = 1.2;
   private static final double khe = 1.5;
   private static final int khf = 12;
   private static final long TARGET_MEMORY_MS = 1200L;
   private static final long khh = 650L;
   private static final double khi = 1.0;
   private static final double khj = 0.8;
   private static final long khk = 180L;
   private static final double khl = 1.5;
   private static final double khm = 8.0;
   private static final double khn = 350.0;
   private static final double kho = 1000.0;
   private static final double khp = 0.25;
   private static Field accumulatedDXField;
   private static Field accumulatedDYField;
   private static Field lastHandleMovementTimeField;
   private final AimEngine aimEngine;
   private final AimTargetWindow aimWindow;
   private final double[] mouseAdjust;
   private long lastClickTime;
   private Entity target;
   private long windowHandle;
   private GLFWCursorPosCallback originalCursorCallback;
   private GLFWCursorPosCallback cursorCallback;
   private boolean hookActive;
   private double accumX;
   private double accumY;
   private double appliedX;
   private double appliedY;
   private double lastFrameTime;
   private long lastNanoTime;
   private double smoothedDt;
   private double carryX;
   private double carryY;
   private double fracX;
   private double fracY;
   private volatile long lastMouseMoveTime;
   private Entity lastTarget;
   private long lastTargetSeenAt;
   private int lostSightTicks;

   public AimAssist() {
      super("AimAssist", "Smooth aim help with a weapon", Category.COMBAT);
      this.add(this.targetFilters.naked);
      this.add(this.targetFilters.invisible);
      this.add(this.targetFilters.armored);
      this.aimEngine = new AimEngine();
      this.aimWindow = new AimTargetWindow();
      this.mouseAdjust = new double[2];
      this.lastFrameTime = Double.NaN;
      this.smoothedDt = 0.016666666666666666;

      for (Setting setting : new Setting[]{this.aimSmoothSetting, this.aimMaxSpeedSetting, this.aimReactionSetting, this.aimYieldToMouseSetting, this.aimOnlyWhileMovingSetting, this.aimTowardTargetSetting, this.aimAwayFromTargetSetting}) {
         setting.visibleWhen(() -> false);
      }
   }

   private void kit() {
      this.speedSetting.set(0.9);
      this.fovSetting.set(360.0);
      this.distanceSetting.set(4.5);
      this.verticalSetting.set(0.55);
      ConfigManager.autoSaveLater();
   }

   public Entity pilotTarget() {
      return this.isEnabled() ? this.aimEngine.target() : null;
   }

   @Override
   protected void onDisable() {
      this.aimEngine.reset();
      this.aimEngine.forgetFrame();
      this.removeCursorHook();
      this.target = null;
      this.lastNanoTime = 0L;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player == null) {
         this.target = null;
      } else {
         this.aimEngine.use(AimModel.profileOld());
         this.trackAttack(arg);
         this.aimEngine.tune(this.speedSetting.get(), 1.0 * (1.0 - 0.8 * this.aimSmoothSetting.get()), this.verticalSetting.get());
         this.aimEngine.newTick();
         this.aimEngine.cap(this.aimMaxSpeedSetting.get());
         Entity entity = this.canAim(arg, player) ? this.findTarget(arg, player) : null;
         long l = System.currentTimeMillis();
         if (entity != null && this.aimOnlyWhileMovingSetting.get() && l - this.lastMouseMoveTime > 180L) {
            entity = null;
         }

         int i = (int)Math.round(this.aimReactionSetting.get() / 50.0);
         if (entity != null && entity == this.lastTarget && l - this.lastTargetSeenAt < 1200L) {
            i = 0;
         }

         if (entity != null) {
            this.lastTarget = entity;
            this.lastTargetSeenAt = l;
         }

         this.aimEngine.tick(arg, player, entity, i, this.aimYieldToMouseSetting.get());
         this.target = entity;
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      if ((this.cursorCallback == null || !this.hookActive) && arg.getWindow() != null) {
         this.installCursorHook(arg.getWindow().handle());
      }

      long l = System.nanoTime();
      if (this.lastNanoTime != 0L) {
         this.smoothedDt = this.smoothedDt + (Math.min(0.1, (l - this.lastNanoTime) / 1.0E9) - this.smoothedDt) * 0.2;
      }

      this.lastNanoTime = l;
      LocalPlayer player = arg.player;
      if (player != null && arg.screen == null && arg.mouseHandler.isMouseGrabbed()) {
         this.aimEngine.frame(arg, player);
      } else {
         this.aimEngine.forgetFrame();
      }
   }

   private Entity findTarget(Minecraft arg, LocalPlayer arg2) {
      Vec3 vec = arg2.getEyePosition();
      double d = this.distanceSetting.get();
      double d2 = this.fovSetting.get() * 0.5;
      Entity entity = this.aimEngine.target();
      if (entity == null && this.lastTarget != null && System.currentTimeMillis() - this.lastTargetSeenAt < 1200L) {
         entity = this.lastTarget;
      }

      if (entity != null && this.canKeepTarget(arg2, vec, entity, d, d2)) {
         return entity;
      } else {
         this.lostSightTicks = 0;
         Entity entity2 = null;
         double d3 = Double.MAX_VALUE;

         for (Entity entity3 : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.isCandidate(arg2, arg2x))) {
            if (withinDistance(vec, entity3, d)) {
               double d4 = yawDiff(arg2, vec, entity3);
               if (!(d4 > d2)) {
                  String text = this.prioritySetting.get();

                  double d5 = switch (text) {
                     case "Distance" -> entity3.getBoundingBox().distanceToSqr(vec);
                     case "Health" -> entity3 instanceof LivingEntity living ? targetHealth(living) : 100.0;
                     default -> d4;
                  };
                  if (d5 < d3) {
                     d3 = d5;
                     entity2 = entity3;
                  }
               }
            }
         }

         return entity2;
      }
   }

   private boolean canKeepTarget(LocalPlayer arg, Vec3 arg2, Entity arg3, double d, double e) {
      if (arg3.isRemoved() || !this.isValidTarget(arg, arg3, false) || !withinDistance(arg2, arg3, d + 1.5) || yawDiff(arg, arg2, arg3) > e * 1.2) {
         return false;
      } else if (!this.throughWallsSetting.get() && !arg.hasLineOfSight(arg3)) {
         return ++this.lostSightTicks <= 12;
      } else {
         this.lostSightTicks = 0;
         return true;
      }
   }

   private boolean isCandidate(LocalPlayer arg, Entity arg2) {
      return this.isValidTarget(arg, arg2, true);
   }

   private boolean isValidTarget(LocalPlayer arg, Entity arg2, boolean bl) {
      if (arg2 != arg && arg2 instanceof LivingEntity living && living.isAlive() && arg2.isAttackable()) {
         if (arg2 instanceof Player player) {
            if (!this.playersSetting.get() || player.isSpectator() || FriendList.protects(player)) {
               return false;
            }
         } else if (!this.mobsSetting.get() || !(arg2 instanceof Enemy)) {
            return false;
         }

         return !this.targetFilters.allows(arg2) ? false : !bl || this.throughWallsSetting.get() || arg.hasLineOfSight(arg2);
      } else {
         return false;
      }
   }

   private static double targetHealth(LivingEntity arg) {
      HealthSnapshot vyd2 = EntityHealthReader.of(arg);
      return vyd2.unknown() ? 100.0 : vyd2.total();
   }

   private static boolean withinDistance(Vec3 arg, Entity arg2, double d) {
      return arg2.getBoundingBox().distanceToSqr(arg) <= d * d;
   }

   private static double yawDiff(LocalPlayer arg, Vec3 arg2, Entity arg3) {
      Vec3 vec = arg3.position();
      double d = Math.toDegrees(Math.atan2(vec.z - arg2.z, vec.x - arg2.x)) - 90.0;
      return Math.abs(Mth.wrapDegrees(d - arg.getYRot()));
   }

   private void trackAttack(Minecraft arg) {
      boolean flag = arg.options.keyAttack.isDown()
         || arg.screen == null && arg.getWindow() != null && GLFW.glfwGetMouseButton(arg.getWindow().handle(), 0) == 1;
      if (flag) {
         this.lastClickTime = System.currentTimeMillis();
      }
   }

   private boolean canAim(Minecraft arg, LocalPlayer arg2) {
      if (arg.screen != null || !arg.isWindowActive() || !arg.mouseHandler.isMouseGrabbed() || !arg2.isAlive() || arg2.isSpectator()) {
         return false;
      } else if (arg.gameMode != null && arg.gameMode.isDestroying()) {
         return false;
      } else if (arg2.isUsingItem()) {
         return false;
      } else if (AutoMace.busy() || TrainingCoordinator.mode() == TrainingMode.RECORD || AutoMine.busy() || AncientFarmerModule.busy()) {
         return false;
      } else {
         return this.clickOnlySetting.get() && System.currentTimeMillis() - this.lastClickTime > 650L ? false : this.isAllowedItem(arg2.getMainHandItem());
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

   private void installCursorHook(long l) {
      if (accumulatedDXField == null || accumulatedDYField == null || lastHandleMovementTimeField == null) {
         accumulatedDXField = MappedFieldAccess.find(
            MouseHandler.class, "net.minecraft.class_312", "field_1789", "D"
         );
         accumulatedDYField = MappedFieldAccess.find(
            MouseHandler.class,
            "net.minecraft.class_312",
            "field_1787",
            "D"
         );
         lastHandleMovementTimeField = MappedFieldAccess.find(MouseHandler.class, "net.minecraft.class_312", "field_47842", "D");
      }

      if (accumulatedDXField != null && accumulatedDYField != null && lastHandleMovementTimeField != null) {
         this.accumX = this.accumY = this.appliedX = this.appliedY = 0.0;
         this.lastFrameTime = Double.NaN;
         this.carryX = this.carryY = this.fracX = this.fracY = 0.0;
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
            if (d3 == this.lastFrameTime) {
               this.accumX = this.accumX + (d - this.appliedX);
               this.accumY = this.accumY + (d2 - this.appliedY);
            } else {
               boolean flag = !Double.isNaN(this.lastFrameTime) && d3 - this.lastFrameTime < 0.25;
               this.carryX = flag ? this.fracX : 0.0;
               this.carryY = flag ? this.fracY : 0.0;
               this.fracX = this.fracY = 0.0;
               this.lastFrameTime = d3;
               this.accumX = d;
               this.accumY = d2;
            }

            if (this.accumX != 0.0 || this.accumY != 0.0) {
               this.lastMouseMoveTime = System.currentTimeMillis();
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
      this.mouseAdjust[0] = this.mouseAdjust[1] = 0.0;
      LocalPlayer player = arg.player;
      Entity entity = this.target;
      if ((this.accumX != 0.0 || this.accumY != 0.0)
         && this.isEnabled()
         && player != null
         && entity != null
         && entity.isAlive()
         && !entity.isRemoved()
         && arg.screen == null
         && arg.mouseHandler.isMouseGrabbed()
         && !arg.options.smoothCamera
         && arg.options.getCameraType().isFirstPerson()
         && !FreeCam.active()) {
         double d = sensitivityFactor(arg, player);
         float f = arg.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         Vec3 vec = player.getEyePosition(f);
         Vec3 vec2 = entity.getPosition(f);
         if (!(d <= 0.0)
            && AimAngleMath.aim(
               vec.x,
               vec.y,
               vec.z,
               vec2.x,
               vec2.y,
               vec2.z,
               entity.getBbWidth() * 0.5,
               entity.getBbHeight(),
               0.0,
               0.5,
               this.aimWindow
            )) {
            double d2 = arg.options.invertMouseX().get() ? -1.0 : 1.0;
            double d3 = arg.options.invertMouseY().get() ? -1.0 : 1.0;
            double d4 = this.accumX * d * d2;
            double d5 = this.accumY * d * d3;
            double d6 = AimAngleMath.wrap(this.aimWindow.yaw - player.getYRot());
            double d7 = this.aimWindow.pitch - player.getXRot();
            double d8 = clampToBand(d6 + this.aimWindow.leftYawBound, d6 + this.aimWindow.rightYawBound);
            double d9 = clampToBand(d7 + this.aimWindow.topPitchBound, d7 + this.aimWindow.bottomPitchBound);
            double d10 = 1.0 - smoothstep(1.5, 8.0, Math.hypot(d8, d9));
            double d11 = smoothstep(350.0, 1000.0, Math.hypot(d4, d5) / Math.max(0.001, this.smoothedDt));
            double d12 = (this.blendMovement(d4, d8, d6, d10) - d4) * (1.0 - d11);
            double d13 = (this.blendMovement(d5, d9, d7, d10) - d5) * (1.0 - d11) * this.verticalSetting.get();
            double d14 = d12 / d * d2 + this.carryX;
            double d15 = d13 / d * d3 + this.carryY;
            this.mouseAdjust[0] = Math.rint(d14);
            this.mouseAdjust[1] = Math.rint(d15);
            this.fracX = d14 - this.mouseAdjust[0];
            this.fracY = d15 - this.mouseAdjust[1];
         } else {
            this.fracX = this.fracY = 0.0;
         }
      } else {
         this.fracX = this.fracY = 0.0;
      }
   }

   private double blendMovement(double d, double e, double f, double g) {
      if (d == 0.0) {
         return 0.0;
      } else {
         boolean flag = e != 0.0 ? d * e > 0.0 : d * f > 0.0;
         if (!flag) {
            return d * Mth.lerp(g, 1.0, this.aimAwayFromTargetSetting.get());
         } else if (e == 0.0) {
            return d;
         } else {
            double d2 = d * this.aimTowardTargetSetting.get();
            double d3 = Math.max(Math.abs(d), Math.abs(f));
            return Math.abs(d2) > d3 ? Math.copySign(d3, d) : d2;
         }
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
      double d2 = Mth.clamp((f - d) / (e - d), 0.0, 1.0);
      return d2 * d2 * (3.0 - 2.0 * d2);
   }
}
