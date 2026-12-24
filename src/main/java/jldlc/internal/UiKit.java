package jldlc.internal;

import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.platform.InputConstants.Type;
import org.lwjgl.glfw.GLFW;

public final class UiKit {
   public static final FontFace LOGO = FontRegistry.bold(12.5F);
   public static final FontFace TAB = FontRegistry.medium(7.5F);
   static final FontFace SECTION = FontRegistry.semibold(5.5F);
   public static final FontFace TITLE = FontRegistry.semibold(12.0F);
   public static final FontFace SUBTITLE = FontRegistry.regular(6.5F);
   public static final FontFace CARD_TITLE = FontRegistry.semibold(7.5F);
   public static final FontFace LABEL = FontRegistry.regular(7.0F);
   public static final FontFace VALUE = FontRegistry.medium(6.5F);
   public static final FontFace SMALL = FontRegistry.medium(5.5F);
   public static final FontFace NAME = FontRegistry.medium(7.0F);
   public static final FontFace AVATAR = FontRegistry.bold(7.5F);
   static final float ICON = 9.5F;
   static final float ICON_SMALL = 7.0F;
   public static final float SWITCH_W = 17.0F;
   public static final float SWITCH_H = 9.5F;

   private UiKit() {
   }

   public static boolean inside(double d, double e, float f, float g, float h, float i) {
      return d >= f && d < f + h && e >= g && e < g + i;
   }

   public static void drawSwitch(GuiGraphics arg, float f, float g, float h, float i) {
      float f2 = 4.75F;
      float f3 = ThemeManager.lightness();
      Draw2D.round(arg, f, g, 17.0F, 9.5F, f2, Colors.lerp(ThemeManager.track, ThemeManager.fieldHover, i * 0.6F));
      if (h > 0.01F) {
         Draw2D.pushAlpha(h);
         Draw2D.gradientH(arg, f, g, 17.0F, 9.5F, f2, ThemeManager.accent(), ThemeManager.accent2());
         Draw2D.popAlpha();
      }

      PanelEffects.inset(arg, f, g, 17.0F, 9.5F, f2, f3);
      float f4 = f2 - 1.5F;
      float f5 = f + f2 + 7.5F * h;
      float f6 = g + f2;
      float f7 = f4 * 0.9F * (1.0F - Math.abs(2.0F * h - 1.0F));
      float f8 = f4 * 2.0F + f7;
      Draw2D.shadow(arg, f5 - f8 * 0.5F, f6 - f4 + 0.7F, f8, f4 * 2.0F, f4, 1.4F, 1711276032);
      int i2 = Colors.lerp(ThemeManager.knob, -1, h);
      Draw2D.gradientV(arg, f5 - f8 * 0.5F, f6 - f4, f8, f4 * 2.0F, f4, Colors.lerp(i2, -1, 0.35F), Colors.shade(i2, 0.86F));
   }

   static void primaryButton(GuiGraphics arg, String string, Icons arg2, float f, float g, float h, float i, float j, float k) {
      float f2 = ThemeManager.r(5.0F);
      float f3 = 1.0F - 0.05F * k;
      arg.pose().pushMatrix();
      arg.pose().translate(f + h * 0.5F, g + i * 0.5F + 0.6F * k - 0.4F * j);
      arg.pose().scale(f3, f3);
      arg.pose().translate(-h * 0.5F, -i * 0.5F);
      PanelEffects.shadow(arg, 0.0F, 0.0F, h, i, f2, 0.4F + 0.6F * j - 0.4F * k, ThemeManager.lightness());
      Draw2D.gradientH(arg, 0.0F, 0.0F, h, i, f2, Colors.lerp(ThemeManager.accent(), -1, 0.1F * j), Colors.lerp(ThemeManager.accent2(), -1, 0.1F * j));
      PanelEffects.sheen(arg, 0.0F, 0.0F, h, i, f2, 1.8F);
      Draw2D.outlineGradientV(arg, 0.0F, 0.0F, h, i, f2, 1.0F, 1090519039, 268435456);
      drawButtonLabel(arg, string, arg2, h, i, ThemeManager.onAccent());
      arg.pose().popMatrix();
   }

   public static void secondaryButton(GuiGraphics arg, String string, Icons arg2, float f, float g, float h, float i, float j, float k) {
      float f2 = ThemeManager.r(5.0F);
      float f3 = 1.0F - 0.05F * k;
      float f4 = ThemeManager.lightness();
      arg.pose().pushMatrix();
      arg.pose().translate(f + h * 0.5F, g + i * 0.5F + 0.6F * k - 0.4F * j);
      arg.pose().scale(f3, f3);
      arg.pose().translate(-h * 0.5F, -i * 0.5F);
      PanelEffects.shadow(arg, 0.0F, 0.0F, h, i, f2, 0.2F + 0.6F * j - 0.2F * k, f4);
      Draw2D.round(arg, 0.0F, 0.0F, h, i, f2, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, j));
      PanelEffects.rim(arg, 0.0F, 0.0F, h, i, f2, f4, 0.7F + 0.5F * j);
      drawButtonLabel(arg, string, arg2, h, i, Colors.lerp(ThemeManager.textDim, ThemeManager.text, j));
      arg.pose().popMatrix();
   }

   private static void drawButtonLabel(GuiGraphics arg, String string, Icons arg2, float f, float g, int i) {
      float f2 = arg2 != null ? 7.0F + (string.isEmpty() ? 0.0F : 4.0F) : 0.0F;
      float f3 = VALUE.width(string) + f2;
      float f4 = (f - f3) * 0.5F;
      if (arg2 != null) {
         IconRenderer.draw(arg, arg2, f4 + 3.5F, g * 0.5F, 7.0F, i);
      }

      VALUE.draw(arg, string, f4 + f2, VALUE.centerTop(g * 0.5F), i);
   }

   static void iconButton(GuiGraphics arg, Icons arg2, float f, float g, float h, float i, boolean bl, float j) {
      if (!(j <= 0.01F)) {
         Draw2D.pushAlpha(j);
         int i2 = bl ? -1750963 : ThemeManager.accent();
         if (i > 0.01F || bl) {
            Draw2D.round(arg, f, g, h, h, ThemeManager.r(4.0F), bl ? Colors.withAlpha(-1750963, (int)(60.0F + 90.0F * i)) : Colors.withAlpha(i2, (int)(40.0F * i)));
         }

         int i3 = bl ? -1 : Colors.lerp(ThemeManager.textDim, i2, i);
         IconRenderer.draw(arg, arg2, f + h * 0.5F, g + h * 0.5F, 7.5F, i3);
         Draw2D.popAlpha();
      }
   }

   public static float drawChip(GuiGraphics arg, String string, float f, float g, int i, int j, float h) {
      float f2 = Math.max(16.0F, SMALL.width(string) + 9.0F);
      float f3 = 11.0F;
      float f4 = f - f2;
      float f5 = ThemeManager.r(3.5F);
      Draw2D.round(arg, f4, g - f3 * 0.5F, f2, f3, f5, Colors.lerp(ThemeManager.field, ThemeManager.fieldHover, h));
      Draw2D.outline(arg, f4, g - f3 * 0.5F, f2, f3, f5, 1.0F, j);
      PanelEffects.rim(arg, f4, g - f3 * 0.5F, f2, f3, f5, ThemeManager.lightness(), 0.5F);
      SMALL.drawCentered(arg, string, f4 + f2 * 0.5F, SMALL.centerTop(g), i);
      return f4;
   }

   public static String keyName(int i) {
      if (i == -1) {
         return Localization.s("None", "Нет");
      } else {
         int i2 = KeyCodes.mods(i);
         if (i2 != 0) {
            StringBuilder stringBuilder = new StringBuilder();
            if ((i2 & 2) != 0) {
               stringBuilder.append("CTRL + ");
            }

            if ((i2 & 1) != 0) {
               stringBuilder.append("SHIFT + ");
            }

            if ((i2 & 4) != 0) {
               stringBuilder.append("ALT + ");
            }

            return stringBuilder.append(keyName(KeyCodes.baseKey(i))).toString();
         } else if (KeyCodes.isMouse(i)) {
            int i3 = KeyCodes.mouseButton(i);

            return switch (i3) {
               case 0 -> Localization.s("LMB", "ЛКМ");
               case 1 -> Localization.s("RMB", "ПКМ");
               case 2 -> Localization.s("MMB", "СКМ");
               default -> Localization.s("Mouse ", "Мышь ") + (i3 + 1);
            };
         } else {
            switch (i) {
               case 32:
                  return Localization.s("Space", "Пробел");
               case 257:
                  return "Enter";
               case 258:
                  return "Tab";
               case 260:
                  return "Ins";
               case 261:
                  return "Del";
               case 262:
                  return Localization.s("Right", "Вправо");
               case 263:
                  return Localization.s("Left", "Влево");
               case 264:
                  return Localization.s("Down", "Вниз");
               case 265:
                  return Localization.s("Up", "Вверх");
               case 266:
                  return "PgUp";
               case 267:
                  return "PgDn";
               case 268:
                  return "Home";
               case 269:
                  return "End";
               case 280:
                  return "Caps";
               case 340:
                  return "LShift";
               case 341:
                  return "LCtrl";
               case 342:
                  return "LAlt";
               case 344:
                  return "RShift";
               case 345:
                  return "RCtrl";
               case 346:
                  return "RAlt";
               default:
                  if (i >= 290 && i <= 314) {
                     return "F" + (i - 290 + 1);
                  } else if (i >= 320 && i <= 329) {
                     return "Num" + (i - 320);
                  } else if ((i < 65 || i > 90) && (i < 48 || i > 57)) {
                     String text = GLFW.glfwGetKeyName(i, 0);
                     if (text != null && !text.isEmpty()) {
                        return text.toUpperCase();
                     } else {
                        try {
                           return Type.KEYSYM.getOrCreate(i).getDisplayName().getString();
                        } catch (RuntimeException runtimeException) {
                           return "#" + i;
                        }
                     }
                  } else {
                     return String.valueOf((char)i);
                  }
            }
         }
      }
   }
}
