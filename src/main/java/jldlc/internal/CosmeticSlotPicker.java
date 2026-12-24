package jldlc.internal;

import jldlc.cosmetic.CosmeticItem;
import jldlc.cosmetic.Cosmetics;
import jldlc.gui.screens.ClickGuiScreen;
import jldlc.gui.widgets.SettingWidget;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphics;

public final class CosmeticSlotPicker extends SettingWidget {
   private static final float hws = 58.0F;
   private static final float hwt = 6.0F;
   private static final float hwu = 12.0F;
   private static final Map<String, GpuImage> thumbCache = new HashMap<>();
   private static final Set<String> missingThumbs = new HashSet<>();
   private final String slot;
   private final List<SmoothDamp> hoverAnims = new ArrayList<>();
   private final List<SmoothDamp> wornAnims = new ArrayList<>();

   public CosmeticSlotPicker(String string) {
      super(null);
      this.slot = string;
   }

   private List<CosmeticItem> slotItems() {
      List list = Cosmetics.ofSlot(this.slot);

      while (this.hoverAnims.size() < list.size()) {
         this.hoverAnims.add(new SmoothDamp(16.0F));
         this.wornAnims.add(new SmoothDamp(14.0F));
      }

      return list;
   }

   private int columnCount() {
      float f = this.w > 0.0F ? this.w : 376.0F;
      return Math.max(3, (int)((f + 6.0F) / 64.0F));
   }

   private float tileWidth() {
      int i = this.columnCount();
      return (this.w - 6.0F * (i - 1)) / i;
   }

   private int rowCount() {
      return Math.max(1, (this.slotItems().size() + this.columnCount() - 1) / this.columnCount());
   }

   @Override
   public float height() {
      float f = this.w > 0.0F ? this.tileWidth() : 58.0F;
      return 3.0F + this.rowCount() * (f + 12.0F) + (this.rowCount() - 1) * 6.0F;
   }

   private float tileX(int i) {
      return this.x + i % this.columnCount() * (this.tileWidth() + 6.0F);
   }

   private float tileY(int i) {
      return this.y + 3.0F + i / this.columnCount() * (this.tileWidth() + 12.0F + 6.0F);
   }

   static GpuImage thumb(String string) {
      GpuImage uok2 = thumbCache.get(string);
      if (uok2 == null && !missingThumbs.contains(string)) {
         try {
            GpuImage uok3;
            try (InputStream inputStream = ModResourceOpener.open("/jldlc/cosmetics/thumbs/" + string + ".png")) {
               BufferedImage bufferedImage = inputStream == null ? null : ImageIO.read(inputStream);
               if (bufferedImage == null) {
                  missingThumbs.add(string);
                  return null;
               }

               uok2 = GpuImage.upload("cosmetic thumb " + string, bufferedImage, false, true);
               thumbCache.put(string, uok2);
               uok3 = uok2;
            }

            return uok3;
         } catch (Exception exception) {
            missingThumbs.add(string);
            return null;
         }
      } else {
         return uok2;
      }
   }

   @Override
   public void render(GuiGraphics arg, ClickGuiScreen clickGuiScreen, float f, float g, float h) {
      List list = this.slotItems();
      float f2 = this.tileWidth();
      float f3 = ThemeManager.r(6.0F);

      for (int i = 0; i < list.size(); i++) {
         CosmeticItem cosmeticItem = (CosmeticItem)list.get(i);
         float f4 = this.tileX(i);
         float f5 = this.tileY(i);
         boolean flag = clickGuiScreen.canHover() && UiKit.inside(f, g, f4, f5, f2, f2 + 12.0F);
         float f6 = this.hoverAnims.get(i).step(flag, h);
         float f7 = this.wornAnims.get(i).step(Cosmetics.isWorn(cosmeticItem), h);
         float f8 = f5 - f6;
         if (flag) {
            clickGuiScreen.hint(cosmeticItem.title() + "  ·  " + cosmeticItem.about());
         }

         int i2 = cosmeticItem.accent | 0xFF000000;
         if (f7 > 0.01F) {
            Draw2D.shadow(arg, f4, f8, f2, f2, f3, 8.0F, Colors.withAlpha(i2, (int)(90.0F * f7)));
         }

         Draw2D.round(arg, f4, f8, f2, f2, f3, Colors.lerp(ThemeManager.field, Colors.lerp(ThemeManager.field, i2, 0.18F), Math.max(f7, f6 * 0.5F)));
         GpuImage uok2 = thumb(cosmeticItem.id);
         if (uok2 != null) {
            float f9 = 2.0F;
            Draw2D.image(arg, uok2.view, f4 + f9, f8 + f9, f2 - f9 * 2.0F, f2 - f9 * 2.0F, f3, -1);
         } else {
            IconRenderer.draw(arg, Icons.CROWN, f4 + f2 * 0.5F, f8 + f2 * 0.5F, 11.0F, ThemeManager.textMuted);
         }

         Draw2D.outline(arg, f4, f8, f2, f2, f3, 1.0F, Colors.lerp(Colors.lerp(ThemeManager.stroke, ThemeManager.textMuted, f6 * 0.5F), i2, f7));
         if (f7 > 0.02F) {
            float f12 = f4 + f2 - 6.0F;
            float f10 = f8 + 6.0F;
            float f11 = EasingFunctions.outBack(f7);
            Draw2D.pushAlpha(f7);
            arg.pose().pushMatrix();
            arg.pose().translate(f12, f10);
            arg.pose().scale(f11, f11);
            Draw2D.circle(arg, 0.0F, 0.0F, 4.0F, i2);
            IconRenderer.draw(arg, Icons.CHECK, 0.0F, 0.0F, 5.5F, -16052972);
            arg.pose().popMatrix();
            Draw2D.popAlpha();
         }

         UiKit.SMALL
            .drawCentered(
               arg,
               UiKit.SMALL.ellipsize(cosmeticItem.title(), f2),
               f4 + f2 * 0.5F,
               UiKit.SMALL.centerTop(f5 + f2 + 6.0F + 1.0F),
               Colors.lerp(Colors.lerp(ThemeManager.textMuted, ThemeManager.textDim, f6), ThemeManager.text, f7)
            );
      }

      if (list.isEmpty()) {
         UiKit.SMALL
            .draw(
               arg,
               Localization.s("Nothing here yet", "Пока пусто"),
               this.x,
               UiKit.SMALL.centerTop(this.y + 12.0F),
               ThemeManager.textMuted
            );
      }
   }

   @Override
   public boolean mouseClicked(ClickGuiScreen clickGuiScreen, float f, float g, int i) {
      if (i != 0) {
         return false;
      } else {
         List list = this.slotItems();
         float f2 = this.tileWidth();

         for (int i2 = 0; i2 < list.size(); i2++) {
            if (UiKit.inside(f, g, this.tileX(i2), this.tileY(i2), f2, f2 + 12.0F)) {
               Cosmetics.toggle((CosmeticItem)list.get(i2));
               return true;
            }
         }

         return false;
      }
   }
}
