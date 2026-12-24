package jldlc.modules.render;

import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.BloomGradePass;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.client.Minecraft;

public class Shaders extends Module {
   private final EnumSetting look = this.add(new EnumSetting("Look", "Soft", "Soft", "Vivid", "Warm", "Cold", "Cinema", "Custom"));
   private final NumberSetting colour = this.add(new NumberSetting("Colour", 1.15, 0.5, 1.8, 0.05).percent());
   private final NumberSetting contrast = this.add(new NumberSetting("Contrast", 1.05, 0.7, 1.4, 0.01).percent());
   private final NumberSetting warmth = this.add(new NumberSetting("Warmth", 0.1, -1.0, 1.0, 0.05).percent());
   private final NumberSetting vignette = this.add(new NumberSetting("Vignette", 0.25, 0.0, 1.0, 0.05).percent());
   private final NumberSetting sharpen = this.add(new NumberSetting("Sharpen", 0.3, 0.0, 1.0, 0.05).percent());
   private final NumberSetting glow = this.add(new NumberSetting("Glow", 0.25, 0.0, 1.0, 0.05).percent());
   private static final float[][] PRESET_GRADES = new float[][]{
      {1.12F, 1.04F, 0.08F, 0.22F, 0.25F, 0.2F},
      {1.38F, 1.1F, 0.05F, 0.25F, 0.35F, 0.25F},
      {1.15F, 1.05F, 0.5F, 0.3F, 0.25F, 0.3F},
      {1.1F, 1.06F, -0.45F, 0.25F, 0.25F, 0.2F},
      {0.92F, 1.16F, 0.2F, 0.55F, 0.2F, 0.35F}
   };

   public Shaders() {
      super("Shaders", "Richer colour, soft glow, crisp image", Category.RENDER);

      for (NumberSetting numberSetting : new NumberSetting[]{this.colour, this.contrast, this.warmth, this.vignette, this.sharpen, this.glow}) {
         numberSetting.visibleWhen(() -> this.look.is("Custom"));
      }
   }

   @Override
   protected void onDisable() {
      BloomGradePass.release();
   }

   @Override
   public void onWorldRenderLate(Minecraft arg) {
      int i = this.look.index();
      float[] fs;
      if (i < PRESET_GRADES.length) {
         fs = PRESET_GRADES[i];
      } else {
         fs = new float[]{
            (float)this.colour.get(), (float)this.contrast.get(), (float)this.warmth.get(), (float)this.vignette.get(), (float)this.sharpen.get(), (float)this.glow.get()
         };
      }

      BloomGradePass.apply(fs[0], fs[1], fs[2], fs[3], fs[4], fs[5], 1.0F);
   }
}
