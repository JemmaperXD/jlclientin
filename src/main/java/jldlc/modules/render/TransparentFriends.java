package jldlc.modules.render;

import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.ThemeSetting;
import jldlc.cosmetic.Cosmetics;
import jldlc.internal.FriendList;
import jldlc.internal.EntityFxRenderer;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;

public class TransparentFriends extends Module {
   private static TransparentFriends instance;
   private final NumberSetting transparencySetting = this.add(new NumberSetting("Transparency", 0.6, 0.0, 1.0, 0.05).percent());
   private final ThemeSetting colorSetting = this.add(new ThemeSetting("Color", "Mint"));
   private final NumberSetting outlineSetting = this.add(new NumberSetting("Outline", 0.9, 0.0, 1.0, 0.05).percent());
   private final NumberSetting widthSetting = this.add(new NumberSetting("Width", 1.5, 0.5, 4.0, 0.1));
   private final NumberSetting fillSetting = this.add(new NumberSetting("Fill", 0.0, 0.0, 0.6, 0.01).percent());
   private final NumberSetting glowSetting = this.add(new NumberSetting("Glow", 0.35, 0.0, 1.0, 0.05).percent());
   private final NumberSetting glowSizeSetting = this.add(new NumberSetting("Glow size", 0.4, 0.0, 1.0, 0.05).percent());
   private final NumberSetting animationSetting = this.add(new NumberSetting("Animation", 1.0, 0.0, 3.0, 0.1).unit("x"));

   public TransparentFriends() {
      super(
         "TransparentFriends",
         "Friends turn see-through",
         Category.RENDER
      );
      instance = this;
      this.widthSetting.visibleWhen(() -> this.outlineSetting.get() > 0.0);
      this.glowSizeSetting.visibleWhen(() -> this.glowSetting.get() > 0.0);
   }

   public static void afterExtraction(LevelRenderState arg) {
      TransparentFriends transparentFriends = instance;
      Minecraft client = Minecraft.getInstance();
      if (transparentFriends != null && transparentFriends.isEnabled() && client.level != null) {
         EntityFxRenderer.style(1)
            .set((float)transparentFriends.fillSetting.get(), (float)transparentFriends.outlineSetting.get(), (float)transparentFriends.widthSetting.get(), (float)transparentFriends.glowSetting.get(), (float)transparentFriends.glowSizeSetting.get(), (float)transparentFriends.animationSetting.get());
         int i = transparentFriends.colorSetting.color() | 0xFF000000;
         int i2 = transparentFriends.colorSetting.color2() | 0xFF000000;
         boolean flag = EntityFxRenderer.canFade();

         for (EntityRenderState entityRenderState : arg.entityRenderStates) {
            if (entityRenderState instanceof AvatarRenderState playerEntityRenderState
               && client.level.getEntity(playerEntityRenderState.id) instanceof Player player
               && player != client.player
               && FriendList.isFriend(player)) {
               boolean flag2 = Cosmetics.hidesBody(playerEntityRenderState);
               if (flag) {
                  if (!flag2) {
                     playerEntityRenderState.isInvisible = false;
                     playerEntityRenderState.isInvisibleToPlayer = false;
                  }

                  EntityFxRenderer.fade(entityRenderState, 1.0F - (float)transparentFriends.transparencySetting.get());
               } else if (transparentFriends.transparencySetting.get() > 0.0 && !flag2) {
                  playerEntityRenderState.isInvisible = true;
                  playerEntityRenderState.isInvisibleToPlayer = false;
               }

               EntityFxRenderer.paint(entityRenderState, 1, i, i2);
            }
         }
      }
   }
}
