package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.jspecify.annotations.Nullable;

public final class GlassTheme {
   public static final BoolSetting ENABLED = new BoolSetting("Liquid Glass", false);
   public static final EnumSetting STYLE = new EnumSetting(
      "Style",
      "Liquid",
      "Liquid",
      "Frosted"
   );
   public static final NumberSetting FROST = new NumberSetting("Frost", 2.0, 0.0, 6.0, 1.0);
   public static final NumberSetting REFRACTION = new NumberSetting("Refraction", 0.7, 0.0, 1.0, 0.01).percent();
   public static final NumberSetting EDGE = new NumberSetting("Edge", 12.0, 2.0, 30.0, 1.0)
      .unit("px");
   public static final NumberSetting DISPERSION = new NumberSetting("Dispersion", 0.4, 0.0, 1.0, 0.01).percent();
   public static final NumberSetting HIGHLIGHT = new NumberSetting("Highlight", 0.7, 0.0, 1.0, 0.01).percent();
   public static final NumberSetting LIGHT = new NumberSetting("Light angle", 225.0, 0.0, 355.0, 5.0)
      .unit("°");
   public static final NumberSetting VIBRANCY = new NumberSetting("Vibrancy", 1.15, 0.0, 2.0, 0.05).percent();
   public static final NumberSetting TINT = new NumberSetting("Tint", 0.8, 0.1, 1.0, 0.01).percent();
   public static final BoolSetting WINDOW = new BoolSetting("Window", true);
   public static final BoolSetting TABS = new BoolSetting("Tab pill", true);
   public static final BoolSetting CARDS = new BoolSetting("Group boxes", true);
   public static final BoolSetting POPUPS = new BoolSetting("Popups", true);
   public static final List<Setting> OPTICS = List.of(STYLE, FROST, TINT, REFRACTION, EDGE, DISPERSION, HIGHLIGHT, LIGHT, VIBRANCY);
   public static final List<Setting> LIQUID_ONLY = List.of(REFRACTION, EDGE, DISPERSION, HIGHLIGHT, LIGHT);
   public static final List<Setting> TARGETS = List.of(WINDOW, TABS, CARDS, POPUPS);
   static final List<Setting> ALL = List.of(ENABLED, STYLE, FROST, TINT, REFRACTION, EDGE, DISPERSION, HIGHLIGHT, LIGHT, VIBRANCY, WINDOW, TABS, CARDS, POPUPS);
   private static boolean glassCaptured;

   private GlassTheme() {
   }

   public static boolean liquid() {
      return STYLE.is("Liquid");
   }

   public static void resetAll() {
      ENABLED.reset();
      STYLE.reset();

      for (Setting setting : OPTICS) {
         if (setting instanceof NumberSetting numberSetting) {
            numberSetting.reset();
         }
      }

      for (Setting setting2 : TARGETS) {
         ((BoolSetting)setting2).reset();
      }
   }

   public static void capture(GuiGraphics arg, int i, float f, @Nullable GpuTextureView gpuTextureView) {
      int i2 = FROST.getInt();
      if (i > 0) {
         BlurLayer uij2 = i == i2 && gpuTextureView == null ? BlurLayer.SCENE : BlurLayer.BACKDROP;
         if (uij2.capture(arg, i, null)) {
            Draw2D.glass(arg, uij2.result(arg), 0.0F, 0.0F, arg.guiWidth(), arg.guiHeight(), 0.0F, 0, f);
         }
      }

      glassCaptured = ENABLED.get() && BlurLayer.SCENE.capture(arg, i2, gpuTextureView);
   }

   public static void skip() {
      glassCaptured = false;
   }

   public static GlassLensStyle lens(float f) {
      return new GlassLensStyle((float)REFRACTION.get(), f, (float)DISPERSION.get(), (float)HIGHLIGHT.get(), (float)VIBRANCY.get(), (float)LIGHT.get());
   }

   static boolean active(BoolSetting boolSetting) {
      return glassCaptured && ENABLED.get() && boolSetting.get();
   }

   public static boolean surface(GuiGraphics arg, float f, float g, float h, float i, float j, int k, int l, float m, BoolSetting boolSetting) {
      if (active(boolSetting)) {
         boolean flag = liquid() ? Draw2D.liquid(arg, f, g, h, i, j, k, 1.0F, lens(m)) : Draw2D.glass(arg, f, g, h, i, j, k, 1.0F);
         if (flag) {
            return true;
         }
      }

      Draw2D.round(arg, f, g, h, i, j, l);
      return false;
   }

   public static int tint(int i, float f) {
      return Colors.withAlpha(i, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, f))));
   }
}
