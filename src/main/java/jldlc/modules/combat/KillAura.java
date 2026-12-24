package jldlc.modules.combat;

import jldlc.config.ConfigManager;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.FriendList;
import jldlc.internal.AuraTargetState;
import jldlc.internal.HumanAimSolver;
import jldlc.internal.SilentRotationController;
import jldlc.internal.AimModel;
import jldlc.internal.TrainingMode;
import jldlc.internal.TrainingCoordinator;
import jldlc.internal.NeuroProfile;
import jldlc.internal.HealthSnapshot;
import jldlc.internal.EntityHealthReader;
import jldlc.internal.KeyCodes;
import jldlc.modules.Category;
import jldlc.modules.Module;
import jldlc.modules.player.AutoTool;
import jldlc.modules.player.FreeCam;
import jldlc.modules.player.ServerHelper;
import java.util.Locale;
import java.util.Random;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.MaceItem;

public class KillAura extends Module {
   private final EnumSetting rotationMode = this.add(
      new EnumSetting(
         "Rotation",
         "Silent",
         "Silent",
         "Client"
      )
   );
   private final EnumSetting aimMode = this.add(
      new EnumSetting("Aim", "Neural", "Neural", "Shard")
   );
   private final EnumSetting neuralModel = this.add(
      new EnumSetting(
         "Neural model",
         "Profile 1",
         "Profile 1",
         "Studio"
      )
   );
   private final StringSetting auraProfile = this.add(new StringSetting("Aura profile", "", 32));
   private final NumberSetting speed = this.add(new NumberSetting("Speed", 1.0, 0.3, 1.6, 0.05).percent());
   private final NumberSetting vertical = this.add(new NumberSetting("Vertical", 1.0, 0.0, 1.0, 0.05).percent());
   private final EnumSetting aimHeightMode = this.add(
      new EnumSetting(
         "Aim height", "Model", "Model", "Custom"
      )
   );
   private final NumberSetting heightFrom = this.add(new NumberSetting("Height from", 0.45, 0.0, 1.0, 0.05).percent());
   private final NumberSetting heightTo = this.add(new NumberSetting("Height to", 0.85, 0.0, 1.0, 0.05).percent());
   private final NumberSetting fov = this.add(new NumberSetting("FOV", 360.0, 10.0, 360.0, 5.0).unit("°"));
   private final NumberSetting distance = this.add(
      new NumberSetting("Distance", 4.0, 2.0, 6.0, 0.1).suffix("m")
   );
   private final EnumSetting items = this.add(
      new EnumSetting(
         "Items",
         "Weapons",
         "Weapons",
         "Swords",
         "Axes",
         "Any"
      )
   );
   private final EnumSetting priority = this.add(
      new EnumSetting(
         "Priority",
         "Angle",
         "Angle",
         "Distance",
         "Health"
      )
   );
   private final BoolSetting crits = this.add(new BoolSetting("Crits", true));
   private final BoolSetting moveFix = this.add(new BoolSetting("Move fix", true));
   private final BoolSetting returnView = this.add(new BoolSetting("Return view", false));
   private final BoolSetting players = this.add(new BoolSetting("Players", true));
   private final BoolSetting mobs = this.add(new BoolSetting("Mobs", false));
   private final BoolSetting throughWalls = this.add(new BoolSetting("Through walls", false));
   private static final double kwz = 1.2;
   private static final int kxa = 2;
   private static final double MOVE_DEADZONE = Math.sin(Math.toRadians(22.5));
   private static final int kxc = 8;
   private static final int kxd = 2;
   private final Random random = new Random();
   private static KillAura INSTANCE;
   private final SilentRotationController rotations = new SilentRotationController();
   private final EmbeddedTriggerBot triggerBot = EmbeddedTriggerBot.embedded(this::isTargetType);
   private final AuraTargetState targetState = new AuraTargetState();
   private final HumanAimSolver aimSolver = new HumanAimSolver(this.targetState);
   private Entity lastTarget;
   private Vec3 lastTargetPos;
   private double targetGroundY;
   private boolean moveKeysOverridden;
   private boolean fighting;
   private boolean returningView;
   private LocalPlayer returningPlayer;
   private NeuroProfile loadedProfile;
   private String loadedProfileName = "";
   private AimModel studioAimModel;
   private long studioModelLoadedAt;
   private int kxv = 2;

   public KillAura() {
      super(
         "KillAura",
         "Fights the nearest target with the neural rotation",
         Category.COMBAT
      );
      INSTANCE = this;
      this.moveFix.visibleWhen(() -> this.rotationMode.is("Silent"));
      this.returnView.visibleWhen(() -> this.rotationMode.is("Client"));
      this.neuralModel.visibleWhen(() -> this.aimMode.is("Neural"));
      this.speed.visibleWhen(() -> this.aimMode.is("Neural") && !this.neuralModel.is("Studio"));
      this.vertical.visibleWhen(() -> this.aimMode.is("Neural") && !this.neuralModel.is("Studio"));
      this.aimHeightMode.visibleWhen(() -> this.aimMode.is("Neural") && !this.neuralModel.is("Studio"));
      this.heightFrom
         .visibleWhen(() -> this.aimMode.is("Neural") && !this.neuralModel.is("Studio") && this.aimHeightMode.is("Custom"));
      this.heightTo
         .visibleWhen(
            () -> this.aimMode.is("Neural")
               && !this.neuralModel.is("Studio")
               && this.aimHeightMode.is("Custom")
         );
      this.auraProfile.visibleWhen(() -> false);
   }

   public static NeuroProfile studioProfile() {
      KillAura killAura = INSTANCE;
      if (killAura == null) {
         return null;
      } else {
         String text = killAura.auraProfile.get();
         if (text != null && !text.isBlank()) {
            if (killAura.loadedProfile == null || !text.equals(killAura.loadedProfileName)) {
               killAura.loadedProfileName = text;
               killAura.loadedProfile = NeuroProfile.open(text);
            }

            return killAura.loadedProfile;
         } else {
            killAura.loadedProfile = null;
            killAura.loadedProfileName = "";
            return null;
         }
      }
   }

   public static boolean usesStudio(NeuroProfile arg) {
      KillAura killAura = INSTANCE;
      return killAura != null && arg != null && killAura.neuralModel.is("Studio") && studioProfile() == arg;
   }

   public static void useStudio(NeuroProfile arg) {
      KillAura killAura = INSTANCE;
      if (killAura != null) {
         killAura.auraProfile.set(arg == null ? "" : arg.name);
         killAura.loadedProfile = arg;
         killAura.loadedProfileName = arg == null ? "" : arg.name;
         killAura.neuralModel.set(arg == null ? "Profile 1" : "Studio");
         killAura.studioModelLoadedAt = 0L;
         ConfigManager.autoSaveLater();
      }
   }

   private AimModel aimModel() {
      if (!this.neuralModel.is("Studio")) {
         return AimModel.profile1();
      } else {
         long l = System.currentTimeMillis();
         if (l - this.studioModelLoadedAt > 1000L) {
            this.studioModelLoadedAt = l;
            NeuroProfile tiq2 = studioProfile();
            this.studioAimModel = tiq2 == null ? null : tiq2.auraModel();
         }

         return this.studioAimModel != null ? this.studioAimModel : AimModel.profile1();
      }
   }

   public static Entity target() {
      return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE.rotations.target() : null;
   }

   public static String debug() {
      if (INSTANCE == null) {
         return "off";
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         return String.format(
            Locale.ROOT,
            "offset=%s fighting=%s idle=%s view=%.1f/%.1f shard[%s] bot[%s]",
            INSTANCE.rotations.debugOffsets(),
            INSTANCE.fighting,
            INSTANCE.rotations.idle(),
            player == null ? 0.0 : INSTANCE.rotations.serverYaw(player),
            player == null ? 0.0 : INSTANCE.rotations.serverPitch(player),
            INSTANCE.aimSolver.debug(),
            INSTANCE.triggerBot.trace()
         );
      }
   }

   public static boolean returning() {
      return INSTANCE != null && INSTANCE.returningView;
   }

   @Override
   public boolean ticksWhenOff() {
      return this.returningView;
   }

   @Override
   protected void onEnable() {
      if (!this.returningView) {
         this.rotations.reset();
      }

      this.returningView = false;
      this.returningPlayer = null;
      this.fighting = false;
      this.aimSolver.enabled();
      this.triggerBot.onEnable();
   }

   @Override
   protected void onDisable() {
      this.triggerBot.onDisable();
      this.fighting = false;
      LocalPlayer player = this.mc.player;
      if (this.rotationMode.is("Silent") && player != null && player.isAlive() && !this.rotations.idle()) {
         this.rotations.hit(2 + this.random.nextInt(3));
         this.returningView = true;
         this.returningPlayer = player;
      } else {
         this.rotations.end(player);
         this.restoreMoveKeys(this.mc);
         this.rotations.reset();
      }
   }

   @Override
   public void onStartTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (!this.isEnabled()) {
         if (this.returningView && player == this.returningPlayer) {
            this.rotations.begin(player);
            if (this.moveFix.get() && !this.rotations.idle() && arg.screen == null) {
               this.applyMoveFix(arg, player);
            }
         }
      } else {
         boolean flag = this.rotationMode.is("Silent");
         this.rotations.mode(flag, player);
         this.rotations.begin(player);
         if (flag && this.moveFix.get() && !this.rotations.idle() && arg.screen == null) {
            this.applyMoveFix(arg, player);
         }

         if (this.canAct(arg, player) && this.validWeapon(player.getMainHandItem()) && !TriggerBot.moduleOn()) {
            this.triggerBot.crits(this.crits.get());
            this.triggerBot.onStartTick(arg);
         }
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      this.rotations.end(player);
      this.rotations.newTick(player);
      this.restoreMoveKeys(arg);
      AimModel tck2 = this.aimModel();
      boolean flag = tck2 != AimModel.profile1();
      this.rotations.use(tck2, flag ? 1.0 : this.speed.get());
      this.rotations.vertical(flag ? 1.0 : this.vertical.get());
      if (!flag && this.aimHeightMode.is("Custom")) {
         this.rotations.height(this.heightFrom.get(), this.heightTo.get());
      } else {
         this.rotations.height(Double.NaN, Double.NaN);
      }

      this.rotations.verticalAware(false);
      this.rotations.stepCap(flag && tck2.turnCap > 0.0F ? tck2.turnCap : this.rotations.maxTurn());
      this.kxv = flag ? -1 : 2;
      if (!this.isEnabled()) {
         this.updateViewReturn(arg, player);
      } else {
         this.triggerBot.onEndTick(arg);
         Entity entity = this.canAct(arg, player) && this.validWeapon(player.getMainHandItem()) ? this.pickTarget(arg, player) : null;
         if (entity == null) {
            this.aimSolver.targetNull();
            this.targetState.target = null;
            this.lastTarget = null;
            this.lastTargetPos = null;
            if (this.fighting && player.isAlive()) {
               this.rotations.hit(8 + this.random.nextInt(5));
            }

            this.fighting = false;
            this.handleNoTarget(arg, player);
         } else {
            this.fighting = true;
            if (this.aimMode.is("Shard")) {
               this.shardAim(arg, player, entity);
            } else {
               this.rotations.track(arg, player, entity, this.kxv);
            }
         }
      }
   }

   private void shardAim(Minecraft arg, LocalPlayer arg2, Entity arg3) {
      float f = this.rotations.serverYaw(arg2);
      float f2 = this.rotations.serverPitch(arg2);
      AABB box2 = arg3.getBoundingBox();
      Vec3 vec = arg2.getEyePosition();
      Vec3 vec2 = box2.getCenter();
      double d = vec2.x - vec.x;
      double d2 = vec2.y - vec.y;
      double d3 = vec2.z - vec.z;
      this.targetState.target = arg3;
      this.targetState.box = box2;
      this.targetState.yawToTarget = (float)(Math.toDegrees(Math.atan2(d3, d)) - 90.0);
      this.targetState.pitchToTarget = (float)(-Math.toDegrees(Math.atan2(d2, Math.hypot(d, d3))));
      this.targetState.strikeIn = this.triggerBot.strikeIn(arg, arg2, arg3, this.crits.get());
      this.targetState.attackReady = this.targetState.strikeIn == 0;
      this.predictTarget(arg3, vec, vec2);
      if (this.aimSolver.rotate(f, f2)) {
         this.rotations.turnBy(arg, arg2, arg3, this.aimSolver.yaw() - f, this.aimSolver.pitch() - f2);
      }
   }

   private void predictTarget(Entity arg, Vec3 arg2, Vec3 arg3) {
      Vec3 vec = arg.position();
      Vec3 vec2 = arg == this.lastTarget && this.lastTargetPos != null ? vec.subtract(this.lastTargetPos) : Vec3.ZERO;
      if (vec2.lengthSqr() > 1.0) {
         vec2 = Vec3.ZERO;
      }

      if (arg != this.lastTarget || arg.onGround()) {
         this.targetGroundY = vec.y;
      }

      this.lastTarget = arg;
      this.lastTargetPos = vec;
      double d = arg3.x;
      double d2 = arg3.y;
      double d3 = arg3.z;
      double d4 = arg.onGround() ? 0.0 : vec2.y;
      double d5 = arg3.y - (vec.y - this.targetGroundY);

      for (int i = 0; i < 16; i++) {
         this.targetState.eyeAt[i] = arg2.add(this.triggerBot.selfOffset(i));
         this.targetState.targetAt[i] = new Vec3(d, d2, d3);
         d += vec2.x;
         d3 += vec2.z;
         if (d4 != 0.0 || d2 > d5) {
            d2 += d4;
            d4 = (d4 - 0.08) * 0.98;
            if (d2 < d5) {
               d2 = d5;
               d4 = 0.0;
            }
         }
      }
   }

   private void updateViewReturn(Minecraft arg, LocalPlayer arg2) {
      if (arg2 != this.returningPlayer || arg2 == null || !arg2.isAlive() || !this.rotationMode.is("Silent") || this.rotations.home(arg, arg2)) {
         this.rotations.reset();
         this.returningView = false;
         this.returningPlayer = null;
      }
   }

   private void handleNoTarget(Minecraft arg, LocalPlayer arg2) {
      if (!arg2.isAlive()) {
         this.rotations.forget();
      } else if (!this.returnView.get() && !this.rotationMode.is("Silent")) {
         this.rotations.release();
      } else {
         this.rotations.home(arg, arg2);
      }
   }

   private void applyMoveFix(Minecraft arg, LocalPlayer arg2) {
      Options options = arg.options;
      double d = (KeyCodes.isPhysicallyDown(arg, options.keyUp) ? 1 : 0) - (KeyCodes.isPhysicallyDown(arg, options.keyDown) ? 1 : 0);
      double d2 = (KeyCodes.isPhysicallyDown(arg, options.keyLeft) ? 1 : 0) - (KeyCodes.isPhysicallyDown(arg, options.keyRight) ? 1 : 0);
      if (d != 0.0 || d2 != 0.0) {
         double d3 = Math.toRadians(this.rotations.cameraYaw(arg2));
         double d4 = d2 * Math.cos(d3) - d * Math.sin(d3);
         double d5 = d * Math.cos(d3) + d2 * Math.sin(d3);
         double d6 = Math.hypot(d4, d5);
         double d7 = Math.toRadians(arg2.getYRot());
         double d8 = (d5 * Math.cos(d7) - d4 * Math.sin(d7)) / d6;
         double d9 = (d4 * Math.cos(d7) + d5 * Math.sin(d7)) / d6;
         options.keyUp.setDown(d8 > MOVE_DEADZONE);
         options.keyDown.setDown(d8 < -MOVE_DEADZONE);
         options.keyLeft.setDown(d9 > MOVE_DEADZONE);
         options.keyRight.setDown(d9 < -MOVE_DEADZONE);
         this.moveKeysOverridden = true;
      }
   }

   private void restoreMoveKeys(Minecraft arg) {
      if (this.moveKeysOverridden && arg.options != null) {
         this.moveKeysOverridden = false;

         for (KeyMapping keyBinding : new KeyMapping[]{arg.options.keyUp, arg.options.keyDown, arg.options.keyLeft, arg.options.keyRight}) {
            keyBinding.setDown(arg.screen == null && KeyCodes.isPhysicallyDown(arg, keyBinding));
         }
      }
   }

   private Entity pickTarget(Minecraft arg, LocalPlayer arg2) {
      Vec3 vec = arg2.getEyePosition();
      double d = this.distance.get();
      double d2 = this.fov.get() * 0.5;
      float f = this.rotations.serverYaw(arg2);
      Entity entity = this.rotations.target();
      if (entity != null && this.isValidTarget(arg2, entity) && withinDistance(vec, entity, d) && angleDiffTo(f, vec, entity) <= d2 * 1.2) {
         return entity;
      } else {
         Entity entity2 = null;
         double d3 = Double.MAX_VALUE;

         for (Entity entity3 : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.isValidTarget(arg2, arg2x))) {
            if (withinDistance(vec, entity3, d)) {
               double d4 = angleDiffTo(f, vec, entity3);
               if (!(d4 > d2)) {
                  String text = this.priority.get();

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

   private boolean isTargetType(Entity arg) {
      return arg instanceof Player player ? this.players.get() && !player.isSpectator() && !FriendList.protects(player) : this.mobs.get() && arg instanceof Enemy;
   }

   private boolean isValidTarget(LocalPlayer arg, Entity arg2) {
      return arg2 != arg && arg2 instanceof LivingEntity living && living.isAlive() && arg2.isAttackable() && this.isTargetType(arg2)
         ? this.throughWalls.get() || arg.hasLineOfSight(arg2)
         : false;
   }

   private static double targetHealth(LivingEntity arg) {
      HealthSnapshot vyd2 = EntityHealthReader.of(arg);
      return vyd2.unknown() ? 100.0 : vyd2.total();
   }

   private static boolean withinDistance(Vec3 arg, Entity arg2, double d) {
      return arg2.getBoundingBox().distanceToSqr(arg) <= d * d;
   }

   private static double angleDiffTo(float f, Vec3 arg, Entity arg2) {
      Vec3 vec = arg2.position();
      double d = Math.toDegrees(Math.atan2(vec.z - arg.z, vec.x - arg.x)) - 90.0;
      return Math.abs(Mth.wrapDegrees(d - f));
   }

   private boolean canAct(Minecraft arg, LocalPlayer arg2) {
      return arg.screen == null
         && arg2.isAlive()
         && !arg2.isSpectator()
         && !arg2.isUsingItem()
         && !arg2.isHandsBusy()
         && !FreeCam.active()
         && !ServerHelper.busy()
         && !KeyPearl.busy()
         && !AutoTool.busy()
         && !AutoMace.busy()
         && TrainingCoordinator.mode() != TrainingMode.RECORD
         && (arg.gameMode == null || !arg.gameMode.isDestroying());
   }

   private boolean validWeapon(ItemStack arg) {
      String text = this.items.get();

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
}
