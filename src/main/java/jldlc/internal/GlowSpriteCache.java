package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.jspecify.annotations.Nullable;

public final class GlowSpriteCache {
   private static GpuImage texture;
   private static boolean failed;

   private GlowSpriteCache() {
   }

   @Nullable
   public static GpuTextureView view() {
      if (texture == null && !failed) {
         try (InputStream inputStream = GlowSpriteCache.class.getResourceAsStream("/jldlc/glow.png")) {
            BufferedImage bufferedImage = inputStream == null ? null : ImageIO.read(inputStream);
            if (bufferedImage == null) {
               throw new IllegalStateException("missing /jldlc/glow.png");
            }

            texture = GpuImage.upload("glow", bufferedImage, false, true);
         } catch (Throwable throwable) {
            failed = true;
            System.out.println("glow sprite unavailable: " + throwable);
         }
      }

      return texture != null ? texture.view : null;
   }
}
