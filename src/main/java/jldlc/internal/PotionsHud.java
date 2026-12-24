package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.Setting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.core.Holder;

public final class PotionsHud extends HudListPanel<PotionEffectEntry> {
   public static final BoolSetting HIDE_VANILLA = new BoolSetting("Hide vanilla icons", true);
   public static final BoolSetting BARS = new BoolSetting("Time bars", true);
   public static final EnumSetting COLORS = new EnumSetting(
      "Bar colour", "Accent", "Accent", "Effect"
   );
   private static final float jif = 15.0F;
   private static final float jig = 10.0F;
   private final Map<String, Integer> peakDurations = new HashMap<>();

   PotionsHud() {
      super("potions", "Potions", Icons.POTION, true, 2, 0, 6.0F, 6.0F);
   }

   @Override
   public List<Setting> settings() {
      return List.of(HIDE_VANILLA, BARS, COLORS);
   }

   public static boolean hidesVanilla() {
      return HudManager.ENABLED.get() && HudManager.POTIONS.enabled.get() && HIDE_VANILLA.get();
   }

   @Override
   List<PotionEffectEntry> items(boolean bl) {
      Minecraft client = Minecraft.getInstance();
      ArrayList list = new ArrayList();
      HashSet set = new HashSet();
      if (client.player != null) {
         for (MobEffectInstance statusEffectInstance : client.player.getActiveEffects()) {
            if (statusEffectInstance.showIcon()) {
               String text = statusEffectInstance.getEffect().getRegisteredName();
               set.add(text);
               int i = statusEffectInstance.getDuration();
               int i2 = Math.max(i, this.peakDurations.getOrDefault(text, 0));
               this.peakDurations.put(text, i2);
               list.add(
                  createRow(text, statusEffectInstance.getEffect(), statusEffectInstance.getAmplifier(), i, statusEffectInstance.isInfiniteDuration(), statusEffectInstance.isInfiniteDuration() ? 1.0F : (float)i / Math.max(1, i2))
               );
            }
         }
      }

      this.peakDurations.keySet().retainAll(set);
      if (list.isEmpty() && bl) {
         list.add(createRow("preview:speed", MobEffects.SPEED, 1, 1640, false, 0.72F));
         list.add(createRow("preview:strength", MobEffects.STRENGTH, 0, 780, false, 0.35F));
         list.add(createRow("preview:fire", MobEffects.FIRE_RESISTANCE, 0, 150, false, 0.08F));
      }

      list.sort(Comparator.<PotionEffectEntry, Boolean>comparing(arg -> !arg.infinite).thenComparing(arg -> -arg.ticks));
      return list;
   }

   private static PotionEffectEntry createRow(String string, Holder<MobEffect> arg, int i, int j, boolean bl, float f) {
      MobEffect statusEffect = (MobEffect)arg.value();
      String text = statusEffect.getDisplayName().getString();
      if (i > 0) {
         text = text + " " + romanNumeral(i + 1);
      }

      return new PotionEffectEntry(string, arg, text, j, bl, f, 0xFF000000 | statusEffect.getColor(), statusEffect.getCategory() == MobEffectCategory.HARMFUL);
   }

   private static String romanNumeral(int i) {
      String[] texts = new String[]{
         "I",
         "II",
         "III",
         "IV",
         "V",
         "VI",
         "VII",
         "VIII",
         "IX",
         "X"
      };
      return i >= 1 && i <= texts.length ? texts[i - 1] : String.valueOf(i);
   }

   static String time(int i, boolean bl) {
      return bl ? "∞" : TextFormat.clock(Math.max(0, i / 20));
   }

   String key(PotionEffectEntry arg) {
      return arg.key;
   }

   @Override
   float rowHeight() {
      return 15.0F;
   }

   float rowWidth(PotionEffectEntry arg) {
      return 14.0F + HudManager.TEXT.width(arg.name) + 12.0F + HudManager.VALUE.width(time(arg.ticks, arg.infinite));
   }

   void drawRow(GuiGraphics arg, PotionEffectEntry arg2, float f, float g, float h, float i, float j, float k) {
      boolean flag = BARS.get();
      float f2 = g + (flag ? 6.0F : i * 0.5F);
      int i2 = Colors.withAlpha(16777215, Math.round(255.0F * Draw2D.alpha()));
      arg.pose().pushMatrix();
      arg.pose().translate(f, f2 - 5.0F);
      arg.pose().scale(0.5555556F, 0.5555556F);
      arg.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(arg2.type), 0, 0, 18, 18, i2);
      arg.pose().popMatrix();
      float f3 = f + 10.0F + 4.0F;
      String text2 = time(arg2.ticks, arg2.infinite);
      float f4 = HudManager.VALUE.width(text2);
      HudManager.TEXT
         .draw(
            arg,
            HudManager.TEXT.ellipsize(arg2.name, h - (f3 - f) - f4 - 8.0F),
            f3,
            HudManager.TEXT.centerTop(f2),
            arg2.harmful ? Colors.lerp(ThemeManager.text, -1096636, 0.35F) : ThemeManager.text
         );
      float f5 = arg2.infinite ? -1.0F : arg2.ticks / 20.0F;
      HudManager.VALUE.drawRight(arg, text2, f + h, HudManager.VALUE.centerTop(f2), expiring(ThemeManager.textDim, f5));
      if (flag) {
         int i3;
         int i4;
         if (COLORS.is("Effect")) {
            i3 = arg2.color;
            i4 = Colors.lerp(arg2.color, -1, 0.3F);
         } else if (arg2.harmful) {
            i3 = -1096636;
            i4 = -429290;
         } else {
            i3 = ThemeManager.accent();
            i4 = ThemeManager.accent2();
         }

         bar(arg, f3, g + i - 3.6F, h - (f3 - f), arg2.infinite ? 1.0F : arg2.fraction, i3, i4);
      }
   }
}
