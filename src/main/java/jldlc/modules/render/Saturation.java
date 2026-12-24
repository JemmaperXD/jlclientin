package jldlc.modules.render;

import jldlc.config.settings.BoolSetting;
import jldlc.internal.Colors;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.modules.Category;
import jldlc.modules.Module;
import java.util.Locale;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.DeltaTracker;

public class Saturation extends Module {
   private static Saturation INSTANCE;
   private final BoolSetting foodPreview = this.add(new BoolSetting("Food preview", true));
   private final BoolSetting showNumber = this.add(new BoolSetting("Number", false));
   private static final Identifier FULL_ICON = Identifier.withDefaultNamespace("hud/food_full");
   private static final Identifier HALF_ICON = Identifier.withDefaultNamespace("hud/food_half");
   private static final int rpp = -670639;
   private static final FontFace NUMBER_FONT = FontRegistry.semibold(5.8F);

   public Saturation() {
      super("Saturation", "Shows saturation on the hunger bar", Category.RENDER);
      INSTANCE = this;
   }

   public static void render(GuiGraphics arg, DeltaTracker arg2) {
      Saturation saturation = INSTANCE;
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      if (saturation != null
         && saturation.isEnabled()
         && player != null
         && client.gameMode != null
         && client.gameMode.canHurtPlayer()
         && !(player.getVehicle() instanceof LivingEntity)) {
         FoodData hunger = player.getFoodData();
         int i = hunger.getFoodLevel();
         float f = hunger.getSaturationLevel();
         int i2 = arg.guiWidth() / 2 + 91;
         int i3 = arg.guiHeight() - 39;
         FoodProperties foodComponent = null;
         if (saturation.foodPreview.get()) {
            for (InteractionHand hand : InteractionHand.values()) {
               ItemStack stack = player.getItemInHand(hand);
               FoodProperties foodComponent2 = (FoodProperties)stack.get(DataComponents.FOOD);
               if (foodComponent2 != null) {
                  foodComponent = foodComponent2;
                  break;
               }
            }
         }

         float f2 = 0.35F + 0.3F * (float)Math.sin(System.currentTimeMillis() / 180.0);
         if (foodComponent != null && i < 20) {
            int i5 = Math.min(20, i + foodComponent.nutrition());
            int i6 = Colors.withAlpha(-1, Math.round(255.0F * f2));

            for (int i7 = 0; i7 < 10; i7++) {
               int i8 = i7 * 2 + 1;
               int i9 = i8 < i ? 2 : (i8 == i ? 1 : 0);
               int i4 = i8 < i5 ? 2 : (i8 == i5 ? 1 : 0);
               if (i4 > i9) {
                  arg.blitSprite(RenderPipelines.GUI_TEXTURED, i4 == 2 ? FULL_ICON : HALF_ICON, i2 - i7 * 8 - 9, i3, 9, 9, i6);
               }
            }
         }

         Draw2D.beginFrame();
         float f3 = 80.0F;
         float f4 = 1.3F;
         float f5 = i3 - f4 - 0.6F;
         Draw2D.round(arg, i2 - f3 - 0.5F, f5, f3, f4, f4 * 0.5F, 1426063360);
         float f6 = f3 * Math.max(0.0F, Math.min(20.0F, f)) / 20.0F;
         if (foodComponent != null) {
            float f7 = Math.min(Math.min(20.0F, (float)(i + foodComponent.nutrition())), f + foodComponent.saturation());
            float f8 = f3 * Math.max(0.0F, f7) / 20.0F;
            if (f8 > f6) {
               Draw2D.round(arg, i2 - f8 - 0.5F, f5, f8, f4, f4 * 0.5F, Colors.withAlpha(-670639, Math.round(255.0F * f2)));
            }
         }

         if (f6 > 0.2F) {
            Draw2D.round(arg, i2 - f6 - 0.5F, f5, f6, f4, f4 * 0.5F, -670639);
         }

         if (saturation.showNumber.get()) {
            String text = String.format(Locale.ROOT, "%.1f", f);
            NUMBER_FONT.draw(arg, text, i2 + 3.0F, NUMBER_FONT.centerTop(i3 + 4.5F) + 0.5F, -1879048192);
            NUMBER_FONT.draw(arg, text, i2 + 2.5F, NUMBER_FONT.centerTop(i3 + 4.5F), -670639);
         }
      }
   }
}
