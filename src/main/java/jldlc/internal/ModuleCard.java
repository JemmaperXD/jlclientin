package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.Setting;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import jldlc.modules.Module;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class ModuleCard {
   private static final float hjh = 10.0F;
   private static final float hji = 27.0F;
   private static final FontFace BADGE_FONT = FontRegistry.bold(5.5F);
   private static final String hjk = "VIP";
   private static final int hjl = -14003;
   private static final int hjm = -1013204;
   private static final int hjn = -14018301;
   private static final boolean COLLAPSED_BY_DEFAULT = !Boolean.getBoolean("jldlc.selftest");
   public final Module module;
   public final String title;
   private final String plainDescription;
   public final List<SettingWidget> rows = new ArrayList<>();
   private BoolSetting toggleSetting;
   private final KeybindTarget binding;
   private final SmoothDamp hoverAnim = new SmoothDamp(14.0F);
   private final SmoothDamp enabledAnim;
   private final SmoothDamp unfoldAnim = new SmoothDamp(13.0F, 1.0F);
   private final SmoothDamp bindHoverAnim = new SmoothDamp(16.0F);
   private final SmoothDamp bindingAnim = new SmoothDamp(14.0F);
   private final SmoothDamp lockPulseAnim = new SmoothDamp(7.0F);
   private boolean collapsed;
   private float bindChipX;
   private float bindChipWidth;
   public float x;
   public float y;
   public float w;
   public int column;
   public int home = -1;
   public boolean wide;

   public ModuleCard(Module module) {
      this.module = module;
      this.title = module.getDisplayName();
      this.plainDescription = null;
      this.enabledAnim = new SmoothDamp(12.0F, module.isEnabled() ? 1.0F : 0.0F);
      this.binding = module.isLocked() ? null : new KeybindTarget(module.getDisplayName(), module::getKey, module::setKey, true);
      this.settings(module.getSettings());
      this.collapsed = !this.rows.isEmpty();
      this.unfoldAnim.set(this.collapsed ? 0.0F : 1.0F);
   }

   String shownTitle() {
      return this.module != null ? this.title : Localization.t(this.title);
   }

   public String description() {
      String text = Localization.t(this.module != null ? this.module.getDescription() : (this.plainDescription != null ? this.plainDescription : ""));
      if (this.isMaintenance()) {
         return Localization.s("Under maintenance. ", "Тех. работы. ") + text;
      } else {
         return this.isVip() ? Localization.s("VIP only. ", "Только для VIP. ") + text : text;
      }
   }

   public String searchDescription() {
      return Localization.both(this.module != null ? this.module.getDescription() : this.plainDescription);
   }

   public float headBottom() {
      return this.y + 27.0F;
   }

   public ModuleCard(String string, String string2) {
      this.module = null;
      this.title = string;
      this.plainDescription = string2;
      this.enabledAnim = new SmoothDamp(12.0F, 0.0F);
      this.binding = null;
      this.collapsed = COLLAPSED_BY_DEFAULT;
      this.unfoldAnim.set(this.collapsed ? 0.0F : 1.0F);
   }

   public ModuleCard settings(List<? extends Setting> list) {
      for (Setting setting : list) {
         SettingWidget settingWidget = SettingWidget.of(setting);
         if (settingWidget != null) {
            this.rows.add(settingWidget);
         }
      }

      return this;
   }

   public ModuleCard row(SettingWidget settingWidget) {
      this.rows.add(settingWidget);
      return this;
   }

   public ModuleCard unfolded() {
      this.collapsed = false;
      this.unfoldAnim.set(1.0F);
      return this;
   }

   public ModuleCard toggle(BoolSetting boolSetting) {
      this.toggleSetting = boolSetting;
      this.enabledAnim.set(boolSetting.get() ? 1.0F : 0.0F);
      return this;
   }

   public SettingWidget rowFor(Setting setting) {
      for (SettingWidget settingWidget : this.rows) {
         if (settingWidget.setting == setting) {
            return settingWidget;
         }
      }

      return null;
   }

   public boolean isCollapsed() {
      return this.collapsed && !this.rows.isEmpty();
   }

   public void setCollapsed(boolean bl) {
      this.collapsed = bl && !this.rows.isEmpty();
   }

   private boolean isEnabled() {
      return this.module != null ? this.module.isEnabled() : this.toggleSetting != null && this.toggleSetting.get();
   }

   private boolean canToggle() {
      return this.module != null && !this.module.isLocked() || this.toggleSetting != null;
   }

   private boolean isVip() {
      return this.module != null && this.module.isVip();
   }

   private boolean isMaintenance() {
      return this.module != null && this.module.isMaintenance();
   }

   private boolean isLocked() {
      return this.module != null && this.module.isLocked();
   }

   private float rowsHeight() {
      if (this.rows.isEmpty()) {
         return 0.0F;
      } else {
         float f = 5.0F;

         for (SettingWidget settingWidget : this.rows) {
            f += settingWidget.currentHeight();
         }

         return f + 6.0F;
      }
   }

   private float targetRowsHeight() {
      if (this.rows.isEmpty()) {
         return 0.0F;
      } else {
         float f = 11.0F;

         for (SettingWidget settingWidget : this.rows) {
            f += settingWidget.targetHeight();
         }

         return f;
      }
   }

   public float targetHeight() {
      return 27.0F + (this.collapsed ? 0.0F : this.targetRowsHeight());
   }

   public float height() {
      return 27.0F + this.rowsHeight() * this.unfoldAnim.get();
   }

   public boolean headerHovered(float f, float g) {
      return UiKit.inside(f, g, this.x, this.y, this.w, 27.0F);
   }

   public boolean hovered(float f, float g) {
      return UiKit.inside(f, g, this.x, this.y, this.w, this.height());
   }

   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      boolean flag = clickGuiScreen.canHover();
      float f2 = this.hoverAnim.step(flag && this.hovered(f, g), h);
      float f3 = this.enabledAnim.step(this.isEnabled(), h);
      this.unfoldAnim.step(this.collapsed ? 0.0F : 1.0F, h);
      float f4 = this.bindingAnim.step(this.binding != null && clickGuiScreen.binding() == this.binding, h);

      for (SettingWidget settingWidget : this.rows) {
         settingWidget.animate(h);
      }

      float f14 = this.height();
      float f15 = ThemeManager.r(7.0F);
      float f5 = ThemeManager.lightness();
      arg.pose().pushMatrix();
      PanelEffects.shadow(arg, this.x, this.y, this.w, f14, f15, 0.3F, f5);
      int i = Colors.lerp(ThemeManager.card, ThemeManager.cardHover, f2);
      boolean flag2 = GlassTheme.surface(arg, this.x, this.y, this.w, f14, f15, GlassTheme.tint(ThemeManager.window, Math.min(0.95F, ThemeManager.windowTint())), i, 7.0F, GlassTheme.CARDS);
      if (flag2) {
         Draw2D.round(arg, this.x, this.y, this.w, f14, f15, Colors.mulAlpha(i, Colors.alpha(i) > 128 ? 0.35F : 1.0F));
      }

      PanelEffects.sheen(arg, this.x, this.y, this.w, Math.min(f14, 60.0F), f15, 1.0F - 0.7F * f5);
      Draw2D.outline(arg, this.x, this.y, this.w, f14, f15, 1.0F, Colors.lerp(ThemeManager.stroke, Colors.lerp(ThemeManager.stroke, ThemeManager.textMuted, 0.25F), f2));
      PanelEffects.rim(arg, this.x, this.y, this.w, f14, f15, f5, 0.8F);
      float f6 = this.y + 13.5F;
      float f7 = this.x + this.w - 10.0F;
      float f8 = this.iconShake(h);
      if (this.isLocked()) {
         float f9 = this.headerHovered(f, g) ? f2 : 0.0F;
         IconRenderer.draw(
            arg,
            Icons.LOCK,
            f7 - 5.0F + f8,
            f6,
            7.5F,
            Colors.lerp(ThemeManager.textMuted, this.isMaintenance() ? -1013204 : ThemeManager.accent(), Math.max(f9 * 0.7F, this.lockPulseAnim.get()))
         );
         f7 -= 16.0F;
      } else if (this.canToggle()) {
         UiKit.drawSwitch(arg, f7 - 17.0F, f6 - 4.75F, f3, f2 * (this.headerHovered(f, g) ? 1.0F : 0.0F));
         f7 -= 23.0F;
      } else if (!this.rows.isEmpty()) {
         float f16 = this.unfoldAnim.get();
         arg.pose().pushMatrix();
         arg.pose().translate(f7 - 4.0F, f6);
         arg.pose().rotate((float) (-Math.PI / 2) * (1.0F - f16));
         IconRenderer.draw(arg, Icons.CHEVRON_DOWN, 0.0F, 0.0F, 7.0F, Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, Math.max(f2, f16 * 0.5F)));
         arg.pose().popMatrix();
         f7 -= 14.0F;
      }

      if (this.binding != null) {
         f7 = this.drawBindChip(arg, clickGuiScreen, f7, f6, f, g, h, f2, f4);
      }

      int i2 = this.canToggle() ? Colors.lerp(ThemeManager.textDim, ThemeManager.text, Math.max(f3, f2 * 0.6F)) : ThemeManager.text;
      float f10 = this.x + 10.0F;
      if (this.isLocked()) {
         String text2 = this.isMaintenance() ? maintenanceLabel() : "VIP";
         float f11 = badgeWidth(text2);
         String text3 = UiKit.CARD_TITLE.ellipsize(this.shownTitle(), f7 - f10 - 4.0F - f11 - 5.0F);
         UiKit.CARD_TITLE.draw(arg, text3, f10, UiKit.CARD_TITLE.centerTop(f6), Colors.lerp(ThemeManager.textDim, ThemeManager.text, f2 * 0.4F));
         float f12 = f10 + UiKit.CARD_TITLE.width(text3) + 5.0F + f8;
         if (this.isMaintenance()) {
            this.drawBadge(arg, f12, f6, f2, Icons.WRENCH, text2, -14003, -1013204, -14018301, -1013204);
         } else {
            this.drawBadge(arg, f12, f6, f2, Icons.CROWN, text2, ThemeManager.accent(), ThemeManager.accent2(), ThemeManager.onAccent(), ThemeManager.accent());
         }
      } else {
         UiKit.CARD_TITLE.draw(arg, UiKit.CARD_TITLE.ellipsize(this.shownTitle(), f7 - f10 - 4.0F), f10, UiKit.CARD_TITLE.centerTop(f6), i2);
      }

      float f17 = f14 - 27.0F;
      if (f17 > 0.5F) {
         float f18 = this.unfoldAnim.get();
         Draw2D.pushAlpha(Math.min(1.0F, f18 * 1.4F));
         Draw2D.rect(arg, this.x + 10.0F, this.y + 27.0F - 0.5F, this.w - 20.0F, 1.0F, ThemeManager.divider);
         Draw2D.pushScissor(arg, this.x, this.y + 27.0F, this.w, f17);
         float f19 = this.y + 27.0F + 5.0F;

         for (SettingWidget settingWidget2 : this.rows) {
            float f13 = settingWidget2.currentHeight();
            settingWidget2.x = this.x + 10.0F;
            settingWidget2.y = f19;
            settingWidget2.w = this.w - 20.0F;
            if (f13 > 0.3F) {
               Draw2D.pushScissor(arg, this.x, f19, this.w, f13);
               Draw2D.pushAlpha(settingWidget2.opacity());
               settingWidget2.render(arg, clickGuiScreen, settingWidget2.interactive() ? f : -1000.0F, settingWidget2.interactive() ? g : -1000.0F, h);
               Draw2D.popAlpha();
               Draw2D.popScissor(arg);
            }

            f19 += f13;
         }

         Draw2D.popScissor(arg);
         Draw2D.popAlpha();
      }

      arg.pose().popMatrix();
   }

   private float iconShake(float f) {
      float f2 = this.lockPulseAnim.step(0.0F, f);
      return f2 < 0.01F ? 0.0F : (float)Math.sin((1.0F - f2) * Math.PI * 6.0) * 2.2F * f2;
   }

   private static String maintenanceLabel() {
      return Localization.s("Maintenance", "Тех. работы");
   }

   private static float badgeWidth(String string) {
      return 8.5F + BADGE_FONT.width(string) + 9.0F;
   }

   private void drawBadge(GuiGraphics arg, float f, float g, float h, Icons arg2, String string, int i, int j, int k, int l) {
      float f2 = badgeWidth(string);
      float f3 = 11.0F;
      float f4 = g - f3 * 0.5F;
      float f5 = ThemeManager.r(3.5F);
      float f6 = 0.5F + 0.5F * (float)Math.sin(System.nanoTime() / 4.5E8);
      Draw2D.shadow(arg, f, f4, f2, f3, f5, 3.5F, Colors.withAlpha(l, (int)(40.0F + 50.0F * f6 + 40.0F * h)));
      Draw2D.gradientH(arg, f, f4, f2, f3, f5, i, j);
      PanelEffects.sheen(arg, f, f4, f2, f3, f5, 1.6F);
      float f7 = (float)(System.nanoTime() / 1000000L % 2600L) / 2600.0F;
      if (f7 < 0.55F) {
         float f8 = f7 / 0.55F;
         float f9 = 7.0F;
         float f10 = f - f9 + (f2 + f9) * f8;
         int i2 = Colors.withAlpha(-1, (int)(95.0 * Math.sin(Math.PI * f8)));
         Draw2D.pushScissor(arg, f, f4, f2, f3);
         Draw2D.gradientH(arg, f10, f4, f9 * 0.5F, f3, 0.0F, 16777215, i2);
         Draw2D.gradientH(arg, f10 + f9 * 0.5F, f4, f9 * 0.5F, f3, 0.0F, i2, 16777215);
         Draw2D.popScissor(arg);
      }

      Draw2D.outlineGradientV(arg, f, f4, f2, f3, f5, 1.0F, 1358954495, 335544320);
      float f11 = 6.0F;
      IconRenderer.draw(arg, arg2, f + 4.5F + f11 * 0.5F, g - 0.2F, f11, k);
      BADGE_FONT.draw(arg, string, f + 4.5F + f11 + 2.5F, BADGE_FONT.centerTop(g), k);
   }

   private float drawBindChip(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h, float i, float j, float k, float l) {
      int i2 = this.binding.get();
      boolean flag = i2 != -1;
      String text2 = l > 0.5F
         ? "..."
         : (flag ? UiKit.keyName(i2) : Localization.s("Bind", "Бинд"));
      float f2 = Math.max(flag ? 1.0F : k, l);
      this.bindChipWidth = Math.max(16.0F, UiKit.SMALL.width(text2) + 9.0F);
      this.bindChipX = f - this.bindChipWidth;
      float f3 = this.bindHoverAnim.step(clickGuiScreen.canHover() && UiKit.inside(h, i, this.bindChipX, g - 5.5F, this.bindChipWidth, 11.0F), j);
      if (f2 <= 0.01F) {
         return f;
      } else {
         Draw2D.pushAlpha(f2);
         float f4 = l > 0.01F ? 0.55F + 0.45F * (float)Math.sin(System.nanoTime() / 1.6E8) : 0.0F;
         int i3 = !flag && !(l > 0.01F) ? ThemeManager.textMuted : Colors.lerp(ThemeManager.textDim, ThemeManager.accent(), l);
         UiKit.drawChip(arg, text2, f, g, Colors.lerp(i3, ThemeManager.text, f3), Colors.lerp(ThemeManager.stroke, ThemeManager.accent((int)(120.0F + 110.0F * f4)), l), f3);
         Draw2D.popAlpha();
         return this.bindChipX - 4.0F;
      }
   }

   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (!this.hovered(f, g)) {
         return false;
      } else if (this.headerHovered(f, g)) {
         boolean flag = this.binding != null && UiKit.inside(f, g, this.bindChipX, this.y + 13.5F - 5.5F, this.bindChipWidth, 11.0F);
         if (this.binding == null || i != 2 && (i != 0 || !flag)) {
            if (i == 1 && !this.rows.isEmpty()) {
               this.collapsed = !this.collapsed;
            } else if (i == 0 && this.isMaintenance()) {
               this.lockPulseAnim.set(1.0F);
               clickGuiScreen.toast(
                  Localization.s(
                     "Under maintenance, back soon",
                     "Модуль на тех. работах, скоро вернём"
                  ),
                  Icons.WRENCH,
                  true
               );
            } else if (i == 0 && this.isVip()) {
               this.lockPulseAnim.set(1.0F);
               clickGuiScreen.toast(
                  Localization.s(
                     "Available with VIP only",
                     "Доступно только с VIP"
                  ),
                  Icons.CROWN,
                  true
               );
            } else if (i == 0 && this.module != null) {
               this.module.toggle();
            } else if (i == 0 && this.toggleSetting != null) {
               this.toggleSetting.toggle();
            } else if (i == 0 && !this.rows.isEmpty()) {
               this.collapsed = !this.collapsed;
            }
         } else {
            clickGuiScreen.startBinding(this.binding);
         }

         return true;
      } else {
         if (this.unfoldAnim.get() > 0.9F) {
            for (SettingWidget settingWidget : this.rows) {
               if (settingWidget.interactive() && settingWidget.mouseClicked(clickGuiScreen, f, g, i)) {
                  return true;
               }
            }
         }

         return true;
      }
   }
}
