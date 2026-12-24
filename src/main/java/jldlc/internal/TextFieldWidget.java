package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class TextFieldWidget {
   public static final IntPredicate ANY = i -> i >= 32 && i != 127;
   static final IntPredicate NUMBER = i -> i >= 48 && i <= 57 || i == 45 || i == 46;
   final String placeholder;
   final Icons icon;
   private final int maxLength;
   private final IntPredicate filter;
   public String text = "";
   TextFieldWidget next;
   public Runnable onSubmit;
   public Consumer<String> onChange;
   private float errorFlash;
   private int cursor;
   private boolean selectAll;
   private final SmoothDamp focusDamp = new SmoothDamp(16.0F);
   private final SmoothDamp hoverDamp = new SmoothDamp(16.0F);
   private final SmoothDamp caretDamp = new SmoothDamp(28.0F);
   private final SmoothDamp scrollDamp = new SmoothDamp(20.0F);
   private long lastInputAt;
   public float x;
   public float y;
   public float w;
   public float h = 16.0F;
   String prefix;

   public TextFieldWidget(String string, Icons arg, int i, IntPredicate intPredicate) {
      this.placeholder = string;
      this.icon = arg;
      this.maxLength = i;
      this.filter = intPredicate;
   }

   public void setText(String string) {
      this.text = string == null ? "" : string;
      this.cursor = this.text.length();
      this.selectAll = false;
      if (this.onChange != null) {
         this.onChange.accept(this.text);
      }
   }

   void error() {
      this.errorFlash = 1.0F;
   }

   boolean contains(float f, float g) {
      return UiKit.inside(f, g, this.x, this.y, this.w, this.h);
   }

   private float textX() {
      if (this.icon != null) {
         return this.x + 18.0F;
      } else {
         return this.prefix != null ? this.x + 7.0F + UiKit.SMALL.width(this.prefix) + 5.0F : this.x + 7.0F;
      }
   }

   private float textW() {
      return this.w - (this.textX() - this.x) - 6.0F;
   }

   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      boolean flag = clickGuiScreen.focusedField() == this;
      float f2 = this.focusDamp.step(flag, h);
      float f3 = this.hoverDamp.step(clickGuiScreen.canHover() && this.contains(f, g), h);
      this.errorFlash = Math.max(0.0F, this.errorFlash - h * 1.6F);
      float f4 = ThemeManager.r(5.0F);
      Draw2D.round(arg, this.x, this.y, this.w, this.h, f4, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, Math.max(f3, f2)));
      int i = Colors.lerp(Colors.lerp(ThemeManager.stroke, ThemeManager.textMuted, f3 * 0.4F), ThemeManager.accent(170), f2);
      Draw2D.outline(arg, this.x, this.y, this.w, this.h, f4, 1.0F, Colors.lerp(i, -1750963, this.errorFlash));
      PanelEffects.inset(arg, this.x, this.y, this.w, this.h, f4, ThemeManager.lightness());
      float f5 = this.y + this.h * 0.5F;
      if (this.icon != null) {
         IconRenderer.draw(arg, this.icon, this.x + 9.5F, f5, 7.0F, Colors.lerp(ThemeManager.textMuted, ThemeManager.accent(), f2));
      } else if (this.prefix != null) {
         UiKit.SMALL.draw(arg, this.prefix, this.x + 7.0F, UiKit.SMALL.centerTop(f5), Colors.lerp(ThemeManager.textMuted, ThemeManager.accent(), f2));
      }

      float f6 = this.textX();
      float f7 = this.textW();
      String text2 = this.text.substring(0, Math.min(this.cursor, this.text.length()));
      float f8 = UiKit.LABEL.width(text2);
      float f9 = Math.max(0.0F, Math.min(f8 - f7 + 4.0F, UiKit.LABEL.width(this.text) - f7 + 4.0F));
      float f10 = this.scrollDamp.step(Math.max(0.0F, f9), h);
      Draw2D.pushScissor(arg, f6 - 1.0F, this.y, f7 + 2.0F, this.h);
      if (this.text.isEmpty()) {
         UiKit.LABEL.draw(arg, Localization.t(this.placeholder), f6, UiKit.LABEL.centerTop(f5), Colors.mulAlpha(ThemeManager.textMuted, 1.0F - 0.4F * f2));
      } else {
         if (this.selectAll && flag) {
            Draw2D.round(arg, f6 - f10 - 1.0F, f5 - 5.0F, UiKit.LABEL.width(this.text) + 2.0F, 10.0F, 2.0F, ThemeManager.accent(70));
         }

         UiKit.LABEL.draw(arg, this.text, f6 - f10, UiKit.LABEL.centerTop(f5), ThemeManager.text);
      }

      if (flag) {
         float f11 = this.caretDamp.step(f6 - f10 + f8, h);
         boolean flag2 = System.currentTimeMillis() - this.lastInputAt < 500L || System.currentTimeMillis() / 530L % 2L == 0L;
         if (flag2 && !this.selectAll) {
            Draw2D.round(arg, f11, f5 - 4.5F, 1.0F, 9.0F, 0.5F, ThemeManager.accent());
         }
      } else {
         this.caretDamp.set(f6 - f10 + f8);
      }

      Draw2D.popScissor(arg);
   }

   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (!this.contains(f, g)) {
         return false;
      } else {
         clickGuiScreen.focus(this);
         if (i == 1) {
            this.setText("");
            return true;
         } else {
            this.selectAll = false;
            float f2 = f - this.textX() + this.scrollDamp.get();
            int i2 = this.text.length();

            for (int i3 = 0; i3 <= this.text.length(); i3++) {
               if (UiKit.LABEL.width(this.text.substring(0, i3)) >= f2 - 2.0F) {
                  i2 = i3;
                  break;
               }
            }

            this.cursor = i2;
            return true;
         }
      }
   }

   public boolean keyPressed(ClickGuiScreen clickGuiScreen, int i, int j) {
      boolean flag = (j & 2) != 0;
      this.lastInputAt = System.currentTimeMillis();
      switch (i) {
         case 65:
            if (!flag) {
               return false;
            }

            this.selectAll = !this.text.isEmpty();
            break;
         case 67:
            if (!flag) {
               return false;
            }

            Minecraft.getInstance().keyboardHandler.setClipboard(this.text);
            break;
         case 86:
            if (!flag) {
               return false;
            }

            String text2 = Minecraft.getInstance().keyboardHandler.getClipboard();
            if (text2 != null) {
               this.insert(text2.replace("\n", " ").replace("\r", ""));
            }
            break;
         case 256:
            clickGuiScreen.focus(null);
            break;
         case 257:
         case 335:
            if (this.onSubmit != null) {
               this.onSubmit.run();
            } else {
               clickGuiScreen.focus(this.next);
            }
            break;
         case 258:
            clickGuiScreen.focus(this.next);
            break;
         case 259:
            if (this.selectAll || flag) {
               this.apply("", 0);
            } else if (this.cursor > 0) {
               this.apply(this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor), this.cursor - 1);
            }
            break;
         case 261:
            if (this.selectAll) {
               this.apply("", 0);
            } else if (this.cursor < this.text.length()) {
               this.apply(this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1), this.cursor);
            }
            break;
         case 262:
            this.cursor = this.selectAll ? this.text.length() : Math.min(this.text.length(), this.cursor + 1);
            this.selectAll = false;
            break;
         case 263:
            this.cursor = this.selectAll ? 0 : Math.max(0, this.cursor - 1);
            this.selectAll = false;
            break;
         case 268:
            this.cursor = 0;
            this.selectAll = false;
            break;
         case 269:
            this.cursor = this.text.length();
            this.selectAll = false;
            break;
         default:
            return false;
      }

      return true;
   }

   public void charTyped(String string) {
      this.lastInputAt = System.currentTimeMillis();
      this.insert(string);
   }

   private void insert(String string) {
      StringBuilder stringBuilder = new StringBuilder();
      string.codePoints().filter(this.filter).forEach(stringBuilder::appendCodePoint);
      if (!stringBuilder.isEmpty()) {
         String text2 = this.selectAll ? "" : this.text;
         int i = this.selectAll ? 0 : this.cursor;
         String text3 = text2.substring(0, i) + stringBuilder + text2.substring(i);
         if (text3.length() <= this.maxLength) {
            this.apply(text3, i + stringBuilder.length());
         }
      }
   }

   private void apply(String string, int i) {
      this.text = string;
      this.cursor = Math.max(0, Math.min(string.length(), i));
      this.selectAll = false;
      if (this.onChange != null) {
         this.onChange.accept(this.text);
      }
   }

   public void focusGained() {
      this.cursor = this.text.length();
      this.selectAll = false;
      this.lastInputAt = System.currentTimeMillis();
   }
}
