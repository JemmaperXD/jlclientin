package jldlc.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.TextColor;

public final class MixedTextRenderer {
   private static final int svq = -1;
   private static final float svr = 7.0F;

   private MixedTextRenderer() {
   }

   static List<TextRun> of(Component arg, ScaledFontFace arg2) {
      ArrayList list = new ArrayList();
      arg.visit((arg2x, string) -> {
         splitRun(list, arg2x, string, arg2);
         return Optional.empty();
      }, Style.EMPTY);
      return list;
   }

   private static void splitRun(List<TextRun> list, Style arg, String string, ScaledFontFace arg2) {
      int i = arg.getColor() != null ? 0xFF000000 | arg.getColor().getValue() : -1;
      boolean flag = arg.getFont() != null && !FontDescription.DEFAULT.equals(arg.getFont());
      int i2 = i;
      boolean flag2 = arg.isBold();
      boolean flag3 = arg.isObfuscated();
      StringBuilder stringBuilder = new StringBuilder();
      StringBuilder stringBuilder2 = new StringBuilder();
      int i3 = 0;

      while (i3 < string.length()) {
         int i4 = string.codePointAt(i3);
         i3 += Character.charCount(i4);
         if (i4 == 167 && i3 < string.length()) {
            flushRuns(list, stringBuilder, stringBuilder2, arg, i2, flag2);
            ChatFormatting formatting = ChatFormatting.getByCode(string.charAt(i3++));
            if (formatting != null) {
               if (formatting == ChatFormatting.RESET) {
                  i2 = i;
                  flag2 = arg.isBold();
                  flag3 = arg.isObfuscated();
               } else if (formatting.isColor() && formatting.getColor() != null) {
                  i2 = 0xFF000000 | formatting.getColor();
                  flag2 = false;
                  flag3 = false;
               } else if (formatting == ChatFormatting.BOLD) {
                  flag2 = true;
               } else if (formatting == ChatFormatting.OBFUSCATED) {
                  flag3 = true;
               }
            }
         } else {
            boolean flag4 = flag || flag3 || isSurrogate(i4) || !arg2.font().canDisplay(i4);
            if (flag4) {
               if (!stringBuilder.isEmpty()) {
                  flushRuns(list, stringBuilder, null, arg, i2, flag2);
               }

               stringBuilder2.appendCodePoint(i4);
            } else {
               if (!stringBuilder2.isEmpty()) {
                  flushRuns(list, null, stringBuilder2, arg, i2, flag2);
               }

               stringBuilder.appendCodePoint(i4);
            }
         }
      }

      flushRuns(list, stringBuilder, stringBuilder2, arg, i2, flag2);
   }

   private static void flushRuns(List<TextRun> list, StringBuilder stringBuilder, StringBuilder stringBuilder2, Style arg, int i, boolean bl) {
      if (stringBuilder != null && !stringBuilder.isEmpty()) {
         list.add(new TextRun(stringBuilder.toString(), i, bl, null));
         stringBuilder.setLength(0);
      }

      if (stringBuilder2 != null && !stringBuilder2.isEmpty()) {
         Style style = arg.withColor(TextColor.fromRgb(i & 16777215)).withBold(bl);
         list.add(new TextRun(stringBuilder2.toString(), i, bl, Component.literal(stringBuilder2.toString()).setStyle(style)));
         stringBuilder2.setLength(0);
      }
   }

   private static boolean isSurrogate(int i) {
      return Character.getType(i) == 18;
   }

   private static float vanillaScale(ScaledFontFace arg) {
      return arg.capHeight() * 1.2F / 7.0F;
   }

   static float width(List<TextRun> list, ScaledFontFace arg, ScaledFontFace arg2) {
      Font font = Minecraft.getInstance().font;
      float f = 0.0F;

      for (TextRun svi2 : list) {
         f += svi2.svm != null ? font.width(svi2.svm) * vanillaScale(arg) : (svi2.svl ? arg2 : arg).width(svi2.svj);
      }

      return f;
   }

   static float draw(GuiGraphics arg, List<TextRun> list, float f, float g, ScaledFontFace arg2, ScaledFontFace arg3, int i) {
      Font font = Minecraft.getInstance().font;
      float f2 = g + arg2.capHeight() * 0.5F;

      for (TextRun svi2 : list) {
         if (svi2.svm != null) {
            float f3 = vanillaScale(arg2);
            arg.pose().pushMatrix();
            arg.pose().translate(f, f2 - 7.0F * f3);
            arg.pose().scale(f3, f3);
            arg.drawString(font, svi2.svm, 0, 0, Draw2D.fade(-1), false);
            arg.pose().popMatrix();
            f += font.width(svi2.svm) * f3;
         } else {
            ScaledFontFace swb2 = svi2.svl ? arg3 : arg2;
            float f4 = swb2.centerTop(g);
            if (i >>> 24 != 0) {
               swb2.draw(arg, svi2.svj, f + 0.55F, f4 + 0.55F, i);
            }

            f = swb2.draw(arg, svi2.svj, f, f4, svi2.svk);
         }
      }

      return f;
   }
}
