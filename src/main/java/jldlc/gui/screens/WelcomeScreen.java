package jldlc.gui.screens;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.internal.MenuSettingsStore;
import jldlc.internal.BackdropArt;
import jldlc.internal.MenuArtCache;
import jldlc.internal.BackdropLook;
import jldlc.internal.MenuSceneRenderer;
import jldlc.internal.MenuFitScale;
import jldlc.internal.MenuBackground;
import jldlc.internal.WordmarkRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.AppLanguage;
import jldlc.internal.Localization;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public final class WelcomeScreen extends Screen {
   private static final float CARD_WIDTH = 116.0F;
   private static final float CARD_HEIGHT = 92.0F;
   private static final float kcw = 14.0F;
   private static final AppLanguage[] LANGUAGES = new AppLanguage[]{AppLanguage.RU, AppLanguage.EN};
   private final Screen parentScreen;
   private final MenuSceneRenderer scene = new MenuSceneRenderer();
   private final BackdropLook look = new BackdropLook();
   private final MenuBackground background = MenuBackground.selected();
   private final SmoothDamp[] cardHover = new SmoothDamp[]{new SmoothDamp(13.0F), new SmoothDamp(13.0F)};
   private int selectedLanguage;
   private float startedAt = -1.0F;
   private float chosenAt = -1.0F;
   private int clickedIndex = -1;
   private boolean navigatedAway;
   private long lastNanoTime;
   private float frameDelta;
   private float fitScale = 1.0F;
   private float virtualWidth = 480.0F;
   private float virtualHeight = 270.0F;

   public WelcomeScreen(Screen arg) {
      super(Component.literal("Welcome"));
      this.parentScreen = arg;
      this.selectedLanguage = Localization.chosen() && !Localization.ru() ? 1 : 0;
      MenuArtCache.preload(this.background.key);
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      FrameClock.observe(arg);
      long l = System.nanoTime();
      this.frameDelta = this.lastNanoTime == 0L ? 0.016666668F : Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F);
      this.lastNanoTime = l;
      float f2 = MenuSceneRenderer.clock();
      if (this.startedAt < 0.0F) {
         this.startedAt = f2;
      }

      float f3 = f2 - this.startedAt;
      float f4 = this.chosenAt >= 0.0F ? EasingFunctions.clamp01((f2 - this.chosenAt) / 0.42F) : 0.0F;
      this.fitScale = MenuFitScale.scale(this.width, this.height);
      this.virtualWidth = this.width / this.fitScale;
      this.virtualHeight = this.height / this.fitScale;
      float f5 = i / this.fitScale;
      float f6 = j / this.fitScale;
      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, -16315888);
      BackdropArt jza2 = MenuArtCache.get(this.background.key);
      if (jza2 != null) {
         this.look.time = f2;
         this.look.blur = 1.0F;
         this.look.dim = 0.22F;
         this.look.zoom = 1.06F;
         this.look.tint = this.background.tint;
         this.look.tintAmount = 0.3F;
         this.scene.draw(arg, jza2, this.look, this.width, this.height, 1.0F, true);
      }

      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.scale(this.fitScale, this.fitScale);
      FontFace.setRenderScaleStepped(this.fitScale);
      Draw2D.pushAlpha(1.0F - EasingFunctions.inCubic(f4));

      try {
         float f7 = EasingFunctions.outCubic(EasingFunctions.clamp01((f3 - 0.05F) / 0.6F));
         Draw2D.pushAlpha(f7);
         float f8 = this.virtualHeight * 0.5F - 46.0F - 38.0F + (1.0F - f7) * 6.0F;
         FontFace vdn2 = FontRegistry.semibold(12.0F);
         vdn2.drawCentered(arg, "Choose your language", this.virtualWidth * 0.5F, vdn2.centerTop(f8), rgba(16777215, 0.97F));
         FontFace vdn3 = FontRegistry.medium(7.6F);
         vdn3.drawCentered(arg, "Выберите язык", this.virtualWidth * 0.5F, vdn3.centerTop(f8 + 15.0F), rgba(14149365, 0.72F));
         Draw2D.popAlpha();

         for (int i2 = 0; i2 < LANGUAGES.length; i2++) {
            this.drawCard(arg, gpuTextureView, i2, f5, f6, f3, f4);
         }

         FontFace vdn4 = FontRegistry.medium(6.2F);
         Draw2D.pushAlpha(EasingFunctions.clamp01((f3 - 0.7F) / 0.6F));
         vdn4.drawCentered(
            arg,
            "Сменить потом: кнопка с глобусом в чит-меню  ·  Change it later: the globe button in the cheat menu",
            this.virtualWidth * 0.5F,
            vdn4.centerTop(this.virtualHeight * 0.5F + 46.0F + 24.0F),
            rgba(16777215, 0.45F)
         );
         Draw2D.popAlpha();
      } finally {
         Draw2D.popAlpha();
         Draw2D.additive(false);
         matrix3x2fStack.popMatrix();
         FontFace.setRenderScale(1.0F);
      }

      if (f4 >= 1.0F && !this.navigatedAway) {
         this.navigatedAway = true;
         Minecraft client = this.minecraft;
         Object obj = client.level == null ? MainMenuScreen.afterWelcome() : this.parentScreen;
         client.schedule(() -> client.setScreen((Screen)obj));
      }
   }

   private float cardX(int i) {
      return this.virtualWidth * 0.5F - 116.0F - 7.0F + i * 130.0F;
   }

   private float cardY() {
      return this.virtualHeight * 0.5F - 46.0F;
   }

   private void drawCard(GuiGraphics arg, GpuTextureView gpuTextureView, int i, float f, float g, float h, float j) {
      float f2 = EasingFunctions.clamp01((h - 0.2F - i * 0.1F) / 0.6F);
      if (!(f2 <= 0.0F)) {
         float f3 = EasingFunctions.outBack(f2);
         float f4 = this.cardX(i);
         float f5 = this.cardY();
         boolean flag2 = this.chosenAt < 0.0F && f2 >= 1.0F && insideRect(f, g, f4, f5, 116.0F, 92.0F);
         if (flag2) {
            this.selectedLanguage = i;
         }

         boolean flag3 = flag2 || this.selectedLanguage == i && !insideRect(f, g, this.cardX(1 - i), f5, 116.0F, 92.0F) || this.clickedIndex == i;
         float f6 = this.cardHover[i].step(flag3, this.frameDelta);
         float f7 = this.clickedIndex == i ? EasingFunctions.clamp01(j * 2.0F) : 0.0F;
         float f8 = f5 + (1.0F - f3) * 18.0F - 3.0F * f6;
         float f9 = (0.92F + 0.08F * f3) * (1.0F + 0.03F * f7) * (this.clickedIndex >= 0 && this.clickedIndex != i ? 1.0F - 0.05F * j : 1.0F);
         float f10 = 13.0F;
         int i2 = this.background.accent;
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(f4 + 58.0F, f8 + 46.0F);
         matrix3x2fStack.scale(f9, f9);
         matrix3x2fStack.translate(-58.0F, -46.0F);
         Draw2D.pushAlpha(EasingFunctions.clamp01(f2 * 1.5F));

         try {
            Draw2D.shadow(arg, 0.0F, 5.0F, 116.0F, 92.0F, f10, 22.0F, rgba(0, 0.35F + 0.1F * f6));
            if (gpuTextureView != null && f6 > 0.01F) {
               Draw2D.additive(true);
               Draw2D.image(arg, gpuTextureView, -34.800003F, -27.6F, 185.6F, 147.2F, 0.0F, rgba(i2, 0.16F * f6));
               Draw2D.additive(false);
            }

            this.scene.frosted(arg, 0.0F, 0.0F, 116.0F, 92.0F, f10, f4, f8, this.virtualWidth, this.virtualHeight, rgba(16777215, 1.0F));
            Draw2D.round(arg, 0.0F, 0.0F, 116.0F, 92.0F, f10, rgba(658966, 0.3F - 0.08F * f6));
            Draw2D.round(arg, 0.0F, 0.0F, 116.0F, 92.0F, f10, rgba(16777215, 0.04F + 0.07F * f6));
            Draw2D.gradient(
               arg,
               0.0F,
               0.0F,
               116.0F,
               41.399998F,
               f10,
               f10,
               0.0F,
               0.0F,
               rgba(16777215, 0.09F),
               rgba(16777215, 0.09F),
               rgba(16777215, 0.0F),
               rgba(16777215, 0.0F)
            );
            Draw2D.outlineGradientV(
               arg,
               0.0F,
               0.0F,
               116.0F,
               92.0F,
               f10,
               0.8F,
               rgba(WordmarkRenderer.mix(16777215, i2, f6), 0.34F + 0.45F * f6),
               rgba(WordmarkRenderer.mix(16777215, i2, f6), 0.08F + 0.3F * f6)
            );
            AppLanguage wam2 = LANGUAGES[i];
            boolean flag4 = wam2 == AppLanguage.RU;
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.translate(43.0F, 16.0F);
            matrix3x2fStack.scale(1.5F, 1.5F);
            LanguageScreen.flag(arg, wam2, 0.0F, 0.0F);
            matrix3x2fStack.popMatrix();
            FontFace vdn2 = FontRegistry.semibold(10.5F);
            vdn2.drawCentered(
               arg, flag4 ? "Русский" : "English", 58.0F, vdn2.centerTop(62.0F), rgba(16777215, 0.97F)
            );
            FontFace vdn3 = FontRegistry.medium(6.6F);
            vdn3.drawCentered(
               arg,
               flag4 ? "RU" : "EN",
               58.0F,
               vdn3.centerTop(75.0F),
               rgba(WordmarkRenderer.mix(13161698, i2, f6), 0.7F + 0.3F * f6)
            );
         } finally {
            Draw2D.popAlpha();
            matrix3x2fStack.popMatrix();
         }
      }
   }

   private void chooseLanguage(int i) {
      if (!(this.chosenAt >= 0.0F)) {
         this.clickedIndex = i;
         Localization.set(LANGUAGES[i]);
         MenuSettingsStore.saveLater();
         this.chosenAt = MenuSceneRenderer.clock();
      }
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      if (arg.button() != 0) {
         return true;
      } else {
         float f = (float)arg.x() / this.fitScale;
         float f2 = (float)arg.y() / this.fitScale;

         for (int i = 0; i < LANGUAGES.length; i++) {
            if (insideRect(f, f2, this.cardX(i), this.cardY(), 116.0F, 92.0F)) {
               this.chooseLanguage(i);
            }
         }

         return true;
      }
   }

   public boolean keyPressed(KeyEvent arg) {
      switch (arg.key()) {
         case 32:
         case 257:
         case 335:
            this.chooseLanguage(this.selectedLanguage);
            break;
         case 258:
         case 262:
            this.selectedLanguage = this.selectedLanguage == 0 ? 1 : 0;
            break;
         case 263:
            this.selectedLanguage = 0;
      }

      return true;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void removed() {
      this.scene.close();
      FontFace.setRenderScale(1.0F);
   }

   private static boolean insideRect(float f, float g, float h, float i, float j, float k) {
      return f >= h && g >= i && f < h + j && g < i + k;
   }

   private static int rgba(int i, float f) {
      return WordmarkRenderer.rgba(i, f);
   }
}
