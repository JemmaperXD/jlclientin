package jldlc.modules.render;

import jldlc.config.settings.ActionButtonsSetting;
import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.config.settings.Setting;
import jldlc.internal.CustomHandRenderer;
import jldlc.internal.HandPoseModifier;
import jldlc.internal.ViewModelHooks;
import jldlc.internal.Icons;
import jldlc.internal.ActionButton;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public class ViewModel extends Module implements HandPoseModifier {
   private final NumberSetting offsetX = this.add(new NumberSetting("X", 0.0, -1.0, 1.0, 0.01));
   private final NumberSetting offsetY = this.add(new NumberSetting("Y", 0.0, -1.0, 1.0, 0.01));
   private final NumberSetting offsetZ = this.add(new NumberSetting("Z", 0.0, -1.0, 1.0, 0.01));
   private final NumberSetting size = this.add(new NumberSetting("Size", 1.0, 0.3, 2.0, 0.01).unit("x"));
   private final NumberSetting turnX = this.add(new NumberSetting("Turn X", 0.0, -180.0, 180.0, 1.0).unit("°"));
   private final NumberSetting turnY = this.add(new NumberSetting("Turn Y", 0.0, -180.0, 180.0, 1.0).unit("°"));
   private final NumberSetting turnZ = this.add(new NumberSetting("Turn Z", 0.0, -180.0, 180.0, 1.0).unit("°"));
   private final BoolSetting leftMirrorsRight = this.add(new BoolSetting("Left mirrors right", true));
   private final NumberSetting leftX = this.add(new NumberSetting("Left X", 0.0, -1.0, 1.0, 0.01));
   private final NumberSetting leftY = this.add(new NumberSetting("Left Y", 0.0, -1.0, 1.0, 0.01));
   private final NumberSetting leftZ = this.add(new NumberSetting("Left Z", 0.0, -1.0, 1.0, 0.01));
   private final NumberSetting leftSize = this.add(new NumberSetting("Left size", 1.0, 0.3, 2.0, 0.01).unit("x"));
   private final NumberSetting leftTurnX = this.add(new NumberSetting("Left turn X", 0.0, -180.0, 180.0, 1.0).unit("°"));
   private final NumberSetting leftTurnY = this.add(new NumberSetting("Left turn Y", 0.0, -180.0, 180.0, 1.0).unit("°"));
   private final NumberSetting leftTurnZ = this.add(new NumberSetting("Left turn Z", 0.0, -180.0, 180.0, 1.0).unit("°"));
   private final BoolSetting maceCharge = this.add(new BoolSetting("Mace charge", true));
   private final ActionButtonsSetting resetActions = this.add(new ActionButtonsSetting("Reset", new ActionButton("Reset", Icons.RESET, this::resetAll)));

   public ViewModel() {
      super("ViewModel", "Move, turn and resize your hands", Category.RENDER);
      ViewModelHooks.register(this);

      for (Setting setting : new Setting[]{this.leftX, this.leftY, this.leftZ, this.leftSize, this.leftTurnX, this.leftTurnY, this.leftTurnZ}) {
         setting.visibleWhen(() -> !this.leftMirrorsRight.get());
      }
   }

   private void resetAll() {
      for (Setting setting : this.getSettings()) {
         if (setting instanceof NumberSetting numberSetting) {
            numberSetting.reset();
         }
      }

      this.leftMirrorsRight.reset();
   }

   public boolean maceCharge() {
      return this.isEnabled() && this.maceCharge.get();
   }

   @Override
   public void onEndTick(Minecraft arg) {
      CustomHandRenderer.ensureInstalled(arg);
   }

   @Override
   public boolean active() {
      return this.isEnabled();
   }

   @Override
   public void apply(PoseStack arg, HumanoidArm arg2) {
      boolean flag = arg2 == HumanoidArm.RIGHT;
      boolean flag2 = !flag && !this.leftMirrorsRight.get();
      float f = flag ? 1.0F : -1.0F;
      float f2 = (float)(flag2 ? this.leftX.get() : this.offsetX.get());
      float f3 = (float)(flag2 ? this.leftY.get() : this.offsetY.get());
      float f4 = (float)(flag2 ? this.leftZ.get() : this.offsetZ.get());
      float f5 = (float)(flag2 ? this.leftSize.get() : this.size.get());
      float f6 = (float)(flag2 ? this.leftTurnX.get() : this.turnX.get());
      float f7 = (float)(flag2 ? this.leftTurnY.get() : this.turnY.get());
      float f8 = (float)(flag2 ? this.leftTurnZ.get() : this.turnZ.get());
      if (f2 != 0.0F || f3 != 0.0F || f4 != 0.0F || f5 != 1.0F || f6 != 0.0F || f7 != 0.0F || f8 != 0.0F) {
         arg.translate(f2 * f, f3, f4);
         arg.translate(0.56F * f, -0.52F, -0.72F);
         arg.mulPose(Axis.YP.rotationDegrees(f7 * f));
         arg.mulPose(Axis.XP.rotationDegrees(f6));
         arg.mulPose(Axis.ZP.rotationDegrees(f8 * f));
         arg.scale(f5, f5, f5);
         arg.translate(-0.56F * f, 0.52F, 0.72F);
      }
   }
}
