package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.screens.HudEditorScreen;
import jldlc.modules.Module;
import jldlc.modules.render.Lyrics;
import jldlc.modules.render.NoRender;
import jldlc.modules.misc.NameProtect;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.DeltaTracker;

public final class HudManager {
   public static final BoolSetting ENABLED = new BoolSetting("HUD", true);
   public static final EnumSetting BACKGROUND = new EnumSetting(
      "Background", "Solid", "Glass", "Solid"
   );
   public static final NumberSetting OPACITY = new NumberSetting("Opacity", 0.75, 0.3, 1.0, 0.05).percent();
   public static final NumberSetting SCALE = new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05).percent();
   public static final BoolSetting ARRANGE = new BoolSetting("Arrange in chat", true);
   public static final List<Setting> LOOK = List.of(BACKGROUND, OPACITY, SCALE, ARRANGE);
   public static final WatermarkHud WATERMARK = new WatermarkHud();
   public static final TargetHud TARGET = new TargetHud();
   public static final KeybindsHudPanel KEYBINDS = new KeybindsHudPanel();
   public static final PotionsHud POTIONS = new PotionsHud();
   public static final CooldownsHud COOLDOWNS = new CooldownsHud();
   public static final ItemChipsHud ITEMS = new ItemChipsHud();
   public static final ArmorHud ARMOR = new ArmorHud();
   public static final List<HudElement> ELEMENTS = List.of(KEYBINDS, POTIONS, COOLDOWNS, ITEMS, ARMOR, TARGET, WATERMARK);
   private static final int izy = 2;
   private static final Comparator<PlayerScoreEntry> SCORE_ORDER = Comparator
      .comparing(PlayerScoreEntry::value, Comparator.reverseOrder())
      .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
   static final FontFace BRAND = FontRegistry.semibold(7.6F);
   public static final FontFace HEAD = FontRegistry.semibold(6.8F);
   public static final FontFace TEXT = FontRegistry.medium(6.6F);
   static final FontFace VALUE = FontRegistry.semibold(6.2F);
   public static final FontFace SMALL = FontRegistry.medium(5.2F);
   static final FontFace TITLE = FontRegistry.semibold(7.2F);
   static final FontFace SUB = FontRegistry.regular(6.1F);
   static final FontFace RING = FontRegistry.semibold(7.4F);
   static final FontFace TINY = FontRegistry.medium(4.4F);
   private static final float izz = 4.0F;
   private static final float jaa = 4.0F;
   private static final float jab = 4.0F;
   private static final float jac = 5.0F;
   private static long lastFrame = -1L;
   private static GpuTextureView glassCapture;
   private static boolean anyVisible = true;
   private static boolean pointerActive;
   private static float pointerX = -1000.0F;
   private static float pointerY = -1000.0F;
   private static float hudScale = 1.0F;
   private static HudElement draggedElement;
   private static float dragOffsetX;
   private static float dragOffsetY;
   private static float guideX = Float.NaN;
   private static float guideY = Float.NaN;
   private static final Map<HudElement, SmoothDamp> highlightSprings = new LinkedHashMap<>();
   private static Field bossBarMapField;
   private static boolean bossBarFailed;
   private static float bossBarHalfWidth;
   private static float bossBarHeight;
   private static final Field guiToolHighlightTimer = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2040", "I"
   );
   private static final Field guiLastToolHighlight = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2031", "Lnet/minecraft/class_1799;"
   );
   private static final Field guiOverlayMessage = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2018", "Lnet/minecraft/class_2561;"
   );
   private static final Field guiOverlayMessageTime = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2041", "I"
   );
   private static final Field guiTitleTime = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2023", "I"
   );
   private static final Field guiTitle = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2016", "Lnet/minecraft/class_2561;"
   );
   private static final Field guiSubtitle = MappedFieldAccess.find(
      Gui.class, "net.minecraft.class_329", "field_2039", "Lnet/minecraft/class_2561;"
   );
   private static final Field chatTrimmedMessages = MappedFieldAccess.find(
      ChatComponent.class, "net.minecraft.class_338", "field_2064", "Ljava/util/List;"
   );
   private static final Field containerLeftPos = MappedFieldAccess.find(
      AbstractContainerScreen.class, "net.minecraft.class_465", "field_2776", "I"
   );
   private static final Field containerTopPos = MappedFieldAccess.find(
      AbstractContainerScreen.class, "net.minecraft.class_465", "field_2800", "I"
   );
   private static final Field containerImageWidth = MappedFieldAccess.find(
      AbstractContainerScreen.class, "net.minecraft.class_465", "field_2792", "I"
   );
   private static final Field containerImageHeight = MappedFieldAccess.find(
      AbstractContainerScreen.class, "net.minecraft.class_465", "field_2779", "I"
   );
   private static final Field recipeBookField = MappedFieldAccess.find(
      AbstractRecipeBookScreen.class, "net.minecraft.class_10260", "field_54474", "Lnet/minecraft/class_507;"
   );
   private static final Field recipeBookXOffset = MappedFieldAccess.find(
      RecipeBookComponent.class, "net.minecraft.class_507", "field_3102", "I"
   );
   private static final float CONTAINER_OVERLAP_WEIGHT = 1000000.0F;
   private static final float NAMETAG_OVERLAP_WEIGHT = 1000.0F;
   private static long renderNanos;
   private static int renderSamples;
   private static HudElement resizeTarget;
   private static float resizeStartSize;
   private static float resizeStartDistance;

   private HudManager() {
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      if (!(client.screen instanceof ClickGuiScreen) && !(client.screen instanceof HudEditorScreen)) {
         Draw2D.beginFrame();
         boolean flag = client.screen instanceof ChatScreen;
         float f = flag ? (float)client.mouseHandler.getScaledXPos(client.getWindow()) : -1000.0F;
         float f2 = flag ? (float)client.mouseHandler.getScaledYPos(client.getWindow()) : -1000.0F;
         if (!flag) {
            mouseReleased();
         }

         long l = System.nanoTime();
         renderFrame(arg, false, flag, f, f2);
         renderNanos = renderNanos + (System.nanoTime() - l);
         renderSamples++;
      }
   }

   public static double cpuMicros() {
      double d = renderSamples == 0 ? 0.0 : renderNanos / 1000.0 / renderSamples;
      renderNanos = 0L;
      renderSamples = 0;
      return d;
   }

   public static void renderInMenu(GuiGraphics arg, boolean bl) {
      renderFrame(arg, bl, false, -1000.0F, -1000.0F);
   }

   public static void renderEditor(GuiGraphics arg) {
      renderFrame(arg, true, false, -1000.0F, -1000.0F);
   }

   private static void renderFrame(GuiGraphics arg, boolean bl, boolean bl2, float f, float g) {
      Minecraft client = Minecraft.getInstance();
      FrameClock.observe(arg);
      if (FrameClock.frame() != lastFrame) {
         lastFrame = FrameClock.frame();
         boolean flag = ENABLED.get() && client.player != null && client.level != null;
         NowPlaying.tick(flag && WATERMARK.enabled.get() && WatermarkHud.MUSIC.get() || client.player != null && client.level != null && Lyrics.wantsMusic());
         if (flag && !client.options.hideGui) {
            float f2 = FrameClock.delta() * (float)ThemeManager.ANIMATION.get();
            ThemeManager.update(f2);
            pointerActive = bl2;
            pointerX = f;
            pointerY = g;
            ThemeManager.beginHud();

            try {
               renderElements(arg, bl, bl2, f2);
            } finally {
               ThemeManager.endHud();
            }
         }
      }
   }

   private static void renderElements(GuiGraphics arg, boolean bl, boolean bl2, float f) {
      Minecraft client = Minecraft.getInstance();
      glassCapture = null;
      if (anyVisible && BACKGROUND.is("Glass") && GlassTheme.ENABLED.get() && BlurLayer.HUD.capture(arg, GlassTheme.FROST.getInt(), null)) {
         glassCapture = BlurLayer.HUD.result(arg);
      }

      hudScale = (float)SCALE.get();
      float f2 = arg.guiWidth();
      float f3 = arg.guiHeight();
      float f4 = Math.max(1, client.getWindow().getGuiScale());
      float f5 = measureBossBars(client, f2, f3);
      boolean flag = bl2 && ARRANGE.get();
      boolean flag2 = false;

      try {
         for (HudElement jcs2 : ELEMENTS) {
            boolean flag3 = flag && jcs2.canGhost();
            float f7 = Math.max(0.25F, Math.round(hudScale * jcs2.size * f4 * 4.0F) / 4.0F) / f4;
            jcs2.scale = f7;
            FontFace.setRenderScale(f7);
            jcs2.update(f, bl || flag3);
            float f6 = jcs2.shown.step(jcs2.enabled.get() && jcs2.hasContent(bl || flag3), f);
            if (f6 <= 0.004F) {
               jcs2.w = 0.0F;
            } else {
               flag2 = true;
               jcs2.place(f2, f3, jcs2.width() * f7, jcs2.height() * f7, f4);
               jcs2.y = jcs2.y + jcs2.push.step(jcs2 != draggedElement ? bossBarPush(jcs2, f2, f5) : 0.0F, f);
               jcs2.y = Math.round(Math.min(f3 - jcs2.h, jcs2.y) * f4) / f4;
               float f8 = EasingFunctions.outCubic(f6);
               float f9 = 0.96F + 0.04F * f8;
               float f10 = 0.88F + 0.12F * f8;
               float f11 = (1.0F - f8) * 5.0F * (jcs2.ay == 2 ? 1.0F : -1.0F);
               float f12 = jcs2.pivotX();
               float f13 = jcs2.pivotY();
               arg.pose().pushMatrix();
               arg.pose().translate(jcs2.x + f12, jcs2.y + f13 + f11);
               arg.pose().scale(f9, f10);
               arg.pose().translate(-f12, -f13);
               arg.pose().scale(f7, f7);
               Draw2D.pushAlpha(f6 * (flag3 && jcs2.isSample() ? 0.4F : 1.0F));

               try {
                  jcs2.draw(arg, f, bl);
               } finally {
                  Draw2D.popAlpha();
                  arg.pose().popMatrix();
               }
            }
         }
      } finally {
         FontFace.setRenderScale(1.0F);
      }

      anyVisible = flag2;
      if (bl2) {
         drawEditorOverlays(arg, f, f4);
      }
   }

   private static void drawEditorOverlays(GuiGraphics arg, float f, float g) {
      HudElement jcs2 = draggedElement != null ? draggedElement : resizeTarget;
      HudElement jcs3 = jcs2 != null ? jcs2 : at(pointerX, pointerY);

      for (HudElement jcs4 : ELEMENTS) {
         float f2 = highlightSprings.computeIfAbsent(jcs4, argx -> new SmoothDamp(16.0F)).step(jcs4 == jcs3 && jcs4.w > 0.0F, f);
         if (!(f2 <= 0.01F) && !(jcs4.w <= 0.0F)) {
            float f3 = ThemeManager.r(8.0F);
            int i = Math.round((jcs4 == jcs2 ? 150.0F : 80.0F) * f2);
            Draw2D.outline(arg, jcs4.x - 2.5F, jcs4.y - 2.5F, jcs4.w + 5.0F, jcs4.h + 5.0F, f3 + 2.5F, 1.0F, Colors.withAlpha(16777215, i));
            if (jcs4 == jcs3) {
               drawElementHint(arg, jcs4, f2, jcs4 == resizeTarget);
            }
         }
      }

      if (draggedElement != null) {
         int i2 = ThemeManager.accent(170);
         float f4 = 1.0F / g;
         if (!Float.isNaN(guideX)) {
            Draw2D.rect(arg, guideX - f4 * 0.5F, 0.0F, f4, arg.guiHeight(), i2);
         }

         if (!Float.isNaN(guideY)) {
            Draw2D.rect(arg, 0.0F, guideY - f4 * 0.5F, arg.guiWidth(), f4, i2);
         }
      }
   }

   private static void drawElementHint(GuiGraphics arg, HudElement arg2, float f, boolean bl) {
      String text = bl
         ? Math.round(arg2.size * 100.0F) + "%"
         : (
            arg2.size != 1.0F
               ? Math.round(arg2.size * 100.0F)
                  + Localization.s("%  ·  right drag: size", "%  ·  ПКМ: размер")
               : Localization.s("Right drag: size", "ПКМ + тянуть: размер")
         );
      float f2 = SMALL.width(text) + 10.0F;
      float f3 = 11.0F;
      Minecraft client = Minecraft.getInstance();
      float f4 = client.getWindow().getGuiScaledWidth();
      float f5 = Math.max(2.0F, Math.min(f4 - f2 - 2.0F, arg2.x + (arg2.w - f2) * 0.5F));
      boolean flag = arg2.y < f3 + 8.0F;
      float f6 = flag ? arg2.y + arg2.h + 5.0F : arg2.y - f3 - 5.0F;
      Draw2D.pushAlpha(f);
      Draw2D.round(arg, f5, f6, f2, f3, Math.min(f3 * 0.5F, ThemeManager.r(5.5F)), bl ? ThemeManager.accent() : Colors.withAlpha(ThemeManager.window, 210));
      SMALL.drawCentered(arg, text, f5 + f2 * 0.5F, SMALL.centerTop(f6 + f3 * 0.5F), bl ? ThemeManager.onAccent() : ThemeManager.textDim);
      Draw2D.popAlpha();
   }

   private static float measureBossBars(Minecraft arg, float f, float g) {
      bossBarHalfWidth = 0.0F;
      bossBarHeight = 0.0F;
      Map map = bossBarMap(arg);
      if (map != null && !map.isEmpty()) {
         byte b = 12;
         int i = 0;
         float f2 = 91.0F;

         for (Object obj : map.values()) {
            i++;
            if (obj instanceof LerpingBossEvent BossBar) {
               f2 = Math.max(f2, arg.font.width(BossBar.getName()) * 0.5F);
            }

            b += 19;
            if (b >= g / 3.0F) {
               break;
            }
         }

         bossBarHalfWidth = f2 + 4.0F;
         bossBarHeight = 12 + (i - 1) * 19 + 5;
         return bossBarHeight;
      } else {
         return 0.0F;
      }
   }

   private static Map<?, ?> bossBarMap(Minecraft arg) {
      if (!bossBarFailed && arg.gui != null) {
         try {
            BossHealthOverlay bossBarHud = arg.gui.getBossOverlay();
            if (bossBarMapField == null) {
               for (Field field : BossHealthOverlay.class.getDeclaredFields()) {
                  if (!Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType())) {
                     field.setAccessible(true);
                     bossBarMapField = field;
                     break;
                  }
               }

               if (bossBarMapField == null) {
                  throw new IllegalStateException("boss bar map not found");
               }
            }

            return (Map<?, ?>)bossBarMapField.get(bossBarHud);
         } catch (Throwable throwable) {
            bossBarFailed = true;
            JLog.out.println("boss bars unknown, the HUD won't step around them: " + throwable);
            return null;
         }
      } else {
         return null;
      }
   }

   public static float screenHudOverlap(
      float left, float top, float right, float bottom, float screenWidth, float screenHeight
   ) {
      float overlap = 0.0F;
      if (ENABLED.get()) {
         for (HudElement element : ELEMENTS) {
            if (!element.enabled.get()
               || !element.hasContent(false)
               || element.shown.get() <= 0.004F
               || element.w <= 0.5F
               || element.h <= 0.5F) {
               continue;
            }

            overlap += overlapArea(
               left, top, right, bottom, element.x, element.y, element.x + element.w, element.y + element.h
            );
         }
      }

      Minecraft client = Minecraft.getInstance();
      if (client == null
         || client.options == null
         || client.options.hideGui
         || client.player == null
         || client.gui == null
         || screenWidth <= 0.0F
         || screenHeight <= 0.0F) {
         return overlap;
      }

      float[] container = screenContainerBounds(screenWidth, screenHeight);
      if (container != null) {
         overlap += overlapArea(left, top, right, bottom, container[0], container[1], container[2], container[3])
            * CONTAINER_OVERLAP_WEIGHT;
      }

      for (float[] rect : NametagRenderer.screenRects()) {
         overlap += overlapArea(left, top, right, bottom, rect[0], rect[1], rect[2], rect[3])
            * NAMETAG_OVERLAP_WEIGHT;
      }

      return overlap + vanillaHudOverlap(client, left, top, right, bottom, screenWidth, screenHeight);
   }

   public static float[] screenContainerBounds(float screenWidth, float screenHeight) {
      Minecraft client = Minecraft.getInstance();
      if (client == null
         || client.options == null
         || client.options.hideGui
         || !(client.screen instanceof AbstractContainerScreen<?> container)
         || screenWidth <= 0.0F
         || screenHeight <= 0.0F) {
         return null;
      }

      int left = MappedFieldAccess.getInt(containerLeftPos, container, Integer.MIN_VALUE);
      int top = MappedFieldAccess.getInt(containerTopPos, container, Integer.MIN_VALUE);
      int imageWidth = MappedFieldAccess.getInt(containerImageWidth, container, 0);
      int imageHeight = MappedFieldAccess.getInt(containerImageHeight, container, 0);
      if (left == Integer.MIN_VALUE || top == Integer.MIN_VALUE || imageWidth <= 0 || imageHeight <= 0) {
         return null;
      }

      float leftEdge = left;
      float topEdge = top;
      float rightEdge = left + imageWidth;
      float bottomEdge = top + imageHeight;

      if (container instanceof AbstractRecipeBookScreen<?>) {
         Object recipeBook = fieldValue(recipeBookField, container);
         if (recipeBook instanceof RecipeBookComponent component && component.isVisible()) {
            int guiWidth = Math.round(screenWidth);
            int guiHeight = Math.round(screenHeight);
            int xOffset = MappedFieldAccess.getInt(recipeBookXOffset, component, guiWidth < 379 ? 0 : 86);
            float bookLeft = (guiWidth - 147) / 2 - xOffset;
            float bookTop = (guiHeight - 166) / 2;
            leftEdge = Math.min(leftEdge, bookLeft);
            topEdge = Math.min(topEdge, bookTop);
            rightEdge = Math.max(rightEdge, bookLeft + 147.0F);
            bottomEdge = Math.max(bottomEdge, bookTop + 166.0F);
         }
      }

      if (container instanceof CreativeModeInventoryScreen) {
         topEdge -= 32.0F;
         bottomEdge += 32.0F;
      }

      if (client.player != null && container.showsActiveEffects() && !client.player.getActiveEffects().isEmpty()) {
         float effectsLeft = left + imageWidth + 2.0F;
         float available = screenWidth - effectsLeft;
         if (available >= 32.0F) {
            float effectsWidth = available >= 120.0F ? available - 7.0F : 32.0F;
            int count = client.player.getActiveEffects().size();
            float rowHeight = count > 5 ? 132 / (count - 1) : 33.0F;
            rightEdge = Math.max(rightEdge, effectsLeft + effectsWidth);
            bottomEdge = Math.max(bottomEdge, top + count * rowHeight);
         }
      }

      float clippedLeft = Math.max(0.0F, leftEdge);
      float clippedTop = Math.max(0.0F, topEdge);
      float clippedRight = Math.min(screenWidth, rightEdge);
      float clippedBottom = Math.min(screenHeight, bottomEdge);
      return clippedRight > clippedLeft && clippedBottom > clippedTop
         ? new float[]{clippedLeft, clippedTop, clippedRight, clippedBottom}
         : null;
   }

   private static float vanillaHudOverlap(
      Minecraft client,
      float left,
      float top,
      float right,
      float bottom,
      float screenWidth,
      float screenHeight
   ) {
      float overlap = 0.0F;
      LocalPlayer player = client.player;
      float centerX = screenWidth * 0.5F;
      float centerY = screenHeight * 0.5F;

      // Hotbar, offhand slot, status bars and attack indicators.
      float hotbarHalf = 97.0F;
      if (!player.getOffhandItem().isEmpty()) {
         hotbarHalf += 29.0F;
      }

      overlap += overlapArea(
         left,
         top,
         right,
         bottom,
         centerX - hotbarHalf,
         Math.max(0.0F, screenHeight - 64.0F),
         centerX + hotbarHalf,
         screenHeight
      );

      // Vanilla crosshair and its attack indicator.
      if (client.options.getCameraType().isFirstPerson()) {
         overlap += overlapArea(
            left, top, right, bottom, centerX - 20.0F, centerY - 20.0F, centerX + 20.0F, centerY + 28.0F
         );
      }

      // Action bar message above the hotbar.
      Object overlayObj = fieldValue(guiOverlayMessage, client.gui);
      int overlayTime = MappedFieldAccess.getInt(guiOverlayMessageTime, client.gui, 0);
      if (overlayObj instanceof Component overlay && overlayTime > 0) {
         float half = client.font.width(overlay) * 0.5F + 6.0F;
         overlap += overlapArea(
            left,
            top,
            right,
            bottom,
            centerX - half,
            Math.max(0.0F, screenHeight - 76.0F),
            centerX + half,
            Math.max(0.0F, screenHeight - 55.0F)
         );
      }

      // Selected item name above the hotbar.
      int highlightTimer = MappedFieldAccess.getInt(guiToolHighlightTimer, client.gui, 0);
      if (highlightTimer > 0) {
         Object highlightObj = fieldValue(guiLastToolHighlight, client.gui);
         if (highlightObj instanceof ItemStack stack && !stack.isEmpty()) {
            float textWidth = client.font.width(stack.getHoverName());
            float x = (screenWidth - textWidth) * 0.5F;
            float y = screenHeight - 59.0F;
            if (client.gameMode != null && !client.gameMode.canHurtPlayer()) {
               y += 14.0F;
            }

            overlap += overlapArea(left, top, right, bottom, x - 4.0F, y - 3.0F, x + textWidth + 4.0F, y + 12.0F);
         }
      }

      // Vanilla title and subtitle overlay.
      int titleTime = MappedFieldAccess.getInt(guiTitleTime, client.gui, 0);
      if (titleTime > 0) {
         Object titleObj = fieldValue(guiTitle, client.gui);
         if (titleObj instanceof Component title) {
            float half = client.font.width(title) * 2.0F + 10.0F;
            overlap += overlapArea(
               left, top, right, bottom, centerX - half, Math.max(0.0F, centerY - 54.0F), centerX + half, centerY + 2.0F
            );
         }

         Object subtitleObj = fieldValue(guiSubtitle, client.gui);
         if (subtitleObj instanceof Component subtitle) {
            float half = client.font.width(subtitle) + 10.0F;
            overlap += overlapArea(
               left, top, right, bottom, centerX - half, centerY + 2.0F, centerX + half, centerY + 30.0F
            );
         }
      }

      // Chat messages in the bottom-left corner.
      if (client.options.chatVisibility().get() != ChatVisiblity.HIDDEN) {
         Object chatObj = fieldValue(chatTrimmedMessages, client.gui.getChat());
         if (chatObj instanceof List<?> lines && !lines.isEmpty()) {
            int visibleLines = 0;
            int guiTicks = client.gui.getGuiTicks();
            boolean chatFocused = client.screen instanceof ChatScreen;
            for (Object lineObj : lines) {
               if (!(lineObj instanceof GuiMessage.Line line)) {
                  continue;
               }

               if (chatFocused || guiTicks - line.addedTime() < 200) {
                  visibleLines++;
                  if (visibleLines >= 60) {
                     break;
                  }
               }
            }

            if (visibleLines > 0) {
               double chatScale = client.options.chatScale().get();
               double widthSetting = client.options.chatWidth().get();
               double lineSpacing = client.options.chatLineSpacing().get();
               float chatWidth = (float)Math.ceil(Math.floor(widthSetting * 280.0D + 40.0D) / Math.max(0.1D, chatScale));
               float lineHeight = (float)Math.round(9.0D * (1.0D + lineSpacing));
               float chatHeight = Math.min(
                  screenHeight * 0.65F, visibleLines * lineHeight * (float)Math.max(0.1D, chatScale) + 10.0F
               );
               float chatTop = Math.max(0.0F, screenHeight - 40.0F - chatHeight);
               float chatBottom = Math.max(0.0F, screenHeight - 28.0F);
               overlap += overlapArea(
                  left, top, right, bottom, 0.0F, chatTop, Math.min(screenWidth, chatWidth + 8.0F), chatBottom
               );
            }
         }
      }

      // Scoreboard sidebar on the right side.
      if (client.level != null && !NoRender.hidesScoreboard()) {
         Scoreboard scoreboard = client.level.getScoreboard();
         Objective objective = null;
         PlayerTeam team = scoreboard.getPlayersTeam(player.getScoreboardName());
         if (team != null) {
            DisplaySlot slot = DisplaySlot.teamColorToSlot(team.getColor());
            if (slot != null) {
               objective = scoreboard.getDisplayObjective(slot);
            }
         }

         if (objective == null) {
            objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
         }

         if (objective != null) {
            List<PlayerScoreEntry> entries = scoreboard.listPlayerScores(objective)
               .stream()
               .filter(entry -> !entry.isHidden())
               .sorted(SCORE_ORDER)
               .limit(15L)
               .toList();
            NumberFormat numberFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
            int colonWidth = client.font.width(": ");
            int boardWidth = client.font.width(NameProtect.protect(objective.getDisplayName()));
            for (PlayerScoreEntry entry : entries) {
               Component name = NameProtect.protect(
                  PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName())
               );
               Component score = NameProtect.protect(entry.formatValue(numberFormat));
               int scoreWidth = client.font.width(score);
               boardWidth = Math.max(
                  boardWidth, client.font.width(name) + (scoreWidth > 0 ? colonWidth + scoreWidth : 0)
               );
            }

            int guiWidth = Math.round(screenWidth);
            int guiHeight = Math.round(screenHeight);
            int count = entries.size();
            int boardMid = guiHeight / 2 + count * 9 / 3;
            float boardLeft = Math.max(0.0F, guiWidth - boardWidth - 5.0F);
            float boardRight = Math.max(0.0F, guiWidth - 1.0F);
            float boardTop = Math.max(0.0F, boardMid - count * 9 - 10.0F);
            float boardBottom = Math.min(screenHeight, boardMid);
            overlap += overlapArea(left, top, right, bottom, boardLeft, boardTop, boardRight, boardBottom);
         }
      }

      // Boss bars at the top of the screen.
      if (!NoRender.hidesBossBar()) {
         Map<?, ?> bossBars = bossBarMap(client);
         if (bossBars != null && !bossBars.isEmpty()) {
            int index = 0;
            for (Object obj : bossBars.values()) {
               if (!(obj instanceof LerpingBossEvent bar)) {
                  continue;
               }

               float barY = 12.0F + index * 19.0F;
               float half = Math.max(91.0F, client.font.width(bar.getName()) * 0.5F) + 4.0F;
               overlap += overlapArea(
                  left,
                  top,
                  right,
                  bottom,
                  centerX - half,
                  Math.max(0.0F, barY - 10.0F),
                  centerX + half,
                  Math.min(screenHeight, barY + 14.0F)
               );
               index++;
               if (barY >= screenHeight / 3.0F) {
                  break;
               }
            }
         }
      }

      // Active status effect icons in the top-right corner.
      if (!PotionsHud.hidesVanilla() && !NoRender.hidesEffectIcons()) {
         Collection<MobEffectInstance> effects = player.getActiveEffects();
         if (!effects.isEmpty() && (client.screen == null || !client.screen.showsActiveEffects())) {
            int beneficial = 0;
            int harmful = 0;
            for (MobEffectInstance effect : effects) {
               if (effect.showIcon()) {
                  if (effect.getEffect().value().isBeneficial()) {
                     beneficial++;
                  } else {
                     harmful++;
                  }
               }
            }

            if (beneficial > 0 || harmful > 0) {
               float effectWidth = 25.0F * Math.max(beneficial, harmful) + 4.0F;
               float effectTop = client.isDemo() ? 15.0F : 0.0F;
               float effectBottom = effectTop + (harmful > 0 ? 52.0F : 26.0F);
               overlap += overlapArea(
                  left,
                  top,
                  right,
                  bottom,
                  Math.max(0.0F, screenWidth - effectWidth),
                  effectTop,
                  screenWidth,
                  Math.min(screenHeight, effectBottom)
               );
            }
         }
      }

      // Player tab list while its key is held.
      if (client.options.keyPlayerList.isDown()) {
         float tabHalf = Math.min(screenWidth * 0.45F, 200.0F);
         float tabBottom = Math.min(screenHeight * 0.6F, 240.0F);
         overlap += overlapArea(left, top, right, bottom, centerX - tabHalf, 0.0F, centerX + tabHalf, tabBottom);
      }

      // Sound subtitles / captions in the bottom-right corner.
      if (client.options.showSubtitles().get()) {
         overlap += overlapArea(
            left,
            top,
            right,
            bottom,
            screenWidth * 0.6F,
            screenHeight * 0.65F,
            screenWidth,
            screenHeight
         );
      }

      return overlap;
   }

   private static Object fieldValue(Field field, Object target) {
      if (field == null || target == null) {
         return null;
      }

      try {
         return field.get(target);
      } catch (RuntimeException | IllegalAccessException illegalAccessException) {
         return null;
      }
   }

   private static float overlapArea(
      float left, float top, float right, float bottom, float otherLeft, float otherTop, float otherRight, float otherBottom
   ) {
      float width = Math.min(right, otherRight) - Math.max(left, otherLeft);
      float height = Math.min(bottom, otherBottom) - Math.max(top, otherTop);
      return width > 0.0F && height > 0.0F ? width * height : 0.0F;
   }

   private static float bossBarPush(HudElement arg, float f, float g) {
      if (!(g <= 0.0F) && arg.ay == 0) {
         float f2 = f * 0.5F;
         return !(arg.x > f2 + bossBarHalfWidth) && !(arg.x + arg.w < f2 - bossBarHalfWidth) ? Math.max(0.0F, g + 5.0F - arg.y) : 0.0F;
      } else {
         return 0.0F;
      }
   }

   public static boolean mouseClicked(double d, double e, int i) {
      if (!ENABLED.get()) {
         return false;
      } else {
         HudElement jcs2 = at((float)d, (float)e);
         if (jcs2 == null) {
            return false;
         } else if (jcs2.mouseClicked((float)((d - jcs2.x) / jcs2.scale), (float)((e - jcs2.y) / jcs2.scale), i)) {
            return true;
         } else {
            if (i == 0) {
               draggedElement = jcs2;
               dragOffsetX = (float)d - jcs2.x;
               dragOffsetY = (float)e - jcs2.y;
               jcs2.push.set(0.0F);
            } else if (i == 1) {
               startResize(jcs2, (float)d, (float)e);
            }

            return true;
         }
      }
   }

   public static void startResize(HudElement arg, float f, float g) {
      resizeTarget = arg;
      resizeStartSize = arg.size;
      float f2 = arg.x + arg.pivotX();
      float f3 = arg.y + arg.pivotY();
      resizeStartDistance = Math.max(Math.max(arg.w, arg.h) * 0.35F, (float)Math.hypot(f - f2, g - f3));
   }

   public static void resize(float f, float g, boolean bl) {
      HudElement jcs2 = resizeTarget;
      float f2 = jcs2.x + jcs2.pivotX();
      float f3 = jcs2.y + jcs2.pivotY();
      float f4 = (float)Math.hypot(f - f2, g - f3);
      float f5 = resizeStartSize * f4 / resizeStartDistance;
      f5 = Math.max(0.5F, Math.min(2.0F, Math.round(f5 * 100.0F) / 100.0F));
      if (!bl && Math.abs(f5 - 1.0F) < 0.04F) {
         f5 = 1.0F;
      }

      jcs2.size = f5;
   }

   public static HudElement resizing() {
      return resizeTarget;
   }

   public static void endResize() {
      resizeTarget = null;
   }

   public static boolean mouseDragged(double d, double e) {
      if (resizeTarget != null) {
         Minecraft client2 = Minecraft.getInstance();
         resize((float)d, (float)e, InputConstants.isKeyDown(client2.getWindow(), 342) || InputConstants.isKeyDown(client2.getWindow(), 346));
         return true;
      } else if (draggedElement == null) {
         return false;
      } else {
         Minecraft client = Minecraft.getInstance();
         float f = client.getWindow().getGuiScaledWidth();
         float f2 = client.getWindow().getGuiScaledHeight();
         boolean flag = InputConstants.isKeyDown(client.getWindow(), 342) || InputConstants.isKeyDown(client.getWindow(), 346);
         float[] fs = drag(draggedElement, (float)d - dragOffsetX, (float)e - dragOffsetY, f, f2, flag);
         guideX = fs[0];
         guideY = fs[1];
         return true;
      }
   }

   public static boolean mouseReleased() {
      if (resizeTarget != null) {
         resizeTarget = null;
         MenuSettingsStore.saveLater();
         return true;
      } else if (draggedElement == null) {
         return false;
      } else {
         draggedElement = null;
         guideX = Float.NaN;
         guideY = Float.NaN;
         MenuSettingsStore.saveLater();
         return true;
      }
   }

   public static float[] drag(HudElement arg, float f, float g, float h, float i, boolean bl) {
      float f2 = Float.NaN;
      float f3 = Float.NaN;
      if (!bl) {
         float[] fs = nearestSnap(arg, f, arg.w, h, true);
         f = fs[0];
         f2 = fs[1];
         float[] fs2 = nearestSnap(arg, g, arg.h, i, false);
         g = fs2[0];
         f3 = fs2[1];
      }

      f = Math.max(0.0F, Math.min(h - arg.w, f));
      g = Math.max(0.0F, Math.min(i - arg.h, g));
      arg.moveTo(f, g, h, i);
      return new float[]{f2, f3};
   }

   private static float[] nearestSnap(HudElement arg, float f, float g, float h, boolean bl) {
      ArrayList<float[]> list = new ArrayList<>();
      list.add(new float[]{4.0F, 4.0F});
      list.add(new float[]{(h - g) * 0.5F, h * 0.5F});
      list.add(new float[]{h - g - 4.0F, h - 4.0F});

      for (HudElement jcs2 : ELEMENTS) {
         if (jcs2 != arg && !(jcs2.w <= 0.0F)) {
            float f2 = bl ? jcs2.x : jcs2.y;
            float f3 = bl ? jcs2.w : jcs2.h;
            list.add(new float[]{f2, f2});
            list.add(new float[]{f2 + f3 - g, f2 + f3});
            list.add(new float[]{f2 + (f3 - g) * 0.5F, f2 + f3 * 0.5F});
            list.add(new float[]{f2 + f3 + 4.0F, f2 + f3 + 4.0F});
            list.add(new float[]{f2 - g - 4.0F, f2 - 4.0F});
         }
      }

      float f5 = 4.0F;
      float[] fs = new float[]{f, Float.NaN};

      for (float[] fs2 : list) {
         float f4 = Math.abs(fs2[0] - f);
         if (f4 < f5) {
            f5 = f4;
            fs = new float[]{fs2[0], fs2[1]};
         }
      }

      return fs;
   }

   static HudElement at(float f, float g) {
      for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
         HudElement jcs2 = ELEMENTS.get(i);
         if (jcs2.w > 0.0F && f >= jcs2.x - 2.0F && f < jcs2.x + jcs2.w + 2.0F && g >= jcs2.y - 2.0F && g < jcs2.y + jcs2.h + 2.0F) {
            return jcs2;
         }
      }

      return null;
   }

   static boolean pointer() {
      return pointerActive;
   }

   static float localMouseX(HudElement arg) {
      return pointerActive ? (pointerX - arg.x) / arg.scale : -1000.0F;
   }

   static float localMouseY(HudElement arg) {
      return pointerActive ? (pointerY - arg.y) / arg.scale : -1000.0F;
   }

   static void chip(GuiGraphics arg, float f, float g, float h, float i, float j) {
      float f2 = (float)OPACITY.get();
      int i2 = Colors.withAlpha(ThemeManager.window, Math.round(255.0F * Math.min(1.0F, f2 * 0.55F)));
      if (glassCapture == null || !Draw2D.glass(arg, glassCapture, f, g, h, i, j, i2, 1.0F)) {
         Draw2D.round(arg, f, g, h, i, j, ThemeManager.hudFill(f2 * 0.6F));
      }

      Draw2D.outline(arg, f, g, h, i, j, 1.0F, ThemeManager.hudEdge());
   }

   public static void panel(GuiGraphics arg, float f, float g, float h) {
      float f2 = ThemeManager.lightness();
      PanelEffects.shadow(arg, 0.0F, 0.0F, f, g, h, 1.4F, f2);
      float f3 = (float)OPACITY.get();
      boolean flag = false;
      if (glassCapture != null) {
         float f4 = Math.max(0.4F, Math.min(1.0F, f3 * ThemeManager.tintScale()));
         int i = GlassTheme.tint(ThemeManager.window, f4);
         flag = GlassTheme.liquid()
            ? Draw2D.liquid(arg, glassCapture, 0.0F, 0.0F, f, g, h, i, 1.0F, GlassTheme.lens(Math.min((float)GlassTheme.EDGE.get(), g * 0.42F)))
            : Draw2D.glass(arg, glassCapture, 0.0F, 0.0F, f, g, h, i, 1.0F);
      }

      if (!flag) {
         Draw2D.round(arg, 0.0F, 0.0F, f, g, h, ThemeManager.hudFill(f3));
      }

      PanelEffects.sheen(arg, 0.0F, 0.0F, f, g, h, 1.0F - 0.7F * f2);
      PanelEffects.rim(arg, 0.0F, 0.0F, f, g, h, f2, flag && GlassTheme.liquid() ? 0.6F : 1.0F);
      if (!flag || !GlassTheme.liquid()) {
         Draw2D.outline(arg, 0.0F, 0.0F, f, g, h, 1.0F, ThemeManager.hudEdge());
      }
   }

   public static void moduleToggled(Module module) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null && (!module.isAction() || module.isEnabled())) {
         WATERMARK.toggled(module);
      }
   }

   public static void alert(String string, String string2, Icons arg, boolean bl) {
      Minecraft client = Minecraft.getInstance();
      if (!client.isSameThread()) {
         client.execute(() -> alert(string, string2, arg, bl));
      } else {
         if (ENABLED.get() && WATERMARK.enabled.get() && WatermarkHud.ALERTS.get()) {
            WATERMARK.alert(string, string2, arg, bl);
         }
      }
   }

   public static void notify(String string, String string2) {
      alert(string, string2, Icons.INFO, true);
   }

   public static void openEditor() {
      Minecraft.getInstance().setScreen(new HudEditorScreen());
   }

   public static void resetLayout() {
      for (HudElement jcs2 : ELEMENTS) {
         jcs2.resetPosition();
      }
   }

   public static Map<String, Setting> persisted() {
      LinkedHashMap map = new LinkedHashMap();
      map.put("hud.enabled", ENABLED);

      for (Setting setting : LOOK) {
         map.put("hud." + settingKey(setting), setting);
      }

      for (HudElement jcs2 : ELEMENTS) {
         map.put("hud." + jcs2.id + ".enabled", jcs2.enabled);

         for (Setting setting2 : jcs2.settings()) {
            map.put("hud." + jcs2.id + "." + settingKey(setting2), setting2);
         }
      }

      return map;
   }

   private static String settingKey(Setting setting) {
      return setting.getName().toLowerCase(Locale.ROOT).replace(' ', '-');
   }

   public static void save(Properties properties) {
      properties.setProperty("hud.layout", String.valueOf(2));

      for (HudElement jcs2 : ELEMENTS) {
         properties.setProperty("hud.pos." + jcs2.id, jcs2.savePosition());
      }
   }

   public static void load(Properties properties) {
      int i;
      try {
         i = Integer.parseInt(properties.getProperty("hud.layout", "1").trim());
      } catch (NumberFormatException numberFormatException) {
         i = 1;
      }

      for (HudElement jcs2 : ELEMENTS) {
         if (i >= 2 || jcs2 != WATERMARK) {
            String text = properties.getProperty("hud.pos." + jcs2.id);
            if (text != null) {
               jcs2.loadPosition(text);
            }
         }
      }
   }

   public static int enabledCount() {
      int i = 0;

      for (HudElement jcs2 : ELEMENTS) {
         if (jcs2.enabled.get()) {
            i++;
         }
      }

      return ENABLED.get() ? i : 0;
   }
}
