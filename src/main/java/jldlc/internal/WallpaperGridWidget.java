package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class WallpaperGridWidget extends SettingWidget {
   private static final float irw = 54.0F;
   private static final float irx = 6.0F;
   private static final float iry = 10.0F;
   private final List<SmoothDamp> hoverDamps = new ArrayList<>();
   private final List<SmoothDamp> selectedDamps = new ArrayList<>();

   public WallpaperGridWidget() {
      super(null);
   }

   private List<BackgroundEntry> entries() {
      List list = WallpaperManager.entries();

      while (this.hoverDamps.size() < list.size()) {
         this.hoverDamps.add(new SmoothDamp(16.0F));
         this.selectedDamps.add(new SmoothDamp(14.0F));
      }

      return list;
   }

   private int columns() {
      float f = this.w > 0.0F ? this.w : 376.0F;
      return Math.max(3, (int)((f + 6.0F) / 60.0F));
   }

   private float cellWidth() {
      int i = this.columns();
      return (this.w - 6.0F * (i - 1)) / i;
   }

   private float cellHeight() {
      return this.cellWidth() * 9.0F / 16.0F;
   }

   private int rows() {
      return (this.entries().size() + this.columns() - 1) / this.columns();
   }

   @Override
   public float height() {
      float f = this.w > 0.0F ? this.cellWidth() : 54.0F;
      float f2 = f * 9.0F / 16.0F + 10.0F;
      return 3.0F + this.rows() * f2 + (this.rows() - 1) * 6.0F;
   }

   private float cellX(int i) {
      return this.x + i % this.columns() * (this.cellWidth() + 6.0F);
   }

   private float cellY(int i) {
      return this.y + 3.0F + i / this.columns() * (this.cellHeight() + 10.0F + 6.0F);
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = this.entries();
      float f2 = this.cellWidth();
      float f3 = this.cellHeight();
      float f4 = ThemeManager.r(5.0F);

      for (int i = 0; i < list.size(); i++) {
         BackgroundEntry isn2 = (BackgroundEntry)list.get(i);
         float f5 = this.cellX(i);
         float f6 = this.cellY(i);
         boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, f5, f6, f2, f3 + 10.0F);
         float f7 = this.hoverDamps.get(i).step(flag, h);
         float f8 = this.selectedDamps.get(i).step(isn2.key.equals(WallpaperManager.selected()), h);
         float f9 = f6 - f7;
         if (flag) {
            clickGuiScreen.hint(
               isn2.isWorld()
                  ? Localization.s(
                     "No wallpaper — the game world behind the menu",
                     "Без обоев — за меню виден мир игры"
                  )
                  : WallpaperManager.label(isn2)
                     + (
                        isn2.isLive()
                           ? Localization.s("  ·  animated sky", "  ·  живое небо")
                           : (
                              isn2.isVideo()
                                 ? Localization.s("  ·  video", "  ·  видео")
                                 : (
                                    isn2.isUser()
                                       ? Localization.s(
                                          "  ·  your image",
                                          "  ·  ваша картинка"
                                       )
                                       : Localization.s("  ·  built-in", "  ·  встроенная")
                                 )
                           )
                     )
            );
         }

         if (f8 > 0.01F) {
            Draw2D.shadow(arg, f5, f9, f2, f3, f4, 7.0F, ThemeManager.accent((int)(70.0F * f8)));
         }

         if (isn2.isWorld()) {
            Draw2D.gradient(arg, f5, f9, f2, f3, f4, -12882264, -8408864, -9728178, -13280722);
            IconRenderer.draw(arg, Icons.GLOBE, f5 + f2 * 0.5F, f9 + f3 * 0.5F, 11.0F, -419430401);
         } else {
            GpuImage uok2 = WallpaperManager.thumbnail(isn2);
            if (uok2 != null) {
               Draw2D.image(arg, uok2.view, f5, f9, f2, f3, f4, -1);
            } else {
               Draw2D.round(arg, f5, f9, f2, f3, f4, ThemeManager.field);
               IconRenderer.draw(arg, Icons.IMAGE, f5 + f2 * 0.5F, f9 + f3 * 0.5F, 10.0F, isn2.failed ? -1750963 : ThemeManager.textMuted);
            }
         }

         if (isn2.isLive() || isn2.isVideo()) {
            Draw2D.circle(arg, f5 + 6.0F, f9 + f3 - 6.0F, 3.6F, -1728053248);
            IconRenderer.draw(arg, Icons.PLAY, f5 + 6.2F, f9 + f3 - 6.0F, 4.6F, -218103809);
         }

         Draw2D.outline(arg, f5, f9, f2, f3, f4, 1.0F, Colors.lerp(Colors.lerp(ThemeManager.stroke, ThemeManager.textMuted, f7 * 0.5F), ThemeManager.accent(), f8));
         if (f8 > 0.02F) {
            float f12 = f5 + f2 - 5.5F;
            float f10 = f9 + 5.5F;
            float f11 = EasingFunctions.outBack(f8);
            Draw2D.pushAlpha(f8);
            arg.pose().pushMatrix();
            arg.pose().translate(f12, f10);
            arg.pose().scale(f11, f11);
            Draw2D.circle(arg, 0.0F, 0.0F, 3.8F, ThemeManager.accent());
            IconRenderer.draw(arg, Icons.CHECK, 0.0F, 0.0F, 5.5F, ThemeManager.onAccent());
            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }

         UiKit.SMALL
            .drawCentered(
               arg,
               UiKit.SMALL.ellipsize(WallpaperManager.label(isn2), f2),
               f5 + f2 * 0.5F,
               UiKit.SMALL.centerTop(f6 + f3 + 5.0F + 1.0F),
               Colors.lerp(Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, f7), ThemeManager.text, f8)
            );
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return false;
      } else {
         List list = this.entries();
         float f2 = this.cellWidth();
         float f3 = this.cellHeight();

         for (int i2 = 0; i2 < list.size(); i2++) {
            if (UiKit.inside(f, g, this.cellX(i2), this.cellY(i2), f2, f3 + 10.0F)) {
               WallpaperManager.select(((BackgroundEntry)list.get(i2)).key);
               return true;
            }
         }

         return false;
      }
   }
}
