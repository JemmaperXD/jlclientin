package jldlc.internal;

import jldlc.cosmetic.CosmeticItem;
import jldlc.cosmetic.Cosmetics;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;

public final class WarmupSteps {
   private WarmupSteps() {
   }

   public static void steps(List<BooleanSupplier> list) {
      Minecraft client = Minecraft.getInstance();
      warmClass(UiKit.class);
      warmClass(HudManager.class);
      float f = 1.0F;
      if (client.getWindow() != null) {
         float f2 = client.getWindow().getGuiScaledWidth();
         float f3 = client.getWindow().getGuiScaledHeight();
         float f4 = Math.min((f2 - 16.0F) / 540.0F, (f3 - 16.0F) / 409.0F);
         f = Math.max(0.3F, Math.min((float)ThemeManager.SCALE.get(), f4));
      }

      float f5 = f;

      for (FontFace vdn2 : FontRegistry.all()) {
         list.add(() -> warmFont(vdn2, 1.0F));
         if (Math.abs(f5 - 1.0F) > 0.01F) {
            list.add(() -> warmFont(vdn2, f5));
         }
      }

      String text = MenuBackground.selected().key;
      list.add(() -> MenuArtCache.warm(text));
      list.add(() -> {
         VideoWallpaper.warm(text, WallpaperManager.selected());
         return true;
      });

      for (MenuBackground kbs2 : MenuBackground.values()) {
         list.add(() -> MenuArtCache.warmThumb(kbs2.key));
      }

      for (BackgroundEntry isn2 : WallpaperManager.entries()) {
         list.add(() -> isn2.isWorld() || isn2.failed || WallpaperManager.thumbnail(isn2) != null);
      }

      for (CosmeticItem cosmeticItem : Cosmetics.items()) {
         list.add(() -> {
            CosmeticSlotPicker.thumb(cosmeticItem.id);
            return true;
         });
      }
   }

   private static boolean warmFont(FontFace arg, float f) {
      FontFace.setRenderScale(f);

      try {
         arg.width("Aa Яя 0");
      } finally {
         FontFace.setRenderScale(1.0F);
      }

      return true;
   }

   private static void warmClass(Class<?> class_) {
      try {
         Class.forName(class_.getName(), true, class_.getClassLoader());
      } catch (Throwable throwable) {
      }
   }
}
