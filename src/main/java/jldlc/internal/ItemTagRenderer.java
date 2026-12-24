package jldlc.internal;

import jldlc.gui.screens.ClickGuiScreen;
import jldlc.modules.render.ItemESP;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

public final class ItemTagRenderer {
   private static final ScaledFontFace nameFont = new ScaledFontFace(FontWeight.SEMIBOLD, 6.6F);
   private static final ScaledFontFace countFont = new ScaledFontFace(FontWeight.MEDIUM, 5.8F);
   private static final int maxItems = 48;
   private static final float suw = 4.0F;
   private static final float sux = 11.5F;
   private static final float suy = 8.5F;
   private static final List<ItemDropGroup> tracked = new ArrayList<>();
   private static final List<ItemDropGroup> visible = new ArrayList<>();
   private static long lastGameTime = Long.MIN_VALUE;
   private static long lastFrame = -1L;

   private ItemTagRenderer() {
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Minecraft client = Minecraft.getInstance();
      ItemESP itemESP = ItemESP.get();
      if (itemESP != null
         && itemESP.isEnabled()
         && client.level != null
         && client.player != null
         && !client.options.hideGui
         && !(client.screen instanceof ClickGuiScreen)) {
         FrameClock.observe(arg);
         if (FrameClock.frame() != lastFrame) {
            lastFrame = FrameClock.frame();
            long l = client.level.getGameTime();
            if (l != lastGameTime) {
               lastGameTime = l;
               scanItems(client, itemESP);
            }

            if (!tracked.isEmpty()) {
               float f = arg2.getGameTimeDeltaPartialTick(true);

               CameraProjection usn2;
               try {
                  usn2 = CameraProjection.capture(f, arg.guiWidth(), arg.guiHeight());
               } catch (Throwable throwable) {
                  return;
               }

               visible.clear();

               for (ItemDropGroup sup2 : tracked) {
                  if (!sup2.first.isRemoved()) {
                     Vec3 vec = sup2.first.getPosition(f);
                     double d = vec.y + sup2.first.getBbHeight() + 0.12;
                     if (usn2.project(vec.x, d, vec.z, sup2.screen)) {
                        sup2.distance = usn2.distance(vec.x, d, vec.z);
                        visible.add(sup2);
                     }
                  }
               }

               visible.sort((argx, arg2x) -> Double.compare(arg2x.distance, argx.distance));
               Draw2D.beginFrame();
               float f2 = Math.max(1, client.getWindow().getGuiScale());

               for (ItemDropGroup sup3 : visible) {
                  drawTag(arg, itemESP, sup3, f2);
               }

               NametagRenderer.step = NametagRenderer.stepFor(1.0F);
            }
         }
      } else {
         tracked.clear();
         lastGameTime = Long.MIN_VALUE;
      }
   }

   private static void scanItems(Minecraft arg, ItemESP itemESP) {
      tracked.clear();
      double d = itemESP.range.get();
      AABB box = arg.player.getBoundingBox().inflate(d, d * 0.6, d);
      List<ItemEntity> list = arg.level.getEntitiesOfClass(ItemEntity.class, box, argx -> argx.isAlive() && !argx.getItem().isEmpty());
      Vec3 vec = arg.player.getEyePosition();
      list.sort(Comparator.comparingDouble(arg2 -> arg2.distanceToSqr(vec)));
      boolean flag = itemESP.merge.get();

      for (ItemEntity item : (Iterable<ItemEntity>)(list)) {
         if (item.distanceToSqr(vec) > d * d) {
            break;
         }

         ItemDropGroup sup2 = null;
         if (flag) {
            for (ItemDropGroup sup3 : tracked) {
               if (sup3.first.distanceToSqr(item) < 1.44 && ItemStack.isSameItemSameComponents(sup3.stack, item.getItem())) {
                  sup2 = sup3;
                  break;
               }
            }
         }

         if (sup2 != null) {
            sup2.count = sup2.count + item.getItem().getCount();
         } else if (tracked.size() < 48) {
            ItemDropGroup sup4 = new ItemDropGroup(item);
            sup4.name = sup4.stack.getHoverName().getString();
            sup4.color = rarityColor(sup4.stack, itemESP.rarity.get());
            tracked.add(sup4);
         }
      }
   }

   private static int rarityColor(ItemStack arg, boolean bl) {
      if (!bl) {
         return -723722;
      } else {
         Rarity rarity = arg.getRarity();
         if (rarity == Rarity.COMMON) {
            return -723722;
         } else {
            ChatFormatting formatting = rarity.color();
            Integer num = formatting != null ? formatting.getColor() : null;
            return num == null ? -723722 : Colors.lerp(0xFF000000 | num, -1, 0.2F);
         }
      }
   }

   private static void drawTag(GuiGraphics arg, ItemESP itemESP, ItemDropGroup arg2, float f) {
      float f2 = (float)Math.max(0.35, Math.min(1.0, 7.0 / Math.max(0.1, arg2.distance)));
      float f3 = (float)itemESP.size.get() * (0.35F + 0.65F * f2);
      NametagRenderer.step = NametagRenderer.stepFor(f3);
      f3 = NametagRenderer.stepScale();
      boolean flag = itemESP.icon.get();
      if (arg2.widthStep != NametagRenderer.step) {
         arg2.widthStep = NametagRenderer.step;
         arg2.nameW = nameFont.width(arg2.name);
         arg2.countText = arg2.count > 1 ? "x" + arg2.count : null;
         arg2.countW = arg2.countText != null ? countFont.width(arg2.countText) : 0.0F;
      }

      String text = arg2.countText;
      float f4 = arg2.nameW;
      float f5 = 4.0F + (flag ? 11.5F : 0.0F) + f4 + (text != null ? 3.0F + arg2.countW : 0.0F) + 4.0F;
      float f6 = -f5 * 0.5F;
      float f7 = -11.5F;
      float f8 = f7 + 5.75F;
      float f9 = (float)Math.max(0.35, Math.min(1.0, 1.25 - arg2.distance / (itemESP.range.get() * 1.1)));
      float f10 = Math.round(arg2.screen[0] * f) / f;
      float f11 = Math.round(arg2.screen[1] * f) / f;
      arg.pose().pushMatrix();
      arg.pose().translate(f10, f11);
      arg.pose().scale(f3, f3);
      Draw2D.pushAlpha(f9);

      try {
         boolean flag2 = itemESP.background.is("None");
         if (!flag2) {
            Draw2D.round(arg, f6, f7, f5, 11.5F, 5.75F, -1710552306);
            Draw2D.outline(arg, f6, f7, f5, 11.5F, 5.75F, 0.8F, 385875967);
         }

         int i = Colors.withAlpha(0, flag2 ? 170 : 90);
         float f12 = f6 + 4.0F;
         if (flag) {
            float f13 = 0.53125F;
            arg.pose().pushMatrix();
            arg.pose().translate(f12 + 4.25F, f8);
            arg.pose().scale(f13, f13);
            arg.renderItem(arg2.stack, -8, -8);
            arg.pose().popMatrix();
            f12 += 11.5F;
         }

         float f14 = nameFont.centerTop(f8);
         nameFont.draw(arg, arg2.name, f12 + 0.5F, f14 + 0.5F, i);
         f12 = nameFont.draw(arg, arg2.name, f12, f14, arg2.color);
         if (text != null) {
            countFont.draw(arg, text, f12 + 3.0F, countFont.centerTop(f8), -1258291201);
         }
      } finally {
         Draw2D.popAlpha();
         arg.pose().popMatrix();
      }
   }
}
