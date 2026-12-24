package jldlc.internal;

import jldlc.gui.screens.MainMenuScreen;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BeforeRender;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Button.Plain;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

public final class VanillaButtonSkin {
   public static final boolean ENABLED = !"false".equalsIgnoreCase(System.getProperty("jldlc.buttons"));
   private static final Map<AbstractWidget, WidgetSkinState> widgetStates = new WeakHashMap<>();
   private static Field childrenField;
   private static Field sliderValueField;
   private static boolean fieldsResolved;
   private static boolean disabled;

   private VanillaButtonSkin() {
   }

   public static void attach(Screen arg) {
      if (ENABLED && !disabled && !(arg instanceof MainMenuScreen) && !EmergencyShutdown.armed()) {
         try {
            wrapScreenWidgets(arg);
            ScreenEvents.beforeRender(arg).register((BeforeRender)(argx, arg2, i, j, f) -> wrapScreenWidgets(argx));
         } catch (Throwable throwable) {
            disabled = true;
            System.out.println("button skin off: " + throwable);
         }
      }
   }

   private static void wrapScreenWidgets(Screen arg) {
      if (!disabled && !EmergencyShutdown.armed()) {
         if (!fieldsResolved) {
            fieldsResolved = true;
            childrenField = MappedFieldAccess.find(
               Screen.class,
               "net.minecraft.class_437",
               "field_33816",
               "Ljava/util/List;"
            );
            sliderValueField = MappedFieldAccess.find(
               AbstractSliderButton.class,
               "net.minecraft.class_357",
               "field_22753",
               "D"
            );
         }

         if (childrenField == null) {
            disabled = true;
         } else {
            List list;
            try {
               list = (List)childrenField.get(arg);
            } catch (IllegalAccessException illegalAccessException) {
               disabled = true;
               return;
            }

            int i = 0;

            for (int i2 = 0; i2 < list.size(); i2++) {
               Renderable drawable = (Renderable)list.get(i2);
               if (!(drawable instanceof StaggeredWidgetRenderable) && !(drawable instanceof SkinnedSelectionList)) {
                  if (drawable instanceof AbstractWidget clickableWidget && isSkinnableWidget(clickableWidget)) {
                     list.set(i2, new StaggeredWidgetRenderable(arg, clickableWidget, Math.min(i++, 14) * 0.018F));
                  } else if (drawable instanceof AbstractSelectionList entryListWidget) {
                     list.set(i2, new SkinnedSelectionList(arg, entryListWidget));
                  }
               } else {
                  i++;
               }
            }
         }
      }
   }

   public static boolean isSkinnableWidget(AbstractWidget arg) {
      Class class2 = arg.getClass();
      return class2 == Plain.class || class2 == CycleButton.class || arg instanceof AbstractSliderButton;
   }

   public static void renderInvisible(GuiGraphics arg, AbstractWidget arg2, int i, int j, float f, float g) {
      if (arg2.visible) {
         float f2 = arg2.getAlpha();
         arg2.setAlpha(0.0F);

         try {
            arg2.render(arg, i, j, f);
         } finally {
            arg2.setAlpha(f2);
         }

         drawSkin(arg, arg2, i, j, f2, g);
      }
   }

   public static void drawSkin(GuiGraphics arg, AbstractWidget arg2, int i, int j, float f, float g) {
      if (!(f <= 0.003F)) {
         FrameClock.observe(arg);
         WidgetSkinState keg2 = widgetStates.computeIfAbsent(arg2, argx -> new WidgetSkinState(g));
         float f2 = MenuSceneRenderer.clock();
         float f3 = FrameClock.delta();
         float f4 = EasingFunctions.outCubic(EasingFunctions.clamp01((f2 - keg2.born - keg2.delay) / 0.26F));
         if (!(f4 <= 0.0F)) {
            boolean flag = arg2.active;
            Minecraft client = Minecraft.getInstance();
            boolean flag2 = arg2.isFocused() && client.getLastInputType().isKeyboard();
            float f5 = keg2.hover.step(flag && (arg2.isHovered() || flag2), f3);
            boolean flag3 = GLFW.glfwGetMouseButton(client.getWindow().handle(), 0) == 1;
            if (flag3 && !keg2.down && flag && arg2.isHovered()) {
               keg2.pressAt = f2;
               keg2.px = i - arg2.getX();
            }

            keg2.down = flag3;
            float f6 = EasingFunctions.clamp01((f2 - keg2.pressAt) / 0.5F);
            float f7 = f6 < 1.0F ? (float)Math.sin(Math.PI * EasingFunctions.clamp01(f6 * 2.6F)) : 0.0F;
            float f8 = arg2.getWidth();
            float f9 = arg2.getHeight();
            float f10 = Math.min(f9 * 0.5F, 5.0F);
            int i2 = MenuBackground.selected().accent;
            float f11 = 1.0F - 0.035F * f7;
            Matrix3x2fStack matrix3x2fStack = arg.pose();
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.translate(arg2.getX() + f8 * 0.5F, arg2.getY() + f9 * 0.5F + (1.0F - f4) * 4.0F);
            matrix3x2fStack.scale(f11, f11);
            matrix3x2fStack.translate(-f8 * 0.5F, -f9 * 0.5F);
            float f12 = f * f4;
            Draw2D.pushAlpha(f12);

            try {
               Draw2D.shadow(arg, 0.0F, 1.5F, f8, f9, f10, 7.0F, rgba(0, 0.2F + 0.1F * f5));
               Draw2D.round(arg, 0.0F, 0.0F, f8, f9, f10, rgba(658965, flag ? 0.5F + 0.12F * f5 : 0.3F));
               if (f5 > 0.01F) {
                  Draw2D.round(arg, 0.0F, 0.0F, f8, f9, f10, rgba(i2, 0.11F * f5));
               }

               Draw2D.gradient(
                  arg,
                  0.0F,
                  0.0F,
                  f8,
                  f9 * 0.5F,
                  f10,
                  f10,
                  0.0F,
                  0.0F,
                  rgba(16777215, 0.06F),
                  rgba(16777215, 0.06F),
                  rgba(16777215, 0.0F),
                  rgba(16777215, 0.0F)
               );
               if (arg2 instanceof AbstractSliderButton) {
                  drawSlider(arg, arg2, f8, f9, f10, f5, i2, flag);
               }

               int i3 = WordmarkRenderer.mix(16777215, i2, f5);
               Draw2D.outlineGradientV(
                  arg,
                  0.0F,
                  0.0F,
                  f8,
                  f9,
                  f10,
                  0.6F,
                  rgba(i3, (flag ? 0.17F : 0.08F) + 0.45F * f5),
                  rgba(i3, (flag ? 0.05F : 0.03F) + 0.25F * f5)
               );
               if (f6 < 1.0F) {
                  float f13 = f8 * EasingFunctions.outCubic(f6);
                  float f14 = Math.max(0.0F, keg2.px - f13);
                  float f15 = Math.min(f8, keg2.px + f13);
                  Draw2D.round(arg, f14, 0.0F, f15 - f14, f9, f10, rgba(WordmarkRenderer.mix(16777215, i2, 0.4F), 0.24F * (1.0F - f6)));
                  float f16 = 5.0F * EasingFunctions.outCubic(f6);
                  Draw2D.outline(arg, -f16, -f16, f8 + 2.0F * f16, f9 + 2.0F * f16, f10 + f16, 0.8F, rgba(i2, 0.6F * (1.0F - f6)));
               }

               drawLabel(arg, arg2, f8, f9, f5, flag, f12);
            } finally {
               Draw2D.popAlpha();
               matrix3x2fStack.popMatrix();
            }
         }
      }
   }

   private static void drawSlider(GuiGraphics arg, AbstractWidget arg2, float f, float g, float h, float i, int j, boolean bl) {
      double d = 0.0;

      try {
         d = sliderValueField != null ? sliderValueField.getDouble(arg2) : 0.0;
      } catch (IllegalAccessException illegalAccessException) {
      }

      float f2 = (float)Math.max(0.0, Math.min(1.0, d));
      float f3 = Math.max(h, 5.0F);
      float f4 = f - f3 * 2.0F;
      float f5 = f3 + f4 * f2;
      Draw2D.round(arg, 0.0F, 0.0F, Math.max(h * 2.0F, f5), g, h, rgba(j, (bl ? 0.12F : 0.06F) + 0.08F * i));
      float f6 = g - 3.6F;
      Draw2D.round(arg, f3, f6 - 0.5F, f4, 1.0F, 0.5F, rgba(16777215, 0.14F));
      Draw2D.round(arg, f3, f6 - 0.5F, f5 - f3, 1.0F, 0.5F, rgba(j, bl ? 0.9F : 0.4F));
      Draw2D.circle(arg, f5, f6, 1.7F + 0.5F * i, rgba(WordmarkRenderer.mix(16777215, j, 0.2F), bl ? 1.0F : 0.5F));
   }

   private static void drawLabel(GuiGraphics arg, AbstractWidget arg2, float f, float g, float h, boolean bl, float i) {
      Component message = arg2.getMessage();
      String text = message.getString();
      int i2 = bl ? WordmarkRenderer.mix(15133683, 16777215, h) : 8028814;
      FontFace vdn2 = FontRegistry.semibold(6.9F);
      if ((!bl || isPlainText(message)) && fontCanRender(vdn2, text)) {
         String text3 = vdn2.ellipsize(text, f - 8.0F);
         vdn2.drawCentered(arg, text3, f * 0.5F, vdn2.centerTop(g * 0.5F), rgba(i2, 1.0F));
      } else {
         Font font = Minecraft.getInstance().font;
         int i3 = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, i)));
         if (i3 >= 5) {
            int i4 = font.width(message);
            if (i4 <= f - 6.0F) {
               arg.drawString(font, message, Math.round((f - i4) * 0.5F), Math.round(g * 0.5F - 4.0F), i3 << 24 | 16777215, false);
            } else {
               String text2 = font.plainSubstrByWidth(text, Math.max(0, Math.round(f - 6.0F) - font.width("..."))) + "...";
               arg.drawString(
                  font, text2, Math.round((f - font.width(text2)) * 0.5F), Math.round(g * 0.5F - 4.0F), i3 << 24 | i2 & 16777215, false
               );
            }
         }
      }
   }

   private static boolean isPlainText(Component arg) {
      Optional opt = arg.visit((argx, string) -> argx.getColor() != null ? Optional.of(Boolean.TRUE) : Optional.empty(), Style.EMPTY);
      return opt.isEmpty();
   }

   private static boolean fontCanRender(FontFace arg, String string) {
      int i = 0;

      while (i < string.length()) {
         int i2 = string.codePointAt(i);
         if (!Character.isWhitespace(i2) && !arg.canDisplay(i2)) {
            return false;
         }

         i += Character.charCount(i2);
      }

      return true;
   }

   private static int rgba(int i, float f) {
      return WordmarkRenderer.rgba(i, f);
   }
}
