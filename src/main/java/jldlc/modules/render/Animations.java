package jldlc.modules.render;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.EasingFunctions;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BeforeRender;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.GuiMessage.Line;
import org.joml.Matrix3x2fStack;

public class Animations extends Module {
   private static Animations instance;
   private static boolean hudHooksInstalled;
   private final BoolSetting tabSetting = this.add(new BoolSetting("Tab", true));
   private final BoolSetting chatSetting = this.add(new BoolSetting("Chat", true));
   private final BoolSetting inventorySetting = this.add(new BoolSetting("Inventory", true));
   private final NumberSetting speedSetting = this.add(new NumberSetting("Speed", 1.0, 0.5, 2.0, 0.1));
   private static float tabProgress;
   private static long lastNanoTime;
   private static Field chatLinesField;
   private static boolean chatAnimationFailed;
   private static Object lastTopLine;
   private static long lastChatChange;
   private static final Map<Screen, Long> screenOpenTimes = new WeakHashMap<>();
   private static boolean transformPushed;

   public Animations() {
      super("Animations", "Smooth tab list, chat and inventories", Category.RENDER);
      instance = this;
      this.setEnabled(true);
      installHudHooks();
   }

   private static boolean featureEnabled(BoolSetting boolSetting) {
      return instance != null && instance.isEnabled() && boolSetting.get();
   }

   private static float scaledDuration(float f) {
      return f / (float)Math.max(0.2, instance.speedSetting.get());
   }

   private static void installHudHooks() {
      if (!hudHooksInstalled) {
         hudHooksInstalled = true;

         try {
            HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, hudElement -> wrapTabElement(hudElement));
            HudElementRegistry.replaceElement(VanillaHudElements.CHAT, hudElement -> wrapChatElement(hudElement));
         } catch (Throwable throwable) {
            JLog.out.println("tab / chat animations unavailable: " + throwable);
         }
      }
   }

   private static HudElement wrapTabElement(HudElement hudElement) {
      return (arg, arg2) -> {
         if (instance != null && featureEnabled(instance.tabSetting)) {
            try {
               renderTab(arg, arg2, hudElement);
            } catch (Throwable throwable) {
               JLog.out.println("tab animation failed: " + throwable);
               instance.tabSetting.set(false);
            }
         } else {
            tabProgress = 0.0F;
            hudElement.render(arg, arg2);
         }
      };
   }

   private static void renderTab(GuiGraphics arg, DeltaTracker arg2, HudElement hudElement) {
      Minecraft client = Minecraft.getInstance();
      long l = System.nanoTime();
      float f = lastNanoTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - lastNanoTime) / 1.0E9F);
      lastNanoTime = l;
      Scoreboard scoreboard = client.level.getScoreboard();
      Objective scoreboardObjective = scoreboard.getDisplayObjective(DisplaySlot.LIST);
      int i = client.player.connection.getListedOnlinePlayers().size();
      boolean flag = client.options.keyPlayerList.isDown() && (!client.isLocalServer() || i > 1 || scoreboardObjective != null);
      tabProgress = EasingFunctions.clamp01(tabProgress + (flag ? f / scaledDuration(0.24F) : -f / scaledDuration(0.16F)));
      if (!(tabProgress <= 0.0F) && (!(tabProgress >= 1.0F) || !flag)) {
         float f2 = tabProgress * tabProgress * (3.0F - 2.0F * tabProgress);
         int i2 = arg.guiWidth();
         int i3 = i;

         for (int i4 = 1; i3 > 20; i3 = (i + i4 - 1) / i4) {
            i4++;
         }

         float f3 = 10.0F + i3 * 9.0F + 50.0F;
         arg.enableScissor(0, 0, i2, Math.max(1, Math.round(4.0F + f2 * f3)));
         Matrix3x2fStack matrix3x2fStack = arg.pose();
         matrix3x2fStack.pushMatrix();
         float f4 = 0.94F + 0.06F * f2;
         matrix3x2fStack.translate(i2 * 0.5F, 10.0F - (1.0F - f2) * 6.0F);
         matrix3x2fStack.scale(f4, f4);
         matrix3x2fStack.translate(-i2 * 0.5F, -10.0F);

         try {
            if (flag) {
               hudElement.render(arg, arg2);
            } else {
               arg.nextStratum();
               client.gui.getTabList().render(arg, i2, scoreboard, scoreboardObjective);
            }
         } finally {
            matrix3x2fStack.popMatrix();
            arg.disableScissor();
         }
      } else {
         hudElement.render(arg, arg2);
      }
   }

   private static HudElement wrapChatElement(HudElement hudElement) {
      return (arg, arg2) -> {
         if (instance != null && featureEnabled(instance.chatSetting) && !chatAnimationFailed) {
            float f = 0.0F;

            try {
               f = chatSlideOffset(Minecraft.getInstance());
            } catch (Throwable throwable) {
               chatAnimationFailed = true;
               JLog.out.println("chat animation unavailable: " + throwable);
            }

            if (f < 0.05F) {
               hudElement.render(arg, arg2);
            } else {
               Matrix3x2fStack matrix3x2fStack = arg.pose();
               matrix3x2fStack.pushMatrix();
               matrix3x2fStack.translate(0.0F, f);

               try {
                  hudElement.render(arg, arg2);
               } finally {
                  matrix3x2fStack.popMatrix();
               }
            }
         } else {
            hudElement.render(arg, arg2);
         }
      };
   }

   private static float chatSlideOffset(Minecraft arg) throws IllegalAccessException {
      ChatComponent chatHud = arg.gui.getChat();
      if (chatLinesField == null) {
         for (Field field : ChatComponent.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())
               && field.getType() == List.class
               && field.getGenericType() instanceof ParameterizedType parameterizedType
               && parameterizedType.getActualTypeArguments().length == 1
               && parameterizedType.getActualTypeArguments()[0] == Line.class) {
               field.setAccessible(true);
               chatLinesField = field;
            }
         }

         if (chatLinesField == null) {
            throw new IllegalStateException("chat lines not found");
         }
      }

      List list = (List)chatLinesField.get(chatHud);
      Object obj = list.isEmpty() ? null : list.get(0);
      long l = System.nanoTime();
      if (obj != lastTopLine) {
         if (lastTopLine != null && obj != null) {
            lastChatChange = l;
         }

         lastTopLine = obj;
      }

      float f2 = EasingFunctions.clamp01((float)(l - lastChatChange) / 1.0E9F / scaledDuration(0.28F));
      if (f2 >= 1.0F) {
         return 0.0F;
      } else {
         double d2 = (Double)arg.options.chatLineSpacing().get();
         double d = (Double)arg.options.chatScale().get();
         float f = (float)(9.0 * (d2 + 1.0) * d);
         return (1.0F - EasingFunctions.outCubic(f2)) * f;
      }
   }

   public static void attach(Screen arg) {
      if (instance != null && (arg instanceof AbstractContainerScreen || arg instanceof ChatScreen)) {
         screenOpenTimes.putIfAbsent(arg, System.nanoTime());
         ScreenEvents.beforeRender(arg).register((BeforeRender)(argx, arg2, i, j, f) -> pushScreenTransform(argx, arg2));
         ScreenEvents.afterRender(arg).register((AfterRender)(argx, arg2, i, j, f) -> popScreenTransform(arg2));
      }
   }

   private static void pushScreenTransform(Screen arg, GuiGraphics arg2) {
      transformPushed = false;
      Long num = screenOpenTimes.get(arg);
      if (num != null) {
         boolean flag = arg instanceof ChatScreen;
         if (featureEnabled(flag ? instance.chatSetting : instance.inventorySetting)) {
            float f = EasingFunctions.clamp01((float)(System.nanoTime() - num) / 1.0E9F / scaledDuration(flag ? 0.2F : 0.26F));
            if (!(f >= 1.0F)) {
               Matrix3x2fStack matrix3x2fStack = arg2.pose();
               matrix3x2fStack.pushMatrix();
               transformPushed = true;
               if (flag) {
                  matrix3x2fStack.translate(0.0F, (1.0F - EasingFunctions.outCubic(f)) * 16.0F);
               } else {
                  float f2 = EasingFunctions.outBack(f);
                  int i = arg.width;
                  int i2 = arg.height;
                  float f3 = 0.9F + 0.1F * f2;
                  float f4 = (1.0F - EasingFunctions.outCubic(f)) * 10.0F;
                  if (f3 < 1.0F) {
                     int i3 = (int)Math.ceil(i * 0.5F - i * 0.5F * f3);
                     int i4 = (int)Math.floor(i * 0.5F + i * 0.5F * f3);
                     int i5 = (int)Math.ceil(i2 * 0.5F + f4 - i2 * 0.5F * f3);
                     int i6 = (int)Math.floor(i2 * 0.5F + f4 + i2 * 0.5F * f3);
                     fillGradientRect(arg2, 0, 0, i, i5, i2);
                     fillGradientRect(arg2, 0, i6, i, i2, i2);
                     fillGradientRect(arg2, 0, i5, i3, i6, i2);
                     fillGradientRect(arg2, i4, i5, i, i6, i2);
                  }

                  matrix3x2fStack.translate(i * 0.5F, i2 * 0.5F + f4);
                  matrix3x2fStack.scale(f3, f3);
                  matrix3x2fStack.translate(-i * 0.5F, -i2 * 0.5F);
               }
            }
         }
      }
   }

   private static void fillGradientRect(GuiGraphics arg, int i, int j, int k, int l, int m) {
      if (k > i && l > j) {
         arg.fillGradient(i, j, k, l, edgeColor((float)j / m), edgeColor((float)l / m));
      }
   }

   private static int edgeColor(float f) {
      int i = Math.round(192.0F + 16.0F * Math.max(0.0F, Math.min(1.0F, f)));
      return i << 24 | 1052688;
   }

   private static void popScreenTransform(GuiGraphics arg) {
      if (transformPushed) {
         transformPushed = false;
         arg.pose().popMatrix();
      }
   }
}
