package jldlc.internal;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

public final class WaypointHudRenderer {
   private static final FontFace NAME_FONT = FontRegistry.semibold(6.8F);
   private static final FontFace COORD_FONT = FontRegistry.medium(5.8F);
   private static final float wkz = 20.0F;
   private static final float wla = 0.41666666F;
   private static final float wlb = 0.125F;
   private static final Map<WaypointData, WaypointAnimState> states = new IdentityHashMap<>();

   private WaypointHudRenderer() {
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      if (WaypointStore.ENABLED.get() && client.level != null && client.player != null && !client.options.hideGui && !EmergencyShutdown.armed()) {
         List<WaypointData> list = WaypointStore.drawable();
         if (list.isEmpty()) {
            states.clear();
         } else {
            FrameClock.observe(arg);
            float f = FrameClock.delta();
            ThemeManager.update(f * (float)ThemeManager.ANIMATION.get());
            float f2 = arg.guiWidth();
            float f3 = arg.guiHeight();

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(arg2.getGameTimeDeltaPartialTick(true), f2, f3);
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            float f4 = (float)WaypointStore.SCALE.get();
            float[] fs = new float[2];
            states.keySet().retainAll(list);
            list.sort((arg2x, arg3) -> Double.compare(usn2.distance(arg3.cx(), arg3.cy(), arg3.cz()), usn2.distance(arg2x.cx(), arg2x.cy(), arg2x.cz())));

            for (WaypointData wkq2 : (Iterable<WaypointData>)(list)) {
               WaypointAnimState wkt2 = states.computeIfAbsent(wkq2, argx -> new WaypointAnimState());
               double d = usn2.distance(wkq2.cx(), wkq2.cy(), wkq2.cz());
               boolean flag = usn2.project(wkq2.cx(), wkq2.cy(), wkq2.cz(), fs);
               boolean flag2 = flag && fs[0] > -20.0F && fs[0] < f2 + 20.0F && fs[1] > -20.0F && fs[1] < f3 + 20.0F;
               boolean flag3 = d > 2.5;
               float f5 = wkt2.marker.step(flag2 && flag3, f);
               boolean flag4 = flag2 && Math.hypot(fs[0] - f2 * 0.5F, fs[1] - (f3 * 0.5F + 20.0F * f4 * 0.3F)) < 18.0F * f4;
               float f6 = wkt2.focus.step(flag4, f);
               if (f5 > 0.01F && flag) {
                  drawMarker(arg, wkq2, fs[0], fs[1], d, f5, f6, f4);
               }
            }
         }
      }
   }

   private static void drawMarker(GuiGraphics arg, WaypointData arg2, float f, float g, double d, float h, float i, float j) {
      float f2 = (float)Math.min(1.0, Math.max(0.3, (d - 1.5) / 4.0));
      float f3 = (float)Math.max(0.78, Math.min(1.06, 1.1 - Math.log10(Math.max(1.0, d)) * 0.1));
      float f4 = EasingFunctions.outCubic(h);
      int i2 = WaypointStore.colorOf(arg2);
      Draw2D.pushAlpha(h * f2);
      float f5 = f3 * (1.0F + 0.1F * i);
      float f6 = (1.0F - f4) * -5.0F - i * 1.5F;
      arg.pose().pushMatrix();
      arg.pose().translate(f, g);
      Draw2D.shadow(arg, -3.0F * f5, -1.0F * f5, 6.0F * f5, 2.0F * f5, 1.0F * f5, 2.5F * f5, 1174405120);
      arg.pose().translate(0.0F, f6);
      arg.pose().scale(f5, f5);
      pin(arg, 0.0F, -20.0F * j * 0.41666666F, 20.0F * j, i2, 0.8F + 0.2F * i);
      arg.pose().popMatrix();
      drawLabel(arg, arg2, f, g + 4.0F * f5, d, i2, i);
      Draw2D.popAlpha();
   }

   public static void pin(GuiGraphics arg, float f, float g, float h, int i, float j) {
      pin(arg, Icons.WAYPOINT, f, g, h, i, j);
   }

   public static void pin(GuiGraphics arg, Icons arg2, float f, float g, float h, int i, float j) {
      int i2 = i | 0xFF000000;
      float f2 = g - h * 0.125F;
      float f3 = h * 0.34F;
      Draw2D.shadow(arg, f - f3, f2 - f3, f3 * 2.0F, f3 * 2.0F, f3, h * 0.6F, Colors.withAlpha(i2, Math.round(125.0F * j)));
      IconRenderer.draw(arg, arg2, f, g + Math.max(0.5F, h * 0.04F), h, 1426063360);
      IconRenderer.draw(arg, arg2, f, g, h, i2);
   }

   private static void drawLabel(GuiGraphics arg, WaypointData arg2, float f, float g, double d, int i, float h) {
      String text = WaypointStore.COORDS.get();

      float f2 = switch (text) {
         case "Always" -> 1.0F;
         case "On aim" -> EasingFunctions.outCubic(h);
         default -> 0.0F;
      };
      String text2 = arg2.name;
      String text3 = WaypointStore.DISTANCE.get() ? formatDistance(d) : null;
      float f3 = NAME_FONT.width(text2);
      float f4 = text3 != null ? COORD_FONT.width(text3) + 4.5F : 0.0F;
      float f5 = f3 + f4;
      String[] texts = new String[]{"X", "Y", "Z"};
      String[] texts2 = new String[]{String.valueOf((int)Math.floor(arg2.x)), String.valueOf((int)Math.floor(arg2.y)), String.valueOf((int)Math.floor(arg2.z))};
      float f6 = 2.0F;
      float f7 = 5.5F;
      float f8 = 0.0F;

      for (int i2 = 0; i2 < 3; i2++) {
         f8 += COORD_FONT.width(texts[i2]) + f6 + COORD_FONT.width(texts2[i2]) + (i2 < 2 ? f7 : 0.0F);
      }

      float f14 = Math.max(f5, f8 * f2);
      float f9 = 9.0F + 8.0F * f2;
      Draw2D.shadow(
         arg,
         f - f14 * 0.5F - 2.0F,
         g + 1.0F,
         f14 + 4.0F,
         f9 - 1.0F,
         (f9 - 1.0F) * 0.5F,
         7.0F,
         Colors.withAlpha(-16777216, Math.round(64.0F + 16.0F * h))
      );
      float f10 = g + 4.5F;
      float f11 = f - f5 * 0.5F;
      NAME_FONT.draw(arg, text2, f11, NAME_FONT.centerTop(f10), -592136);
      if (text3 != null) {
         COORD_FONT.draw(arg, text3, f11 + f3 + 4.5F, COORD_FONT.centerTop(f10), Colors.withAlpha(-1, Math.round(150.0F + 50.0F * h)));
      }

      if (f2 > 0.02F) {
         Draw2D.pushAlpha(f2);
         float f12 = g + 12.5F;
         float f13 = f - f8 * 0.5F;
         int i3 = Colors.lerp(i, -1, 0.3F);
         int i4 = Colors.withAlpha(-1, Math.round(185.0F + 50.0F * h));

         for (int i5 = 0; i5 < 3; i5++) {
            f13 = COORD_FONT.draw(arg, texts[i5], f13, COORD_FONT.centerTop(f12), i3) + f6;
            f13 = COORD_FONT.draw(arg, texts2[i5], f13, COORD_FONT.centerTop(f12), i4) + f7;
         }

         Draw2D.popAlpha();
      }
   }

   public static void bead(GuiGraphics arg, float f, float g, float h, int i) {
      int i2 = i | 0xFF000000;
      Draw2D.shadow(arg, f - h, g - h + h * 0.35F, h * 2.0F, h * 2.0F, h, Math.max(1.5F, h * 0.8F), 2013265920);
      Draw2D.circle(arg, f, g, h + 0.6F, 1342177280);
      Draw2D.gradientV(arg, f - h, g - h, h * 2.0F, h * 2.0F, h, Colors.lerp(i2, -1, 0.42F), Colors.shade(i2, 0.72F));
      float f2 = h * 0.3F;
      Draw2D.circle(arg, f - h * 0.3F, g - h * 0.36F, f2, -654311425);
   }

   public static String formatDistance(double d) {
      return d >= 1000.0
         ? TextFormat.fixed(d / 1000.0, 1) + Localization.s("k", "км")
         : Math.round(d) + Localization.unit("m");
   }
}
