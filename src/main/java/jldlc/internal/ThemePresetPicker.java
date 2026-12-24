package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;

public final class ThemePresetPicker extends SettingWidget {
   private static final float TILE_W = 54.0F;
   private static final float iqr = 6.0F;
   private static final float TILE_H = 27.0F;
   private static final float iqt = 10.0F;
   private static final float iqu = 13.0F;
   private static final String[] GROUPS = new String[]{
      "Jldlc",
      "Dark",
      "Colour",
      "Light",
      "Light & glass",
      "Custom"
   };
   private final int[] presetIndices;
   private final SmoothDamp[] hoverAnims;
   private final SmoothDamp[] checkAnims;

   public ThemePresetPicker() {
      super(ThemeManager.PRESET);
      ArrayList<Integer> list = new ArrayList<>();

      for (String text : GROUPS) {
         if (text.equals("Custom")) {
            list.add(-1);
         } else {
            for (int i = 0; i < ThemeManager.PRESETS.length; i++) {
               if (ThemeManager.PRESETS[i].group().equals(text)) {
                  list.add(i);
               }
            }
         }
      }

      this.presetIndices = list.stream().mapToInt(Integer::intValue).toArray();
      this.hoverAnims = new SmoothDamp[this.presetIndices.length];
      this.checkAnims = new SmoothDamp[this.presetIndices.length];

      for (int i2 = 0; i2 < this.presetIndices.length; i2++) {
         this.hoverAnims[i2] = new SmoothDamp(16.0F);
         this.checkAnims[i2] = new SmoothDamp(14.0F, this.presetName(i2).equals(ThemeManager.PRESET.get()) ? 1.0F : 0.0F);
      }
   }

   private ThemePreset preset(int i) {
      return this.presetIndices[i] < 0 ? ThemeManager.custom() : ThemeManager.PRESETS[this.presetIndices[i]];
   }

   private String presetName(int i) {
      return this.presetIndices[i] < 0 ? "Custom" : ThemeManager.PRESETS[this.presetIndices[i]].name();
   }

   private String groupName(int i) {
      return this.presetIndices[i] < 0 ? "Custom" : ThemeManager.PRESETS[this.presetIndices[i]].group();
   }

   private static String groupLabel(String string) {
      return switch (string) {
         case "Jldlc" -> Localization.s(
            "Jldlc  ·  live logo", "Jldlc  ·  живой логотип"
         );
         case "Dark" -> Localization.s("Dark", "Тёмные");
         case "Colour" -> Localization.s("Colour", "Цветные");
         case "Light" -> Localization.s("Light", "Светлые");
         case "Light & glass" -> Localization.s("Light & glass", "Светлые и стекло");
         default -> Localization.s("Custom", "Своя");
      };
   }

   private int columnCount() {
      float f = this.w > 0.0F ? this.w : 376.0F;
      return Math.max(3, (int)((f + 6.0F) / 60.0F));
   }

   private float tileWidth() {
      int i = this.columnCount();
      return (this.w - 6.0F * (i - 1)) / i;
   }

   private float layout(float[] fs, float[] gs) {
      int i = this.columnCount();
      float f = this.w > 0.0F ? this.tileWidth() : 54.0F;
      float f2 = 1.0F;
      String text = null;
      int i2 = 0;

      for (int i3 = 0; i3 < this.presetIndices.length; i3++) {
         if (!this.groupName(i3).equals(text)) {
            if (text != null) {
               f2 += 45.0F;
            }

            text = this.groupName(i3);
            f2 += 13.0F;
            i2 = 0;
         } else if (i2 == i) {
            f2 += 43.0F;
            i2 = 0;
         }

         if (fs != null) {
            fs[i3] = i2 * (f + 6.0F);
            gs[i3] = f2;
         }

         i2++;
      }

      return f2 + 27.0F + 10.0F;
   }

   @Override
   public float height() {
      return this.layout(null, null);
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float[] fs = new float[this.presetIndices.length];
      float[] fs2 = new float[this.presetIndices.length];
      this.layout(fs, fs2);
      float f2 = this.tileWidth();
      String text2 = null;

      for (int i = 0; i < this.presetIndices.length; i++) {
         ThemePreset iom2 = this.preset(i);
         boolean flag = this.presetIndices[i] < 0;
         float f3 = this.x + fs[i];
         float f4 = this.y + fs2[i];
         if (!this.groupName(i).equals(text2)) {
            text2 = this.groupName(i);
            UiKit.SMALL.draw(arg, groupLabel(text2).toUpperCase(Locale.ROOT), this.x, UiKit.SMALL.centerTop(f4 - 6.5F), ThemeManager.textMuted);
         }

         float f5 = this.hoverAnims[i].step(clickGuiScreen.canHover() && UiKit.inside(f, g, f3, f4, f2, 37.0F), h);
         float f6 = this.checkAnims[i].step(this.presetName(i).equals(ThemeManager.PRESET.get()), h);
         float f7 = f4 - f5;
         float f8 = ThemeManager.r(5.0F);
         int[] is = iom2.accent();
         if (f6 > 0.01F) {
            Draw2D.shadow(arg, f3, f7, f2, 27.0F, f8, 7.0F, ThemeManager.accent((int)(70.0F * f6)));
         }

         String text3 = ThemeManager.wallpaperOf(iom2.name());
         GpuImage uok2 = text3 != null ? iri(text3) : null;
         if (uok2 != null) {
            Draw2D.image(arg, uok2.view, f3, f7, f2, 27.0F, f8, -1);
            Draw2D.round(arg, f3, f7, f2, 27.0F, f8, Colors.withAlpha(iom2.color(0), 70));
         } else if (iom2.isGlass()) {
            GpuImage uok3 = irj();
            if (uok3 != null) {
               Draw2D.image(arg, uok3.view, f3, f7, f2, 27.0F, f8, -1);
            } else {
               Draw2D.gradient(arg, f3, f7, f2, 27.0F, f8, -10842642, -4160260, -757066, -13058568);
            }

            Draw2D.round(arg, f3, f7, f2, 27.0F, f8, Colors.withAlpha(iom2.color(0), Math.round(204.0F * iom2.tintScale())));
         } else {
            Draw2D.round(arg, f3, f7, f2, 27.0F, f8, Colors.withAlpha(iom2.color(0), 255));
         }

         float f14 = f2 * 0.3F;
         Draw2D.round(arg, f3, f7, f14, 27.0F, f8, 0.0F, 0.0F, f8, iom2.color(1));
         Draw2D.round(arg, f3 + 3.0F, f7 + 5.0F, f14 - 6.0F, 4.0F, 1.5F, Colors.withAlpha(is[0], 200));
         Draw2D.round(arg, f3 + 3.0F, f7 + 11.0F, f14 - 8.0F, 2.5F, 1.2F, Colors.withAlpha(iom2.color(10), 160));
         Draw2D.round(arg, f3 + 3.0F, f7 + 16.0F, f14 - 9.0F, 2.5F, 1.2F, Colors.withAlpha(iom2.color(10), 160));
         float f9 = f3 + f14 + 3.0F;
         float f10 = (f2 - f14 - 9.0F) * 0.5F;
         int i2 = Colors.withAlpha(iom2.color(2), Math.max(60, Colors.alpha(iom2.color(2))));
         Draw2D.round(arg, f9, f7 + 5.0F, f10, 17.0F, 2.0F, i2);
         Draw2D.round(arg, f9 + f10 + 3.0F, f7 + 5.0F, f10, 10.200001F, 2.0F, i2);
         Draw2D.round(arg, f9 + 2.5F, f7 + 8.0F, f10 - 5.0F, 2.0F, 1.0F, Colors.withAlpha(iom2.color(8), 150));
         Draw2D.gradientH(arg, f9 + f10 - 7.0F, f7 + 12.0F, 5.0F, 3.0F, 1.5F, is[0], is[1]);
         Draw2D.outline(arg, f3, f7, f2, 27.0F, f8, 1.0F, Colors.lerp(Colors.lerp(ThemeManager.stroke, ThemeManager.textMuted, f5 * 0.5F), ThemeManager.accent(), f6));
         if (flag) {
            IconRenderer.draw(arg, Icons.PENCIL, f3 + f2 - 6.0F, f7 + 27.0F - 6.0F, 6.5F, iom2.light() ? -1340071896 : -788529153);
         } else if (iom2.isGlass()) {
            IconRenderer.draw(arg, Icons.GLASS, f3 + f2 - 6.0F, f7 + 27.0F - 6.0F, 6.5F, iom2.light() ? -1340071896 : -788529153);
         }

         if (f5 > 0.5F) {
            clickGuiScreen.hint(
               flag
                  ? Localization.s(
                     "Custom  ·  your colours, edit them in Custom theme",
                     "Своя  ·  ваши цвета, меняются в «Своя тема»"
                  )
                  : (
                     text3 != null
                        ? ThemeManager.shownName(iom2.name())
                           + Localization.s(
                              "  ·  with the animated Jldlc logo behind the window",
                              "  ·  с живым логотипом Jldlc за окном"
                           )
                        : ThemeManager.shownName(iom2.name())
                           + (
                              iom2.isGlass()
                                 ? Localization.s(
                                    "  ·  glass theme: the wallpaper shows through",
                                    "  ·  стеклянная тема: обои просвечивают"
                                 )
                                 : ""
                           )
                  )
            );
         }

         if (f6 > 0.02F) {
            float f11 = f3 + f2 - 5.5F;
            float f12 = f7 + 5.5F;
            float f13 = EasingFunctions.outBack(f6);
            Draw2D.pushAlpha(f6);
            arg.pose().pushMatrix();
            arg.pose().translate(f11, f12);
            arg.pose().scale(f13, f13);
            Draw2D.circle(arg, 0.0F, 0.0F, 3.8F, ThemeManager.accent());
            IconRenderer.draw(arg, Icons.CHECK, 0.0F, 0.0F, 5.5F, ThemeManager.onAccent());
            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }

         UiKit.SMALL
            .drawCentered(
               arg,
               UiKit.SMALL.ellipsize(ThemeManager.shownName(this.presetName(i)), f2),
               f3 + f2 * 0.5F,
               UiKit.SMALL.centerTop(f4 + 27.0F + 5.0F + 1.0F),
               Colors.lerp(Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, f5), ThemeManager.text, f6)
            );
      }
   }

   private static GpuImage iri(String string) {
      BackgroundEntry isn2 = WallpaperManager.find(string);
      return isn2 == null ? null : WallpaperManager.thumbnail(isn2);
   }

   private static GpuImage irj() {
      BackgroundEntry isn2 = WallpaperManager.find(WallpaperManager.selected());
      return isn2 != null && !isn2.isWorld() ? WallpaperManager.thumbnail(isn2) : null;
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return false;
      } else {
         float[] fs = new float[this.presetIndices.length];
         float[] fs2 = new float[this.presetIndices.length];
         this.layout(fs, fs2);
         float f2 = this.tileWidth();

         for (int i2 = 0; i2 < this.presetIndices.length; i2++) {
            if (UiKit.inside(f, g, this.x + fs[i2], this.y + fs2[i2], f2, 37.0F)) {
               ThemeManager.choose(this.presetName(i2));
               return true;
            }
         }

         return false;
      }
   }
}
