package jldlc.modules.misc;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.OptionOverride;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Iterator;
import net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CloudStatus;
import net.minecraft.server.level.ParticleStatus;

public class Optimization extends Module {
   private final EnumSetting frameLimit = this.add(
      new EnumSetting(
         "Frame limit",
         "Unlimited",
         "Unlimited",
         "Monitor",
         "Game"
      )
   );
   private final BoolSetting noVsync = this.add(new BoolSetting("No vsync", true));
   private final BoolSetting noEntityShadows = this.add(new BoolSetting("No entity shadows", true));
   private final BoolSetting noClouds = this.add(new BoolSetting("No clouds", true));
   private final BoolSetting fewerParticles = this.add(new BoolSetting("Fewer particles", true));
   private final BoolSetting noBiomeBlend = this.add(new BoolSetting("No biome blend", true));
   private final BoolSetting noMenuBlur = this.add(new BoolSetting("No menu blur", true));
   private final BoolSetting noImprovedTransparency = this.add(new BoolSetting("No improved transparency", true));
   private final BoolSetting fewerFarEntities = this.add(new BoolSetting("Fewer far entities", true));
   private final BoolSetting lightFarPlayers = this.add(new BoolSetting("Light far players", true));
   private final NumberSetting lightFromBlocks = this.add(
      new NumberSetting("Light from", 24.0, 8.0, 64.0, 4.0).suffix("blocks")
   );
   private final BoolSetting hideFarDisplays = this.add(new BoolSetting("Hide far displays", true));
   private final NumberSetting displaysUpTo = this.add(
      new NumberSetting("Displays up to", 32.0, 8.0, 96.0, 4.0).suffix("blocks")
   );
   private final BoolSetting fastLeaves = this.add(new BoolSetting("Fast leaves", false));
   private final BoolSetting noSmoothLighting = this.add(new BoolSetting("No smooth lighting", false));
   private static Optimization INSTANCE;
   private static final OptionOverride<Integer> framerateLimitOverride = new OptionOverride<>(arg -> arg.options.framerateLimit());
   private static final OptionOverride<Boolean> vsyncOverride = new OptionOverride<>(arg -> arg.options.enableVsync());
   private static final OptionOverride<Boolean> entityShadowsOverride = new OptionOverride<>(arg -> arg.options.entityShadows());
   private static final OptionOverride<CloudStatus> cloudsOverride = new OptionOverride<>(arg -> arg.options.cloudStatus());
   private static final OptionOverride<ParticleStatus> particlesOverride = new OptionOverride<>(arg -> arg.options.particles());
   private static final OptionOverride<Integer> biomeBlendOverride = new OptionOverride<>(arg -> arg.options.biomeBlendRadius());
   private static final OptionOverride<Integer> menuBlurOverride = new OptionOverride<>(arg -> arg.options.menuBackgroundBlurriness());
   private static final OptionOverride<Boolean> transparencyOverride = new OptionOverride<>(arg -> arg.options.improvedTransparency());
   private static final OptionOverride<Double> entityDistanceOverride = new OptionOverride<>(arg -> arg.options.entityDistanceScaling());
   private static final OptionOverride<Boolean> cutoutLeavesOverride = new OptionOverride<>(arg -> arg.options.cutoutLeaves());
   private static final OptionOverride<Boolean> ambientOcclusionOverride = new OptionOverride<>(arg -> arg.options.ambientOcclusion());
   private static final int lvd = 260;
   private int graphicsMask = -1;
   private int lastFpsLimit = -1;
   private Boolean lastVsync;
   private static final OptionOverride<?>[] OVERRIDES = new OptionOverride[]{framerateLimitOverride, vsyncOverride, entityShadowsOverride, cloudsOverride, particlesOverride, biomeBlendOverride, menuBlurOverride, transparencyOverride, entityDistanceOverride, cutoutLeavesOverride, ambientOcclusionOverride};

   public Optimization() {
      super(
         "Optimization",
         "More FPS: uncaps frames, heavy effects off",
         Category.MISC
      );
      INSTANCE = this;
      this.lightFromBlocks.visibleWhen(this.lightFarPlayers::get);
      this.displaysUpTo.visibleWhen(this.hideFarDisplays::get);
      this.setEnabled(true);
   }

   public static void afterExtraction(LevelRenderState arg) {
      Optimization optimization = INSTANCE;
      if (optimization != null && optimization.isEnabled() && arg != null) {
         boolean flag = optimization.lightFarPlayers.get();
         boolean flag2 = optimization.hideFarDisplays.get();
         if (flag || flag2) {
            double d = optimization.lightFromBlocks.get() * optimization.lightFromBlocks.get();
            double d2 = optimization.displaysUpTo.get() * optimization.displaysUpTo.get();
            Minecraft client = Minecraft.getInstance();
            int i = client.player != null ? client.player.getId() : Integer.MIN_VALUE;
            Iterator iter = arg.entityRenderStates.iterator();

            while (iter.hasNext()) {
               EntityRenderState entityRenderState = (EntityRenderState)iter.next();
               if (!flag2 || !(entityRenderState.distanceToCameraSq > d2) || !(entityRenderState instanceof ItemDisplayEntityRenderState) && !(entityRenderState instanceof BlockDisplayEntityRenderState)) {
                  if (flag
                     && entityRenderState.distanceToCameraSq > d
                     && entityRenderState instanceof ArmedEntityRenderState armedEntityRenderState
                     && !(entityRenderState instanceof AvatarRenderState playerEntityRenderState && playerEntityRenderState.id == i)) {
                     armedEntityRenderState.rightHandItemState.clear();
                     armedEntityRenderState.leftHandItemState.clear();
                     armedEntityRenderState.headItem.clear();
                  }
               } else {
                  iter.remove();
               }
            }
         }
      }
   }

   private static void releaseAll() {
      for (OptionOverride wbu2 : OVERRIDES) {
         wbu2.release();
      }
   }

   @Override
   protected void onDisable() {
      releaseAll();
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.options != null) {
         this.applyWindowSettings(client);
         if (this.graphicsMask >= 0 && this.graphicsMask != ownGraphicsMask()) {
            reloadChunks(client);
         }
      }

      this.graphicsMask = -1;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      boolean flag = OptionOverride.suspended(arg);
      if (flag) {
         releaseAll();
         this.applyWindowSettings(arg);
      } else {
         int i = arg.getWindow() != null ? arg.getWindow().getRefreshRate() : 0;
         if (this.frameLimit.is("Unlimited")) {
            applyOverride(framerateLimitOverride, true, 260);
         } else {
            applyOverride(framerateLimitOverride, this.frameLimit.is("Monitor") && i >= 30, Math.max(30, Math.min(260, i)));
         }

         applyOverride(vsyncOverride, this.noVsync.get() || this.frameLimit.is("Unlimited"), false);
         applyOverride(entityShadowsOverride, this.noEntityShadows.get(), false);
         applyOverride(cloudsOverride, this.noClouds.get(), CloudStatus.OFF);
         applyOverride(particlesOverride, this.fewerParticles.get() && particlesOverride.own() == ParticleStatus.ALL, ParticleStatus.DECREASED);
         applyOverride(menuBlurOverride, this.noMenuBlur.get(), 0);
         Double num = entityDistanceOverride.own();
         applyOverride(entityDistanceOverride, this.fewerFarEntities.get() && num != null && num > 0.75, 0.75);
         applyOverride(biomeBlendOverride, this.noBiomeBlend.get(), 0);
         applyOverride(transparencyOverride, this.noImprovedTransparency.get(), false);
         applyOverride(cutoutLeavesOverride, this.fastLeaves.get(), false);
         applyOverride(ambientOcclusionOverride, this.noSmoothLighting.get(), false);
         this.applyWindowSettings(arg);
         int i2 = (Boolean.TRUE.equals(arg.options.improvedTransparency().get()) ? 1 : 0)
            | (Boolean.TRUE.equals(arg.options.cutoutLeaves().get()) ? 2 : 0)
            | (Boolean.TRUE.equals(arg.options.ambientOcclusion().get()) ? 4 : 0);
         if (this.graphicsMask < 0) {
            this.graphicsMask = ownGraphicsMask();
         }

         if (i2 != this.graphicsMask) {
            reloadChunks(arg);
            this.graphicsMask = i2;
         }
      }
   }

   private static int ownGraphicsMask() {
      return (Boolean.TRUE.equals(transparencyOverride.own()) ? 1 : 0) | (Boolean.TRUE.equals(cutoutLeavesOverride.own()) ? 2 : 0) | (Boolean.TRUE.equals(ambientOcclusionOverride.own()) ? 4 : 0);
   }

   private void applyWindowSettings(Minecraft arg) {
      Integer num = (Integer)arg.options.framerateLimit().get();
      if (num != null && num != this.lastFpsLimit) {
         this.lastFpsLimit = num;
         arg.getFramerateLimitTracker().setFramerateLimit(num);
      }

      Boolean bool = (Boolean)arg.options.enableVsync().get();
      if (bool != null && !bool.equals(this.lastVsync) && arg.getWindow() != null) {
         this.lastVsync = bool;
         arg.getWindow().updateVsync(bool);
      }
   }

   private static void reloadChunks(Minecraft arg) {
      if (arg.levelRenderer != null && arg.level != null) {
         arg.levelRenderer.allChanged();
      }
   }

   private static <T> void applyOverride(OptionOverride<T> arg, boolean bl, T object) {
      if (bl) {
         arg.override(object);
      } else {
         arg.release();
      }
   }
}
