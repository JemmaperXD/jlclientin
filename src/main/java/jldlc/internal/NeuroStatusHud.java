package jldlc.internal;

import jldlc.modules.combat.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

public final class NeuroStatusHud {
   private static final float ifw = 15.0F;
   private static final SmoothDamp animator = new SmoothDamp(10.0F);
   private static String lastText = "";
   private static int lastState;

   private NeuroStatusHud() {
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && !client.options.hideGui) {
         FrameClock.observe(arg);
         float f = FrameClock.delta();
         String text = null;
         int i = 0;
         TrainingMode tcw2 = TrainingCoordinator.mode();
         int i2 = NeuroRotation.stopKey();
         String text2 = i2 == -1
            ? Localization.s("stop in the studio", "стоп в студии")
            : UiKit.keyName(i2) + Localization.s(" — stop", " — стоп");
         if (tcw2 == TrainingMode.RECORD && TrainingCoordinator.walkRecorder() != null) {
            WalkTapeRecorder tyd2 = TrainingCoordinator.walkRecorder();
            String text5 = Localization.s("walking  ·  ", "ходьба  ·  ")
               + Math.round(tyd2.meters)
               + Localization.s(" m", " м")
               + "  ·  "
               + Localization.s("routes ", "маршрутов ")
               + tyd2.routes
               + "  ·  "
               + formatDuration(tyd2.seconds());
            text = tyd2.paused
               ? Localization.s("REC paused: ", "REC пауза: ") + reasonText(tyd2.pauseReason)
               : "REC  " + text5 + "  ·  " + text2;
            i = tyd2.paused ? 1 : 2;
         } else if (tcw2 == TrainingMode.RECORD && TrainingCoordinator.mineRecorder() != null) {
            MineTapeRecorder ttl2 = TrainingCoordinator.mineRecorder();
            String text4 = Localization.s("mine  ·  clicks ", "шахта  ·  клики ")
               + ttl2.blocks
               + "  ·  "
               + Localization.s("farmed ", "нафармил ")
               + ttl2.farmed
               + "  ·  "
               + formatDuration(ttl2.seconds());
            text = ttl2.paused
               ? Localization.s("REC paused: ", "REC пауза: ") + reasonText(ttl2.pauseReason)
               : "REC  " + text4 + "  ·  " + text2;
            i = ttl2.paused ? 1 : 2;
         } else if (tcw2 == TrainingMode.RECORD && TrainingCoordinator.recorder() != null) {
            TapeRecorder tkc2 = TrainingCoordinator.recorder();
            String text3 = Localization.s("hits ", "удары ")
               + tkc2.hits
               + "  ·  "
               + Localization.s("samples ", "семплы ")
               + tkc2.samples
               + "  ·  "
               + Localization.s("filtered ", "отсеяно ")
               + tkc2.failures
               + "  ·  "
               + formatDuration(tkc2.seconds());
            text = tkc2.paused
               ? Localization.s("REC paused: ", "REC пауза: ") + reasonText(tkc2.pauseReason)
               : "REC  " + text3 + "  ·  " + text2;
            i = tkc2.paused ? 1 : 2;
         } else if (tcw2 == TrainingMode.TEST) {
            text = Localization.s("MODEL TEST", "ТЕСТ МОДЕЛИ") + "  ·  " + text2;
            i = 3;
         } else if (TrainingCoordinator.fightRecorder() != null && !TrainingCoordinator.fightRecorder().paused) {
            text = Localization.s("REC fights  ·  hits ", "REC бои  ·  удары ") + TrainingCoordinator.fightRecorder().hits;
            i = 2;
         } else if (TrainingCoordinator.training() && client.screen == null) {
            TrainingJob tct2 = TrainingCoordinator.job();
            text = Localization.s("Training ", "Обучение ")
               + (tct2.progress.epoch + 1)
               + " / "
               + tct2.progress.epochs;
            i = 3;
         }

         if (text != null) {
            lastText = text;
            lastState = i;
         }

         float f2 = EasingFunctions.outCubic(animator.step(text != null, f));
         if (!(f2 < 0.01F)) {
            ThemeManager.beginHud();
            Draw2D.beginFrame();

            try {
               drawStatus(arg, lastText, lastState, f2);
            } finally {
               ThemeManager.endHud();
            }
         }
      }
   }

   private static void drawStatus(GuiGraphics arg, String string, int i, float f) {
      float f2 = arg.guiWidth();
      float f3 = i == 0 ? 0.0F : 9.0F;
      float f4 = 10.0F + f3 + UiKit.VALUE.width(string) + 10.0F;
      float f5 = (f2 - f4) * 0.5F;
      float f6 = 30.0F - (1.0F - f) * 8.0F;
      float f7 = ThemeManager.r(6.0F);
      Draw2D.pushAlpha(f);

      try {
         Draw2D.shadow(arg, f5, f6 + 1.5F, f4, 15.0F, f7, 8.0F, Colors.withAlpha(0, 70));
         Draw2D.round(arg, f5, f6, f4, 15.0F, f7, ThemeManager.hudFill(0.82F));
         Draw2D.outline(arg, f5, f6, f4, 15.0F, f7, 1.0F, ThemeManager.hudEdge());
         float f8 = f5 + 10.0F;
         float f9 = f6 + 7.5F;
         if (i != 0) {
            int i2 = switch (i) {
               case 1 -> -678620;
               case 2 -> -1750963;
               default -> ThemeManager.accent();
            };
            float f10 = i == 2 ? 0.55F + 0.45F * (float)Math.abs(Math.sin(System.currentTimeMillis() / 380.0)) : 1.0F;
            Draw2D.circle(arg, f8 + 2.5F, f9, 4.2F, Colors.withAlpha(i2, Math.round(60.0F * f10)));
            Draw2D.circle(arg, f8 + 2.5F, f9, 2.6F, Colors.withAlpha(i2, Math.round(255.0F * f10)));
            f8 += f3;
         }

         UiKit.VALUE.draw(arg, string, f8, UiKit.VALUE.centerTop(f9), ThemeManager.text);
      } finally {
         Draw2D.popAlpha();
      }
   }

   private static String formatDuration(int i) {
      return i / 60 + ":" + String.format("%02d", i % 60);
   }

   static String reasonText(String string) {
      return switch (string) {
         case "screen" -> Localization.s("menu open", "открыто меню");
         case "focus" -> Localization.s("window not focused", "окно не активно");
         case "dead" -> Localization.s("you are dead", "ты мёртв");
         case "aimassist" -> Localization.s(
            "turn the aim helpers off",
            "выключи AimAssist / LegitAim / MouseAssist"
         );
         case "mace" -> "AutoMace";
         case "automine" -> Localization.s("turn AutoMine off", "выключи AutoMine");
         case "farmer" -> "AncientFarmer";
         case "freecam" -> "FreeCam";
         case "pickaxe" -> Localization.s(
            "take a pickaxe", "возьми кирку в руку"
         );
         case "loot" -> Localization.s(
            "the bot is busy (looting, eating, inventory)",
            "бот занят (лут, еда, инвентарь)"
         );
         case "route" -> Localization.s(
            "no route yet", "маршрута пока нет"
         );
         case "module" -> Localization.s(
            "turn AutoEnd / AutoWarden on",
            "включи AutoEnd / AutoWarden"
         );
         default -> string;
      };
   }
}
