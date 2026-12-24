package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import java.util.List;

public final class MenuStyleSettings {
   public static final BoolSetting TITLE = new BoolSetting("title", false);
   public static final EnumSetting POSITION = new EnumSetting(
      "position",
      "Left",
      "Left",
      "Center",
      "Right"
   );
   public static final EnumSetting BUTTONS = new EnumSetting(
      "buttons",
      "Glass",
      "Glass",
      "Dark",
      "Light",
      "Outline"
   );
   public static final NumberSetting BLUR = new NumberSetting("blur", 0.0, 0.0, 1.0, 0.05).percent();
   public static final NumberSetting ROUND = new NumberSetting("round", 0.55, 0.0, 1.0, 0.05).percent();
   public static final NumberSetting DIM = new NumberSetting("dim", 0.0, 0.0, 0.6, 0.05).percent();
   public static final BoolSetting PARTICLES = new BoolSetting("particles", true);
   public static final BoolSetting PARALLAX = new BoolSetting("parallax", true);
   public static final List<Setting> ALL = List.of(TITLE, POSITION, BUTTONS, BLUR, ROUND, DIM, PARTICLES, PARALLAX);

   private MenuStyleSettings() {
   }

   public static void reset() {
      TITLE.reset();
      POSITION.reset();
      BUTTONS.reset();
      BLUR.reset();
      ROUND.reset();
      DIM.reset();
      PARTICLES.reset();
      PARALLAX.reset();
   }
}
