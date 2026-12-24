package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;

public class Nametags extends Module {
   private static Nametags rjz;
   public final EnumSetting background = this.add(new EnumSetting("Background", "Solid", "Glass", "Liquid", "Solid", "None"));
   public final NumberSetting blur = this.add(new NumberSetting("Blur", 2.0, 0.0, 6.0, 1.0));
   public final NumberSetting opacity = this.add(new NumberSetting("Opacity", 0.45, 0.0, 1.0, 0.05).percent());
   public final EnumSetting tint = this.add(new EnumSetting("Tint", "Theme", "Theme", "Dark", "Accent"));
   public final NumberSetting rounding = this.add(new NumberSetting("Rounding", 0.55, 0.0, 1.0, 0.05).percent());
   public final NumberSetting size = this.add(new NumberSetting("Size", 1.0, 0.5, 2.0, 0.05).percent());
   public final NumberSetting shrink = this.add(new NumberSetting("Shrink", 0.7, 0.0, 1.0, 0.05).percent());
   public final EnumSetting health = this.add(new EnumSetting("Health", "Text", "Text", "Bar", "Both", "Off"));
   public final EnumSetting items = this.add(new EnumSetting("Items", "Inline", "Inline", "Above", "Off"));
   public final BoolSetting distance = this.add(new BoolSetting("Distance", false));
   public final BoolSetting ping = this.add(new BoolSetting("Ping", false));
   public final BoolSetting friends = this.add(new BoolSetting("Friends", true));
   public final BoolSetting self = this.add(new BoolSetting("Self", false));
   public final NumberSetting range = this.add(new NumberSetting("Range", 128.0, 16.0, 512.0, 8.0).suffix("m"));
   public final BoolSetting mobs = this.add(new BoolSetting("Mobs", false));
   public final NumberSetting mobRange = this.add(new NumberSetting("Mob range", 48.0, 8.0, 256.0, 8.0).suffix("m"));

   public Nametags() {
      super("Nametags", "Tags above players and mobs: name, health, armour", Category.RENDER);
      rjz = this;
      this.mobRange.visibleWhen(this.mobs::get);
      this.blur.activeWhen(this::glass);
      this.opacity.activeWhen(() -> !this.background.is("None"));
      this.tint.activeWhen(() -> !this.background.is("None"));
   }

   public static Nametags get() {
      return rjz;
   }

   public boolean glass() {
      return this.background.is("Glass") || this.background.is("Liquid");
   }

   public boolean showsHealthText() {
      return this.health.is("Text") || this.health.is("Both");
   }

   public boolean showsHealthBar() {
      return this.health.is("Bar") || this.health.is("Both");
   }

   public boolean shows(Minecraft arg, Player arg2) {
      if (this.isEnabled() && arg.player != null && !arg2.isSpectator() && arg2.isAlive() && !arg2.isRemoved()) {
         if (arg2 != arg.player || this.self.get() && !arg.options.getCameraType().isFirstPerson()) {
            if (arg2 == arg.getCameraEntity() && arg2 != arg.player) {
               return false;
            } else {
               double d = this.range.get();
               return arg.gameRenderer.getMainCamera().position().distanceToSqr(arg2.position()) <= d * d;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean showsMob(Minecraft arg, LivingEntity arg2) {
      if (this.isEnabled() && this.mobs.get() && arg.player != null && arg2.isAlive() && !arg2.isRemoved() && arg2 != arg.getCameraEntity()) {
         double d = this.mobRange.get();
         return arg.gameRenderer.getMainCamera().position().distanceToSqr(arg2.position()) <= d * d;
      } else {
         return false;
      }
   }
}
