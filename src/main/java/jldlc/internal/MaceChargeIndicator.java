package jldlc.internal;

import jldlc.Jldlc;
import jldlc.modules.Module;
import jldlc.modules.render.ViewModel;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.DeltaTracker;

public final class MaceChargeIndicator {
   private static final FontFace font = FontRegistry.semibold(6.0F);
   private static final SmoothDamp chargeFade = new SmoothDamp(10.0F);
   private static final SmoothDamp smashFade = new SmoothDamp(12.0F);
   private static final SmoothDamp readyFade = new SmoothDamp(6.0F);
   private static long lastFrame = -1L;
   private static float chargedTime;

   private MaceChargeIndicator() {
   }

   private static boolean maceChargeEnabled() {
      if (Jldlc.getInstance().getModuleManager() == null) {
         return false;
      } else {
         for (Module module : Jldlc.getInstance().getModuleManager().getModules()) {
            if (module instanceof ViewModel viewModel && viewModel.maceCharge()) {
               return true;
            }
         }

         return false;
      }
   }

   public static float smashBonus(double d) {
      if (d <= 1.5) {
         return 0.0F;
      } else if (d <= 3.0) {
         return (float)(4.0 * d);
      } else {
         return d <= 8.0 ? (float)(12.0 + 2.0 * (d - 3.0)) : (float)(22.0 + (d - 8.0));
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      if (player != null && !client.options.hideGui && client.screen == null && client.options.getCameraType().isFirstPerson()) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != lastFrame) {
            lastFrame = FrameClock.frame();
            float f = FrameClock.delta();
            boolean flag = player.getMainHandItem().is(Items.MACE) && maceChargeEnabled();
            float f2 = arg2.getGameTimeDeltaPartialTick(true);
            float f3 = flag ? player.getAttackStrengthScale(f2) : 1.0F;
            double d = player.fallDistance;
            boolean flag2 = flag && !player.onGround() && !player.isFallFlying() && d > 1.5;
            chargedTime = f3 >= 0.999F ? chargedTime + f : 0.0F;
            boolean flag3 = flag && (f3 < 0.999F || chargedTime < 0.6F || flag2);
            float f4 = chargeFade.step(flag3, f);
            float f5 = smashFade.step(flag2, f);
            float f6 = readyFade.step(f3 >= 0.999F, f);
            if (!(f4 <= 0.01F)) {
               Draw2D.beginFrame();
               float f7 = arg.guiWidth() * 0.5F;
               float f8 = arg.guiHeight() * 0.5F;
               float f9 = 11.0F;
               int i = Colors.lerp(ThemeManager.accent() | 0xFF000000, -11443, f5);
               Draw2D.pushAlpha(f4);
               Draw2D.arc(arg, f7, f8, f9, 1.6F, 0.0F, 1.0F, 1090519039);
               Draw2D.arc(arg, f7, f8, f9, 1.6F, 0.0F, Math.max(0.001F, f3), i);
               float f10 = Math.max(f6 * (1.0F - Math.min(1.0F, chargedTime / 0.6F)), f5);
               if (f10 > 0.02F) {
                  Draw2D.additive(true);
                  Draw2D.shadow(arg, f7 - f9, f8 - f9, f9 * 2.0F, f9 * 2.0F, f9, 5.0F, Colors.withAlpha(i, Math.round(70.0F * f10)));
                  Draw2D.additive(false);
               }

               if (f5 > 0.02F) {
                  float f11 = smashBonus(d);
                  float f12 = Math.min(1.0F, f11 / 22.0F);
                  Draw2D.pushAlpha(f5);
                  Draw2D.arc(arg, f7, f8, f9 + 3.2F, 1.2F, 0.0F, Math.max(0.001F, f12), Colors.withAlpha(-5720, 230));
                  String text = "+" + Math.round(f11);
                  font.drawCentered(arg, text, f7, font.centerTop(f8 + f9 + 9.0F), -8054);
                  Draw2D.popAlpha();
               }

               Draw2D.popAlpha();
            }
         }
      }
   }
}
