package jldlc.internal;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

public final class PlayerHeadRenderer {
   private PlayerHeadRenderer() {
   }

   public static boolean draw(GuiGraphics arg, AbstractClientPlayer arg2, float f, float g, float h, float i, int j) {
      PlayerSkin skinTextures;
      try {
         skinTextures = arg2.getSkin();
      } catch (Throwable throwable) {
         return false;
      }

      return draw(arg, skinTextures, f, g, h, i, j);
   }

   public static boolean draw(GuiGraphics arg, PlayerSkin arg2, float f, float g, float h, float i, int j) {
      GpuTextureView gpuTextureView = skinView(arg2);
      if (gpuTextureView == null) {
         return false;
      } else {
         Draw2D.imageRegion(arg, gpuTextureView, f, g, h, h, i, 0.125F, 0.125F, 0.25F, 0.25F, j, true);
         float f2 = h * 0.06F;
         Draw2D.imageRegion(arg, gpuTextureView, f - f2, g - f2, h + f2 * 2.0F, h + f2 * 2.0F, i + f2, 0.625F, 0.125F, 0.75F, 0.25F, j, true);
         return true;
      }
   }

   private static GpuTextureView skinView(PlayerSkin arg) {
      try {
         Identifier id = arg.body().texturePath();
         AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(id);
         return abstractTexture != null ? abstractTexture.getTextureView() : null;
      } catch (Throwable throwable) {
         return null;
      }
   }
}
