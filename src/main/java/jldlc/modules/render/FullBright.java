package jldlc.modules.render;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.GammaOverride;
import jldlc.internal.OptionOverride;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public class FullBright extends Module {
   private final EnumSetting mode = this.add(new EnumSetting("Mode", "Auto", "Auto", "Full"));
   private final NumberSetting night = this.add(new NumberSetting("Night", 0.25, 0.0, 1.0, 0.05).percent());
   private final NumberSetting caves = this.add(new NumberSetting("Caves", 0.6, 0.0, 1.0, 0.05).percent());
   private final NumberSetting strength = this.add(new NumberSetting("Strength", 1.0, 0.1, 1.0, 0.05).percent());
   private double gamma = -1.0;
   private double lightLevel = -1.0;

   public FullBright() {
      super("FullBright", "Brighter nights and caves", Category.RENDER);
      this.night.visibleWhen(() -> this.mode.is("Auto"));
      this.caves.visibleWhen(() -> this.mode.is("Auto"));
      this.strength.visibleWhen(() -> this.mode.is("Full"));
   }

   @Override
   protected void onDisable() {
      GammaOverride.release();
      this.gamma = -1.0;
      this.lightLevel = -1.0;
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (OptionOverride.suspended(arg)) {
         GammaOverride.release();
         this.gamma = -1.0;
      } else {
         double d = GammaOverride.own();
         double d2;
         double d3;
         if (this.mode.is("Full")) {
            d2 = Math.max(d, 1.0 + 15.0 * this.strength.get());
            d3 = 0.35;
            this.lightLevel = -1.0;
         } else {
            d2 = this.autoGamma(arg, d);
            d3 = 0.12;
         }

         if (this.gamma < 0.0) {
            this.gamma = d;
         }

         this.gamma = this.gamma + (d2 - this.gamma) * d3;
         GammaOverride.override(this.gamma);
      }
   }

   private double autoGamma(Minecraft arg, double d) {
      ClientLevel world = arg.level;
      BlockPos pos = arg.player.blockPosition();
      BlockPos pos2 = BlockPos.containing(arg.player.getEyePosition());
      int i = Math.max(world.getBrightness(LightLayer.BLOCK, pos), world.getBrightness(LightLayer.BLOCK, pos2));
      int i2 = Math.max(world.getBrightness(LightLayer.SKY, pos), world.getBrightness(LightLayer.SKY, pos2));
      double d2 = Math.max((float)i, i2 * skyLightFactor(arg));
      this.lightLevel = this.lightLevel < 0.0 ? d2 : this.lightLevel + (d2 - this.lightLevel) * 0.15;
      double d3 = 1.0 - smoothstep(2.0, 12.0, this.lightLevel);
      double d4 = 1.0 - smoothstep(4.0, 10.0, i2);
      double d5 = 1.0 + 2.0 * this.night.get();
      double d6 = 1.0 + 11.0 * this.caves.get();
      double d7 = d5 + (d6 - d5) * d4;
      return Math.max(d, d + (d7 - d) * d3);
   }

   private static float skyLightFactor(Minecraft arg) {
      try {
         Float num = (Float)arg.gameRenderer.getMainCamera().attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1.0F);
         return num == null ? 1.0F : Math.max(0.0F, Math.min(1.0F, num));
      } catch (RuntimeException runtimeException) {
         return 1.0F;
      }
   }

   private static double smoothstep(double d, double e, double f) {
      double d2 = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
      return d2 * d2 * (3.0 - 2.0 * d2);
   }
}
