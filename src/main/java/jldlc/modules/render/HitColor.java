package jldlc.modules.render;

import jldlc.internal.JLog;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.internal.Colors;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.lang.reflect.Field;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class HitColor extends Module {
   private static final int DEFAULT_OVERLAY_COLOR = -1291911168;
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Sakura"));
   private final NumberSetting strengthSetting = this.add(new NumberSetting("Strength", 0.45, 0.1, 0.85, 0.05).percent());
   private final BoolSetting shimmerSetting = this.add(new BoolSetting("Shimmer", true));
   private static Field overlayTextureField;
   private static boolean unavailable;
   private int appliedColor;

   public HitColor() {
      super("HitColor", "Your colour instead of the red hit flash", Category.RENDER);
   }

   @Override
   protected void onDisable() {
      if (this.appliedColor != 0 && paintOverlay(-1291911168)) {
         this.appliedColor = 0;
      }
   }

   @Override
   public void onEndTick(Minecraft arg) {
      int i = this.colorSetting.color();
      if (this.shimmerSetting.get()) {
         float f = (float)(0.5 + 0.5 * Math.sin(System.nanoTime() / 1.0E9 * 1.6));
         i = Colors.lerp(i, this.colorSetting.color2(), f * 0.8F);
      }

      int i3 = Math.round(255.0F * (1.0F - (float)this.strengthSetting.get()));
      int i2 = Colors.withAlpha(i, i3);
      if (i2 != this.appliedColor && paintOverlay(i2)) {
         this.appliedColor = i2;
      }
   }

   private static boolean paintOverlay(int i) {
      if (unavailable) {
         return false;
      } else {
         Minecraft client = Minecraft.getInstance();
         if (client.gameRenderer == null) {
            return false;
         } else {
            try {
               OverlayTexture overlayTexture = client.gameRenderer.overlayTexture();
               if (overlayTextureField == null) {
                  for (Field field2 : OverlayTexture.class.getDeclaredFields()) {
                     if (field2.getType() == DynamicTexture.class) {
                        field2.setAccessible(true);
                        overlayTextureField = field2;
                        break;
                     }
                  }

                  if (overlayTextureField == null) {
                     throw new IllegalStateException("overlay texture field not found");
                  }
               }

               DynamicTexture nativeImageBackedTexture = (DynamicTexture)overlayTextureField.get(overlayTexture);
               NativeImage nativeImage = nativeImageBackedTexture.getPixels();
               if (nativeImage == null) {
                  return false;
               } else {
                  for (int i2 = 0; i2 < 8; i2++) {
                     for (int i3 = 0; i3 < 16; i3++) {
                        nativeImage.setPixel(i3, i2, i);
                     }
                  }

                  nativeImageBackedTexture.upload();
                  return true;
               }
            } catch (Throwable throwable) {
               unavailable = true;
               JLog.out.println("hit colour unavailable: " + throwable);
               return false;
            }
         }
      }
   }
}
