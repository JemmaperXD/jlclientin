package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.EnumSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.MaceChargeIndicator;
import jldlc.internal.CustomHandRenderer;
import jldlc.internal.HandAnimation;
import jldlc.internal.ViewModelHooks;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import com.mojang.math.Axis;

public class SwingAnimations extends Module implements HandAnimation {
   private static final float PI = (float) Math.PI;
   private final BoolSetting onlyMainHand = this.add(new BoolSetting("Only main hand", true));
   private final EnumSetting mode = this.add(
      new EnumSetting("Mode", "Smooth", "Smooth", "Static", "Down", "Poke", "SelfBack", "Feast", "ToBack", "Block", "Akrien", "Break", "Pander", "Slant")
   );
   private final NumberSetting strength = this.add(new NumberSetting("Strength", 1.2, 0.1, 3.0, 0.01).unit("x"));
   private final BoolSetting maceCharge = this.add(new BoolSetting("Mace charge", true));
   private float chargeLevel;
   private long lastNanoTime;

   public SwingAnimations() {
      super(
         "SwingAnimations",
         "Swing animations for the held item",
         Category.RENDER
      );
      ViewModelHooks.register(this);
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
   public boolean handles(AbstractClientPlayer arg, InteractionHand arg2, ItemStack arg3) {
      if (arg3.isEmpty() || arg3.is(Items.FILLED_MAP)) {
         return false;
      } else {
         return this.onlyMainHand.get() && arg2 != InteractionHand.MAIN_HAND ? false : !arg.isUsingItem() || arg.getUsedItemHand() != arg2;
      }
   }

   @Override
   public void apply(PoseStack arg, AbstractClientPlayer arg2, HumanoidArm arg3, InteractionHand arg4, float f, ItemStack arg5, float g) {
      int i = arg3 == HumanoidArm.RIGHT ? 1 : -1;
      if (arg5.is(Items.MACE)) {
         this.applyMaceCharge(arg, arg2, i, System.nanoTime());
      }

      this.applySwingPose(arg, i, f, (float)this.strength.get());
      arg.translate(-0.56F * i, 0.52F, 0.72F);
   }

   private void applySwingPose(PoseStack arg, int i, float f, float g) {
      float f2 = Mth.sin(f * f * (float) Math.PI);
      float f3 = Mth.sin(Mth.sqrt(f) * (float) Math.PI);
      float f4 = Mth.sin(f * (float) Math.PI);
      String text = this.mode.get();
      switch (text) {
         case "Static":
            arg.translate(i * 0.56F, -0.42F, -0.72F);
            arg.mulPose(Axis.XP.rotationDegrees(f3 * -60.0F * g));
            arg.translate(0.0F, -0.1F, 0.0F);
            break;
         case "Down":
            arg.translate(i * 0.56F, -0.32F, -0.72F);
            arg.mulPose(Axis.YP.rotationDegrees(76.0F * i));
            arg.mulPose(Axis.YP.rotationDegrees(f3 * -5.0F * g));
            arg.mulPose(Axis.XN.rotationDegrees(f3 * -100.0F * g));
            arg.mulPose(Axis.XP.rotationDegrees(f3 * -155.0F * g));
            arg.mulPose(Axis.XP.rotationDegrees(-100.0F));
            break;
         case "Poke":
            arg.translate(i * 0.56F, -0.52F, -0.72F);
            arg.translate(0.0F, 0.0F, g / 3.0F * -f4);
            arg.mulPose(Axis.YP.rotationDegrees(75.0F * i));
            arg.mulPose(Axis.ZP.rotationDegrees((-75.0F * (g / 4.0F) * f4 - 60.0F) * i));
            arg.mulPose(Axis.XP.rotationDegrees(-75.0F));
            break;
         case "SelfBack":
            arg.translate(0.65F * i, -0.3F, -0.8F);
            arg.mulPose(Axis.YP.rotationDegrees(90.0F * i));
            arg.mulPose(Axis.ZP.rotationDegrees(-70.0F * i));
            arg.mulPose(Axis.XP.rotationDegrees(-100.0F - 60.0F * g * f4));
            break;
         case "Feast":
            arg.translate(i * 0.56F, -0.32F, -0.72F);
            arg.mulPose(Axis.YP.rotationDegrees(30.0F * i));
            arg.mulPose(Axis.YP.rotationDegrees(f3 * 75.0F * i * g));
            arg.mulPose(Axis.XP.rotationDegrees(f3 * -65.0F * g));
            arg.mulPose(Axis.YP.rotationDegrees(30.0F * i));
            arg.mulPose(Axis.XP.rotationDegrees(-80.0F));
            arg.mulPose(Axis.YP.rotationDegrees(35.0F * i));
            break;
         case "ToBack":
            arg.translate(0.65F * i, -0.45F, -0.9F);
            arg.mulPose(Axis.XP.rotationDegrees(50.0F));
            arg.mulPose(Axis.YP.rotationDegrees((-30.0F * (1.0F - f3 * g) - 30.0F) * i));
            arg.mulPose(Axis.ZP.rotationDegrees(110.0F * i));
            break;
         case "Block":
            if (f > 0.0F) {
               arg.translate(0.56F * i, -0.5F, -0.7F);
               arg.mulPose(Axis.YP.rotationDegrees(45.0F * i));
               arg.mulPose(Axis.XP.rotationDegrees(f3 * -85.0F * g));
               arg.translate(-0.1F * i, 0.28F, 0.2F);
               arg.mulPose(Axis.XP.rotationDegrees(-85.0F));
            } else {
               arg.translate(0.56F * i, -0.52F, -0.72F);
            }
            break;
         case "Akrien":
            arg.translate(i * 0.65F, -0.32F, -0.72F);
            arg.mulPose(Axis.YP.rotationDegrees(76.0F * i));
            arg.mulPose(Axis.YP.rotationDegrees(f3 * -5.0F * g));
            arg.mulPose(Axis.XN.rotationDegrees(f3 * -100.0F * g));
            arg.mulPose(Axis.XP.rotationDegrees(f3 * -155.0F * g));
            arg.mulPose(Axis.XP.rotationDegrees(-100.0F));
            arg.mulPose(Axis.YP.rotationDegrees(f3 * 25.0F * g));
            arg.mulPose(Axis.XN.rotationDegrees(f3 * -25.0F * g));
            arg.mulPose(Axis.XN.rotationDegrees(f2 * 15.0F * g));
            arg.translate(f3 * 0.18F * g, f3 * 0.59F * g, 0.0F);
            break;
         case "Break":
            arg.translate(0.66F * i, -0.3F, -0.38F);
            arg.mulPose(Axis.YP.rotationDegrees(270.0F * i));
            arg.mulPose(Axis.XP.rotationDegrees(f3 * 10.0F * g));
            arg.scale(0.5F, 0.5F, 0.5F);
            arg.translate(-0.1F * i, 0.2F, 0.0F);
            arg.mulPose(Axis.YP.rotationDegrees(-10.0F * i));
            arg.mulPose(Axis.XP.rotationDegrees(90.0F));
            arg.mulPose(Axis.YP.rotationDegrees(-105.0F * i));
            break;
         case "Pander":
            arg.translate(i * 0.56F, -0.52F, -0.72F);
            arg.translate((0.3F - f4 * 0.15F) * i, 0.08F, -0.15F - f4 * 0.13F);
            arg.mulPose(Axis.YP.rotationDegrees((76.0F - 10.0F * f4) * i));
            arg.mulPose(Axis.ZP.rotationDegrees((-16.0F - 8.0F * f4) * i));
            arg.mulPose(Axis.XP.rotationDegrees(-83.0F - 26.0F * f4));
            break;
         case "Slant":
            float f5 = 35.0F * g;
            arg.translate(i * 0.56F, -0.52F, -0.72F);
            arg.translate(0.0F, 0.0F, -0.3F * f4 * g);
            arg.mulPose(Axis.XP.rotationDegrees(f4 * -f5));
            arg.mulPose(Axis.ZP.rotationDegrees(f4 * f5));
            break;
         default:
            arg.translate(0.56F * i, -0.52F, -0.72F);
            arg.mulPose(Axis.YP.rotationDegrees(i * (45.0F + f2 * -20.0F * g)));
            arg.mulPose(Axis.ZP.rotationDegrees(i * f3 * -20.0F * g));
            arg.mulPose(Axis.XP.rotationDegrees(f3 * -80.0F * g));
            arg.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
      }
   }

   private void applyMaceCharge(PoseStack arg, AbstractClientPlayer arg2, float f, long l) {
      float f2 = this.lastNanoTime == 0L ? 0.0F : Math.min(0.1F, (float)(l - this.lastNanoTime) / 1.0E9F);
      this.lastNanoTime = l;
      float f3 = 0.0F;
      if (this.maceCharge.get() && !arg2.onGround() && !arg2.isFallFlying() && arg2.fallDistance > 1.5) {
         f3 = 0.25F + 0.75F * Math.min(1.0F, MaceChargeIndicator.smashBonus(arg2.fallDistance) / 22.0F);
      }

      this.chargeLevel = this.chargeLevel + (f3 - this.chargeLevel) * (1.0F - (float)Math.exp(-f2 * (f3 > this.chargeLevel ? 9.0 : 14.0)));
      if (this.chargeLevel < 0.005F) {
         this.chargeLevel = 0.0F;
      } else {
         float f4 = this.chargeLevel;
         float f5 = f4 > 0.92F ? Mth.sin((float)l / 1.0E9F * 46.0F) * (f4 - 0.92F) * 14.0F : 0.0F;
         arg.translate(-0.03F * f * f4, 0.07F * f4, -0.08F * f4);
         arg.translate(0.56F * f, -0.52F, -0.72F);
         arg.mulPose(Axis.XP.rotationDegrees(-12.0F * f4));
         arg.mulPose(Axis.ZP.rotationDegrees(f * (-5.0F * f4 + f5)));
         arg.translate(-0.56F * f, 0.52F, 0.72F);
      }
   }
}
