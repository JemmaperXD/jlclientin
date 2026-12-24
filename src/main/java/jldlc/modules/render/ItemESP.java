package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.modules.Category;
import jldlc.modules.Module;

public class ItemESP extends Module {
   private static ItemESP rfm;
   public final NumberSetting range = this.add(new NumberSetting("Range", 32.0, 8.0, 96.0, 4.0).suffix("m"));
   public final NumberSetting size = this.add(new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05).percent());
   public final EnumSetting background = this.add(new EnumSetting("Background", "Solid", "Solid", "None"));
   public final BoolSetting icon = this.add(new BoolSetting("Icon", true));
   public final BoolSetting merge = this.add(new BoolSetting("Merge", true));
   public final BoolSetting rarity = this.add(new BoolSetting("Rarity colour", true));

   public ItemESP() {
      super("ItemESP", "Tags over dropped items", Category.RENDER);
      rfm = this;
   }

   public static ItemESP get() {
      return rfm;
   }
}
