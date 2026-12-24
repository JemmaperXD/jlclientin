package jldlc.modules.combat;

import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.KeybindSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.StringSetting;
import jldlc.internal.FriendList;
import jldlc.internal.NeuroStudioOverlay;
import jldlc.internal.AimModel;
import jldlc.internal.TrainingMode;
import jldlc.internal.TrainingCoordinator;
import jldlc.internal.AimEngine;
import jldlc.internal.NeuroProfile;
import jldlc.internal.TrainingBotPlayer;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.internal.KeyCodes;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.MaceItem;
import org.lwjgl.glfw.GLFW;

public class NeuroAim extends Module {
   private static NeuroAim instance;
   private static NeuroProfile ldt;
   private static String ldu = "";
   private final ActionButtonsSetting studioSetting = this.add(
      new ActionButtonsSetting("Studio", new ActionButton("Open studio", Icons.LAYERS, NeuroStudioOverlay::open))
   );
   private final StringSetting profileSetting = this.add(new StringSetting("Profile", "", 32));
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 1.0, 0.3, 1.6, 0.05).percent());
   private final NumberSetting textureSetting = this.add(new NumberSetting("Texture", 1.0, 0.0, 1.5, 0.05).percent());
   private final NumberSetting verticalSetting = this.add(new NumberSetting("Vertical", 1.0, 0.0, 1.0, 0.05).percent());
   private final NumberSetting fovSetting = this.add(
      new NumberSetting("FOV", 120.0, 20.0, 360.0, 5.0).unit("°")
   );
   private final NumberSetting distanceSetting = this.add(new NumberSetting("Distance", 5.0, 3.0, 8.0, 0.1).suffix("m"));
   private final NumberSetting reactionSetting = this.add(new NumberSetting("Reaction", 120.0, 0.0, 300.0, 10.0).suffix("ms"));
   private final EnumSetting activationSetting = this.add(
      new EnumSetting(
         "Activation",
         "Always",
         "Always",
         "On attack",
         "On key"
      )
   );
   private final KeybindSetting aimKeySetting = this.add(new KeybindSetting("Aim key"));
   private final EnumSetting itemsSetting = this.add(
      new EnumSetting("Items", "Weapons", "Weapons", "Any")
   );
   private final BoolSetting playersSetting = this.add(new BoolSetting("Players", true));
   private final BoolSetting mobsSetting = this.add(new BoolSetting("Mobs", false));
   private final BoolSetting throughWallsSetting = this.add(new BoolSetting("Through walls", false));
   private final BoolSetting yieldToMouseSetting = this.add(new BoolSetting("Yield to mouse", true));
   private final KeybindSetting stopKeySetting = this.add(new KeybindSetting("Stop stands", 269));
   private final AimEngine aimEngine = new AimEngine();
   private long lastAttackTime;
   private long lastModelRefresh;

   public NeuroAim() {
      super("NeuroAim", "Aim trained on your own rotation", Category.COMBAT);
      instance = this;
      this.profileSetting.visibleWhen(() -> false);
      this.aimKeySetting.visibleWhen(() -> this.activationSetting.is("On key"));
   }

   public static NeuroAim get() {
      return instance;
   }

   public static NeuroProfile activeProfile() {
      return NeuroRotation.activeProfile();
   }

   public static void activate(NeuroProfile arg) {
      NeuroRotation.activate(arg);
      if (instance != null) {
         instance.lastModelRefresh = 0L;
      }
   }

   public int stopKey() {
      return this.stopKeySetting.get();
   }

   public boolean aiming() {
      return this.isEnabled() && this.aimEngine.aiming();
   }

   public Entity target() {
      return this.aimEngine.target();
   }

   @Override
   protected void onDisable() {
      this.aimEngine.reset();
      this.aimEngine.forgetFrame();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null) {
         long l = System.currentTimeMillis();
         if (l - this.lastModelRefresh > 1000L) {
            this.lastModelRefresh = l;
            NeuroProfile tiq2 = activeProfile();
            AimModel tck2 = tiq2 == null ? null : tiq2.model();
            this.aimEngine.use(tck2);
         }

         this.trackAttack(arg);
         this.aimEngine.tune(this.speedSetting.get(), this.textureSetting.get(), this.verticalSetting.get());
         Entity entity = this.canAim(arg, player) ? this.findTarget(arg, player) : null;
         int i = (int)Math.round(this.reactionSetting.get() / 50.0);
         this.aimEngine.tick(arg, player, entity, i, this.yieldToMouseSetting.get());
      }
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      LocalPlayer player = arg.player;
      if (player != null && arg.screen == null && arg.mouseHandler.isMouseGrabbed()) {
         this.aimEngine.frame(arg, player);
      } else {
         this.aimEngine.forgetFrame();
      }
   }

   private void trackAttack(Minecraft arg) {
      if (arg.options.keyAttack.isDown()
         || arg.screen == null && arg.getWindow() != null && GLFW.glfwGetMouseButton(arg.getWindow().handle(), 0) == 1) {
         this.lastAttackTime = System.currentTimeMillis();
      }
   }

   private boolean canAim(Minecraft arg, LocalPlayer arg2) {
      if (!this.aimEngine.ready()
         || arg.screen != null
         || !arg.isWindowActive()
         || !arg.mouseHandler.isMouseGrabbed()
         || !arg2.isAlive()
         || arg2.isSpectator()
         || TrainingCoordinator.mode() == TrainingMode.RECORD) {
         return false;
      } else if (arg.gameMode != null && arg.gameMode.isDestroying()) {
         return false;
      } else if (!arg2.isUsingItem() && !AutoMace.busy()) {
         String text = this.activationSetting.get();
         switch (text) {
            case "On attack":
               if (System.currentTimeMillis() - this.lastAttackTime > 650L) {
                  return false;
               }
               break;
            case "On key":
               if (!KeyCodes.isDown(arg, this.aimKeySetting.get())) {
                  return false;
               }
         }

         return this.isWeapon(arg2.getMainHandItem());
      } else {
         return false;
      }
   }

   private boolean isWeapon(ItemStack arg) {
      return this.itemsSetting.is("Any")
         ? true
         : arg.is(ItemTags.SWORDS)
            || arg.is(ItemTags.AXES)
            || arg.getItem() instanceof MaceItem
            || arg.getItem() instanceof TridentItem;
   }

   private Entity findTarget(Minecraft arg, LocalPlayer arg2) {
      Vec3 vec = arg2.getEyePosition();
      double d = this.distanceSetting.get();
      double d2 = this.fovSetting.get() * 0.5;
      Entity entity = this.aimEngine.target();
      if (entity != null && this.isValidTarget(arg2, entity) && withinDistance(vec, entity, d) && angularDistance(arg2, vec, entity) <= Math.min(180.0, d2 * 1.25)) {
         return entity;
      } else {
         Entity entity2 = null;
         double d3 = Double.MAX_VALUE;

         for (Entity entity3 : arg.level.getEntities(arg2, arg2.getBoundingBox().inflate(d + 1.0), arg2x -> this.isValidTarget(arg2, arg2x))) {
            if (withinDistance(vec, entity3, d)) {
               double d4 = angularDistance(arg2, vec, entity3);
               if (!(d4 > d2) && d4 < d3) {
                  d3 = d4;
                  entity2 = entity3;
               }
            }
         }

         return entity2;
      }
   }

   private boolean isValidTarget(LocalPlayer arg, Entity arg2) {
      if (!(arg2 != arg && arg2 instanceof LivingEntity living) || !living.isAlive() || !arg2.isAttackable()) {
         return false;
      } else if (arg2 instanceof TrainingBotPlayer) {
         return TrainingCoordinator.mode() == TrainingMode.TEST;
      } else {
         if (arg2 instanceof Player player) {
            if (!this.playersSetting.get() || player.isSpectator() || FriendList.protects(player)) {
               return false;
            }
         } else if (!this.mobsSetting.get() || !(arg2 instanceof Enemy)) {
            return false;
         }

         return this.throughWallsSetting.get() || arg.hasLineOfSight(arg2);
      }
   }

   private static boolean withinDistance(Vec3 arg, Entity arg2, double d) {
      return arg2.getBoundingBox().distanceToSqr(arg) <= d * d;
   }

   private static double angularDistance(LocalPlayer arg, Vec3 arg2, Entity arg3) {
      Vec3 vec = arg3.getBoundingBox().getCenter();
      double d = Math.toDegrees(Math.atan2(vec.z - arg2.z, vec.x - arg2.x)) - 90.0;
      double d2 = -Math.toDegrees(
         Math.atan2(vec.y - arg2.y, Math.hypot(vec.x - arg2.x, vec.z - arg2.z))
      );
      double d3 = Mth.wrapDegrees(d - arg.getYRot());
      double d4 = d2 - arg.getXRot();
      return Math.sqrt(d3 * d3 + d4 * d4 * 0.25);
   }
}
