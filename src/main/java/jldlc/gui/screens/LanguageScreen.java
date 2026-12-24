package jldlc.gui.screens;

import jldlc.internal.GlassTheme;
import jldlc.internal.MenuSettingsStore;
import jldlc.internal.ThemeManager;
import jldlc.internal.UiKit;
import jldlc.internal.Colors;
import jldlc.internal.PanelEffects;
import jldlc.internal.FrameClock;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.TransitionProgress;
import jldlc.internal.FontFace;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.AppLanguage;
import jldlc.internal.Localization;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public final class LanguageScreen extends Screen {
   private static final float PANEL_WIDTH = 240.0F;
   private static final float PANEL_HEIGHT = 150.0F;
   private static final float MARGIN = 16.0F;
   private static final float CARD_X = 52.0F;
   private static final float CARD_HEIGHT = 64.0F;
   private static final float CARD_GAP = 10.0F;
   private static final AppLanguage[] LANGUAGES = new AppLanguage[]{AppLanguage.RU, AppLanguage.EN};
   private final Screen parent;
   private final TransitionProgress transition = new TransitionProgress(0.32F, 0.0F);
   private final SmoothDamp[] hoverDamps = new SmoothDamp[]{new SmoothDamp(16.0F), new SmoothDamp(16.0F)};
   private final SmoothDamp[] activeDamps = new SmoothDamp[]{new SmoothDamp(12.0F), new SmoothDamp(12.0F)};
   private int selected;
   private boolean closing;
   private boolean closeScheduled;
   private long lastFrame = -1L;
   private float deltaTime = 0.016666668F;
   private float scale = 1.0F;
   private float panelX;
   private float panelY;

   public LanguageScreen(Screen arg) {
      super(Component.literal("Language"));
      this.parent = arg;
      this.selected = !Localization.ru() && Localization.chosen() ? 1 : 0;

      for (int i = 0; i < LANGUAGES.length; i++) {
         this.activeDamps[i].set(Localization.chosen() && Localization.get() == LANGUAGES[i] ? 1.0F : 0.0F);
      }
   }

   private void updateFrame(GuiGraphics arg) {
      FrameClock.observe(arg);
      if (FrameClock.frame() != this.lastFrame) {
         this.lastFrame = FrameClock.frame();
         this.deltaTime = FrameClock.delta() * (float)ThemeManager.ANIMATION.get();
         ThemeManager.update(this.deltaTime);
         this.transition.update(this.deltaTime);
         if (this.closing && this.transition.finished() && !this.closeScheduled && this.minecraft != null) {
            this.closeScheduled = true;
            this.minecraft.schedule(() -> this.minecraft.setScreen(this.parent));
         }
      }
   }

   private float progress() {
      float f = this.transition.linear();
      return this.closing ? EasingFunctions.outCubic(f) : EasingFunctions.outQuint(f);
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      this.updateFrame(arg);
      float f2 = this.progress();
      if (this.minecraft != null && this.minecraft.level != null) {
         GlassTheme.capture(arg, Math.max(1, ThemeManager.BG_BLUR.getInt()), f2, null);
         Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, Colors.withAlpha(0, Math.round(140.0F * f2)));
      } else {
         GlassTheme.skip();
         this.renderPanorama(arg, f);
         arg.blurBeforeThisStratum();
         Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, Colors.withAlpha(0, Math.round(120.0F * f2)));
      }
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      this.updateFrame(arg);
      float f2 = this.progress();
      float f3 = Math.min((this.width - 16.0F) / 240.0F, (this.height - 16.0F) / 150.0F);
      float f4 = Math.max(0.4F, Math.min((float)ThemeManager.SCALE.get() * 1.1F, f3));
      this.scale = f4 * (0.96F + 0.04F * f2);
      this.panelX = this.width * 0.5F - 120.0F * this.scale;
      this.panelY = this.height * 0.5F - 75.0F * this.scale + (1.0F - f2) * 8.0F;
      float f5 = (i - this.panelX) / this.scale;
      float f6 = (j - this.panelY) / this.scale;
      FontFace.setRenderScale(f4);
      arg.pose().pushMatrix();
      arg.pose().translate(this.panelX, this.panelY);
      arg.pose().scale(this.scale, this.scale);
      Draw2D.pushAlpha(f2);

      try {
         this.renderPanel(arg, f5, f6);
      } finally {
         Draw2D.popAlpha();
         arg.pose().popMatrix();
         FontFace.setRenderScale(1.0F);
      }
   }

   private float cardWidth() {
      return 99.0F;
   }

   private float cardY(int i) {
      return 16.0F + i * (this.cardWidth() + 10.0F);
   }

   private void renderPanel(GuiGraphics arg, float f, float g) {
      float f2 = ThemeManager.r(12.0F);
      float f3 = ThemeManager.lightness();
      Draw2D.shadow(arg, 0.0F, 4.0F, 240.0F, 150.0F, f2, 18.0F, ThemeManager.shadow);
      Draw2D.round(arg, 0.0F, 0.0F, 240.0F, 150.0F, f2, Colors.withAlpha(ThemeManager.window, 255));
      PanelEffects.sheen(arg, 0.0F, 0.0F, 240.0F, 60.0F, f2, 0.8F * (1.0F - 0.7F * f3));
      Draw2D.outline(arg, 0.0F, 0.0F, 240.0F, 150.0F, f2, 1.0F, ThemeManager.stroke);
      PanelEffects.rim(arg, 0.0F, 0.0F, 240.0F, 150.0F, f2, f3, 1.1F);
      Draw2D.circle(arg, 25.0F, 24.0F, 10.0F, ThemeManager.accent(40));
      IconRenderer.draw(arg, Icons.GLOBE, 25.0F, 24.0F, 11.0F, ThemeManager.accent());
      String text2 = Localization.chosen()
         ? Localization.s("Language", "Язык")
         : "Язык  ·  Language";
      UiKit.TITLE.draw(arg, text2, 41.0F, UiKit.TITLE.centerTop(20.0F), ThemeManager.text);
      String text3 = Localization.chosen()
         ? Localization.s("Choose the client language", "Выберите язык клиента")
         : "Выберите язык  ·  Choose your language";
      UiKit.SUBTITLE.draw(arg, UiKit.SUBTITLE.ellipsize(text3, 183.0F), 41.0F, UiKit.SUBTITLE.centerTop(32.0F), ThemeManager.textMuted);

      for (int i = 0; i < LANGUAGES.length; i++) {
         this.renderCard(arg, i, f, g);
      }

      String text4 = !Localization.chosen() && !Localization.ru()
         ? "Сменить можно кнопкой с глобусом в меню"
         : Localization.s(
            "You can change it any time: the globe button in the menu",
            "Сменить можно в любой момент: кнопка с глобусом в меню"
         );
      UiKit.SMALL.drawCentered(arg, UiKit.SMALL.ellipsize(text4, 208.0F), 120.0F, UiKit.SMALL.centerTop(135.0F), Colors.mulAlpha(ThemeManager.textMuted, 0.9F));
   }

   private void renderCard(GuiGraphics arg, int i, float f, float g) {
      float f2 = this.cardY(i);
      float f3 = this.cardWidth();
      boolean flag2 = !this.closing && UiKit.inside(f, g, f2, 52.0F, f3, 64.0F);
      if (flag2) {
         this.selected = i;
      }

      float f4 = this.hoverDamps[i].step(flag2 || this.selected == i && !this.overAnyCard(f, g), this.deltaTime);
      boolean flag3 = Localization.chosen() && Localization.get() == LANGUAGES[i];
      float f5 = this.activeDamps[i].step(flag3, this.deltaTime);
      float f6 = 52.0F - 1.5F * f4;
      float f7 = ThemeManager.r(8.0F);
      float f8 = ThemeManager.lightness();
      PanelEffects.shadow(arg, f2, f6, f3, 64.0F, f7, 0.3F + 0.7F * f4, f8);
      Draw2D.round(arg, f2, f6, f3, 64.0F, f7, Colors.lerp(ThemeManager.card | 0xFF000000, ThemeManager.cardHover | 0xFF000000, f4));
      Draw2D.outline(
         arg, f2, f6, f3, 64.0F, f7, 1.0F, Colors.lerp(Colors.lerp(ThemeManager.stroke, ThemeManager.textMuted, 0.35F * f4), ThemeManager.accent(), Math.max(f5, 0.6F * f4))
      );
      PanelEffects.rim(arg, f2, f6, f3, 64.0F, f7, f8, 0.8F);
      flag(arg, LANGUAGES[i], f2 + 11.0F, f6 + 11.0F);
      boolean flag4 = LANGUAGES[i] == AppLanguage.RU;
      UiKit.LOGO
         .draw(
            arg,
            flag4 ? "RU" : "EN",
            f2 + 11.0F,
            UiKit.LOGO.centerTop(f6 + 38.0F),
            Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f4, f5))
         );
      UiKit.LABEL
         .draw(
            arg,
            flag4 ? "Русский" : "English",
            f2 + 11.0F,
            UiKit.LABEL.centerTop(f6 + 52.0F),
            ThemeManager.textMuted
         );
      if (f5 > 0.01F) {
         float f9 = f2 + f3 - 12.0F;
         float f10 = f6 + 12.0F;
         float f11 = EasingFunctions.outBack(f5);
         arg.pose().pushMatrix();
         arg.pose().translate(f9, f10);
         arg.pose().scale(f11, f11);
         Draw2D.circle(arg, 0.0F, 0.0F, 5.5F, ThemeManager.accent());
         IconRenderer.draw(arg, Icons.CHECK, 0.0F, 0.0F, 7.0F, ThemeManager.onAccent());
         arg.pose().popMatrix();
      } else if (f4 > 0.01F) {
         Draw2D.pushAlpha(f4);
         IconRenderer.draw(arg, Icons.CHEVRON_RIGHT, f2 + f3 - 12.0F, f6 + 32.0F, 8.0F, ThemeManager.accent());
         Draw2D.popAlpha();
      }
   }

   private boolean overAnyCard(float f, float g) {
      for (int i = 0; i < LANGUAGES.length; i++) {
         if (UiKit.inside(f, g, this.cardY(i), 52.0F, this.cardWidth(), 64.0F)) {
            return true;
         }
      }

      return false;
   }

   public static void flag(GuiGraphics arg, AppLanguage arg2, float f, float g) {
      float f2 = 20.0F;
      float f3 = 13.0F;
      float f4 = 2.5F;
      if (arg2 == AppLanguage.RU) {
         Draw2D.round(arg, f, g, f2, f3, f4, -2807010);
         Draw2D.round(arg, f, g, f2, f3 * 2.0F / 3.0F, f4, f4, 0.0F, 0.0F, -16762458);
         Draw2D.round(arg, f, g, f2, f3 / 3.0F, f4, f4, 0.0F, 0.0F, -1);
         Draw2D.rect(arg, f, g + f3 / 3.0F - 0.5F, f2, 1.0F, -16762458);
      } else {
         Draw2D.round(arg, f, g, f2, f3, f4, -14729329);
         Draw2D.line(arg, f + 1.0F, g + 1.0F, f + f2 - 1.0F, g + f3 - 1.0F, 2.2F, -1);
         Draw2D.line(arg, f + f2 - 1.0F, g + 1.0F, f + 1.0F, g + f3 - 1.0F, 2.2F, -1);
         Draw2D.line(arg, f + 1.0F, g + 1.0F, f + f2 - 1.0F, g + f3 - 1.0F, 0.9F, -3665874);
         Draw2D.line(arg, f + f2 - 1.0F, g + 1.0F, f + 1.0F, g + f3 - 1.0F, 0.9F, -3665874);
         Draw2D.rect(arg, f + f2 * 0.5F - 2.0F, g, 4.0F, f3, -1);
         Draw2D.rect(arg, f, g + f3 * 0.5F - 2.0F, f2, 4.0F, -1);
         Draw2D.rect(arg, f + f2 * 0.5F - 1.1F, g, 2.2F, f3, -3665874);
         Draw2D.rect(arg, f, g + f3 * 0.5F - 1.1F, f2, 2.2F, -3665874);
      }

      Draw2D.outline(arg, f, g, f2, f3, f4, 0.8F, 805306368);
   }

   private void choose(int i) {
      if (!this.closing) {
         Localization.set(LANGUAGES[i]);
         MenuSettingsStore.saveLater();
         this.onClose();
      }
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      if (!this.closing && arg.button() == 0) {
         float f = (float)((arg.x() - this.panelX) / this.scale);
         float f2 = (float)((arg.y() - this.panelY) / this.scale);

         for (int i = 0; i < LANGUAGES.length; i++) {
            if (UiKit.inside(f, f2, this.cardY(i), 52.0F, this.cardWidth(), 64.0F)) {
               this.choose(i);
               return true;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public boolean keyPressed(KeyEvent arg) {
      int i = arg.key();
      if (this.closing) {
         return true;
      } else {
         switch (i) {
            case 32:
            case 257:
            case 335:
               this.choose(this.selected);
               break;
            case 256:
               this.onClose();
               break;
            case 258:
            case 262:
            case 264:
               this.selected = this.selected == 0 ? 1 : 0;
               break;
            case 263:
            case 265:
               this.selected = 0;
         }

         return true;
      }
   }

   public void onClose() {
      if (!this.closing) {
         this.closing = true;
         this.transition.backward();
      }
   }

   public void removed() {
      FontFace.setRenderScale(1.0F);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
