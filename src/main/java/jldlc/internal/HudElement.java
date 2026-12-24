package jldlc.internal;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.Setting;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;

public abstract class HudElement {
   public final String id;
   public final String name;
   public final BoolSetting enabled;
   private final int defaultAnchorX;
   private final int defaultAnchorY;
   private final float defaultOffsetX;
   private final float defaultOffsetY;
   public int ax;
   public int ay;
   float ox;
   float oy;
   public float size = 1.0F;
   float scale = 1.0F;
   static final float MIN_SIZE = 0.5F;
   static final float MAX_SIZE = 2.0F;
   final SmoothDamp shown = new SmoothDamp(9.0F);
   public final SmoothDamp push = new SmoothDamp(10.0F);
   public float x;
   public float y;
   public float w;
   public float h;

   HudElement(String string, String string2, boolean bl, int i, int j, float f, float g) {
      this.id = string;
      this.name = string2;
      this.enabled = new BoolSetting(string2, bl);
      this.defaultAnchorX = i;
      this.defaultAnchorY = j;
      this.defaultOffsetX = f;
      this.defaultOffsetY = g;
      this.resetPosition();
   }

   public List<Setting> settings() {
      return List.of();
   }

   abstract void update(float f, boolean bl);

   abstract boolean hasContent(boolean bl);

   abstract float width();

   abstract float height();

   abstract void draw(GuiGraphics arg, float f, boolean bl);

   boolean mouseClicked(float f, float g, int i) {
      return false;
   }

   boolean canGhost() {
      return false;
   }

   boolean isSample() {
      return false;
   }

   void place(float f, float g, float h, float i, float j) {
      float f2 = switch (this.ax) {
         case 0 -> this.ox;
         case 1 -> (f - h) * 0.5F + this.ox;
         default -> f - h - this.ox;
      };

      float f3 = switch (this.ay) {
         case 0 -> this.oy;
         case 1 -> (g - i) * 0.5F + this.oy;
         default -> g - i - this.oy;
      };
      f2 = Math.max(0.0F, Math.min(f - h, f2));
      f3 = Math.max(0.0F, Math.min(g - i, f3));
      this.x = Math.round(f2 * j) / j;
      this.y = Math.round(f3 * j) / j;
      this.w = h;
      this.h = i;
   }

   public void moveTo(float f, float g, float h, float i) {
      float f2 = f + this.w * 0.5F;
      float f3 = g + this.h * 0.5F;
      this.ax = f2 < h / 3.0F ? 0 : (f2 > h * 2.0F / 3.0F ? 2 : 1);
      this.ay = f3 < i / 3.0F ? 0 : (f3 > i * 2.0F / 3.0F ? 2 : 1);

      this.ox = switch (this.ax) {
         case 0 -> f;
         case 1 -> f - (h - this.w) * 0.5F;
         default -> h - this.w - f;
      };

      this.oy = switch (this.ay) {
         case 0 -> g;
         case 1 -> g - (i - this.h) * 0.5F;
         default -> i - this.h - g;
      };
      this.x = f;
      this.y = g;
   }

   public void resetPosition() {
      this.ax = this.defaultAnchorX;
      this.ay = this.defaultAnchorY;
      this.ox = this.defaultOffsetX;
      this.oy = this.defaultOffsetY;
      this.size = 1.0F;
   }

   float pivotX() {
      return this.ax == 0 ? 0.0F : (this.ax == 1 ? this.w * 0.5F : this.w);
   }

   float pivotY() {
      return this.ay == 0 ? 0.0F : (this.ay == 1 ? this.h * 0.5F : this.h);
   }

   float slideSide() {
      return this.ax == 2 ? 1.0F : -1.0F;
   }

   String savePosition() {
      return String.format(Locale.ROOT, "%d,%d,%.2f,%.2f,%.3f", this.ax, this.ay, this.ox, this.oy, this.size);
   }

   void loadPosition(String string) {
      try {
         String[] texts = string.split(",");
         int i = Integer.parseInt(texts[0].trim());
         int i2 = Integer.parseInt(texts[1].trim());
         if (i < 0 || i > 2 || i2 < 0 || i2 > 2) {
            return;
         }

         this.ax = i;
         this.ay = i2;
         this.ox = Float.parseFloat(texts[2].trim());
         this.oy = Float.parseFloat(texts[3].trim());
         if (texts.length > 4) {
            this.size = Math.max(0.5F, Math.min(2.0F, Float.parseFloat(texts[4].trim())));
         }
      } catch (RuntimeException runtimeException) {
      }
   }
}
