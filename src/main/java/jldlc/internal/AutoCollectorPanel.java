package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.player.AutoCollector;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

public final class AutoCollectorPanel extends ClickGuiPanel {
   private static final float hru = 470.0F;
   private static final float hrv = 336.0F;
   private static final float hrw = 12.0F;
   private static final float hrx = 30.0F;
   private static final float hry = 22.0F;
   private static final float hrz = 16.0F;
   private static final float hsa = 26.0F;
   private static final float hsb = 4.0F;
   private static final float hsc = 266.0F;
   private static final float hsd = 14.0F;
   final TextFieldWidget search = new TextFieldWidget("Search", Icons.SEARCH, 32, TextFieldWidget.ANY);
   private final float panelX;
   private final float panelY;
   private final SmoothDamp appearAnim = new SmoothDamp(16.0F);
   private final SmoothDamp scrollAnim = new SmoothDamp(18.0F);
   private final List<ClickRegion> hitRegions = new ArrayList<>();
   private final List<CollectorItemRule> visibleItems = new ArrayList<>();
   private float scroll;
   private boolean closeRequested;
   private CollectorItemRule selected;
   private String hoverText;

   private AutoCollectorPanel(float f, float g) {
      this.panelX = (f - 470.0F) * 0.5F;
      this.panelY = (g - 336.0F) * 0.5F;
      this.search.onChange = string -> this.refilter();
      CollectorItemRule pdr2 = AutoCollector.collecting();
      this.selected = pdr2 != null ? pdr2 : CollectorCatalog.items().get(0);
      this.refilter();
   }

   public static void open() {
      if (Minecraft.getInstance().screen instanceof ClickGuiScreen clickGuiScreen) {
         clickGuiScreen.openOverlay(new AutoCollectorPanel(540.0F, 409.0F));
      }
   }

   private void refilter() {
      this.visibleItems.clear();
      String text2 = this.search.text.toLowerCase(Locale.ROOT).trim();

      for (CollectorItemRule pdr2 : CollectorCatalog.items()) {
         if (text2.isEmpty() || pdr2.searchText().contains(text2) || Localization.matches(pdr2.searchText(), this.search.text)) {
            this.visibleItems.add(pdr2);
         }
      }

      this.scroll = Math.min(this.scroll, this.maxScroll());
   }

   private void markChanged() {
      CollectorCatalog.changed();
   }

   @Override
   public TextFieldWidget field() {
      return this.search;
   }

   @Override
   public boolean gone() {
      return this.closeRequested && this.appearAnim.get() <= 0.01F;
   }

   @Override
   public boolean closing() {
      return this.closeRequested;
   }

   @Override
   void close() {
      this.closeRequested = true;
   }

   private float gridX() {
      return this.panelX + 12.0F;
   }

   private float gridY() {
      return this.panelY + 30.0F + 22.0F + 8.0F;
   }

   private float viewportHeight() {
      return 336.0F - (this.gridY() - this.panelY) - 16.0F - 8.0F;
   }

   private int gridColumns() {
      return Math.max(1, 9);
   }

   private float cellStep() {
      int i = this.gridColumns();
      return i <= 1 ? 30.0F : 240.0F / (i - 1);
   }

   private float contentHeight() {
      int i = (this.visibleItems.size() + this.gridColumns() - 1) / this.gridColumns();
      return i * 30.0F - 4.0F;
   }

   private float maxScroll() {
      return Math.max(0.0F, this.contentHeight() - this.viewportHeight());
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h, float i, float j) {
      float f2 = EasingFunctions.outCubic(this.appearAnim.step(this.closeRequested ? 0.0F : 1.0F, h));
      if (!(f2 <= 0.01F)) {
         boolean flag = !this.closeRequested;
         if (!flag) {
            f = -10000.0F;
            g = -10000.0F;
         }

         this.hitRegions.clear();
         this.hoverText = null;
         float f3 = ThemeManager.r(10.0F);
         float f4 = ThemeManager.lightness();
         Draw2D.round(arg, 0.0F, 0.0F, i, j, ThemeManager.r(12.0F), Colors.withAlpha(0, Math.round(110.0F * f2)));
         Draw2D.pushAlpha(f2);
         arg.pose().pushMatrix();
         float f5 = 0.96F + 0.04F * f2;
         arg.pose().translate(this.panelX + 235.0F, this.panelY + 168.0F + (1.0F - f2) * 6.0F);
         arg.pose().scale(f5, f5);
         arg.pose().translate(-(this.panelX + 235.0F), -(this.panelY + 168.0F));
         Draw2D.shadow(arg, this.panelX, this.panelY + 4.0F, 470.0F, 336.0F, f3, 18.0F, ThemeManager.shadow);
         Draw2D.round(arg, this.panelX, this.panelY, 470.0F, 336.0F, f3, Colors.withAlpha(ThemeManager.window, 252));
         Draw2D.round(arg, this.panelX, this.panelY, 470.0F, 336.0F, f3, ThemeManager.card);
         PanelEffects.sheen(arg, this.panelX, this.panelY, 470.0F, 50.0F, f3, 0.8F * (1.0F - 0.7F * f4));
         Draw2D.outline(arg, this.panelX, this.panelY, 470.0F, 336.0F, f3, 1.0F, ThemeManager.stroke);
         PanelEffects.rim(arg, this.panelX, this.panelY, 470.0F, 336.0F, f3, f4, 1.0F);
         this.drawHeader(arg, f, g);
         this.drawToolbar(arg, clickGuiScreen, f, g, h);
         this.drawGrid(arg, f, g, h);
         this.drawDetails(arg, f, g);
         this.drawFooter(arg);
         arg.pose().popMatrix();
         Draw2D.popAlpha();
      }
   }

   private void drawHeader(GuiGraphics arg, float f, float g) {
      float f2 = this.panelY + 15.0F + 1.0F;
      IconRenderer.draw(arg, Icons.LAYERS, this.panelX + 12.0F + 5.0F, f2, 10.0F, ThemeManager.accent());
      String text2 = Localization.s("AutoCollector list", "Список AutoCollector");
      UiKit.CARD_TITLE.draw(arg, text2, this.panelX + 12.0F + 16.0F, UiKit.CARD_TITLE.centerTop(f2), ThemeManager.text);
      String text3 = CollectorCatalog.activeCount()
         + " / "
         + CollectorCatalog.items().size()
         + Localization.s(" on", " вкл");
      float f3 = this.panelX + 12.0F + 16.0F + UiKit.CARD_TITLE.width(text2) + 8.0F + Math.max(16.0F, UiKit.SMALL.width(text3) + 9.0F);
      UiKit.drawChip(arg, text3, f3, f2, ThemeManager.textDim, ThemeManager.stroke, 0.0F);
      CollectorItemRule pdr2 = AutoCollector.collecting();
      if (pdr2 != null) {
         String text4 = Localization.s("Collecting: ", "Собираем: ") + pdr2.name();
         UiKit.SMALL.draw(arg, text4, f3 + 8.0F, UiKit.SMALL.centerTop(f2), ThemeManager.accent());
      }

      float f6 = 16.0F;
      float f4 = this.panelX + 470.0F - 12.0F - f6;
      float f5 = this.panelY + (30.0F - f6) * 0.5F + 1.0F;
      boolean flag = UiKit.inside(f, g, f4, f5, f6, f6);
      UiKit.iconButton(arg, Icons.CLOSE, f4, f5, f6, flag ? 1.0F : 0.0F, false, 1.0F);
      this.hitRegions.add(new ClickRegion(f4, f5, f6, f6, this::close, null));
   }

   private void drawToolbar(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      float f2 = this.panelY + 30.0F + 2.0F;
      this.search.x = this.panelX + 12.0F;
      this.search.y = f2 + 3.0F;
      this.search.w = 150.0F;
      this.search.h = 16.0F;
      this.search.render(arg, clickGuiScreen, f, g, h);
      float f3 = 16.0F;
      float f4 = this.search.y;
      String[] texts = new String[]{
         Localization.s("All on", "Включить все"),
         Localization.s("All off", "Выключить все"),
         Localization.s("Reset", "Сброс")
      };
      Icons[] vhzs = new Icons[]{Icons.CHECK, Icons.CLOSE, Icons.RESET};
      Runnable[] tasks = new Runnable[]{
         () -> this.setAllActive(true),
         () -> this.setAllActive(false),
         () -> {
            CollectorCatalog.resetAll();
            clickGuiScreen.toast(
               Localization.s("Back to the default list", "Вернули список по умолчанию"),
               Icons.RESET,
               false
            );
         }
      };
      float f5 = this.search.x + this.search.w + 8.0F;
      float f6 = (this.panelX + 470.0F - 12.0F - f5 - 12.0F) / 3.0F;

      for (int i = 0; i < 3; i++) {
         float f7 = f5 + i * (f6 + 6.0F);
         boolean flag = UiKit.inside(f, g, f7, f4, f6, f3);
         UiKit.secondaryButton(arg, texts[i], vhzs[i], f7, f4, f6, f3, flag ? 1.0F : 0.0F, 0.0F);
         this.hitRegions.add(new ClickRegion(f7, f4, f6, f3, tasks[i], null));
      }
   }

   private void setAllActive(boolean bl) {
      for (CollectorItemRule pdr2 : this.visibleItems) {
         pdr2.setActive(bl);
      }

      this.markChanged();
   }

   private void drawGrid(GuiGraphics arg, float f, float g, float h) {
      float f2 = this.gridX();
      float f3 = this.gridY();
      float f4 = this.viewportHeight();
      float f5 = this.scrollAnim.step(Math.max(0.0F, Math.min(this.scroll, this.maxScroll())), h);
      int i = this.gridColumns();
      float f6 = this.cellStep();
      CollectorItemRule pdr2 = AutoCollector.collecting();
      float f7 = ThemeManager.r(5.0F);
      Draw2D.pushScissor(arg, f2 - 2.0F, f3 - 2.0F, 270.0F, f4 + 4.0F);

      for (int i2 = 0; i2 < this.visibleItems.size(); i2++) {
         CollectorItemRule pdr3 = this.visibleItems.get(i2);
         float f8 = f2 + i2 % i * f6;
         float f9 = f3 + i2 / i * 30.0F - f5;
         if (!(f9 + 26.0F < f3 - 2.0F) && !(f9 > f3 + f4 + 2.0F)) {
            boolean flag = UiKit.inside(f, g, f8, f9, 26.0F, 26.0F) && UiKit.inside(f, g, f2, f3, 266.0F, f4);
            boolean flag2 = pdr3.active();
            int i3 = flag2 ? Colors.lerp(ThemeManager.field, ThemeManager.accent(), 0.22F) : ThemeManager.field;
            Draw2D.round(arg, f8, f9, 26.0F, 26.0F, f7, flag ? Colors.lerp(i3, ThemeManager.fieldHover, 0.6F) : i3);
            if (pdr3 == this.selected) {
               Draw2D.outline(arg, f8, f9, 26.0F, 26.0F, f7, 1.2F, ThemeManager.accent(230));
            } else if (flag2) {
               Draw2D.outline(arg, f8, f9, 26.0F, 26.0F, f7, 1.0F, ThemeManager.accent(90));
            }

            arg.pose().pushMatrix();
            arg.pose().translate(f8 + 5.0F, f9 + 5.0F);
            arg.renderItem(pdr3.icon(), 0, 0);
            arg.pose().popMatrix();
            if (!flag2) {
               Draw2D.round(arg, f8, f9, 26.0F, 26.0F, f7, Colors.withAlpha(ThemeManager.window, 150));
            }

            if (pdr3.count() > 1) {
               String text2 = String.valueOf(pdr3.count());
               UiKit.SMALL.drawRight(arg, text2, f8 + 26.0F - 2.0F, f9 + 26.0F - 7.5F, flag2 ? ThemeManager.text : ThemeManager.textMuted);
            }

            if (pdr3 == pdr2) {
               Draw2D.circle(arg, f8 + 26.0F - 4.0F, f9 + 4.0F, 2.5F, ThemeManager.accent());
            }

            if (flag) {
               this.hoverText = pdr3.name() + (flag2 ? "" : Localization.s("  ·  off", "  ·  выключен"));
            }

            this.hitRegions.add(new ClickRegion(f8, f9, 26.0F, 26.0F, () -> this.selected = pdr3, () -> {
               pdr3.setActive(!pdr3.active());
               this.selected = pdr3;
               this.markChanged();
            }));
         }
      }

      Draw2D.popScissor(arg);
      float f10 = this.maxScroll();
      if (f10 > 0.0F) {
         float f11 = Math.max(18.0F, f4 * f4 / this.contentHeight());
         float f12 = f3 + (f4 - f11) * (f5 / f10);
         Draw2D.round(arg, f2 + 266.0F + 4.0F, f12, 2.5F, f11, 1.25F, Colors.withAlpha(ThemeManager.textMuted, 110));
      }
   }

   private void drawDetails(GuiGraphics arg, float f, float g) {
      float f2 = this.gridX() + 266.0F + 14.0F;
      float f3 = this.gridY();
      float f4 = this.panelX + 470.0F - 12.0F - f2;
      float f5 = this.viewportHeight();
      Draw2D.round(arg, f2, f3, f4, f5, ThemeManager.r(7.0F), ThemeManager.field);
      CollectorItemRule pdr2 = this.selected;
      if (pdr2 != null) {
         float f6 = f2 + 8.0F;
         float f7 = f3 + 8.0F;
         arg.pose().pushMatrix();
         arg.pose().translate(f6, f7);
         arg.renderItem(pdr2.icon(), 0, 0);
         arg.pose().popMatrix();
         float f8 = f6 + 22.0F;
         UiKit.NAME.draw(arg, UiKit.NAME.ellipsize(pdr2.name(), f4 - 34.0F), f8, UiKit.NAME.centerTop(f7 + 4.0F), ThemeManager.text);
         String text2 = pdr2.hasQuery()
            ? Localization.s("search: ", "поиск: ") + pdr2.query()
            : (
               pdr2.deepScan()
                  ? Localization.s(
                     "cheapest of the first pages",
                     "дешевейший с первых страниц"
                  )
                  : Localization.s("cheapest lot", "самый дешёвый лот")
            );
         UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, f4 - 34.0F), f8, UiKit.SMALL.centerTop(f7 + 12.5F), ThemeManager.textMuted);
         float f9 = f3 + 30.0F;
         float f10 = f2 + 8.0F;
         float f11 = f4 - 16.0F;
         Draw2D.rect(arg, f10, f9 - 3.0F, f11, 1.0F, ThemeManager.divider);
         boolean flag = UiKit.inside(f, g, f10, f9, f11, 14.0F);
         UiKit.LABEL
            .draw(
               arg,
               Localization.s("Buy", "Покупать"),
               f10,
               UiKit.LABEL.centerTop(f9 + 7.0F),
               flag ? ThemeManager.text : ThemeManager.textDim
            );
         UiKit.drawSwitch(arg, f10 + f11 - 17.0F, f9 + 2.25F, pdr2.active() ? 1.0F : 0.0F, flag ? 1.0F : 0.0F);
         this.hitRegions.add(new ClickRegion(f10, f9, f11, 14.0F, () -> {
            pdr2.setActive(!pdr2.active());
            this.markChanged();
         }, null));
         f9 += 17.0F;
         if (pdr2.stackable()) {
            UiKit.LABEL.draw(arg, Localization.s("Keep", "Держать"), f10, UiKit.LABEL.centerTop(f9 + 7.0F), ThemeManager.textDim);
            this.drawStepper(arg, f, g, f10 + f11, f9, String.valueOf(pdr2.count()), () -> {
               pdr2.setCount(pdr2.count() - countStep(pdr2));
               this.markChanged();
            }, () -> {
               pdr2.setCount(pdr2.count() + countStep(pdr2));
               this.markChanged();
            });
            f9 += 17.0F;
         }

         List list = pdr2.shownRules();
         if (!list.isEmpty()) {
            f9 = this.drawSection(arg, Localization.s("Conditions", "Условия"), f10, f9, f11);

            for (EnchantRule phm2 : (Iterable<EnchantRule>)(list)) {
               boolean flag2 = phm2.state() == EnchantState.ON;
               boolean flag3 = UiKit.inside(f, g, f10, f9, f11 - (phm2.hasLevel() ? 44.0F : 0.0F), 14.0F);
               float f12 = 3.0F;
               Draw2D.circle(arg, f10 + f12, f9 + 7.0F, f12, flag2 ? ThemeManager.accent() : Colors.withAlpha(ThemeManager.textMuted, 120));
               String text3 = phm2.label();
               if (phm2.hasLevel()) {
                  int i = text3.lastIndexOf(32);
                  text3 = i > 0 ? text3.substring(0, i) : text3;
               }

               int i2 = flag2 ? (flag3 ? ThemeManager.text : ThemeManager.textDim) : ThemeManager.textMuted;
               UiKit.LABEL.draw(arg, UiKit.LABEL.ellipsize(text3, f11 - 56.0F), f10 + 10.0F, UiKit.LABEL.centerTop(f9 + 7.0F), i2);
               this.hitRegions.add(new ClickRegion(f10, f9, f11 - (phm2.hasLevel() ? 44.0F : 0.0F), 14.0F, () -> {
                  phm2.setState(phm2.state() == EnchantState.ON ? EnchantState.OFF : EnchantState.ON);
                  this.markChanged();
               }, null));
               if (phm2.hasLevel() && flag2) {
                  String text4 = phm2.isEnchant() ? String.valueOf(phm2.level()) : ItemTextNormalizer.roman(phm2.level());
                  this.drawStepper(arg, f, g, f10 + f11, f9, text4, () -> {
                     phm2.setLevel(phm2.level() - 1);
                     this.markChanged();
                  }, () -> {
                     phm2.setLevel(phm2.level() + 1);
                     this.markChanged();
                  });
               }

               f9 += 14.0F;
            }

            f9 += 3.0F;
         }

         if (pdr2.hasEffects()) {
            f9 = this.drawSection(
               arg,
               Localization.s("Effects (all of them, exactly)", "Эффекты (все, ровно такие)"),
               f10,
               f9,
               f11
            );

            for (PotionEffectRequirement pig2 : pdr2.effects()) {
               String text5 = ((MobEffect)pig2.effect().value()).getDisplayName().getString() + " " + ItemTextNormalizer.roman(pig2.level());
               String text6 = pig2.duration() > 0 ? formatDuration(pig2.duration()) : "";
               UiKit.LABEL.draw(arg, UiKit.LABEL.ellipsize(text5, f11 - 30.0F), f10 + 2.0F, UiKit.LABEL.centerTop(f9 + 7.0F), ThemeManager.textDim);
               UiKit.SMALL.drawRight(arg, text6, f10 + f11, UiKit.SMALL.centerTop(f9 + 7.0F), ThemeManager.textMuted);
               f9 += 13.0F;
            }
         }

         if (pdr2.hasAttrs()) {
            f9 = this.drawSection(arg, Localization.s("Found by", "Опознаётся"), f10, f9, f11);
            UiKit.SMALL
               .draw(
                  arg,
                  Localization.s("its attribute modifiers", "по набору характеристик"),
                  f10 + 2.0F,
                  UiKit.SMALL.centerTop(f9 + 7.0F),
                  ThemeManager.textDim
               );
         }

         if (pdr2.changed()) {
            float f13 = 15.0F;
            float f14 = f3 + f5 - f13 - 7.0F;
            boolean flag4 = UiKit.inside(f, g, f10, f14, f11, f13);
            UiKit.secondaryButton(
               arg,
               Localization.s("Reset item", "Сбросить предмет"),
               Icons.RESET,
               f10,
               f14,
               f11,
               f13,
               flag4 ? 1.0F : 0.0F,
               0.0F
            );
            this.hitRegions.add(new ClickRegion(f10, f14, f11, f13, () -> {
               pdr2.reset();
               this.markChanged();
            }, null));
         }
      }
   }

   private static int countStep(CollectorItemRule arg) {
      long l = Minecraft.getInstance().getWindow().handle();
      boolean flag = GLFW.glfwGetKey(l, 340) == 1 || GLFW.glfwGetKey(l, 344) == 1;
      return flag && arg.maxCount() > 16 ? 8 : 1;
   }

   private static String formatDuration(int i) {
      int i2 = i / 20;
      return i2 / 60 + ":" + String.format(Locale.ROOT, "%02d", i2 % 60);
   }

   private float drawSection(GuiGraphics arg, String string, float f, float g, float h) {
      UiKit.SECTION.draw(arg, string.toUpperCase(Locale.ROOT), f, UiKit.SECTION.centerTop(g + 6.0F), ThemeManager.textMuted);
      return g + 12.0F;
   }

   private void drawStepper(GuiGraphics arg, float f, float g, float h, float i, String string, Runnable runnable, Runnable runnable2) {
      float f2 = 12.0F;
      float f3 = 18.0F;
      float f4 = h - f2;
      float f5 = f4 - f3;
      float f6 = f5 - f2;
      float f7 = i + (14.0F - f2) * 0.5F;
      boolean flag = UiKit.inside(f, g, f6, f7, f2, f2);
      boolean flag2 = UiKit.inside(f, g, f4, f7, f2, f2);
      Draw2D.round(arg, f6, f7, f2, f2, ThemeManager.r(3.0F), flag ? ThemeManager.fieldHover : ThemeManager.card);
      Draw2D.round(arg, f4, f7, f2, f2, ThemeManager.r(3.0F), flag2 ? ThemeManager.fieldHover : ThemeManager.card);
      UiKit.VALUE
         .drawCentered(arg, "-", f6 + f2 * 0.5F, UiKit.VALUE.centerTop(f7 + f2 * 0.5F), flag ? ThemeManager.text : ThemeManager.textDim);
      IconRenderer.draw(arg, Icons.PLUS, f4 + f2 * 0.5F, f7 + f2 * 0.5F, 6.0F, flag2 ? ThemeManager.text : ThemeManager.textDim);
      UiKit.VALUE.drawCentered(arg, string, f5 + f3 * 0.5F, UiKit.VALUE.centerTop(f7 + f2 * 0.5F), ThemeManager.text);
      this.hitRegions.add(new ClickRegion(f6, f7, f2, f2, runnable, null));
      this.hitRegions.add(new ClickRegion(f4, f7, f2, f2, runnable2, null));
   }

   private void drawFooter(GuiGraphics arg) {
      float f = this.panelY + 336.0F - 8.0F - 5.0F;
      Draw2D.rect(arg, this.panelX + 12.0F, this.panelY + 336.0F - 16.0F - 8.0F, 446.0F, 1.0F, ThemeManager.divider);
      String text2 = this.hoverText != null
         ? this.hoverText
         : Localization.s(
            "Click — details  ·  right click — on / off  ·  Shift + / − steps by 8",
            "Клик — настройки  ·  ПКМ — вкл / выкл  ·  Shift + / − шаг 8"
         );
      UiKit.SMALL.draw(arg, UiKit.SMALL.ellipsize(text2, 446.0F), this.panelX + 12.0F, UiKit.SMALL.centerTop(f), this.hoverText != null ? ThemeManager.text : ThemeManager.textMuted);
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (this.closeRequested) {
         return true;
      } else if (!UiKit.inside(f, g, this.panelX, this.panelY, 470.0F, 336.0F)) {
         this.close();
         return true;
      } else if (this.search.mouseClicked(clickGuiScreen, f, g, i)) {
         return true;
      } else {
         clickGuiScreen.focus(null);

         for (int i2 = this.hitRegions.size() - 1; i2 >= 0; i2--) {
            ClickRegion hrk2 = this.hitRegions.get(i2);
            if (UiKit.inside(f, g, hrk2.x(), hrk2.y(), hrk2.w(), hrk2.h())) {
               Runnable task = i == 1 ? hrk2.right() : (i == 0 ? hrk2.left() : null);
               if (task != null) {
                  task.run();
                  return true;
               }
            }
         }

         return true;
      }
   }

   @Override
   public void scrolled(double d) {
      this.scroll = Math.max(0.0F, Math.min(this.maxScroll(), this.scroll - (float)d * 30.0F * 2.0F));
   }

   @Override
   public boolean keyPressed(ClickGuiScreen clickGuiScreen, int i, int j) {
      if (i != 256) {
         if (clickGuiScreen.focusedField() == this.search) {
            this.search.keyPressed(clickGuiScreen, i, j);
            return true;
         } else {
            if ((j & 2) != 0 && i == 70) {
               clickGuiScreen.focus(this.search);
            }

            return true;
         }
      } else {
         if (clickGuiScreen.focusedField() == this.search && !this.search.text.isEmpty()) {
            this.search.setText("");
         } else {
            this.close();
         }

         return true;
      }
   }
}
