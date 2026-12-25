package jldlc.splash;

import jldlc.internal.JLog;
import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.gui.screens.MainMenuScreen;
import jldlc.gui.screens.WelcomeScreen;
import jldlc.internal.BackdropArt;
import jldlc.internal.MenuArtCache;
import jldlc.internal.BackdropLook;
import jldlc.internal.MenuSceneRenderer;
import jldlc.internal.MenuFitScale;
import jldlc.internal.MenuBackground;
import jldlc.internal.WordmarkRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.GpuImage;
import jldlc.internal.LogoTextureCache;
import jldlc.internal.Draw2D;
import jldlc.internal.EasingFunctions;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.HiddenBrand;
import jldlc.internal.Localization;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.joml.Matrix3x2fStack;

public final class JldlcSplash extends LoadingOverlay {
   private static final float EM = 36.0F;
   private static final float INTRO_IN = 0.3F;
   private static final float MARK_OUT = 0.45F;
   private static final float WELCOME_AT = 0.3F;
   private static final float LETTERS_AT = 0.55F;
   private static final float LETTER_STEP = 0.06F;
   private static final float LETTER_TIME = 0.8F;
   private static final float WELCOME_HOLD = 3.2F;
   private static final float INTRO_OUT = 1.1F;
   private static final float RELOAD_IN = 0.35F;
   private static final float RELOAD_MIN = 1.1F;
   private static final float RELOAD_OUT = 0.55F;
   private static final float DONE_TIME = 0.45F;
   private static final float LOGO_SIZE = 0.62F;
   private static final float LOGO_Y = 0.42F;
   private static Wordmark mark;
   private static final List<Wordmark> RETIRED = new ArrayList<>();
   private static final List<Long> RETIRED_AT = new ArrayList<>();
   private static MenuSceneRenderer scene;
   private final Minecraft mc;
   private final ReloadInstance reload;
   private final Consumer<Optional<Throwable>> handler;
   private final boolean reloading;
   private final float minShow;
   private final BackdropLook look = new BackdropLook();
   private boolean injected;
   private final boolean fadeIn;
   private final long bornNanos = System.nanoTime();
   private long lastNanos;
   private float anim;
   private float progress;
   private float completedAt = -1.0F;
   private float doneAt = -1.0F;
   private float welcomeAt = -1.0F;
   private float outroAt = -1.0F;
   private float parX;
   private float parY;
   private float vh = 270.0F;
   private boolean broken;
   private boolean finished;
   private Intro intro;
   private boolean introFailed;
   private boolean handedOver;
   private boolean returning;

   JldlcSplash(Minecraft mc, ReloadInstance reload, Consumer<Optional<Throwable>> handler, boolean reloading, boolean injected) {
      super(mc, reload, handler, reloading);
      this.mc = mc;
      this.reload = reload;
      this.handler = handler;
      this.reloading = reloading;
      this.injected = injected;
      this.fadeIn = injected;
      this.returning = Localization.chosen();
      float hold = 0.0F;

      try {
         hold = Float.parseFloat(System.getProperty("jldlc.splash.hold", "0"));
      } catch (NumberFormatException numberFormatException) {
      }

      this.minShow = hold;
      MenuArtCache.preload(MenuBackground.selected().key);
      if (injected) {
         Intro.preload();
      }
   }

   void markInjected() {
      if (!this.injected) {
         this.injected = true;
         this.welcomeAt = -1.0F;
         this.outroAt = -1.0F;
         Intro.preload();
      }
   }

   public void tick() {
      if (!(this.completedAt >= 0.0F) && this.reload.isDone()) {
         if (!this.reloading || !(this.anim < 0.6F)) {
            try {
               this.reload.checkExceptions();
               this.handler.accept(Optional.empty());
            } catch (Throwable throwable) {
               this.handler.accept(Optional.of(throwable));
            }

            this.completedAt = this.anim;
            this.returning = Localization.chosen();
            if (this.mc.screen != null) {
               this.mc.screen.init(this.mc.getWindow().getGuiScaledWidth(), this.mc.getWindow().getGuiScaledHeight());
            }
         }
      }
   }

   public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      ClientLoad.frame();
      long now = System.nanoTime();
      float dt = this.lastNanos == 0L ? 0.0F : Math.min(0.033333335F, (float)(now - this.lastNanos) / 1.0E9F);
      this.lastNanos = now;
      this.anim += dt;
      float age = this.anim;
      float target = this.completedAt >= 0.0F ? 1.0F : Math.max(this.progress, this.reload.getActualProgress());
      this.progress = this.progress + (target - this.progress) * (1.0F - (float)Math.exp(-dt * 6.0F));
      if (this.completedAt >= 0.0F && this.doneAt < 0.0F && age >= 0.35F) {
         this.doneAt = age;
      }

      if (!this.injected || this.introFailed || !this.introFrame(ctx, mouseX, mouseY, delta, dt, now)) {
         if (this.injected && !this.returning) {
            if (this.doneAt >= 0.0F && this.welcomeAt < 0.0F && age >= this.doneAt + 0.45F + 0.1F) {
               this.welcomeAt = age;
            }

            if (this.welcomeAt >= 0.0F && this.outroAt < 0.0F && age >= Math.max(this.minShow, this.welcomeAt + 3.2F)) {
               this.outroAt = age;
            }
         } else {
            float min = Math.max(this.minShow, 1.1F);
            if (this.doneAt >= 0.0F && this.outroAt < 0.0F && age >= Math.max(min, this.doneAt + 0.45F + 0.15F)) {
               this.outroAt = age;
            }
         }

         float outTime = this.injected && !this.returning ? 1.1F : 0.55F;
         float out = this.outroAt >= 0.0F ? EasingFunctions.clamp01((age - this.outroAt) / outTime) : 0.0F;
         float alpha;
         if (this.injected && !this.returning) {
            float real = (float)(now - this.bornNanos) / 1.0E9F;
            alpha = this.fadeIn ? EasingFunctions.inOutCubic(EasingFunctions.clamp01(real / 0.3F)) : 1.0F;
         } else {
            float in = this.reloading ? EasingFunctions.inOutCubic(age / 0.35F) : 1.0F;
            alpha = in * (1.0F - EasingFunctions.inOutCubic(out));
         }

         if (alpha < 0.999F && this.mc.screen != null) {
            Screen screen = this.mc.screen;
            GuiGraphics drawContext = ctx;
            int i = mouseX;
            int i2 = mouseY;
            float f = delta;

            try {
               screen.renderWithTooltipAndSubtitles(drawContext, i, i2, f);
            } catch (Throwable throwable2) {
            }

            this.mc.gui.renderDeferredSubtitles();
         }

         ctx.nextStratum();
         if (!this.broken) {
            try {
               this.scene(ctx, mouseX, mouseY, age, dt, alpha, out);
            } catch (Throwable throwable) {
               this.broken = true;
               JLog.out.println("splash render failed, plain fallback: " + throwable);
               throwable.printStackTrace();
            }
         }

         if (this.broken) {
            this.plain(ctx, alpha);
         }

         if (out >= 1.0F && !this.finished) {
            this.finished = true;
            if (this.injected && !this.returning) {
               Screen back = this.mc.level != null ? this.mc.screen : null;
               this.mc.setScreen(new WelcomeScreen(back));
            }

            this.mc.setOverlay(null);
         }
      }
   }

   private boolean introFrame(GuiGraphics ctx, int mouseX, int mouseY, float delta, float dt, long now) {
      if (this.intro == null) {
         this.intro = Intro.create();
         if (this.intro == null) {
            if (Intro.unavailable()) {
               this.introFailed = true;
               return false;
            }

            if (this.mc.screen != null) {
               Screen screen = this.mc.screen;
               GuiGraphics drawContext = ctx;
               int i = mouseX;
               int i2 = mouseY;
               float f = delta;

               try {
                  screen.renderWithTooltipAndSubtitles(drawContext, i, i2, f);
               } catch (Throwable throwable) {
               }
            }

            return true;
         }
      }

      this.intro.loading(this.completedAt >= 0.0F ? 1.0F : this.progress);
      this.intro.step(dt, this.completedAt >= 0.0F);
      if (this.intro.dissolving() && !this.handedOver) {
         this.handedOver = true;
         this.handOver();
      }

      float fade = this.fadeIn ? EasingFunctions.inOutCubic(EasingFunctions.clamp01((float)(now - this.bornNanos) / 1.0E9F / 0.3F)) : 1.0F;
      if (fade * this.intro.layer() < 0.999F && this.mc.screen != null) {
         Screen screen2 = this.mc.screen;
         GuiGraphics drawContext2 = ctx;
         int i3 = mouseX;
         int i4 = mouseY;
         float f2 = delta;

         try {
            screen2.renderWithTooltipAndSubtitles(drawContext2, i3, i4, f2);
         } catch (Throwable throwable2) {
         }

         this.mc.gui.renderDeferredSubtitles();
      }

      ctx.nextStratum();
      Draw2D.beginFrame();
      FrameClock.observe(ctx);
      collect();
      int width = ctx.guiWidth();
      int height = ctx.guiHeight();
      if (!this.intro.render(ctx, width, height, fade)) {
         this.intro.close();
         this.intro = null;
         this.introFailed = true;
         if (this.handedOver && !this.finished) {
            this.finished = true;
            this.mc.setOverlay(null);
            return true;
         } else {
            return false;
         }
      } else {
         float wait = this.intro.waiting();
         if (wait > 0.01F) {
            this.introCaption(ctx, width, height, wait);
         }

         if (this.intro.finished() && !this.finished) {
            this.finished = true;
            this.intro.close();
            this.mc.setOverlay(null);
         }

         return true;
      }
   }

   private void handOver() {
      this.returning = Localization.chosen();
      if (!this.returning) {
         Screen back = this.mc.level != null ? this.mc.screen : null;
         this.mc.setScreen(new WelcomeScreen(back));
      } else if (this.mc.screen instanceof TitleScreen && Splash.MENU) {
         this.mc.setScreen(new MainMenuScreen());
      }
   }

   private void introCaption(GuiGraphics ctx, int width, int height, float alpha) {
      String stage = ClientLoad.stage();
      if (!stage.isEmpty()) {
         float s = MenuFitScale.scale(width, height);
         float y = (float)(this.intro.captionY() / Math.max(1.0, (double)this.mc.getWindow().getGuiScale())) / s;
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.scale(s, s);
         FontFace.setRenderScaleStepped(s);

         try {
            FontFace font = FontRegistry.medium(5.2F);
            float tracking = 1.7F;
            String head = stage.toUpperCase(Locale.ROOT);
            String tail = Math.round(EasingFunctions.clamp01(this.progress) * 100.0F) + "%";
            String sep = "   ·   ";
            float known = this.intro.known();
            float hw = font.width(head, tracking);
            float tw = font.width(sep + tail, tracking) * known;
            float x = width / s * 0.5F - (hw + tw) * 0.5F;
            float top = font.centerTop(y);
            font.drawTracked(ctx, head, x, top, rgba(16777215, 0.42F * alpha), tracking);
            if (known > 0.01F) {
               font.drawTracked(ctx, sep + tail, x + hw, top, rgba(16777215, 0.42F * alpha * known), tracking);
            }
         } finally {
            m.popMatrix();
            FontFace.setRenderScale(1.0F);
         }
      }
   }

   private void scene(GuiGraphics ctx, int mouseX, int mouseY, float age, float dt, float alpha, float out) {
      Draw2D.beginFrame();
      FrameClock.observe(ctx);
      collect();
      int width = ctx.guiWidth();
      int height = ctx.guiHeight();
      if (width > 0 && height > 0 && !(alpha <= 0.002F)) {
         float s = MenuFitScale.scale(width, height);
         float vw = width / s;
         this.vh = height / s;
         float k = 1.0F - (float)Math.exp(-dt * 2.5F);
         if (mouseX >= 0 && mouseY >= 0 && mouseX <= width && mouseY <= height) {
            this.parX = this.parX + ((float)mouseX / width - 0.5F - this.parX) * k;
            this.parY = this.parY + ((float)mouseY / height - 0.5F - this.parY) * k;
         }

         float LootItemCatalog = s * Math.max(1.0F, (float)this.mc.getWindow().getGuiScale());
         GpuTextureView glow = GlowSpriteCache.view();
         if (scene == null) {
            scene = new MenuSceneRenderer();
         }

         Draw2D.pushAlpha(alpha);
         Matrix3x2fStack m = ctx.pose();

         try {
            this.background(ctx, width, height, age, out);
            m.pushMatrix();
            m.scale(s, s);
            FontFace.setRenderScaleStepped(s);

            try {
               if (this.injected && !this.returning) {
                  this.intro(ctx, glow, vw, age, LootItemCatalog, out);
               } else {
                  this.reloadMark(ctx, glow, vw, age, 0.0F);
               }
            } finally {
               m.popMatrix();
               FontFace.setRenderScale(1.0F);
            }
         } finally {
            Draw2D.popAlpha();
            Draw2D.additive(false);
         }
      }
   }

   private void background(GuiGraphics ctx, int width, int height, float age, float out) {
      Draw2D.rect(ctx, 0.0F, 0.0F, width, height, -16250094);
      MenuBackground season = MenuBackground.selected();
      BackdropArt art = MenuArtCache.get(season.key);
      if (art != null) {
         float w = this.injected && !this.returning && this.welcomeAt >= 0.0F ? EasingFunctions.inOutCubic(EasingFunctions.clamp01((age - this.welcomeAt) / 1.6F)) : 0.0F;
         float o = this.injected && !this.returning ? EasingFunctions.inOutCubic(out) : 0.0F;
         this.look.time = MenuSceneRenderer.clock();
         this.look.zoom = 1.06F;
         this.look.panX = -this.parX * 0.01F * (1.0F - o);
         this.look.panY = -this.parY * 0.008F * (1.0F - o);
         this.look.blur = lerp(lerp(0.6F, 0.3F, w), 1.0F, o);
         this.look.dim = lerp(lerp(0.32F, 0.24F, w), 0.22F, o);
         if (art.logo()) {
            float rise = this.injected && !this.returning && this.welcomeAt >= 0.0F ? EasingFunctions.inOutCubic(EasingFunctions.clamp01((age - this.welcomeAt) / 0.8F)) : 0.0F;
            float size = lerp(lerp(0.62F, 0.5F, rise), 0.92F, o);
            float fy = lerp(lerp(0.42F, 0.33F, rise), 0.5F, o);
            float aspect = (float)width / height;
            this.look.logoF(0.5F - this.parX * 0.008F * (1.0F - o), fy - this.parY * 0.006F * (1.0F - o), size, aspect);
            this.look.blur = o;
            this.look.dim = lerp(0.0F, 0.22F, o);
         }

         this.look.tint = season.tint;
         this.look.tintAmount = 0.3F;
         this.look.fall = null;
         this.look.pool = null;
         scene.draw(ctx, art, this.look, width, height, 1.0F, false);
      }
   }

   private void intro(GuiGraphics ctx, GpuTextureView glow, float vw, float age, float LootItemCatalog, float out) {
      float leave = this.welcomeAt >= 0.0F ? EasingFunctions.clamp01((age - this.welcomeAt) / 0.45F) : 0.0F;
      if (leave < 1.0F) {
         this.reloadMark(ctx, glow, vw, age, leave);
      }

      if (!(this.welcomeAt < 0.0F)) {
         float t = age - this.welcomeAt;
         MenuBackground season = MenuBackground.selected();
         int accent = season.accent;
         int face = season.light ? 1842982 : 16777215;
         float o = EasingFunctions.inOutCubic(out);
         float settle = EasingFunctions.outCubic(EasingFunctions.clamp01(t / 1.1F));
         float base = season.logo() ? 0.555F : 0.44F;
         float cy = this.vh * base - this.parY * 3.0F - o * 10.0F - (1.0F - settle) * 12.0F;
         float cx = vw * 0.5F - this.parX * 4.0F;
         Draw2D.pushAlpha(1.0F - EasingFunctions.clamp01(out * 1.4F));

         try {
            Draw2D.shadow(ctx, cx - 134.0F, cy - 32.0F, 268.0F, 72.0F, 32.0F, 54.0F, rgba(season.light ? 16777215 : 132363, 0.34F * EasingFunctions.clamp01(t / 0.6F)));
            welcome(ctx, cx, cy - 27.0F, t, accent, face);
            Wordmark wm = wordmark(LootItemCatalog);
            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(cx, cy);
            float sc = (1.0F + 0.05F * o) * (1.0F + 0.03F * (1.0F - settle));
            m.scale(sc, sc);

            try {
               this.letters(ctx, wm, glow, t, accent, face);
            } finally {
               m.popMatrix();
            }
         } finally {
            Draw2D.popAlpha();
         }
      }
   }

   private static void welcome(GuiGraphics ctx, float cx, float y, float age, int accent, int face) {
      float p = EasingFunctions.clamp01((age - 0.3F) / 0.8F);
      if (!(p <= 0.0F)) {
         float e = EasingFunctions.outCubic(p);
         FontFace f = FontRegistry.medium(8.6F);
         String text = Localization.chosen() && !Localization.ru() ? "WELCOME TO" : "ДОБРО ПОЖАЛОВАТЬ В";
         float tracking = 2.4F + 5.0F * (1.0F - e);
         float w = f.width(text, tracking);
         int ink = face == 16777215 ? 15135487 : face;
         f.drawTracked(ctx, text, cx - w * 0.5F, f.centerTop(y + (1.0F - e) * 10.0F), rgba(ink, 0.9F * e), tracking);
         float len = 26.0F * EasingFunctions.outCubic(EasingFunctions.clamp01((age - 0.3F - 0.25F) / 0.9F));
         if (len > 0.5F) {
            float gap = 8.0F;
            int c = WordmarkRenderer.mix(accent, face, 0.35F);
            Draw2D.gradientH(ctx, cx - w * 0.5F - gap - len, y - 0.35F, len, 0.7F, 0.35F, rgba(c, 0.0F), rgba(c, 0.8F * e));
            Draw2D.gradientH(ctx, cx + w * 0.5F + gap, y - 0.35F, len, 0.7F, 0.35F, rgba(c, 0.8F * e), rgba(c, 0.0F));
         }
      }
   }

   private void letters(GuiGraphics ctx, Wordmark wm, GpuTextureView glow, float age, int accent, int face) {
      float ox = -wm.width * 0.5F;
      float base = wm.cap * 0.5F;
      float settled = 0.55F + wm.glyphs.length * 0.06F + 0.8F;

      for (int pass = 0; pass < 5; pass++) {
         if (pass == 1 || pass == 4) {
            Draw2D.additive(true);
         }

         for (int i = 0; i < wm.glyphs.length; i++) {
            Wordmark.Glyph g = wm.glyphs[i];
            float p = EasingFunctions.clamp01((age - 0.55F - i * 0.06F) / 0.8F);
            if (!(p <= 0.0F)) {
               float a = smooth(0.0F, 0.4F, p);
               float sharp = smooth(0.2F, 0.85F, p);
               float sx = 0.0F;
               float sy = 0.0F;
               GpuImage tex;
               int tint;
               switch (pass) {
                  case 0:
                     tex = g.soft();
                     tint = rgba(66314, 0.55F * a);
                     sx = 0.5F;
                     sy = 1.8F;
                     break;
                  case 1:
                     tex = g.soft();
                     tint = rgba(accent, (0.22F + 0.07F * (float)Math.sin(age * 1.7F + i * 0.45F)) * a);
                     break;
                  case 2:
                     tex = g.soft();
                     tint = rgba(face, 0.95F * a * (1.0F - sharp));
                     break;
                  case 3:
                     tex = g.sharp();
                     tint = rgba(face, a * sharp);
                     break;
                  default:
                     tex = g.sharp();
                     tint = rgba(16777215, shimmer(wm, g, age, settled) * sharp);
               }

               if (tint >>> 24 != 0) {
                  Matrix3x2fStack m = ctx.pose();
                  m.pushMatrix();
                  float dy = -(1.0F - EasingFunctions.outBack(p)) * 36.0F * 0.6F;
                  m.translate(ox + g.cx(), base + g.cy() + dy);
                  m.rotate((1.0F - EasingFunctions.outCubic(p)) * (i % 2 == 0 ? -0.22F : 0.17F));
                  float sc = 1.0F + 0.22F * (1.0F - EasingFunctions.outCubic(p));
                  m.scale(sc, sc);
                  Draw2D.image(ctx, tex.view, g.x() - g.cx() + sx, g.y() - g.cy() + sy, g.w(), g.h(), 0.0F, tint);
                  if (pass == 3 && i == wm.dotGlyph) {
                     dot(ctx, wm, g, glow, age, p, accent);
                  }

                  m.popMatrix();
               }
            }
         }

         Draw2D.additive(false);
      }
   }

   private static void dot(GuiGraphics ctx, Wordmark wm, Wordmark.Glyph g, GpuTextureView glow, float age, float p, int accent) {
      float pop = EasingFunctions.outBack(EasingFunctions.clamp01((p - 0.45F) / 0.55F));
      if (!(pop <= 0.001F)) {
         float x = wm.dotX - g.cx();
         float y = wm.dotY - g.cy();
         float r = wm.dotR * 0.62F * pop;
         if (glow != null) {
            Draw2D.additive(true);
            float twinkle = 0.6F + 0.2F * (float)Math.sin(age * 2.3F);
            Draw2D.sprite(ctx, glow, x, y, r * 8.0F, rgba(accent, twinkle));
            Draw2D.additive(false);
         }

         Draw2D.circle(ctx, x, y, r, rgba(16777215, 1.0F));
      }
   }

   private static float shimmer(Wordmark wm, Wordmark.Glyph g, float age, float settled) {
      float since = age - settled;
      if (since <= 0.0F) {
         return 0.0F;
      } else {
         float sweep = since % 3.8F / 1.3F;
         if (sweep > 1.0F) {
            return 0.0F;
         } else {
            float d = (g.cx() / wm.width - (-0.25F + 1.5F * sweep)) / 0.11F;
            return 0.6F * (float)Math.exp(-d * d);
         }
      }
   }

   private void reloadMark(GuiGraphics ctx, GpuTextureView glow, float vw, float age, float leave) {
      int accent = MenuBackground.selected().accent;
      float p = EasingFunctions.outBack(EasingFunctions.clamp01(age / 0.55F));
      float breathe = 1.0F + 0.025F * (float)Math.sin(age * 2.2F);
      float gone = EasingFunctions.inCubic(leave);
      float size = 74.0F * (0.85F + 0.15F * p) * breathe * (1.0F + 0.12F * EasingFunctions.outCubic(leave));
      float cx = vw * 0.5F - this.parX * 3.0F;
      float cy = this.vh * 0.44F - this.parY * 2.0F;
      Draw2D.pushAlpha(1.0F - gone);

      try {
         if (!MenuBackground.selected().logo() || MenuArtCache.get(MenuBackground.selected().key) == null) {
            if (glow != null) {
               Draw2D.additive(true);
               Draw2D.sprite(ctx, glow, cx, cy, size * 3.2F, rgba(accent, 0.28F));
               Draw2D.sprite(ctx, glow, cx, cy, size * 1.6F, rgba(16777215, 0.18F));
               Draw2D.additive(false);
            }

            Draw2D.shadow(ctx, cx - size * 0.38F, cy - size * 0.45F + 4.0F, size * 0.76F, size * 0.9F, size * 0.2F, 26.0F, rgba(0, 0.45F));
            LogoTextureCache.draw(ctx, cx - size * 0.5F, cy - size * 0.5F, size, rgba(16777215, EasingFunctions.clamp01(age / 0.3F)));
            this.bar(ctx, glow, vw * 0.5F, cy + 37.0F * (0.85F + 0.15F * p) + 26.0F, age, accent);
            return;
         }

         this.bar(ctx, glow, vw * 0.5F, this.vh * 0.55485F + 22.0F, age, accent);
      } finally {
         Draw2D.popAlpha();
      }
   }

   private void bar(GuiGraphics ctx, GpuTextureView glow, float cx, float y, float age, int accent) {
      float p = EasingFunctions.clamp01((age - 0.1F) / 0.5F);
      if (!(p <= 0.0F)) {
         float e = EasingFunctions.outCubic(p);
         float done = this.doneAt >= 0.0F ? EasingFunctions.clamp01((age - this.doneAt) / 0.45F) : 0.0F;
         float w = 150.0F * (0.8F + 0.2F * e);
         float h = 3.0F;
         float x = cx - w * 0.5F;
         float by = y + (1.0F - e) * 5.0F;
         float r = h * 0.5F;
         float fill = Math.max(h, w * EasingFunctions.clamp01(this.progress));
         float flare = done > 0.0F ? (float)Math.sin(Math.PI * done) : 0.0F;
         int light = WordmarkRenderer.mix(accent, 16777215, 0.55F);
         Draw2D.pushAlpha(e);

         try {
            Draw2D.shadow(ctx, x, by + 1.0F, w, h, r, 8.0F, rgba(0, 0.35F));
            Draw2D.round(ctx, x, by, w, h, r, rgba(329484, 0.5F));
            Draw2D.round(ctx, x, by, w, h, r, rgba(16777215, 0.1F));
            if (glow != null) {
               Draw2D.additive(true);
               Draw2D.image(ctx, glow, x - 6.0F, by - 7.0F, fill + 12.0F, h + 14.0F, 0.0F, rgba(accent, 0.16F + 0.2F * flare));
               Draw2D.sprite(ctx, glow, x + fill - 1.0F, by + r, 26.0F + 18.0F * flare, rgba(light, 0.5F + 0.3F * flare));
               Draw2D.additive(false);
            }

            Draw2D.gradientH(ctx, x, by, fill, h, r, rgba(accent, 0.9F), rgba(light, 1.0F));
            float sweep = (float)(System.nanoTime() - this.bornNanos) / 1.0E9F % 1.7F / 1.7F;
            float band = 26.0F;
            float sx = x - band + (fill + band) * EasingFunctions.inOutCubic(sweep);
            float s0 = Math.max(x, sx);
            float s1 = Math.min(x + fill, sx + band);
            if (s1 - s0 > 0.5F) {
               Draw2D.additive(true);
               float mid = sx + band * 0.5F;
               if (mid > s0) {
                  Draw2D.gradientH(ctx, s0, by, Math.min(mid, s1) - s0, h, 0.0F, rgba(16777215, 0.0F), rgba(16777215, 0.45F));
               }

               if (s1 > mid) {
                  Draw2D.gradientH(ctx, Math.max(mid, s0), by, s1 - Math.max(mid, s0), h, 0.0F, rgba(16777215, 0.45F), rgba(16777215, 0.0F));
               }

               Draw2D.additive(false);
            }

            if (flare > 0.0F) {
               Draw2D.round(ctx, x, by, fill, h, r, rgba(16777215, 0.45F * flare));
            }

            Draw2D.circle(ctx, x + fill - r, by + r, r * 1.05F, rgba(16777215, 0.95F));
         } finally {
            Draw2D.popAlpha();
         }

         if (this.reload instanceof ClientLoad) {
            int ink = MenuBackground.selected().light && MenuBackground.selected().logo() ? 1842982 : 16777215;
            this.caption(ctx, cx, by + h + 13.0F, age, e * (1.0F - done), ink);
         }
      }
   }

   private void caption(GuiGraphics ctx, float cx, float y, float age, float alpha, int ink) {
      if (!(alpha <= 0.01F)) {
         boolean ru = !Localization.chosen() || Localization.ru();
         FontFace title = FontRegistry.semibold(8.4F);
         FontFace sub = FontRegistry.regular(6.2F);
         FontFace small = FontRegistry.medium(5.4F);
         int dots = (int)((System.nanoTime() - this.bornNanos) / 380000000L % 4L);
         String head = ru ? "Загружаем JldlcClient" : "Loading JldlcClient";
         float hw = title.width(head);
         float dw = title.width("...");
         float hx = cx - (hw + dw) * 0.5F;
         float rise = (1.0F - EasingFunctions.outCubic(EasingFunctions.clamp01((age - 0.2F) / 0.6F))) * 6.0F;
         float end = title.draw(ctx, head, hx, title.centerTop(y + rise), rgba(ink, 0.95F * alpha));
         if (dots > 0) {
            title.draw(ctx, ".".repeat(dots), end, title.centerTop(y + rise), rgba(ink, 0.95F * alpha));
         }

         String wait = ru ? "Пожалуйста, подождите" : "Please wait";
         sub.drawCentered(ctx, wait, cx, sub.centerTop(y + 11.0F + rise), rgba(ink, 0.6F * alpha));
         String stage = ClientLoad.stage();
         if (!stage.isEmpty()) {
            String line = stage + "  ·  " + Math.round(ClientLoad.fraction() * 100.0F) + "%";
            small.drawCentered(ctx, line, cx, small.centerTop(y + 21.0F + rise), rgba(ink, 0.38F * alpha));
         }
      }
   }

   private void plain(GuiGraphics ctx, float alpha) {
      int a = Math.round(alpha * 255.0F);
      if (a >= 4) {
         int width = ctx.guiWidth();
         int height = ctx.guiHeight();
         ctx.fill(0, 0, width, height, a << 24 | 660002);
         ctx.drawCenteredString(this.mc.font, HiddenBrand.get(), width / 2, height / 2 - 10, a << 24 | 16777215);
         int bar = 120;
         ctx.fill(width / 2 - bar / 2, height / 2 + 6, width / 2 + bar / 2, height / 2 + 8, a / 5 << 24 | 16777215);
         ctx.fill(
            width / 2 - bar / 2, height / 2 + 6, width / 2 - bar / 2 + Math.round(bar * EasingFunctions.clamp01(this.progress)), height / 2 + 8, a << 24 | 9423871
         );
      }
   }

   private static Wordmark wordmark(float LootItemCatalog) {
      int px = Math.max(12, Math.round(36.0F * LootItemCatalog));
      if (mark != null && mark.px == px) {
         return mark;
      } else {
         if (mark != null) {
            RETIRED.add(mark);
            RETIRED_AT.add(FrameClock.frame());
         }

         mark = Wordmark.build(36.0F, LootItemCatalog);
         return mark;
      }
   }

   private static void collect() {
      Intro.collect();
      long now = FrameClock.frame();

      for (int i = RETIRED.size() - 1; i >= 0; i--) {
         if (now - RETIRED_AT.get(i) > 2L) {
            RETIRED.remove(i).close();
            RETIRED_AT.remove(i);
         }
      }
   }

   static void release() {
      if (mark != null) {
         RETIRED.add(mark);
         RETIRED_AT.add(FrameClock.frame());
         mark = null;
      }

      if (scene != null) {
         scene.close();
         scene = null;
      }
   }

   static void collectReleased() {
      collect();
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static float smooth(float e0, float e1, float x) {
      float t = EasingFunctions.clamp01((x - e0) / (e1 - e0));
      return t * t * (3.0F - 2.0F * t);
   }

   private static int rgba(int rgb, float a) {
      int al = Math.max(0, Math.min(255, Math.round(a * 255.0F)));
      return al << 24 | rgb & 16777215;
   }
}
