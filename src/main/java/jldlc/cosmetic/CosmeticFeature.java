package jldlc.cosmetic;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;

public final class CosmeticFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   private final boolean lead;

   public CosmeticFeature(RenderLayerParent<AvatarRenderState, PlayerModel> context, boolean lead) {
      super(context);
      this.lead = lead;
   }

   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
      if (this.lead) {
         Cosmetics.renderWorn((PlayerModel)this.getParentModel(), matrices, queue, light, state);
      } else {
         Cosmetics.restoreArms();
      }
   }
}
