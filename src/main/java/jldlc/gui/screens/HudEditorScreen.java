package jldlc.gui.screens;

import jldlc.internal.MenuSettingsStore;
import jldlc.internal.ThemeManager;
import jldlc.internal.HudManager;
import jldlc.internal.HudEditorMenuItem;
import jldlc.internal.HudElement;
import jldlc.internal.Colors;
import jldlc.internal.PanelEffects;
import jldlc.internal.FrameClock;
import jldlc.internal.Draw2D;
import jldlc.internal.SmoothDamp;
import jldlc.internal.EasingFunctions;
import jldlc.internal.TransitionProgress;
import jldlc.internal.Icons;
import jldlc.internal.IconRenderer;
import jldlc.internal.Localization;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;

public final class HudEditorScreen extends Screen {
   private static final float BAR_HEIGHT = 22.0F;
   private static final float ITEM_HEIGHT = 14.0F;
   private final TransitionProgress transition = new TransitionProgress(0.25F, 0.0F);
   private final Map<HudElement, SmoothDamp> elementHover = new IdentityHashMap<>();
   private final Map<String, SmoothDamp> menuHover = new HashMap<>();
   private final List<HudEditorMenuItem> menuItems = new ArrayList<>();
   private float barX;
   private float barY;
   private float barWidth;
   private HudElement draggedElement;
   private HudElement selectedElement;
   private float grabOffsetX;
   private float grabOffsetY;
   private float snapGuideX = Float.NaN;
   private float snapGuideY = Float.NaN;
   private long lastFrame = -1L;
   private float animDelta = 0.016666668F;

   public HudEditorScreen() {
      super(Component.literal("HUD editor"));
   }

   private void observeFrame(GuiGraphics arg) {
      FrameClock.observe(arg);
      if (FrameClock.frame() != this.lastFrame) {
         this.lastFrame = FrameClock.frame();
         this.animDelta = FrameClock.delta() * (float)ThemeManager.ANIMATION.get();
         this.transition.update(this.animDelta);
      }
   }

   public void renderBackground(GuiGraphics arg, int i, int j, float f) {
      Draw2D.beginFrame();
      this.observeFrame(arg);
      float f2 = EasingFunctions.outCubic(this.transition.linear());
      Draw2D.rect(arg, 0.0F, 0.0F, this.width, this.height, Colors.withAlpha(0, Math.round(80.0F * f2)));
      float f3 = this.minecraft != null ? Math.max(1, this.minecraft.getWindow().getGuiScale()) : 2.0F;
      float f4 = 1.0F / f3;
      int i2 = Colors.withAlpha(16777215, Math.round(9.0F * f2));

      for (float f5 = this.width * 0.5F % 24.0F; f5 < this.width; f5 += 24.0F) {
         Draw2D.rect(arg, f5, 0.0F, f4, this.height, i2);
      }

      for (float f6 = this.height * 0.5F % 24.0F; f6 < this.height; f6 += 24.0F) {
         Draw2D.rect(arg, 0.0F, f6, this.width, f4, i2);
      }

      int i3 = ThemeManager.accent(Math.round(40.0F * f2));
      Draw2D.rect(arg, this.width * 0.5F, 0.0F, f4, this.height, i3);
      Draw2D.rect(arg, 0.0F, this.height * 0.5F, this.width, f4, i3);
      HudManager.renderEditor(arg);
   }

   public void render(GuiGraphics arg, int i, int j, float f) {
      this.observeFrame(arg);
      float f2 = EasingFunctions.outCubic(this.transition.linear());
      Draw2D.pushAlpha(f2);

      try {
         this.drawElementOutlines(arg, i, j);
         this.drawSnapGuides(arg);
         this.drawMenuBar(arg, i, j);
      } finally {
         Draw2D.popAlpha();
      }
   }

   private void drawElementOutlines(GuiGraphics arg, float f, float g) {
      HudElement jcs2 = this.draggedElement != null ? this.draggedElement : (HudManager.resizing() != null ? HudManager.resizing() : this.elementAt(f, g));

      for (HudElement jcs3 : HudManager.ELEMENTS) {
         float f2 = this.elementHover.computeIfAbsent(jcs3, argx -> new SmoothDamp(16.0F)).step(jcs3 == jcs2, this.animDelta);
         if (!(jcs3.w <= 0.0F)) {
            float f3 = ThemeManager.r(8.0F);
            Draw2D.outline(arg, jcs3.x - 2.5F, jcs3.y - 2.5F, jcs3.w + 5.0F, jcs3.h + 5.0F, f3, 1.0F, ThemeManager.accent(Math.round(100.0F + 130.0F * f2)));
            if (f2 > 0.01F) {
               Draw2D.round(arg, jcs3.x - 2.5F, jcs3.y - 2.5F, jcs3.w + 5.0F, jcs3.h + 5.0F, f3, ThemeManager.accent(Math.round(18.0F * f2)));
               String text = Localization.t(jcs3.name)
                  + "  ·  "
                  + (jcs3 != HudManager.resizing() && jcs3.size == 1.0F ? anchorText(jcs3) : Math.round(jcs3.size * 100.0F) + "%");
               float f4 = HudManager.SMALL.width(text) + 10.0F;
               float f5 = Math.max(2.0F, Math.min(this.width - f4 - 2.0F, jcs3.x + (jcs3.w - f4) * 0.5F));
               boolean flag = jcs3.y < 16.0F;
               float f6 = flag ? jcs3.y + jcs3.h + 5.0F : jcs3.y - 16.0F;
               Draw2D.pushAlpha(f2);
               Draw2D.round(arg, f5, f6, f4, 11.0F, Math.min(5.5F, ThemeManager.r(5.5F)), ThemeManager.accent());
               HudManager.SMALL.drawCentered(arg, text, f5 + f4 * 0.5F, HudManager.SMALL.centerTop(f6 + 5.5F), ThemeManager.onAccent());
               Draw2D.popAlpha();
            }
         }
      }
   }

   private void drawSnapGuides(GuiGraphics arg) {
      if (this.draggedElement != null) {
         float f = this.minecraft != null ? Math.max(1, this.minecraft.getWindow().getGuiScale()) : 2.0F;
         int i = ThemeManager.accent(200);
         if (!Float.isNaN(this.snapGuideX)) {
            Draw2D.rect(arg, this.snapGuideX - 0.5F / f, 0.0F, 1.0F / f * 1.5F, this.height, i);
         }

         if (!Float.isNaN(this.snapGuideY)) {
            Draw2D.rect(arg, 0.0F, this.snapGuideY - 0.5F / f, this.width, 1.0F / f * 1.5F, i);
         }
      }
   }

   private void drawMenuBar(GuiGraphics arg, float f, float g) {
      this.menuItems.clear();
      float f2 = 9.0F;
      String text2 = Localization.s("HUD editor", "Редактор HUD");
      float f3 = 13.0F + HudManager.HEAD.width(text2);
      f2 += f3 + 10.0F;

      for (HudElement jcs2 : HudManager.ELEMENTS) {
         float f4 = HudManager.TEXT.width(Localization.t(jcs2.name)) + 17.0F;
         this.menuItems.add(new HudEditorMenuItem(jcs2.name, null, jcs2.enabled::toggle, jcs2, f2, f4));
         f2 += f4 + 4.0F;
      }

      f2 += 6.0F;
      float f11 = HudManager.TEXT.width(Localization.t("Reset")) + 22.0F;
      this.menuItems.add(new HudEditorMenuItem("Reset", Icons.RESET, HudManager::resetLayout, null, f2, f11));
      f2 += f11 + 4.0F;
      float f12 = HudManager.TEXT.width(Localization.t("Done")) + 22.0F;
      this.menuItems.add(new HudEditorMenuItem("Done", Icons.CHECK, this::onClose, null, f2, f12));
      f2 += f12 + 9.0F;
      this.barWidth = f2;
      this.barX = Math.round((this.width - this.barWidth) * 0.5F);
      float f13 = (1.0F - EasingFunctions.outCubic(this.transition.linear())) * 12.0F;
      this.barY = this.height - 22.0F - 12.0F + f13;
      arg.pose().pushMatrix();
      arg.pose().translate(this.barX, this.barY);
      HudManager.panel(arg, this.barWidth, 22.0F, Math.min(11.0F, ThemeManager.r(9.0F)));
      float f5 = 11.0F;
      IconRenderer.draw(arg, Icons.MOVE, 13.5F, f5, 8.5F, ThemeManager.accent());
      HudManager.HEAD.draw(arg, text2, 22.0F, HudManager.HEAD.centerTop(f5), ThemeManager.text);
      Draw2D.rect(arg, 9.0F + f3 + 4.0F, f5 - 5.0F, 1.0F, 10.0F, Colors.mulAlpha(ThemeManager.textMuted, 0.4F));
      float f6 = f - this.barX;
      float f7 = g - this.barY;

      for (HudEditorMenuItem jbj2 : this.menuItems) {
         float f8 = this.menuHover
            .computeIfAbsent(jbj2.jbk, string -> new SmoothDamp(16.0F))
            .step(f6 >= jbj2.jbo && f6 < jbj2.jbo + jbj2.jbp && Math.abs(f7 - f5) < 7.0F, this.animDelta);
         float f9 = Math.min(7.0F, ThemeManager.r(5.0F));
         float f10 = f5 - 7.0F;
         boolean flag = jbj2.jbk.equals("Done");
         if (flag) {
            Draw2D.round(arg, jbj2.jbo, f10, jbj2.jbp, 14.0F, f9, Colors.lerp(ThemeManager.accent(), -1, 0.1F * f8));
            PanelEffects.sheen(arg, jbj2.jbo, f10, jbj2.jbp, 14.0F, f9, 1.6F);
         } else {
            Draw2D.round(arg, jbj2.jbo, f10, jbj2.jbp, 14.0F, f9, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, f8));
            PanelEffects.rim(arg, jbj2.jbo, f10, jbj2.jbp, 14.0F, f9, ThemeManager.lightness(), 0.6F + 0.4F * f8);
         }

         int i = flag ? ThemeManager.onAccent() : Colors.lerp(ThemeManager.textDim, ThemeManager.text, f8);
         if (jbj2.jbn != null) {
            boolean flag2 = jbj2.jbn.enabled.get();
            Draw2D.circle(arg, jbj2.jbo + 7.0F, f5, 2.0F, flag2 ? ThemeManager.accent() : Colors.mulAlpha(ThemeManager.textMuted, 0.6F));
            HudManager.TEXT.draw(arg, Localization.t(jbj2.jbk), jbj2.jbo + 12.0F, HudManager.TEXT.centerTop(f5), flag2 ? ThemeManager.text : Colors.mulAlpha(i, 0.7F));
         } else {
            IconRenderer.draw(arg, jbj2.jbl, jbj2.jbo + 9.0F, f5, 7.0F, i);
            HudManager.TEXT.draw(arg, Localization.t(jbj2.jbk), jbj2.jbo + 15.0F, HudManager.TEXT.centerTop(f5), i);
         }
      }

      arg.pose().popMatrix();
      String text3 = Localization.s(
         "Drag to move  ·  Right drag: size  ·  Alt: no snapping  ·  Double click: default  ·  Arrows nudge",
         "Тащите — двигать  ·  ПКМ — размер  ·  Alt — без привязки  ·  Двойной клик — по умолчанию  ·  Стрелки — сдвиг"
      );
      HudManager.SMALL.drawCentered(arg, text3, this.width * 0.5F, HudManager.SMALL.centerTop(this.barY - 7.0F), Colors.withAlpha(16777215, 150));
   }

   private static String anchorText(HudElement arg) {
      String text = arg.ay == 0
         ? Localization.s("top", "сверху")
         : (
            arg.ay == 1
               ? Localization.s("middle", "по центру")
               : Localization.s("bottom", "снизу")
         );
      String text2 = arg.ax == 0
         ? Localization.s("left", "слева")
         : (
            arg.ax == 1
               ? Localization.s("centre", "по центру")
               : Localization.s("right", "справа")
         );
      return arg.ax == 1 && arg.ay == 1
         ? Localization.s("centre", "по центру")
         : text + " " + text2;
   }

   private HudElement elementAt(double d, double e) {
      for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
         HudElement jcs2 = HudManager.ELEMENTS.get(i);
         if (jcs2.w > 0.0F && d >= jcs2.x - 2.0F && d < jcs2.x + jcs2.w + 2.0F && e >= jcs2.y - 2.0F && e < jcs2.y + jcs2.h + 2.0F) {
            return jcs2;
         }
      }

      return null;
   }

   public boolean mouseClicked(MouseButtonEvent arg, boolean bl) {
      double d = arg.x();
      double d2 = arg.y();
      if (arg.button() == 1) {
         HudElement jcs3 = this.elementAt(d, d2);
         if (jcs3 != null) {
            this.selectedElement = jcs3;
            HudManager.startResize(jcs3, (float)d, (float)d2);
         }

         return true;
      } else if (arg.button() != 0) {
         return true;
      } else if (d >= this.barX && d < this.barX + this.barWidth && d2 >= this.barY && d2 < this.barY + 22.0F) {
         for (HudEditorMenuItem jbj2 : this.menuItems) {
            if (d - this.barX >= jbj2.jbo && d - this.barX < jbj2.jbo + jbj2.jbp) {
               jbj2.jbm.run();
               return true;
            }
         }

         return true;
      } else {
         HudElement jcs2 = this.elementAt(d, d2);
         if (jcs2 != null) {
            this.selectedElement = jcs2;
            if (bl) {
               jcs2.resetPosition();
               return true;
            }

            this.draggedElement = jcs2;
            this.grabOffsetX = (float)d - jcs2.x;
            this.grabOffsetY = (float)d2 - jcs2.y;
            jcs2.push.set(0.0F);
         }

         return true;
      }
   }

   public boolean mouseDragged(MouseButtonEvent arg, double d, double e) {
      boolean flag = this.minecraft != null
         && (InputConstants.isKeyDown(this.minecraft.getWindow(), 342) || InputConstants.isKeyDown(this.minecraft.getWindow(), 346));
      if (HudManager.resizing() != null) {
         HudManager.resize((float)arg.x(), (float)arg.y(), flag);
         return true;
      } else if (this.draggedElement == null) {
         return true;
      } else {
         float[] fs = HudManager.drag(this.draggedElement, (float)arg.x() - this.grabOffsetX, (float)arg.y() - this.grabOffsetY, this.width, this.height, flag);
         this.snapGuideX = fs[0];
         this.snapGuideY = fs[1];
         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent arg) {
      HudManager.endResize();
      this.draggedElement = null;
      this.snapGuideX = Float.NaN;
      this.snapGuideY = Float.NaN;
      return true;
   }

   public boolean keyPressed(KeyEvent arg) {
      int i = arg.key();
      if (i == 256) {
         this.onClose();
         return true;
      } else {
         if (this.selectedElement != null && this.selectedElement.w > 0.0F) {
            float f = (arg.modifiers() & 1) != 0 ? 5.0F : 1.0F;
            float f2 = i == 263 ? -f : (i == 262 ? f : 0.0F);
            float f3 = i == 265 ? -f : (i == 264 ? f : 0.0F);
            if (f2 != 0.0F || f3 != 0.0F) {
               this.selectedElement
                  .moveTo(
                     Math.max(0.0F, Math.min(this.width - this.selectedElement.w, this.selectedElement.x + f2)),
                     Math.max(0.0F, Math.min(this.height - this.selectedElement.h, this.selectedElement.y + f3)),
                     this.width,
                     this.height
                  );
               return true;
            }
         }

         return true;
      }
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(new ClickGuiScreen());
      }
   }

   public void removed() {
      MenuSettingsStore.saveLater();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
