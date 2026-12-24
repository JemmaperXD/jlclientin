package jldlc.internal;

import jldlc.config.settings.EnumSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class EnumModePopup {
   private static final float ROW_HEIGHT = 15.0F;
   private static final float PADDING = 3.0F;
   public final EnumSetting mode;
   private final float x;
   private final float width;
   private final float y;
   private final boolean flipUp;
   private final SmoothDamp openAnim = new SmoothDamp(18.0F);
   private final List<SmoothDamp> hoverAnims = new ArrayList<>();
   private boolean closingRequested;

   public EnumModePopup(EnumSetting enumSetting, float f, float g, float h, float i, float j) {
      this.mode = enumSetting;
      this.x = f;
      this.width = h;
      float f2 = this.listHeight();
      this.flipUp = g + f2 > j && i - 3.0F - f2 > 0.0F;
      this.y = this.flipUp ? i - 3.0F - f2 : g;

      for (int i2 = 0; i2 < enumSetting.getModes().size(); i2++) {
         this.hoverAnims.add(new SmoothDamp(18.0F));
      }
   }

   private float listHeight() {
      return this.mode.getModes().size() * 15.0F + 6.0F;
   }

   public void close() {
      this.closingRequested = true;
   }

   public boolean closing() {
      return this.closingRequested;
   }

   public boolean gone() {
      return this.closingRequested && this.openAnim.get() <= 0.01F;
   }

   public void render(GuiGraphics arg, float f, float g, float h) {
      float f2 = EasingFunctions.outCubic(this.openAnim.step(this.closingRequested ? 0.0F : 1.0F, h));
      if (!(f2 <= 0.01F)) {
         float f3 = this.listHeight();
         float f4 = f3 * (0.35F + 0.65F * f2);
         float f5 = this.flipUp ? this.y + f3 - f4 : this.y;
         float f6 = ThemeManager.r(6.0F);
         Draw2D.pushAlpha(f2);
         Draw2D.shadow(arg, this.x, f5 + 2.0F, this.width, f4, f6, 12.0F, ThemeManager.shadow);
         int i = Colors.withAlpha(ThemeManager.cardHover, 250);
         GlassTheme.surface(arg, this.x, f5, this.width, f4, f6, GlassTheme.tint(ThemeManager.window, Math.min(1.0F, ThemeManager.windowTint() + 0.08F)), i, 6.0F, GlassTheme.POPUPS);
         Draw2D.outline(arg, this.x, f5, this.width, f4, f6, 1.0F, ThemeManager.stroke);
         Draw2D.pushScissor(arg, this.x, f5, this.width, f4);
         List list = this.mode.getModes();

         while (this.hoverAnims.size() < list.size()) {
            this.hoverAnims.add(new SmoothDamp(18.0F));
         }

         for (int i2 = 0; i2 < list.size(); i2++) {
            float f7 = this.y + 3.0F + i2 * 15.0F;
            boolean flag = this.mode.get().equals(list.get(i2));
            float f8 = this.hoverAnims.get(i2).step(!this.closingRequested && UiKit.inside(f, g, this.x, f7, this.width, 15.0F), h);
            if (f8 > 0.01F) {
               Draw2D.round(
                  arg,
                  this.x + 3.0F,
                  f7 + 1.0F,
                  this.width - 6.0F,
                  13.0F,
                  ThemeManager.r(3.5F),
                  Colors.withAlpha(ThemeManager.hover, Math.round(Colors.alpha(ThemeManager.hover) * 2.0F * f8))
               );
            }

            int i3 = flag ? ThemeManager.accent() : Colors.lerp(ThemeManager.textDim, ThemeManager.text, f8);
            UiKit.VALUE
               .draw(arg, UiKit.VALUE.ellipsize(Localization.value((String)list.get(i2)), this.width - 24.0F), this.x + 8.0F, UiKit.VALUE.centerTop(f7 + 7.5F), i3);
            if (flag) {
               IconRenderer.draw(arg, Icons.CHECK, this.x + this.width - 9.0F, f7 + 7.5F, 7.0F, ThemeManager.accent());
            }
         }

         Draw2D.popScissor(arg);
         Draw2D.popAlpha();
      }
   }

   public boolean mouseClicked(float f, float g) {
      if (!this.closingRequested && UiKit.inside(f, g, this.x, this.y, this.width, this.listHeight())) {
         int i = (int)((g - this.y - 3.0F) / 15.0F);
         List list = this.mode.getModes();
         if (i >= 0 && i < list.size()) {
            this.mode.set((String)list.get(i));
         }

         this.close();
         return true;
      } else {
         return false;
      }
   }
}
