package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

public final class WalkRouteRenderer {
   private static final float[] segOut = new float[4];
   private static final float[] psw = new float[2];
   private static final double psx = 0.05;
   private static final double psy = 0.85;
   private static final double psz = 56.0;
   private static long lastFrame = -1L;

   private WalkRouteRenderer() {
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null
         && client.player != null
         && !client.options.hideGui
         && !EmergencyShutdown.armed()
         && !(client.screen instanceof ClickGuiScreen)
         && RouteStatus.visible()) {
         WalkTrackBuilder psf2 = RouteStatus.route();
         if (psf2 != null && psf2.track.n >= 2) {
            FrameClock.observe(arg);
            if (FrameClock.frame() != lastFrame) {
               lastFrame = FrameClock.frame();

               CameraProjection usn2;
               try {
                  usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), arg.guiWidth(), arg.guiHeight());
               } catch (Throwable throwable) {
                  return;
               }

               ThemeManager.update(FrameClock.delta() * (float)ThemeManager.ANIMATION.get());
               boolean flag2 = RouteStatus.guiding();
               int i = ThemeManager.accent();
               int i2 = Colors.lerp(i, -1, flag2 ? 0.25F : 0.1F);
               float f = flag2 ? 1.0F : 0.6F;
               WalkTrack tvt2 = psf2.track;
               double d = flag2 ? 0.85 : 0.05;
               int i3 = Math.max(0, Math.min(tvt2.n - 2, RouteStatus.at()));
               double d2 = tvt2.s[i3];
               Draw2D.beginFrame();
               Draw2D.beginBatch();

               try {
                  for (int i4 = i3; i4 + 1 < tvt2.n; i4++) {
                     double d3 = tvt2.s[i4] - d2;
                     if (d3 > 56.0) {
                        break;
                     }

                     double d4 = tvt2.x[i4];
                     double d5 = tvt2.y[i4] + d;
                     double d6 = tvt2.z[i4];
                     double d7 = tvt2.x[i4 + 1];
                     double d8 = tvt2.y[i4 + 1] + d;
                     double d9 = tvt2.z[i4 + 1];
                     if (usn2.projectSegment(d4, d5, d6, d7, d8, d9, 0.15F, segOut, psw)) {
                        float f2 = (float)Math.min(1.0, Math.min((d3 + 0.2) / 1.2, (56.0 - d3) / 12.0));
                        if (!(f2 <= 0.01F)) {
                           float f3 = usn2.unitsPerBlock(d7, d8, d9);
                           float f4 = Math.max(1.0F, Math.min(2.6F, f3 * 0.035F));
                           Draw2D.line(arg, segOut[0], segOut[1], segOut[2], segOut[3], f4 * 3.2F, Colors.withAlpha(i, Math.round(46.0F * f2 * f)));
                           Draw2D.line(arg, segOut[0], segOut[1], segOut[2], segOut[3], f4, Colors.withAlpha(i2, Math.round(225.0F * f2 * f)));
                           if ((tvt2.flag[i4 + 1] & 3) != 0 && (tvt2.flag[i4] & 3) == 0) {
                              drawMarker(arg, usn2, d7, d8, d9, 0.22, Colors.withAlpha(-678620, Math.round(220.0F * f2 * f)), f4);
                           }
                        }
                     }
                  }

                  int i5 = tvt2.n - 1;
                  if (tvt2.s[i5] - d2 <= 56.0
                     && flag2
                     && usn2.projectSegment(
                        tvt2.x[i5], tvt2.y[i5] + 0.05, tvt2.z[i5], tvt2.x[i5], tvt2.y[i5] + d, tvt2.z[i5], 0.15F, segOut, psw
                     )) {
                     Draw2D.line(arg, segOut[0], segOut[1], segOut[2], segOut[3], 1.4F, Colors.withAlpha(i2, 200));
                  }

                  if (tvt2.s[i5] - d2 <= 56.0) {
                     drawMarker(arg, usn2, tvt2.x[i5], tvt2.y[i5] + 0.05, tvt2.z[i5], 0.42, Colors.withAlpha(i2, Math.round(230.0F * f)), 1.6F);
                     drawMarker(arg, usn2, tvt2.x[i5], tvt2.y[i5] + 0.05, tvt2.z[i5], 0.16, Colors.withAlpha(i, Math.round(200.0F * f)), 1.2F);
                  }
               } finally {
                  Draw2D.endBatch();
               }
            }
         }
      }
   }

   private static void drawMarker(GuiGraphics arg, CameraProjection arg2, double d, double e, double f, double g, int i, float h) {
      byte b = 28;
      double d2 = d + g;
      double d3 = f;

      for (int i2 = 1; i2 <= b; i2++) {
         double d4 = (Math.PI * 2) * i2 / b;
         double d5 = d + Math.cos(d4) * g;
         double d6 = f + Math.sin(d4) * g;
         if (arg2.projectSegment(d2, e, d3, d5, e, d6, 0.1F, segOut, psw)) {
            float f2 = arg2.unitsPerBlock(d5, e, d6);
            float f3 = Math.max(1.0F, Math.min(2.4F, f2 * 0.03F)) * h;
            Draw2D.line(arg, segOut[0], segOut[1], segOut[2], segOut[3], f3, i);
         }

         d2 = d5;
         d3 = d6;
      }
   }
}
