package jldlc.modules.player;

import jldlc.config.settings.BoolSetting;
import jldlc.config.settings.NumberSetting;
import jldlc.internal.ThemeManager;
import jldlc.internal.Colors;
import jldlc.internal.Draw2D;
import jldlc.internal.FontFace;
import jldlc.internal.FontRegistry;
import jldlc.internal.ContainerSlots;
import jldlc.modules.Category;
import jldlc.modules.Module;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.NonNullList;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.component.DataComponents;

public class ShulkerPreview extends Module {
   private static ShulkerPreview INSTANCE;
   private final NumberSetting size = this.add(new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05).unit("x"));
   private final BoolSetting boxColor = this.add(new BoolSetting("Box color", true));
   private final BoolSetting compact = this.add(new BoolSetting("Compact", false));
   private static final FontFace TITLE_FONT = FontRegistry.semibold(6.5F);
   private static final FontFace COUNT_FONT = FontRegistry.medium(5.5F);
   private static final float pbl = 18.0F;
   private static final float pbm = 5.0F;
   private static final float pbn = 13.0F;
   private final NonNullList<ItemStack> contents = NonNullList.withSize(27, ItemStack.EMPTY);

   public ShulkerPreview() {
      super("ShulkerPreview", "See inside a shulker on hover", Category.PLAYER);
      INSTANCE = this;
   }

   public static void attach(Screen arg) {
      if (arg instanceof AbstractContainerScreen handledScreen) {
         ScreenEvents.afterRender(arg).register((AfterRender)(arg2, arg3, i, j, f) -> {
            ShulkerPreview shulkerPreview = INSTANCE;
            if (shulkerPreview != null && shulkerPreview.isEnabled()) {
               shulkerPreview.renderPreview(handledScreen, arg3, i, j);
            }
         });
      }
   }

   private void renderPreview(AbstractContainerScreen<?> arg, GuiGraphics arg2, int i, int j) {
      if (arg.getMenu().getCarried().isEmpty()) {
         Slot slot = ContainerSlots.hovered(arg);
         if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock shulkerBoxBlock) {
               ItemContainerContents containerComponent = (ItemContainerContents)stack.get(DataComponents.CONTAINER);

               for (int i2 = 0; i2 < this.contents.size(); i2++) {
                  this.contents.set(i2, ItemStack.EMPTY);
               }

               if (containerComponent != null) {
                  containerComponent.copyInto(this.contents);
               }

               int i15 = 0;
               int i3 = 0;

               for (int i4 = 0; i4 < 27; i4++) {
                  if (!((ItemStack)this.contents.get(i4)).isEmpty()) {
                     i15++;
                     i3 = i4 / 9;
                  }
               }

               int i16 = this.compact.get() ? Math.max(1, i3 + 1) : 3;
               float f = 172.0F;
               float f2 = 18.0F + i16 * 18.0F + 5.0F;
               float f3 = (float)this.size.get();
               int i5 = arg2.guiWidth();
               int i6 = arg2.guiHeight();
               float f4 = Math.max(2.0F, Math.min(i5 - f * f3 - 2.0F, i + 10.0F));
               float f5 = j - 18.0F - f2 * f3;
               if (f5 < 2.0F) {
                  f5 = Math.min(i6 - f2 * f3 - 2.0F, j + 22.0F);
               }

               DyeColor dyeColor = shulkerBoxBlock.getColor();
               int i7 = dyeColor != null ? 0xFF000000 | dyeColor.getTextureDiffuseColor() : -6522701;
               int i8 = this.boxColor.get() ? Colors.lerp(-15592938, i7, 0.22F) : ThemeManager.window | 0xFF000000;
               int i9 = this.boxColor.get() ? Colors.lerp(i7, -1, 0.25F) : ThemeManager.stroke;
               int i10 = Colors.withAlpha(Colors.lerp(i8, -1, 0.07F), 235);
               float f6 = 6.0F;
               Draw2D.beginFrame();
               arg2.pose().pushMatrix();
               arg2.pose().translate(f4, f5);
               arg2.pose().scale(f3, f3);
               Draw2D.shadow(arg2, 0.0F, 2.0F, f, f2, f6, 10.0F, 1879048192);
               Draw2D.round(arg2, 0.0F, 0.0F, f, f2, f6, Colors.withAlpha(i8, 245));
               Draw2D.outline(arg2, 0.0F, 0.0F, f, f2, f6, 1.0F, Colors.withAlpha(i9, 150));
               String text = stack.getHoverName().getString();
               String text2 = i15 + "/27";
               TITLE_FONT.draw(arg2, TITLE_FONT.ellipsize(text, f - 10.0F - COUNT_FONT.width(text2) - 8.0F), 6.0F, TITLE_FONT.centerTop(8.5F), -855307);
               COUNT_FONT.draw(arg2, text2, f - 5.0F - COUNT_FONT.width(text2), COUNT_FONT.centerTop(8.5F), Colors.withAlpha(i9, 220));

               for (int i11 = 0; i11 < i16; i11++) {
                  for (int i12 = 0; i12 < 9; i12++) {
                     Draw2D.round(arg2, 5.0F + i12 * 18.0F + 0.5F, 18.0F + i11 * 18.0F + 0.5F, 17.0F, 17.0F, 3.0F, i10);
                  }
               }

               Minecraft client = Minecraft.getInstance();

               for (int i17 = 0; i17 < i16 * 9; i17++) {
                  ItemStack stack2 = (ItemStack)this.contents.get(i17);
                  if (!stack2.isEmpty()) {
                     int i13 = Math.round(5.0F + i17 % 9 * 18.0F + 1.0F);
                     int i14 = Math.round(18.0F + i17 / 9 * 18.0F + 1.0F);
                     arg2.renderItem(stack2, i13, i14);
                     arg2.renderItemDecorations(client.font, stack2, i13, i14);
                  }
               }

               arg2.pose().popMatrix();
            }
         }
      }
   }
}
