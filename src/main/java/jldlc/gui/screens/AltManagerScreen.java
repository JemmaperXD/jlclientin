package jldlc.gui.screens;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.internal.AltRowState;
import jldlc.internal.Lifecycle;
import jldlc.internal.MenuParticlesRenderer;
import jldlc.internal.AccountEntry;
import jldlc.internal.AltLoginListener;
import jldlc.internal.IasAccountBridge;
import jldlc.internal.BackdropArt;
import jldlc.internal.MenuArtCache;
import jldlc.internal.BackdropLook;
import jldlc.internal.MenuSceneRenderer;
import jldlc.internal.MenuFitScale;
import jldlc.internal.MenuBackground;
import jldlc.internal.SpinnerRenderer;
import jldlc.internal.WordmarkRenderer;
import jldlc.internal.FrameClock;
import jldlc.internal.GlowSpriteCache;
import jldlc.internal.PlayerHeadRenderer;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.Localization;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3x2fStack;

public final class AltManagerScreen extends Screen {
   private static final float PANEL_WIDTH = 268.0F;
   private static final float PANEL_HEIGHT = 218.0F;
   private static final float jov = 46.0F;
   private static final float ROW_HEIGHT = 28.0F;
   private static final float jox = 4.0F;
   private static final float joy = 50.0F;
   private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Map<UUID, PlayerSkin> skinCache = new HashMap<>();
   private static final Map<UUID, CompletableFuture<?>> skinFetches = new HashMap<>();
   private final Screen parent;
   private final MenuSceneRenderer sceneRenderer = new MenuSceneRenderer();
   private final BackdropLook backdropLook = new BackdropLook();
   public final MenuBackground background = MenuBackground.selected();
   private final MenuParticlesRenderer particles = new MenuParticlesRenderer(this.background.particles, 11L);
   private List<AccountEntry> accounts = new ArrayList<>();
   private final Map<Object, AltRowState> rowStates = new IdentityHashMap<>();
   private final List<AltRowState> goneRows = new ArrayList<>();
   private final SmoothDamp closeHover = new SmoothDamp(14.0F);
   private final SmoothDamp microsoftHover = new SmoothDamp(14.0F);
   private final SmoothDamp addHover = new SmoothDamp(14.0F);
   private final SmoothDamp diceHover = new SmoothDamp(14.0F);
   private final SmoothDamp focusDamp = new SmoothDamp(12.0F);
   private final SmoothDamp toastDamp = new SmoothDamp(9.0F);
   private String nameInput = "";
   private boolean inputFocused = true;
   private float shakeAt = -10.0F;
   private float addPressedAt = -10.0F;
   private float dicePressedAt = -10.0F;
   private String toastText = "";
   private int toastColor = 16777215;
   private float toastAt = -10.0F;
   public Object loginHandle;
   private Object removeHandle;
   private float removeAt;
   private float scrollSmooth;
   private float scrollTarget;
   private float openAt = -1.0F;
   private float closeAt = -1.0F;
   private boolean switchScheduled;
   private float panX;
   private float panY;
   private long lastNano;
   private float deltaTime;
   private float fitScale = 1.0F;
   private float virtualWidth = 480.0F;
   private float virtualHeight = 270.0F;
   private static final String[] NAME_PREFIXES = new String[]{
      "Swift",
      "Frost",
      "Lunar",
      "Pixel",
      "Shadow",
      "Neo",
      "Crystal",
      "Ember",
      "Silent",
      "Night",
      "Storm",
      "Velvet",
      "Cosmo",
      "Echo",
      "Nova",
      "Blaze"
   };
   private static final String[] NAME_SUFFIXES = new String[]{
      "Fox",
      "Wolf",
      "Jldlc",
      "Hawk",
      "Byte",
      "Rider",
      "Drift",
      "Lynx",
      "Ghost",
      "Wave",
      "Ray",
      "Raven",
      "Comet",
      "Moth"
   };

   public AltManagerScreen(Screen arg) {
      super(Component.literal("Alt manager"));
      this.parent = arg;
      MenuArtCache.preload(this.background.key);
      this.refreshRows(MenuSceneRenderer.clock(), true);
      if (IasAccountBridge.disabled()) {
         this.toast(
            Localization.s(
               "IAS is switched off (its settings)",
               "IAS выключен (в его настройках)"
            ),
            16747146
         );
      }
   }

   private void refreshRows(float f, boolean bl) {
      this.accounts = IasAccountBridge.accounts();
      IdentityHashMap identityHashMap = new IdentityHashMap<>(this.rowStates);
      this.rowStates.clear();
      int i = 0;

      for (AccountEntry jyi2 : this.accounts) {
         AltRowState jop2 = (AltRowState)identityHashMap.remove(jyi2.handle());
         if (jop2 == null) {
            jop2 = new AltRowState(jyi2, bl ? f + 0.18F + Math.min(i, 8) * 0.045F : f);
         }

         this.rowStates.put(jyi2.handle(), jop2);
         i++;
      }

      for (AltRowState jop3 : (Iterable<AltRowState>)(identityHashMap.values())) {
         jop3.goneAt = f;
         this.goneRows.add(jop3);
      }
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      FrameClock.observe(arg);
      long l = System.nanoTime();
      this.deltaTime = this.lastNano == 0L ? 0.016666668F : Math.min(0.1F, (float)(l - this.lastNano) / 1.0E9F);
      this.lastNano = l;
      float f2 = MenuSceneRenderer.clock();
      if (this.openAt < 0.0F) {
         this.openAt = f2;
      }

      float f3 = f2 - this.openAt;
      float f4 = this.closeAt >= 0.0F ? EasingFunctions.clamp01((f2 - this.closeAt) / 0.22F) : 0.0F;
      this.fitScale = MenuFitScale.scale(this.width, this.height);
      this.virtualWidth = this.width / this.fitScale;
      this.virtualHeight = this.height / this.fitScale;
      float f5 = i / this.fitScale;
      float f6 = j / this.fitScale;
      float f7 = 1.0F - (float)Math.exp(-this.deltaTime * 2.2F);
      if (i >= 0 && j >= 0 && i <= this.width && j <= this.height) {
         this.panX = this.panX + ((float)i / this.width - 0.5F - this.panX) * f7;
         this.panY = this.panY + ((float)j / this.height - 0.5F - this.panY) * f7;
      }

      GpuTextureView gpuTextureView = GlowSpriteCache.view();
      Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, -16118250);
      BackdropArt jza2 = MenuArtCache.get(this.background.key);
      if (jza2 != null) {
         float f8 = EasingFunctions.outCubic(EasingFunctions.clamp01(f3 / 0.5F)) * (1.0F - EasingFunctions.inOutCubic(f4));
         this.backdropLook.time = f2;
         this.backdropLook.zoom = 1.05F + 0.01F * f8;
         this.backdropLook.panX = -this.panX * 0.014F;
         this.backdropLook.panY = -this.panY * 0.01F;
         this.backdropLook.blur = 0.55F * f8;
         this.backdropLook.dim = 0.04F + 0.12F * f8;
         this.backdropLook.tint = this.background.tint;
         this.backdropLook.tintAmount = 0.3F;
         this.backdropLook.fall = null;
         this.backdropLook.pool = null;
         this.sceneRenderer.draw(arg, jza2, this.backdropLook, this.width, this.height, 1.0F, true);
      }

      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.scale(this.fitScale, this.fitScale);
      FontFace.setRenderScaleStepped(this.fitScale);

      try {
         this.particles.draw(arg, gpuTextureView, this.virtualWidth, this.virtualHeight, f2, false, this.panX, this.panY, 1.0F);
         float f9 = EasingFunctions.clamp01(f3 / 0.42F);
         float f10 = EasingFunctions.outBack(f9) * (1.0F - f4) + 0.0F;
         float f11 = EasingFunctions.clamp01(f9 * 1.6F) * (1.0F - EasingFunctions.inCubic(f4));
         float f12 = this.panelX();
         float f13 = this.panelY();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate(f12 + 134.0F, f13 + 109.0F);
         float f14 = 0.94F + 0.06F * Math.min(1.0F, f10) - 0.03F * f4;
         matrix3x2fStack.scale(f14, f14);
         matrix3x2fStack.translate(-134.0F, -109.0F + (1.0F - Math.min(1.0F, f10)) * 10.0F);
         Draw2D.pushAlpha(f11);

         try {
            this.renderPanel(arg, gpuTextureView, f5 - f12, f6 - f13, f2, f12, f13);
         } finally {
            Draw2D.popAlpha();
            matrix3x2fStack.popMatrix();
         }
      } finally {
         Draw2D.additive(false);
         matrix3x2fStack.popMatrix();
         FontFace.setRenderScale(1.0F);
      }

      if (f4 >= 1.0F && !this.switchScheduled) {
         this.switchScheduled = true;
         this.minecraft.schedule(() -> this.minecraft.setScreen(this.parent));
      }
   }

   private float panelX() {
      return (this.virtualWidth - 268.0F) * 0.5F;
   }

   private float panelY() {
      return (this.virtualHeight - 218.0F) * 0.5F + 4.0F;
   }

   private void renderPanel(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, float i, float j) {
      float f2 = 14.0F;
      int i2 = this.background.accent;
      Draw2D.shadow(arg, 0.0F, 6.0F, 268.0F, 218.0F, f2, 28.0F, jrm(0, 0.45F));
      this.sceneRenderer.frosted(arg, 0.0F, 0.0F, 268.0F, 218.0F, f2, i, j, this.virtualWidth, this.virtualHeight, jrm(16777215, 1.0F));
      Draw2D.round(arg, 0.0F, 0.0F, 268.0F, 218.0F, f2, jrm(658966, 0.52F));
      Draw2D.gradient(arg, 0.0F, 0.0F, 268.0F, 60.0F, f2, f2, 0.0F, 0.0F, jrm(16777215, 0.06F), jrm(16777215, 0.06F), jrm(16777215, 0.0F), jrm(16777215, 0.0F));
      Draw2D.outlineGradientV(arg, 0.0F, 0.0F, 268.0F, 218.0F, f2, 0.7F, jrm(16777215, 0.28F), jrm(16777215, 0.06F));
      this.renderHeader(arg, f, g, i2);
      this.renderList(arg, f, g, h, i2);
      this.renderFooter(arg, gpuTextureView, f, g, h, i2);
   }

   private void renderHeader(GuiGraphics arg, float f, float g, int i) {
      Draw2D.round(arg, 14.0F, 13.0F, 22.0F, 22.0F, 7.0F, jrm(i, 0.16F));
      Draw2D.outline(arg, 14.0F, 13.0F, 22.0F, 22.0F, 7.0F, 0.6F, jrm(i, 0.45F));
      IconRenderer.draw(arg, Icons.ACCOUNTS, 25.0F, 24.0F, 12.0F, jrm(WordmarkRenderer.mix(i, 16777215, 0.3F), 1.0F));
      FontFace vdn2 = FontRegistry.semibold(10.4F);
      vdn2.draw(
         arg,
         Localization.s("Alt manager", "Альт менеджер"),
         44.0F,
         vdn2.centerTop(19.0F),
         jrm(16777215, 0.97F)
      );
      FontFace vdn3 = FontRegistry.medium(6.4F);
      String text = this.minecraft.getUser().getName();
      String text2 = Localization.s("Playing as ", "Сейчас: ");
      float f2 = vdn3.width(text2);
      vdn3.draw(arg, text2, 44.0F, vdn3.centerTop(31.5F), jrm(16777215, 0.5F));
      Draw2D.circle(arg, 44.0F + f2 + 3.0F, 31.5F, 2.0F, jrm(7268256, 0.95F));
      vdn3.draw(arg, text, 44.0F + f2 + 8.0F, vdn3.centerTop(31.5F), jrm(16777215, 0.88F));
      float f3 = 246.0F;
      float f4 = 22.0F;
      float f5 = this.closeHover.step(distance(f, g, f3, f4) < 9.0F, this.deltaTime);
      Draw2D.circle(arg, f3, f4, 8.5F, jrm(16777215, 0.05F + 0.1F * f5));
      IconRenderer.draw(arg, Icons.CLOSE, f3, f4, 8.0F + f5, jrm(16777215, 0.6F + 0.4F * f5));
      FontFace vdn4 = FontRegistry.medium(6.4F);
      String text3 = "Microsoft";
      float f6 = vdn4.width(text3) + 22.0F;
      float f7 = f3 - 14.0F - f6;
      float f8 = f4 - 8.0F;
      float f9 = this.microsoftHover.step(inside(f, g, f7, f8, f6, 16.0F), this.deltaTime);
      Draw2D.round(arg, f7, f8, f6, 16.0F, 8.0F, jrm(16777215, 0.05F + 0.08F * f9));
      Draw2D.outline(arg, f7, f8, f6, 16.0F, 8.0F, 0.6F, jrm(WordmarkRenderer.mix(16777215, i, f9), 0.16F + 0.4F * f9));
      drawMicrosoftLogo(arg, f7 + 9.0F, f8 + 8.0F, 6.0F, f9);
      vdn4.draw(arg, text3, f7 + 15.0F, vdn4.centerTop(f8 + 8.0F), jrm(16777215, 0.75F + 0.25F * f9));
      Draw2D.rect(arg, 12.0F, 45.5F, 244.0F, 0.6F, jrm(16777215, 0.08F));
   }

   private static void drawMicrosoftLogo(GuiGraphics arg, float f, float g, float h, float i) {
      float f2 = h * 0.1F;
      float f3 = (h - f2) * 0.5F;
      float f4 = f - h * 0.5F;
      float f5 = g - h * 0.5F;
      float f6 = 0.75F + 0.25F * i;
      Draw2D.rect(arg, f4, f5, f3, f3, jrm(15880226, f6));
      Draw2D.rect(arg, f4 + f3 + f2, f5, f3, f3, jrm(8370688, f6));
      Draw2D.rect(arg, f4, f5 + f3 + f2, f3, f3, jrm(42223, f6));
      Draw2D.rect(arg, f4 + f3 + f2, f5 + f3 + f2, f3, f3, jrm(16759040, f6));
   }

   private float listTop() {
      return 52.0F;
   }

   private float listHeight() {
      return 116.0F;
   }

   private void renderList(GuiGraphics arg, float f, float g, float h, int i) {
      float f2 = this.listTop();
      float f3 = this.listHeight();
      float f4 = Math.max(0.0F, this.accounts.size() * 32.0F - 4.0F - f3);
      this.scrollTarget = Math.max(0.0F, Math.min(f4, this.scrollTarget));
      this.scrollSmooth = this.scrollSmooth + (this.scrollTarget - this.scrollSmooth) * (1.0F - (float)Math.exp(-this.deltaTime * 14.0F));
      boolean flag = inside(f, g, 10.0F, f2, 248.0F, f3);
      Draw2D.pushScissor(arg, 6.0F, f2, 256.0F, f3);

      try {
         if (this.accounts.isEmpty() && this.goneRows.isEmpty()) {
            this.renderEmpty(arg, f2, f3, i);
         }

         for (int i2 = this.goneRows.size() - 1; i2 >= 0; i2--) {
            AltRowState jop2 = this.goneRows.get(i2);
            if (h - jop2.goneAt > 0.3F) {
               this.goneRows.remove(i2);
            }
         }

         float f5 = f2 - this.scrollSmooth;

         for (AccountEntry jyi2 : this.accounts) {
            AltRowState jop3 = this.rowStates.get(jyi2.handle());
            if (jop3 != null) {
               if (f5 + 28.0F > f2 - 2.0F && f5 < f2 + f3 + 2.0F) {
                  this.renderRow(arg, jop3, 10.0F, f5, f, g, flag, h, i);
               }

               f5 += 32.0F;
            }
         }
      } finally {
         Draw2D.popScissor(arg);
      }

      if (this.scrollSmooth > 0.5F) {
         Draw2D.gradientV(arg, 8.0F, f2, 252.0F, 8.0F, 0.0F, jrm(658966, 0.35F), jrm(658966, 0.0F));
      }

      if (this.scrollSmooth < f4 - 0.5F) {
         Draw2D.gradientV(arg, 8.0F, f2 + f3 - 8.0F, 252.0F, 8.0F, 0.0F, jrm(658966, 0.0F), jrm(658966, 0.35F));
      }
   }

   private void renderEmpty(GuiGraphics arg, float f, float g, int i) {
      float f2 = f + g * 0.5F;
      IconRenderer.draw(arg, Icons.USER_PLUS, 134.0F, f2 - 12.0F, 18.0F, jrm(i, 0.8F));
      FontFace vdn2 = FontRegistry.semibold(8.0F);
      vdn2.drawCentered(
         arg,
         Localization.s("No accounts yet", "Аккаунтов пока нет"),
         134.0F,
         vdn2.centerTop(f2 + 6.0F),
         jrm(16777215, 0.9F)
      );
      FontFace vdn3 = FontRegistry.medium(6.2F);
      vdn3.drawCentered(
         arg,
         Localization.s(
            "Type a name below and press Enter",
            "Впишите ник ниже и нажмите Enter"
         ),
         134.0F,
         vdn3.centerTop(f2 + 17.0F),
         jrm(16777215, 0.5F)
      );
   }

   private void renderRow(GuiGraphics arg, AltRowState arg2, float f, float g, float h, float i, boolean bl, float j, int k) {
      float f2 = 248.0F;
      float f3 = EasingFunctions.outCubic(EasingFunctions.clamp01((j - arg2.bornAt) / 0.4F));
      if (!(f3 <= 0.0F)) {
         AccountEntry jyi2 = arg2.alt;
         boolean flag = jyi2.name().equals(this.minecraft.getUser().getName());
         boolean flag2 = this.loginHandle == jyi2.handle();
         boolean flag3 = bl && this.closeAt < 0.0F && inside(h, i, f, g, f2, 28.0F);
         float f4 = arg2.hover.step(flag3 || flag2, this.deltaTime);
         float f5 = f + f2 - 26.0F;
         float f6 = f5 - 52.0F;
         boolean flag4 = flag3 && inside(h, i, f5, g + 5.0F, 20.0F, 18.0F);
         boolean flag5 = flag3 && !flag4 && inside(h, i, f6, g + 5.0F, 48.0F, 18.0F);
         float f7 = arg2.binHover.step(flag4, this.deltaTime);
         float f8 = arg2.loginHover.step(flag5, this.deltaTime);
         boolean flag6 = this.removeHandle == jyi2.handle() && j - this.removeAt < 2.5F;
         float f9 = EasingFunctions.clamp01((j - arg2.pressAt) / 0.45F);
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         matrix3x2fStack.translate((1.0F - f3) * 14.0F, 0.0F);
         Draw2D.pushAlpha(f3);

         try {
            int i2 = flag ? WordmarkRenderer.mix(658966, k, 0.12F) : 658966;
            Draw2D.round(arg, f, g, f2, 28.0F, 9.0F, jrm(i2, 0.32F + 0.14F * f4));
            Draw2D.round(arg, f, g, f2, 28.0F, 9.0F, jrm(16777215, 0.03F + 0.04F * f4));
            if (f9 < 1.0F) {
               float f10 = f2 * EasingFunctions.outCubic(f9);
               float f11 = Math.max(f, f + arg2.px - f10);
               float f12 = Math.min(f + f2, f + arg2.px + f10);
               Draw2D.round(arg, f11, g, f12 - f11, 28.0F, 9.0F, jrm(k, 0.18F * (1.0F - f9)));
            }

            Draw2D.outline(arg, f, g, f2, 28.0F, 9.0F, 0.6F, jrm(flag ? k : 16777215, flag ? 0.45F + 0.2F * f4 : 0.06F + 0.14F * f4));
            PlayerHeadRenderer.draw(arg, skinOf(jyi2), f + 6.0F, g + 5.0F, 18.0F, 4.5F, jrm(16777215, 1.0F));
            FontFace vdn3 = FontRegistry.semibold(7.8F);
            vdn3.draw(arg, jyi2.name(), f + 31.0F, vdn3.centerTop(g + 10.5F), jrm(16777215, 0.96F));
            FontFace vdn4 = FontRegistry.medium(5.8F);
            String text2 = jyi2.microsoft()
               ? Localization.s("Licensed · Microsoft", "Лицензия · Microsoft")
               : Localization.s("Offline", "Пиратка");
            float f13 = vdn4.width(text2);
            vdn4.draw(
               arg,
               text2,
               f + 31.0F,
               vdn4.centerTop(g + 19.5F),
               jrm(jyi2.microsoft() ? WordmarkRenderer.mix(16777215, k, 0.5F) : 16777215, jyi2.microsoft() ? 0.75F : 0.45F)
            );
            if (flag) {
               FontFace vdn2 = FontRegistry.semibold(5.4F);
               String text = Localization.s("IN GAME", "В ИГРЕ");
               float f14 = vdn2.width(text) + 8.0F;
               float f15 = f + 31.0F + Math.max(vdn3.width(jyi2.name()) + 6.0F, 0.0F);
               Draw2D.round(arg, f15, g + 6.5F, f14, 8.0F, 4.0F, jrm(k, 0.22F));
               vdn2.draw(arg, text, f15 + 4.0F, vdn2.centerTop(g + 10.5F), jrm(WordmarkRenderer.mix(k, 16777215, 0.4F), 1.0F));
            }

            float f16 = !flag2 && !flag6 ? f4 : 1.0F;
            if (f16 > 0.01F) {
               Draw2D.pushAlpha(f16);
               if (flag2) {
                  SpinnerRenderer.draw(arg, null, f6 + 24.0F, g + 14.0F, 5.0F, 1.4F, j, 0.0F, k);
               } else {
                  Draw2D.round(arg, f6, g + 5.0F, 48.0F, 18.0F, 9.0F, jrm(k, 0.22F + 0.3F * f8));
                  Draw2D.outline(arg, f6, g + 5.0F, 48.0F, 18.0F, 9.0F, 0.6F, jrm(k, 0.5F + 0.4F * f8));
                  IconRenderer.draw(arg, Icons.LOGIN, f6 + 11.0F, g + 14.0F, 7.5F, jrm(16777215, 0.9F));
                  FontFace vdn5 = FontRegistry.semibold(6.4F);
                  vdn5.draw(
                     arg,
                     Localization.s("Sign in", "Войти"),
                     f6 + 18.0F,
                     vdn5.centerTop(g + 14.0F),
                     jrm(16777215, 0.95F)
                  );
               }

               int i3 = 16739179;
               Draw2D.round(arg, f5, g + 5.0F, 20.0F, 18.0F, 9.0F, jrm(i3, (flag6 ? 0.35F : 0.06F) + 0.2F * f7));
               IconRenderer.draw(
                  arg,
                  flag6 ? Icons.CHECK : Icons.TRASH,
                  f5 + 10.0F,
                  g + 14.0F,
                  8.0F,
                  jrm(WordmarkRenderer.mix(16777215, i3, Math.max(f7, flag6 ? 1.0F : 0.0F)), 0.7F + 0.3F * f7)
               );
               Draw2D.popAlpha();
            }

            if (flag6) {
               FontFace vdn6 = FontRegistry.medium(5.6F);
               vdn6.drawRight(
                  arg,
                  Localization.s("Remove?", "Удалить?"),
                  f6 - 4.0F,
                  vdn6.centerTop(g + 14.0F),
                  jrm(16747146, 0.95F)
               );
            }
         } finally {
            Draw2D.popAlpha();
            matrix3x2fStack.popMatrix();
         }
      }
   }

   private void renderFooter(GuiGraphics arg, GpuTextureView gpuTextureView, float f, float g, float h, int i) {
      float f2 = 184.0F;
      float f3 = 12.0F;
      float f4 = 22.0F;
      float f5 = 244.0F - 2.0F * (f4 + 6.0F);
      float f6 = this.toastDamp.step(h - this.toastAt < 4.5F && !this.toastText.isEmpty(), this.deltaTime);
      if (f6 > 0.01F) {
         FontFace vdn2 = FontRegistry.medium(6.2F);
         Draw2D.pushAlpha(f6);
         float f7 = f2 - 9.0F + (1.0F - f6) * 3.0F;
         Draw2D.circle(arg, f3 + 3.0F, f7, 1.8F, jrm(this.toastColor, 0.95F));
         vdn2.draw(arg, vdn2.ellipsize(this.toastText, 228.0F), f3 + 9.0F, vdn2.centerTop(f7), jrm(WordmarkRenderer.mix(16777215, this.toastColor, 0.35F), 0.92F));
         Draw2D.popAlpha();
      }

      float f11 = h - this.shakeAt < 0.4F ? (float)Math.sin((h - this.shakeAt) * 50.0F) * 3.0F * (1.0F - (h - this.shakeAt) / 0.4F) : 0.0F;
      float f12 = this.focusDamp.step(this.inputFocused, this.deltaTime);
      boolean flag = NAME_PATTERN.matcher(this.nameInput).matches();
      Draw2D.round(arg, f3 + f11, f2, f5, f4, f4 * 0.5F, jrm(329741, 0.4F + 0.12F * f12));
      Draw2D.outline(arg, f3 + f11, f2, f5, f4, f4 * 0.5F, 0.7F, jrm(WordmarkRenderer.mix(16777215, i, f12), 0.12F + 0.4F * f12));
      IconRenderer.draw(arg, Icons.PLAYER, f3 + f11 + 12.0F, f2 + f4 * 0.5F, 8.5F, jrm(16777215, 0.45F + 0.3F * f12));
      FontFace vdn3 = FontRegistry.medium(7.2F);
      float f8 = f3 + f11 + 22.0F;
      if (this.nameInput.isEmpty()) {
         vdn3.draw(
            arg,
            Localization.s("New offline name", "Ник для нового аккаунта"),
            f8,
            vdn3.centerTop(f2 + f4 * 0.5F),
            jrm(16777215, 0.32F)
         );
      } else {
         vdn3.draw(arg, this.nameInput, f8, vdn3.centerTop(f2 + f4 * 0.5F), jrm(16777215, flag ? 0.95F : 0.8F));
      }

      if (this.inputFocused && (int)(h * 2.0F) % 2 == 0) {
         float f9 = f8 + (this.nameInput.isEmpty() ? 0.0F : vdn3.width(this.nameInput) + 0.8F);
         Draw2D.rect(arg, f9, f2 + 6.0F, 0.8F, f4 - 12.0F, jrm(i, 0.95F));
      }

      if (!this.nameInput.isEmpty()) {
         FontFace vdn4 = FontRegistry.medium(5.6F);
         vdn4.drawRight(
            arg,
            this.nameInput.length() + "/16",
            f3 + f11 + f5 - 10.0F,
            vdn4.centerTop(f2 + f4 * 0.5F),
            jrm(flag ? 16777215 : 16747146, flag ? 0.35F : 0.8F)
         );
      }

      float f13 = f3 + f5 + 6.0F;
      this.renderIconButton(arg, f13, f2, f4, Icons.DICE, this.diceHover.step(inside(f, g, f13, f2, f4, f4), this.deltaTime), this.dicePressedAt, h, 16777215, i, false);
      float f10 = f13 + f4 + 6.0F;
      this.renderIconButton(arg, f10, f2, f4, Icons.PLUS, this.addHover.step(inside(f, g, f10, f2, f4, f4), this.deltaTime), this.addPressedAt, h, i, i, flag);
   }

   private void renderIconButton(GuiGraphics arg, float f, float g, float h, Icons arg2, float i, float j, float k, int l, int m, boolean bl) {
      float f2 = EasingFunctions.clamp01((k - j) / 0.4F);
      float f3 = f2 < 1.0F ? (float)Math.sin(Math.PI * EasingFunctions.clamp01(f2 * 2.4F)) : 0.0F;
      Matrix3x2fStack matrix3x2fStack = arg.pose();
      matrix3x2fStack.pushMatrix();
      matrix3x2fStack.translate(f + h * 0.5F, g + h * 0.5F);
      float f4 = 1.0F + 0.06F * i - 0.1F * f3;
      matrix3x2fStack.scale(f4, f4);
      float f5 = h * 0.5F;
      Draw2D.round(arg, -f5, -f5, h, h, f5, jrm(bl ? m : 16777215, (bl ? 0.3F : 0.06F) + 0.14F * i));
      Draw2D.outline(arg, -f5, -f5, h, h, f5, 0.7F, jrm(WordmarkRenderer.mix(16777215, m, i), 0.14F + 0.4F * i));
      if (f2 < 1.0F) {
         Draw2D.outline(
            arg, -f5 - 6.0F * f2, -f5 - 6.0F * f2, h + 12.0F * f2, h + 12.0F * f2, f5 + 6.0F * f2, 0.8F, jrm(m, 0.6F * (1.0F - f2))
         );
      }

      IconRenderer.draw(arg, arg2, 0.0F, 0.0F, 10.0F, jrm(WordmarkRenderer.mix(l, 16777215, 0.3F + 0.7F * i), 0.85F + 0.15F * i));
      matrix3x2fStack.popMatrix();
   }

   private static PlayerSkin skinOf(AccountEntry arg) {
      UUID uUID = arg.skin() != null ? arg.skin() : arg.uuid();
      PlayerSkin skinTextures = skinCache.get(uUID);
      if (skinTextures != null) {
         return skinTextures;
      } else {
         PlayerSkin skinTextures2 = DefaultPlayerSkin.get(uUID);
         if (arg.microsoft() && !skinFetches.containsKey(uUID)) {
            Minecraft client = Minecraft.getInstance();
            CompletableFuture<GameProfile> profileFuture = new CompletableFuture<>();
            if (Lifecycle.isStopping()) {
               return skinTextures2;
            }
            Lifecycle.startThread("jldlc skin fetch", () -> {
               try {
                  ProfileResult var2x = client.services().sessionService().fetchProfile(uUID, false);
                  profileFuture.complete(var2x != null ? var2x.profile() : null);
               } catch (Throwable throwable) {
                  profileFuture.completeExceptionally(throwable);
               }
            }, 1);
            skinFetches.put(
               uUID,
               profileFuture
                  .thenCompose(
                     gameProfile -> gameProfile == null ? CompletableFuture.completedFuture(Optional.empty()) : client.getSkinManager().get(gameProfile)
                  )
                  .thenAcceptAsync(optional -> optional.ifPresent(argx -> skinCache.put(uUID, argx)), client)
                  .exceptionally(throwable -> null)
            );
         }

         return skinTextures2;
      }
   }

   public void toast(String string, int i) {
      this.toastText = string;
      this.toastColor = i;
      this.toastAt = MenuSceneRenderer.clock();
   }

   private void addAccount() {
      this.addPressedAt = MenuSceneRenderer.clock();
      String text = this.nameInput.trim();
      if (!NAME_PATTERN.matcher(text).matches()) {
         this.shakeAt = MenuSceneRenderer.clock();
         this.toast(
            Localization.s(
               "A name is 3-16 letters, digits or _",
               "Ник: 3-16 символов, латиница, цифры и _"
            ),
            16747146
         );
      } else if (!IasAccountBridge.addOffline(text)) {
         this.shakeAt = MenuSceneRenderer.clock();
         this.toast(
            Localization.s(
               "That name is already on the list",
               "Такой ник уже есть в списке"
            ),
            16762475
         );
      } else {
         this.nameInput = "";
         this.refreshRows(MenuSceneRenderer.clock(), false);
         float f = Math.max(0.0F, this.accounts.size() * 32.0F - 4.0F - this.listHeight());
         this.scrollTarget = f;
         this.toast(Localization.s("Added ", "Добавлен ") + text, 7268256);
      }
   }

   private void randomName() {
      this.dicePressedAt = MenuSceneRenderer.clock();
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      String text = NAME_PREFIXES[threadLocalRandom.nextInt(NAME_PREFIXES.length)] + NAME_SUFFIXES[threadLocalRandom.nextInt(NAME_SUFFIXES.length)];
      if (threadLocalRandom.nextBoolean()) {
         text = text + threadLocalRandom.nextInt(10, 999);
      }

      this.nameInput = text.length() > 16 ? text.substring(0, 16) : text;
      this.inputFocused = true;
   }

   private void login(AltRowState arg) {
      if (this.loginHandle == null) {
         if (IasAccountBridge.disabled()) {
            this.toast(
               Localization.s(
                  "IAS is switched off (its settings)",
                  "IAS выключен (в его настройках)"
               ),
               16747146
            );
         } else {
            this.loginHandle = arg.alt.handle();
            this.toast(
               Localization.s("Signing in as ", "Вход: ")
                  + arg.alt.name()
                  + "...",
               this.background.accent
            );
            IasAccountBridge.login(arg.alt, new AltLoginListener() {
               @Override
               public void stage(String string) {
                  if (AltManagerScreen.this.loginHandle != null) {
                     AltManagerScreen.this.toast(string, AltManagerScreen.this.background.accent);
                  }
               }

               @Override
               public void done(String string) {
                  AltManagerScreen.this.loginHandle = null;
                  AltManagerScreen.this.toast(Localization.s("You are ", "Вы вошли как ") + string, 7268256);
               }

               @Override
               public void failed(String string) {
                  AltManagerScreen.this.loginHandle = null;
                  AltManagerScreen.this.toast(string, 16747146);
               }
            });
         }
      }
   }

   public void onClose() {
      if (this.closeAt < 0.0F) {
         this.closeAt = MenuSceneRenderer.clock();
      }
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      if (this.closeAt >= 0.0F) {
         return true;
      } else {
         float f = (float)arg.x() / this.fitScale - this.panelX();
         float f2 = (float)arg.y() / this.fitScale - this.panelY();
         if (arg.button() != 0) {
            return true;
         } else {
            float f3 = MenuSceneRenderer.clock();
            if (!inside(f, f2, 0.0F, 0.0F, 268.0F, 218.0F)) {
               this.onClose();
               return true;
            } else if (distance(f, f2, 246.0F, 22.0F) < 9.0F) {
               this.onClose();
               return true;
            } else {
               FontFace vdn2 = FontRegistry.medium(6.4F);
               float f4 = vdn2.width("Microsoft") + 22.0F;
               if (inside(f, f2, 232.0F - f4, 14.0F, f4, 16.0F)) {
                  IasAccountBridge.openOriginal(this);
                  return true;
               } else {
                  float f5 = 184.0F;
                  float f6 = 22.0F;
                  float f7 = 244.0F - 2.0F * (f6 + 6.0F);
                  this.inputFocused = inside(f, f2, 12.0F, f5, f7, f6) || this.inputFocused && !inside(f, f2, 10.0F, this.listTop(), 248.0F, this.listHeight());
                  if (inside(f, f2, 12.0F + f7 + 6.0F, f5, f6, f6)) {
                     this.randomName();
                     return true;
                  } else if (inside(f, f2, 12.0F + f7 + 12.0F + f6, f5, f6, f6)) {
                     this.addAccount();
                     return true;
                  } else {
                     if (inside(f, f2, 10.0F, this.listTop(), 248.0F, this.listHeight())) {
                        float f8 = this.listTop() - this.scrollSmooth;

                        for (AccountEntry jyi2 : this.accounts) {
                           AltRowState jop2 = this.rowStates.get(jyi2.handle());
                           if (jop2 != null && inside(f, f2, 10.0F, f8, 248.0F, 28.0F)) {
                              float f9 = 232.0F;
                              if (inside(f, f2, f9, f8 + 5.0F, 20.0F, 18.0F)) {
                                 if (this.removeHandle == jyi2.handle() && f3 - this.removeAt < 2.5F) {
                                    this.removeHandle = null;
                                    IasAccountBridge.remove(jyi2);
                                    this.refreshRows(f3, false);
                                    this.toast(Localization.s("Removed ", "Удалён ") + jyi2.name(), 16762475);
                                 } else {
                                    this.removeHandle = jyi2.handle();
                                    this.removeAt = f3;
                                 }
                              } else {
                                 jop2.pressAt = f3;
                                 jop2.px = f - 10.0F;
                                 this.login(jop2);
                              }

                              return true;
                           }

                           f8 += 32.0F;
                        }
                     }

                     return true;
                  }
               }
            }
         }
      }
   }

   public boolean mouseScrolled(double d, double e, double f, double g) {
      this.scrollTarget -= (float)g * 32.0F;
      return true;
   }

   public boolean charTyped(CharacterEvent arg) {
      if (this.inputFocused && !(this.closeAt >= 0.0F)) {
         String text = arg.codepointAsString();
         StringBuilder stringBuilder = new StringBuilder(this.nameInput);

         for (char ch : text.toCharArray()) {
            if (stringBuilder.length() < 16 && (Character.isLetterOrDigit(ch) || ch == '_') && ch < 128) {
               stringBuilder.append(ch);
            }
         }

         this.nameInput = stringBuilder.toString();
         return true;
      } else {
         return true;
      }
   }

   public boolean keyPressed(KeyEvent arg) {
      int i = arg.key();
      if (i == 256) {
         this.onClose();
         return true;
      } else if (!this.inputFocused) {
         return true;
      } else {
         boolean flag = (arg.modifiers() & 10) != 0;
         switch (i) {
            case 86:
               if (flag) {
                  this.paste();
               }
               break;
            case 257:
            case 335:
               this.addAccount();
               break;
            case 259:
               if (flag) {
                  this.nameInput = "";
               } else if (!this.nameInput.isEmpty()) {
                  this.nameInput = this.nameInput.substring(0, this.nameInput.length() - 1);
               }
         }

         return true;
      }
   }

   private void paste() {
      String text = this.minecraft.keyboardHandler.getClipboard();
      StringBuilder stringBuilder = new StringBuilder(this.nameInput);

      for (char ch : text.toCharArray()) {
         if (stringBuilder.length() < 16 && (Character.isLetterOrDigit(ch) || ch == '_') && ch < 128) {
            stringBuilder.append(ch);
         }
      }

      this.nameInput = stringBuilder.toString();
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void removed() {
      this.sceneRenderer.close();
      FontFace.setRenderScale(1.0F);
   }

   private static boolean inside(float f, float g, float h, float i, float j, float k) {
      return f >= h && g >= i && f < h + j && g < i + k;
   }

   private static float distance(float f, float g, float h, float i) {
      float f2 = f - h;
      float f3 = g - i;
      return (float)Math.sqrt(f2 * f2 + f3 * f3);
   }

   private static int jrm(int i, float f) {
      return WordmarkRenderer.rgba(i, f);
   }
}
