package jldlc.gui.screens;

import jldlc.internal.JLog;
import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.EmergencyShutdown;
import jldlc.internal.MenuSettingsStore;
import jldlc.internal.IasModDetector;
import jldlc.internal.MenuParticlesRenderer;
import jldlc.internal.BackdropArt;
import jldlc.internal.MenuArtCache;
import jldlc.internal.BackdropLook;
import jldlc.internal.MenuSceneRenderer;
import jldlc.internal.MenuStyleSettings;
import jldlc.internal.MenuFitScale;
import jldlc.internal.MenuBackground;
import jldlc.internal.WordmarkRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.GpuImage;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.HiddenBrand;
import jldlc.internal.Localization;
import java.net.URI;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.SharedConstants;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.joml.Matrix3x2fStack;

public final class MainMenuScreen extends Screen {
   public static final String GITHUB = "https://github.com/JemmaperXD";
   public static final String DISCORD = "https://discord.gg/g4fmYmGeR";
   private static final float BUTTON_WIDTH = 138.0F;
   private static final float BUTTON_HEIGHT = 25.0F;
   private static final float THUMB_RADIUS = 7.0F;
   private static final float CLICK_ANIM_TIME = 0.24F;
   private static final float DIALOG_WIDTH = 228.0F;
   private static final float DIALOG_HEIGHT = 118.0F;
   private static final float ICON_BUTTON_SIZE = 21.0F;
   private static final float jtm = 6.0F;
   private static final float jtn = 12.0F;
   private static final float THUMB_WIDTH = 74.0F;
   private static final float THUMB_HEIGHT = 42.0F;
   private static final float PANEL_WIDTH = 254.0F;
   private static final int BUTTON_COUNT = 4;
   private static final int ICON_BUTTON_COUNT = 4;
   private final MenuSceneRenderer scene = new MenuSceneRenderer();
   private final MenuSceneRenderer prevScene = new MenuSceneRenderer();
   private final BackdropLook look = new BackdropLook();
   private final BackdropLook prevLook = new BackdropLook();
   private final WordmarkRenderer wordmark = new WordmarkRenderer(34.0F);
   private final SmoothDamp[] buttonHover = new SmoothDamp[4];
   private final SmoothDamp[] iconHover = new SmoothDamp[4];
   private final SmoothDamp[] thumbHover = new SmoothDamp[MenuBackground.values().length];
   private final SmoothDamp panelOpenDamp = new SmoothDamp(11.0F);
   private final SmoothDamp dialogOpenDamp = new SmoothDamp(10.0F);
   private final SmoothDamp[] dialogButtonHover = new SmoothDamp[]{new SmoothDamp(14.0F), new SmoothDamp(14.0F)};
   private final float[] iconClickAt = new float[]{-10.0F, -10.0F, -10.0F, -10.0F};
   private final float[] thumbClickAt = new float[MenuBackground.values().length];
   private MenuBackground background = MenuBackground.selected();
   private MenuParticlesRenderer particles = new MenuParticlesRenderer(this.background.particles, 7L);
   private String prevBackgroundKey;
   private MenuParticlesRenderer prevParticles;
   private float fadeStart = -10.0F;
   private float fadeDuration = 1.0F;
   private boolean fromWelcome;
   private float startedAt = -1.0F;
   private float buttonsAt = -1.0F;
   private boolean reopening;
   private boolean panelOpen;
   private boolean dialogOpen;
   private int pressedButton = -1;
   private float scrollPos;
   private float scrollTarget;
   private float pressedAt = -10.0F;
   private float pressOffsetX;
   private int pendingButton = -1;
   private float quitAt = -1.0F;
   private float parallaxX;
   private float parallaxY;
   private long lastNanoTime;
   private float frameDelta;
   private float fitScale = 1.0F;
   private float virtualWidth = 480.0F;
   private float virtualHeight = 270.0F;
   private float titleX = -1.0F;
   private int lastWidth = -1;
   private int lastHeight = -1;
   private final SmoothDamp titleDamp = new SmoothDamp(9.0F, MenuStyleSettings.TITLE.get() && !MenuBackground.selected().logo() ? 1.0F : 0.0F);
   private final SmoothDamp logoDamp = new SmoothDamp(6.0F, MenuBackground.selected().logo() ? 1.0F : 0.0F);
   private final SmoothDamp lightDamp = new SmoothDamp(6.0F, MenuBackground.selected().light ? 1.0F : 0.0F);
   private final SmoothDamp particlesDamp = new SmoothDamp(6.0F, MenuStyleSettings.PARTICLES.get() ? 1.0F : 0.0F);
   private final SmoothDamp[] rowHover = new SmoothDamp[9];
   private final SmoothDamp[] rowValue = new SmoothDamp[9];
   private int draggingRow = -1;
   private float shownAt = -1.0F;
   private static final float LOGO_MAX_SIZE = 0.95F;
   private static final float LOGO_BASE_SIZE = 0.56F;
   private static final float PANEL_HEADER_HEIGHT = 24.0F;
   private static final float TITLE_MARGIN = 34.0F;
   private static final int STYLE_ROW_COUNT = 9;
   private static final float STYLE_ROW_HEIGHT = 19.0F;
   private static final float SEGMENTED_WIDTH = 132.0F;
   private static final float SEGMENTED_HEIGHT = 13.0F;
   private static final float TOGGLE_WIDTH = 20.0F;
   private static final int THUMBS_PER_ROW = 3;

   public MainMenuScreen() {
      super(Component.literal(HiddenBrand.get()));

      for (int i = 0; i < 4; i++) {
         this.buttonHover[i] = new SmoothDamp(14.0F);
      }

      for (int i2 = 0; i2 < 4; i2++) {
         this.iconHover[i2] = new SmoothDamp(14.0F);
      }

      for (int i3 = 0; i3 < 9; i3++) {
         this.rowHover[i3] = new SmoothDamp(14.0F);
         this.rowValue[i3] = new SmoothDamp(14.0F, styleRowValue(i3));
      }

      for (int i4 = 0; i4 < this.thumbHover.length; i4++) {
         this.thumbHover[i4] = new SmoothDamp(14.0F);
         this.thumbClickAt[i4] = -10.0F;
      }

      MenuArtCache.preload(this.background.key);
   }

   public static MainMenuScreen afterWelcome() {
      MainMenuScreen mainMenuScreen = new MainMenuScreen();
      mainMenuScreen.fromWelcome = true;
      return mainMenuScreen;
   }

   protected void init() {
      if (EmergencyShutdown.armed() && this.minecraft != null) {
         this.minecraft.setScreen(new TitleScreen());
      } else {
         if (this.reopening) {
            this.reopening = false;
            this.buttonsAt = MenuSceneRenderer.clock() - 0.3F;
            this.pendingButton = -1;
            this.pressedButton = -1;
         }
      }
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      FrameClock.observe(arg);
      long l = System.nanoTime();
      if (this.width >= 64 && this.height >= 64) {
         if (this.width != this.lastWidth || this.height != this.lastHeight) {
            this.lastWidth = this.width;
            this.lastHeight = this.height;
            this.titleX = -1.0F;
         }

         this.frameDelta = this.lastNanoTime == 0L ? 0.016666668F : Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F);
         this.lastNanoTime = l;
         float f2 = MenuSceneRenderer.clock();
         if (this.startedAt < 0.0F) {
            this.startedAt = f2;
            this.buttonsAt = f2;
            this.shownAt = f2;
         }

         float f3 = f2 - this.startedAt;
         float f4 = f2 - this.shownAt;
         this.fitScale = MenuFitScale.scale(this.width, this.height);
         this.virtualWidth = this.width / this.fitScale;
         this.virtualHeight = this.height / this.fitScale;
         float f5 = i / this.fitScale;
         float f6 = j / this.fitScale;
         float f7 = 1.0F - (float)Math.exp(-this.frameDelta * 2.2F);
         if (!MenuStyleSettings.PARALLAX.get()) {
            this.parallaxX = this.parallaxX - this.parallaxX * f7;
            this.parallaxY = this.parallaxY - this.parallaxY * f7;
         } else if (i >= 0 && j >= 0 && i <= this.width && j <= this.height) {
            this.parallaxX = this.parallaxX + ((float)i / this.width - 0.5F - this.parallaxX) * f7;
            this.parallaxY = this.parallaxY + ((float)j / this.height - 0.5F - this.parallaxY) * f7;
         }

         float f8 = this.targetTitleX();
         this.titleX = this.titleX < 0.0F ? f8 : this.titleX + (f8 - this.titleX) * (1.0F - (float)Math.exp(-this.frameDelta * 9.0F));
         float f9 = this.titleDamp.step(MenuStyleSettings.TITLE.get() && !this.background.logo(), this.frameDelta);
         this.logoDamp.step(this.background.logo(), this.frameDelta);
         this.lightDamp.step(this.background.light, this.frameDelta);
         float f10 = this.particlesDamp.step(MenuStyleSettings.PARTICLES.get(), this.frameDelta);
         GpuTextureView gpuTextureView = GlowSpriteCache.view();
         this.drawBackdrop(arg, f2, f3);
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.scale(this.fitScale, this.fitScale);
         FontFace.setRenderScaleStepped(this.fitScale);

         try {
            this.drawVignette(arg);
            float f11 = this.fadeProgress();
            if (this.prevParticles != null && f11 > 0.0F) {
               this.prevParticles.draw(arg, gpuTextureView, this.virtualWidth, this.virtualHeight, f2, false, this.parallaxX, this.parallaxY, f11 * f10);
            }

            this.particles.draw(arg, gpuTextureView, this.virtualWidth, this.virtualHeight, f2, false, this.parallaxX, this.parallaxY, EasingFunctions.clamp01(f3 / 1.2F) * (1.0F - f11) * f10);
            float f12 = this.fitScale * Minecraft.getInstance().getWindow().getGuiScale();
            float f13 = EasingFunctions.clamp01((f4 - 0.1F) / 1.25F);
            if (f9 > 0.01F) {
               float f14 = this.wordmark.width(f12) * 0.5F + 14.0F;
               float f15 = Math.max(f14, Math.min(this.virtualWidth - f14, this.titleX + 69.0F));
               Draw2D.pushAlpha(f9);
               this.wordmark
                  .draw(
                     arg,
                     gpuTextureView,
                     f15 - this.parallaxX * 5.0F,
                     this.virtualHeight * 0.5F - 75.0F - this.parallaxY * 3.0F - (1.0F - f9) * 8.0F,
                     1.0F,
                     f12,
                     f2,
                     f13,
                     this.parallaxX * 2.0F,
                     this.parallaxY * 2.0F,
                     this.background.accent
                  );
               Draw2D.popAlpha();
            }

            boolean flag = this.panelOpen && this.overPanel(f5, f6);

            for (int i4 = 0; i4 < 4; i4++) {
               this.drawButton(arg, gpuTextureView, i4, f5, f6, f2, flag);
            }

            if (this.prevParticles != null && f11 > 0.0F) {
               this.prevParticles.draw(arg, gpuTextureView, this.virtualWidth, this.virtualHeight, f2, true, this.parallaxX, this.parallaxY, f11 * f10);
            }

            this.particles.draw(arg, gpuTextureView, this.virtualWidth, this.virtualHeight, f2, true, this.parallaxX, this.parallaxY, EasingFunctions.clamp01(f3 / 1.2F) * (1.0F - f11) * f10);
            float f16 = EasingFunctions.outCubic(EasingFunctions.clamp01((f4 - 0.6F) / 0.7F));
            Draw2D.pushAlpha(f16);

            try {
               for (int i2 = 0; i2 < 4; i2++) {
                  this.drawIconButton(arg, gpuTextureView, i2, f5, f6, f16);
               }

               this.drawVersion(arg);
            } finally {
               Draw2D.popAlpha();
            }

            this.drawPanel(arg, f5, f6);
            this.drawIasDialog(arg, gpuTextureView, f5, f6, f2);
         } finally {
            Draw2D.additive(false);
            matrix3x2fStack.popMatrix();
            FontFace.setRenderScale(1.0F);
         }

         if (this.pendingButton >= 0 && f2 - this.pressedAt >= 0.24F) {
            int i3 = this.pendingButton;
            this.pendingButton = -1;
            this.openScreenFor(i3);
         }

         if (this.quitAt >= 0.0F && f2 >= this.quitAt) {
            this.quitAt = -1.0F;
            this.minecraft.stop();
         }
      } else {
         this.lastNanoTime = 0L;
      }
   }

   private float fadeProgress() {
      if (this.prevBackgroundKey == null) {
         return 0.0F;
      } else {
         float f = 1.0F - EasingFunctions.inOutCubic((MenuSceneRenderer.clock() - this.fadeStart) / this.fadeDuration);
         if (f <= 0.0F) {
            this.prevBackgroundKey = null;
            this.prevParticles = null;
            this.prevScene.close();
            MenuArtCache.releaseExcept(this.background.key);
            return 0.0F;
         } else {
            return f;
         }
      }
   }

   private void drawBackdrop(GuiGraphics arg, float f, float g) {
      BackdropArt jza2 = MenuArtCache.get(this.background.key);
      if (jza2 == null && this.prevBackgroundKey != null) {
         this.fadeStart = f;
      }

      float f2 = this.fadeProgress();
      Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, -16118250);
      float f3 = this.fromWelcome ? EasingFunctions.inOutCubic(EasingFunctions.clamp01((g - 0.1F) / 1.3F)) : 1.0F;
      if (jza2 != null) {
         this.look.time = f;
         this.look.zoom = 1.05F + 0.01F * (1.0F - f3);
         this.look.panX = -this.parallaxX * 0.014F * f3;
         this.look.panY = -this.parallaxY * 0.01F * f3;
         this.look.blur = 1.0F - f3;
         this.look.dim = 0.04F + 0.18F * (1.0F - f3) + (float)MenuStyleSettings.DIM.get();
         this.look.tint = this.background.tint;
         this.look.tintAmount = 0.3F;
         this.look.fall = null;
         this.look.pool = null;
         this.placeLogo(this.look, f3);
         this.scene.draw(arg, jza2, this.look, this.width, this.height, 1.0F, true);
      }

      if (f2 > 0.0F) {
         BackdropArt jza3 = MenuArtCache.get(this.prevBackgroundKey);
         if (jza3 != null) {
            this.prevLook.time = f;
            this.prevLook.panX = this.look.panX;
            this.prevLook.panY = this.look.panY;
            MenuBackground kbs2 = backgroundByKey(this.prevBackgroundKey);
            this.prevLook.blur = 0.0F;
            this.prevLook.dim = 0.04F + (float)MenuStyleSettings.DIM.get();
            this.prevLook.zoom = 1.05F;
            this.prevLook.tint = kbs2.tint;
            this.prevLook.tintAmount = 0.3F;
            this.prevLook.fall = null;
            this.prevLook.pool = null;
            this.placeLogo(this.prevLook, 1.0F);
            this.prevScene.draw(arg, jza3, this.prevLook, this.width, this.height, f2, false);
         }
      }
   }

   private void drawVignette(GuiGraphics arg) {
      float f = 1.0F - this.lightDamp.get();
      if (!(f <= 0.01F)) {
         Draw2D.gradientV(arg, 0.0F, 0.0F, this.virtualWidth, 120.0F, 0.0F, rgba(329484, 0.42F * f), rgba(329484, 0.0F));
         Draw2D.gradientV(arg, 0.0F, this.virtualHeight - 90.0F, this.virtualWidth, 90.0F, 0.0F, rgba(329484, 0.0F), rgba(329484, 0.5F * f));
         Draw2D.rect(arg, 0.0F, 0.0F, this.virtualWidth, this.virtualHeight, rgba(329484, 0.08F * f));
      }
   }

   private float titleSideFactor() {
      float f = Math.max(1.0F, this.virtualWidth * 0.5F - 34.0F - 69.0F);
      return Math.max(-1.0F, Math.min(1.0F, (this.currentTitleX() + 69.0F - this.virtualWidth * 0.5F) / f));
   }

   private void placeLogo(BackdropLook arg, float f) {
      float f2 = this.titleSideFactor();
      float f3 = Math.abs(f2);
      float f4 = this.currentTitleX();
      float f5 = f2 <= 0.0F ? (f4 + 138.0F + this.virtualWidth) * 0.5F : f4 * 0.5F;
      float f6 = 0.56F + 0.39F * f3;
      float f7 = 0.435F * f6 * this.virtualHeight;
      float f8 = this.titleY() - 14.0F - f7 * 0.5F;
      float f9 = this.virtualWidth * 0.5F + (f5 - this.virtualWidth * 0.5F) * f3 - this.parallaxX * 6.0F;
      float f10 = f8 + (this.virtualHeight * 0.5F - f8) * f3 - this.parallaxY * 4.0F;
      arg.logoF(0.5F + (f9 / this.virtualWidth - 0.5F) * f, 0.5F + (f10 / this.virtualHeight - 0.5F) * f, 0.92F + (f6 - 0.92F) * f, this.virtualWidth / this.virtualHeight);
   }

   private float titleY() {
      float f = 1.0F - Math.abs(this.titleSideFactor());
      return this.virtualHeight * 0.5F - 25.6F - 34.9F * (1.0F - this.titleDamp.get()) + 56.9F * this.logoDamp.get() * f;
   }

   private float buttonY(int i) {
      return this.titleY() + i * 32.0F;
   }

   private float currentTitleX() {
      return this.titleX < 0.0F ? this.targetTitleX() : this.titleX;
   }

   private float targetTitleX() {
      String text = MenuStyleSettings.POSITION.get();

      return switch (text) {
         case "Left" -> 34.0F;
         case "Right" -> this.virtualWidth - 34.0F - 138.0F;
         default -> (this.virtualWidth - 138.0F) * 0.5F;
      };
   }

   private void drawButton(GuiGraphics arg, GpuTextureView gpuTextureView, int i, float f, float g, float h, boolean bl) {
      float f2 = EasingFunctions.clamp01((h - this.buttonsAt - 0.45F - i * 0.1F) / 0.6F);
      if (!(f2 <= 0.0F)) {
         float f3 = EasingFunctions.outBack(f2);
         float f4 = this.currentTitleX();
         float f5 = this.pendingButton >= 0 ? EasingFunctions.outCubic(EasingFunctions.clamp01((h - this.pressedAt) / 0.24F)) : 0.0F;
         boolean flag = this.pendingButton == i;
         float f6 = this.buttonY(i) + (1.0F - f3) * 16.0F + (flag ? 0.0F : f5 * (i < this.pendingButton ? -5.0F : 5.0F));
         boolean flag2 = !bl && !this.dialogOpen && this.pendingButton < 0 && f2 >= 1.0F && inside(f, g, f4, this.buttonY(i), 138.0F, 25.0F);
         float f7 = this.buttonHover[i].step(flag2 || flag, this.frameDelta);
         float f8 = this.pressedButton == i ? EasingFunctions.clamp01((h - this.pressedAt) / 0.5F) : 1.0F;
         float f9 = f8 < 1.0F ? (float)(Math.sin(Math.PI * EasingFunctions.clamp01(f8 * 2.4F)) * (1.0F - f8 * 0.6F)) : 0.0F;
         float f10 = (0.9F + 0.1F * f3) * (1.0F + 0.025F * f7 - 0.06F * f9) * (flag ? 1.0F : 1.0F - 0.04F * f5);
         float f11 = Math.max(1.5F, 12.5F * (float)MenuStyleSettings.ROUND.get());
         int i2 = this.background.accent;
         String text = MenuStyleSettings.BUTTONS.get();
         boolean flag3 = text.equals("Outline");
         float f12 = (float)MenuStyleSettings.BLUR.get();
         float f13 = text.equals("Dark") ? 0.0F : this.lightDamp.get();
         int i3 = mix(16777215, 1842982, f13);
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(f4 + 69.0F, f6 + 12.5F);
         matrix3x2fStack.scale(f10, f10);
         matrix3x2fStack.translate(-69.0F, -12.5F);
         Draw2D.pushAlpha(EasingFunctions.clamp01(f2 * 1.6F) * (flag ? 1.0F : 1.0F - 0.55F * f5));

         try {
            if (f8 < 1.0F) {
               float f14 = 9.0F * EasingFunctions.outCubic(f8);
               Draw2D.outline(arg, -f14, -f14, 138.0F + 2.0F * f14, 25.0F + 2.0F * f14, f11 + f14, 1.0F, rgba(i2, 0.7F * (1.0F - f8)));
            }

            Draw2D.shadow(arg, 0.0F, 3.0F, 138.0F, 25.0F, f11, 14.0F, rgba(0, ((flag3 ? 0.1F : 0.28F) + 0.1F * f7) * (1.0F - 0.65F * f13)));
            if (gpuTextureView != null && f7 > 0.01F) {
               Draw2D.additive(true);
               Draw2D.image(arg, gpuTextureView, -20.7F, -30.000002F, 179.4F, 85.0F, 0.0F, rgba(i2, 0.13F * f7));
               Draw2D.additive(false);
            }

            if (f12 > 0.01F) {
               this.scene.frosted(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, f4, f6, this.virtualWidth, this.virtualHeight, rgba(16777215, f12));
            }

            switch (text) {
               case "Dark":
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(658708, 0.8F - 0.12F * f7));
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(i2, 0.04F + 0.12F * f7));
                  break;
               case "Light":
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(16777215, 0.2F + 0.5F * f13 + 0.08F * f7));
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(i2, 0.06F + 0.12F * f7));
                  break;
               case "Outline":
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(mix(790552, 16777215, f13), 0.1F + 0.12F * f7));
                  break;
               default:
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(mix(790552, 16777215, f13), 0.34F - 0.12F * f7 + (0.24F + 0.2F * f7) * f13));
                  Draw2D.round(arg, 0.0F, 0.0F, 138.0F, 25.0F, f11, rgba(mix(16777215, i2, 0.4F), 0.05F + 0.1F * f7));
                  Draw2D.gradient(
                     arg,
                     0.0F,
                     0.0F,
                     138.0F,
                     12.5F,
                     f11,
                     f11,
                     0.0F,
                     0.0F,
                     rgba(16777215, 0.09F),
                     rgba(16777215, 0.09F),
                     rgba(16777215, 0.0F),
                     rgba(16777215, 0.0F)
                  );
            }

            if (f8 < 1.0F) {
               float f16 = 138.0F * EasingFunctions.outCubic(f8);
               float f17 = Math.max(0.0F, this.pressOffsetX - f16);
               float f15 = Math.min(138.0F, this.pressOffsetX + f16);
               Draw2D.round(arg, f17, 0.0F, f15 - f17, 25.0F, f11, rgba(mix(16777215, i2, 0.5F), 0.3F * (1.0F - f8)));
            }

            Draw2D.outlineGradientV(
               arg,
               0.0F,
               0.0F,
               138.0F,
               25.0F,
               f11,
               flag3 ? 1.0F : 0.7F,
               rgba(mix(i3, i2, f7), ((flag3 ? 0.62F : 0.34F) + 0.35F * f7) * (1.0F - 0.55F * f13)),
               rgba(mix(i3, i2, f7), ((flag3 ? 0.42F : 0.08F) + 0.3F * f7) * (1.0F + 0.4F * f13))
            );

            Icons vhz2 = switch (i) {
               case 0 -> Icons.PLAYER;
               case 1 -> Icons.FRIENDS;
               case 2 -> Icons.ACCOUNTS;
               default -> Icons.SETTINGS;
            };

            String text2 = switch (i) {
               case 0 -> Localization.s("Singleplayer", "Одиночная игра");
               case 1 -> Localization.s("Multiplayer", "Сетевая игра");
               case 2 -> Localization.s("Alt manager", "Альт менеджер");
               default -> Localization.s("Settings", "Настройки");
            };
            int i4 = mix(mix(15922682, 16777215, f7), 1447965, f13);
            IconRenderer.draw(arg, vhz2, 16.0F + 2.0F * f7, 12.5F, 10.5F, rgba(mix(mix(14541806, 3817290, f13), i2, f7), 0.9F + 0.1F * f7));
            FontFace vdn2 = FontRegistry.semibold(8.4F);
            vdn2.drawCentered(arg, text2, 69.0F + 3.0F * f7, vdn2.centerTop(12.5F), rgba(i4, 1.0F));
            if (f7 > 0.01F) {
               Draw2D.pushAlpha(f7);
               IconRenderer.draw(arg, Icons.CHEVRON_RIGHT, 122.0F - 4.0F * (1.0F - f7), 12.5F, 8.0F, rgba(i2, 1.0F));
               Draw2D.popAlpha();
            }
         } finally {
            Draw2D.popAlpha();
            matrix3x2fStack.popMatrix();
         }
      }
   }

   private float iconX(int i) {
      return this.virtualWidth - 12.0F - 21.0F - (3 - i) * 27.0F - (i < 2 ? 5.0F : 0.0F);
   }

   private void drawIconButton(GuiGraphics arg, GpuTextureView gpuTextureView, int i, float f, float g, float h) {
      float f2 = this.iconX(i);
      float f3 = 12.0F + (1.0F - h) * -8.0F;
      boolean flag = !this.dialogOpen && inside(f, g, f2, 12.0F, 21.0F, 21.0F) && (!this.panelOpen || i == 2 || !this.overPanel(f, g));
      float f4 = this.iconHover[i].step(flag || i == 2 && this.panelOpen, this.frameDelta);
      float f5 = EasingFunctions.clamp01((MenuSceneRenderer.clock() - this.iconClickAt[i]) / 0.5F);
      float f6 = f5 < 1.0F ? (float)Math.sin(Math.PI * EasingFunctions.clamp01(f5 * 2.4F)) * (1.0F - f5 * 0.5F) : 0.0F;

      int i2 = switch (i) {
         case 0 -> 2796526;
         case 1 -> 8227839;
         case 2 -> this.background.accent;
         default -> 16739179;
      };
      float f7 = 10.5F;
      float f8 = f2 + f7;
      float f9 = f3 + f7;
      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.translate(f8, f9);
      float f10 = 1.0F + 0.08F * f4 - 0.14F * f6;
      matrix3x2fStack.scale(f10, f10);

      try {
         if (f5 < 1.0F) {
            float f11 = 8.0F * EasingFunctions.outCubic(f5);
            Draw2D.circleOutline(arg, 0.0F, 0.0F, f7 + f11, 1.0F, rgba(i2, 0.75F * (1.0F - f5)));
         }

         float f14 = this.lightDamp.get();
         int i3 = mix(16777215, 1842982, f14);
         Draw2D.shadow(arg, -f7, -f7 + 2.0F, 21.0F, 21.0F, f7, 10.0F, rgba(0, 0.3F - 0.2F * f14));
         if (gpuTextureView != null && f4 > 0.01F) {
            Draw2D.additive(true);
            Draw2D.sprite(arg, gpuTextureView, 0.0F, 0.0F, 54.6F, rgba(i2, 0.22F * f4));
            Draw2D.additive(false);
         }

         this.scene.frosted(arg, -f7, -f7, 21.0F, 21.0F, f7, f2, f3, this.virtualWidth, this.virtualHeight, rgba(16777215, 1.0F));
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(-f7, -f7);
         Draw2D.round(arg, 0.0F, 0.0F, 21.0F, 21.0F, f7, rgba(mix(790552, 16777215, f14), 0.36F - 0.1F * f4 + 0.26F * f14));
         Draw2D.round(arg, 0.0F, 0.0F, 21.0F, 21.0F, f7, rgba(i2, 0.16F * f4));
         Draw2D.outlineGradientV(
            arg,
            0.0F,
            0.0F,
            21.0F,
            21.0F,
            f7,
            0.7F,
            rgba(mix(i3, i2, f4), (0.32F + 0.4F * f4) * (1.0F - 0.55F * f14)),
            rgba(mix(i3, i2, f4), (0.08F + 0.25F * f4) * (1.0F + 0.5F * f14))
         );
         matrix3x2fStack.popMatrix();

         Icons vhz2 = switch (i) {
            case 0 -> Icons.GLOBE;
            case 1 -> Icons.DISCORD;
            case 2 -> Icons.IMAGE;
            default -> Icons.POWER;
         };
         float f12 = i < 2 ? 11.5F : 10.5F;
         IconRenderer.draw(
            arg, vhz2, i == 0 ? -0.6F : 0.0F, 0.0F, f12, rgba(mix(mix(15331062, 2764342, f14), mix(i2, mix(16777215, 0, f14), 0.25F), f4), 1.0F)
         );
      } finally {
         matrix3x2fStack.popMatrix();
      }

      if (f4 > 0.01F && (i != 2 || !this.panelOpen)) {
         String text = switch (i) {
            case 0 -> "GitHub";
            case 1 -> "Discord";
            case 2 -> Localization.s("Background", "Фон меню");
            default -> Localization.s("Quit", "Выйти");
         };
         FontFace vdn2 = FontRegistry.medium(6.4F);
         float f15 = vdn2.width(text) + 12.0F;
         float f16 = Math.min(this.virtualWidth - 12.0F - f15, f8 - f15 * 0.5F);
         float f13 = 38.0F + (1.0F - f4) * -3.0F;
         Draw2D.pushAlpha(f4);
         Draw2D.round(arg, f16, f13, f15, 13.0F, 6.5F, rgba(790552, 0.78F));
         Draw2D.outline(arg, f16, f13, f15, 13.0F, 6.5F, 0.6F, rgba(16777215, 0.14F));
         vdn2.drawCentered(arg, text, f16 + f15 * 0.5F, vdn2.centerTop(f13 + 6.5F), rgba(16777215, 0.95F));
         Draw2D.popAlpha();
      }
   }

   private void drawVersion(GuiGraphics arg) {
      FontFace vdn2 = FontRegistry.medium(6.2F);
      String text = "Minecraft " + SharedConstants.getCurrentVersion().name();
      vdn2.drawRight(arg, text, this.virtualWidth - 12.0F, vdn2.centerTop(this.virtualHeight - 12.0F), rgba(mix(16777215, 2764342, this.lightDamp.get()), 0.55F));
   }

   private float panelX() {
      return this.virtualWidth - 12.0F - 254.0F;
   }

   private float panelY() {
      return 40.0F;
   }

   private float panelHeight() {
      return Math.min(this.virtualHeight - this.panelY() - 12.0F, 24.0F + this.contentHeight() + 6.0F);
   }

   private float listTopY() {
      return this.panelY() + 24.0F;
   }

   private float listHeight() {
      return this.panelHeight() - 24.0F - 4.0F;
   }

   private static int ceilDiv(int i, int j) {
      return (i + j - 1) / j;
   }

   private float contentHeight() {
      return this.wallpaperListHeight() + 13.0F + 171.0F + 4.0F;
   }

   private float wallpaperListHeight() {
      return 13.0F + ceilDiv(MenuBackground.values().length, 3) * 62.0F + 2.0F;
   }

   private float maxScroll() {
      return Math.max(0.0F, this.contentHeight() - this.listHeight());
   }

   private float thumbX(int i) {
      return this.panelX() + 8.0F + i % 3 * 82.0F;
   }

   private float thumbY(int i) {
      return this.listTopY() + 13.0F + i / 3 * 62.0F - this.scrollPos;
   }

   private boolean overPanel(float f, float g) {
      return this.panelOpenDamp.get() > 0.5F && inside(f, g, this.panelX(), this.panelY(), 254.0F, this.panelHeight());
   }

   private int thumbAt(float f, float g) {
      if (!inside(f, g, this.panelX(), this.listTopY(), 254.0F, this.listHeight())) {
         return -1;
      } else {
         MenuBackground[] kbs2 = MenuBackground.values();

         for (int i = 0; i < kbs2.length; i++) {
            if (inside(f, g, this.thumbX(i), this.thumbY(i), 74.0F, 54.0F)) {
               return i;
            }
         }

         return -1;
      }
   }

   private void drawPanel(GuiGraphics arg, float f, float g) {
      float f2 = this.panelOpenDamp.step(this.panelOpen, this.frameDelta);
      if (!(f2 <= 0.003F)) {
         float f3 = EasingFunctions.outCubic(f2);
         float f4 = this.panelX();
         float f5 = this.panelY();
         float f6 = this.panelHeight();
         float f7 = 11.0F;
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         float f8 = this.iconX(2) + 10.5F;
         matrix3x2fStack.translate(f8, f5);
         matrix3x2fStack.scale(0.9F + 0.1F * f3, 0.9F + 0.1F * f3);
         matrix3x2fStack.translate(-f8, -f5 - (1.0F - f3) * 6.0F);
         Draw2D.pushAlpha(f3);

         try {
            Draw2D.shadow(arg, f4, f5 + 4.0F, 254.0F, f6, f7, 22.0F, rgba(0, 0.45F));
            this.scene.frosted(arg, f4, f5, 254.0F, f6, f7, this.virtualWidth, this.virtualHeight, rgba(16777215, 1.0F));
            Draw2D.round(arg, f4, f5, 254.0F, f6, f7, rgba(724759, 0.55F));
            Draw2D.outlineGradientV(arg, f4, f5, 254.0F, f6, f7, 0.7F, rgba(16777215, 0.3F), rgba(16777215, 0.07F));
            FontFace vdn2 = FontRegistry.semibold(7.6F);
            IconRenderer.draw(arg, Icons.IMAGE, f4 + 15.0F, f5 + 12.5F, 9.0F, rgba(bgAccent(this.background), 1.0F));
            vdn2.draw(
               arg,
               Localization.s("Menu background", "Фон меню"),
               f4 + 24.0F,
               vdn2.centerTop(f5 + 12.5F),
               rgba(16777215, 0.95F)
            );
            this.scrollTarget = Math.max(0.0F, Math.min(this.maxScroll(), this.scrollTarget));
            this.scrollPos = this.scrollPos + (this.scrollTarget - this.scrollPos) * (1.0F - (float)Math.exp(-this.frameDelta * 16.0F));
            float f9 = this.listTopY();
            float f10 = this.listHeight();
            int i = f2 >= 0.99F ? this.thumbAt(f, g) : -1;
            Draw2D.pushScissor(arg, f4, f9, 254.0F, f10);

            try {
               FontFace vdn3 = FontRegistry.medium(6.0F);

               for (int i2 = 0; i2 < 2; i2++) {
                  float f11 = f9 + (i2 == 1 ? this.wallpaperListHeight() : 0.0F) - this.scrollPos;
                  String text = i2 == 0
                     ? Localization.s("Wallpapers", "Обои")
                     : Localization.s("Menu look", "Вид меню");
                  vdn3.drawTracked(arg, text.toUpperCase(), f4 + 10.0F, vdn3.centerTop(f11 + 6.5F), rgba(16777215, 0.5F), 0.8F);
                  float f12 = vdn3.width(text.toUpperCase(), 0.8F);
                  Draw2D.rect(arg, f4 + 16.0F + f12, f11 + 6.5F, 228.0F - f12, 0.5F, rgba(16777215, 0.1F));
               }

               MenuBackground[] kbs2 = MenuBackground.values();

               for (int i3 = 0; i3 < kbs2.length; i3++) {
                  float f16 = this.thumbY(i3);
                  if (!(f16 + 42.0F + 14.0F < f9) && !(f16 > f9 + f10)) {
                     this.drawThumb(arg, kbs2[i3], i3, i == i3);
                  } else {
                     this.thumbHover[i3].set(0.0F);
                  }
               }

               this.drawStyleRows(arg, f, g, f2 >= 0.99F);
            } finally {
               Draw2D.popScissor(arg);
            }

            float f13 = this.maxScroll();
            if (f13 > 0.5F) {
               Draw2D.gradientV(arg, f4 + 1.0F, f9, 252.0F, 8.0F, 0.0F, rgba(724759, 0.55F * EasingFunctions.clamp01(this.scrollPos / 8.0F)), rgba(724759, 0.0F));
               Draw2D.gradientV(
                  arg, f4 + 1.0F, f9 + f10 - 8.0F, 252.0F, 8.0F, 0.0F, rgba(724759, 0.0F), rgba(724759, 0.55F * EasingFunctions.clamp01((f13 - this.scrollPos) / 8.0F))
               );
               float f14 = Math.max(14.0F, f10 * f10 / this.contentHeight());
               float f15 = f9 + (f10 - f14) * (this.scrollPos / f13);
               Draw2D.round(arg, f4 + 254.0F - 4.5F, f15, 2.0F, f14, 1.0F, rgba(16777215, 0.28F));
            }
         } finally {
            Draw2D.popAlpha();
            matrix3x2fStack.popMatrix();
         }
      }
   }

   private void drawThumb(GuiGraphics arg, MenuBackground arg2, int i, boolean bl) {
      float f = this.thumbX(i);
      float f2 = this.thumbY(i);
      float f3 = 7.0F;
      float f4 = 74.0F;
      float f5 = 42.0F;
      float f6 = this.thumbHover[i].step(bl, this.frameDelta);
      boolean flag = arg2 == this.background;
      float f7 = EasingFunctions.clamp01((MenuSceneRenderer.clock() - this.thumbClickAt[i]) / 0.45F);
      float f8 = f7 < 1.0F ? (float)Math.sin(Math.PI * EasingFunctions.clamp01(f7 * 2.4F)) * (1.0F - f7 * 0.5F) : 0.0F;
      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.translate(f + f4 * 0.5F, f2 + f5 * 0.5F);
      matrix3x2fStack.scale(1.0F - 0.06F * f8, 1.0F - 0.06F * f8);
      matrix3x2fStack.translate(-f - f4 * 0.5F, -f2 - f5 * 0.5F);

      try {
         this.drawThumbContent(arg, arg2, f, f2, f4, f5, f3, f6, flag);
      } finally {
         matrix3x2fStack.popMatrix();
      }
   }

   private void drawThumbContent(GuiGraphics arg, MenuBackground arg2, float f, float g, float h, float i, float j, float k, boolean bl) {
      GpuImage uok2 = MenuArtCache.thumb(arg2.key);
      if (uok2 != null) {
         float f2 = (float)uok2.width / uok2.height;
         float f3 = h / i;
         float f4 = f2 > f3 ? (1.0F - f3 / f2) * 0.5F : 0.0F;
         float f5 = f2 > f3 ? 0.0F : (1.0F - f2 / f3) * 0.5F;
         float f6 = 0.04F * k;
         Draw2D.imageRegion(arg, uok2.view, f, g, h, i, j, f4 + f6, f5 + f6, 1.0F - f4 - f6, 1.0F - f5 - f6, rgba(16777215, 1.0F), false);
      } else {
         Draw2D.round(arg, f, g, h, i, j, rgba(16777215, 0.08F));
      }

      Draw2D.round(arg, f, g, h, i, j, rgba(0, 0.18F * (1.0F - k)));
      if (arg2.isVideo()) {
         Draw2D.circle(arg, f + 7.0F, g + i - 7.0F, 4.2F, rgba(0, 0.6F));
         IconRenderer.draw(arg, Icons.PLAY, f + 7.3F, g + i - 7.0F, 5.2F, rgba(16777215, 0.95F));
      }

      int i2 = bgAccent(arg2);
      int i3 = bl ? i2 : 16777215;
      Draw2D.outline(arg, f, g, h, i, j, bl ? 1.2F : 0.7F, rgba(i3, bl ? 0.95F : 0.18F + 0.4F * k));
      FontFace vdn2 = FontRegistry.medium(6.3F);
      String text = arg2.title();
      if (vdn2.width(text) > h - 10.0F) {
         while (text.length() > 1 && vdn2.width(text + "…") > h - 10.0F) {
            text = text.substring(0, text.length() - 1);
         }

         text = text.trim() + "…";
      }

      vdn2.draw(arg, text, f + 2.0F, vdn2.centerTop(g + i + 7.0F), rgba(bl ? mix(16777215, i2, 0.5F) : 16777215, bl ? 1.0F : 0.7F + 0.3F * k));
      Draw2D.circle(arg, f + h - 4.0F, g + i + 7.0F, 2.2F, rgba(i2, bl ? 1.0F : 0.45F));
   }

   private float dialogX() {
      return (this.virtualWidth - 228.0F) * 0.5F;
   }

   private float dialogY() {
      return (this.virtualHeight - 118.0F) * 0.5F;
   }

   private float dialogButtonX(int i) {
      float f = 96.0F;
      return this.dialogX() + 14.0F + i * (f + 8.0F);
   }

   private float dialogButtonY() {
      return this.dialogY() + 118.0F - 34.0F;
   }

   private void drawIasDialog(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h) {
      float f2 = this.dialogOpenDamp.step(this.dialogOpen, this.frameDelta);
      if (!(f2 <= 0.003F)) {
         float f3 = EasingFunctions.outBack(f2);
         int i = this.background.accent;
         Draw2D.rect(arg, 0.0F, 0.0F, this.virtualWidth, this.virtualHeight, rgba(197898, 0.42F * EasingFunctions.clamp01(f2)));
         float f4 = this.dialogX();
         float f5 = this.dialogY();
         float f6 = 14.0F;
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(f4 + 114.0F, f5 + 59.0F);
         float f7 = 0.9F + 0.1F * Math.min(1.05F, f3);
         matrix3x2fStack.scale(f7, f7);
         matrix3x2fStack.translate(-114.0F - f4, -59.0F - f5 + (1.0F - Math.min(1.0F, f3)) * 8.0F);
         Draw2D.pushAlpha(EasingFunctions.clamp01(f2 * 1.4F));

         try {
            Draw2D.shadow(arg, f4, f5 + 6.0F, 228.0F, 118.0F, f6, 26.0F, rgba(0, 0.5F));
            this.scene.frosted(arg, f4, f5, 228.0F, 118.0F, f6, this.virtualWidth, this.virtualHeight, rgba(16777215, 1.0F));
            Draw2D.round(arg, f4, f5, 228.0F, 118.0F, f6, rgba(658966, 0.6F));
            Draw2D.outlineGradientV(arg, f4, f5, 228.0F, 118.0F, f6, 0.7F, rgba(16777215, 0.3F), rgba(16777215, 0.07F));
            if (gpuTextureView != null) {
               Draw2D.additive(true);
               Draw2D.sprite(arg, gpuTextureView, f4 + 30.0F, f5 + 30.0F, 60.0F, rgba(i, 0.25F));
               Draw2D.additive(false);
            }

            float f8 = (float)Math.sin(h * 3.2F) * 1.2F;
            Draw2D.round(arg, f4 + 16.0F, f5 + 16.0F, 28.0F, 28.0F, 9.0F, rgba(i, 0.18F));
            Draw2D.outline(arg, f4 + 16.0F, f5 + 16.0F, 28.0F, 28.0F, 9.0F, 0.7F, rgba(i, 0.5F));
            IconRenderer.draw(arg, Icons.DOWNLOAD, f4 + 30.0F, f5 + 30.0F + f8, 14.0F, rgba(mix(i, 16777215, 0.35F), 1.0F));
            FontFace vdn2 = FontRegistry.semibold(9.6F);
            vdn2.draw(
               arg,
               Localization.s("Download the IAS mod", "Скачайте мод IAS"),
               f4 + 54.0F,
               vdn2.centerTop(f5 + 24.0F),
               rgba(16777215, 0.97F)
            );
            FontFace vdn3 = FontRegistry.medium(6.6F);
            vdn3.draw(
               arg,
               "In-Game Account Switcher · Fabric 1.21.11",
               f4 + 54.0F,
               vdn3.centerTop(f5 + 36.0F),
               rgba(mix(16777215, i, 0.5F), 0.85F)
            );
            FontFace vdn4 = FontRegistry.medium(6.4F);
            vdn4.draw(
               arg,
               Localization.s(
                  "The alt manager works through it. Put the jar",
                  "Альт менеджер работает через него. Положите"
               ),
               f4 + 16.0F,
               vdn4.centerTop(f5 + 56.0F),
               rgba(16777215, 0.62F)
            );
            vdn4.draw(
               arg,
               Localization.s(
                  "into the mods folder and restart the game.",
                  "файл в папку mods и перезапустите игру."
               ),
               f4 + 16.0F,
               vdn4.centerTop(f5 + 66.0F),
               rgba(16777215, 0.62F)
            );

            for (int i2 = 0; i2 < 2; i2++) {
               this.drawDialogButton(arg, i2, f, g, i, f2 >= 0.99F);
            }
         } finally {
            Draw2D.popAlpha();
            matrix3x2fStack.popMatrix();
         }
      }
   }

   private void drawDialogButton(GuiGraphics arg, int i, float f, float g, int j, boolean bl) {
      float f2 = 96.0F;
      float f3 = 20.0F;
      float f4 = this.dialogButtonX(i);
      float f5 = this.dialogButtonY();
      float f6 = this.dialogButtonHover[i].step(bl && inside(f, g, f4, f5, f2, f3), this.frameDelta);
      boolean flag = i == 0;
      Draw2D.round(arg, f4, f5, f2, f3, f3 * 0.5F, flag ? rgba(j, 0.3F + 0.25F * f6) : rgba(16777215, 0.05F + 0.08F * f6));
      Draw2D.outline(
         arg, f4, f5, f2, f3, f3 * 0.5F, 0.7F, rgba(flag ? j : mix(16777215, j, f6), flag ? 0.6F + 0.35F * f6 : 0.15F + 0.35F * f6)
      );
      FontFace vdn2 = FontRegistry.semibold(7.0F);
      String text = flag
         ? Localization.s("Download", "Скачать")
         : Localization.s("Close", "Закрыть");
      float f7 = vdn2.width(text);
      if (flag) {
         IconRenderer.draw(arg, Icons.DOWNLOAD, f4 + (f2 - f7) * 0.5F - 5.0F, f5 + f3 * 0.5F, 8.0F, rgba(16777215, 0.95F));
      }

      vdn2.draw(arg, text, f4 + (f2 - f7) * 0.5F + (flag ? 3.0F : 0.0F), vdn2.centerTop(f5 + f3 * 0.5F), rgba(16777215, 0.95F));
   }

   private void switchBackground(MenuBackground arg) {
      if (arg != this.background) {
         this.prevScene.close();
         this.prevBackgroundKey = this.background.key;
         this.prevParticles = this.particles;
         this.fromWelcome = false;
         this.fadeStart = MenuSceneRenderer.clock();
         this.fadeDuration = 0.9F;
         this.background = arg;
         this.particles = new MenuParticlesRenderer(arg.particles, 7L + arg.ordinal());
         MenuBackground.select(arg);
         MenuSettingsStore.saveLater();
      }
   }

   private static MenuBackground backgroundByKey(String string) {
      MenuBackground kbs2 = MenuBackground.byKey(string);
      return kbs2 != null ? kbs2 : MenuBackground.DEFAULT;
   }

   private static String styleRowLabel(int i) {
      return switch (i) {
         case 0 -> Localization.s(HiddenBrand.get() + " title", "Надпись " + HiddenBrand.get());
         case 1 -> Localization.s("Buttons", "Кнопки");
         case 2 -> Localization.s("Style", "Стиль кнопок");
         case 3 -> Localization.s("Button blur", "Размытие кнопок");
         case 4 -> Localization.s("Rounding", "Скругление");
         case 5 -> Localization.s("Darken", "Затемнение фона");
         case 6 -> Localization.s("Particles", "Частицы");
         case 7 -> Localization.s("Parallax", "Параллакс");
         default -> "";
      };
   }

   private static String[] styleRowModes(int i) {
      return i == 1
         ? new String[]{
            Localization.s("Left", "Слева"),
            Localization.s("Center", "Центр"),
            Localization.s("Right", "Справа")
         }
         : new String[]{
            Localization.s("Glass", "Стекло"),
            Localization.s("Dark", "Тёмные"),
            Localization.s("Light", "Светлые"),
            Localization.s("Outline", "Контур")
         };
   }

   private static NumberSetting styleRowSetting(int i) {
      return i == 3 ? MenuStyleSettings.BLUR : (i == 4 ? MenuStyleSettings.ROUND : MenuStyleSettings.DIM);
   }

   private static boolean styleRowToggled(int i) {
      return switch (i) {
         case 0 -> MenuStyleSettings.TITLE.get();
         case 6 -> MenuStyleSettings.PARTICLES.get();
         default -> MenuStyleSettings.PARALLAX.get();
      };
   }

   private static float styleRowValue(int i) {
      return switch (i) {
         case 1 -> MenuStyleSettings.POSITION.index();
         case 2 -> MenuStyleSettings.BUTTONS.index();
         case 3, 4, 5 -> (float)styleRowSetting(i).getFraction();
         default -> styleRowToggled(i) ? 1.0F : 0.0F;
         case 8 -> 0.0F;
      };
   }

   private float styleRowY(int i) {
      return this.listTopY() + this.wallpaperListHeight() + 13.0F + i * 19.0F - this.scrollPos;
   }

   private float segmentedX() {
      return this.panelX() + 254.0F - 10.0F - 132.0F;
   }

   private float sliderX() {
      return this.segmentedX() + 30.0F;
   }

   private float sliderWidth() {
      return 98.0F;
   }

   private int styleRowAt(float f, float g) {
      if (!inside(f, g, this.panelX(), this.listTopY(), 254.0F, this.listHeight())) {
         return -1;
      } else {
         for (int i = 0; i < 9; i++) {
            if (inside(f, g, this.panelX() + 6.0F, this.styleRowY(i), 242.0F, 19.0F)) {
               return i;
            }
         }

         return -1;
      }
   }

   private void activateStyleRow(int i, float f) {
      switch (i) {
         case 0:
            MenuStyleSettings.TITLE.toggle();
            break;
         case 1:
         case 2:
            if (f < this.segmentedX()) {
               return;
            }

            EnumSetting enumSetting = i == 1 ? MenuStyleSettings.POSITION : MenuStyleSettings.BUTTONS;
            int i2 = enumSetting.getModes().size();
            int i3 = Math.max(0, Math.min(i2 - 1, (int)((f - this.segmentedX()) / (132.0F / i2))));
            enumSetting.set(enumSetting.getModes().get(i3));
            break;
         case 3:
         case 4:
         case 5:
            if (f < this.sliderX() - 6.0F) {
               return;
            }

            this.draggingRow = i;
            this.dragStyleRow(i, f);
            return;
         case 6:
            MenuStyleSettings.PARTICLES.toggle();
            break;
         case 7:
            MenuStyleSettings.PARALLAX.toggle();
            break;
         default:
            this.rowValue[8].set(1.0F);
            MenuStyleSettings.reset();
      }

      MenuSettingsStore.saveLater();
   }

   private void dragStyleRow(int i, float f) {
      styleRowSetting(i).setFromFraction(EasingFunctions.clamp01((f - this.sliderX()) / this.sliderWidth()));
   }

   private static int bgAccent(MenuBackground arg) {
      return arg.light ? 13225945 : arg.accent;
   }

   private void drawStyleRows(GuiGraphics arg, float f, float g, boolean bl) {
      int i = bgAccent(this.background);
      FontFace vdn2 = FontRegistry.medium(6.3F);
      FontFace vdn3 = FontRegistry.medium(5.7F);
      float f2 = this.listTopY();
      float f3 = f2 + this.listHeight();

      for (int i2 = 0; i2 < 9; i2++) {
         float f4 = this.styleRowY(i2);
         float f5 = this.rowValue[i2].step(styleRowValue(i2), this.frameDelta);
         if (!(f4 + 19.0F < f2) && !(f4 > f3)) {
            boolean flag = bl && this.draggingRow < 0 && inside(f, g, this.panelX() + 6.0F, f4, 242.0F, 19.0F);
            float f6 = this.rowHover[i2].step(flag || this.draggingRow == i2, this.frameDelta);
            float f7 = f4 + 9.5F;
            boolean flag2 = i2 == 0 && this.background.logo();
            Draw2D.pushAlpha(flag2 ? 0.4F : 1.0F);

            try {
               this.drawStyleRow(arg, i2, f4, f7, f5, f6, flag, f, g, i, vdn2, vdn3);
            } finally {
               Draw2D.popAlpha();
            }
         } else {
            this.rowHover[i2].set(0.0F);
         }
      }
   }

   private void drawStyleRow(GuiGraphics arg, int i, float f, float g, float h, float j, boolean bl, float k, float l, int m, FontFace arg2, FontFace arg3) {
      if (i < 8) {
         Draw2D.round(arg, this.panelX() + 6.0F, f + 1.0F, 242.0F, 17.0F, 5.0F, rgba(16777215, 0.05F * j));
      }

      if (i < 8) {
         arg2.draw(arg, styleRowLabel(i), this.panelX() + 12.0F, arg2.centerTop(g), rgba(16777215, 0.78F + 0.2F * j));
      }

      switch (i) {
         case 1:
         case 2:
            String[] texts = styleRowModes(i);
            int i3 = texts.length;
            float f9 = 132.0F / i3;
            float f10 = this.segmentedX();
            Draw2D.round(arg, f10, g - 6.5F, 132.0F, 13.0F, 6.5F, rgba(16777215, 0.07F));
            Draw2D.round(arg, f10 + h * f9 + 1.0F, g - 5.5F, f9 - 2.0F, 11.0F, 5.5F, rgba(m, 0.38F));
            Draw2D.outline(arg, f10 + h * f9 + 1.0F, g - 5.5F, f9 - 2.0F, 11.0F, 5.5F, 0.6F, rgba(m, 0.7F));
            int i4 = Math.round(h);

            for (int i2 = 0; i2 < i3; i2++) {
               arg3.drawCentered(arg, texts[i2], f10 + f9 * (i2 + 0.5F), arg3.centerTop(g), rgba(16777215, i2 == i4 ? 1.0F : 0.62F));
            }
            break;
         case 3:
         case 4:
         case 5:
            NumberSetting numberSetting = styleRowSetting(i);
            float f7 = this.sliderX();
            float f8 = this.sliderWidth();
            arg3.drawRight(arg, numberSetting.display(), f7 - 6.0F, arg3.centerTop(g), rgba(16777215, 0.7F));
            Draw2D.round(arg, f7, g - 1.5F, f8, 3.0F, 1.5F, rgba(16777215, 0.14F));
            Draw2D.round(arg, f7, g - 1.5F, Math.max(3.0F, f8 * h), 3.0F, 1.5F, rgba(m, 0.9F));
            Draw2D.circle(arg, f7 + f8 * h, g, 4.0F + 0.8F * j, rgba(16777215, 1.0F));
            Draw2D.circle(arg, f7 + f8 * h, g, 1.8F, rgba(m, 1.0F));
            break;
         case 6:
         case 7:
         default:
            float f5 = 20.0F;
            float f6 = this.panelX() + 254.0F - 10.0F - f5;
            Draw2D.round(arg, f6, g - 5.5F, f5, 11.0F, 5.5F, rgba(mix(3817552, m, h), 0.55F + 0.4F * h));
            Draw2D.circle(arg, f6 + 5.5F + 9.0F * h, g, 4.0F, rgba(16777215, 1.0F));
            break;
         case 8:
            float f2 = 234.0F;
            float f3 = this.panelX() + 10.0F;
            boolean flag = bl && inside(k, l, f3, g - 7.0F, f2, 14.0F);
            Draw2D.round(arg, f3, g - 6.5F, f2, 13.0F, 6.5F, rgba(mix(16777215, m, h), 0.08F + (flag ? 0.1F : 0.0F) + 0.3F * h));
            Draw2D.outline(arg, f3, g - 6.5F, f2, 13.0F, 6.5F, 0.6F, rgba(16777215, flag ? 0.38F : 0.18F));
            String text = Localization.s("Reset", "Сбросить");
            float f4 = arg3.width(text) + 11.0F;
            IconRenderer.draw(arg, Icons.REFRESH, f3 + (f2 - f4) * 0.5F + 3.5F, g, 7.0F, rgba(16777215, 0.85F));
            arg3.draw(arg, text, f3 + (f2 - f4) * 0.5F + 11.0F, arg3.centerTop(g), rgba(16777215, 0.9F));
      }
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      if (arg.button() != 0) {
         return true;
      } else {
         float f = (float)arg.x() / this.fitScale;
         float f2 = (float)arg.y() / this.fitScale;
         if (this.pendingButton < 0 && !(this.quitAt >= 0.0F)) {
            if (this.dialogOpen) {
               float f4 = 96.0F;
               if (inside(f, f2, this.dialogButtonX(0), this.dialogButtonY(), f4, 20.0F)) {
                  openUri(
                     "https://modrinth.com/mod/in-game-account-switcher/versions?g=1.21.11&l=fabric"
                  );
                  this.dialogOpen = false;
               } else if (inside(f, f2, this.dialogButtonX(1), this.dialogButtonY(), f4, 20.0F) || !inside(f, f2, this.dialogX(), this.dialogY(), 228.0F, 118.0F)) {
                  this.dialogOpen = false;
               }

               return true;
            } else {
               if (this.panelOpen) {
                  if (this.overPanel(f, f2)) {
                     int i3 = this.thumbAt(f, f2);
                     if (i3 >= 0) {
                        this.thumbClickAt[i3] = MenuSceneRenderer.clock();
                        this.switchBackground(MenuBackground.values()[i3]);
                     } else {
                        int i4 = this.styleRowAt(f, f2);
                        if (i4 >= 0) {
                           this.activateStyleRow(i4, f);
                        }
                     }

                     return true;
                  }

                  if (!inside(f, f2, this.iconX(2), 12.0F, 21.0F, 21.0F)) {
                     this.panelOpen = false;
                  }
               }

               for (int i = 0; i < 4; i++) {
                  if (inside(f, f2, this.iconX(i), 12.0F, 21.0F, 21.0F)) {
                     this.iconClickAt[i] = MenuSceneRenderer.clock();
                     switch (i) {
                        case 0:
                           openUri(GITHUB);
                           break;
                        case 1:
                           openUri("https://discord.gg/g4fmYmGeR");
                           break;
                        case 2:
                           this.panelOpen = !this.panelOpen;
                           if (this.panelOpen) {
                              float f3 = this.thumbY(this.background.ordinal()) + this.scrollPos - this.listTopY();
                              this.scrollTarget = this.scrollPos = Math.max(0.0F, Math.min(this.maxScroll(), f3 - this.listHeight() * 0.35F));
                           }
                           break;
                        default:
                           this.quitAt = MenuSceneRenderer.clock() + 0.28F;
                     }

                     return true;
                  }
               }

               for (int i2 = 0; i2 < 4; i2++) {
                  if (inside(f, f2, this.currentTitleX(), this.buttonY(i2), 138.0F, 25.0F)) {
                     this.pressedButton = i2;
                     this.pressedAt = MenuSceneRenderer.clock();
                     this.pressOffsetX = f - this.currentTitleX();
                     if (i2 == 2 && !IasModDetector.available()) {
                        this.dialogOpen = true;
                     } else {
                        this.pendingButton = i2;
                     }

                     return true;
                  }
               }

               return true;
            }
         } else {
            return true;
         }
      }
   }

   public boolean mouseDragged(MouseButtonEvent arg, double d, double e) {
      if (this.draggingRow >= 0) {
         this.dragStyleRow(this.draggingRow, (float)arg.x() / this.fitScale);
         return true;
      } else {
         return super.mouseDragged(arg, d, e);
      }
   }

   public boolean mouseReleased(MouseButtonEvent arg) {
      if (this.draggingRow >= 0) {
         this.draggingRow = -1;
         MenuSettingsStore.saveLater();
         return true;
      } else {
         return super.mouseReleased(arg);
      }
   }

   public boolean mouseScrolled(double d, double e, double f, double g) {
      if (this.panelOpen && this.overPanel((float)d / this.fitScale, (float)e / this.fitScale)) {
         this.scrollTarget = Math.max(0.0F, Math.min(this.maxScroll(), this.scrollTarget - (float)g * 28.0F));
      }

      return true;
   }

   private void openScreenFor(int i) {
      Minecraft client = this.minecraft;
      switch (i) {
         case 0:
            client.setScreen(new SelectWorldScreen(this));
            break;
         case 1:
            client.setScreen((Screen)(client.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
            break;
         case 2:
            if (IasModDetector.available()) {
               client.setScreen(new AltManagerScreen(this));
            } else {
               this.dialogOpen = true;
            }
            break;
         default:
            client.setScreen(new OptionsScreen(this, client.options));
      }
   }

   private static void openUri(String string) {
      try {
         Util.getPlatform().openUri(URI.create(string));
      } catch (Exception exception) {
         JLog.out.println("can't open " + string + ": " + exception);
      }
   }

   public boolean keyPressed(KeyEvent arg) {
      if (arg.key() == 256) {
         if (this.dialogOpen) {
            this.dialogOpen = false;
         } else if (this.panelOpen) {
            this.panelOpen = false;
         }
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
      this.reopening = true;
      this.panelOpen = false;
      this.draggingRow = -1;
      this.panelOpenDamp.set(0.0F);
      this.dialogOpen = false;
      this.dialogOpenDamp.set(0.0F);
      this.pendingButton = -1;
      this.scene.close();
      this.prevScene.close();
      this.wordmark.close();
      FontFace.setRenderScale(1.0F);
   }

   private static boolean inside(float f, float g, float h, float i, float j, float k) {
      return f >= h && g >= i && f < h + j && g < i + k;
   }

   private static int mix(int i, int j, float f) {
      return WordmarkRenderer.mix(i, j, f);
   }

   private static int rgba(int i, float f) {
      return WordmarkRenderer.rgba(i, f);
   }
}
