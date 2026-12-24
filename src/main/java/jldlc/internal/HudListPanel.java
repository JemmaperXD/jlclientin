package jldlc.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public abstract class HudListPanel<T> extends HudElement {
   static final float HEAD = 16.0F;
   static final float PAD = 7.0F;
   private static final float jer = 84.0F;
   private final Icons icon;
   private List<HudListRow<T>> rows = new ArrayList<>();
   private List<HudListRow<T>> scratchRows = new ArrayList<>();
   private final Map<String, HudListRow<T>> rowsByKey = new HashMap<>();
   private final SmoothDamp widthDamp = new SmoothDamp(13.0F, 84.0F);
   private final SmoothDamp countBump = new SmoothDamp(8.0F);
   private int count;
   private boolean hasItems;
   private boolean sample;
   private float panelHeight = 16.0F;
   private float targetWidth = 84.0F;
   private long lastRefresh;
   private boolean lastVisible;
   private boolean lastEnabled;

   HudListPanel(String string, String string2, Icons arg, boolean bl, int i, int j, float f, float g) {
      super(string, string2, bl, i, j, f, g);
      this.icon = arg;
   }

   abstract List<T> items(boolean bl);

   abstract String key(T object);

   abstract float rowHeight();

   abstract float rowWidth(T object);

   abstract void drawRow(GuiGraphics arg, T object, float f, float g, float h, float i, float j, float k);

   long refreshNanos() {
      return 50000000L;
   }

   @Override
   void update(float f, boolean bl) {
      long l = System.nanoTime();
      boolean flag = this.enabled.get();
      if (l - this.lastRefresh >= this.refreshNanos() || bl != this.lastVisible || flag != this.lastEnabled) {
         this.lastRefresh = l;
         this.lastVisible = bl;
         this.lastEnabled = flag;
         this.rebuildRows(flag, bl);
      }

      float f2 = 0.0F;

      for (HudListRow jen2 : this.rows) {
         float f3 = jen2.appear.step(jen2.alive, f);
         f2 += this.rowHeight() * EasingFunctions.outCubic(f3);
      }

      if (this.rows.removeIf(arg -> !arg.alive && arg.appear.get() <= 0.01F)) {
         this.targetWidth = this.computeWidth();
      }

      this.countBump.step(0.0F, f);
      this.widthDamp.step(this.targetWidth, f);
      this.panelHeight = 16.0F + (f2 > 0.05F ? f2 + 5.0F : 0.0F);
   }

   private void rebuildRows(boolean bl, boolean bl2) {
      List list = bl ? this.items(false) : List.of();
      this.sample = false;
      if (list.isEmpty() && bl2 && bl) {
         list = this.items(true);
         this.sample = !list.isEmpty();
      }

      this.rowsByKey.clear();

      for (HudListRow jen2 : this.rows) {
         this.rowsByKey.put(jen2.key, jen2);
      }

      List list2 = this.scratchRows;
      list2.clear();

      for (Object obj : list) {
         HudListRow jen3 = this.rowsByKey.remove(this.key((T)obj));
         if (jen3 == null) {
            jen3 = new HudListRow(this.key((T)obj));
         }

         jen3.item = (T)obj;
         jen3.alive = true;
         list2.add(jen3);
      }

      for (int i = 0; i < this.rows.size(); i++) {
         HudListRow jen4 = this.rows.get(i);
         if (this.rowsByKey.containsKey(jen4.key)) {
            jen4.alive = false;
            list2.add(Math.min(i, list2.size()), jen4);
         }
      }

      this.scratchRows = this.rows;
      this.rows = list2;
      int i2 = list.size();
      if (i2 != this.count) {
         this.count = i2;
         this.countBump.set(1.0F);
      }

      this.hasItems = i2 > 0;
      this.targetWidth = this.computeWidth();
   }

   private float computeWidth() {
      float f = Math.max(84.0F, 28.0F + HudManager.HEAD.width(Localization.t(this.name)) + 22.0F);

      for (HudListRow jen2 : this.rows) {
         if (jen2.alive) {
            f = Math.max(f, this.rowWidth((T)jen2.item) + 14.0F);
         }
      }

      return f;
   }

   @Override
   boolean hasContent(boolean bl) {
      return this.hasItems;
   }

   @Override
   boolean canGhost() {
      return true;
   }

   @Override
   boolean isSample() {
      return this.sample;
   }

   @Override
   float width() {
      return this.widthDamp.get();
   }

   @Override
   float height() {
      return this.panelHeight;
   }

   @Override
   void draw(GuiGraphics arg, float f, boolean bl) {
      float f2 = this.width();
      float f3 = this.height();
      float f4 = ThemeManager.r(6.0F);
      HudManager.panel(arg, f2, f3, f4);
      float f5 = 8.5F;
      IconRenderer.draw(arg, this.icon, 10.5F, f5, 7.0F, ThemeManager.textMuted);
      HudManager.HEAD.draw(arg, Localization.t(this.name), 17.5F, HudManager.HEAD.centerTop(f5), ThemeManager.textDim);
      if (this.count > 0) {
         String text2 = String.valueOf(this.count);
         float f6 = this.countBump.get();
         float f7 = 1.0F + 0.25F * f6;
         arg.pose().pushMatrix();
         arg.pose().translate(f2 - 7.0F - HudManager.SMALL.width(text2) * 0.5F, f5);
         arg.pose().scale(f7, f7);
         HudManager.SMALL.drawCentered(arg, text2, 0.0F, HudManager.SMALL.centerTop(0.0F), Colors.lerp(ThemeManager.textMuted, ThemeManager.text, f6));
         arg.pose().popMatrix();
      }

      if (!(f3 <= 16.5F)) {
         Draw2D.pushScissor(arg, 0.0F, 16.0F, f2, f3 - 16.0F);
         float f10 = 18.5F;
         float f11 = this.rowHeight();

         for (HudListRow jen2 : this.rows) {
            float f8 = EasingFunctions.outCubic(jen2.appear.get());
            float f9 = f11 * f8;
            if (f9 > 0.2F) {
               Draw2D.pushAlpha(Math.min(1.0F, f8 * 1.2F));
               arg.pose().pushMatrix();
               arg.pose().translate((1.0F - f8) * 8.0F * this.slideSide(), 0.0F);
               this.drawRow(arg, (T)jen2.item, 7.0F, f10, f2 - 14.0F, f11, f8, f);
               arg.pose().popMatrix();
               Draw2D.popAlpha();
            }

            f10 += f9;
         }

         Draw2D.popScissor(arg);
      }
   }

   static void bar(GuiGraphics arg, float f, float g, float h, float i, int j, int k) {
      float f2 = 1.5F;
      Draw2D.round(arg, f, g, h, f2, f2 * 0.5F, ThemeManager.track);
      float f3 = Math.max(0.0F, Math.min(1.0F, i));
      if (f3 > 0.001F) {
         Draw2D.gradientH(arg, f, g, Math.max(f2, h * f3), f2, f2 * 0.5F, j, k);
      }
   }

   static int expiring(int i, float f) {
      if (!(f > 10.0F) && !(f < 0.0F)) {
         float f2 = 0.5F + 0.5F * (float)Math.cos(System.nanoTime() / 1.0E9 * Math.PI * 2.0);
         return Colors.lerp(i, -1096636, 0.35F + 0.45F * f2);
      } else {
         return i;
      }
   }
}
