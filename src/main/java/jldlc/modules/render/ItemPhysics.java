package jldlc.modules.render;

import jldlc.config.settings.NumberSetting;
import jldlc.internal.PhysicsItemRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.Minecraft;

public class ItemPhysics extends Module {
   private static ItemPhysics rfq;
   private static boolean rfr;
   private final NumberSetting rfs = this.add(new NumberSetting("Spin", 1.0, 0.2, 2.0, 0.1).unit("x"));

   public ItemPhysics() {
      super("ItemPhysics", "Items lie flat and tumble", Category.RENDER);
      rfq = this;
   }

   public static boolean on() {
      return rfq != null && rfq.isEnabled();
   }

   public static float spin() {
      return rfq == null ? 1.0F : (float)rfq.rfs.get();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      if (!rfr) {
         rfr = true;

         try {
            EntityRendererRegistry.register(EntityType.ITEM, PhysicsItemRenderer::new);
            arg.getEntityRenderDispatcher().onResourceManagerReload(arg.getResourceManager());
         } catch (Throwable throwable) {
            System.out.println("item physics unavailable: " + throwable);
         }
      }
   }
}
