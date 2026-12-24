package jldlc.internal;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PanoramaRenderer;

public final class MenuBackdropRenderer extends PanoramaRenderer {
   private static boolean installed;
   private static boolean failed;
   private static MenuSceneRenderer renderer;
   private static long lastUsedFrame;
   private static PanoramaRenderer originalPanorama;
   private static Field panoramaField;
   private final BackdropLook params = new BackdropLook();
   private float panX;
   private float panY;
   private long lastNanoTime;

   private MenuBackdropRenderer(CubeMap arg) {
      super(arg);
   }

   public static void tick(Minecraft arg) {
      if (!failed) {
         try {
            if (!installed) {
               installed = true;
               installIntoGameRenderer(arg.gameRenderer);
            }

            if (renderer != null && FrameClock.frame() - lastUsedFrame > 30L) {
               renderer.close();
               renderer = null;
            }
         } catch (Throwable throwable) {
            failed = true;
            System.out.println("menu backdrop unavailable, vanilla panorama stays: " + throwable);
         }
      }
   }

   private static void installIntoGameRenderer(GameRenderer arg) throws IllegalAccessException {
      Field field = MappedFieldAccess.find(
         GameRenderer.class,
         "net.minecraft.class_757",
         "field_60580",
         "Lnet/minecraft/class_766;"
      );
      Field field2 = MappedFieldAccess.find(
         GameRenderer.class,
         "net.minecraft.class_757",
         "field_60579",
         "Lnet/minecraft/class_751;"
      );
      if (field != null && field2 != null && !(field.get(arg) instanceof MenuBackdropRenderer)) {
         panoramaField = field;
         originalPanorama = (PanoramaRenderer)field.get(arg);
         field.set(arg, new MenuBackdropRenderer((CubeMap)field2.get(arg)));
      }
   }

   public static void uninstall(Minecraft arg) {
      failed = true;

      try {
         if (panoramaField != null && originalPanorama != null && arg != null && arg.gameRenderer != null && panoramaField.get(arg.gameRenderer) instanceof MenuBackdropRenderer) {
            panoramaField.set(arg.gameRenderer, originalPanorama);
         }
      } catch (Throwable throwable2) {
      }

      if (renderer != null) {
         try {
            renderer.close();
         } catch (Throwable throwable) {
         }

         renderer = null;
      }
   }

   public void render(GuiGraphics arg, int i, int j, boolean bl) {
      if (EmergencyShutdown.armed()) {
         super.render(arg, i, j, bl);
      } else {
         BackdropArt jza2 = failed ? null : MenuArtCache.get(MenuBackground.selected().key);
         if (jza2 == null) {
            super.render(arg, i, j, bl);
         } else {
            try {
               FrameClock.observe(arg);
               lastUsedFrame = FrameClock.frame();
               if (renderer == null) {
                  renderer = new MenuSceneRenderer();
               }

               Minecraft client = Minecraft.getInstance();
               long l = System.nanoTime();
               float f = this.lastNanoTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F);
               this.lastNanoTime = l;
               float f2 = 1.0F - (float)Math.exp(-f * 2.2F);
               double d = Math.max(1, client.getWindow().getScreenWidth());
               double d2 = Math.max(1, client.getWindow().getScreenHeight());
               this.panX = this.panX + ((float)(client.mouseHandler.xpos() / d) - 0.5F - this.panX) * f2;
               this.panY = this.panY + ((float)(client.mouseHandler.ypos() / d2) - 0.5F - this.panY) * f2;
               MenuBackground kbs2 = MenuBackground.selected();
               this.params.time = MenuSceneRenderer.clock();
               this.params.zoom = 1.05F;
               this.params.panX = -this.panX * 0.014F;
               this.params.panY = -this.panY * 0.01F;
               this.params.blur = 0.3F;
               this.params.dim = 0.14F;
               this.params.tint = kbs2.tint;
               this.params.tintAmount = 0.3F;
               this.params.fall = null;
               this.params.pool = null;
               if (!renderer.draw(arg, jza2, this.params, i, j, 1.0F, false)) {
                  super.render(arg, i, j, bl);
               }
            } catch (Throwable throwable) {
               failed = true;
               System.out.println("menu backdrop failed, back to the panorama: " + throwable);
               super.render(arg, i, j, bl);
            }
         }
      }
   }
}
