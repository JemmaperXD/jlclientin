package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.internal.VanillaCloudHider;
import jldlc.internal.SkyShaderRenderer;
import jldlc.internal.SkyPreset;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import org.joml.Matrix4f;

public class ShaderSky extends Module {
   private static final String OWN_PALETTE = "Own";
   private final EnumSetting sky = this.add(new EnumSetting("Sky", SkyPreset.AURORA.title, SkyPreset.titles()));
   private final EnumSetting palette = this.add(new EnumSetting("Palette", "Own", "Own", "Custom"));
   private final ThemeSetting colour = this.add(new ThemeSetting("Colour", "Violet"));
   private final NumberSetting brightness = this.add(new NumberSetting("Brightness", 1.0, 0.3, 1.6, 0.05).percent());
   private final NumberSetting speed = this.add(new NumberSetting("Speed", 1.0, 0.0, 4.0, 0.1).unit("x"));
   private final NumberSetting stars = this.add(new NumberSetting("Stars", 1.0, 0.0, 2.0, 0.05).percent());
   private final NumberSetting horizonBlend = this.add(new NumberSetting("Horizon blend", 1.0, 0.0, 1.0, 0.05).percent());
   private final BoolSetting hideClouds = this.add(new BoolSetting("Hide clouds", true));
   private final EnumSetting quality = this.add(new EnumSetting("Quality", "High", "Low", "High"));
   private final Matrix4f cameraMatrix = new Matrix4f();
   private long lastNanoTime;
   private float animTime;

   public ShaderSky() {
      super("ShaderSky", "Animated shader sky", Category.RENDER);
      this.colour.visibleWhen(() -> this.palette.is("Custom"));
      this.stars.activeWhen(() -> SkyPreset.of(this.sky.get()).stars > 0.0F);
   }

   @Override
   protected void onEnable() {
      this.lastNanoTime = 0L;
      SkyShaderRenderer.release();
   }

   @Override
   protected void onDisable() {
      VanillaCloudHider.hide(this, false);
   }

   @Override
   public void onWorldRender(Minecraft arg) {
      Camera camera = arg.gameRenderer.getMainCamera();
      Skybox obj = arg.level.dimensionType().skybox();
      boolean flag = obj != Skybox.NONE && camera.isInitialized() && camera.getFluidInCamera() == FogType.NONE;
      VanillaCloudHider.hide(this, flag && this.hideClouds.get());
      long l = System.nanoTime();
      this.animTime = this.animTime + (this.lastNanoTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F) * (float)this.speed.get());
      this.lastNanoTime = l;
      if (flag) {
         SkyPreset uxt2 = SkyPreset.of(this.sky.get());
         int i = uxt2.color1;
         int i2 = uxt2.color2;
         if (this.palette.is("Custom")) {
            int[] is2 = this.colour.vivid(new int[]{uxt2.color1, uxt2.color2});
            i = is2[0];
            i2 = is2[1];
         }

         this.cameraMatrix.rotation(camera.rotation());
         float f = obj == Skybox.OVERWORLD ? (float)this.horizonBlend.get() : 0.0F;
         SkyShaderRenderer.draw(this.cameraMatrix, uxt2, 40.0F + this.animTime, (float)this.brightness.get(), f, i, i2, this.quality.is("Low") ? 3 : 4, uxt2.stars * (float)this.stars.get());
      }
   }
}
