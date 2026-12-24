package jldlc.internal;

import jldlc.modules.misc.NameProtect;
import jldlc.net.PartyManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

public final class PartyMarksHud {
   private static final FontFace NAME_FONT = FontRegistry.semibold(6.6F);
   private static final FontFace DIST_FONT = FontRegistry.medium(5.6F);
   private static final float ugj = 22.0F;
   private static final float ugk = 15.0F;
   private static final float ugl = 15.0F;
   private static final float ugm = 0.41666666F;
   private static final float ugn = 0.125F;
   private static final float ugo = 0.41666666F;
   private static final float ugp = 24.0F;
   private static final Map<Waypoint, PartyMarkAnimation> states = new IdentityHashMap<>();

   private PartyMarksHud() {
   }

   public static Vec3 anchor(Waypoint arg, float f) {
      if (arg.target != null) {
         Player player = FriendList.inWorld(arg.target);
         if (player != null) {
            Vec3 vec = player.getPosition(f);
            return new Vec3(vec.x, vec.y + player.getBbHeight() + 0.3, vec.z);
         } else {
            return new Vec3(arg.x, arg.y + 2.1, arg.z);
         }
      } else {
         return new Vec3(arg.x, arg.y, arg.z);
      }
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      List list = PartyManager.marks();
      if (!list.isEmpty() && client.level != null && client.player != null && !client.options.hideGui) {
         ArrayList list2 = new ArrayList();

         for (Waypoint ubj2 : (Iterable<Waypoint>)(list)) {
            if (PartyManager.visible(ubj2)) {
               list2.add(ubj2);
            }
         }

         states.keySet().retainAll(list2);
         if (!list2.isEmpty()) {
            FrameClock.observe(arg);
            float f21 = FrameClock.delta();
            ThemeManager.update(f21 * (float)ThemeManager.ANIMATION.get());
            float f22 = arg.guiWidth();
            float f = arg.guiHeight();
            float f2 = arg2.getGameTimeDeltaPartialTick(true);

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(f2, f22, f);
            } catch (Throwable throwable) {
               return;
            }

            Draw2D.beginFrame();
            long l = System.currentTimeMillis();
            float[] fs = new float[2];
            float[] fs2 = new float[2];
            ArrayList list3 = new ArrayList();

            for (Waypoint ubj3 : (Iterable<Waypoint>)(list2)) {
               list3.add(anchor(ubj3, f2));
            }

            Integer[] nums = new Integer[list2.size()];

            for (int i4 = 0; i4 < nums.length; i4++) {
               nums[i4] = i4;
            }

            Arrays.sort(
               nums,
               (integer, integer2) -> Double.compare(
                  usn2.distance(
                     ((Vec3)list3.get(integer2)).x, ((Vec3)list3.get(integer2)).y, ((Vec3)list3.get(integer2)).z
                  ),
                  usn2.distance(
                     ((Vec3)list3.get(integer)).x, ((Vec3)list3.get(integer)).y, ((Vec3)list3.get(integer)).z
                  )
               )
            );
            Integer[] nums2 = nums;
            int i = nums.length;

            for (int i2 = 0; i2 < i; i2++) {
               int i3 = nums2[i2];
               Waypoint ubj4 = (Waypoint)list2.get(i3);
               Vec3 vec = (Vec3)list3.get(i3);
               PartyMarkAnimation ugd2 = states.computeIfAbsent(ubj4, argx -> new PartyMarkAnimation());
               float f3 = ubj4.age(l);
               float f4 = (float)(ubj4.life - (l - ubj4.born)) / 1000.0F;
               float f5 = Math.min(1.0F, f3 / 0.15F) * Math.min(1.0F, Math.max(0.0F, f4 / 1.2F));
               if (!(f5 <= 0.01F)) {
                  double d = usn2.distance(vec.x, vec.y, vec.z);
                  boolean flag = usn2.project(vec.x, vec.y, vec.z, fs);
                  float f6 = 28.0F;
                  boolean flag2 = flag && fs[0] > f6 && fs[0] < f22 - f6 && fs[1] > f6 + 22.0F && fs[1] < f - f6;
                  usn2.direction(vec.x, vec.y, vec.z, fs2);
                  float f7 = 32.0F;
                  float f8 = f - 24.0F - 40.0F;
                  float f9 = (f7 + f8) * 0.5F;
                  float f10 = f22 * 0.5F - 24.0F;
                  float f11 = (f8 - f7) * 0.5F;
                  float f12 = Math.min(f10 / Math.max(1.0E-4F, Math.abs(fs2[0])), f11 / Math.max(1.0E-4F, Math.abs(fs2[1])));
                  float f13 = f22 * 0.5F + fs2[0] * f12;
                  float f14 = f9 + fs2[1] * f12;
                  if (!ugd2.placed) {
                     ugd2.inside.set(flag2 ? 1.0F : 0.0F);
                     ugd2.placed = true;
                  }

                  float f15 = EasingFunctions.outCubic(ugd2.inside.step(flag2, f21));
                  float f16 = !flag2 && !flag ? f13 : lerp(f13, fs[0], f15);
                  float f17 = !flag2 && !flag ? f14 : lerp(f14, fs[1], f15);
                  float f18 = ubj4.target != null ? 7.5F : 13.200001F;
                  boolean flag3 = f15 > 0.5F && Math.hypot(fs[0] - f22 * 0.5F, fs[1] - f18 - f * 0.5F) < 13.0;
                  float f19 = ugd2.focus.step(flag3, f21);
                  float f20 = ubj4.target != null ? 1.0F : (float)Math.min(1.0, Math.max(0.3, (d - 1.5) / 4.0));
                  Draw2D.pushAlpha(f5);
                  if (f15 > 0.02F) {
                     Draw2D.pushAlpha(f15 * f20);
                     if (ubj4.target != null) {
                        drawTargetMark(arg, ubj4, f16, f17, d, f3, f19);
                     } else {
                        drawPlayerMark(arg, ubj4, f16, f17, d, f3, f19);
                     }

                     Draw2D.popAlpha();
                  }

                  if (f15 < 0.98F) {
                     Draw2D.pushAlpha(1.0F - f15);
                     drawEdgeArrow(arg, ubj4, f13, f14, fs2[0], fs2[1], d, f3);
                     Draw2D.popAlpha();
                  }

                  Draw2D.popAlpha();
               }
            }
         }
      } else {
         states.clear();
      }
   }

   private static float lerp(float f, float g, float h) {
      return f + (g - f) * h;
   }

   private static float distScale(double d) {
      return (float)Math.max(0.78, Math.min(1.06, 1.1 - Math.log10(Math.max(1.0, d)) * 0.1));
   }

   private static void drawPlayerMark(GuiGraphics arg, Waypoint arg2, float f, float g, double d, float h, float i) {
      int i2 = arg2.color | 0xFF000000;
      float f2 = distScale(d);
      float f3 = EasingFunctions.outCubic(Math.min(1.0F, h / 0.35F));
      float f4 = f2 * appearScale(h) * (1.0F + 0.1F * i);
      float f5 = (1.0F - f3) * -6.0F - i * 1.5F;
      Icons vhz2 = arg2.danger() ? Icons.MARK_ALERT : Icons.MARK;
      arg.pose().pushMatrix();
      arg.pose().translate(f, g);
      drawPulse(arg, i2, arg2.danger(), h, f2);
      Draw2D.shadow(arg, -3.0F * f2, -1.0F * f2, 6.0F * f2, 2.0F * f2, 1.0F * f2, 2.5F * f2, 1174405120);
      arg.pose().translate(0.0F, f5);
      arg.pose().scale(f4, f4);
      if (arg2.danger()) {
         drawAlertRings(arg, i2, 0.0F, -11.916666F, 6.6000004F, h);
      }

      WaypointHudRenderer.pin(arg, vhz2, 0.0F, -9.166666F, 22.0F, i2, 0.85F + 0.15F * i);
      arg.pose().popMatrix();
      drawLabel(arg, arg2, f, g + f5 - 18.333332F * f4 - 2.0F, d, i);
   }

   private static void drawTargetMark(GuiGraphics arg, Waypoint arg2, float f, float g, double d, float h, float i) {
      int i2 = arg2.color | 0xFF000000;
      float f2 = EasingFunctions.outCubic(Math.min(1.0F, h / 0.4F));
      float f3 = distScale(d) * (1.0F + 0.1F * i);
      float f4 = 15.0F * (1.0F + 0.8F * (1.0F - f2));
      float f5 = g - 7.5F * f3 - 1.5F;
      arg.pose().pushMatrix();
      arg.pose().translate(f, f5);
      arg.pose().scale(f3, f3);
      if (arg2.danger()) {
         drawAlertRings(arg, i2, 0.0F, 0.0F, 7.5F, h);
      }

      float f6 = f4 * 0.5F;
      Draw2D.shadow(arg, -f6, -f6, f6 * 2.0F, f6 * 2.0F, f6, f4 * 0.55F, Colors.withAlpha(i2, Math.round(110.0F + 40.0F * i)));
      arg.pose().rotate((1.0F - f2) * (float) Math.PI * 0.5F);
      IconRenderer.draw(arg, Icons.MARK_TARGET, 0.0F, Math.max(0.5F, f4 * 0.04F), f4, 1426063360);
      IconRenderer.draw(arg, Icons.MARK_TARGET, 0.0F, 0.0F, f4, i2);
      arg.pose().popMatrix();
      drawLabel(arg, arg2, f, f5 - 7.5F * f3 - 2.5F, d, i);
   }

   private static void drawPulse(GuiGraphics arg, int i, boolean bl, float f, float g) {
      float f2 = bl ? 1.0F : 1.2F;

      for (int i2 = 0; i2 < 2; i2++) {
         float f3 = f - i2 * f2 * 0.5F;
         if (!(f3 < 0.0F) && (bl || !(f3 >= f2))) {
            float f4 = f3 % f2 / f2;
            float f5 = (2.0F + 13.0F * EasingFunctions.outCubic(f4)) * g;
            int i3 = Math.round(190.0F * (1.0F - f4) * (1.0F - f4));
            if (i3 >= 3) {
               arg.pose().pushMatrix();
               arg.pose().scale(1.0F, 0.36F);
               Draw2D.circleOutline(arg, 0.0F, 0.0F, f5, 2.4F, Colors.withAlpha(i, i3));
               arg.pose().popMatrix();
            }
         }
      }
   }

   private static void drawAlertRings(GuiGraphics arg, int i, float f, float g, float h, float j) {
      float f2 = 0.9F;

      for (int i2 = 0; i2 < 2; i2++) {
         float f3 = j - i2 * f2 * 0.5F;
         if (!(f3 < 0.0F)) {
            float f4 = f3 % f2 / f2;
            float f5 = h * (1.0F + 0.9F * EasingFunctions.outCubic(f4));
            int i3 = Math.round(150.0F * (1.0F - f4) * (1.0F - f4));
            if (i3 > 2) {
               Draw2D.circleOutline(arg, f, g, f5, 1.1F, Colors.withAlpha(i, i3));
            }
         }
      }
   }

   private static void drawLabel(GuiGraphics arg, Waypoint arg2, float f, float g, double d, float h) {
      String text = arg2.mine ? Localization.s("You", "Вы") : NameProtect.protect(arg2.name);
      String text2 = NameProtect.protect(arg2.target);
      String text3 = WaypointHudRenderer.formatDistance(d);
      float f2 = NAME_FONT.width(text);
      float f3 = text2 != null ? 10.0F : 0.0F;
      float f4 = text2 != null ? NAME_FONT.width(text2) : 0.0F;
      float f5 = DIST_FONT.width(text3);
      float f6 = f2 + f3 + f4 + 4.5F + f5;
      float f7 = g - 3.5F;
      Draw2D.shadow(arg, f - f6 * 0.5F - 2.0F, f7 - 4.0F, f6 + 4.0F, 8.0F, 4.0F, 7.0F, Colors.withAlpha(-16777216, Math.round(64.0F + 16.0F * h)));
      float f8 = f - f6 * 0.5F;
      int i = arg2.color | 0xFF000000;
      f8 = NAME_FONT.draw(arg, text, f8, NAME_FONT.centerTop(f7), Colors.lerp(i, -1, 0.35F));
      if (text2 != null) {
         IconRenderer.draw(arg, Icons.CHEVRON_RIGHT, f8 + f3 * 0.5F, f7, 6.5F, Colors.withAlpha(-1, 170));
         f8 = NAME_FONT.draw(arg, text2, f8 + f3, NAME_FONT.centerTop(f7), -592136);
      }

      DIST_FONT.draw(arg, text3, f8 + 4.5F, DIST_FONT.centerTop(f7), Colors.withAlpha(-1, Math.round(150.0F + 50.0F * h)));
   }

   private static void drawEdgeArrow(GuiGraphics arg, Waypoint arg2, float f, float g, float h, float i, double d, float j) {
      int i2 = arg2.color | 0xFF000000;
      float f2 = appearScale(j);
      float f3 = 6.2999997F * f2;
      if (arg2.danger()) {
         drawAlertRings(arg, i2, f, g, f3 * 1.1F, j);
      }

      float f4 = (float)Math.atan2(i, h) + (float) (Math.PI / 2);
      float f5 = 0.8F + 0.8F * (float)Math.sin(j * 5.0);
      arg.pose().pushMatrix();
      arg.pose().translate(f + h * (f3 + 4.5F + f5), g + i * (f3 + 4.5F + f5));
      arg.pose().rotate(f4);
      IconRenderer.draw(arg, Icons.NAV, 0.0F, 0.6F, 7.5F * f2, 1426063360);
      IconRenderer.draw(arg, Icons.NAV, 0.0F, 0.0F, 7.5F * f2, i2);
      arg.pose().popMatrix();
      arg.pose().pushMatrix();
      arg.pose().translate(f, g);
      arg.pose().scale(f2, f2);
      if (arg2.target != null) {
         float f6 = 7.5F;
         Draw2D.shadow(arg, -f6, -f6, f6 * 2.0F, f6 * 2.0F, f6, 8.25F, Colors.withAlpha(i2, 110));
         IconRenderer.draw(arg, Icons.MARK_TARGET, 0.0F, 0.6F, 15.0F, 1426063360);
         IconRenderer.draw(arg, Icons.MARK_TARGET, 0.0F, 0.0F, 15.0F, i2);
      } else {
         WaypointHudRenderer.pin(arg, arg2.danger() ? Icons.MARK_ALERT : Icons.MARK, 0.0F, 1.875F, 15.0F, i2, 1.0F);
      }

      arg.pose().popMatrix();
      String text = WaypointHudRenderer.formatDistance(d);
      float f7 = DIST_FONT.width(text);
      float f8 = g - i * (f3 + 7.0F);
      float f9 = f - h * (f3 + 4.0F + f7 * 0.5F * Math.abs(h));
      Draw2D.shadow(arg, f9 - f7 * 0.5F - 1.5F, f8 - 3.5F, f7 + 3.0F, 7.0F, 3.5F, 5.0F, 1342177280);
      DIST_FONT.drawCentered(arg, text, f9, DIST_FONT.centerTop(f8), -419430401);
   }

   private static float appearScale(float f) {
      if (f >= 0.45F) {
         return 1.0F;
      } else {
         float f2 = f / 0.45F;
         return 0.5F + 0.5F * EasingFunctions.outBack(f2);
      }
   }
}
