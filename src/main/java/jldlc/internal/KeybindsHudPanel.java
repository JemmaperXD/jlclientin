package jldlc.internal;

import jldlc.Jldlc;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public final class KeybindsHudPanel extends HudListPanel<ModuleBindEntry> {
   public static final EnumSetting SHOW = new EnumSetting(
      "Show", "All", "All", "Active"
   );
   private static final float jeg = 13.0F;
   private static final float jeh = 9.5F;
   private final Map<String, SmoothDamp> rowAnims = new HashMap<>();

   KeybindsHudPanel() {
      super("keybinds", "Keybinds", Icons.KEYBOARD, true, 0, 1, 6.0F, -30.0F);
   }

   @Override
   public List<Setting> settings() {
      return List.of(SHOW);
   }

   @Override
   List<ModuleBindEntry> items(boolean bl) {
      ArrayList list = new ArrayList();

      for (Module module : Jldlc.getInstance().getModuleManager().getModules()) {
         if (module.getKey() != -1 && (SHOW.is("All") || module.isEnabled())) {
            list.add(new ModuleBindEntry(module.getDisplayName(), module.getKey(), module.isEnabled()));
         }
      }

      if (list.isEmpty() && bl) {
         list.add(new ModuleBindEntry(sampleName(new char[]{'T', 'r', 'i', 'g', 'g', 'e', 'r', 'B', 'o', 't'}), 82, true));
         list.add(new ModuleBindEntry(sampleName(new char[]{'A', 'i', 'm', 'A', 's', 's', 'i', 's', 't'}), 71, false));
         list.add(new ModuleBindEntry(sampleName(new char[]{'A', 'u', 't', 'o', 'S', 'w', 'a', 'p'}), 88, false));
      }

      return list;
   }

   private static String sampleName(char[] cs) {
      StringBuilder stringBuilder = new StringBuilder(cs.length * 2 - 1);

      for (int i = 0; i < cs.length; i++) {
         if (i > 0) {
            stringBuilder.append('\u200c');
         }

         stringBuilder.append(cs[i]);
      }

      Arrays.fill(cs, '\u0000');
      return stringBuilder.toString();
   }

   String key(ModuleBindEntry arg) {
      return arg.name;
   }

   @Override
   float rowHeight() {
      return 13.0F;
   }

   private static float keyChipWidth(String string) {
      return Math.max(14.0F, HudManager.SMALL.width(string) + 8.0F);
   }

   float rowWidth(ModuleBindEntry arg) {
      return 6.0F + HudManager.TEXT.width(arg.name) + 12.0F + keyChipWidth(UiKit.keyName(arg.key));
   }

   void drawRow(GuiGraphics arg, ModuleBindEntry arg2, float f, float g, float h, float i, float j, float k) {
      float f2 = this.rowAnims.computeIfAbsent(arg2.name, string -> new SmoothDamp(12.0F, arg2.enabled ? 1.0F : 0.0F)).step(arg2.enabled, k);
      float f3 = g + i * 0.5F;
      if (f2 > 0.01F) {
         Draw2D.shadow(arg, f - 0.2F, f3 - 2.0F, 4.0F, 4.0F, 2.0F, 3.0F, ThemeManager.accent((int)(90.0F * f2)));
         Draw2D.circle(arg, f + 1.8F, f3, 1.7F * f2, ThemeManager.accent());
      }

      HudManager.TEXT.draw(arg, HudManager.TEXT.ellipsize(arg2.name, h - 30.0F), f + 6.0F * f2, HudManager.TEXT.centerTop(f3), Colors.lerp(ThemeManager.textDim, ThemeManager.text, f2));
      String text2 = UiKit.keyName(arg2.key);
      float f4 = keyChipWidth(text2);
      float f5 = f + h - f4;
      float f6 = ThemeManager.r(3.0F);
      Draw2D.round(arg, f5, f3 - 4.75F, f4, 9.5F, f6, Colors.lerp(ThemeManager.field, ThemeManager.accent(60), f2 * 0.5F));
      Draw2D.outline(arg, f5, f3 - 4.75F, f4, 9.5F, f6, 1.0F, Colors.lerp(ThemeManager.stroke, ThemeManager.accent(150), f2));
      HudManager.SMALL.drawCentered(arg, text2, f5 + f4 * 0.5F, HudManager.SMALL.centerTop(f3), Colors.lerp(ThemeManager.textDim, ThemeManager.text, f2));
   }
}
