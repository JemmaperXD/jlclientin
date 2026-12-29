package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.render.MobESP;
import jldlc.modules.render.Nametags;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.DeltaTracker;

public final class NametagRenderer {
   private static final float H_PADDING = 5.5F;
   private static final float SECTION_GAP = 4.5F;
   private static final float HEIGHT_WITH_GEAR = 14.0F;
   private static final float HEIGHT_BASE = 12.5F;
   private static final float GEAR_ITEM_SIZE = 10.0F;
   private static final float GEAR_SPACING = 1.4F;
   private static final float BADGE_SIZE = 9.0F;
   private static final float swp = 3.0F;
   private static final float PILL_RADIUS = 2.6F;
   private static final float MOB_DOT_RADIUS = 2.4F;
   private static final float FOLD_X_RANGE = 56.0F;
   private static final float FOLD_Y_RANGE = 16.0F;
   private static final float HEALTH_BAR_HEIGHT = 1.4F;
   private static final float HEALTH_BAR_EXTRA_HEIGHT = 2.4F;
   private static final double FULL_SCALE_DISTANCE = 8.0;
   private static final float MIN_SCALE = 0.3F;
   private static final double TAG_Y_OFFSET = 0.3;
   private static final int COLOR_GREEN = -11870592;
   private static final int COLOR_YELLOW = -340971;
   private static final int COLOR_ORANGE = -38357;
   private static final int COLOR_RED = -1096636;
   private static final int COLOR_ABSORPTION = -670639;
   private static final int BADGE_GREEN = -11870592;
   private static final int BADGE_GREEN_DARK = -15368131;
   private static final int COLOR_UNKNOWN = -1258291201;
   public static final EquipmentSlot[] gearSlots = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
   };
   private static final int STEP_CENTER = 14;
   public static final float[] scaleSteps = buildScaleSteps();
   static int step = 14;
   static final ScaledFontFace NAME = new ScaledFontFace(FontWeight.SEMIBOLD, 7.4F);
   static final ScaledFontFace NAME_BOLD = new ScaledFontFace(FontWeight.BOLD, 7.4F);
   private static final ScaledFontFace small = new ScaledFontFace(FontWeight.MEDIUM, 5.4F);
   private static final ScaledFontFace tiny = new ScaledFontFace(FontWeight.BOLD, 5.2F);
   private static final Map<Integer, NametagState> tags = new HashMap<>();
   private static long lastFrame = -1L;
   private static float[][] screenRects = new float[0][];

   private static float[] buildScaleSteps() {
      float[] fs = new float[26];

      for (int i = 0; i < fs.length; i++) {
         fs[i] = (float)Math.pow(2.0, (i - 14) / 8.0);
      }

      fs[14] = 1.0F;
      return fs;
   }

   private NametagRenderer() {
   }

   /** Screen-space rectangles of the nametags drawn last frame, in gui coordinates. */
   public static float[][] screenRects() {
      return screenRects;
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      if (!(Minecraft.getInstance().screen instanceof ClickGuiScreen)) {
         Draw2D.beginFrame();
         renderTags(arg, arg2.getGameTimeDeltaPartialTick(true));
      }
   }

   public static void renderInMenu(GuiGraphics arg) {
      renderTags(arg, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public static void hideVanilla(LevelRenderState arg) {
      Nametags nametags = Nametags.get();
      Minecraft client = Minecraft.getInstance();
      if (nametags != null && nametags.isEnabled() && client.level != null) {
         boolean flag = nametags.mobs.get() && anyMobTags();

         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            if (entityRenderState instanceof AvatarRenderState playerEntityRenderState
               && (playerEntityRenderState.nameTag != null || playerEntityRenderState.scoreText != null)
               && client.level.getEntity(playerEntityRenderState.id) instanceof Player player
               && nametags.shows(client, player)) {
               playerEntityRenderState.nameTag = null;
               playerEntityRenderState.scoreText = null;
            } else if (flag && entityRenderState.nameTag != null && entityRenderState instanceof LivingEntityRenderState && !(entityRenderState instanceof AvatarRenderState) && isTrackedMobState(entityRenderState)) {
               entityRenderState.nameTag = null;
            }
         }
      }
   }

   private static boolean anyMobTags() {
      for (NametagState svy2 : tags.values()) {
         if (svy2.mob) {
            return true;
         }
      }

      return false;
   }

   private static boolean isTrackedMobState(EntityRenderState arg) {
      for (NametagState svy2 : tags.values()) {
         if (svy2.mob && svy2.player.getType() == arg.entityType) {
            double d = svy2.player.getX() - arg.x;
            double d2 = svy2.player.getZ() - arg.z;
            double d3 = svy2.player.getY() - arg.y;
            if (d * d + d3 * d3 + d2 * d2 < 1.0) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean shouldShow(Nametags nametags, Minecraft arg, LivingEntity arg2) {
      if (arg2 instanceof Player player) {
         return nametags.shows(arg, player);
      } else {
         MobESP mobESP = MobESP.get();
         return mobESP != null && nametags.showsMob(arg, arg2) && mobESP.picks(arg2);
      }
   }

   private static void renderTags(GuiGraphics arg, float f) {
      Minecraft client = Minecraft.getInstance();
      Nametags nametags = Nametags.get();
      if (nametags != null && nametags.isEnabled() && client.level != null && client.player != null && !client.options.hideGui) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != lastFrame) {
            lastFrame = FrameClock.frame();
            float f2 = FrameClock.delta() * (float)ThemeManager.ANIMATION.get();
            ThemeManager.update(f2);
            float f3 = arg.guiWidth();
            float f4 = arg.guiHeight();

            CameraProjection usn2;
            try {
               usn2 = CameraProjection.capture(f, f3, f4);
            } catch (Throwable throwable) {
               screenRects = new float[0][];
               return;
            }

            tags.values().removeIf(arg2 -> arg2.player.isRemoved() || client.level.getEntity(arg2.player.getId()) != arg2.player);

            for (Player player2 : client.level.players()) {
               if (nametags.shows(client, player2)) {
                  tags.computeIfAbsent(player2.getId(), integer -> new NametagState(player2));
               }
            }

            if (nametags.mobs.get() && MobESP.get() != null) {
               for (Entity entity : client.level.entitiesForRendering()) {
                  if (entity instanceof LivingEntity living && !(entity instanceof Player) && shouldShow(nametags, client, living)) {
                     tags.computeIfAbsent(living.getId(), integer -> new NametagState(living));
                  }
               }
            }

            ArrayList<NametagState> list = new ArrayList<>();
            ArrayList<Integer> list2 = new ArrayList<>();

            for (Entry entry : tags.entrySet()) {
               NametagState svy2 = (NametagState)entry.getValue();
               LivingEntity living2 = svy2.player;
               Vec3 vec = living2.getPosition(f);
               double d = vec.x;
               double d2 = vec.y + living2.getBbHeight() + 0.3;
               double d3 = vec.z;
               boolean flag = shouldShow(nametags, client, living2);
               boolean flag2 = usn2.project(d, d2, d3, svy2.screen);
               float f5 = svy2.shown.step(flag && flag2, f2);
               if (f5 <= 0.004F) {
                  if (!flag) {
                     list2.add((Integer)entry.getKey());
                  }
               } else if (flag2) {
                  svy2.distance = usn2.distance(d, d2, d3);
                  list.add(svy2);
               }
            }

            for (Integer num : (Iterable<Integer>)(list2)) {
               tags.remove(num);
            }

            ArrayList<float[]> rects = new ArrayList<>();
            if (!list.isEmpty()) {
               list.sort((argx, arg2) -> Double.compare(arg2.distance, argx.distance));
               foldCrowds(list);
               GpuTextureView gpuTextureView = null;
               if (nametags.glass() && BlurLayer.TAGS.capture(arg, nametags.blur.getInt(), null)) {
                  gpuTextureView = BlurLayer.TAGS.result(arg);
               }

               float f6 = Math.max(1, client.getWindow().getGuiScale());

               for (NametagState svy3 : (Iterable<NametagState>)(list)) {
                  if (!svy3.folded) {
                     drawTag(arg, client, nametags, svy3, gpuTextureView, f2, f6, rects);
                  }
               }

               step = 14;
            }

            screenRects = rects.toArray(new float[0][]);
         }
      } else {
         tags.clear();
         screenRects = new float[0][];
      }
   }

   private static void foldCrowds(List<NametagState> list) {
      for (NametagState svy2 : list) {
         svy2.crowd = 1;
         svy2.folded = false;
      }

      for (int i2 = list.size() - 1; i2 >= 0; i2--) {
         NametagState svy4 = (NametagState)list.get(i2);
         if (svy4.mob && !svy4.player.hasCustomName()) {
            for (int i = list.size() - 1; i > i2; i--) {
               NametagState svy3 = (NametagState)list.get(i);
               if (svy3.mob
                  && !svy3.folded
                  && svy3.player.getType() == svy4.player.getType()
                  && !svy3.player.hasCustomName()
                  && Math.abs(svy3.screen[0] - svy4.screen[0]) < 56.0F
                  && Math.abs(svy3.screen[1] - svy4.screen[1]) < 16.0F) {
                  svy4.folded = true;
                  svy3.crowd++;
                  break;
               }
            }
         }
      }

      for (NametagState svy5 : list) {
         if (svy5.crowd != svy5.crowdShown) {
            svy5.crowdShown = svy5.crowd;
            svy5.crowdText = svy5.crowd > 1 ? "×" + svy5.crowd : null;
         }
      }
   }

   private static float scaleFor(Nametags nametags, double d) {
      float f = (float)Math.max(0.3F, Math.min(1.0, 8.0 / Math.max(0.1, d)));
      float f2 = (float)nametags.shrink.get();
      return (float)nametags.size.get() * (1.0F - f2 * (1.0F - f));
   }

   static float stepScale() {
      return scaleSteps[step];
   }

   static int stepFor(float f) {
      double d = Math.log(Math.max(0.01F, f)) / Math.log(2.0) * 8.0;
      return Math.max(0, Math.min(scaleSteps.length - 1, (int)Math.round(d) + 14));
   }

   private static void drawTag(
      GuiGraphics arg, Minecraft arg2, Nametags nametags, NametagState arg3, GpuTextureView gpuTextureView, float f, float g,
      List<float[]> rects
   ) {
      LivingEntity living = arg3.player;
      step = stepFor(scaleFor(nametags, arg3.distance));
      float f2 = scaleSteps[step];
      long l = arg2.level.getGameTime();
      arg3.info(arg2, l);
      boolean flag = nametags.friends.get() && arg3.friend;
      List list = arg3.name(l);
      boolean flag2 = arg3.reading.unknown();
      stepHealth(arg3, arg3.reading.fraction(), f);
      int i = flag2 ? -1258291201 : healthColor(arg3.health.get());
      String text = arg3.hpLabel;
      String text2 = arg3.absText;
      String text3 = nametags.distance.get() ? arg3.distance(arg3.distance) : null;
      int i2 = nametags.ping.get() ? arg3.ping : -1;
      String text4 = i2 >= 0 ? arg3.pingText : null;
      List list2 = nametags.items.is("Off") ? List.of() : arg3.gear;
      boolean flag3 = nametags.items.is("Inline") && !list2.isEmpty();
      boolean flag4 = nametags.showsHealthBar();
      if (arg3.widthStep != step || arg3.widthTick != l) {
         arg3.widthStep = step;
         arg3.widthTick = l;
         arg3.nameW = MixedTextRenderer.width(list, NAME, NAME_BOLD);
         arg3.hpTextW = NAME.width(text) + (text2 != null ? 2.0F + small.width(text2) : 0.0F) + 5.0F;
      }

      float f3 = arg3.nameW;
      float f4 = nametags.showsHealthText() ? arg3.hpTextW : 0.0F;
      int i3 = arg3.mob && MobESP.get() != null ? MobESP.get().colorOf(living) : 0;
      float f5 = flag ? 14.6F : (i3 != 0 ? 13.3F : 5.5F);
      String text5 = arg3.crowdText;
      float f6 = f5 + f3;
      if (text5 != null) {
         f6 += 3.6000001F + small.width(text5);
      }

      if (f4 > 0.0F) {
         f6 += 4.5F + f4;
      }

      if (text3 != null) {
         f6 += 4.5F + small.width(text3);
      }

      if (text4 != null) {
         f6 += 3.6000001F + small.width(text4);
      }

      if (flag3) {
         f6 += 4.5F + list2.size() * 10.0F + (list2.size() - 1) * 1.4F;
      }

      f6 += 5.5F;
      float f7 = flag3 ? 14.0F : 12.5F;
      float f8 = f7 + (flag4 ? 2.4F : 0.0F);
      float f9 = -f6 * 0.5F;
      float f10 = -f8;
      float f11 = f10 + f7 * 0.5F;
      float f12 = f8 * 0.5F * (float)nametags.rounding.get();
      float f13 = arg3.shown.get();
      float f14 = EasingFunctions.outCubic(f13);
      float f15 = f13 * (living.isInvisible() ? 0.55F : 1.0F);
      float f16 = Math.round(arg3.screen[0] * g) / g;
      float f17 = Math.round(arg3.screen[1] * g) / g;
      float f18 = f2 * (0.86F + 0.14F * f14);
      float f19 = (!flag3 && !list2.isEmpty() ? f10 - 2.0F - 10.0F : f10) - 2.0F;
      float f20 = f17 + (1.0F - f14) * 4.0F;
      if (!(f16 + (f9 - 2.0F) * f18 > arg.guiWidth())
         && !(f16 - (f9 - 2.0F) * f18 < 0.0F)
         && !(f20 + f19 * f18 > arg.guiHeight())
         && !(f20 + 4.0F * f18 < 0.0F)) {
         rects.add(
            new float[]{
               f16 + (f9 - 2.0F) * f18,
               f20 + (f19 - 1.0F) * f18,
               f16 + (f9 + f6 + 2.0F) * f18,
               f20 + 3.0F * f18
            }
         );
         arg.pose().pushMatrix();
         arg.pose().translate(f16, f17 + (1.0F - f14) * 4.0F);
         arg.pose().scale(f18, f18);
         Draw2D.pushAlpha(f15);

         try {
            boolean flag5 = nametags.background.is("None");
            drawBackground(arg, nametags, gpuTextureView, f9, f10, f6, f8, f12);
            int i4 = Colors.withAlpha(0, flag5 ? 170 : 110);
            if (flag) {
               drawFriendBadge(arg, f9 + 2.6F, f11);
            } else if (i3 != 0) {
               Draw2D.circle(arg, f9 + 5.5F + 2.4F, f11, 2.4F, i3);
            }

            float f21 = f9 + f5;
            f21 = MixedTextRenderer.draw(arg, list, f21, f11, NAME, NAME_BOLD, i4);
            if (text5 != null) {
               f21 += 3.6000001F;
               f21 = small.draw(arg, text5, f21, small.centerTop(f11), i3 != 0 ? i3 : -1258291201);
            }

            if (f4 > 0.0F) {
               f21 += 4.5F;
               float f22 = NAME.capHeight() + 4.2F;
               Draw2D.round(arg, f21, f11 - f22 * 0.5F, f4, f22, Math.min(f22 * 0.5F, 2.6F), Colors.withAlpha(i, 44));
               float f23 = f21 + 2.5F;
               float f24 = NAME.centerTop(f11);
               NAME.draw(arg, text, f23 + 0.55F, f24 + 0.55F, i4);
               f23 = NAME.draw(arg, text, f23, f24, i);
               if (text2 != null) {
                  small.draw(arg, text2, f23 + 2.0F, small.centerTop(f11), -670639);
               }

               f21 += f4;
            }

            if (text3 != null) {
               f21 += 4.5F;
               f21 = small.draw(arg, text3, f21, small.centerTop(f11), -1258291201);
            }

            if (text4 != null) {
               f21 += 3.6000001F;
               f21 = small.draw(arg, text4, f21, small.centerTop(f11), pingColor(i2));
            }

            if (flag3) {
               f21 += 4.5F;
               drawGear(arg, list2, f21, f11 - 5.0F, f15);
            } else if (!list2.isEmpty()) {
               float f25 = list2.size() * 10.0F + (list2.size() - 1) * 1.4F;
               drawGear(arg, list2, -f25 * 0.5F, f10 - 2.0F - 10.0F, f15);
            }

            if (flag4) {
               drawHealthBar(arg, arg3, f9 + f12 * 0.5F + 2.0F, -2.5F, f6 - f12 - 4.0F, flag2);
            }
         } finally {
            Draw2D.popAlpha();
            arg.pose().popMatrix();
         }
      }
   }

   private static void drawBackground(GuiGraphics arg, Nametags nametags, GpuTextureView gpuTextureView, float f, float g, float h, float i, float j) {
      if (!nametags.background.is("None")) {
         float f2 = (float)nametags.opacity.get();
         String text = nametags.tint.get();

         int i2 = switch (text) {
            case "Dark" -> -16119283;
            case "Accent" -> Colors.lerp(ThemeManager.accent(), -16777216, 0.55F) | 0xFF000000;
            default -> Colors.lerp(ThemeManager.window, -16316661, 0.2F + 0.7F * ThemeManager.lightness()) | 0xFF000000;
         };
         PanelEffects.shadow(arg, f, g, h, i, j, 1.2F, 0.0F);
         boolean flag = false;
         if (gpuTextureView != null) {
            int i3 = GlassTheme.tint(i2, f2);
            flag = nametags.background.is("Liquid")
               ? Draw2D.liquid(arg, gpuTextureView, f, g, h, i, j, i3, 1.0F, GlassTheme.lens(Math.min((float)GlassTheme.EDGE.get(), i * 0.42F)))
               : Draw2D.glass(arg, gpuTextureView, f, g, h, i, j, i3, 1.0F);
         }

         if (!flag) {
            float f3 = nametags.glass() ? Math.max(0.55F, f2) : f2;
            Draw2D.round(arg, f, g, h, i, j, Colors.withAlpha(i2, Math.round(255.0F * f3)));
         }

         PanelEffects.sheen(arg, f, g, h, i, j, 0.8F);
         PanelEffects.rim(arg, f, g, h, i, j, 0.0F, flag && nametags.background.is("Liquid") ? 0.6F : 1.0F);
      }
   }

   private static void drawFriendBadge(GuiGraphics arg, float f, float g) {
      float f2 = g - 4.5F;
      float f3 = f + 4.5F;
      float f4 = 4.5F;
      Draw2D.shadow(arg, f, f2 + 0.6F, 9.0F, 9.0F, f4, 3.2F, Colors.withAlpha(-15368131, 150));
      Draw2D.gradientV(arg, f, f2, 9.0F, 9.0F, f4, -11870592, -15368131);
      Draw2D.outlineGradientV(arg, f, f2, 9.0F, 9.0F, f4, 0.6F, -2130706433, 285212671);
      drawBadgeIcon(arg, Icons.FRIEND_BADGE, f3, g + 0.45F, 6.2999997F, 1342516758);
      drawBadgeIcon(arg, Icons.FRIEND_BADGE, f3, g + 0.1F, 6.2999997F, -1);
   }

   private static void drawGear(GuiGraphics arg, List<ItemStack> list, float f, float g, float h) {
      float f2 = 0.625F * Math.min(1.0F, h * 2.5F);

      for (ItemStack stack : list) {
         if (f2 > 0.02F) {
            arg.pose().pushMatrix();
            arg.pose().translate(f + 5.0F, g + 5.0F);
            arg.pose().scale(f2, f2);
            arg.renderItem(stack, -8, -8);
            arg.pose().popMatrix();
         }

         if (stack.isDamageableItem() && stack.isDamaged() && stack.getMaxDamage() > 0) {
            float f3 = 1.0F - (float)stack.getDamageValue() / stack.getMaxDamage();
            float f4 = 8.0F;
            Draw2D.round(arg, f + 1.0F, g + 10.0F + 0.6F, f4, 1.1F, 0.55F, 1711276032);
            Draw2D.round(arg, f + 1.0F, g + 10.0F + 0.6F, Math.max(1.1F, f4 * f3), 1.1F, 0.55F, healthColor(f3));
         }

         if (stack.getCount() > 1) {
            String text = String.valueOf(stack.getCount());
            float f6 = f + 10.0F + 0.8F - tiny.width(text);
            float f5 = tiny.centerTop(g + 10.0F - 1.4F);
            tiny.draw(arg, text, f6 + 0.5F, f5 + 0.5F, -1073741824);
            tiny.draw(arg, text, f6, f5, -1);
         }

         f += 11.4F;
      }
   }

   private static void drawHealthBar(GuiGraphics arg, NametagState arg2, float f, float g, float h, boolean bl) {
      Draw2D.round(arg, f, g, h, 1.4F, 0.7F, 822083583);
      if (!bl) {
         float f2 = arg2.health.get();
         float f3 = arg2.trail.get();
         if (f3 > f2 + 0.002F) {
            Draw2D.round(arg, f, g, Math.max(1.4F, h * f3), 1.4F, 0.7F, Colors.withAlpha(-1096636, 150));
         }

         Draw2D.round(arg, f, g, Math.max(1.4F, h * f2), 1.4F, 0.7F, healthColor(f2));
      }
   }

   private static void drawBadgeIcon(GuiGraphics arg, Icons arg2, float f, float g, float h, int i) {
      float f2 = scaleSteps[step];
      arg.pose().pushMatrix();
      arg.pose().scale(1.0F / f2, 1.0F / f2);
      IconRenderer.draw(arg, arg2, f * f2, g * f2, h * f2, i);
      arg.pose().popMatrix();
   }

   private static void stepHealth(NametagState arg, float f, float g) {
      if (arg.health.get() < 0.0F) {
         arg.health.set(f);
         arg.trail.set(f);
      }

      long l = System.currentTimeMillis();
      float f2 = arg.health.get();
      if (f < f2 - 0.001F && arg.trail.get() <= f2 + 0.001F) {
         arg.trailHold = l + 350L;
         arg.trail.set(Math.max(arg.trail.get(), f2));
      }

      arg.health.step(f, g);
      if (f > arg.trail.get() || l > arg.trailHold) {
         arg.trail.step(Math.max(f, arg.health.get()), g);
      }
   }

   static int healthColor(float f) {
      if (f >= 0.75F) {
         return Colors.lerp(-340971, -11870592, (f - 0.75F) / 0.25F);
      } else {
         return f >= 0.5F ? Colors.lerp(-38357, -340971, (f - 0.5F) / 0.25F) : Colors.lerp(-1096636, -38357, Math.max(0.0F, f) / 0.5F);
      }
   }

   public static int getLatency(Minecraft arg, Player arg2) {
      ClientPacketListener PlayNetwork = arg.getConnection();
      PlayerInfo playerListEntry = PlayNetwork != null ? PlayNetwork.getPlayerInfo(arg2.getUUID()) : null;
      return playerListEntry != null ? playerListEntry.getLatency() : -1;
   }

   private static int pingColor(int i) {
      return i < 80 ? -11870592 : (i < 160 ? -340971 : -1096636);
   }

   public static String formatDistance(double d) {
      String text = Localization.unit("m");
      return d < 10.0 ? TextFormat.fixed(d, 1) + text : Math.round(d) + text;
   }
}
