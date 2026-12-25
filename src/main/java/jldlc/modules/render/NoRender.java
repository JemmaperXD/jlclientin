package jldlc.modules.render;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.internal.ConditionalFogEnvironment;
import jldlc.internal.MappedFieldAccess;
import jldlc.internal.OptionOverride;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.DarknessFogEnvironment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogRenderer;

public class NoRender extends Module {
   private static NoRender instance;
   public final BoolSetting fire = this.add(new BoolSetting("Fire", true));
   public final BoolSetting lava = this.add(new BoolSetting("Lava", true));
   public final BoolSetting scoreboard = this.add(new BoolSetting("Scoreboard", false));
   public final BoolSetting hurtShake = this.add(new BoolSetting("Hurt shake", true));
   public final BoolSetting walkShake = this.add(new BoolSetting("View bobbing", false));
   public final BoolSetting darkness = this.add(new BoolSetting("Darkness", true));
   public final BoolSetting blindness = this.add(new BoolSetting("Blindness", false));
   public final BoolSetting nausea = this.add(new BoolSetting("Nausea", true));
   public final BoolSetting attackIndicator = this.add(new BoolSetting("Attack indicator", false));
   public final BoolSetting effects = this.add(new BoolSetting("Effects", false));
   public final BoolSetting bossBar = this.add(new BoolSetting("Boss bar", false));
   public final BoolSetting bubbles = this.add(new BoolSetting("Bubbles", false));
   public final BoolSetting glowing = this.add(new BoolSetting("Glowing", false));
   public final BoolSetting rain = this.add(new BoolSetting("Rain", false));
   public final BoolSetting vignette = this.add(new BoolSetting("Vignette", true));
   public final BoolSetting pumpkin = this.add(new BoolSetting("Pumpkin", true));
   private static final OptionOverride<Double> damageTiltOverride = new OptionOverride<>(arg -> arg.options.damageTiltStrength());
   private static final OptionOverride<Boolean> bobViewOverride = new OptionOverride<>(arg -> arg.options.bobView());
   private static final OptionOverride<AttackIndicatorStatus> attackIndicatorOverride = new OptionOverride<>(arg -> arg.options.attackIndicator());
   private static final OptionOverride<Double> darknessOverride = new OptionOverride<>(arg -> arg.options.darknessEffectScale());
   private static boolean fogPatched;
   private static EntityDataAccessor<List<ParticleOptions>> particleDataAccessor;
   private static boolean particleFieldFound;

   public NoRender() {
      super("NoRender", "Hides effects and HUD parts you pick", Category.RENDER);
      instance = this;
   }

   private static boolean hides(BoolSetting boolSetting) {
      return instance != null && instance.isEnabled() && boolSetting.get();
   }

   public static boolean hidesScoreboard() {
      return instance != null && hides(instance.scoreboard);
   }

   public static boolean hidesBossBar() {
      return instance != null && hides(instance.bossBar);
   }

   public static boolean hidesAir() {
      return instance != null && hides(instance.bubbles);
   }

   public static boolean hidesEffectIcons() {
      return instance != null && hides(instance.effects);
   }

   public static boolean hidesPumpkin(Minecraft arg) {
      return instance != null
         && hides(instance.pumpkin)
         && arg.player != null
         && arg.options.getCameraType().isFirstPerson()
         && arg.player.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN);
   }

   @Override
   protected void onEnable() {
      patchFogRules();
   }

   @Override
   protected void onDisable() {
      damageTiltOverride.release();
      bobViewOverride.release();
      attackIndicatorOverride.release();
      darknessOverride.release();
   }

   @Override
   public void onStartTick(Minecraft arg) {
      if (this.effects.get()) {
         clearParticles(arg.level);
      }

      this.applyTweaks(arg);
   }

   @Override
   public void onEndTick(Minecraft arg) {
      this.applyTweaks(arg);
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      if (this.fire.get()) {
         hideFire(arg);
      }
   }

   private void applyTweaks(Minecraft arg) {
      patchFogRules();
      boolean flag = OptionOverride.suspended(arg);
      applyOverride(damageTiltOverride, this.hurtShake.get() && !flag, 0.0);
      applyOverride(bobViewOverride, this.walkShake.get() && !flag, false);
      applyOverride(attackIndicatorOverride, this.attackIndicator.get() && !flag, AttackIndicatorStatus.OFF);
      applyOverride(darknessOverride, this.darkness.get() && !flag, 0.0);
      LocalPlayer player = arg.player;
      if (player != null) {
         if (this.fire.get()) {
            hideFire(arg);
         }

         if (this.nausea.get()) {
            player.portalEffectIntensity = 0.0F;
            player.oPortalEffectIntensity = 0.0F;
         }

         if (this.rain.get() && arg.level != null) {
            arg.level.setRainLevel(0.0F);
            arg.level.setThunderLevel(0.0F);
         }

         if (this.vignette.get()) {
            arg.gui.vignetteBrightness = 0.0F;
         }
      }
   }

   private static <T> void applyOverride(OptionOverride<T> arg, boolean bl, T object) {
      if (bl) {
         arg.override(object);
      } else {
         arg.release();
      }
   }

   private static void hideFire(Minecraft arg) {
      if (arg.player != null && arg.player.isOnFire()) {
         arg.player.setSharedFlagOnFire(false);
      }
   }

   private static void clearParticles(ClientLevel arg) {
      if (arg != null) {
         if (!particleFieldFound) {
            particleFieldFound = true;
            Field field = MappedFieldAccess.find(LivingEntity.class, "net.minecraft.class_1309", "field_49792", "Lnet/minecraft/class_2940;");

            try {
               particleDataAccessor = field == null ? null : (EntityDataAccessor)field.get(null);
            } catch (RuntimeException | ReflectiveOperationException reflectiveOperationException) {
               particleDataAccessor = null;
            }
         }

         if (particleDataAccessor != null) {
            for (Entity entity : arg.entitiesForRendering()) {
               if (entity instanceof LivingEntity living && !((List)living.getEntityData().get(particleDataAccessor)).isEmpty()) {
                  living.getEntityData().set(particleDataAccessor, List.of());
               }
            }
         }
      }
   }

   public static void afterExtraction(LevelRenderState arg) {
      if (instance != null && hides(instance.glowing)) {
         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            entityRenderState.outlineColor = 0;
         }
      }
   }

   private static void patchFogRules() {
      if (!fogPatched) {
         fogPatched = true;

         try {
            Field field = MappedFieldAccess.find(FogRenderer.class, "net.minecraft.class_758", "field_60586", "Ljava/util/List;");
            if (field == null) {
               return;
            }

            List list = (List)field.get(null);

            for (int i = 0; i < list.size(); i++) {
               FogEnvironment fogModifier = (FogEnvironment)list.get(i);
               if (fogModifier instanceof LavaFogEnvironment) {
                  list.set(i, new ConditionalFogEnvironment(fogModifier, () -> instance != null && hides(instance.lava)));
               } else if (fogModifier instanceof BlindnessFogEnvironment) {
                  list.set(i, new ConditionalFogEnvironment(fogModifier, () -> instance != null && hides(instance.blindness)));
               } else if (fogModifier instanceof DarknessFogEnvironment) {
                  list.set(i, new ConditionalFogEnvironment(fogModifier, () -> instance != null && hides(instance.darkness)));
               }
            }
         } catch (Throwable throwable) {
            JLog.out.println("fog rules can't be changed: " + throwable);
         }
      }
   }

   public static void restoreFogRules() {
      try {
         Field field = MappedFieldAccess.find(FogRenderer.class, "net.minecraft.class_758", "field_60586", "Ljava/util/List;");
         if (field == null) {
            return;
         }
         List list = (List)field.get(null);
         for (int i = 0; i < list.size(); i++) {
            Object item = list.get(i);
            if (item instanceof ConditionalFogEnvironment conditional) {
               list.set(i, conditional.delegate());
            }
         }
      } catch (Throwable ignored) {
      }
   }
}
